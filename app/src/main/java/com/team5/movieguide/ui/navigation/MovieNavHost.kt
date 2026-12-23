package com.team5.movieguide.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Стартовая навигация приложения (3 вкладки).
 * TODO (Участник 1 - UI): заменить заглушки на реальные экраны Новинок, Поиска,
 * «Буду смотреть» и добавить экран деталей фильма с выбором личной оценки (1–10).
 */
@Composable
fun MovieNavHost() {
    val navController = rememberNavController()
    val tabs = listOf(
        BottomTab("feed", "Новинки", Icons.Default.Movie),
        BottomTab("search", "Поиск", Icons.Default.Search),
        BottomTab("watchlist", "Буду смотреть", Icons.Default.Bookmark)
    )
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "feed",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("feed") { PlaceholderScreen("Лента новинок (TODO: Участник 1 - UI)") }
            composable("search") { PlaceholderScreen("Поиск с debounce (TODO: Участник 1 - UI)") }
            composable("watchlist") { PlaceholderScreen("Буду смотреть и оценки (TODO: Участник 1 - UI)") }
        }
    }
}

@Composable
private fun PlaceholderScreen(text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text)
    }
}
