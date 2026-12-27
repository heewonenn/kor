package com.team5.movieguide

import com.team5.movieguide.data.remote.dto.FilmItemDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KinopoiskDtosTest {

    @Test
    fun `parsedRating handles decimal, comma, null string, percent and imdb fallback`() {
        assertEquals(8.7, FilmItemDto(rating = "8.7").parsedRating()!!, 0.001)
        assertEquals(8.2, FilmItemDto(rating = "8,2").parsedRating()!!, 0.001)
        assertNull(FilmItemDto(rating = "null").parsedRating())
        assertNull(FilmItemDto(rating = "85%").parsedRating())
        assertEquals(7.9, FilmItemDto(rating = "85%", ratingImdb = 7.9).parsedRating()!!, 0.001)
    }

    @Test
    fun `parsedYear extracts four digit year and ignores null`() {
        assertEquals(2014, FilmItemDto(year = "2014").parsedYear())
        assertEquals(2020, FilmItemDto(year = "2020-2024").parsedYear())
        assertNull(FilmItemDto(year = "null").parsedYear())
        assertNull(FilmItemDto(year = "").parsedYear())
    }

    @Test
    fun `parsedFilmLengthMinutes supports both v2_2 integer minutes and v2_1 HH_mm format`() {
        assertEquals(169, FilmItemDto(filmLength = "169").parsedFilmLengthMinutes())
        assertEquals(169, FilmItemDto(filmLength = "02:49").parsedFilmLengthMinutes())
        assertNull(FilmItemDto(filmLength = "null").parsedFilmLengthMinutes())
        assertNull(FilmItemDto(filmLength = null).parsedFilmLengthMinutes())
    }
}
