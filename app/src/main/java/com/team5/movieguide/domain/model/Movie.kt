package com.team5.movieguide.domain.model

/**
 * Общая доменная модель фильма/сериала, с которой работают UI и ViewModel.
 * Владелец контракта: Участник 4 (Architecture / QA).
 */
data class Movie(
    val id: Int,
    val title: String,
    val posterUrl: String?,
    val overview: String,
    val year: Int?,
    val apiRating: Double?,
    val isInWatchlist: Boolean = false,
    val userRating: Int? = null,
    val genres: String? = null,
    val countries: String? = null,
    val durationMinutes: Int? = null,
    val mediaType: String? = null
)
