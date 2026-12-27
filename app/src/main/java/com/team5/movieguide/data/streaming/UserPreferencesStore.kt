package com.team5.movieguide.data.streaming

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class VideoQuality(val label: String) {
    AUTO("Авто"),
    FHD_1080("1080p Full HD"),
    HD_720("720p HD"),
    SD_480("480p (экономия)")
}

enum class SubscriptionTier(
    val title: String,
    val priceLabel: String,
    val badge: String,
    val features: List<String>
) {
    FREE(
        title = "Базовый",
        priceLabel = "0 ₸ / мес",
        badge = "Бесплатно",
        features = listOf(
            "Каталог и поиск фильмов",
            "Список «Буду смотреть» и оценки",
            "Просмотр в качестве 720p"
        )
    ),
    PLUS(
        title = "KÖR Плюс",
        priceLabel = "1 490 ₸ / мес",
        badge = "Популярный",
        features = listOf(
            "Без рекламы в Full HD 1080p",
            "Скачивание фильмов на телефон",
            "Субтитры RU / EN и пропуск титров",
            "X-Ray актёров и саундтреков на паузе"
        )
    ),
    PREMIUM(
        title = "KÖR Премиум 4K",
        priceLabel = "2 490 ₸ / мес",
        badge = "Максимум",
        features = listOf(
            "Всё из тарифа KÖR Плюс",
            "Качество 4K HDR + Dolby Audio",
            "Безлимитные комнаты Watch Party",
            "До 4 устройств одновременно"
        )
    ),
    FAMILY(
        title = "Семейный",
        priceLabel = "3 490 ₸ / мес",
        badge = "До 6 человек",
        features = listOf(
            "Всё из тарифа KÖR Премиум 4K",
            "До 6 отдельных профилей аккаунта",
            "Общие комнаты совместного просмотра",
            "Детский профиль и родительский контроль"
        )
    )
}

data class AccountSettings(
    val displayName: String = "Gulnaz",
    val email: String = "meiramgazinovagulnaz@gmail.com",
    val videoQuality: VideoQuality = VideoQuality.AUTO,
    val defaultSubtitles: SubtitleLanguage = SubtitleLanguage.RU,
    val autoSkipIntro: Boolean = true,
    val autoPlayNextEpisode: Boolean = true,
    val wifiOnlyDownload: Boolean = false,
    val activeTier: SubscriptionTier = SubscriptionTier.PLUS
)

class UserPreferencesStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("kor_user_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AccountSettings> = _settings.asStateFlow()

    private fun load(): AccountSettings {
        val quality = runCatching {
            VideoQuality.valueOf(prefs.getString("video_quality", VideoQuality.AUTO.name)!!)
        }.getOrDefault(VideoQuality.AUTO)
        val subtitles = runCatching {
            SubtitleLanguage.valueOf(prefs.getString("default_subtitles", SubtitleLanguage.RU.name)!!)
        }.getOrDefault(SubtitleLanguage.RU)
        val tier = runCatching {
            SubscriptionTier.valueOf(prefs.getString("active_tier", SubscriptionTier.PLUS.name)!!)
        }.getOrDefault(SubscriptionTier.PLUS)

        return AccountSettings(
            displayName = prefs.getString("display_name", "Gulnaz") ?: "Gulnaz",
            email = prefs.getString("email", "meiramgazinovagulnaz@gmail.com") ?: "meiramgazinovagulnaz@gmail.com",
            videoQuality = quality,
            defaultSubtitles = subtitles,
            autoSkipIntro = prefs.getBoolean("auto_skip_intro", true),
            autoPlayNextEpisode = prefs.getBoolean("auto_play_next", true),
            wifiOnlyDownload = prefs.getBoolean("wifi_only_download", false),
            activeTier = tier
        )
    }

    private fun updateAndSave(transform: (AccountSettings) -> AccountSettings) {
        _settings.update { current ->
            val updated = transform(current)
            prefs.edit()
                .putString("display_name", updated.displayName)
                .putString("email", updated.email)
                .putString("video_quality", updated.videoQuality.name)
                .putString("default_subtitles", updated.defaultSubtitles.name)
                .putBoolean("auto_skip_intro", updated.autoSkipIntro)
                .putBoolean("auto_play_next", updated.autoPlayNextEpisode)
                .putBoolean("wifi_only_download", updated.wifiOnlyDownload)
                .putString("active_tier", updated.activeTier.name)
                .apply()
            updated
        }
    }

    fun setVideoQuality(quality: VideoQuality) = updateAndSave { it.copy(videoQuality = quality) }
    fun setDefaultSubtitles(lang: SubtitleLanguage) = updateAndSave { it.copy(defaultSubtitles = lang) }
    fun setAutoSkipIntro(enabled: Boolean) = updateAndSave { it.copy(autoSkipIntro = enabled) }
    fun setAutoPlayNextEpisode(enabled: Boolean) = updateAndSave { it.copy(autoPlayNextEpisode = enabled) }
    fun setWifiOnlyDownload(enabled: Boolean) = updateAndSave { it.copy(wifiOnlyDownload = enabled) }
    fun setSubscriptionTier(tier: SubscriptionTier) = updateAndSave { it.copy(activeTier = tier) }
    fun setDisplayName(name: String) = updateAndSave { it.copy(displayName = name.ifBlank { "Пользователь" }) }

    fun clearAppCacheMb(): Double {
        val cacheDir = appContext.cacheDir
        val bytesBefore = folderSizeBytes(cacheDir)
        cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        return bytesBefore / (1024.0 * 1024.0)
    }

    private fun folderSizeBytes(dir: java.io.File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { folderSizeBytes(it) } ?: 0L
    }
}
