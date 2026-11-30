package com.example.eventia.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.eventia.ui.components.CategoryBadge
import com.example.eventia.ui.components.ScreenHeader
import com.example.eventia.utils.formatEventDate
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState

// Centro inicial del mapa (los eventos de la API están en Cochabamba)
private val START_POSITION = LatLng(-17.3935, -66.157)

@Composable
fun MapScreen(
    onEventClick: (Int) -> Unit,
    vm: MapViewModel = hiltViewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(START_POSITION, 13f)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Mapa")

        // Filtro por categoría: "Todos" + una chip por categoría
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = state.selectedCategoryId == null,
                    onClick = { vm.onCategoryClick(null) },
                    label = { Text("Todos") }
                )
            }
            items(state.categories, key = { it.id }) { category ->
                FilterChip(
                    selected = state.selectedCategoryId == category.id,
                    onClick = { vm.onCategoryClick(category.id) },
                    label = { Text(category.name) }
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                onMapClick = { vm.clearSelection() }
            ) {
                state.visibleEvents.forEach { event ->
                    Marker(
                        state = rememberMarkerState(
                            key = event.id.toString(),
                            position = LatLng(event.lat ?: 0.0, event.lng ?: 0.0)
                        ),
                        title = event.title,
                        onClick = {
                            vm.selectEvent(event)
                            false // false = el mapa también centra el marcador
                        }
                    )
                }
            }

            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            state.error?.let { error ->
                Card(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(error)
                        TextButton(onClick = vm::loadData) { Text("Reintentar") }
                    }
                }
            }

            // Hoja de resumen del evento seleccionado
            state.selectedEvent?.let { event ->
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (event.categoryName.isNotBlank()) CategoryBadge(event.categoryName)
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatEventDate(event.startsAt)} · ${event.venueName}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = { onEventClick(event.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) { Text("Ver detalle") }
                    }
                }
            }
        }
    }
}
