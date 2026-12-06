package com.jsphgeiger.ytdownloadium.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY finishedAt DESC")
    fun getAll(): LiveData<List<HistoryItem>>

    @Insert
    suspend fun insertAll(items: List<HistoryItem>)

    @Delete
    suspend fun delete(item: HistoryItem)
}
