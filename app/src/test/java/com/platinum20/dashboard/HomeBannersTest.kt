package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.LooseItem
import com.platinum20.dashboard.ui.screens.LooseKind
import com.platinum20.dashboard.ui.screens.appuntiParts
import com.platinum20.dashboard.ui.screens.homeBanners
import org.junit.Assert.assertEquals
import org.junit.Test

/** I tre banner della Home di Spotify e YouTube e i salvati in fondo ad Appunti (Antonio 2 dic). */
class HomeBannersTest {
    @Test
    fun treBannerNellOrdine() {
        val music = homeBanners(video = false, liked = 12, saved = 1)
        assertEquals(listOf("Brani che ti piacciono", "Salvati", "Cronologia"), music.map { it.title })
        assertEquals(listOf("12 brani", "1 salvato"), music.take(2).map { it.line })
        assertEquals(listOf(Routes.LIKED_TRACKS, Routes.savedMedia(false), Routes.MUSIC_ALL), music.map { it.route })
        val video = homeBanners(video = true, liked = null, saved = 0)
        assertEquals("quelli col cuore", video[0].line)
        assertEquals(listOf(Routes.LIKED_VIDEOS, Routes.savedMedia(true), Routes.YOUTUBE_FEED), video.map { it.route })
    }

    @Test
    fun appuntiDivisiInNoteMediaNews() {
        val note = LooseItem("n", LooseKind.NOTE, "Idea")
        val parts = listOf(note).appuntiParts()
        assertEquals(listOf(note), parts.notes)
        assertEquals(emptyList<LooseItem>(), parts.media + parts.news)
    }
}
