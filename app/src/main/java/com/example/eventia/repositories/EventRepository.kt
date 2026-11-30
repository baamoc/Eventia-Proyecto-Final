package com.example.eventia.repositories

import com.example.eventia.api.EventiaAPI
import com.example.eventia.datastore.SessionStore
import com.example.eventia.db.AppDatabase
import com.example.eventia.models.Catalog
import com.example.eventia.models.Category
import com.example.eventia.models.Event
import com.example.eventia.models.Venue
import com.example.eventia.utils.isUpcoming
import kotlinx.coroutines.flow.first
import java.io.IOException
import javax.inject.Inject

// Los ViewModels solo conocen esta interfaz, no saben si los datos vienen de Retrofit o de Room.
interface EventRepository {
    suspend fun getCategories(): List<Category>
    suspend fun getEvents(query: String, categoryId: Int?): Catalog
    suspend fun getEvent(id: Int): Event
    suspend fun attend(eventId: Int): Event
    suspend fun cancelAttendance(eventId: Int): Event
    suspend fun getMyAttendances(): List<Event>
    suspend fun getVenues(): List<Venue>
    suspend fun getVenue(id: Int): Venue
    suspend fun getVenueEvents(venueId: Int): List<Event>
}

class EventRepositoryImpl @Inject constructor(
    private val api: EventiaAPI,
    private val db: AppDatabase,
    private val sessionStore: SessionStore
) : EventRepository {

    override suspend fun getCategories(): List<Category> {
        return try {
            api.getCategories().map { Category(it.id, it.name) }
        } catch (e: IOException) {
            // Sin conexión: sacamos las categorías de los eventos guardados en el caché
            db.cachedEventDao().getAll()
                .mapNotNull { event -> event.categoryId?.let { Category(it, event.categoryName) } }
                .distinct()
        }
    }

    // Aquí se decide la fuente de datos: primero la API; si no hay Internet, el caché de Room.
    override suspend fun getEvents(query: String, categoryId: Int?): Catalog {
        return try {
            val events = api.getEvents(query.ifBlank { null }, categoryId).map { it.toEvent() }

            // Solo guardamos en caché el catálogo completo (sin búsqueda ni filtro)
            if (query.isBlank() && categoryId == null) {
                db.cachedEventDao().deleteAll()
                db.cachedEventDao().insertAll(events.map { it.toCachedEvent() })
                sessionStore.saveLastCatalogUpdate(System.currentTimeMillis())
            }
            Catalog(events.filter { isUpcoming(it.startsAt) })
        } catch (e: IOException) {
            val cached = db.cachedEventDao().getAll().map { it.toEvent() }
            if (cached.isEmpty()) throw e  // no hay nada guardado → la pantalla muestra el error

            // Aplicamos la búsqueda y el filtro a mano sobre los datos guardados
            val filtered = cached.filter { event ->
                isUpcoming(event.startsAt) &&
                        event.title.contains(query.trim(), ignoreCase = true) &&
                        (categoryId == null || event.categoryId == categoryId)
            }
            Catalog(filtered, cachedAt = sessionStore.lastCatalogUpdate.first() ?: 0L)
        }
    }

    override suspend fun getEvent(id: Int): Event {
        return try {
            api.getEvent(id).toEvent()
        } catch (e: IOException) {
            // Sin conexión: buscamos el evento en favoritos y luego en el caché
            db.favoriteDao().getById(id)?.toEvent()
                ?: db.cachedEventDao().getById(id)?.toEvent()
                ?: throw e
        }
    }

    override suspend fun attend(eventId: Int): Event = api.attend(eventId).toEvent()

    override suspend fun cancelAttendance(eventId: Int): Event = api.cancelAttendance(eventId).toEvent()

    override suspend fun getMyAttendances(): List<Event> = api.getMyAttendances().map { it.toEvent() }

    override suspend fun getVenues(): List<Venue> = api.getVenues().map { it.toVenue() }

    override suspend fun getVenue(id: Int): Venue = api.getVenue(id).toVenue()

    override suspend fun getVenueEvents(venueId: Int): List<Event> =
        api.getVenueEvents(venueId).map { it.toEvent() }.filter { isUpcoming(it.startsAt) }
}
