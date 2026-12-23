package com.team5.movieguide.data.remote.api

import com.team5.movieguide.data.remote.dto.FilmItemDto
import com.team5.movieguide.data.remote.dto.FilmsCollectionResponseDto
import com.team5.movieguide.data.remote.dto.SearchResponseDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit-интерфейс для Kinopoisk API Unofficial (https://kinopoiskapiunofficial.tech).
 * TODO (Участник 2 - Network): доработать параметры пагинации/фильтрации и протестировать запросы.
 */
interface KinopoiskApiService {

    @GET("api/v2.2/films/collections")
    suspend fun getNewReleases(
        @Query("type") type: String = "TOP_POPULAR_ALL",
        @Query("page") page: Int = 1
    ): FilmsCollectionResponseDto

    @GET("api/v2.1/films/search-by-keyword")
    suspend fun searchMovies(
        @Query("keyword") keyword: String,
        @Query("page") page: Int = 1
    ): SearchResponseDto

    @GET("api/v2.2/films/{id}")
    suspend fun getMovieDetails(
        @Path("id") id: Int
    ): FilmItemDto
}
