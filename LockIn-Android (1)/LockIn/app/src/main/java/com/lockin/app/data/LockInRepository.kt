package com.lockin.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDate
import java.util.UUID

private val Context.lockInDataStore: DataStore<Preferences> by preferencesDataStore(name = "lockin_prefs")

class LockInRepository(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(LockInState())
    val state: StateFlow<LockInState> = _state.asStateFlow()

    init {
        scope.launch {
            context.lockInDataStore.data
                .catch { e ->
                    if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
                    else throw e
                }
                .collect { prefs ->
                    val today = LocalDate.now().toString()
                    val savedDate = prefs[KEY_LAST_STUDY_DATE] ?: ""
                    val rawTodayMins = prefs[KEY_TODAY_STUDIED_MINUTES] ?: 0
                    val effectiveTodayMins = if (savedDate == today) rawTodayMins else 0

                    val rawStreak = prefs[KEY_STUDY_STREAK] ?: 0
                    val effectiveStreak = if (isStreakAlive(savedDate)) rawStreak else 0

                    val passActive = prefs[KEY_PASS_ACTIVE] ?: false
                    val passRemaining = prefs[KEY_PASS_REMAINING_SEC] ?: 0L
                    val passTotal = prefs[KEY_PASS_TOTAL_SEC] ?: 0L

                    _state.value = LockInState(
                        bankedScrollSeconds = (prefs[KEY_BANKED_SCROLL_SEC] ?: 0L).coerceAtLeast(0L),
                        todayStudiedMinutes = effectiveTodayMins,
                        lastStudyDateIso = savedDate,
                        studyStreakDays = effectiveStreak,
                        rules = BlockRulesState(
                            instagramReels = prefs[KEY_IG_REELS] ?: true,
                            instagramExplore = prefs[KEY_IG_EXPLORE] ?: true,
                            instagramStories = prefs[KEY_IG_STORIES] ?: false,
                            instagramEntireApp = prefs[KEY_IG_ENTIRE] ?: false,
                            tiktokEntireApp = prefs[KEY_TT_ENTIRE] ?: true,
                            tiktokForYouOnly = prefs[KEY_TT_FOR_YOU] ?: false,
                            youtubeShorts = prefs[KEY_YT_SHORTS] ?: true,
                            youtubeHomeFeed = prefs[KEY_YT_HOME] ?: false,
                            youtubeComments = prefs[KEY_YT_COMMENTS] ?: false
                        ),
                        strictSettings = StrictSettings(
                            studyToScrollRatio = (prefs[KEY_STUDY_RATIO] ?: 5).coerceIn(1, 30),
                            cooldownSeconds = (prefs[KEY_COOLDOWN_SEC] ?: 30).coerceIn(5, 180),
                            requireConfirmationPhrase = prefs[KEY_REQUIRE_PHRASE] ?: true,
                            confirmationPhrase = prefs[KEY_CONFIRM_PHRASE]
                                ?.takeIf { it.isNotBlank() }
                                ?: StrictSettings.DEFAULT_PHRASE
                        ),
                        unlockPass = UnlockPassState(
                            isActive = passActive && passRemaining > 0L,
                            remainingSeconds = if (passActive) passRemaining.coerceAtLeast(0L) else 0L,
                            totalGrantedSeconds = passTotal.coerceAtLeast(0L),
                            isCurrentlyConsuming = _state.value.unlockPass.isCurrentlyConsuming,
                            activeTargetName = _state.value.unlockPass.activeTargetName
                        ),
                        sessionHistory = parseHistory(prefs[KEY_HISTORY_JSON])
                    )
                }
        }
    }

    private fun isStreakAlive(savedDateIso: String): Boolean {
        if (savedDateIso.isBlank()) return false
        return runCatching {
            val saved = LocalDate.parse(savedDateIso)
            val today = LocalDate.now()
            saved == today || saved == today.minusDays(1)
        }.getOrDefault(false)
    }

    fun calculateEarnedScrollSeconds(studyMinutes: Int): Long {
        val ratio = _state.value.strictSettings.studyToScrollRatio.coerceAtLeast(1)
        return ((studyMinutes * 60L) / ratio).coerceAtLeast(0L)
    }

    suspend fun completeStudySession(durationMinutes: Int) {
        val earnedSeconds = calculateEarnedScrollSeconds(durationMinutes)
        val today = LocalDate.now()
        val todayIso = today.toString()
        val yesterdayIso = today.minusDays(1).toString()

        context.lockInDataStore.edit { prefs ->
            val currentBank = (prefs[KEY_BANKED_SCROLL_SEC] ?: 0L).coerceAtLeast(0L)
            prefs[KEY_BANKED_SCROLL_SEC] = currentBank + earnedSeconds

            val lastDate = prefs[KEY_LAST_STUDY_DATE] ?: ""
            val currentTodayMins = if (lastDate == todayIso) (prefs[KEY_TODAY_STUDIED_MINUTES] ?: 0) else 0
            prefs[KEY_TODAY_STUDIED_MINUTES] = currentTodayMins + durationMinutes

            val currentStreak = prefs[KEY_STUDY_STREAK] ?: 0
            val updatedStreak = when (lastDate) {
                todayIso -> currentStreak.coerceAtLeast(1)
                yesterdayIso -> currentStreak + 1
                else -> 1
            }
            prefs[KEY_STUDY_STREAK] = updatedStreak
            prefs[KEY_LAST_STUDY_DATE] = todayIso

            val existingHistory = parseHistory(prefs[KEY_HISTORY_JSON]).toMutableList()
            existingHistory.add(
                0,
                StudySessionRecord(
                    id = UUID.randomUUID().toString(),
                    durationMinutes = durationMinutes,
                    earnedScrollSeconds = earnedSeconds,
                    completedAtEpochMillis = System.currentTimeMillis(),
                    completed = true
                )
            )
            prefs[KEY_HISTORY_JSON] = encodeHistory(existingHistory.take(30))
        }
    }

    suspend fun recordCanceledSession(durationMinutes: Int) {
        context.lockInDataStore.edit { prefs ->
            val existingHistory = parseHistory(prefs[KEY_HISTORY_JSON]).toMutableList()
            existingHistory.add(
                0,
                StudySessionRecord(
                    id = UUID.randomUUID().toString(),
                    durationMinutes = durationMinutes,
                    earnedScrollSeconds = 0L,
                    completedAtEpochMillis = System.currentTimeMillis(),
                    completed = false
                )
            )
            prefs[KEY_HISTORY_JSON] = encodeHistory(existingHistory.take(30))
        }
    }

    suspend fun startUnlockPass(requestedSeconds: Long) {
        context.lockInDataStore.edit { prefs ->
            val banked = (prefs[KEY_BANKED_SCROLL_SEC] ?: 0L).coerceAtLeast(0L)
            val alreadyActive = prefs[KEY_PASS_ACTIVE] ?: false
            val existingRemaining = if (alreadyActive) (prefs[KEY_PASS_REMAINING_SEC] ?: 0L) else 0L
            val available = banked + existingRemaining
            val grant = requestedSeconds.coerceIn(0L, available)
            if (grant <= 0L) return@edit

            val newBank = (available - grant).coerceAtLeast(0L)
            prefs[KEY_BANKED_SCROLL_SEC] = newBank
            prefs[KEY_PASS_ACTIVE] = true
            prefs[KEY_PASS_REMAINING_SEC] = grant
            prefs[KEY_PASS_TOTAL_SEC] = grant
        }
    }

    suspend fun endUnlockPassAndRefundRemaining() {
        context.lockInDataStore.edit { prefs ->
            val remaining = (prefs[KEY_PASS_REMAINING_SEC] ?: 0L).coerceAtLeast(0L)
            val currentBank = (prefs[KEY_BANKED_SCROLL_SEC] ?: 0L).coerceAtLeast(0L)
            prefs[KEY_BANKED_SCROLL_SEC] = currentBank + remaining
            prefs[KEY_PASS_ACTIVE] = false
            prefs[KEY_PASS_REMAINING_SEC] = 0L
            prefs[KEY_PASS_TOTAL_SEC] = 0L
        }
        setConsumingStatus(false, null)
    }

    /**
     * Called by LockInAccessibilityService once per second ONLY while the user
     * is actively viewing a blocked feed/app during an active unlock pass.
     * Returns true if the pass still has remaining time after this tick.
     */
    suspend fun consumeUnlockPassSecond(targetName: String): Boolean {
        setConsumingStatus(true, targetName)
        var stillHasTime = false
        context.lockInDataStore.edit { prefs ->
            val active = prefs[KEY_PASS_ACTIVE] ?: false
            val remaining = (prefs[KEY_PASS_REMAINING_SEC] ?: 0L).coerceAtLeast(0L)
            if (!active || remaining <= 0L) {
                prefs[KEY_PASS_ACTIVE] = false
                prefs[KEY_PASS_REMAINING_SEC] = 0L
                stillHasTime = false
            } else {
                val updated = (remaining - 1L).coerceAtLeast(0L)
                prefs[KEY_PASS_REMAINING_SEC] = updated
                if (updated == 0L) {
                    prefs[KEY_PASS_ACTIVE] = false
                    prefs[KEY_PASS_TOTAL_SEC] = 0L
                    stillHasTime = false
                } else {
                    stillHasTime = true
                }
            }
        }
        if (!stillHasTime) {
            setConsumingStatus(false, null)
        }
        return stillHasTime
    }

    fun setConsumingStatus(isConsuming: Boolean, targetName: String?) {
        val current = _state.value
        if (current.unlockPass.isCurrentlyConsuming != isConsuming ||
            current.unlockPass.activeTargetName != targetName
        ) {
            _state.value = current.copy(
                unlockPass = current.unlockPass.copy(
                    isCurrentlyConsuming = isConsuming,
                    activeTargetName = targetName
                )
            )
        }
    }

    suspend fun setBlockRule(target: BlockTarget, enabled: Boolean) {
        val key = when (target) {
            BlockTarget.INSTAGRAM_REELS -> KEY_IG_REELS
            BlockTarget.INSTAGRAM_EXPLORE -> KEY_IG_EXPLORE
            BlockTarget.INSTAGRAM_STORIES -> KEY_IG_STORIES
            BlockTarget.INSTAGRAM_ENTIRE_APP -> KEY_IG_ENTIRE
            BlockTarget.TIKTOK_ENTIRE_APP -> KEY_TT_ENTIRE
            BlockTarget.TIKTOK_FOR_YOU -> KEY_TT_FOR_YOU
            BlockTarget.YOUTUBE_SHORTS -> KEY_YT_SHORTS
            BlockTarget.YOUTUBE_HOME_FEED -> KEY_YT_HOME
            BlockTarget.YOUTUBE_COMMENTS -> KEY_YT_COMMENTS
        }
        context.lockInDataStore.edit { prefs ->
            prefs[key] = enabled
        }
    }

    suspend fun updateStrictSettings(
        studyToScrollRatio: Int? = null,
        cooldownSeconds: Int? = null,
        requireConfirmationPhrase: Boolean? = null,
        confirmationPhrase: String? = null
    ) {
        context.lockInDataStore.edit { prefs ->
            studyToScrollRatio?.let { prefs[KEY_STUDY_RATIO] = it.coerceIn(1, 30) }
            cooldownSeconds?.let { prefs[KEY_COOLDOWN_SEC] = it.coerceIn(5, 180) }
            requireConfirmationPhrase?.let { prefs[KEY_REQUIRE_PHRASE] = it }
            confirmationPhrase?.let {
                prefs[KEY_CONFIRM_PHRASE] = it.trim().ifBlank { StrictSettings.DEFAULT_PHRASE }
            }
        }
    }

    private fun parseHistory(json: String?): List<StudySessionRecord> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        StudySessionRecord(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            durationMinutes = obj.optInt("durationMinutes", 0),
                            earnedScrollSeconds = obj.optLong("earnedScrollSeconds", 0L),
                            completedAtEpochMillis = obj.optLong("completedAtEpochMillis", 0L),
                            completed = obj.optBoolean("completed", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeHistory(records: List<StudySessionRecord>): String {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("durationMinutes", rec.durationMinutes)
                    put("earnedScrollSeconds", rec.earnedScrollSeconds)
                    put("completedAtEpochMillis", rec.completedAtEpochMillis)
                    put("completed", rec.completed)
                }
            )
        }
        return arr.toString()
    }

    companion object {
        private val KEY_BANKED_SCROLL_SEC = longPreferencesKey("banked_scroll_sec")
        private val KEY_TODAY_STUDIED_MINUTES = intPreferencesKey("today_studied_minutes")
        private val KEY_LAST_STUDY_DATE = stringPreferencesKey("last_study_date")
        private val KEY_STUDY_STREAK = intPreferencesKey("study_streak")

        private val KEY_PASS_ACTIVE = booleanPreferencesKey("pass_active")
        private val KEY_PASS_REMAINING_SEC = longPreferencesKey("pass_remaining_sec")
        private val KEY_PASS_TOTAL_SEC = longPreferencesKey("pass_total_sec")

        private val KEY_IG_REELS = booleanPreferencesKey("ig_reels")
        private val KEY_IG_EXPLORE = booleanPreferencesKey("ig_explore")
        private val KEY_IG_STORIES = booleanPreferencesKey("ig_stories")
        private val KEY_IG_ENTIRE = booleanPreferencesKey("ig_entire_app")
        private val KEY_TT_ENTIRE = booleanPreferencesKey("tt_entire_app")
        private val KEY_TT_FOR_YOU = booleanPreferencesKey("tt_for_you")
        private val KEY_YT_SHORTS = booleanPreferencesKey("yt_shorts")
        private val KEY_YT_HOME = booleanPreferencesKey("yt_home_feed")
        private val KEY_YT_COMMENTS = booleanPreferencesKey("yt_comments")

        private val KEY_STUDY_RATIO = intPreferencesKey("study_ratio")
        private val KEY_COOLDOWN_SEC = intPreferencesKey("cooldown_sec")
        private val KEY_REQUIRE_PHRASE = booleanPreferencesKey("require_phrase")
        private val KEY_CONFIRM_PHRASE = stringPreferencesKey("confirm_phrase")

        private val KEY_HISTORY_JSON = stringPreferencesKey("session_history_json")
    }
}
