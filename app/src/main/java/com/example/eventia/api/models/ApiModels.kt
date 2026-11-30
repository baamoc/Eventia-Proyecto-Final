package com.example.eventia.api.models

// DTOs: tienen la misma forma que el JSON de la API.
// Casi todo es nullable porque la API puede mandar null (imagen, coordenadas, etc.).
// Estos objetos NO llegan a la UI: el repositorio los convierte a modelos de dominio.

data class CategoryDto(
    val id: Int,
    val name: String
)

data class EventVenueDto(
    val id: Int,
    val name: String?,
    val address: String?,
    val lat: Double?,
    val lng: Double?
)

data class EventDto(
    val id: Int,
    val title: String?,
    val summary: String?,
    val description: String?,
    val startsAt: String?,
    val endsAt: String?,
    val category: CategoryDto?,
    val imageUrl: String?,
    val venue: EventVenueDto?,
    val capacity: Int?,
    val availableSpots: Int?,
    val isAttending: Boolean?   // solo viene si mandamos el token
)

data class VenueDto(
    val id: Int,
    val name: String?,
    val address: String?,
    val description: String?,
    val openingHours: String?,
    val imageUrl: String?,
    val lat: Double?,
    val lng: Double?,
    val upcomingEventsCount: Int?
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

data class UserDto(
    val id: Int,
    val name: String,
    val email: String
)

data class AuthResponse(
    val token: String,
    val user: UserDto
)

// Formato de error de la API: { "code": "...", "message": "...", "fields": { "email": ["..."] } }
data class ErrorDto(
    val code: String?,
    val message: String?,
    val fields: Map<String, List<String>>?
)
