package com.lockin.app.data

import java.time.LocalDate

enum class BlockTarget(
    val id: String,
    val appName: String,
    val title: String,
    val description: String,
    val defaultEnabled: Boolean
) {
    INSTAGRAM_REELS(
        id = "ig_reels",
        appName = "Instagram",
        title = "Reels Tab & Player",
        description = "Blocks the Reels feed tab and full-screen Reels player.",
        defaultEnabled = true
    ),
    INSTAGRAM_EXPLORE(
        id = "ig_explore",
        appName = "Instagram",
        title = "Explore Page",
        description = "Blocks the search/explore discovery grid.",
        defaultEnabled = true
    ),
    INSTAGRAM_STORIES(
        id = "ig_stories",
        appName = "Instagram",
        title = "Stories",
        description = "Blocks the full-screen Stories viewer.",
        defaultEnabled = false
    ),
    INSTAGRAM_ENTIRE_APP(
        id = "ig_entire_app",
        appName = "Instagram",
        title = "Entire App",
        description = "Blocks opening Instagram completely.",
        defaultEnabled = false
    ),
    TIKTOK_ENTIRE_APP(
        id = "tt_entire_app",
        appName = "TikTok",
        title = "Entire App",
        description = "Blocks opening TikTok completely.",
        defaultEnabled = true
    ),
    TIKTOK_FOR_YOU(
        id = "tt_for_you",
        appName = "TikTok",
        title = "For You Feed Only",
        description = "Blocks only the For You algorithmic feed while allowing Inbox/Profile.",
        defaultEnabled = false
    ),
    YOUTUBE_SHORTS(
        id = "yt_shorts",
        appName = "YouTube",
        title = "Shorts Tab, Shelves & Player",
        description = "Blocks the Shorts player, Shorts tab, and in-feed Shorts carousels.",
        defaultEnabled = true
    ),
    YOUTUBE_HOME_FEED(
        id = "yt_home_feed",
        appName = "YouTube",
        title = "Home Feed Recommendations",
        description = "Blocks the YouTube Home recommendation feed (search & subscriptions stay open).",
        defaultEnabled = false
    ),
    YOUTUBE_COMMENTS(
        id = "yt_comments",
        appName = "YouTube",
        title = "Comments",
        description = "Blocks the expanded comments drawer on videos.",
        defaultEnabled = false
    )
}

data class BlockRulesState(
    val instagramReels: Boolean = true,
    val instagramExplore: Boolean = true,
    val instagramStories: Boolean = false,
    val instagramEntireApp: Boolean = false,
    val tiktokEntireApp: Boolean = true,
    val tiktokForYouOnly: Boolean = false,
    val youtubeShorts: Boolean = true,
    val youtubeHomeFeed: Boolean = false,
    val youtubeComments: Boolean = false
) {
    fun isEnabled(target: BlockTarget): Boolean = when (target) {
        BlockTarget.INSTAGRAM_REELS -> instagramReels
        BlockTarget.INSTAGRAM_EXPLORE -> instagramExplore
        BlockTarget.INSTAGRAM_STORIES -> instagramStories
        BlockTarget.INSTAGRAM_ENTIRE_APP -> instagramEntireApp
        BlockTarget.TIKTOK_ENTIRE_APP -> tiktokEntireApp
        BlockTarget.TIKTOK_FOR_YOU -> tiktokForYouOnly
        BlockTarget.YOUTUBE_SHORTS -> youtubeShorts
        BlockTarget.YOUTUBE_HOME_FEED -> youtubeHomeFeed
        BlockTarget.YOUTUBE_COMMENTS -> youtubeComments
    }

    fun activeRuleCount(): Int = BlockTarget.entries.count { isEnabled(it) }
}

data class StrictSettings(
    val studyToScrollRatio: Int = 5, // 5 min study = 1 min scroll
    val cooldownSeconds: Int = 30,
    val requireConfirmationPhrase: Boolean = true,
    val confirmationPhrase: String = DEFAULT_PHRASE
) {
    companion object {
        const val DEFAULT_PHRASE = "I am choosing to break focus"
    }
}

data class UnlockPassState(
    val isActive: Boolean = false,
    val remainingSeconds: Long = 0L,
    val totalGrantedSeconds: Long = 0L,
    val isCurrentlyConsuming: Boolean = false,
    val activeTargetName: String? = null
)

data class StudySessionRecord(
    val id: String,
    val durationMinutes: Int,
    val earnedScrollSeconds: Long,
    val completedAtEpochMillis: Long,
    val completed: Boolean
)

data class StudyTimerState(
    val isRunning: Boolean = false,
    val plannedDurationSeconds: Long = 25 * 60L,
    val remainingSeconds: Long = 25 * 60L,
    val potentialEarnedScrollSeconds: Long = 5 * 60L,
    val lastCompletedBanner: String? = null
)

data class LockInState(
    val bankedScrollSeconds: Long = 0L,
    val todayStudiedMinutes: Int = 0,
    val lastStudyDateIso: String = "",
    val studyStreakDays: Int = 0,
    val rules: BlockRulesState = BlockRulesState(),
    val strictSettings: StrictSettings = StrictSettings(),
    val unlockPass: UnlockPassState = UnlockPassState(),
    val sessionHistory: List<StudySessionRecord> = emptyList()
) {
    val isTodayStudied: Boolean
        get() = lastStudyDateIso == LocalDate.now().toString()
}
