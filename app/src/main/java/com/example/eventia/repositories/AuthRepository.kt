package com.example.eventia.repositories

import com.example.eventia.api.EventiaAPI
import com.example.eventia.api.models.LoginRequest
import com.example.eventia.api.models.RegisterRequest
import com.example.eventia.datastore.SessionStore
import com.example.eventia.models.User
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface AuthRepository {
    val user: Flow<User?>              // null = sin sesión
    val sessionExpired: Flow<Unit>     // emite cuando el servidor respondió 401
    suspend fun login(email: String, password: String)
    suspend fun register(name: String, email: String, password: String)
    suspend fun logout()
}

class AuthRepositoryImpl @Inject constructor(
    private val api: EventiaAPI,
    private val sessionStore: SessionStore
) : AuthRepository {

    override val user: Flow<User?> = sessionStore.user

    override val sessionExpired: Flow<Unit> = sessionStore.sessionExpired

    override suspend fun login(email: String, password: String) {
        val response = api.login(LoginRequest(email, password))
        sessionStore.saveSession(response.token, User(response.user.name, response.user.email))
    }

    override suspend fun register(name: String, email: String, password: String) {
        val response = api.register(RegisterRequest(name, email, password))
        sessionStore.saveSession(response.token, User(response.user.name, response.user.email))
    }

    override suspend fun logout() {
        sessionStore.clearSession()
    }
}
