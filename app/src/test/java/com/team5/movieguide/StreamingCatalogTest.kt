package com.team5.movieguide

import com.team5.movieguide.data.streaming.StreamingCatalog
import com.team5.movieguide.data.streaming.SubtitleLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamingCatalogTest {

    @Test
    fun `episodesFor returns playable episode list with valid timestamps`() {
        val episodes = StreamingCatalog.episodesFor(689, "Гарри Поттер")
        assertTrue(episodes.size >= 4)
        assertTrue(episodes.first().title.contains("Гарри Поттер"))
        assertTrue(episodes.all { it.streamUrl.startsWith("https://") })
        assertTrue(episodes.all { it.introEndMs > it.introStartMs })
    }

    @Test
    fun `subtitleAt respects language selection and OFF state`() {
        assertNull(StreamingCatalog.subtitleAt(5_000L, SubtitleLanguage.OFF))
        val ru = StreamingCatalog.subtitleAt(5_000L, SubtitleLanguage.RU)
        val en = StreamingCatalog.subtitleAt(5_000L, SubtitleLanguage.EN)
        assertNotNull(ru)
        assertNotNull(en)
        assertTrue(ru != en)
    }

    @Test
    fun `soundtrackAt and fallbackActors return non-empty X-Ray metadata`() {
        val song = StreamingCatalog.soundtrackAt(5_000L)
        assertEquals("Hans Zimmer", song.artist)
        assertTrue(StreamingCatalog.fallbackActors().isNotEmpty())
    }
}
