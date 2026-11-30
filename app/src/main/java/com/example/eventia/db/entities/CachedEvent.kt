package com.example.eventia.db.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey

// Copia del último catálogo descargado (para mostrarlo sin Internet)
@Entity(tableName = "cached_event")
data class CachedEvent(
    @PrimaryKey
    val id: Int,
    val title: String,
    val summary: String,
    val description: String,
    val startsAt: String,
    val categoryId: Int?,
    val categoryName: String,
    val imageUrl: String?,
    val venueId: Int?,
    val venueName: String,
    val venueAddress: String,
    val lat: Double?,
    val lng: Double?,
    val capacity: Int,
    val availableSpots: Int
)
