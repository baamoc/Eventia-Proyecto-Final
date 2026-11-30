package com.example.eventia.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.eventia.ui.components.EventCard
import com.example.eventia.ui.components.EventImage
import com.example.eventia.ui.components.LoadingView
import com.example.eventia.ui.components.LocationMap
import com.example.eventia.ui.components.MessageView
import com.example.eventia.ui.components.ScreenHeader
import com.example.eventia.utils.openInMaps

@Composable
fun VenueDetailScreen(
    onBack: () -> Unit,
    onEventClick: (Int) -> Unit,
    vm: VenueDetailViewModel = hiltViewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val venue = state.venue
    val error = state.error

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = venue?.name ?: "Lugar", onBack = onBack)
        when {
            state.isLoading -> LoadingView()
            error != null -> MessageView(
                title = "No se pudo abrir el lugar",
                message = error,
                actionText = "Reintentar",
                onAction = vm::loadVenue,
                secondaryText = "Volver",
                onSecondary = onBack
            )
            venue != null -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    EventImage(
                        url = venue.imageUrl,
                        contentDescription = "Imagen de ${venue.name}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                item { InfoRow(Icons.Filled.Place, venue.address.ifBlank { "Dirección no registrada" }) }
                item { InfoRow(Icons.Filled.Info, "Horario: ${venue.openingHours ?: "no registrado"}") }
                if (venue.description.isNotBlank()) {
                    item { Text(venue.description) }
                }
                val lat = venue.lat
                val lng = venue.lng
                if (lat != null && lng != null) {
                    item {
                        LocationMap(
                            lat = lat,
                            lng = lng,
                            title = venue.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { openInMaps(context, venue.lat, venue.lng, venue.name, venue.address) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) { Text("Cómo llegar") }
                }
                item {
                    Text(
                        text = "Próximos eventos aquí",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (state.events.isEmpty()) {
                    item { Text("No hay eventos próximos en este lugar.") }
                }
                // Misma tarjeta que en el catálogo
                items(state.events, key = { it.id }) { event ->
                    EventCard(
                        event = event,
                        onClick = { onEventClick(event.id) },
                        isFavorite = event.id in state.favoriteIds,
                        onFavoriteClick = { vm.toggleFavorite(event) }
                    )
                }
            }
        }
    }
}
