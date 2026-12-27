package com.team5.movieguide.ui.watchparty

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.team5.movieguide.ui.player.StreamingPanes
import com.team5.movieguide.R
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.team5.movieguide.MovieGuideApp
import com.team5.movieguide.data.streaming.StreamingCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class WatchPartyMessage(
    val id: Long,
    val author: String,
    val text: String,
    val isMe: Boolean,
    val isSystem: Boolean = false
)

@OptIn(UnstableApi::class)
@Composable
fun WatchPartyScreen(
    movieId: Int,
    movieTitle: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as MovieGuideApp
    val settings by app.container.userPreferences.settings.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var roomCode by rememberSaveable(movieId) { mutableStateOf<String?>(null) }
    var joinCodeInput by rememberSaveable(movieId) { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }

    val participants = remember(settings.displayName) {
        listOf(settings.displayName, "Айдана", "Сабина")
    }
    var messages by remember {
        mutableStateOf(
            listOf(
                WatchPartyMessage(1L, "Система", "Комната синхронизирована. Все участники смотрят вместе!", isMe = false, isSystem = true),
                WatchPartyMessage(2L, "Айдана", "Всем привет! Включаем с самого начала?", isMe = false),
                WatchPartyMessage(3L, "Сабина", "Да, звук и субтитры отличные 🔥", isMe = false)
            )
        )
    }
    var chatInput by rememberSaveable(movieId) { mutableStateOf("") }
    var isPlaying by remember { mutableStateOf(true) }

    fun postMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val now = System.currentTimeMillis()
        messages = messages + WatchPartyMessage(now, settings.displayName, trimmed, isMe = true)
        if (messages.count { it.isMe } == 1) {
            scope.launch {
                delay(1200L)
                messages = messages + WatchPartyMessage(
                    System.currentTimeMillis(),
                    "Айдана",
                    "Согласна! Классный момент 😄",
                    isMe = false
                )
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(if (roomCode == null) "Совместный просмотр" else "Watch Party",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = roomCode?.let { "Комната $it · ${participants.size} зрителя" } ?: movieTitle,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (roomCode != null) {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(roomCode!!))
                    copiedNotice = true
                }) {
                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (copiedNotice) "Скопировано" else roomCode!!)
                }
            }
        }

        if (roomCode == null) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CreateRoomCard(movieTitle) {
                    val randomDigits = (100..999).random()
                    roomCode = "KOR-$randomDigits"
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Войти по коду комнаты", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = joinCodeInput,
                            onValueChange = { joinCodeInput = it.uppercase() },
                        label = { Text("Код комнаты") },
                        placeholder = { Text("KOR-742") },
                        shape = RoundedCornerShape(14.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FilledTonalButton(
                            onClick = {
                                roomCode = joinCodeInput.trim().ifBlank { "KOR-742" }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Присоединиться")
                        }
                    }
                }

                Text("Активные комнаты друзей", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                listOf("KOR-742" to "Вечер кино · Команда 5 (3 зрителя)", "KOR-519" to "Марафон сериалов (2 зрителя)").forEach { (code, title) ->
                    Surface(
                        onClick = { roomCode = code },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                        Column(Modifier.weight(1f)) {
                                Text(title, fontWeight = FontWeight.SemiBold)
                                Text("Код: $code", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Icon(Icons.Default.PlayCircle, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        } else {

            val bundledUri = remember(context) {
                Uri.parse("android.resource://${context.packageName}/${R.raw.kor_demo_video}")
            }
            val exoPlayer = remember(context, roomCode) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(bundledUri))
                    prepare()
                    playWhenReady = true
                }
            }

            DisposableEffect(exoPlayer) {
                val listener = object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }
                }
                exoPlayer.addListener(listener)
                onDispose {
                    exoPlayer.removeListener(listener)
                    exoPlayer.release()
                }
            }

            StreamingPanes(video = {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    AndroidView(
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(R.layout.view_exo_player, null) as PlayerView).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                player = exoPlayer
                                useController = true
                            }
                        },
                        update = { view ->
                            if (view.player !== exoPlayer) {
                                view.player = exoPlayer
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = Color(0xCC810C2D),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                    ) {
                        Text(
                            text = if (isPlaying) "LIVE SYNC · Воспроизведение" else "LIVE SYNC · Пауза у всех",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

            }, panel = {
                Column(Modifier.fillMaxSize()) {
                    Participants(participants)
                    val chat = rememberLazyListState()
                    LaunchedEffect(messages.size) {
                        if (messages.isNotEmpty()) chat.animateScrollToItem(messages.lastIndex)
                    }
                    LazyColumn(
                        state = chat,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id }) { msg -> Bubble(msg) }
                    }
                    Reactions { postMessage(it) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = { Text("Сообщение") },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        )
                        FilledIconButton(
                            onClick = {
                                postMessage(chatInput)
                                chatInput = ""
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить")
                        }
                    }
                }
            })
        }
    }
}

@Composable
internal fun CreateRoomCard(movieTitle: String, create: () -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF100E10), contentColor = Color(0xFFFFF9F8)) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(
            listOf(Color(0xFF810C2D), Color(0xFF260F1A)))).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Groups, null, tint = Color(0xFFFFB1BF))
                Text("Watch Party", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
            }
            Text("Смотрите «$movieTitle» вместе и обсуждайте фильм в чате.")
            Button(onClick = create, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFF9F8), contentColor = Color(0xFF810C2D))) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Создать комнату")
            }
        }
    }
}

@Composable
internal fun Participants(names: List<String>) {
    LazyRow(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(names) { member ->
            Row(Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                .padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(Color(0xFF36B784), CircleShape))
                Text(member, Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
internal fun Reactions(send: (String) -> Unit) {
    LazyRow(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow),
        horizontalArrangement = Arrangement.SpaceEvenly) {
        items(listOf("🔥", "😂", "😱", "❤️")) { emoji ->
            IconButton(onClick = { send(emoji) }) { Text(emoji, style = MaterialTheme.typography.titleLarge) }
        }
    }
}

@Composable
internal fun Bubble(msg: WatchPartyMessage) {
    val colors = MaterialTheme.colorScheme
    if (msg.isSystem) {
        Text(msg.text, Modifier.fillMaxWidth().padding(6.dp), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
    } else {
        Box(Modifier.fillMaxWidth(), contentAlignment = if (msg.isMe) Alignment.CenterEnd else Alignment.CenterStart) {
            Surface(
                modifier = Modifier.widthIn(max = 300.dp),
                shape = RoundedCornerShape(18.dp, 18.dp, if (msg.isMe) 4.dp else 18.dp, if (msg.isMe) 18.dp else 4.dp),
                color = if (msg.isMe) Color(0xFF810C2D) else colors.surfaceContainerHigh,
                contentColor = if (msg.isMe) Color(0xFFFFF9F8) else colors.onSurface
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                    if (!msg.isMe) Text(msg.author, color = colors.primary, style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold)
                    Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
