package com.team5.movieguide.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.team5.movieguide.data.remote.NetworkResult
import com.team5.movieguide.data.repository.MovieRepository
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel поиска с debounce через Flow (ключевое требование темы №5).
 * Владелец: Участник 4 (Architecture / QA).
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val repository: MovieRepository,
    debounceMs: Long = 500L
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val uiState: StateFlow<UiState<List<Movie>>> = _query
        .debounce(debounceMs)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { trimmed ->
            flow {
                if (trimmed.isEmpty()) {
                    emit(UiState.Empty)
                    return@flow
                }
                emit(UiState.Loading)
                when (val result = repository.searchMovies(trimmed)) {
                    is NetworkResult.Success -> {
                        if (result.data.isEmpty()) {
                            emit(UiState.Empty)
                        } else {
                            emit(UiState.Success(result.data))
                        }
                    }
                    is NetworkResult.Error -> {
                        emit(UiState.Error(result.message))
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Empty
        )

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }
}
