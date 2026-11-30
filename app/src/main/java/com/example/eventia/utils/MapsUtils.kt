package com.example.eventia.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.net.toUri

// Abre Google Maps (u otra app de mapas) para que el usuario vea cómo llegar.
// Nosotros NO calculamos rutas: solo mandamos un Intent "geo:".
fun openInMaps(context: Context, lat: Double?, lng: Double?, name: String, address: String) {
    val uri = when {
        lat != null && lng != null -> "geo:$lat,$lng?q=$lat,$lng(${Uri.encode(name)})"
        address.isNotBlank() -> "geo:0,0?q=${Uri.encode("$name, $address")}"
        else -> {
            Toast.makeText(context, "Este lugar no tiene ubicación registrada", Toast.LENGTH_SHORT).show()
            return
        }
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri.toUri()))
    } catch (e: ActivityNotFoundException) {
        // No hay ninguna app de mapas: avisamos sin cerrar la app
        Toast.makeText(context, "No hay ninguna aplicación de mapas instalada", Toast.LENGTH_LONG).show()
    }
}
