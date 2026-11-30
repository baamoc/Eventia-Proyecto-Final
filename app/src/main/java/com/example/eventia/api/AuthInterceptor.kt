package com.example.eventia.api

import com.example.eventia.datastore.SessionStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

// Se ejecuta en CADA petición de Retrofit:
// 1. agrega "Authorization: Bearer <token>" si hay sesión guardada
// 2. si el servidor responde 401, borra la sesión y avisa a la app para ir al login
class AuthInterceptor @Inject constructor(
    private val sessionStore: SessionStore
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        // OkHttp corre en un hilo de fondo, así que runBlocking aquí no bloquea la UI
        val token = runBlocking { sessionStore.token.first() }

        val requestBuilder = chain.request().newBuilder()
            .header("Accept", "application/json")
        if (token != null) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        val response = chain.proceed(requestBuilder.build())

        if (response.code == 401 && token != null) {
            runBlocking { sessionStore.clearSession() }
            sessionStore.sessionExpired.tryEmit(Unit)
        }
        return response
    }
}
