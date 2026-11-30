package com.example.eventia.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.eventia.models.User
import com.example.eventia.ui.components.EventCard
import com.example.eventia.ui.components.LoadingView
import com.example.eventia.ui.components.MessageView
import com.example.eventia.ui.components.ScreenHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onEventClick: (Int) -> Unit,
    onLoginClick: () -> Unit,
    vm: ProfileViewModel = hiltViewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val user = state.user
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    // Cada vez que se entra a la pantalla (o cambia el usuario) recargamos las inscripciones
    LaunchedEffect(user) {
        vm.loadAttendances()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Perfil")

        if (user == null) {
            MessageView(
                title = "No has iniciado sesión",
                message = "Inicia sesión para inscribirte a eventos y ver tus inscripciones. " +
                        "El catálogo, el mapa y los favoritos funcionan sin cuenta.",
                actionText = "Iniciar sesión",
                onAction = onLoginClick
            )
            return@Column
        }

        UserHeader(user)

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Próximas (${state.upcoming.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Pasadas (${state.past.size})") }
            )
        }

        val events = if (selectedTab == 0) state.upcoming else state.past
        val error = state.error
        Box(modifier = Modifier.weight(1f)) {
            when {
                state.isLoading && events.isEmpty() -> LoadingView()
                error != null && events.isEmpty() -> MessageView(
                    title = "No pudimos cargar tus inscripciones",
                    message = error,
                    actionText = "Reintentar",
                    onAction = vm::loadAttendances
                )
                events.isEmpty() -> MessageView(
                    title = "Sin inscripciones",
                    message = if (selectedTab == 0) "Aún no te inscribiste a ningún evento próximo."
                    else "No tienes eventos pasados."
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(events, key = { it.id }) { event ->
                        EventCard(event = event, onClick = { onEventClick(event.id) })
                    }
                }
            }
        }

        OutlinedButton(
            onClick = vm::logout,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(min = 48.dp)
        ) {
            Text("Cerrar sesión")
        }
    }
}

@Composable
private fun UserHeader(user: User) {
    Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = user.name.take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Column(modifier = Modifier.padding(start = 16.dp)) {
            Text(user.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(user.email, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
