package com.team5.movieguide.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.team5.movieguide.domain.model.Movie

@Composable
internal fun MovieList(
    movies: List<Movie>,
    onMovieClick: (Int) -> Unit,
    onToggleWatchlist: (Movie) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        items(movies.distinctBy { it.id }, key = { it.id }) { movie ->
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clickable(onClickLabel = "Подробнее") { onMovieClick(movie.id) }
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MoviePoster(movie, Modifier.width(84.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(12.dp)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        movie.title, style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    val metadata = listOfNotNull(movie.year?.toString(), movie.genres).joinToString(" · ")
                    if (metadata.isNotBlank()) {
                        Text(
                            metadata, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                    movie.apiRating?.takeIf { it in 0.0..10.0 }?.let { RatingBadge(it) }
                    movie.userRating?.let {
                        Text("Моя оценка: $it/10", color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge)
                    }
                }
                Bookmark(movie, onToggleWatchlist)
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
internal fun ScreenTitle(text: String) {
    Text(
        text, Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
        style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold
    )
}
