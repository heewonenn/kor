package com.team5.movieguide.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Локальные данные пользователя: список «Буду смотреть» и личные оценки (1–10).
 * Хранит метаданные фильма, чтобы список открывался в авиарежиме даже для фильмов из поиска.
 * Владелец: Участник 3 (Room).
 */
@Entity(tableName = "user_movies")
data class UserMovieEntity(
    @PrimaryKey val movieId: Int,
    val title: String,
    val posterUrl: String?,
    val overview: String,
    val year: Int?,
    val apiRating: Double?,
    val isInWatchlist: Boolean,
    val userRating: Int?,
    val updatedAt: Long = System.currentTimeMillis()
) {
    init {
        require(userRating == null || userRating in 1..10) {
            "Личная оценка должна быть от 1 до 10 или отсутствовать"
        }
    }
}
