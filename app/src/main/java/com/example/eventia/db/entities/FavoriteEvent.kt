package com.example.eventia.db.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey

// Eventos favoritos. Se guarda el evento completo para poder ver su detalle sin Internet.
// Es una tabla aparte del caché porque el caché se borra en cada actualización y los favoritos no.
@Entity(tableName = "favorite_event")
data class FavoriteEvent(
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
