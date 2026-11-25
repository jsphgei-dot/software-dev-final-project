package com.jsphgeiger.ytdownloadium

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.room.Room
import com.jsphgeiger.ytdownloadium.data.AppDatabase

class DownloadiumApp : Application() {

    val database by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "downloadium.db")
            .fallbackToDestructiveMigration(true)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(CHANNEL_ID, "Downloads", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "downloads"
    }
}
