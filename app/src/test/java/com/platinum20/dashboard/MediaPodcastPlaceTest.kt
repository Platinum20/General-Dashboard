package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.SearchFilter
import org.junit.Assert.assertEquals
import org.junit.Test

/** 1.437: i podcast stanno in Musica, e dal 2026-12-07 anche la radio; tirando giù si cerca nel posto giusto. */
class MediaPodcastPlaceTest {
    @Test fun daiPodcastSiCercaInMusica() {
        assertEquals(SearchFilter.MUSIC, SearchFilter.forRoute("media/podcast"))
        assertEquals(SearchFilter.MUSIC, SearchFilter.forRoute("media/spotify"))
    }

    @Test fun dallaRadioSiCercaInMusica() {
        assertEquals(SearchFilter.MUSIC, SearchFilter.forRoute("media/radio"))
    }
}

/** 1.442: la fila Video di Media va dal video più nuovo delle iscrizioni; quelli senza data in fondo. */
class MediaVideoOrderTest {
    private fun v(id: String, at: Long?) = com.platinum20.dashboard.media.youtube.YtVideo(
        id, id, "c", "c", at?.let { java.time.Instant.ofEpochSecond(it) },
    )

    @Test fun dalPiuNuovo() {
        val out = com.platinum20.dashboard.ui.screens.MediaShelves.newestFirst(listOf(v("a", 10), v("b", null), v("c", 30), v("d", 20)))
        assertEquals(listOf("c", "d", "a", "b"), out.map { it.id })
    }
}
