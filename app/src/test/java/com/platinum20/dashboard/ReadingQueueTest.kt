package com.platinum20.dashboard

import com.platinum20.dashboard.media.EngineNow
import com.platinum20.dashboard.media.PlaySource
import com.platinum20.dashboard.media.Playback
import com.platinum20.dashboard.media.ResumeKind
import com.platinum20.dashboard.news.ReadingKind
import com.platinum20.dashboard.news.Readings
import com.platinum20.dashboard.news.RecapListening
import com.platinum20.dashboard.news.SpeechChapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Le letture (notizie, note, il punto del giorno) come voci della coda unica (2026-12-15). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReadingQueueTest {
    private val script = listOf("Titolo della nota.", "Il primo paragrafo, abbastanza lungo da contare.")

    @Test
    fun unaNotaDiventaUnaVoceDellaCoda() {
        val item = Readings.item(ReadingKind.NOTE, "Spesa", script, "", "", at = 42)
        assertEquals(ResumeKind.READING, item.kind)
        assertEquals("Spesa", item.title)
        assertEquals("Nota", item.subtitle)
        assertEquals(ReadingKind.NOTE, Readings.kindOf(item))
        assertTrue(item.durationMs > 0)
        assertEquals(42L, item.at)
    }

    @Test
    fun laNotiziaPortaLaFonteELoStessoTestoLaStessaChiave() {
        val a = Readings.item(ReadingKind.ARTICLE, "Sciopero", script, "Il Post", "https://x/y.jpg", at = 1)
        val b = Readings.item(ReadingKind.ARTICLE, "Sciopero", script, "Il Post", "", at = 2)
        assertEquals("Notizia · Il Post", a.subtitle)
        assertEquals(a.key, b.key)
        assertNotEquals(a.key, Readings.keyOf("Sciopero", script + "altro"))
    }

    @Test
    fun laCopertinaSaCosaSiLegge() {
        assertEquals(ReadingKind.NOTE, Readings.kindOfLabel("Nota"))
        assertEquals(ReadingKind.ARTICLE, Readings.kindOfLabel("Notizia · Il Post"))
        assertEquals(ReadingKind.RECAP, Readings.kindOfLabel("Il punto del giorno"))
        assertEquals(ReadingKind.RECAP, Readings.kindOfLabel(""))
    }

    @Test
    fun ilPlayerMostraLaLetturaComeLeAltreVoci() {
        val item = Readings.item(ReadingKind.NOTE, "Spesa", script, "", "", at = 1)
        val speech = RecapListening(
            part = 1, total = 2, speaking = true, positionMs = 2_000, durationMs = 6_000, title = "Spesa",
            chapters = listOf(SpeechChapter("Spesa", 0), SpeechChapter("Il primo paragrafo", 1_000)),
        )
        val shown = Playback.playing(EngineNow(7, item, playing = true, loading = false, positionMs = 2_000, durationMs = 6_000), speech)
        assertEquals(PlaySource.SPEECH, shown.source)
        assertEquals("Spesa", shown.title)
        assertEquals("Il primo paragrafo", shown.subtitle)
        assertEquals("Nota", shown.coverLabel)
        assertTrue(shown.canSeek)
        // Sul titolo (prima parte) la riga sotto non lo ripete: dice cosa si legge.
        val onTitle = Playback.playing(EngineNow(7, item, playing = true, loading = false), speech.copy(part = 0))
        assertEquals("Nota", onTitle.subtitle)
    }
}
