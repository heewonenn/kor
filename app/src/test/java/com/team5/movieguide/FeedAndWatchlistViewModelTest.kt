package com.team5.movieguide

import com.team5.movieguide.data.remote.NetworkResult
import com.team5.movieguide.data.repository.MovieRepository
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import com.team5.movieguide.presentation.FeedViewModel
import com.team5.movieguide.presentation.WatchlistFilter
import com.team5.movieguide.presentation.WatchlistViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit-тесты FeedViewModel (Offline-first состояния) и WatchlistViewModel (фильтры).
 * Владелец: Участник 4 (Architecture / QA).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FeedAndWatchlistViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `FeedViewModel shows cached movies with isOffline true when network fails`() = runTest {
        val cached = listOf(
            Movie(
                id = 1,
                title = "Интерстеллар",
                posterUrl = null,
                overview = "Космос",
                year = 2014,
                apiRating = 8.6
            )
        )
        val repository = mockk<MovieRepository>()
        every { repository.observeNewReleases() } returns flowOf(cached)
        coEvery { repository.refreshNewReleases(any()) } returns NetworkResult.Error(
            message = "Нет подключения к интернету",
            isOffline = true
        )

        val viewModel = FeedViewModel(repository = repository, autoRefresh = true)
        val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        val success = state as UiState.Success
        assertEquals(1, success.data.size)
        assertTrue(success.isOffline)
        collectJob.cancel()
    }

    @Test
    fun `FeedViewModel shows Error when cache is empty and network fails`() = runTest {
        val repository = mockk<MovieRepository>()
        every { repository.observeNewReleases() } returns flowOf(emptyList())
        coEvery { repository.refreshNewReleases(any()) } returns NetworkResult.Error(
            message = "Нет подключения к интернету",
            isOffline = true
        )

        val viewModel = FeedViewModel(repository = repository, autoRefresh = true)
        val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Error)
        assertEquals("Нет подключения к интернету", (state as UiState.Error).message)
        collectJob.cancel()
    }

    @Test
    fun `WatchlistViewModel filters watchlist and rated movies accurately`() = runTest {
        val movies = listOf(
            Movie(1, "Фильм в закладках", null, "", 2024, 8.0, isInWatchlist = true, userRating = null),
            Movie(2, "Оцененный фильм", null, "", 2023, 7.5, isInWatchlist = false, userRating = 9),
            Movie(3, "И в закладках, и оценен", null, "", 2022, 8.4, isInWatchlist = true, userRating = 10)
        )
        val repository = mockk<MovieRepository>()
        every { repository.observeWatchlistOnly() } returns flowOf(listOf(movies[0], movies[2]))
        every { repository.observeRatedMovies() } returns flowOf(listOf(movies[2], movies[1]))
        every { repository.observeWatchlist() } returns flowOf(movies)

        val viewModel = WatchlistViewModel(repository = repository)
        val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()

        assertEquals(3, (viewModel.uiState.value as UiState.Success).data.size)

        viewModel.onFilterChange(WatchlistFilter.WATCHLIST_ONLY)
        runCurrent()
        assertEquals(listOf(movies[0], movies[2]), (viewModel.uiState.value as UiState.Success).data)

        viewModel.onFilterChange(WatchlistFilter.RATED_ONLY)
        runCurrent()
        val rated = (viewModel.uiState.value as UiState.Success).data
        assertEquals(2, rated.size)
        assertEquals(10, rated.first().userRating)

        collectJob.cancel()
    }
}
