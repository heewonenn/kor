package com.team5.movieguide.ui.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import com.team5.movieguide.ui.components.*

@Composable
fun DetailScreen(
    state: UiState<Movie>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onRate: (Int?) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
            Text("О фильме", style = MaterialTheme.typography.titleLarge)
        }
        when (state) {
            UiState.Loading -> LoadingView()
            UiState.Empty -> EmptyView("Фильм не найден", "Вернитесь к выбору фильма")
            is UiState.Error -> ErrorView(state.message, onRetry = onRetry)
            is UiState.Success -> {
                if (state.isOffline) OfflineBanner()
                key(state.data.id) { MovieDetails(state.data, onToggleWatchlist, onRate) }
            }
        }
    }
}

@Composable
private fun MovieDetails(movie: Movie, onToggleWatchlist: () -> Unit, onRate: (Int?) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            MoviePoster(
                movie,
                Modifier.width(132.dp)
                    .aspectRatio(2f / 3f).clip(RoundedCornerShape(18.dp))
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(movie.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                val facts = listOfNotNull(
                    movie.year?.toString(), movie.durationMinutes?.takeIf { it > 0 }?.let { "$it мин" },
                    movie.countries, movie.genres
                ).filter { it.isNotBlank() }
                if (facts.isNotEmpty()) {
                    Text(facts.joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                movie.apiRating?.takeIf { it in 0.0..10.0 }?.let { RatingBadge(it) }
            }
        }
        val saved = movie.isInWatchlist
        val colors = MaterialTheme.colorScheme
        Button(
            onClick = onToggleWatchlist,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (saved) colors.secondaryContainer else colors.primary,
                contentColor = if (saved) colors.onSecondaryContainer else colors.onPrimary
            )
        ) {
            Icon(if (saved) Icons.Default.Check else Icons.Default.Add, null)
            Spacer(Modifier.width(8.dp))
            Text(if (saved) "В списке «Буду смотреть»" else "Буду смотреть")
        }
        RatingPanel(movie.userRating, onRate)
        Text("Описание", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            movie.overview.ifBlank { "Описание пока недоступно" },
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun RatingPanel(saved: Int?, onRate: (Int?) -> Unit) {
    var selected by rememberSaveable(saved) { mutableStateOf(saved) }
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                selected?.let { "Моя оценка: $it/10" } ?: "Моя оценка",
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
            )
            for (start in listOf(1, 6)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (score in start until start + 5) {
                        val active = selected == score
                        FilledTonalIconToggleButton(
                            checked = active,
                            onCheckedChange = { selected = score },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) { Text(score.toString()) }
                    }
                }
            }
            Button(
                onClick = { onRate(selected) },
                enabled = selected != null && selected != saved,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (saved != null && selected == saved) "Оценка сохранена" else "Сохранить") }
            if (selected != null || saved != null) {
                TextButton(
                    onClick = {
                        selected = null
                        if (saved != null) onRate(null)
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) { Text("Сбросить оценку") }
            }
        }
    }
}
