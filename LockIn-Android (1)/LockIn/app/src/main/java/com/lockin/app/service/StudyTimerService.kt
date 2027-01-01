package com.lockin.app.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.lockin.app.LockInApplication
import com.lockin.app.MainActivity
import com.lockin.app.R
import com.lockin.app.data.StudyTimerState
import com.lockin.app.util.TimeFormatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service that runs a study session countdown reliably in the background.
 * Completing the full session banks earned scroll time into [LockInRepository].
 * Giving up / canceling forfeits all unearned credit for that session.
 */
class StudyTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var plannedMinutes: Int = 25

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val minutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, 25).coerceIn(1, 240)
                startStudySession(minutes)
            }
            ACTION_CANCEL -> {
                cancelAndForfeitSession()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        timerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startStudySession(durationMinutes: Int) {
        timerJob?.cancel()
        plannedMinutes = durationMinutes

        val repository = LockInApplication.instance.repository
        val totalSeconds = durationMinutes * 60L
        val potentialEarned = repository.calculateEarnedScrollSeconds(durationMinutes)

        _timerState.value = StudyTimerState(
            isRunning = true,
            plannedDurationSeconds = totalSeconds,
            remainingSeconds = totalSeconds,
            potentialEarnedScrollSeconds = potentialEarned,
            lastCompletedBanner = null
        )

        startForeground(NOTIFICATION_ID, buildNotification(totalSeconds, potentialEarned))

        timerJob = serviceScope.launch {
            var remaining = totalSeconds
            while (isActive && remaining > 0L) {
                delay(1000L)
                remaining -= 1L
                _timerState.value = _timerState.value.copy(remainingSeconds = remaining)
                updateNotification(remaining, potentialEarned)
            }

            if (remaining <= 0L) {
                repository.completeStudySession(plannedMinutes)
                val earnedLabel = TimeFormatters.formatDurationShort(potentialEarned)
                _timerState.value = StudyTimerState(
                    isRunning = false,
                    plannedDurationSeconds = totalSeconds,
                    remainingSeconds = totalSeconds,
                    potentialEarnedScrollSeconds = potentialEarned,
                    lastCompletedBanner = "Session complete! +$earnedLabel banked."
                )
                stopForeground(STOP_FOREGROUND_REMOVE)
                showCompletionNotification(plannedMinutes, earnedLabel)
                stopSelf()
            }
        }
    }

    private fun cancelAndForfeitSession() {
        timerJob?.cancel()
        timerJob = null
        val repository = LockInApplication.instance.repository
        val totalSeconds = plannedMinutes * 60L
        val potentialEarned = repository.calculateEarnedScrollSeconds(plannedMinutes)

        serviceScope.launch {
            repository.recordCanceledSession(plannedMinutes)
        }

        _timerState.value = StudyTimerState(
            isRunning = false,
            plannedDurationSeconds = totalSeconds,
            remainingSeconds = totalSeconds,
            potentialEarnedScrollSeconds = potentialEarned,
            lastCompletedBanner = "Session canceled — unearned scroll time forfeited."
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification(remainingSeconds: Long, earnedSeconds: Long) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(remainingSeconds, earnedSeconds))
    }

    private fun buildNotification(remainingSeconds: Long, earnedSeconds: Long): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, StudyTimerService::class.java).apply { action = ACTION_CANCEL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remainingFormatted = TimeFormatters.formatClock(remainingSeconds)
        val earnedFormatted = TimeFormatters.formatDurationShort(earnedSeconds)

        return NotificationCompat.Builder(this, LockInApplication.CHANNEL_STUDY_TIMER)
            .setSmallIcon(R.drawable.ic_notification_lock)
            .setContentTitle("Locked In • $remainingFormatted left")
            .setContentText("Finish to earn +$earnedFormatted scroll time")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Give Up", cancelIntent)
            .build()
    }

    private fun showCompletionNotification(studyMinutes: Int, earnedLabel: String) {
        val openAppIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, LockInApplication.CHANNEL_UNLOCK_PASS)
            .setSmallIcon(R.drawable.ic_notification_lock)
            .setContentTitle("Study session complete!")
            .setContentText("You studied ${studyMinutes}m and banked +$earnedLabel scroll time.")
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(COMPLETION_NOTIFICATION_ID, notification)
    }

    companion object {
        const val ACTION_START = "com.lockin.app.action.START_STUDY"
        const val ACTION_CANCEL = "com.lockin.app.action.CANCEL_STUDY"
        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"

        private const val NOTIFICATION_ID = 1001
        private const val COMPLETION_NOTIFICATION_ID = 1002

        private val _timerState = MutableStateFlow(StudyTimerState())
        val timerState: StateFlow<StudyTimerState> = _timerState.asStateFlow()

        fun start(context: Context, durationMinutes: Int) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_DURATION_MINUTES, durationMinutes)
            }
            context.startForegroundService(intent)
        }

        fun cancel(context: Context) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_CANCEL
            }
            context.startService(intent)
        }

        fun clearBanner() {
            _timerState.value = _timerState.value.copy(lastCompletedBanner = null)
        }
    }
}
