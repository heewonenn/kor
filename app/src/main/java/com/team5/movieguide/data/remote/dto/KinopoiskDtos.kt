package com.team5.movieguide.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * DTO-модели ответов Kinopoisk API Unofficial (v2.1 и v2.2).
 * Все поля nullable с дефолтными значениями для защиты от неполных ответов сервера.
 */
data class FilmsCollectionResponseDto(
    @SerializedName("total") val total: Int? = null,
    @SerializedName("totalPages") val totalPages: Int? = null,
    @SerializedName("items") val items: List<FilmItemDto>? = null
)

data class SearchResponseDto(
    @SerializedName("keyword") val keyword: String? = null,
    @SerializedName("pagesCount") val pagesCount: Int? = null,
    @SerializedName("searchFilmsCountResult") val searchFilmsCountResult: Int? = null,
    @SerializedName("films") val films: List<FilmItemDto>? = null
)

data class GenreDto(
    @SerializedName("genre") val genre: String? = null
)

data class CountryDto(
    @SerializedName("country") val country: String? = null
)

data class FilmItemDto(
    @SerializedName(value = "kinopoiskId", alternate = ["filmId"])
    val id: Int? = null,
    @SerializedName("nameRu") val nameRu: String? = null,
    @SerializedName("nameEn") val nameEn: String? = null,
    @SerializedName("nameOriginal") val nameOriginal: String? = null,
    @SerializedName("posterUrlPreview") val posterUrlPreview: String? = null,
    @SerializedName("posterUrl") val posterUrl: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("shortDescription") val shortDescription: String? = null,
    @SerializedName("slogan") val slogan: String? = null,
    @SerializedName("year") val year: String? = null,
    @SerializedName(value = "ratingKinopoisk", alternate = ["rating"])
    val rating: String? = null,
    @SerializedName("ratingImdb") val ratingImdb: Double? = null,
    @SerializedName("filmLength") val filmLength: String? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("genres") val genres: List<GenreDto>? = null,
    @SerializedName("countries") val countries: List<CountryDto>? = null,
    @SerializedName("webUrl") val webUrl: String? = null
) {
    /**
     * Безопасный парсинг рейтинга: в Kinopoisk API v2.1 поиск может возвращать
     * строку "null" или процент ожидания вроде "85%".
     */
    fun parsedRating(): Double? {
        val raw = rating?.trim()
        if (!raw.isNullOrEmpty() && !raw.equals("null", ignoreCase = true) && !raw.endsWith("%")) {
            raw.replace(',', '.').toDoubleOrNull()?.let { return it }
        }
        return ratingImdb
    }

    /**
     * Безопасный парсинг года (учитывает "null" и диапазоны вроде "2020-2024").
     */
    fun parsedYear(): Int? {
        val raw = year?.trim() ?: return null
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return null
        return raw.take(4).toIntOrNull()
    }

    /**
     * Безопасный парсинг длительности в минутах:
     * v2.2 возвращает число ("169"), а v2.1 поиск — строку формата "02:49".
     */
    fun parsedFilmLengthMinutes(): Int? {
        val raw = filmLength?.trim() ?: return null
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return null
        raw.toIntOrNull()?.let { return it }
        val parts = raw.split(":")
        if (parts.size == 2) {
            val hours = parts[0].toIntOrNull() ?: return null
            val minutes = parts[1].toIntOrNull() ?: return null
            return hours * 60 + minutes
        }
        return null
    }

    fun genresText(): String? =
        genres.orEmpty()
            .mapNotNull { it.genre?.trim()?.takeIf(String::isNotEmpty) }
            .takeIf { it.isNotEmpty() }
            ?.joinToString(", ")

    fun countriesText(): String? =
        countries.orEmpty()
            .mapNotNull { it.country?.trim()?.takeIf(String::isNotEmpty) }
            .takeIf { it.isNotEmpty() }
            ?.joinToString(", ")

    fun displayTitle(): String =
        nameRu?.takeIf { it.isNotBlank() }
            ?: nameEn?.takeIf { it.isNotBlank() }
            ?: nameOriginal?.takeIf { it.isNotBlank() }
            ?: "Без названия"

    fun displayDescription(): String =
        description?.takeIf { it.isNotBlank() }
            ?: shortDescription?.takeIf { it.isNotBlank() }
            ?: ""
}

/**
 * Актёр / участник съёмочной группы из эндпоинта GET /api/v1/staff?filmId={id}.
 * Используется для функции X-Ray (распознавание актёров на паузе).
 */
data class StaffMemberDto(
    @SerializedName("staffId") val staffId: Int? = null,
    @SerializedName("nameRu") val nameRu: String? = null,
    @SerializedName("nameEn") val nameEn: String? = null,
    @SerializedName("description") val roleDescription: String? = null,
    @SerializedName("posterUrl") val posterUrl: String? = null,
    @SerializedName("professionText") val professionText: String? = null,
    @SerializedName("professionKey") val professionKey: String? = null
) {
    fun displayName(): String =
        nameRu?.takeIf { it.isNotBlank() }
            ?: nameEn?.takeIf { it.isNotBlank() }
            ?: "Актёр"
}
