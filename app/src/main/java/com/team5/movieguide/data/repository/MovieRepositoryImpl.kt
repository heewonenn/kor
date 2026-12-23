package com.team5.movieguide.data.repository

import com.team5.movieguide.data.local.dao.MovieDao
import com.team5.movieguide.data.local.entity.CachedMovieEntity
import com.team5.movieguide.data.local.entity.UserMovieEntity
import com.team5.movieguide.data.remote.NetworkModule
import com.team5.movieguide.data.remote.NetworkResult
import com.team5.movieguide.data.remote.api.KinopoiskApiService
import com.team5.movieguide.data.remote.dto.FilmItemDto
import com.team5.movieguide.domain.model.Movie
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

/**
 * Offline-first реализация репозитория.
 * Владелец: Участник 4 (Architecture / QA).
 */
class MovieRepositoryImpl(
    private val api: KinopoiskApiService,
    private val dao: MovieDao
) : MovieRepository {

    override fun observeNewReleases(): Flow<List<Movie>> {
        return combine(
            dao.observeCachedFeed(),
            dao.observeUserMovies()
        ) { cached, userMovies ->
            val userMap = userMovies.associateBy { it.movieId }
            cached.map { entity ->
                val user = userMap[entity.id]
                Movie(
                    id = entity.id,
                    title = entity.title,
                    posterUrl = entity.posterUrl,
                    overview = entity.overview,
                    year = entity.year,
                    apiRating = entity.apiRating,
                    isInWatchlist = user?.isInWatchlist ?: false,
                    userRating = user?.userRating
                )
            }
        }
    }

    override suspend fun refreshNewReleases(): NetworkResult<Unit> {
        return when (val result = NetworkModule.safeApiCall { api.getNewReleases() }) {
            is NetworkResult.Success -> {
                val entities = result.data.items.orEmpty().mapNotNull { it.toCachedEntity() }
                if (entities.isNotEmpty()) {
                    dao.replaceCachedFeed(entities)
                }
                NetworkResult.Success(Unit)
            }
            is NetworkResult.Error -> result
        }
    }

    override suspend fun searchMovies(query: String): NetworkResult<List<Movie>> {
        return when (val result = NetworkModule.safeApiCall { api.searchMovies(query) }) {
            is NetworkResult.Success -> {
                val movies = result.data.films.orEmpty().mapNotNull { it.toDomain() }
                NetworkResult.Success(movies)
            }
            is NetworkResult.Error -> {
                // Offline fallback: ищем в локальном кэше Room, чтобы не падать в авиарежиме
                val cached = dao.searchCachedMovies(query).map { it.toDomain() }
                if (cached.isNotEmpty()) {
                    NetworkResult.Success(cached)
                } else {
                    result
                }
            }
        }
    }

    override fun observeWatchlist(): Flow<List<Movie>> {
        return dao.observeUserMovies().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeMovieUserState(movieId: Int): Flow<Movie?> {
        return dao.observeUserMovie(movieId).map { it?.toDomain() }
    }

    override suspend fun toggleWatchlist(movie: Movie) {
        val current = dao.observeUserMovie(movie.id).firstOrNull()
        val updated = UserMovieEntity(
            movieId = movie.id,
            title = movie.title,
            posterUrl = movie.posterUrl,
            overview = movie.overview,
            year = movie.year,
            apiRating = movie.apiRating,
            isInWatchlist = !(current?.isInWatchlist ?: movie.isInWatchlist),
            userRating = current?.userRating ?: movie.userRating
        )
        dao.upsertUserMovie(updated)
    }

    override suspend fun setUserRating(movie: Movie, rating: Int?) {
        val current = dao.observeUserMovie(movie.id).firstOrNull()
        val updated = UserMovieEntity(
            movieId = movie.id,
            title = movie.title,
            posterUrl = movie.posterUrl,
            overview = movie.overview,
            year = movie.year,
            apiRating = movie.apiRating,
            isInWatchlist = current?.isInWatchlist ?: movie.isInWatchlist,
            userRating = rating
        )
        dao.upsertUserMovie(updated)
    }

    private fun FilmItemDto.toCachedEntity(): CachedMovieEntity? {
        val validId = id ?: return null
        val displayTitle = nameRu?.takeIf { it.isNotBlank() }
            ?: nameEn?.takeIf { it.isNotBlank() }
            ?: nameOriginal?.takeIf { it.isNotBlank() }
            ?: "Без названия"
        return CachedMovieEntity(
            id = validId,
            title = displayTitle,
            posterUrl = posterUrlPreview ?: posterUrl,
            overview = description.orEmpty(),
            year = year?.toIntOrNull(),
            apiRating = rating?.toDoubleOrNull()
        )
    }

    private fun FilmItemDto.toDomain(): Movie? {
        val validId = id ?: return null
        val displayTitle = nameRu?.takeIf { it.isNotBlank() }
            ?: nameEn?.takeIf { it.isNotBlank() }
            ?: nameOriginal?.takeIf { it.isNotBlank() }
            ?: "Без названия"
        return Movie(
            id = validId,
            title = displayTitle,
            posterUrl = posterUrlPreview ?: posterUrl,
            overview = description.orEmpty(),
            year = year?.toIntOrNull(),
            apiRating = rating?.toDoubleOrNull()
        )
    }

    private fun CachedMovieEntity.toDomain() = Movie(
        id = id,
        title = title,
        posterUrl = posterUrl,
        overview = overview,
        year = year,
        apiRating = apiRating
    )

    private fun UserMovieEntity.toDomain() = Movie(
        id = movieId,
        title = title,
        posterUrl = posterUrl,
        overview = overview,
        year = year,
        apiRating = apiRating,
        isInWatchlist = isInWatchlist,
        userRating = userRating
    )
}
