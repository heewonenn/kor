package com.team5.movieguide.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.team5.movieguide.data.remote.NetworkResult
import com.team5.movieguide.data.repository.MovieRepository
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel экрана деталей фильма: объединяет детали (API/кэш) с реактивным
 * состоянием «Буду смотреть» и личной оценкой (1–10) из Room.
 * Владелец: Участник 4 (Architecture / QA).
 */
class DetailViewModel(
    private val movieId: Int,
    private val repository: MovieRepository,
    autoLoad: Boolean = true
) : ViewModel() {

    private val _loadedMovie = MutableStateFlow<Movie?>(null)
    private val _isLoading = MutableStateFlow(true)
    private val _error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<UiState<Movie>> = combine(
        _loadedMovie,
        repository.observeMovieUserState(movieId),
        _isLoading,
        _error
    ) { loaded, userState, loading, error ->
        val base = loaded ?: userState
        when {
            base != null -> {
                val merged = base.copy(
                    isInWatchlist = userState?.isInWatchlist ?: base.isInWatchlist,
                    userRating = userState?.userRating ?: base.userRating
                )
                UiState.Success(
                    data = merged,
                    isOffline = error != null
                )
            }
            loading -> UiState.Loading
            error != null -> UiState.Error(error)
            else -> UiState.Empty
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading
    )

    init {
        if (autoLoad) {
            loadDetails()
        }
    }

    fun loadDetails() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            when (val result = repository.getMovieDetails(movieId)) {
                is NetworkResult.Success -> _loadedMovie.value = result.data
                is NetworkResult.Error -> _error.value = result.message
            }
            _isLoading.value = false
        }
    }

    fun onToggleWatchlist() {
        val current = (uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.toggleWatchlist(current)
        }
    }

    fun onSetUserRating(rating: Int?) {
        val current = (uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.setUserRating(current, rating)
        }
    }
}
