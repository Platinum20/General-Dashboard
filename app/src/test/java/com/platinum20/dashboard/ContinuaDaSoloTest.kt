package com.platinum20.dashboard

import com.platinum20.dashboard.media.QueueEntry
import com.platinum20.dashboard.media.QueueFill
import com.platinum20.dashboard.media.QueueOps
import com.platinum20.dashboard.media.QueueState
import com.platinum20.dashboard.media.Repeat
import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.ResumeKind
import com.platinum20.dashboard.ui.screens.QueueLook
import com.platinum20.dashboard.ui.screens.VideoSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** ∞ "Continua da solo" (2026-12-16): le voci di Canvas stanno sempre in fondo, sotto "Poi, da solo". */
class ContinuaDaSoloTest {
    private fun item(key: String, kind: ResumeKind = ResumeKind.SPOTIFY) = ResumeItem(kind, key, key, at = 0)
    private fun e(id: Long, auto: Boolean = false, kind: ResumeKind = ResumeKind.SPOTIFY) = QueueEntry(id, item("k$id", kind), auto = auto)
    private fun ids(s: QueueState) = s.entries.map { it.id }

    @Test fun quelloCheAggiungiVaSopraQuelleDiCanvas() {
        val s = QueueState(listOf(e(1), e(2), e(3, auto = true), e(4, auto = true)), 0)
        val added = QueueOps.add(s, item("nuovo"), 9, manual = true)
        assertEquals(listOf(1L, 2L, 9L, 3L, 4L), ids(added))
        assertEquals(listOf(1L, 2L, 9L, 3L, 4L, 10L), ids(QueueOps.add(added, item("altro"), 10, auto = true)))
    }

    @Test fun spentoToglieSoloQuelleDiCanvasAncoraDaSentire() {
        // La 2 (di Canvas) suona adesso: resta; la 4 deve ancora venire: esce.
        val s = QueueState(listOf(e(1), e(2, auto = true), e(3), e(4, auto = true)), 1)
        val kept = QueueOps.dropAuto(s)
        assertEquals(listOf(1L, 2L, 3L), ids(kept))
        assertEquals(1, kept.current)
    }

    @Test fun trascinataSopraUnaTuaDiventaTua() {
        val s = QueueState(listOf(e(1), e(5, auto = true), e(2), e(3, auto = true)), 0)
        val settled = QueueOps.settleAuto(s)
        assertEquals(listOf(false, false, false, true), settled.entries.map { it.auto })
        val already = QueueState(listOf(e(1), e(2), e(3, auto = true)), 0)
        assertTrue(QueueOps.settleAuto(already) === already)
    }

    @Test fun proposteDelVideoSoloAFineCoda() {
        val yt = ResumeKind.YOUTUBE
        val end = QueueState(listOf(e(1, kind = yt)), 0)
        assertTrue(QueueFill.videoNeeded(end))
        assertFalse(QueueFill.videoNeeded(QueueState(listOf(e(1, kind = yt), e(2, kind = yt)), 0)))
        val picked = QueueFill.pickVideos(end, listOf(item("k1", yt), item("a", yt), item("a", yt), item("b", yt), item("c", yt), item("d", yt)))
        assertEquals(listOf("a", "b", "c"), picked.map { it.key })
    }

    @Test fun allaFineDiceLaSceltaGiusta() {
        assertEquals("Ripeti", VideoSettings.endChoices[VideoSettings.endIndex(Repeat.ONE)])
        assertEquals("Coda", VideoSettings.endChoices[VideoSettings.endIndex(Repeat.OFF)])
        assertEquals("Coda", VideoSettings.endChoices[VideoSettings.endIndex(Repeat.ALL)])
        assertEquals("Automatico", VideoSettings.endChoices[VideoSettings.endIndex(Repeat.CONTINUE)])
        assertEquals(listOf(Repeat.ONE, Repeat.OFF, Repeat.CONTINUE), (0..2).map(VideoSettings::endMode))
        assertTrue(QueueLook.nothingNext(false).contains("∞"))
    }
}
