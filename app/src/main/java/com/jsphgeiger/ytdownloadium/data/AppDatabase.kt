package com.jsphgeiger.ytdownloadium.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [Link::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun linkDao(): LinkDao
}