package com.team5.movieguide.ui.player

import android.net.Uri
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.team5.movieguide.MovieGuideApp
import com.team5.movieguide.R
import com.team5.movieguide.data.streaming.*
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    movieId: Int,
    movieTitle: String,
    posterUrl: String?,
    initialEpisodeIndex: Int = 0,
    onBack: () -> Unit,
    onOpenWatchParty: (Int) -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as MovieGuideApp
    val settings by app.container.userPreferences.settings.collectAsStateWithLifecycle()
    val downloads by app.container.downloadManager.downloads.collectAsStateWithLifecycle()

    val episodes = remember(movieId, movieTitle) { StreamingCatalog.episodesFor(movieId, movieTitle) }
    var currentEpisodeIndex by remember(movieId, initialEpisodeIndex) {
        mutableIntStateOf(initialEpisodeIndex.coerceIn(0, episodes.lastIndex))
    }
    val currentEpisode = episodes[currentEpisodeIndex]
    val localUri = downloads[app.container.downloadManager.keyFor(movieId, currentEpisodeIndex)]
        ?.takeIf { it.status == DownloadStatus.COMPLETED }
        ?.let { app.container.downloadManager.getLocalUriIfDownloaded(movieId, currentEpisodeIndex) }

    var subtitleLanguage by remember(settings.defaultSubtitles) { mutableStateOf(settings.defaultSubtitles) }
    var actors by remember(movieId) { mutableStateOf<List<ActorInfo>>(emptyList()) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var isPausedByUser by remember { mutableStateOf(false) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(52_000L) }
    var showXRayManually by remember { mutableStateOf(false) }
    var autoSkippedIntroForEpisode by remember(currentEpisodeIndex) { mutableStateOf(false) }

    LaunchedEffect(movieId) {
        actors = app.container.fetchActorsForXRay(movieId)
    }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    LaunchedEffect(currentEpisodeIndex, localUri) {
        playerError = null
        isBuffering = true
        isPausedByUser = false
        val uri = localUri ?: Uri.parse(currentEpisode.streamUrl)
        exoPlayer.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) {
                    isBuffering = false
                    isPausedByUser = false
                    showXRayManually = false
                    playerError = null
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY && !exoPlayer.playWhenReady) {
                    isPausedByUser = true
                }
                if (playbackState == Player.STATE_ENDED && settings.autoPlayNextEpisode) {
                    if (currentEpisodeIndex < episodes.lastIndex) {
                        currentEpisodeIndex += 1
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                isPlaying = false
                playerError = "Не удалось загрузить видео (${error.errorCodeName}). Проверьте интернет или скачайте серию."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer, currentEpisodeIndex, settings.autoSkipIntro) {
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val d = exoPlayer.duration
            if (d > 0L) durationMs = d
            if (
                settings.autoSkipIntro &&
                !autoSkippedIntroForEpisode &&
                isPlaying &&
                positionMs in currentEpisode.introStartMs..currentEpisode.introEndMs
            ) {
                autoSkippedIntroForEpisode = true
                exoPlayer.seekTo(currentEpisode.introEndMs)
            }
            delay(300L)
        }
    }

    val currentSubtitle = StreamingCatalog.subtitleAt(positionMs, subtitleLanguage)
    val currentSong = StreamingCatalog.soundtrackAt(positionMs)
    val isInIntro = positionMs in currentEpisode.introStartMs..currentEpisode.introEndMs
    val isInCredits = positionMs >= currentEpisode.creditsStartMs && durationMs > currentEpisode.creditsStartMs
    val showXRay = (isPausedByUser || showXRayManually) && !isBuffering && playerError == null
    val downloadEntry = downloads[app.container.downloadManager.keyFor(movieId, currentEpisodeIndex)]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Верхняя панель плеера
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = movieTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (localUri != null) "${currentEpisode.title} · Офлайн-файл" else "${currentEpisode.title} · ${settings.videoQuality.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { onOpenWatchParty(movieId) }) {
                Icon(Icons.Default.Groups, contentDescription = "Совместный просмотр")
            }
        }

        // Видеоплеер + Субтитры + Пропуск титров + X-Ray на паузе
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    (LayoutInflater.from(ctx).inflate(R.layout.view_exo_player, null) as PlayerView).apply {
                        player = exoPlayer
                        useController = false
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        if (exoPlayer.isPlaying) {
                            exoPlayer.pause()
                            isPausedByUser = true
                        } else {
                            isPausedByUser = false
                            exoPlayer.play()
                        }
                    }
            )

            if (isBuffering && playerError == null) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            playerError?.let { errMsg ->
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = errMsg,
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            playerError = null
                            isBuffering = true
                            val uri = localUri ?: Uri.parse(currentEpisode.streamUrl)
                            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        }
                    ) {
                        Text("Повторить")
                    }
                }
            }

            // Бейдж офлайн / качества сверху слева
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (localUri != null) {
                    Surface(color = Color(0xCC1B5E20), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            "ОФЛАЙН",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(color = Color(0xAA000000), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        settings.videoQuality.label,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Кнопка пропуска заставки / титров
            androidx.compose.animation.AnimatedVisibility(
                visible = isInIntro || isInCredits,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 52.dp)
            ) {
                Button(
                    onClick = {
                        if (isInCredits && currentEpisodeIndex < episodes.lastIndex) {
                            currentEpisodeIndex += 1
                        } else {
                            exoPlayer.seekTo(currentEpisode.introEndMs)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xE6FFFFFF),
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isInCredits) "Пропустить титры" else "Пропустить заставку", fontWeight = FontWeight.SemiBold)
                }
            }

            // Субтитры поверх видео
            if (!currentSubtitle.isNullOrBlank() && !showXRay) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .background(Color(0xB8000000), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = currentSubtitle,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // X-Ray на паузе: распознавание актёров + песни в кадре
            androidx.compose.animation.AnimatedVisibility(
                visible = showXRay,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xDD100E10), Color(0xEE100E10))
                            )
                        )
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFFFFC861), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "X-Ray · Пауза",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    showXRayManually = false
                                    exoPlayer.play()
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Продолжить")
                            }
                        }

                        // Распознанная песня
                        Surface(
                            color = Color(0x33FFFFFF),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.MusicNote, null, tint = MaterialTheme.colorScheme.onPrimary)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Сейчас играет: ${currentSong.title}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${currentSong.artist} · ${currentSong.album}",
                                        color = Color(0xFFD7C5CA),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Актёры в кадре (Kinopoisk /api/v1/staff)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(actors.take(6), key = { it.id }) { actor ->
                                Surface(
                                    color = Color(0x28FFFFFF),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (!actor.photoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = actor.photoUrl,
                                                contentDescription = actor.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(34.dp).clip(CircleShape)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0x55FFFFFF)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Person, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                        Column {
                                            Text(
                                                actor.name,
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                            Text(
                                                actor.role,
                                                color = Color(0xFFD7C5CA),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Панель управления воспроизведением
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Slider(
                value = positionMs.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1L).toFloat()),
                onValueChange = { exoPlayer.seekTo(it.toLong()) },
                valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatTime(positionMs), style = MaterialTheme.typography.labelSmall)
                Text(formatTime(durationMs), style = MaterialTheme.typography.labelSmall)
            }

            // Основные кнопки плеера: пред. серия, -10с, пауза/плей, +10с, след. серия
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (currentEpisodeIndex > 0) currentEpisodeIndex -= 1 },
                    enabled = currentEpisodeIndex > 0
                ) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Предыдущая серия")
                }
                IconButton(onClick = { exoPlayer.seekTo((positionMs - 10_000L).coerceAtLeast(0L)) }) {
                    Icon(Icons.Default.Replay10, contentDescription = "-10 сек")
                }
                FilledIconButton(
                    onClick = {
                        if (exoPlayer.isPlaying) {
                            exoPlayer.pause()
                            isPausedByUser = true
                        } else {
                            isPausedByUser = false
                            exoPlayer.play()
                        }
                    },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Пауза" else "Смотреть"
                    )
                }
                IconButton(onClick = { exoPlayer.seekTo((positionMs + 10_000L).coerceAtMost(durationMs)) }) {
                    Icon(Icons.Default.Forward10, contentDescription = "+10 сек")
                }
                IconButton(
                    onClick = { if (currentEpisodeIndex < episodes.lastIndex) currentEpisodeIndex += 1 },
                    enabled = currentEpisodeIndex < episodes.lastIndex
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Следующая серия")
                }
            }

            // Быстрые действия: Субтитры, Пропустить титры, X-Ray, Скачать, След. серия
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = subtitleLanguage != SubtitleLanguage.OFF,
                        onClick = {
                            subtitleLanguage = when (subtitleLanguage) {
                                SubtitleLanguage.OFF -> SubtitleLanguage.RU
                                SubtitleLanguage.RU -> SubtitleLanguage.EN
                                SubtitleLanguage.EN -> SubtitleLanguage.OFF
                            }
                        },
                        label = { Text("Субтитры: ${subtitleLanguage.label}") },
                        leadingIcon = { Icon(Icons.Default.Subtitles, null, modifier = Modifier.size(18.dp)) }
                    )
                }
                item {
                    AssistChip(
                        onClick = {
                            if (currentEpisodeIndex < episodes.lastIndex) {
                                currentEpisodeIndex += 1
                            } else {
                                exoPlayer.seekTo(currentEpisode.introEndMs)
                            }
                        },
                        label = { Text("Пропустить титры") },
                        leadingIcon = { Icon(Icons.Default.FastForward, null, modifier = Modifier.size(18.dp)) }
                    )
                }
                item {
                    FilterChip(
                        selected = showXRay,
                        onClick = {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                                showXRayManually = true
                            } else {
                                showXRayManually = !showXRayManually
                            }
                        },
                        label = { Text("X-Ray: актёры и музыка") },
                        leadingIcon = { Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(18.dp)) }
                    )
                }
                item {
                    val isDownloading = downloadEntry?.status == DownloadStatus.DOWNLOADING
                    val isDownloaded = downloadEntry?.status == DownloadStatus.COMPLETED
                    AssistChip(
                        onClick = {
                            if (!isDownloaded && !isDownloading) {
                                app.container.downloadManager.startDownload(
                                    movieId = movieId,
                                    movieTitle = movieTitle,
                                    posterUrl = posterUrl,
                                    episode = currentEpisode
                                )
                            }
                        },
                        label = {
                            Text(
                                when {
                                    isDownloaded -> "Скачано ✓"
                                    isDownloading -> "Загрузка ${downloadEntry?.progress ?: 0}%"
                                    else -> "Скачать серию"
                                }
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (isDownloaded) Icons.Default.DownloadDone else Icons.Default.Download,
                                null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }
        }

        // Список серий для быстрого переключения
        Text(
            text = "Серии и сезоны",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(episodes, key = { it.index }) { ep ->
                val isCurrent = ep.index == currentEpisodeIndex
                val epDownload = downloads[app.container.downloadManager.keyFor(movieId, ep.index)]
                Surface(
                    onClick = { currentEpisodeIndex = ep.index },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ep.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = "Сезон ${ep.season} · ${ep.durationLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (epDownload?.status == DownloadStatus.COMPLETED) {
                            Icon(
                                Icons.Default.DownloadDone,
                                contentDescription = "Скачано",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        } else if (epDownload?.status == DownloadStatus.DOWNLOADING) {
                            Text("${epDownload.progress}%", style = MaterialTheme.typography.labelMedium)
                        } else {
                            IconButton(
                                onClick = {
                                    app.container.downloadManager.startDownload(
                                        movieId = movieId,
                                        movieTitle = movieTitle,
                                        posterUrl = posterUrl,
                                        episode = ep
                                    )
                                }
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "Скачать")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
