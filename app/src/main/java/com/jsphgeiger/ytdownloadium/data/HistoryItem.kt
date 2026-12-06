package com.jsphgeiger.ytdownloadium.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "history")
data class HistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String,
    val path: String,
    val dryRun: Boolean,
    val finishedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "") val url: String = ""
)
