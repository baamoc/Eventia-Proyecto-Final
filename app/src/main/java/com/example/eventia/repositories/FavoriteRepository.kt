package com.example.eventia.repositories

import com.example.eventia.db.AppDatabase
import com.example.eventia.models.Event
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

// Los favoritos solo viven en Room: funcionan con o sin Internet.
interface FavoriteRepository {
    fun getFavorites(): Flow<List<Event>>
    suspend fun addFavorite(event: Event)
    suspend fun removeFavorite(eventId: Int)
}

class FavoriteRepositoryImpl @Inject constructor(
    private val db: AppDatabase
) : FavoriteRepository {

    override fun getFavorites(): Flow<List<Event>> =
        db.favoriteDao().getAll().map { list -> list.map { it.toEvent() } }

    override suspend fun addFavorite(event: Event) {
        db.favoriteDao().insert(event.toFavoriteEvent())
    }

    override suspend fun removeFavorite(eventId: Int) {
        db.favoriteDao().deleteById(eventId)
    }
}
