package com.team5.movieguide

import com.team5.movieguide.data.local.dao.MovieDao
import com.team5.movieguide.data.local.entity.CachedMovieEntity
import com.team5.movieguide.data.local.entity.UserMovieEntity
import com.team5.movieguide.data.remote.NetworkResult
import com.team5.movieguide.data.remote.api.KinopoiskApiService
import com.team5.movieguide.data.remote.dto.FilmItemDto
import com.team5.movieguide.data.remote.dto.FilmsCollectionResponseDto
import com.team5.movieguide.data.repository.MovieRepositoryImpl
import com.team5.movieguide.domain.model.Movie
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/**
 * Unit-тесты Offline-first логики MovieRepositoryImpl (кэш Room, ошибки сети, личные оценки).
 * Владелец: Участник 4 (Architecture / QA).
 */
class MovieRepositoryTest {

    private lateinit var api: KinopoiskApiService
    private lateinit var dao: MovieDao
    private lateinit var repository: MovieRepositoryImpl

    @Before
    fun setUp() {
        api = mockk()
        dao = mockk(relaxed = true)
        repository = MovieRepositoryImpl(api = api, dao = dao)
    }

    @Test
    fun `refreshNewReleases saves API movies into Room cache`() = runTest {
        val dto = FilmItemDto(
            id = 101,
            nameRu = "Дюна: Часть вторая",
            year = "2024",
            rating = "8.3"
        )
        coEvery { api.getNewReleases(any(), any()) } returns FilmsCollectionResponseDto(
            total = 1,
            items = listOf(dto)
        )

        val result = repository.refreshNewReleases()

        assertTrue(result is NetworkResult.Success)
        coVerify(exactly = 1) {
            dao.replaceCachedFeed(match { list ->
                list.size == 1 && list.first().id == 101 && list.first().title == "Дюна: Часть вторая"
            })
        }
    }

    @Test
    fun `refreshNewReleases returns offline error on IOException without crashing`() = runTest {
        coEvery { api.getNewReleases(any(), any()) } throws IOException("No network")

        val result = repository.refreshNewReleases()

        assertTrue(result is NetworkResult.Error)
        assertTrue((result as NetworkResult.Error).isOffline)
        coVerify(exactly = 0) { dao.replaceCachedFeed(any()) }
    }

    @Test
    fun `searchMovies falls back to local Room cache when offline`() = runTest {
        every { dao.observeUserMovies() } returns flowOf(emptyList())
        coEvery { api.searchMovies(any(), any()) } throws IOException("Airplane mode")
        coEvery { dao.searchCachedMovies("Дюна") } returns listOf(
            CachedMovieEntity(
                id = 101,
                title = "Дюна: Часть вторая",
                posterUrl = null,
                overview = "Фантастика",
                year = 2024,
                apiRating = 8.3
            )
        )

        val result = repository.searchMovies("Дюна")

        assertTrue(result is NetworkResult.Success)
        val movies = (result as NetworkResult.Success).data
        assertEquals(1, movies.size)
        assertEquals("Дюна: Часть вторая", movies.first().title)
    }

    @Test
    fun `setUserRating clamps rating into 1 to 10 and persists via Room`() = runTest {
        val movie = Movie(
            id = 7,
            title = "Начало",
            posterUrl = null,
            overview = "Сны",
            year = 2010,
            apiRating = 8.7
        )
        every { dao.observeUserMovie(7) } returns flowOf(null)
        val savedSlot = slot<UserMovieEntity>()
        coEvery { dao.upsertUserMovie(capture(savedSlot)) } returns Unit

        repository.setUserRating(movie, 15)

        assertEquals(10, savedSlot.captured.userRating)
        assertEquals(7, savedSlot.captured.movieId)
    }

    @Test
    fun `offline details load a single cached movie by id`() = runTest {
        every { dao.observeUserMovie(7) } returns flowOf(null)
        coEvery { api.getMovieDetails(7) } throws IOException("Offline")
        coEvery { dao.getCachedMovieById(7) } returns CachedMovieEntity(7, "Начало", null, "", 2010, 8.7)

        val result = repository.getMovieDetails(7)

        assertTrue(result is NetworkResult.Success)
        assertEquals(7, (result as NetworkResult.Success).data.id)
    }

    @Test
    fun `removing a bookmark keeps the rating until it is cleared`() = runTest {
        val movie = Movie(7, "Начало", null, "", 2010, 8.7)
        val saved = UserMovieEntity(7, "Начало", null, "", 2010, 8.7, true, 9)
        every { dao.observeUserMovie(7) } returns flowOf(saved)

        repository.toggleWatchlist(movie)
        coVerify { dao.upsertUserMovie(match { !it.isInWatchlist && it.userRating == 9 }) }
        coVerify(exactly = 0) { dao.deleteUserMovieById(any()) }

        every { dao.observeUserMovie(7) } returns flowOf(saved.copy(isInWatchlist = false))
        repository.setUserRating(movie, null)
        coVerify(exactly = 1) { dao.deleteUserMovieById(7) }
    }
}
