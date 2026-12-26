package com.team5.movieguide.ui.search

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import com.team5.movieguide.ui.components.*

@Composable
fun SearchScreen(
    query: String,
    state: UiState<List<Movie>>,
    onQueryChange: (String) -> Unit,
    onRetry: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onToggleWatchlist: (Movie) -> Unit
) {
    val focus = LocalFocusManager.current
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Поиск")
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text("Фильм или сериал") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Clear, "Очистить поиск")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() })
        )
        Spacer(Modifier.height(12.dp))
        when {
            query.isBlank() -> EmptyView("Что будем смотреть?", "Введите название фильма или сериала")
            state is UiState.Loading -> LoadingView()
            state is UiState.Error -> ErrorView(state.message, onRetry = onRetry)
            state is UiState.Success && state.data.isNotEmpty() -> {
                if (state.isOffline) OfflineBanner()
                key(query.trim()) { MovieList(state.data, onMovieClick, onToggleWatchlist) }
            }
            else -> EmptyView("Ничего не найдено", "Попробуйте другой запрос")
        }
    }
}
