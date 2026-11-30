package com.example.eventia.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.models.Event
import com.example.eventia.models.Venue
import com.example.eventia.repositories.EventRepository
import com.example.eventia.repositories.FavoriteRepository
import com.example.eventia.utils.toAppError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VenueDetailUiState(
    val venue: Venue? = null,
    val events: List<Event> = emptyList(),
    val favoriteIds: Set<Int> = emptySet(),
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class VenueDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val eventRepository: EventRepository,
    private val favoriteRepository: FavoriteRepository
) : ViewModel() {
    private val venueId: Int = savedStateHandle.get<Int>("id") ?: 0

    private val _uiState = MutableStateFlow(VenueDetailUiState())
    val uiState: StateFlow<VenueDetailUiState> = _uiState.asStateFlow()

    init {
        loadVenue()
        viewModelScope.launch {
            favoriteRepository.getFavorites().collect { favorites ->
                _uiState.update { it.copy(favoriteIds = favorites.map { f -> f.id }.toSet()) }
            }
        }
    }

    fun loadVenue() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val venue = eventRepository.getVenue(venueId)
                val events = eventRepository.getVenueEvents(venueId)
                _uiState.update { it.copy(venue = venue, events = events, isLoading = false) }
            } catch (e: Exception) {
                val error = e.toAppError()
                val message = if (error.httpCode == 404) "Este lugar ya no está disponible." else error.message
                _uiState.update { it.copy(isLoading = false, error = message) }
            }
        }
    }

    fun toggleFavorite(event: Event) {
        viewModelScope.launch {
            if (event.id in _uiState.value.favoriteIds) favoriteRepository.removeFavorite(event.id)
            else favoriteRepository.addFavorite(event)
        }
    }
}
