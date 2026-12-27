package com.team5.movieguide.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import com.team5.movieguide.ui.components.*

@Composable
fun FeedScreen(
    state: UiState<List<Movie>>,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onToggleWatchlist: (Movie) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp).heightIn(min = 60.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Movie, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
            Text(
                "KÖR", Modifier.padding(start = 8.dp).weight(1f),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black, letterSpacing = 2.sp
            )
            IconButton(onClick = onRefresh, enabled = !refreshing) {
                if (refreshing && state is UiState.Success) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Refresh, "Обновить ленту")
                }
            }
        }
        when (state) {
            UiState.Loading -> LoadingView()
            UiState.Empty -> EmptyView("Пока нет новинок", "Обновите ленту чуть позже")
            is UiState.Error -> ErrorView(state.message, onRetry = onRefresh)
            is UiState.Success -> {
                if (state.isOffline) OfflineBanner()
                val movies = remember(state.data) {
                    state.data.distinctBy { it.id }.sortedByDescending { it.isKazakhFilm() }
                }
                if (movies.isEmpty()) {
                    EmptyView("Пока нет новинок", "Обновите ленту чуть позже")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(150.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            FeaturedMovie(movies.first(), onMovieClick, onToggleWatchlist)
                        }
                        if (movies.size > 1) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text("Новинки", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            }
                            items(movies.drop(1), key = { it.id }) { movie ->
                                MovieCard(movie, onMovieClick, onToggleWatchlist = onToggleWatchlist)
                            }
                        }
                    }
                }
            }
        }
    }
}

private val kazakhTitles = setOf(
    "томирис", "районы", "дәстүр", "таптым-ау сені", "дос-мукасан", "дос-мұқасан",
    "ыстық ұя", "жаужүрек мың бала", "бизнес по-казахски", "рэкетир", "менің атым қожа"
)

private fun Movie.isKazakhFilm(): Boolean =
    countries?.let { it.contains("Казахстан", true) || it.contains("Қазақстан", true) }
        ?: (title.trim().lowercase() in kazakhTitles)

@Composable
private fun FeaturedMovie(movie: Movie, onMovieClick: (Int) -> Unit, onToggle: (Movie) -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .clickable(onClickLabel = "Подробнее") { onMovieClick(movie.id) }
    ) {
        MoviePoster(movie, Modifier.matchParentSize(), featured = true)
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color(0x990E090C), Color(0xFF130D11)))
            )
        )
        Column(
            Modifier.fillMaxWidth().heightIn(min = 288.dp).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom)
        ) {
            Text(
                if (movie.isKazakhFilm()) "КАЗАХСТАНСКОЕ КИНО" else "ВЫБОР KÖR",
                color = Color(0xFFFFD9DF), style = MaterialTheme.typography.labelMedium,
                letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold
            )
            Text(
                movie.title, color = Color.White, style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                movie.year?.let { Text(it.toString(), color = Color.White) }
                movie.apiRating?.takeIf { it in 0.0..10.0 }?.let { RatingBadge(it) }
                movie.userRating?.let { Text("Моя: $it/10", color = Color.White, style = MaterialTheme.typography.labelMedium) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onMovieClick(movie.id) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF810C2D), contentColor = Color.White)
                ) { Text("Подробнее") }
                Bookmark(movie, onToggle)
            }
        }
    }
}
