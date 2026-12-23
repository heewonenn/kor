package com.team5.movieguide.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Кэш ленты новинок для Offline-first (работа в авиарежиме).
 * Владелец: Участник 3 (Room).
 */
@Entity(tableName = "cached_movies")
data class CachedMovieEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val posterUrl: String?,
    val overview: String,
    val year: Int?,
    val apiRating: Double?,
    val cachedAt: Long = System.currentTimeMillis()
)
