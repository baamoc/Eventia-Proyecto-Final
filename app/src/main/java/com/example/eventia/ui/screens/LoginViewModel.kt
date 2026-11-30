package com.example.eventia.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.repositories.AuthRepository
import com.example.eventia.utils.toAppError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val isRegister: Boolean = false,   // false = iniciar sesión, true = crear cuenta
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
    val success: Boolean = false
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = null) }

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, emailError = null) }

    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, passwordError = null) }

    fun toggleMode() = _uiState.update { LoginUiState(isRegister = !it.isRegister, email = it.email) }

    fun submit() {
        if (!validate()) return
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            try {
                if (state.isRegister) {
                    authRepository.register(state.name.trim(), state.email.trim(), state.password)
                } else {
                    authRepository.login(state.email.trim(), state.password)
                }
                _uiState.update { it.copy(isLoading = false, success = true) }
            } catch (e: Exception) {
                // Errores del servidor (422): se muestran debajo de cada campo
                val error = e.toAppError()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        nameError = error.fields["name"],
                        emailError = error.fields["email"],
                        passwordError = error.fields["password"],
                        generalError = if (error.fields.isEmpty()) error.message else null
                    )
                }
            }
        }
    }

    // Validación local antes de mandar nada al servidor
    private fun validate(): Boolean {
        val state = _uiState.value
        val nameError = if (state.isRegister && state.name.isBlank()) "El nombre es obligatorio" else null
        val emailError = if (!EMAIL_REGEX.matches(state.email.trim())) "Ingresa un correo válido" else null
        val passwordError = if (state.password.length < 8) "Mínimo 8 caracteres" else null
        _uiState.update {
            it.copy(nameError = nameError, emailError = emailError, passwordError = passwordError)
        }
        return nameError == null && emailError == null && passwordError == null
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}
