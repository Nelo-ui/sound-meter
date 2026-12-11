package com.vibe.soundmeter

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class SoundMeterApp : Application() {

    override fun onCreate() {
        super.onCreate()
        MeterEngine.init(this)
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply { setShowBadge(false) }
        )
    }

    companion object {
        const val CHANNEL_ID = "measurement"
        const val NOTIFICATION_ID = 1
    }
}
