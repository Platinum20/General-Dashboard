package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.MiniTuck
import com.platinum20.dashboard.ui.screens.VideoSlide
import com.platinum20.dashboard.ui.screens.VideoStage
import com.platinum20.dashboard.ui.screens.VideoStage.Host
import com.platinum20.dashboard.ui.screens.posterShown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.771: un solo schermo del video, ospitato dalla pagina o dal mini player, e un solo gesto sul video. */
class VideoStageTest {
    @Test
    fun laPaginaOspitaIlVideoSoloQuandoEAperta() {
        assertEquals(Host.PAGE, VideoStage.host(onPlayerPage = true, hasSlot = true, hasVideo = true, tucked = false))
        // Appena aperta, prima di essere misurata: si aspetta (il video resta dov'era).
        assertEquals(Host.WAIT, VideoStage.host(onPlayerPage = true, hasSlot = false, hasVideo = true, tucked = false))
        // Il player della musica con un video del telefono ha il suo schermo.
        assertEquals(Host.NONE, VideoStage.host(true, hasSlot = false, hasVideo = true, tucked = false, slotExpected = false))
        // La pagina che esce (lo spazio c'è ancora) non tiene il video: va nel mini player.
        assertEquals(Host.MINI, VideoStage.host(onPlayerPage = false, hasSlot = true, hasVideo = true, tucked = false))
        assertEquals(Host.NONE, VideoStage.host(onPlayerPage = false, hasSlot = false, hasVideo = true, tucked = true))
        assertEquals(Host.NONE, VideoStage.host(onPlayerPage = true, hasSlot = true, hasVideo = false, tucked = false))
    }

    @Test
    fun siVolaSoloTraDueOspitiVeri() {
        assertTrue(VideoStage.flies(Host.PAGE, Host.MINI))
        assertTrue(VideoStage.flies(Host.MINI, Host.PAGE))
        assertFalse(VideoStage.flies(Host.NONE, Host.PAGE))
        assertFalse(VideoStage.flies(Host.MINI, Host.NONE))
        assertFalse(VideoStage.flies(Host.PAGE, Host.PAGE))
    }

    @Test
    fun laMiniaturaSoloAlPrimoCaricamento() {
        assertTrue(posterShown(loading = true, link = "a", seenLink = null))
        assertFalse(posterShown(loading = true, link = "a", seenLink = "a"))
        assertFalse(posterShown(loading = false, link = "a", seenLink = null))
    }

    @Test
    fun ilGestoSiDecideDalPrimoMovimento() {
        val slop = 20f
        val dead = 120f
        assertEquals(VideoSlide.Kind.WAIT, VideoSlide.decide(5f, 5f, false, true, false, slop, dead))
        assertEquals(VideoSlide.Kind.SEEK, VideoSlide.decide(60f, 5f, false, true, false, slop, dead))
        // Vicino ai bordi (gesto Indietro) o in diretta lo scorrimento di lato non parte.
        assertEquals(VideoSlide.Kind.IGNORE, VideoSlide.decide(60f, 5f, false, false, false, slop, dead))
        assertEquals(VideoSlide.Kind.PULL, VideoSlide.decide(3f, 40f, false, true, false, slop, dead))
        assertEquals(VideoSlide.Kind.PULL, VideoSlide.decide(3f, -40f, false, true, false, slop, dead))
        // A schermo intero il verticale è il volume, dopo la zona morta.
        assertEquals(VideoSlide.Kind.WAIT, VideoSlide.decide(3f, 40f, true, true, true, slop, dead))
        assertEquals(VideoSlide.Kind.VOLUME, VideoSlide.decide(3f, 160f, true, true, true, slop, dead))
        assertEquals(VideoSlide.Kind.IGNORE, VideoSlide.decide(3f, 160f, true, true, false, slop, dead))
    }

    @Test
    fun lasciatoGiuVaNelMiniPlayer() {
        assertTrue(VideoSlide.docks(400f, 2000f, 0f))
        assertFalse(VideoSlide.docks(200f, 2000f, 0f))
        assertTrue(VideoSlide.docks(50f, 2000f, 2_000f))
    }

    @Test
    fun angoloInAltoOInBasso() {
        assertTrue(MiniTuck.corner(0.8f, 1f, -2f))
        assertFalse(MiniTuck.corner(0.2f, 0f, 2f))
        assertTrue(MiniTuck.corner(0.85f, 1f, 0f))
        assertFalse(MiniTuck.corner(0.45f, 0.3f, 0f))
        assertTrue(MiniTuck.corner(0.4f, 0.45f, 0f))
    }
}
