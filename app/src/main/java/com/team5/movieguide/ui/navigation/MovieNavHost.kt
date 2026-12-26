package com.team5.movieguide.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.team5.movieguide.MovieGuideApp
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import com.team5.movieguide.presentation.*
import com.team5.movieguide.ui.feed.FeedScreen
import com.team5.movieguide.ui.search.SearchScreen
import com.team5.movieguide.ui.watchlist.WatchlistScreen
import com.team5.movieguide.ui.detail.DetailScreen

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    BottomTab("feed", "Новинки", Icons.Default.Movie),
    BottomTab("search", "Поиск", Icons.Default.Search),
    BottomTab("watchlist", "Буду смотреть", Icons.Default.Bookmark)
)

@Composable
fun MovieNavHost() {
    val app = LocalContext.current.applicationContext as MovieGuideApp
    val repository = app.container.movieRepository
    val factory = remember(repository) { MovieViewModelFactory(repository) }
    val feed: FeedViewModel = viewModel(factory = factory)
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    var searchText by rememberSaveable { mutableStateOf("") }
    val openMovie: (Int) -> Unit = { id ->
        nav.navigate("detail/$id") { launchSingleTop = true }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        bottomBar = {
            if (tabs.any { it.route == route }) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                if (route != tab.route) {
                                    nav.navigate(tab.route) {
                                        popUpTo(nav.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = {
                                Text(tab.label, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "feed",
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
        ) {
            composable("feed") {
                val state by feed.uiState.collectAsStateWithLifecycle()
                val refreshing by feed.isRefreshing.collectAsStateWithLifecycle()
                FeedScreen(state, refreshing, feed::refresh, openMovie, feed::onToggleWatchlist)
            }
            composable("search") {
                val search: SearchViewModel = viewModel(factory = factory)
                LaunchedEffect(search) { search.onQueryChange(searchText) }
                val state by search.uiState.collectAsStateWithLifecycle()
                val saved by remember(repository) {
                    repository.observeWatchlist()
                }.collectAsStateWithLifecycle(initialValue = emptyList())
                val results = remember(state, saved) { withUserData(state, saved) }
                SearchScreen(
                    query = searchText,
                    state = results,
                    onQueryChange = {
                        searchText = it
                        search.onQueryChange(it)
                    },
                    onRetry = {
                        nav.navigate("search") { popUpTo("search") { inclusive = true } }
                    },
                    onMovieClick = openMovie,
                    onToggleWatchlist = feed::onToggleWatchlist
                )
            }
            composable("watchlist") {
                val list: WatchlistViewModel = viewModel(factory = factory)
                val state by list.uiState.collectAsStateWithLifecycle()
                val filter by list.filter.collectAsStateWithLifecycle()
                WatchlistScreen(
                    state, filter, list::onFilterChange, openMovie, list::onToggleWatchlist,
                    onRetry = {
                        nav.navigate("watchlist") { popUpTo("watchlist") { inclusive = true } }
                    }
                )
            }
            composable(
                "detail/{movieId}",
                arguments = listOf(navArgument("movieId") { type = NavType.IntType })
            ) { detailEntry ->
                val id = requireNotNull(detailEntry.arguments).getInt("movieId")
                val detail: DetailViewModel = viewModel(
                    factory = remember(id, repository) { DetailViewModelFactory(id, repository) }
                )
                val state by detail.uiState.collectAsStateWithLifecycle()
                val userState by remember(id, repository) {
                    repository.observeMovieUserState(id)
                }.collectAsStateWithLifecycle(initialValue = null)
                val current = state
                val saved = userState
                val display = if (current is UiState.Success && saved != null) {
                    current.copy(data = current.data.copy(
                        userRating = saved.userRating, isInWatchlist = saved.isInWatchlist
                    ))
                } else current
                DetailScreen(
                    state = display,
                    onBack = { nav.popBackStack() },
                    onRetry = detail::loadDetails,
                    onToggleWatchlist = {
                        if (display is UiState.Success) feed.onToggleWatchlist(display.data)
                    },
                    onRate = detail::onSetUserRating
                )
            }
        }
    }
}

private fun withUserData(state: UiState<List<Movie>>, saved: List<Movie>): UiState<List<Movie>> {
    if (state !is UiState.Success) return state
    val byId = saved.associateBy { it.id }
    return state.copy(data = state.data.map { film ->
        val user = byId[film.id]
        film.copy(isInWatchlist = user?.isInWatchlist == true, userRating = user?.userRating)
    })
}
