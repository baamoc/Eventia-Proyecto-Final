package com.example.eventia.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.eventia.models.User
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "eventia_prefs")

// Guarda con DataStore: el token y datos del usuario (sesión)
// y la hora de la última descarga del catálogo (para el aviso "datos de hace 2 h").
@Singleton
class SessionStore @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val tokenKey = stringPreferencesKey("token")
    private val nameKey = stringPreferencesKey("user_name")
    private val emailKey = stringPreferencesKey("user_email")
    private val lastUpdateKey = longPreferencesKey("catalog_last_update")

    val token: Flow<String?> = context.dataStore.data.map { it[tokenKey] }

    // null = no hay sesión
    val user: Flow<User?> = context.dataStore.data.map { prefs ->
        if (prefs[tokenKey] == null) null
        else User(name = prefs[nameKey] ?: "", email = prefs[emailKey] ?: "")
    }

    val lastCatalogUpdate: Flow<Long?> = context.dataStore.data.map { it[lastUpdateKey] }

    // Se emite cuando el servidor responde 401 (lo escucha la navegación para ir al login)
    val sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    suspend fun saveSession(token: String, user: User) {
        context.dataStore.edit { prefs ->
            prefs[tokenKey] = token
            prefs[nameKey] = user.name
            prefs[emailKey] = user.email
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(tokenKey)
            prefs.remove(nameKey)
            prefs.remove(emailKey)
        }
    }

    suspend fun saveLastCatalogUpdate(time: Long) {
        context.dataStore.edit { it[lastUpdateKey] = time }
    }
}
