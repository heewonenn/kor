package com.team5.movieguide.ui.player

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import android.annotation.SuppressLint
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
    var trailers by remember(movieId) { mutableStateOf<List<TrailerItem>>(emptyList()) }
    var selectedTrailerIndex by rememberSaveable(movieId) { mutableIntStateOf(0) }
    var userSelectedMode by rememberSaveable(movieId) { mutableStateOf(false) }
    var useTrailerMode by rememberSaveable(movieId) { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isPausedByUser by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(25_000L) }
    var showXRayManually by remember { mutableStateOf(false) }
    var autoSkippedIntroForEpisode by remember(currentEpisodeIndex) { mutableStateOf(false) }

    LaunchedEffect(movieId) {
        actors = app.container.fetchActorsForXRay(movieId)
        val loadedTrailers = app.container.fetchTrailers(movieId)
        trailers = loadedTrailers
        selectedTrailerIndex = selectedTrailerIndex.coerceIn(0, loadedTrailers.lastIndex.coerceAtLeast(0))
        if (loadedTrailers.isEmpty()) {
            useTrailerMode = false
        } else if (!userSelectedMode && localUri == null) {
            useTrailerMode = true
        }
    }

    val activeTrailer = trailers.getOrNull(selectedTrailerIndex)
    val trailerVisible = useTrailerMode && activeTrailer != null

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = false
        }
    }

    LaunchedEffect(currentEpisodeIndex, localUri) {
        isPausedByUser = false
        val bundledUri = Uri.parse("android.resource://${context.packageName}/${R.raw.kor_demo_video}")
        val uri = localUri ?: bundledUri
        exoPlayer.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = !useTrailerMode
    }

    LaunchedEffect(useTrailerMode) {
        if (useTrailerMode) {
            exoPlayer.pause()
        } else {
            exoPlayer.play()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) {
                    isPausedByUser = false
                    showXRayManually = false
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && !exoPlayer.playWhenReady) {
                    isPausedByUser = true
                }
                if (playbackState == Player.STATE_ENDED && settings.autoPlayNextEpisode) {
                    if (currentEpisodeIndex < episodes.lastIndex) {
                        currentEpisodeIndex += 1
                    }
                }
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
    val showXRay = !trailerVisible && (isPausedByUser || showXRayManually)
    val downloadEntry = downloads[app.container.downloadManager.keyFor(movieId, currentEpisodeIndex)]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {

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
                    text = when {
                        trailerVisible -> "Официальный трейлер"
                        localUri != null -> "Офлайн-файл"
                        else -> "Демонстрационное видео · ${settings.videoQuality.label}"
                    },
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

        StreamingPanes(video = {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                if (useTrailerMode && activeTrailer != null) {
                    TrailerWebView(
                        embedUrl = activeTrailer.embedUrl,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AndroidView(
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(R.layout.view_exo_player, null) as PlayerView).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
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
                }

                if (!trailerVisible) {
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

                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = (isInIntro || isInCredits) && !showXRay,
                        enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.End)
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
                    if (!currentSubtitle.isNullOrBlank() && !showXRay) {
                        Text(currentSubtitle, Modifier.background(Color(0xD9100E10), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                            color = Color(0xFFFFF9F8), fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showXRay,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    XRayPanel(currentSong.title, "${currentSong.artist} · ${currentSong.album}", actors) {
                        showXRayManually = false
                        exoPlayer.play()
                    }
                }
                }
            }
        }, panel = {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                if (trailerVisible) {
                    TrailerOptions(trailers, selectedTrailerIndex, { selectedTrailerIndex = it }) {
                        userSelectedMode = true
                        useTrailerMode = false
                        isPausedByUser = false
                        showXRayManually = false
                    }
                } else {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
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
                        modifier = Modifier.size(50.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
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

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (trailers.isNotEmpty()) {
                            item {
                                FilterChip(
                                    shape = RoundedCornerShape(50),
                                    selected = useTrailerMode,
                                    onClick = {
                                        userSelectedMode = true
                                        useTrailerMode = !useTrailerMode
                                        if (useTrailerMode) showXRayManually = false
                                    },
                                    label = { Text("Официальные трейлеры") },
                                    leadingIcon = { Icon(Icons.Default.Movie, null, modifier = Modifier.size(18.dp)) }
                                )
                            }
                        }
                        item {
                            FilterChip(
                                shape = RoundedCornerShape(50),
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
                                shape = RoundedCornerShape(50),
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
                                shape = RoundedCornerShape(50),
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
                                shape = RoundedCornerShape(50),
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

                Text(
                    text = "Демонстрационные видео",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    episodes.forEach { ep ->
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
                            if (isCurrent) {
                                Icon(Icons.Default.PlayArrow, "Выбранная серия", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Spacer(Modifier.width(8.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ep.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = "Сезон ${ep.season} · ${ep.durationLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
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
        })
    }
}

@Composable
private fun TrailerOptions(
    trailers: List<TrailerItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDemo: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Трейлеры", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Управление воспроизведением доступно внутри видеоплеера.",
            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        OutlinedButton(onClick = onDemo, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.PlayArrow, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Открыть демо-плеер")
        }
        trailers.forEachIndexed { index, trailer ->
            val selected = index == selectedIndex
            Surface(onClick = { onSelect(index) },
                color = if (selected) colors.primaryContainer else colors.surfaceContainer,
                contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
                shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(if (selected) Icons.Default.PlayArrow else Icons.Default.Movie, null, Modifier.size(28.dp))
                    Column(Modifier.weight(1f)) {
                        Text(trailer.name.ifBlank { "Трейлер ${index + 1}" },
                            fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(trailer.site, style = MaterialTheme.typography.labelMedium)
                    }
                    if (selected) Icon(Icons.Default.Check, "Выбран")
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

@Composable
internal fun StreamingPanes(video: @Composable () -> Unit, panel: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 600.dp && maxWidth > maxHeight) {
            val panelWidth = (maxWidth * 0.42f).coerceIn(300.dp, 424.dp)
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxHeight().background(Color.Black), contentAlignment = Alignment.Center) {
                    Box(Modifier.aspectRatio(16f / 9f)) { video() }
                }
                Box(Modifier.width(panelWidth).fillMaxHeight()) { panel() }
            }
        } else {
            val height = minOf(maxWidth * (9f / 16f), maxHeight * 0.46f)
            Column {
                Box(Modifier.fillMaxWidth().height(height)) { video() }
                Box(Modifier.fillMaxWidth().weight(1f)) { panel() }
            }
        }
    }
}

@Composable
internal fun XRayPanel(title: String, artist: String, actors: List<ActorInfo>, resume: () -> Unit) {
    val rose = Color(0xFFFFB1BF)
    val ivory = Color(0xFFFFF9F8)
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(
        listOf(Color(0xB3100E10), Color(0xED290E18), Color(0xFA100E10))))
        .verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AutoAwesome, null, tint = rose, modifier = Modifier.size(18.dp))
            Text("X-Ray", Modifier.weight(1f).padding(start = 6.dp), color = ivory, fontWeight = FontWeight.Bold)
            Button(onClick = resume, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = rose, contentColor = Color(0xFF100E10))) {
                Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp))
                Text("Продолжить", style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(Modifier.fillMaxWidth().background(Color(0x37810C2D), RoundedCornerShape(14.dp)).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Default.MusicNote, null, Modifier.background(Color(0xFF810C2D), CircleShape).padding(8.dp), tint = ivory)
            Column(Modifier.weight(1f)) {
                Text("Сейчас играет", color = rose, style = MaterialTheme.typography.labelSmall)
                Text(title, color = ivory, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Text(artist, color = ivory.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(actors.take(6), key = { it.id }) { actor ->
                Row(Modifier.width(196.dp).background(Color(0x20FFFFFF), RoundedCornerShape(16.dp)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF49353E)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, null, tint = rose)
                        AsyncImage(actor.photoUrl, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(actor.name, color = ivory, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(actor.role, color = rose, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun TrailerWebView(
    embedUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val webView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            webChromeClient = WebChromeClient()
            webViewClient = WebViewClient()
        }
    }

    LaunchedEffect(embedUrl) {
        webView.loadUrl(embedUrl)
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier
    )
}
