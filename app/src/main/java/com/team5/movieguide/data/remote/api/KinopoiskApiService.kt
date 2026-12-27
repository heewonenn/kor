package com.team5.movieguide.data.remote.api

import com.team5.movieguide.data.remote.dto.FilmItemDto
import com.team5.movieguide.data.remote.dto.FilmVideosResponseDto
import com.team5.movieguide.data.remote.dto.FilmsCollectionResponseDto
import com.team5.movieguide.data.remote.dto.SearchResponseDto
import com.team5.movieguide.data.remote.dto.StaffMemberDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Доступные типы подборок для эндпоинта /api/v2.2/films/collections.
 */
object KinopoiskCollectionType {
    const val TOP_POPULAR_ALL = "TOP_POPULAR_ALL"
    const val TOP_POPULAR_MOVIES = "TOP_POPULAR_MOVIES"
    const val POPULAR_SERIES = "POPULAR_SERIES"
    const val TOP_250_MOVIES = "TOP_250_MOVIES"
    const val TOP_250_TV_SHOWS = "TOP_250_TV_SHOWS"
}

/**
 * Retrofit-интерфейс для Kinopoisk API Unofficial (https://kinopoiskapiunofficial.tech).
 * Все методы объявлены как suspend для интеграции с Kotlin Coroutines.
 */
interface KinopoiskApiService {

    /**
     * Загрузка ленты популярных новинок и подборок.
     */
    @GET("api/v2.2/films/collections")
    suspend fun getNewReleases(
        @Query("type") type: String = KinopoiskCollectionType.TOP_POPULAR_ALL,
        @Query("page") page: Int = 1
    ): FilmsCollectionResponseDto

    /**
     * Поиск фильмов и сериалов по ключевому слову.
     */
    @GET("api/v2.1/films/search-by-keyword")
    suspend fun searchMovies(
        @Query("keyword") keyword: String,
        @Query("page") page: Int = 1
    ): SearchResponseDto

    /**
     * Получение полной информации о фильме/сериале по его kinopoiskId.
     */
    @GET("api/v2.2/films/{id}")
    suspend fun getMovieDetails(
        @Path("id") id: Int
    ): FilmItemDto

    /**
     * Получение списка актёров и съёмочной группы фильма (для X-Ray на паузе).
     */
    @GET("api/v1/staff")
    suspend fun getMovieStaff(
        @Query("filmId") filmId: Int
    ): List<StaffMemberDto>

    /**
     * Получение официальных трейлеров и фрагментов фильма (Kinopoisk Widget / YouTube).
     */
    @GET("api/v2.2/films/{id}/videos")
    suspend fun getMovieVideos(
        @Path("id") id: Int
    ): FilmVideosResponseDto
}
