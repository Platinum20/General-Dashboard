package com.platinum20.dashboard

import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.ResumeKind
import com.platinum20.dashboard.today.HomeResume
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** La card Riprendi A (2026-12-08): «mancano», quando l'hai lasciata, Togli. */
class HomeResumeCardTest {
    private val min = 60_000L
    private fun ms(d: Int, h: Int, m: Int) = LocalDateTime.of(2026, 12, d, h, m).toInstant(ZoneOffset.UTC).toEpochMilli()
    private fun item(pos: Long, dur: Long, at: Long = ms(8, 18, 0), kind: ResumeKind = ResumeKind.YOUTUBE) =
        ResumeItem(kind, "k", "Titolo", "Geopop", positionMs = pos, durationMs = dur, at = at)

    @Test
    fun quantoManca() {
        assertEquals("mancano 32 min", HomeResume.left(item(13 * min, 45 * min)))
        assertEquals("mancano 1 h 7 min", HomeResume.left(item(10 * min, 77 * min)))
        assertEquals("mancano 2 h", HomeResume.left(item(10 * min, 130 * min)))
        assertEquals("manca 1 min", HomeResume.left(item(44 * min + 30_000, 45 * min)))
        assertEquals("da 12:30", HomeResume.left(item(750_000, 0)))
        assertEquals("", HomeResume.left(item(0, 45 * min)))
        assertEquals("mancano 32 min · Geopop", HomeResume.detail(item(13 * min, 45 * min)))
    }

    @Test
    fun quandoLHaiLasciata() {
        val now = ms(8, 19, 0)
        assertEquals("oggi, 08:15", HomeResume.whenLeft(ms(8, 8, 15), now, ZoneOffset.UTC))
        assertEquals("ieri, 23:10", HomeResume.whenLeft(ms(7, 23, 10), now, ZoneOffset.UTC))
    }

    @Test
    fun videoLarghiIlRestoQuadrato() {
        assertTrue(HomeResume.wide(ResumeKind.YOUTUBE))
        assertTrue(HomeResume.wide(ResumeKind.VIDEO))
        assertFalse(HomeResume.wide(ResumeKind.SPOTIFY))
        assertFalse(HomeResume.wide(ResumeKind.PODCAST))
    }

    @Test
    fun toltoNonTornaFinoAllaProssimaVolta() {
        val now = ms(8, 19, 0)
        val first = item(13 * min, 45 * min)
        val gone = setOf(HomeResume.dismissKey(first))
        assertNull(HomeResume.pick(listOf(first), now, false, gone))
        // Riascoltato: l'ora cambia e la card torna.
        val again = first.copy(at = ms(8, 18, 30))
        assertEquals(again, HomeResume.pick(listOf(again), now, false, gone))
    }

    @Test
    fun laStessaCardInCorsoEInPausa() {
        assertEquals("In corso", HomeResume.stateLabel(true))
        assertEquals("In pausa", HomeResume.stateLabel(false))
        val live = HomeResume.live(item(0, 0), 13 * min, 45 * min, now = ms(8, 19, 0))
        assertEquals("mancano 32 min · Geopop", HomeResume.detail(live))
        assertEquals(ms(8, 19, 0), live.at)
        // La radio non ha un punto né una durata.
        val radio = HomeResume.live(item(0, 0, kind = ResumeKind.RADIO), 5 * min, 0, now = 1)
        assertEquals("", HomeResume.left(radio))
    }
}
