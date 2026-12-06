package com.jsphgeiger.ytdownloadium

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.jsphgeiger.ytdownloadium.data.AppDatabase

class DownloadiumApp : Application() {

    val database by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "downloadium.db")
            .addMigrations(MIGRATION_2_3)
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

        // Adds the video link column while keeping existing history
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE history ADD COLUMN url TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
