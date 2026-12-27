package com.team5.movieguide.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.team5.movieguide.data.local.entity.CachedMovieEntity
import com.team5.movieguide.data.local.entity.UserMovieEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO для кэша ленты новинок, списка «Буду смотреть» и личных оценок.
 * TODO (Участник 3 - Room): добавить сортировки/фильтры (например, только оцененные),
 * проверить локальный поиск по кэшу в офлайн-режиме.
 */
@Dao
interface MovieDao {

    @Query("SELECT * FROM cached_movies ORDER BY cachedAt DESC")
    fun observeCachedFeed(): Flow<List<CachedMovieEntity>>

    @Query("SELECT * FROM cached_movies WHERE id = :id LIMIT 1")
    suspend fun getCachedMovieById(id: Int): CachedMovieEntity?

    @Query("SELECT * FROM cached_movies WHERE title LIKE '%' || :query || '%'")
    suspend fun searchCachedMovies(query: String): List<CachedMovieEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedMovies(movies: List<CachedMovieEntity>)

    @Query("DELETE FROM cached_movies")
    suspend fun clearCachedMovies()

    @Transaction
    suspend fun replaceCachedFeed(movies: List<CachedMovieEntity>) {
        clearCachedMovies()
        insertCachedMovies(movies)
    }

    @Query("SELECT * FROM user_movies WHERE isInWatchlist = 1 OR userRating IS NOT NULL ORDER BY updatedAt DESC")
    fun observeUserMovies(): Flow<List<UserMovieEntity>>

    @Query("SELECT * FROM user_movies WHERE isInWatchlist = 1 ORDER BY updatedAt DESC")
    fun observeWatchlistOnly(): Flow<List<UserMovieEntity>>

    @Query("SELECT * FROM user_movies WHERE userRating IS NOT NULL ORDER BY userRating DESC, updatedAt DESC")
    fun observeRatedMovies(): Flow<List<UserMovieEntity>>

    @Query("SELECT * FROM user_movies WHERE movieId = :movieId LIMIT 1")
    fun observeUserMovie(movieId: Int): Flow<UserMovieEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserMovie(movie: UserMovieEntity)

    @Query("DELETE FROM user_movies WHERE movieId = :movieId")
    suspend fun deleteUserMovieById(movieId: Int)
}
