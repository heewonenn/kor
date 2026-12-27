package com.team5.movieguide.data.streaming

enum class SubtitleLanguage(val label: String) {
    OFF("Выкл"),
    RU("Русский"),
    EN("English")
}

data class EpisodeItem(
    val index: Int,
    val season: Int,
    val number: Int,
    val title: String,
    val durationLabel: String,
    val streamUrl: String,
    val introStartMs: Long = 2_000L,
    val introEndMs: Long = 14_000L,
    val creditsStartMs: Long = 45_000L
)

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val textRu: String,
    val textEn: String
)

data class SoundtrackCue(
    val startMs: Long,
    val endMs: Long,
    val title: String,
    val artist: String,
    val album: String
)

data class ActorInfo(
    val id: Int,
    val name: String,
    val role: String,
    val photoUrl: String?
)

/**
 * Каталог открытых демо-видеопотоков (HTTPS MP4), таймкодов титров/заставок,
 * субтитров и саундтреков для демонстрации плеера, офлайн-загрузки и X-Ray на паузе.
 */
object StreamingCatalog {

    // Все ссылки проверены: возвращают 200 OK (video/mp4) и стабильно играют в Media3 ExoPlayer
    private val sampleStreams = listOf(
        "https://media.w3.org/2010/05/sintel/trailer.mp4",
        "https://media.w3.org/2010/05/bunny/trailer.mp4",
        "https://storage.googleapis.com/exoplayer-test-media-1/mp4/android-screens-25s.mp4",
        "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4"
    )

    fun episodesFor(movieId: Int, baseTitle: String): List<EpisodeItem> {
        val offset = kotlin.math.abs(movieId) % 3
        return listOf(
            EpisodeItem(
                index = 0,
                season = 1,
                number = 1,
                title = "Серия 1 · Начало ($baseTitle)",
                durationLabel = "0:52 · HD",
                streamUrl = sampleStreams[offset % 3],
                introStartMs = 2_000L,
                introEndMs = 10_000L,
                creditsStartMs = 38_000L
            ),
            EpisodeItem(
                index = 1,
                season = 1,
                number = 2,
                title = "Серия 2 · Поворот сюжета",
                durationLabel = "0:33 · HD",
                streamUrl = sampleStreams[(offset + 1) % 3],
                introStartMs = 2_000L,
                introEndMs = 8_000L,
                creditsStartMs = 24_000L
            ),
            EpisodeItem(
                index = 2,
                season = 1,
                number = 3,
                title = "Серия 3 · Развязка",
                durationLabel = "0:25 · Full HD",
                streamUrl = sampleStreams[(offset + 2) % 3],
                introStartMs = 2_000L,
                introEndMs = 7_000L,
                creditsStartMs = 18_000L
            ),
            EpisodeItem(
                index = 3,
                season = 1,
                number = 4,
                title = "Серия 4 · Финал сезона",
                durationLabel = "9:56 · Full HD",
                streamUrl = sampleStreams[3],
                introStartMs = 3_000L,
                introEndMs = 18_000L,
                creditsStartMs = 540_000L
            )
        )
    }

    val subtitleCues = listOf(
        SubtitleCue(0L, 4_000L, "[Вступительная музыка]", "[Opening theme music]"),
        SubtitleCue(4_000L, 8_000L, "— Ты уверен, что это сработает?", "— Are you sure this is going to work?"),
        SubtitleCue(8_000L, 12_000L, "— У нас нет другого выхода. Пора действовать.", "— We have no other choice. It's time to move."),
        SubtitleCue(12_000L, 16_000L, "[Нарастающий саундтрек · Титры]", "[Rising soundtrack · Credits]"),
        SubtitleCue(16_000L, 30_000L, "— Посмотри туда, всё только начинается.", "— Look over there, it's only just beginning."),
        SubtitleCue(30_000L, 60_000L, "— Держись рядом, мы почти у цели.", "— Stay close, we're almost there.")
    )

    val soundtrackCues = listOf(
        SoundtrackCue(0L, 7_000L, "Cornfield Chase", "Hans Zimmer", "Original Motion Picture Soundtrack"),
        SoundtrackCue(7_000L, 14_000L, "Time (Inception Suite)", "Hans Zimmer", "Cinema Classics"),
        SoundtrackCue(14_000L, 30_000L, "Experience", "Ludovico Einaudi", "In a Time Lapse"),
        SoundtrackCue(30_000L, 600_000L, "Nightcall", "Kavinsky", "OutRun")
    )

    fun subtitleAt(positionMs: Long, language: SubtitleLanguage): String? {
        if (language == SubtitleLanguage.OFF) return null
        val cue = subtitleCues.firstOrNull { positionMs in it.startMs..it.endMs }
            ?: subtitleCues[(((positionMs / 4_000L).toInt()).coerceAtLeast(0)) % subtitleCues.size]
        return when (language) {
            SubtitleLanguage.RU -> cue.textRu
            SubtitleLanguage.EN -> cue.textEn
            SubtitleLanguage.OFF -> null
        }
    }

    fun soundtrackAt(positionMs: Long): SoundtrackCue {
        return soundtrackCues.firstOrNull { positionMs in it.startMs..it.endMs }
            ?: soundtrackCues.first()
    }

    fun fallbackActors(): List<ActorInfo> = listOf(
        ActorInfo(1, "Мэттью Макконахи", "Купер", null),
        ActorInfo(2, "Энн Хэтэуэй", "Амелия Брэнд", null),
        ActorInfo(3, "Джессика Честейн", "Мёрф", null),
        ActorInfo(4, "Майкл Кейн", "Профессор Брэнд", null)
    )
}
