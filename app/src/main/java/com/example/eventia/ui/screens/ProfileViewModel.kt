package com.example.eventia.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.models.Event
import com.example.eventia.models.User
import com.example.eventia.repositories.AuthRepository
import com.example.eventia.repositories.EventRepository
import com.example.eventia.utils.isUpcoming
import com.example.eventia.utils.toAppError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val user: User? = null,             // null = sin sesión
    val upcoming: List<Event> = emptyList(),
    val past: List<Event> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val eventRepository: EventRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.user.collect { user ->
                _uiState.update {
                    if (user == null) ProfileUiState() else it.copy(user = user)
                }
            }
        }
    }

    // Se llama cada vez que se abre la pantalla, así aparece lo último en lo que se inscribió
    fun loadAttendances() {
        if (_uiState.value.user == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val events = eventRepository.getMyAttendances()
                _uiState.update {
                    it.copy(
                        upcoming = events.filter { e -> isUpcoming(e.startsAt) },
                        past = events.filterNot { e -> isUpcoming(e.startsAt) },
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.toAppError().message) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }
}
