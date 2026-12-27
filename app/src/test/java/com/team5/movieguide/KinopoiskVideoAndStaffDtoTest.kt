package com.team5.movieguide

import com.team5.movieguide.data.remote.dto.CountryDto
import com.team5.movieguide.data.remote.dto.FilmItemDto
import com.team5.movieguide.data.remote.dto.FilmVideoDto
import com.team5.movieguide.data.remote.dto.GenreDto
import com.team5.movieguide.data.remote.dto.StaffMemberDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KinopoiskVideoAndStaffDtoTest {

    @Test
    fun `toEmbedUrl keeps Kinopoisk widget URL and converts YouTube links to embed`() {
        val kpUrl = "https://widgets.kinopoisk.ru/discovery/trailer/5782?onlyPlayer=1&autoplay=1&cover=1"
        assertEquals(
            kpUrl,
            FilmVideoDto(url = kpUrl, name = "Трейлер", site = "KINOPOISK_WIDGET").toEmbedUrl()
        )
        assertEquals(
            "https://www.youtube.com/embed/abc123XYZ?autoplay=1&playsinline=1",
            FilmVideoDto(url = "https://www.youtube.com/watch?v=abc123XYZ&t=10s", site = "YOUTUBE").toEmbedUrl()
        )
        assertEquals(
            "https://www.youtube.com/embed/shortId99?autoplay=1&playsinline=1",
            FilmVideoDto(url = "https://youtu.be/shortId99?si=test", site = "YOUTUBE").toEmbedUrl()
        )
        assertNull(FilmVideoDto(url = "not-a-url", site = "UNKNOWN").toEmbedUrl())
    }

    @Test
    fun `staff and film display helpers fall back safely`() {
        assertEquals("Дэниел Рэдклифф", StaffMemberDto(nameRu = "Дэниел Рэдклифф", nameEn = "Daniel Radcliffe").displayName())
        assertEquals("Daniel Radcliffe", StaffMemberDto(nameRu = "", nameEn = "Daniel Radcliffe").displayName())
        assertEquals("Актёр", StaffMemberDto(nameRu = null, nameEn = null).displayName())

        val film = FilmItemDto(
            nameRu = "Гарри Поттер",
            genres = listOf(GenreDto("фэнтези"), GenreDto("приключения")),
            countries = listOf(CountryDto("Великобритания"), CountryDto("США")),
            shortDescription = "Краткое описание"
        )
        assertEquals("фэнтези, приключения", film.genresText())
        assertEquals("Великобритания, США", film.countriesText())
        assertEquals("Гарри Поттер", film.displayTitle())
        assertEquals("Краткое описание", film.displayDescription())
    }
}
