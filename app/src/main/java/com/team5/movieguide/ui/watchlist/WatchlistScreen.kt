package com.team5.movieguide.ui.watchlist

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import com.team5.movieguide.presentation.WatchlistFilter
import com.team5.movieguide.ui.components.*

@Composable
fun WatchlistScreen(
    state: UiState<List<Movie>>,
    filter: WatchlistFilter,
    onFilterChange: (WatchlistFilter) -> Unit,
    onMovieClick: (Int) -> Unit,
    onToggleWatchlist: (Movie) -> Unit,
    onRetry: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Буду смотреть")
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WatchlistFilter.entries.forEach { option ->
                val label = when (option) {
                    WatchlistFilter.ALL -> "Все"
                    WatchlistFilter.WATCHLIST_ONLY -> "Буду смотреть"
                    WatchlistFilter.RATED_ONLY -> "Оценённые"
                }
                FilterChip(
                    selected = option == filter,
                    onClick = { onFilterChange(option) },
                    label = { Text(label) }
                )
            }
        }
        when (state) {
            UiState.Loading -> LoadingView()
            UiState.Empty -> if (filter == WatchlistFilter.RATED_ONLY) {
                EmptyView("Пока нет оценок", "Откройте фильм и поставьте оценку от 1 до 10")
            } else {
                EmptyView("Список пуст", "Добавьте фильмы из ленты или поиска")
            }
            is UiState.Error -> ErrorView(state.message, onRetry = onRetry)
            is UiState.Success -> {
                if (state.isOffline) OfflineBanner()
                key(filter) { MovieList(state.data, onMovieClick, onToggleWatchlist) }
            }
        }
    }
}
