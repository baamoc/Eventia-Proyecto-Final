package com.example.eventia.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.models.Event
import com.example.eventia.repositories.AuthRepository
import com.example.eventia.repositories.EventRepository
import com.example.eventia.repositories.FavoriteRepository
import com.example.eventia.utils.toAppError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EventDetailUiState(
    val event: Event? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val isFavorite: Boolean = false,
    val isLoggedIn: Boolean = false,
    val isSaving: Boolean = false,          // inscribiendo o cancelando
    val conflictMessage: String? = null,    // error 409 → se muestra en un diálogo
    val message: String? = null             // mensaje corto (Toast)
)

@HiltViewModel
class EventDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val eventRepository: EventRepository,
    private val favoriteRepository: FavoriteRepository,
    authRepository: AuthRepository
) : ViewModel() {
    // El id llega como argumento de la ruta "event/{id}"
    private val eventId: Int = savedStateHandle.get<Int>("id") ?: 0

    private val _uiState = MutableStateFlow(EventDetailUiState())
    val uiState: StateFlow<EventDetailUiState> = _uiState.asStateFlow()

    init {
        // Se carga al abrir y otra vez cuando el usuario inicia o cierra sesión
        // (así, al volver del login, ya sabemos si está inscrito)
        viewModelScope.launch {
            authRepository.user.map { it != null }.distinctUntilChanged().collect { loggedIn ->
                _uiState.update { it.copy(isLoggedIn = loggedIn) }
                loadEvent()
            }
        }
        viewModelScope.launch {
            favoriteRepository.getFavorites().collect { favorites ->
                _uiState.update { it.copy(isFavorite = favorites.any { f -> f.id == eventId }) }
            }
        }
    }

    fun loadEvent() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.event == null, error = null) }
            try {
                val event = eventRepository.getEvent(eventId)
                _uiState.update { it.copy(event = event, isLoading = false) }
            } catch (e: Exception) {
                val error = e.toAppError()
                val message = if (error.httpCode == 404) "Este evento ya no está disponible." else error.message
                _uiState.update {
                    if (it.event == null) it.copy(isLoading = false, error = message)
                    else it.copy(isLoading = false, message = message)
                }
            }
        }
    }

    fun toggleFavorite() {
        val event = _uiState.value.event ?: return
        viewModelScope.launch {
            if (_uiState.value.isFavorite) favoriteRepository.removeFavorite(event.id)
            else favoriteRepository.addFavorite(event)
        }
    }

    fun toggleAttendance() {
        val event = _uiState.value.event ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                // La API devuelve el evento actualizado: así los cupos cambian al instante
                val updated = if (event.isAttending) {
                    eventRepository.cancelAttendance(event.id)
                } else {
                    eventRepository.attend(event.id)
                }
                _uiState.update {
                    it.copy(
                        event = updated,
                        isSaving = false,
                        message = if (updated.isAttending) "¡Listo! Te inscribiste al evento" else "Cancelaste tu inscripción"
                    )
                }
            } catch (e: Exception) {
                val error = e.toAppError()
                if (error.httpCode == 409) {
                    // Sin cupos / ya inscrito / el evento ya empezó → diálogo y refrescamos el detalle
                    _uiState.update { it.copy(isSaving = false, conflictMessage = error.message) }
                    loadEvent()
                } else {
                    _uiState.update { it.copy(isSaving = false, message = error.message) }
                }
            }
        }
    }

    fun dismissConflict() = _uiState.update { it.copy(conflictMessage = null) }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
