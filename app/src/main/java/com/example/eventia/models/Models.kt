package com.example.eventia.models

// Modelos de dominio: es lo único que ven los ViewModels y las pantallas.
// Ya vienen "limpios": sin nulls innecesarios y con valores por defecto.

data class Category(
    val id: Int,
    val name: String
)

data class Event(
    val id: Int,
    val title: String,
    val summary: String,
    val description: String,
    val startsAt: String,          // fecha ISO-8601, se formatea en la UI con formatEventDate()
    val categoryId: Int?,
    val categoryName: String,
    val imageUrl: String?,
    val venueId: Int?,
    val venueName: String,
    val venueAddress: String,
    val lat: Double?,
    val lng: Double?,
    val capacity: Int,
    val availableSpots: Int,
    val isAttending: Boolean = false
) {
    // Coordenadas válidas: ninguna es null y están dentro del rango del planeta
    val hasLocation: Boolean
        get() = lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0
}

data class Venue(
    val id: Int,
    val name: String,
    val address: String,
    val description: String,
    val openingHours: String?,
    val imageUrl: String?,
    val lat: Double?,
    val lng: Double?,
    val upcomingEventsCount: Int
)

data class User(
    val name: String,
    val email: String
)

// Resultado del catálogo. Si cachedAt != null, los datos vienen de Room (sin conexión)
// y cachedAt es la hora en que se descargaron.
data class Catalog(
    val events: List<Event>,
    val cachedAt: Long? = null
)
