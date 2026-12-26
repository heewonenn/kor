package com.team5.movieguide.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.ui.theme.MovieGuideTheme

@Preview(name = "KÖR • Тёмная тема", widthDp = 360)
@Composable
private fun DarkCardsPreview() {
    CardsPreview(darkTheme = true)
}

@Preview(name = "KÖR • Светлая тема", widthDp = 412)
@Composable
private fun LightCardsPreview() {
    CardsPreview(darkTheme = false)
}

@Composable
private fun CardsPreview(darkTheme: Boolean) {
    val movies = listOf(
        Movie(
            id = 1,
            title = "Томирис",
            posterUrl = null,
            overview = "",
            year = 2019,
            apiRating = 6.5,
            isInWatchlist = true,
            userRating = 9
        ),
        Movie(
            id = 2,
            title = "Жаужүрек мың бала",
            posterUrl = null,
            overview = "",
            year = 2012,
            apiRating = null
        )
    )
    MovieGuideTheme(darkTheme = darkTheme) {
        Surface {
            Column {
                OfflineBanner()
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    movies.forEach { movie ->
                        var saved by remember { mutableStateOf(movie.isInWatchlist) }
                        MovieCard(
                            movie = movie.copy(isInWatchlist = saved),
                            onMovieClick = {},
                            modifier = Modifier.weight(1f),
                            onToggleWatchlist = { saved = !saved }
                        )
                    }
                }
            }
        }
    }
}
