package com.example.eventia.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.models.Category
import com.example.eventia.models.Event
import com.example.eventia.repositories.EventRepository
import com.example.eventia.repositories.FavoriteRepository
import com.example.eventia.utils.NetworkMonitor
import com.example.eventia.utils.toAppError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

data class EventListUiState(
    val events: List<Event> = emptyList(),
    val categories: List<Category> = emptyList(),
    val favoriteIds: Set<Int> = emptySet(),
    val query: String = "",
    val selectedCategoryId: Int? = null,
    val isLoading: Boolean = false,      // primera carga o cambio de filtro
    val isRefreshing: Boolean = false,   // "deslizar para actualizar"
    val error: String? = null,           // error a pantalla completa (cuando no hay nada que mostrar)
    val cachedAt: Long? = null,          // != null → se están mostrando datos guardados
    val message: String? = null          // mensaje corto que no bloquea (Toast)
) {
    val hasFilters: Boolean get() = query.isNotBlank() || selectedCategoryId != null
}

@HiltViewModel
class EventListViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val favoriteRepository: FavoriteRepository,
    networkMonitor: NetworkMonitor
) : ViewModel() {
    private val _uiState = MutableStateFlow(EventListUiState())
    val uiState: StateFlow<EventListUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadCategories()
        loadEvents()
        viewModelScope.launch {
            favoriteRepository.getFavorites().collect { favorites ->
                _uiState.update { it.copy(favoriteIds = favorites.map { f -> f.id }.toSet()) }
            }
        }
        // Al volver Internet, si estamos mostrando el caché, actualizamos solos
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                if (online && _uiState.value.cachedAt != null) {
                    if (_uiState.value.categories.isEmpty()) loadCategories()
                    loadEvents(isRefresh = true)
                }
            }
        }
    }

    fun onQueryChange(text: String) {
        _uiState.update { it.copy(query = text) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            delay(300) // esperamos a que el usuario deje de escribir (si escribe otra letra, se cancela)
            fetchEvents(isRefresh = false)
        }
    }

    // Tocar la categoría elegida otra vez la quita
    fun onCategoryClick(categoryId: Int) {
        _uiState.update {
            it.copy(selectedCategoryId = if (it.selectedCategoryId == categoryId) null else categoryId)
        }
        loadEvents()
    }

    fun clearFilters() {
        _uiState.update { it.copy(query = "", selectedCategoryId = null) }
        loadEvents()
    }

    fun refresh() = loadEvents(isRefresh = true)

    fun retry() {
        if (_uiState.value.categories.isEmpty()) loadCategories()
        loadEvents()
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    fun toggleFavorite(event: Event) {
        viewModelScope.launch {
            if (event.id in _uiState.value.favoriteIds) {
                favoriteRepository.removeFavorite(event.id)
            } else {
                favoriteRepository.addFavorite(event)
            }
        }
    }

    private fun loadCategories() {
        viewModelScope.launch {
            try {
                val categories = eventRepository.getCategories()
                _uiState.update { it.copy(categories = categories) }
            } catch (e: Exception) {
                e.printStackTrace() // sin categorías la lista igual funciona
            }
        }
    }

    private fun loadEvents(isRefresh: Boolean = false) {
        loadJob?.cancel() // si había una carga anterior, la descartamos
        loadJob = viewModelScope.launch { fetchEvents(isRefresh) }
    }

    private suspend fun fetchEvents(isRefresh: Boolean) {
        _uiState.update { it.copy(isLoading = !isRefresh, isRefreshing = isRefresh, error = null) }
        try {
            val state = _uiState.value
            val catalog = eventRepository.getEvents(state.query, state.selectedCategoryId)
            _uiState.update {
                it.copy(
                    events = catalog.events,
                    cachedAt = catalog.cachedAt,
                    isLoading = false,
                    isRefreshing = false,
                    message = if (isRefresh && catalog.cachedAt != null) "No se pudo actualizar: estás sin conexión" else null
                )
            }
        } catch (e: CancellationException) {
            throw e // la carga fue reemplazada por otra más nueva, no es un error
        } catch (e: Exception) {
            val message = e.toAppError().message
            _uiState.update {
                if (it.events.isEmpty()) {
                    it.copy(isLoading = false, isRefreshing = false, error = message)
                } else {
                    // Ya había datos: se mantienen y solo avisamos
                    it.copy(isLoading = false, isRefreshing = false, message = message)
                }
            }
        }
    }
}
