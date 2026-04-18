package de.schenkei.mobileterminal.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import de.schenkei.mobileterminal.R
import de.schenkei.mobileterminal.ui.hosts.HostsScreen
import de.schenkei.mobileterminal.ui.settings.SettingsScreen
import de.schenkei.mobileterminal.ui.terminal.TerminalScreen
import de.schenkei.mobileterminal.ui.theme_editor.ThemeEditorScreen

sealed class Destination(val route: String) {
    data object Sessions : Destination("sessions")
    data object Hosts : Destination("hosts")
    data object Theme : Destination("theme")
    data object Settings : Destination("settings")
}

@Composable
fun RootNavGraph() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentRoute == Destination.Sessions.route,
                    onClick = { navController.navigateTopLevel(Destination.Sessions.route) },
                    icon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_sessions)) },
                )
                NavigationBarItem(
                    selected = currentRoute == Destination.Hosts.route,
                    onClick = { navController.navigateTopLevel(Destination.Hosts.route) },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_hosts)) },
                )
                NavigationBarItem(
                    selected = currentRoute == Destination.Theme.route,
                    onClick = { navController.navigateTopLevel(Destination.Theme.route) },
                    icon = { Icon(Icons.Default.Palette, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_theme)) },
                )
                NavigationBarItem(
                    selected = currentRoute == Destination.Settings.route,
                    onClick = { navController.navigateTopLevel(Destination.Settings.route) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_settings)) },
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Destination.Sessions.route,
            ) {
                composable(Destination.Sessions.route) { TerminalScreen() }
                composable(Destination.Hosts.route) { HostsScreen() }
                composable(Destination.Theme.route) { ThemeEditorScreen() }
                composable(Destination.Settings.route) { SettingsScreen() }
            }
        }
    }
}

private fun NavController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
