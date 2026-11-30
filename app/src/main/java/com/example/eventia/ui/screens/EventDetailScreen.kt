package com.example.eventia.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.eventia.models.Event
import com.example.eventia.ui.components.CategoryBadge
import com.example.eventia.ui.components.EventImage
import com.example.eventia.ui.components.LoadingView
import com.example.eventia.ui.components.LocationMap
import com.example.eventia.ui.components.MessageView
import com.example.eventia.ui.components.ScreenHeader
import com.example.eventia.utils.formatEventDate
import com.example.eventia.utils.openInMaps

@Composable
fun EventDetailScreen(
    onBack: () -> Unit,
    onVenueClick: (Int) -> Unit,
    onLoginClick: () -> Unit,
    vm: EventDetailViewModel = hiltViewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.onMessageShown()
        }
    }

    // Error 409 (sin cupos, ya inscrito, evento empezado)
    state.conflictMessage?.let { message ->
        AlertDialog(
            onDismissRequest = vm::dismissConflict,
            title = { Text("No se pudo completar") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = vm::dismissConflict) { Text("Entendido") } },
            dismissButton = {
                TextButton(onClick = {
                    vm.dismissConflict()
                    onBack()
                }) { Text("Ver otros eventos") }
            }
        )
    }

    val event = state.event
    val error = state.error
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Detalle del evento", onBack = onBack) {
            if (event != null) {
                IconButton(onClick = vm::toggleFavorite) {
                    Icon(
                        imageVector = if (state.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (state.isFavorite) "Quitar de favoritos" else "Agregar a favoritos",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        when {
            state.isLoading -> LoadingView()
            error != null -> MessageView(
                title = "No se pudo abrir el evento",
                message = error,
                actionText = "Reintentar",
                onAction = vm::loadEvent,
                secondaryText = "Volver",
                onSecondary = onBack
            )
            event != null -> EventDetailContent(
                event = event,
                isLoggedIn = state.isLoggedIn,
                isSaving = state.isSaving,
                onVenueClick = onVenueClick,
                onAttendClick = if (state.isLoggedIn) vm::toggleAttendance else onLoginClick,
                onDirectionsClick = {
                    openInMaps(context, event.lat, event.lng, event.venueName, event.venueAddress)
                }
            )
        }
    }
}

@Composable
private fun EventDetailContent(
    event: Event,
    isLoggedIn: Boolean,
    isSaving: Boolean,
    onVenueClick: (Int) -> Unit,
    onAttendClick: () -> Unit,
    onDirectionsClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        EventImage(
            url = event.imageUrl,
            contentDescription = "Imagen de ${event.title}",
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        )
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (event.categoryName.isNotBlank()) CategoryBadge(event.categoryName)
            Text(event.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            InfoRow(Icons.Filled.DateRange, formatEventDate(event.startsAt))

            // Tocar el lugar lleva a su detalle
            val venueId = event.venueId
            InfoRow(
                icon = Icons.Filled.Place,
                text = event.venueName,
                onClick = if (venueId != null) ({ onVenueClick(venueId) }) else null
            )

            // Cupos
            if (event.availableSpots > 0) {
                Text("Cupos: ${event.availableSpots} de ${event.capacity} disponibles")
                if (event.capacity > 0) {
                    LinearProgressIndicator(
                        progress = { 1f - event.availableSpots.toFloat() / event.capacity },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Text("Sin cupos disponibles", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
            if (event.isAttending) {
                Text("Estás inscrito a este evento", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }

            Text("Descripción", style = MaterialTheme.typography.titleMedium)
            Text(event.description.ifBlank { event.summary.ifBlank { "Sin descripción." } })

            Text("Ubicación", style = MaterialTheme.typography.titleMedium)
            val lat = event.lat
            val lng = event.lng
            if (event.hasLocation && lat != null && lng != null) {
                LocationMap(
                    lat = lat,
                    lng = lng,
                    title = event.venueName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Text("Este evento no tiene coordenadas registradas.")
            }
            if (event.venueAddress.isNotBlank()) {
                Text(event.venueAddress, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = onAttendClick,
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    when {
                        !isLoggedIn -> "Inicia sesión para inscribirte"
                        isSaving -> "Enviando..."
                        event.isAttending -> "Cancelar inscripción"
                        else -> "Asistiré"
                    }
                )
            }
            OutlinedButton(
                onClick = onDirectionsClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Cómo llegar")
            }
        }
    }
}

@Composable
fun InfoRow(icon: ImageVector, text: String, onClick: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text = text,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        if (onClick != null) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Ver lugar")
        }
    }
}
