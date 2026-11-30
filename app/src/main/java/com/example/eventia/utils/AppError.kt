package com.example.eventia.utils

import com.example.eventia.api.models.ErrorDto
import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException

// Error "traducido" para mostrar en pantalla.
// httpCode: 401, 404, 409, 422... o null si fue un problema de red.
// fields: errores por campo del formulario, por ejemplo "email" -> "El correo es obligatorio."
data class AppError(
    val httpCode: Int?,
    val message: String,
    val fields: Map<String, String> = emptyMap()
)

fun Throwable.toAppError(): AppError {
    return when (this) {
        is HttpException -> {
            // El cuerpo del error tiene el formato { code, message, fields }
            val body = try {
                Gson().fromJson(response()?.errorBody()?.string(), ErrorDto::class.java)
            } catch (e: Exception) {
                null
            }
            val fields = body?.fields?.mapValues { it.value.firstOrNull().orEmpty() } ?: emptyMap()
            val message = when (code()) {
                401 -> "Tu sesión expiró. Inicia sesión nuevamente."
                404 -> "Este elemento ya no está disponible."
                in 500..599 -> "El servidor tuvo un problema. Intenta de nuevo."
                else -> body?.message ?: "Ocurrió un error (${code()})."
            }
            AppError(code(), message, fields)
        }
        // IOException = sin Internet o timeout
        is IOException -> AppError(null, "Sin conexión a Internet. Revisa tu red e intenta de nuevo.")
        else -> AppError(null, "Ocurrió un error inesperado.")
    }
}
