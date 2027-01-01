package com.lockin.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.lockin.app.data.LockInRepository

class LockInApplication : Application() {

    lateinit var repository: LockInRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        repository = LockInRepository(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            val studyChannel = NotificationChannel(
                CHANNEL_STUDY_TIMER,
                getString(R.string.notification_channel_study_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_study_desc)
                setShowBadge(false)
            }

            val passChannel = NotificationChannel(
                CHANNEL_UNLOCK_PASS,
                getString(R.string.notification_channel_pass_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notification_channel_pass_desc)
            }

            manager.createNotificationChannel(studyChannel)
            manager.createNotificationChannel(passChannel)
        }
    }

    companion object {
        const val CHANNEL_STUDY_TIMER = "lockin_study_timer"
        const val CHANNEL_UNLOCK_PASS = "lockin_unlock_pass"

        @Volatile
        lateinit var instance: LockInApplication
            private set
    }
}
