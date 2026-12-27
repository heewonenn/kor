package com.team5.movieguide.ui

import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.team5.movieguide.data.streaming.*
import com.team5.movieguide.ui.account.*
import com.team5.movieguide.ui.navigation.KorNavigation
import com.team5.movieguide.ui.player.*
import com.team5.movieguide.ui.subscriptions.PlanCard
import com.team5.movieguide.ui.watchparty.*
import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import com.team5.movieguide.presentation.WatchlistFilter
import com.team5.movieguide.ui.detail.DetailScreen
import com.team5.movieguide.ui.feed.FeedScreen
import com.team5.movieguide.ui.search.SearchScreen
import com.team5.movieguide.ui.theme.MovieGuideTheme
import com.team5.movieguide.ui.watchlist.WatchlistScreen

private val samples = listOf(
    Movie(
        1, "Томирис", null,
        "Томирис предстоит объединить племена степи, чтобы защитить свой народ.",
        2019, 6.5, true, 9, "История, драма", "Казахстан", 156
    ),
    Movie(2, "Жаужүрек мың бала", null, "", 2012, null, true, genres = "История"),
    Movie(3, "Районы", null, "", 2016, 6.8, userRating = 8, genres = "Драма"),
    Movie(4, "Дюна: Часть вторая", null, "", 2024, 8.3, genres = "Фантастика"),
    Movie(5, "Мстители: Финал", null, "", 2019, 7.7, genres = "Фантастика")
)

@Preview(name = "01 • Новинки", widthDp = 360, heightDp = 800)
@Composable
private fun FeedPreview() {
    MovieGuideTheme(darkTheme = true) {
        Surface { FeedScreen(UiState.Success(samples), false, {}, {}, {}) }
    }
}

@Preview(name = "02 • Поиск", widthDp = 360, heightDp = 720)
@Composable
private fun SearchPreview() {
    var query by remember { mutableStateOf("Мстители") }
    val results = samples.filter { it.title.contains(query, ignoreCase = true) }
    MovieGuideTheme(darkTheme = true) {
        Surface { SearchScreen(query, UiState.Success(results), { query = it }, {}, {}, {}) }
    }
}

@Preview(name = "03 • Буду смотреть", widthDp = 360, heightDp = 720)
@Composable
private fun WatchlistPreview() {
    var filter by remember { mutableStateOf(WatchlistFilter.ALL) }
    val results = samples.filter {
        when (filter) {
            WatchlistFilter.ALL -> it.isInWatchlist || it.userRating != null
            WatchlistFilter.WATCHLIST_ONLY -> it.isInWatchlist
            WatchlistFilter.RATED_ONLY -> it.userRating != null
        }
    }
    MovieGuideTheme(darkTheme = true) {
        Surface {
            WatchlistScreen(UiState.Success(results, isOffline = true), filter, { filter = it }, {}, {}, {})
        }
    }
}

@Preview(name = "04 • Карточка фильма", widthDp = 360, heightDp = 800)
@Preview(name = "05 • Альбомная ориентация", widthDp = 800, heightDp = 360)
@Composable
private fun DetailPreview() {
    var movie by remember { mutableStateOf(samples.first()) }
    MovieGuideTheme(darkTheme = true) {
        Surface {
            DetailScreen(
                UiState.Success(movie), {}, {},
                onToggleWatchlist = { movie = movie.copy(isInWatchlist = !movie.isInWatchlist) },
                onRate = { movie = movie.copy(userRating = it) },
                onWatchClick = {}, onDownloadClick = {}, onWatchPartyClick = {},
                downloadEntry = DownloadEntry("1", 1, 0, movie.title, "Серия 1", null, DownloadStatus.DOWNLOADING, 46)
            )
        }
    }
}

@Preview(name = "Профиль • 360", widthDp = 360, heightDp = 640)
@Preview(name = "Профиль • поворот", widthDp = 740, heightDp = 360)
@Composable
private fun AccountPreview() {
    MovieGuideTheme(darkTheme = false) {
        Surface {
            Column {
                Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileCard("Айдана", "aidana@example.org", "KÖR Плюс") {}
                    PartyShortcut {}
                }
                KorNavigation("account") {}
            }
        }
    }
}

@Preview(name = "Подписки • 360", widthDp = 360, heightDp = 640)
@Composable
private fun PlansPreview() {
    MovieGuideTheme(darkTheme = true) {
        Surface {
            Column {
                Box(Modifier.weight(1f).padding(16.dp)) { PlanCard(SubscriptionTier.PLUS, false) {} }
                KorNavigation("subscriptions") {}
            }
        }
    }
}

@Preview(name = "Лобби • 360", widthDp = 360)
@Composable
private fun LobbyPreview() {
    MovieGuideTheme(darkTheme = false) {
        CreateRoomCard("Томирис") {}
    }
}

@Preview(name = "X-Ray и чат • 360", widthDp = 360, heightDp = 640)
@Preview(name = "X-Ray и чат • поворот", widthDp = 760, heightDp = 360)
@Composable
private fun StreamingPreview() {
    MovieGuideTheme(darkTheme = true) {
        Surface {
            StreamingPanes(video = {
                XRayPanel("Музыка степи", "Оркестр · Томирис", listOf(
                    ActorInfo(1, "Альмира Турсын", "Томирис", null)
                )) {}
            }, panel = {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Participants(listOf("Айдана", "Сабина", "Гульназ"))
                    Bubble(WatchPartyMessage(1L, "Айдана", "Начинаем?", false))
                    Bubble(WatchPartyMessage(2L, "Сабина", "Да, я готова!", true))
                    Reactions {}
                }
            })
        }
    }
}
