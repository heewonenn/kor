package com.team5.movieguide.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.team5.movieguide.data.repository.MovieRepository
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class WatchlistFilter {
    ALL,
    WATCHLIST_ONLY,
    RATED_ONLY
}

/**
 * ViewModel экрана «Буду смотреть» и личных оценок (работает полностью офлайн через Room).
 * Владелец: Участник 4 (Architecture / QA).
 */
class WatchlistViewModel(
    private val repository: MovieRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(WatchlistFilter.ALL)
    val filter: StateFlow<WatchlistFilter> = _filter.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<List<Movie>>> = _filter.flatMapLatest { currentFilter ->
        when (currentFilter) {
            WatchlistFilter.ALL -> repository.observeWatchlist()
            WatchlistFilter.WATCHLIST_ONLY -> repository.observeWatchlistOnly()
            WatchlistFilter.RATED_ONLY -> repository.observeRatedMovies()
        }
    }.map { movies ->
        if (movies.isEmpty()) UiState.Empty else UiState.Success(movies)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading
    )

    fun onFilterChange(newFilter: WatchlistFilter) {
        _filter.value = newFilter
    }

    fun onToggleWatchlist(movie: Movie) {
        viewModelScope.launch {
            repository.toggleWatchlist(movie)
        }
    }

    fun onSetUserRating(movie: Movie, rating: Int?) {
        viewModelScope.launch {
            repository.setUserRating(movie, rating)
        }
    }
}
