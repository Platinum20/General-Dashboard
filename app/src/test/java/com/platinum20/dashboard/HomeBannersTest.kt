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
        assertEquals(listOf("Mi piace", "Salvati", "Cronologia"), music.map { it.title })
        assertEquals(listOf("12 brani", "1 salvato"), music.take(2).map { it.line })
        assertEquals(listOf(Routes.LIKED_TRACKS, Routes.savedMedia(false), Routes.MUSIC_ALL), music.map { it.route })
        val video = homeBanners(video = true, liked = null, saved = 0)
        assertEquals("col cuore", video[0].line)
        assertEquals("nessuno", video[1].line)
        assertEquals(listOf(Routes.LIKED_VIDEOS, Routes.savedMedia(true), Routes.YOUTUBE_FEED), video.map { it.route })
    }

    @Test
    fun righeDellaPaginaMiPiace() {
        assertEquals("12 brani · 36 min", com.platinum20.dashboard.ui.screens.likedDetail(12, video = false, totalMs = 36 * 60_000L))
        assertEquals("1 brano", com.platinum20.dashboard.ui.screens.likedDetail(1, video = false, totalMs = 0))
        assertEquals("3 video · 1 h", com.platinum20.dashboard.ui.screens.likedDetail(3, video = true, totalMs = 3_600_000L))
        assertEquals("", com.platinum20.dashboard.ui.screens.likedDetail(0, video = true, totalMs = 0))
    }

    @Test
    fun appuntiDivisiInNoteMediaNews() {
        val note = LooseItem("n", LooseKind.NOTE, "Idea")
        val parts = listOf(note).appuntiParts()
        assertEquals(listOf(note), parts.notes)
        assertEquals(emptyList<LooseItem>(), parts.media + parts.news)
    }
}
