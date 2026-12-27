package com.team5.movieguide.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.team5.movieguide.MovieGuideApp
import com.team5.movieguide.data.streaming.DownloadStatus
import com.team5.movieguide.data.streaming.SubtitleLanguage
import com.team5.movieguide.data.streaming.VideoQuality

@Composable
fun AccountScreen(
    onOpenSubscriptions: () -> Unit,
    onOpenWatchParty: () -> Unit,
    onPlayDownloaded: (movieId: Int, episodeIndex: Int) -> Unit
) {
    val app = LocalContext.current.applicationContext as MovieGuideApp
    val settings by app.container.userPreferences.settings.collectAsStateWithLifecycle()
    val downloadsMap by app.container.downloadManager.downloads.collectAsStateWithLifecycle()
    val completedDownloads = remember(downloadsMap) {
        downloadsMap.values.filter { it.status == DownloadStatus.COMPLETED }
    }
    var cacheMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Аккаунт и настройки",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Карточка профиля
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = settings.displayName.take(1).uppercase(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(settings.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            settings.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Тариф: ${settings.activeTier.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    FilledTonalButton(onClick = onOpenSubscriptions) {
                        Text("Тариф")
                    }
                }
            }
        }

        // Быстрый вход в комнаты Watch Party
        item {
            Surface(
                onClick = onOpenWatchParty,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Groups, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Совместный просмотр (Watch Party)",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            "Создать комнату или войти по коду с чатом",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }

        // Скачанные видео на телефоне (Офлайн)
        item {
            Text(
                text = "Загрузки на телефоне (${completedDownloads.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (completedDownloads.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Text(
                        text = "Пока нет скачанных фильмов. Откройте любой фильм и нажмите «Скачать», чтобы смотреть без интернета.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(14.dp)
                    )
                }
            }
        } else {
            items(completedDownloads, key = { it.key }) { item ->
                val sizeMb = item.sizeBytes / (1024.0 * 1024.0)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.DownloadDone, null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.movieTitle, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${item.episodeTitle} · %.1f МБ".format(sizeMb),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalIconButton(onClick = { onPlayDownloaded(item.movieId, item.episodeIndex) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Смотреть офлайн")
                        }
                        IconButton(onClick = { app.container.downloadManager.deleteDownload(item.key) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Удалить")
                        }
                    }
                }
            }
        }

        // Настройки внутри аккаунта
        item {
            Text(
                text = "Настройки воспроизведения и загрузок",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Качество видео", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(VideoQuality.entries) { q ->
                                FilterChip(
                                    selected = settings.videoQuality == q,
                                    onClick = { app.container.userPreferences.setVideoQuality(q) },
                                    label = { Text(q.label) }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Субтитры по умолчанию", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SubtitleLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.defaultSubtitles == lang,
                                    onClick = { app.container.userPreferences.setDefaultSubtitles(lang) },
                                    label = { Text(lang.label) }
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    SettingSwitchRow(
                        title = "Автопропуск заставок и титров",
                        subtitle = "Плеер сам перематывает вступительные титры",
                        checked = settings.autoSkipIntro,
                        onCheckedChange = app.container.userPreferences::setAutoSkipIntro
                    )

                    SettingSwitchRow(
                        title = "Автовоспроизведение следующей серии",
                        subtitle = "Автоматически включать следующую серию по окончании",
                        checked = settings.autoPlayNextEpisode,
                        onCheckedChange = app.container.userPreferences::setAutoPlayNextEpisode
                    )

                    SettingSwitchRow(
                        title = "Скачивать только по Wi-Fi",
                        subtitle = "Экономия мобильного трафика при загрузке фильмов",
                        checked = settings.wifiOnlyDownload,
                        onCheckedChange = app.container.userPreferences::setWifiOnlyDownload
                    )

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val freed = app.container.userPreferences.clearAppCacheMb()
                                cacheMessage = "Кэш очищен (освобождено %.1f МБ)".format(freed)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Очистить кэш")
                        }
                        if (completedDownloads.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    app.container.downloadManager.deleteAllDownloads()
                                    cacheMessage = "Все скачанные видео удалены"
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Удалить загрузки")
                            }
                        }
                    }

                    cacheMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
