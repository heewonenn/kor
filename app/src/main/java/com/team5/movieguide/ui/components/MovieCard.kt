package com.team5.movieguide.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.team5.movieguide.domain.model.Movie
import java.util.Locale

@Composable
fun MovieCard(
    movie: Movie,
    onMovieClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onToggleWatchlist: ((Movie) -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClickLabel = "Подробнее") { onMovieClick(movie.id) },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
        ) {
            MoviePoster(movie, Modifier.matchParentSize())
            movie.apiRating?.takeIf { it in 0.0..10.0 }?.let { rating ->
                RatingBadge(rating, Modifier.align(Alignment.TopStart).padding(8.dp))
            }
            if (onToggleWatchlist != null || movie.isInWatchlist) {
                Bookmark(movie, onToggleWatchlist, Modifier.align(Alignment.TopEnd))
            }
        }
        Text(
            text = movie.title,
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        movie.year?.let {
            Text(it.toString(), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        movie.userRating?.takeIf { it in 1..10 }?.let { rating ->
            Surface(shape = RoundedCornerShape(8.dp), color = colors.primaryContainer) {
                Text(
                    "Моя оценка: $rating/10",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
internal fun MoviePoster(movie: Movie, modifier: Modifier, featured: Boolean = false) {
    Box(modifier) {
        PosterPlaceholder(Modifier.matchParentSize(), featured)
        if (!movie.posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = movie.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
private fun PosterPlaceholder(modifier: Modifier, featured: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clearAndSetSemantics {}
            .background(Brush.linearGradient(listOf(colors.primaryContainer, colors.surfaceContainerHigh)))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp, if (featured) Alignment.Top else Alignment.CenterVertically),
        horizontalAlignment = if (featured) Alignment.End else Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Outlined.Movie, contentDescription = null, tint = colors.onSurfaceVariant,
            modifier = Modifier.size(if (featured) 48.dp else 24.dp)
        )
        if (!featured) Text("KÖR", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
    }
}

@Composable
internal fun RatingBadge(rating: Double, modifier: Modifier = Modifier) {
    val value = String.format(Locale.getDefault(), "%.1f", rating)
    Row(
        modifier = modifier
            .clearAndSetSemantics { contentDescription = "Рейтинг Кинопоиска: $value из 10" }
            .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFFFFC861))
        Text(value, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

@Composable
internal fun Bookmark(movie: Movie, onToggle: ((Movie) -> Unit)?, modifier: Modifier = Modifier) {
    val saved = movie.isInWatchlist
    val icon: @Composable () -> Unit = {
        Icon(
            imageVector = if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
            contentDescription = when {
                onToggle == null -> "В списке «Буду смотреть»"
                saved -> "Убрать из списка «Буду смотреть»"
                else -> "Добавить в список «Буду смотреть»"
            },
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                .padding(6.dp)
                .size(20.dp),
            tint = if (saved) Color(0xFFFFB1BF) else Color.White
        )
    }
    if (onToggle != null) {
        IconButton(onClick = { onToggle(movie) }, modifier = modifier, content = icon)
    } else {
        Box(modifier = modifier.padding(8.dp)) { icon() }
    }
}
