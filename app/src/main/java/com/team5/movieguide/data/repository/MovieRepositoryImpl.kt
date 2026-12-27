package com.team5.movieguide.data.repository

import com.team5.movieguide.data.local.dao.MovieDao
import com.team5.movieguide.data.local.entity.UserMovieEntity
import com.team5.movieguide.data.remote.NetworkModule
import com.team5.movieguide.data.remote.NetworkResult
import com.team5.movieguide.data.remote.api.KinopoiskApiService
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
            cached.map { entity -> entity.toDomain(userMap[entity.id]) }
        }
    }

    override suspend fun refreshNewReleases(collectionType: String): NetworkResult<Unit> {
        return when (val result = NetworkModule.safeApiCall { api.getNewReleases(type = collectionType) }) {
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
        val userMap = dao.observeUserMovies().firstOrNull().orEmpty().associateBy { it.movieId }
        return when (val result = NetworkModule.safeApiCall { api.searchMovies(query) }) {
            is NetworkResult.Success -> {
                val movies = result.data.films.orEmpty().mapNotNull { dto ->
                    dto.toDomain(userState = dto.id?.let(userMap::get))
                }
                NetworkResult.Success(movies)
            }
            is NetworkResult.Error -> {
                // Offline fallback: ищем в локальном кэше Room, чтобы не падать в авиарежиме
                val cached = dao.searchCachedMovies(query).map { entity ->
                    entity.toDomain(userState = userMap[entity.id])
                }
                if (cached.isNotEmpty()) {
                    NetworkResult.Success(cached)
                } else {
                    result
                }
            }
        }
    }

    override suspend fun getMovieDetails(movieId: Int): NetworkResult<Movie> {
        val userState = dao.observeUserMovie(movieId).firstOrNull()
        return when (val result = NetworkModule.safeApiCall { api.getMovieDetails(movieId) }) {
            is NetworkResult.Success -> {
                val movie = result.data.toDomain(userState = userState)
                if (movie != null) {
                    NetworkResult.Success(movie)
                } else {
                    fallbackMovieDetails(movieId, userState)
                        ?: NetworkResult.Error("Не удалось загрузить данные фильма")
                }
            }
            is NetworkResult.Error -> {
                fallbackMovieDetails(movieId, userState) ?: result
            }
        }
    }

    override fun observeWatchlist(): Flow<List<Movie>> {
        return dao.observeUserMovies().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeWatchlistOnly(): Flow<List<Movie>> =
        dao.observeWatchlistOnly().map { list -> list.map { it.toDomain() } }

    override fun observeRatedMovies(): Flow<List<Movie>> =
        dao.observeRatedMovies().map { list -> list.map { it.toDomain() } }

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
            isInWatchlist = !(current?.isInWatchlist ?: false),
            userRating = current?.userRating
        )
        saveUserMovie(updated)
    }

    override suspend fun setUserRating(movie: Movie, rating: Int?) {
        val safeRating = rating?.coerceIn(1, 10)
        val current = dao.observeUserMovie(movie.id).firstOrNull()
        val updated = UserMovieEntity(
            movieId = movie.id,
            title = movie.title,
            posterUrl = movie.posterUrl,
            overview = movie.overview,
            year = movie.year,
            apiRating = movie.apiRating,
            isInWatchlist = current?.isInWatchlist ?: false,
            userRating = safeRating
        )
        saveUserMovie(updated)
    }

    private suspend fun saveUserMovie(movie: UserMovieEntity) {
        if (!movie.isInWatchlist && movie.userRating == null) {
            dao.deleteUserMovieById(movie.movieId)
        } else {
            dao.upsertUserMovie(movie)
        }
    }

    private suspend fun fallbackMovieDetails(
        movieId: Int,
        userState: UserMovieEntity?
    ): NetworkResult<Movie>? {
        if (userState != null) {
            return NetworkResult.Success(userState.toDomain())
        }
        val cached = dao.getCachedMovieById(movieId)
        return cached?.let { NetworkResult.Success(it.toDomain(userState = null)) }
    }
}
