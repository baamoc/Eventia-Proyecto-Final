package com.example.eventia.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.models.Category
import com.example.eventia.models.Event
import com.example.eventia.repositories.EventRepository
import com.example.eventia.utils.toAppError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MapUiState(
    val events: List<Event> = emptyList(),
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Int? = null,
    val selectedEvent: Event? = null,   // marcador tocado → se muestra el resumen abajo
    val isLoading: Boolean = true,
    val error: String? = null
) {
    // Solo eventos con coordenadas válidas y de la categoría elegida
    val visibleEvents: List<Event>
        get() = events.filter { it.hasLocation && (selectedCategoryId == null || it.categoryId == selectedCategoryId) }
}

@HiltViewModel
class MapViewModel @Inject constructor(
    private val eventRepository: EventRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val categories = eventRepository.getCategories()
                val catalog = eventRepository.getEvents(query = "", categoryId = null)
                _uiState.update { it.copy(categories = categories, events = catalog.events, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.toAppError().message) }
            }
        }
    }

    // null = "Todos"
    fun onCategoryClick(categoryId: Int?) {
        _uiState.update { it.copy(selectedCategoryId = categoryId, selectedEvent = null) }
    }

    fun selectEvent(event: Event) = _uiState.update { it.copy(selectedEvent = event) }

    fun clearSelection() = _uiState.update { it.copy(selectedEvent = null) }
}
