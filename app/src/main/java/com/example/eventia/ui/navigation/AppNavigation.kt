package com.example.eventia.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.eventia.ui.components.InfoBanner
import com.example.eventia.ui.components.LoadingView
import com.example.eventia.ui.screens.EventDetailScreen
import com.example.eventia.ui.screens.ExploreScreen
import com.example.eventia.ui.screens.FavoritesScreen
import com.example.eventia.ui.screens.LoginScreen
import com.example.eventia.ui.screens.MapScreen
import com.example.eventia.ui.screens.ProfileScreen
import com.example.eventia.ui.screens.VenueDetailScreen

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val EXPLORE = "explore"
    const val MAP = "map"
    const val FAVORITES = "favorites"
    const val PROFILE = "profile"
    const val EVENT_DETAIL = "event/{id}"
    const val VENUE_DETAIL = "venue/{id}"

    fun eventDetail(id: Int) = "event/$id"
    fun venueDetail(id: Int) = "venue/$id"
}

private data class BottomItem(val route: String, val label: String, val icon: ImageVector)

private val bottomItems = listOf(
    BottomItem(Routes.EXPLORE, "Explorar", Icons.Filled.Search),
    BottomItem(Routes.MAP, "Mapa", Icons.Filled.Place),
    BottomItem(Routes.FAVORITES, "Favoritos", Icons.Filled.Favorite),
    BottomItem(Routes.PROFILE, "Perfil", Icons.Filled.Person)
)

// Cambiar de pestaña de la barra inferior sin apilar pantallas y recordando su estado
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(Routes.EXPLORE) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    vm: MainViewModel = hiltViewModel()
) {
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val context = LocalContext.current

    // El servidor respondió 401: la sesión ya se borró, mandamos al login sin cerrar la app
    LaunchedEffect(Unit) {
        vm.sessionExpired.collect {
            Toast.makeText(context, "Tu sesión expiró. Inicia sesión nuevamente.", Toast.LENGTH_LONG).show()
            navController.navigate(Routes.LOGIN) { launchSingleTop = true }
        }
    }

    Scaffold(
        bottomBar = {
            if (bottomItems.any { it.route == currentRoute }) {
                NavigationBar {
                    bottomItems.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = { navController.navigateToTab(item.route) },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            if (!isOnline) {
                InfoBanner("Sin conexión a Internet · se muestran los datos guardados")
            }
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH,
                modifier = Modifier.weight(1f)
            ) {
                // Splash: si hay sesión guardada va directo al catálogo, si no al login
                composable(Routes.SPLASH) {
                    LaunchedEffect(Unit) {
                        val next = if (vm.hasSession()) Routes.EXPLORE else Routes.LOGIN
                        navController.navigate(next) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                    LoadingView()
                }
                composable(Routes.LOGIN) {
                    LoginScreen(
                        onDone = {
                            // Si vinimos desde otra pantalla (ej. el detalle), volvemos a ella
                            if (navController.previousBackStackEntry != null) {
                                navController.popBackStack()
                            } else {
                                navController.navigate(Routes.EXPLORE) {
                                    popUpTo(Routes.LOGIN) { inclusive = true }
                                }
                            }
                        }
                    )
                }
                composable(Routes.EXPLORE) {
                    ExploreScreen(
                        onEventClick = { navController.navigate(Routes.eventDetail(it)) },
                        onVenueClick = { navController.navigate(Routes.venueDetail(it)) },
                        onGoToFavorites = { navController.navigateToTab(Routes.FAVORITES) }
                    )
                }
                composable(Routes.MAP) {
                    MapScreen(onEventClick = { navController.navigate(Routes.eventDetail(it)) })
                }
                composable(Routes.FAVORITES) {
                    FavoritesScreen(onEventClick = { navController.navigate(Routes.eventDetail(it)) })
                }
                composable(Routes.PROFILE) {
                    ProfileScreen(
                        onEventClick = { navController.navigate(Routes.eventDetail(it)) },
                        onLoginClick = { navController.navigate(Routes.LOGIN) }
                    )
                }
                composable(
                    route = Routes.EVENT_DETAIL,
                    arguments = listOf(navArgument("id") { type = NavType.IntType })
                ) {
                    EventDetailScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onVenueClick = { navController.navigate(Routes.venueDetail(it)) },
                        onLoginClick = { navController.navigate(Routes.LOGIN) }
                    )
                }
                composable(
                    route = Routes.VENUE_DETAIL,
                    arguments = listOf(navArgument("id") { type = NavType.IntType })
                ) {
                    VenueDetailScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onEventClick = { navController.navigate(Routes.eventDetail(it)) }
                    )
                }
            }
        }
    }
}
