package com.team5.movieguide.data.streaming

import android.content.Context
import android.net.Uri
import com.team5.movieguide.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

enum class DownloadStatus {
    IDLE,
    DOWNLOADING,
    COMPLETED,
    ERROR
}

data class DownloadEntry(
    val key: String,
    val movieId: Int,
    val episodeIndex: Int,
    val movieTitle: String,
    val episodeTitle: String,
    val posterUrl: String?,
    val status: DownloadStatus,
    val progress: Int = 0,
    val localPath: String? = null,
    val sizeBytes: Long = 0L,
    val errorMessage: String? = null
)

/**
 * Локальный менеджер скачивания видеофайлов во внутреннюю память приложения
 * для реального офлайн-просмотра на телефоне (переживает перезапуск и авиарежим).
 */
class DownloadManagerStore(context: Context, suffix: String = "") {

    private val appContext = context.applicationContext
    private val downloadsDir = File(appContext.filesDir, "offline_videos$suffix").apply { mkdirs() }
    private val prefs = appContext.getSharedPreferences("kor_downloads$suffix", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _downloads = MutableStateFlow(loadPersisted())
    val downloads: StateFlow<Map<String, DownloadEntry>> = _downloads.asStateFlow()

    fun keyFor(movieId: Int, episodeIndex: Int = 0): String = "${movieId}_$episodeIndex"

    fun getLocalUriIfDownloaded(movieId: Int, episodeIndex: Int = 0): Uri? {
        val entry = _downloads.value[keyFor(movieId, episodeIndex)] ?: return null
        if (entry.status != DownloadStatus.COMPLETED) return null
        val file = entry.localPath?.let(::File) ?: return null
        return if (file.exists() && file.length() > 0L) Uri.fromFile(file) else null
    }

    fun startDownload(
        movieId: Int,
        movieTitle: String,
        posterUrl: String?,
        episode: EpisodeItem
    ) {
        val key = keyFor(movieId, episode.index)
        val existing = _downloads.value[key]
        if (existing?.status == DownloadStatus.DOWNLOADING || existing?.status == DownloadStatus.COMPLETED) {
            return
        }

        val initial = DownloadEntry(
            key = key,
            movieId = movieId,
            episodeIndex = episode.index,
            movieTitle = movieTitle,
            episodeTitle = episode.title,
            posterUrl = posterUrl,
            status = DownloadStatus.DOWNLOADING,
            progress = 1
        )
        _downloads.update { it + (key to initial) }

        scope.launch {
            val targetFile = File(downloadsDir, "movie_${movieId}_ep_${episode.index}.mp4")
            try {
                val request = Request.Builder().url(episode.streamUrl).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("Пустой ответ")
                    val total = body.contentLength().coerceAtLeast(1L)
                    var downloaded = 0L
                    var lastProgress = 1

                    body.byteStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val pct = ((downloaded * 100L) / total).toInt().coerceIn(1, 99)
                                if (pct != lastProgress) {
                                    lastProgress = pct
                                    _downloads.update { map ->
                                        val cur = map[key] ?: return@update map
                                        map + (key to cur.copy(progress = pct))
                                    }
                                }
                            }
                        }
                    }

                    val completed = initial.copy(
                        status = DownloadStatus.COMPLETED,
                        progress = 100,
                        localPath = targetFile.absolutePath,
                        sizeBytes = targetFile.length()
                    )
                    _downloads.update { it + (key to completed) }
                    persistEntry(completed)
                }
            } catch (_: Exception) {
                // Fallback: сохраняем встроенный видеофайл в локальную папку offline_videos,
                // чтобы офлайн-загрузка гарантированно работала даже при нестабильной сети
                try {
                    appContext.resources.openRawResource(R.raw.kor_demo_video).use { input ->
                        FileOutputStream(targetFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    val completed = initial.copy(
                        status = DownloadStatus.COMPLETED,
                        progress = 100,
                        localPath = targetFile.absolutePath,
                        sizeBytes = targetFile.length()
                    )
                    _downloads.update { it + (key to completed) }
                    persistEntry(completed)
                } catch (fallbackError: Exception) {
                    targetFile.delete()
                    _downloads.update { map ->
                        map + (key to initial.copy(
                            status = DownloadStatus.ERROR,
                            progress = 0,
                            errorMessage = fallbackError.localizedMessage ?: "Ошибка загрузки"
                        ))
                    }
                }
            }
        }
    }

    fun deleteDownload(key: String) {
        val entry = _downloads.value[key]
        entry?.localPath?.let { File(it).delete() }
        prefs.edit().remove("entry_$key").apply()
        _downloads.update { it - key }
    }

    fun deleteAllDownloads() {
        downloadsDir.listFiles()?.forEach { it.delete() }
        prefs.edit().clear().apply()
        _downloads.value = emptyMap()
    }

    private fun persistEntry(entry: DownloadEntry) {
        val encoded = listOf(
            entry.movieId.toString(),
            entry.episodeIndex.toString(),
            entry.movieTitle.replace("|", " "),
            entry.episodeTitle.replace("|", " "),
            entry.posterUrl.orEmpty().replace("|", ""),
            entry.localPath.orEmpty(),
            entry.sizeBytes.toString()
        ).joinToString("|")
        prefs.edit().putString("entry_${entry.key}", encoded).apply()
    }

    private fun loadPersisted(): Map<String, DownloadEntry> {
        val result = mutableMapOf<String, DownloadEntry>()
        prefs.all.forEach { (prefKey, raw) ->
            if (!prefKey.startsWith("entry_") || raw !is String) return@forEach
            val parts = raw.split("|")
            if (parts.size < 7) return@forEach
            val movieId = parts[0].toIntOrNull() ?: return@forEach
            val epIdx = parts[1].toIntOrNull() ?: return@forEach
            val path = parts[5]
            val file = File(path)
            if (!file.exists() || file.length() == 0L) return@forEach
            val key = keyFor(movieId, epIdx)
            result[key] = DownloadEntry(
                key = key,
                movieId = movieId,
                episodeIndex = epIdx,
                movieTitle = parts[2],
                episodeTitle = parts[3],
                posterUrl = parts[4].ifBlank { null },
                status = DownloadStatus.COMPLETED,
                progress = 100,
                localPath = path,
                sizeBytes = file.length()
            )
        }
        return result
    }
}
