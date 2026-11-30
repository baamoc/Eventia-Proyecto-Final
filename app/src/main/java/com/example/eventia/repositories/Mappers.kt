package com.example.eventia.repositories

import com.example.eventia.api.models.EventDto
import com.example.eventia.api.models.VenueDto
import com.example.eventia.db.entities.CachedEvent
import com.example.eventia.db.entities.FavoriteEvent
import com.example.eventia.models.Event
import com.example.eventia.models.Venue

// Conversiones entre DTO (API), entidades (Room) y modelos de dominio (UI).
// Aquí se ponen los valores por defecto cuando la API manda null.

fun EventDto.toEvent() = Event(
    id = id,
    title = title ?: "Evento sin nombre",
    summary = summary ?: "",
    description = description ?: "",
    startsAt = startsAt ?: "",
    categoryId = category?.id,
    categoryName = category?.name ?: "",
    imageUrl = imageUrl,
    venueId = venue?.id,
    venueName = venue?.name ?: "Lugar por confirmar",
    venueAddress = venue?.address ?: "",
    lat = venue?.lat,
    lng = venue?.lng,
    capacity = capacity ?: 0,
    availableSpots = availableSpots ?: 0,
    isAttending = isAttending ?: false
)

fun VenueDto.toVenue() = Venue(
    id = id,
    name = name ?: "Lugar sin nombre",
    address = address ?: "",
    description = description ?: "",
    openingHours = openingHours,
    imageUrl = imageUrl,
    lat = lat,
    lng = lng,
    upcomingEventsCount = upcomingEventsCount ?: 0
)

fun Event.toCachedEvent() = CachedEvent(
    id, title, summary, description, startsAt, categoryId, categoryName, imageUrl,
    venueId, venueName, venueAddress, lat, lng, capacity, availableSpots
)

fun CachedEvent.toEvent() = Event(
    id, title, summary, description, startsAt, categoryId, categoryName, imageUrl,
    venueId, venueName, venueAddress, lat, lng, capacity, availableSpots
)

fun Event.toFavoriteEvent() = FavoriteEvent(
    id, title, summary, description, startsAt, categoryId, categoryName, imageUrl,
    venueId, venueName, venueAddress, lat, lng, capacity, availableSpots
)

fun FavoriteEvent.toEvent() = Event(
    id, title, summary, description, startsAt, categoryId, categoryName, imageUrl,
    venueId, venueName, venueAddress, lat, lng, capacity, availableSpots
)
