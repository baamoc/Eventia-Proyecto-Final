package com.example.eventia.db

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.example.eventia.db.dao.CachedEventDao
import com.example.eventia.db.dao.FavoriteDao
import com.example.eventia.db.entities.CachedEvent
import com.example.eventia.db.entities.FavoriteEvent

@Database(entities = [CachedEvent::class, FavoriteEvent::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cachedEventDao(): CachedEventDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        const val DB_NAME = "eventia-db"
    }
}
