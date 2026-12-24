package com.team5.movieguide.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.team5.movieguide.data.remote.NetworkResult
import com.team5.movieguide.data.remote.api.KinopoiskCollectionType
import com.team5.movieguide.data.repository.MovieRepository
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel ленты новинок с поддержкой Offline-first.
 * Если сети нет, но в Room есть кэш — показывает фильмы с флагом isOffline = true.
 * Владелец: Участник 4 (Architecture / QA).
 */
class FeedViewModel(
    private val repository: MovieRepository,
    autoRefresh: Boolean = true
) : ViewModel() {

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _selectedCollection = MutableStateFlow(KinopoiskCollectionType.TOP_POPULAR_ALL)
    val selectedCollection: StateFlow<String> = _selectedCollection.asStateFlow()

    private val _syncError = MutableStateFlow<NetworkResult.Error?>(null)

    val uiState: StateFlow<UiState<List<Movie>>> = combine(
        repository.observeNewReleases(),
        _isRefreshing,
        _syncError
    ) { movies, refreshing, error ->
        when {
            movies.isNotEmpty() -> UiState.Success(
                data = movies,
                isOffline = error != null
            )
            refreshing -> UiState.Loading
            error != null -> UiState.Error(error.message)
            else -> UiState.Empty
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading
    )

    init {
        if (autoRefresh) {
            refresh()
        }
    }

    fun selectCollection(collectionType: String) {
        if (_selectedCollection.value == collectionType) return
        _selectedCollection.value = collectionType
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _syncError.value = null
            when (val result = repository.refreshNewReleases(_selectedCollection.value)) {
                is NetworkResult.Success -> _syncError.value = null
                is NetworkResult.Error -> _syncError.value = result
            }
            _isRefreshing.value = false
        }
    }

    fun onToggleWatchlist(movie: Movie) {
        viewModelScope.launch {
            repository.toggleWatchlist(movie)
        }
    }
}
