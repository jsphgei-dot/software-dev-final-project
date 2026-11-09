package com.jsphgeiger.ytdownloadium.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "links")
data class Link(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val addedAt: Long = System.currentTimeMillis()
)
