package com.example.eventia.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.models.Venue
import com.example.eventia.repositories.EventRepository
import com.example.eventia.utils.toAppError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VenueListUiState(
    val venues: List<Venue> = emptyList(),
    val query: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
) {
    // La búsqueda de lugares se hace en el teléfono (son pocos)
    val filteredVenues: List<Venue>
        get() = venues.filter { it.name.contains(query.trim(), ignoreCase = true) }
}

@HiltViewModel
class VenueListViewModel @Inject constructor(
    private val eventRepository: EventRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(VenueListUiState())
    val uiState: StateFlow<VenueListUiState> = _uiState.asStateFlow()

    init {
        loadVenues()
    }

    fun onQueryChange(text: String) = _uiState.update { it.copy(query = text) }

    fun loadVenues() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val venues = eventRepository.getVenues()
                _uiState.update { it.copy(venues = venues, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.toAppError().message) }
            }
        }
    }
}
