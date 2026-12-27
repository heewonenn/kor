package com.team5.movieguide.ui.navigation

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkspacePremium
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
import com.team5.movieguide.data.streaming.StreamingCatalog
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import com.team5.movieguide.presentation.*
import com.team5.movieguide.ui.account.AccountScreen
import com.team5.movieguide.ui.detail.DetailScreen
import com.team5.movieguide.ui.feed.FeedScreen
import com.team5.movieguide.ui.player.PlayerScreen
import com.team5.movieguide.ui.search.SearchScreen
import com.team5.movieguide.ui.subscriptions.SubscriptionsScreen
import com.team5.movieguide.ui.watchlist.WatchlistScreen
import com.team5.movieguide.ui.watchparty.WatchPartyScreen

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    BottomTab("feed", "Новинки", Icons.Default.Movie),
    BottomTab("search", "Поиск", Icons.Default.Search),
    BottomTab("watchlist", "Моё", Icons.Default.Bookmark),
    BottomTab("subscriptions", "Подписки", Icons.Default.WorkspacePremium),
    BottomTab("account", "Аккаунт", Icons.Default.Person)
)

@Composable
fun MovieNavHost() {
    val app = LocalContext.current.applicationContext as MovieGuideApp
    val repository = app.container.movieRepository
    val downloadManager = app.container.downloadManager
    val factory = remember(repository) { MovieViewModelFactory(repository) }
    val feed: FeedViewModel = viewModel(factory = factory)
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    var searchText by rememberSaveable { mutableStateOf("") }

    val openMovie: (Int) -> Unit = { id ->
        nav.navigate("detail/$id") { launchSingleTop = true }
    }
    val openPlayer: (Int, String, String?, Int) -> Unit = { id, title, poster, ep ->
        val encodedTitle = Uri.encode(title)
        val encodedPoster = Uri.encode(poster.orEmpty())
        nav.navigate("player/$id?title=$encodedTitle&poster=$encodedPoster&episode=$ep") {
            launchSingleTop = true
        }
    }
    val openWatchParty: (Int, String) -> Unit = { id, title ->
        val encodedTitle = Uri.encode(title)
        nav.navigate("watchparty/$id?title=$encodedTitle") { launchSingleTop = true }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        bottomBar = {
            if (tabs.any { it.route == route }) {
                KorNavigation(route) { tabRoute ->
                    if (route != tabRoute) {
                        nav.navigate(tabRoute) {
                            popUpTo(nav.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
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
            composable("subscriptions") {
                SubscriptionsScreen()
            }
            composable("account") {
                val downloads by downloadManager.downloads.collectAsStateWithLifecycle()
                AccountScreen(
                    onOpenSubscriptions = {
                        nav.navigate("subscriptions") {
                            popUpTo(nav.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenWatchParty = { openWatchParty(258687, "Интерстеллар") },
                    onPlayDownloaded = { movieId, epIdx ->
                        val entryItem = downloads[downloadManager.keyFor(movieId, epIdx)]
                        openPlayer(movieId, entryItem?.movieTitle ?: "Фильм", entryItem?.posterUrl, epIdx)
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
                val downloads by downloadManager.downloads.collectAsStateWithLifecycle()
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
                    onRate = detail::onSetUserRating,
                    downloadEntry = downloads[downloadManager.keyFor(id, 0)],
                    onWatchClick = { movie -> openPlayer(movie.id, movie.title, movie.posterUrl, 0) },
                    onDownloadClick = { movie ->
                        val firstEp = StreamingCatalog.episodesFor(movie.id, movie.title).first()
                        downloadManager.startDownload(movie.id, movie.title, movie.posterUrl, firstEp)
                    },
                    onWatchPartyClick = { movie -> openWatchParty(movie.id, movie.title) }
                )
            }
            composable(
                "player/{movieId}?title={title}&poster={poster}&episode={episode}",
                arguments = listOf(
                    navArgument("movieId") { type = NavType.IntType },
                    navArgument("title") { type = NavType.StringType; defaultValue = "Фильм" },
                    navArgument("poster") { type = NavType.StringType; defaultValue = "" },
                    navArgument("episode") { type = NavType.IntType; defaultValue = 0 }
                )
            ) { backStack ->
                val args = requireNotNull(backStack.arguments)
                val id = args.getInt("movieId")
                val title = args.getString("title") ?: "Фильм"
                val poster = args.getString("poster")?.ifBlank { null }
                val ep = args.getInt("episode")
                PlayerScreen(
                    movieId = id,
                    movieTitle = title,
                    posterUrl = poster,
                    initialEpisodeIndex = ep,
                    onBack = { nav.popBackStack() },
                    onOpenWatchParty = { movieId -> openWatchParty(movieId, title) }
                )
            }
            composable(
                "watchparty/{movieId}?title={title}",
                arguments = listOf(
                    navArgument("movieId") { type = NavType.IntType },
                    navArgument("title") { type = NavType.StringType; defaultValue = "Совместный просмотр" }
                )
            ) { backStack ->
                val args = requireNotNull(backStack.arguments)
                val id = args.getInt("movieId")
                val title = args.getString("title") ?: "Совместный просмотр"
                WatchPartyScreen(
                    movieId = id,
                    movieTitle = title,
                    onBack = { nav.popBackStack() }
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

@Composable
internal fun KorNavigation(route: String?, onSelect: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    NavigationBar(containerColor = colors.surfaceContainerLow, tonalElevation = 0.dp) {
        tabs.forEach { tab ->
            val active = route == tab.route
            NavigationBarItem(
                selected = active,
                onClick = { onSelect(tab.route) },
                icon = { Icon(tab.icon, null, Modifier.size(22.dp)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.onPrimaryContainer,
                    indicatorColor = colors.primaryContainer,
                    selectedTextColor = colors.primary,
                    unselectedIconColor = colors.onSurfaceVariant,
                    unselectedTextColor = colors.onSurfaceVariant
                ),
                label = {
                    val scale = LocalDensity.current.fontScale
                    Text(tab.label, fontSize = (11f / scale.coerceIn(1f, 1.35f)).sp,
                        letterSpacing = 0.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            )
        }
    }
}
