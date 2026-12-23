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
)
