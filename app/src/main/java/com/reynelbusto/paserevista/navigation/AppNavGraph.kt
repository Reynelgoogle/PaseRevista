package com.reynelbusto.paserevista.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ViewKanban
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.reynelbusto.paserevista.di.AppContainer
import com.reynelbusto.paserevista.presentation.agenda.AgendaScreen
import com.reynelbusto.paserevista.presentation.board.BoardScreen
import com.reynelbusto.paserevista.presentation.camas.CamasScreen
import com.reynelbusto.paserevista.presentation.more.MoreScreen
import com.reynelbusto.paserevista.presentation.theme.ClinicalStable
import com.reynelbusto.paserevista.presentation.theme.MapsBlue
import com.reynelbusto.paserevista.presentation.theme.PaseRevistaPrimary
import com.reynelbusto.paserevista.presentation.theme.TextSecondary

private data class BottomDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    /** Color de identidad fija del destino (mockup). */
    val color: Color,
)

private val BOTTOM_DESTINATIONS = listOf(
    BottomDestination(Routes.CAMAS, "Camas", Icons.Filled.Home, PaseRevistaPrimary),
    BottomDestination(Routes.AGENDA, "Agenda", Icons.Filled.DateRange, ClinicalStable),
    BottomDestination(Routes.BOARD, "Pizarra", Icons.Filled.ViewKanban, MapsBlue),
    BottomDestination(Routes.MORE, "Más", Icons.Filled.MoreVert, TextSecondary),
)

/** Navegación principal: 4 destinos con barra inferior Material 3. */
@Composable
fun AppNavGraph(
    container: AppContainer,
    /** Deep link del widget rápido: esta tarjeta arranca expandida. */
    initialExpandedCardId: String? = null,
) {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = {
            NavigationBar {
                val backStack by navController.currentBackStackEntryAsState()
                val current = backStack?.destination
                BOTTOM_DESTINATIONS.forEach { dest ->
                    val selected = current?.hierarchy?.any { it.route == dest.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = dest.color,
                            selectedTextColor = dest.color,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.CAMAS,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.CAMAS) {
                CamasScreen(
                    container = container,
                    initialExpandedCardId = initialExpandedCardId,
                )
            }
            composable(Routes.BOARD) { BoardScreen(container = container) }
            composable(Routes.AGENDA) { AgendaScreen(container = container) }
            composable(Routes.MORE) { MoreScreen(container = container) }
        }
    }
}
