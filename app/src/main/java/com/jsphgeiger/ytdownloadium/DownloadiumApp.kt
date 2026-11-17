package com.jsphgeiger.ytdownloadium

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class DownloadiumApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(CHANNEL_ID, "Downloads", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "downloads"
    }
}
