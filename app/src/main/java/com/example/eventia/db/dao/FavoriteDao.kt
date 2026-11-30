package com.example.eventia.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.example.eventia.db.entities.FavoriteEvent
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    // Flow: cada vez que la tabla cambia, Room emite la lista nueva y la UI se actualiza sola
    @Query("SELECT * FROM favorite_event ORDER BY startsAt")
    fun getAll(): Flow<List<FavoriteEvent>>

    @Query("SELECT * FROM favorite_event WHERE id = :id")
    suspend fun getById(id: Int): FavoriteEvent?

    @Upsert
    suspend fun insert(event: FavoriteEvent)

    @Query("DELETE FROM favorite_event WHERE id = :id")
    suspend fun deleteById(id: Int)
}
