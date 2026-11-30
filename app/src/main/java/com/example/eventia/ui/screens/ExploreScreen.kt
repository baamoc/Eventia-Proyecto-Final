package com.example.eventia.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.eventia.models.Venue
import com.example.eventia.ui.components.EventCard
import com.example.eventia.ui.components.EventImage
import com.example.eventia.ui.components.InfoBanner
import com.example.eventia.ui.components.LoadingView
import com.example.eventia.ui.components.MessageView
import com.example.eventia.ui.components.ScreenHeader
import com.example.eventia.utils.timeAgo

// Pantalla "Explorar" con dos pestañas: Eventos y Lugares
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onEventClick: (Int) -> Unit,
    onVenueClick: (Int) -> Unit,
    onGoToFavorites: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Explorar")
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Eventos") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Lugares") })
        }
        when (selectedTab) {
            0 -> EventListTab(onEventClick = onEventClick, onGoToFavorites = onGoToFavorites)
            else -> VenueListTab(onVenueClick = onVenueClick)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventListTab(
    onEventClick: (Int) -> Unit,
    onGoToFavorites: () -> Unit,
    vm: EventListViewModel = hiltViewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.onMessageShown()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = vm::onQueryChange,
                placeholder = { Text("Buscar eventos...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { vm.onQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = vm::refresh) {
                Icon(Icons.Filled.Refresh, contentDescription = "Actualizar catálogo")
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.categories, key = { it.id }) { category ->
                val selected = state.selectedCategoryId == category.id
                FilterChip(
                    selected = selected,
                    onClick = { vm.onCategoryClick(category.id) },
                    label = { Text(category.name) },
                    leadingIcon = if (selected) {
                        { Icon(Icons.Filled.Check, contentDescription = null) }
                    } else null
                )
            }
        }

        state.cachedAt?.let { InfoBanner("Sin conexión · datos de ${timeAgo(it)}") }
        if (state.isLoading && state.events.isNotEmpty()) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        val error = state.error
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = vm::refresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                state.isLoading && state.events.isEmpty() -> LoadingView()
                error != null -> MessageView(
                    title = "No pudimos cargar los eventos",
                    message = error,
                    actionText = "Reintentar",
                    onAction = vm::retry,
                    secondaryText = "Ver mis favoritos",
                    onSecondary = onGoToFavorites
                )
                state.events.isEmpty() && state.hasFilters -> MessageView(
                    title = "Sin coincidencias",
                    message = "No hay eventos que coincidan con tu búsqueda o filtro.",
                    actionText = "Limpiar filtros",
                    onAction = vm::clearFilters
                )
                state.events.isEmpty() -> MessageView(
                    title = "Sin eventos",
                    message = "Por ahora no hay eventos próximos."
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
}

@Composable
private fun VenueListTab(
    onVenueClick: (Int) -> Unit,
    vm: VenueListViewModel = hiltViewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val error = state.error

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.query,
            onValueChange = vm::onQueryChange,
            placeholder = { Text("Buscar lugares...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
        when {
            state.isLoading -> LoadingView()
            error != null -> MessageView(
                title = "No pudimos cargar los lugares",
                message = error,
                actionText = "Reintentar",
                onAction = vm::loadVenues
            )
            state.filteredVenues.isEmpty() -> MessageView(
                title = "Sin lugares",
                message = "No encontramos lugares con ese nombre."
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.filteredVenues, key = { it.id }) { venue ->
                    VenueCard(venue = venue, onClick = { onVenueClick(venue.id) })
                }
            }
        }
    }
}

@Composable
private fun VenueCard(venue: Venue, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        EventImage(
            url = venue.imageUrl,
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        )
        Box(modifier = Modifier.padding(12.dp)) {
            Column {
                Text(venue.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${venue.address} · ${venue.upcomingEventsCount} eventos próximos",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
