package com.jsphgeiger.ytdownloadium

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.room.Room
import com.jsphgeiger.ytdownloadium.data.AppDatabase
import com.jsphgeiger.ytdownloadium.data.LinkRepository

class DownloadiumApp : Application() {

    lateinit var linkRepository: LinkRepository

    override fun onCreate() {
        super.onCreate()
        val database = Room.databaseBuilder(this, AppDatabase::class.java, "downloadium.db").build()
        linkRepository = LinkRepository(database.linkDao())

        val channel = NotificationChannel(CHANNEL_ID, "Downloads", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "downloads"
    }
}
