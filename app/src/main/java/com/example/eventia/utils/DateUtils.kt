package com.example.eventia.utils

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.forLanguageTag("es"))

// "2026-11-14T20:00:00-04:00" → "vie 14 nov · 20:00" en la zona horaria del teléfono
fun formatEventDate(isoDate: String): String {
    return try {
        OffsetDateTime.parse(isoDate)
            .atZoneSameInstant(ZoneId.systemDefault())
            .format(dateFormatter)
    } catch (e: Exception) {
        "Fecha por confirmar"
    }
}

// true si el evento todavía no empezó
fun isUpcoming(isoDate: String): Boolean {
    return try {
        OffsetDateTime.parse(isoDate).isAfter(OffsetDateTime.now())
    } catch (e: Exception) {
        true // si la fecha viene mal, mejor mostrarlo que esconderlo
    }
}

// Para el aviso "Sin conexión · datos de hace 2 h"
fun timeAgo(millis: Long): String {
    val minutes = (System.currentTimeMillis() - millis) / 60_000
    return when {
        minutes < 1 -> "hace un momento"
        minutes < 60 -> "hace $minutes min"
        minutes < 60 * 24 -> "hace ${minutes / 60} h"
        else -> "hace ${minutes / (60 * 24)} días"
    }
}
