package com.team5.movieguide.data.repository

import com.team5.movieguide.data.remote.NetworkResult
import com.team5.movieguide.data.remote.api.KinopoiskCollectionType
import com.team5.movieguide.domain.model.Movie
import kotlinx.coroutines.flow.Flow

/**
 * Контракт репозитория (Offline-first).
 * Владелец: Участник 4 (Architecture / QA).
 */
interface MovieRepository {
    fun observeNewReleases(): Flow<List<Movie>>
    suspend fun refreshNewReleases(
        collectionType: String = KinopoiskCollectionType.TOP_POPULAR_ALL
    ): NetworkResult<Unit>

    suspend fun searchMovies(query: String): NetworkResult<List<Movie>>
    suspend fun getMovieDetails(movieId: Int): NetworkResult<Movie>
    fun observeWatchlist(): Flow<List<Movie>>
    fun observeWatchlistOnly(): Flow<List<Movie>>
    fun observeRatedMovies(): Flow<List<Movie>>
    fun observeMovieUserState(movieId: Int): Flow<Movie?>
    suspend fun toggleWatchlist(movie: Movie)
    suspend fun setUserRating(movie: Movie, rating: Int?)
}
