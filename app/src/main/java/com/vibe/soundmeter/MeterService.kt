package com.vibe.soundmeter

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

/** Foreground service that keeps the meter running in the background. */
class MeterService : Service(), MeterEngine.Listener {

    private var lastNotificationAt = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        startForegroundWithType()
        MeterEngine.addListener(this)
        MeterEngine.acquire()
    }

    override fun onDestroy() {
        MeterEngine.removeListener(this)
        MeterEngine.release()
        isRunning = false
        super.onDestroy()
    }

    override fun onFrame(frame: MeterEngine.MeterFrame) {
        val now = System.currentTimeMillis()
        if (now - lastNotificationAt < 1_000) return
        lastNotificationAt = now
        getSystemService(NotificationManager::class.java)
            .notify(SoundMeterApp.NOTIFICATION_ID, buildNotification(frame.aDb.toInt()))
    }

    private fun startForegroundWithType() {
        val notification = buildNotification(null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                SoundMeterApp.NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(SoundMeterApp.NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(db: Int?): Notification {
        val contentIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, SoundMeterApp.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mic)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(
                if (db != null) getString(R.string.db_value, db)
                else getString(R.string.notif_measuring)
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .build()
    }

    companion object {
        @Volatile var isRunning: Boolean = false
            private set
    }
}
