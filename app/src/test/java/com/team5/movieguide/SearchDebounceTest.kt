package com.team5.movieguide

import com.team5.movieguide.data.remote.NetworkResult
import com.team5.movieguide.data.repository.MovieRepository
import com.team5.movieguide.domain.model.Movie
import com.team5.movieguide.domain.model.UiState
import com.team5.movieguide.presentation.SearchViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit-тест проверки debounce в поиске через Flow.
 * Владелец: Участник 4 (Architecture / QA).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchDebounceTest {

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
    fun `fast typing triggers only one repository search after debounce`() = runTest {
        val repository = mockk<MovieRepository>()
        val sampleMovie = Movie(
            id = 1,
            title = "Интерстеллар",
            posterUrl = null,
            overview = "Фантастика",
            year = 2014,
            apiRating = 8.6
        )
        coEvery { repository.searchMovies("Интерстеллар") } returns NetworkResult.Success(listOf(sampleMovie))

        val viewModel = SearchViewModel(repository = repository, debounceMs = 500L)
        val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.onQueryChange("Инт")
        advanceTimeBy(200L)
        viewModel.onQueryChange("Интер")
        advanceTimeBy(200L)
        viewModel.onQueryChange("Интерстеллар")
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.searchMovies("Интерстеллар") }
        assertTrue(viewModel.uiState.value is UiState.Success)
        collectJob.cancel()
    }
}
