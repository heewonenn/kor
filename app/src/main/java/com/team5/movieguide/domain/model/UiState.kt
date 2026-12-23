package com.team5.movieguide.domain.model

/**
 * Универсальное состояние экрана для Jetpack Compose UI.
 * Владелец: Участник 4 (Architecture / QA), используется Участником 1 (UI).
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T, val isOffline: Boolean = false) : UiState<T>
    data object Empty : UiState<Nothing>
    data class Error(val message: String) : UiState<Nothing>
}
