package com.team5.movieguide.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * DTO-модели ответов Kinopoisk API Unofficial.
 * TODO (Участник 2 - Network): проверить все поля на реальных ответах API,
 * при необходимости добавить жанры/страны/длительность для экрана деталей.
 */
data class FilmsCollectionResponseDto(
    @SerializedName("total") val total: Int? = null,
    @SerializedName("items") val items: List<FilmItemDto>? = null
)

data class SearchResponseDto(
    @SerializedName("keyword") val keyword: String? = null,
    @SerializedName("films") val films: List<FilmItemDto>? = null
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
    @SerializedName("year") val year: String? = null,
    @SerializedName(value = "ratingKinopoisk", alternate = ["rating"])
    val rating: String? = null
)
