package com.jsphgeiger.ytdownloadium.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Insert

@Dao
interface LinkDao {
    @Query("SELECT * FROM links ORDER BY addedAt DESC")
    fun getAll(): LiveData<List<Link>>

    @Insert
    suspend fun insert(link: Link)
}