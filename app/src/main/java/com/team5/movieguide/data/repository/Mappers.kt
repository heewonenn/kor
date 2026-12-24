package com.team5.movieguide.data.repository

import com.team5.movieguide.data.local.entity.CachedMovieEntity
import com.team5.movieguide.data.local.entity.UserMovieEntity
import com.team5.movieguide.data.remote.dto.FilmItemDto
import com.team5.movieguide.domain.model.Movie

/**
 * Мапперы между слоями Network (DTO), Room (Entity) и Domain (Movie).
 * Используют безопасные helper-методы из KinopoiskDtos (Участник 2).
 * Владелец: Участник 4 (Architecture / QA).
 */
fun FilmItemDto.toCachedEntity(): CachedMovieEntity? {
    val validId = id ?: return null
    return CachedMovieEntity(
        id = validId,
        title = displayTitle(),
        posterUrl = posterUrlPreview ?: posterUrl,
        overview = displayDescription(),
        year = parsedYear(),
        apiRating = parsedRating()
    )
}

fun FilmItemDto.toDomain(
    userState: UserMovieEntity? = null
): Movie? {
    val validId = id ?: return null
    return Movie(
        id = validId,
        title = displayTitle(),
        posterUrl = posterUrl ?: posterUrlPreview,
        overview = displayDescription(),
        year = parsedYear(),
        apiRating = parsedRating(),
        isInWatchlist = userState?.isInWatchlist ?: false,
        userRating = userState?.userRating,
        genres = genresText(),
        countries = countriesText(),
        durationMinutes = parsedFilmLengthMinutes(),
        mediaType = type
    )
}

fun CachedMovieEntity.toDomain(
    userState: UserMovieEntity? = null
): Movie = Movie(
    id = id,
    title = title,
    posterUrl = posterUrl,
    overview = overview,
    year = year,
    apiRating = apiRating,
    isInWatchlist = userState?.isInWatchlist ?: false,
    userRating = userState?.userRating
)

fun UserMovieEntity.toDomain(): Movie = Movie(
    id = movieId,
    title = title,
    posterUrl = posterUrl,
    overview = overview,
    year = year,
    apiRating = apiRating,
    isInWatchlist = isInWatchlist,
    userRating = userRating
)
