package com.example.eventia.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.example.eventia.db.entities.CachedEvent

@Dao
interface CachedEventDao {
    @Query("SELECT * FROM cached_event ORDER BY startsAt")
    suspend fun getAll(): List<CachedEvent>

    @Query("SELECT * FROM cached_event WHERE id = :id")
    suspend fun getById(id: Int): CachedEvent?

    @Upsert
    suspend fun insertAll(events: List<CachedEvent>)

    @Query("DELETE FROM cached_event")
    suspend fun deleteAll()
}
