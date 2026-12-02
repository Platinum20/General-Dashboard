package com.platinum20.dashboard

import com.platinum20.dashboard.diag.DiagParse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagParseTest {
    private fun stat(name: String, utime: Long, stime: Long) =
        "1234 ($name) S 1 2 3 4 5 6 7 8 9 10 $utime $stime 0 0 20 0 1 0 100 0 0"

    @Test
    fun `legge nome e tempo anche con spazi e parentesi nel nome`() {
        assertEquals(DiagParse.ThreadTicks("RenderThread", 150), DiagParse.threadTicks(stat("RenderThread", 100, 50)))
        assertEquals(DiagParse.ThreadTicks("Exo (play) x", 7), DiagParse.threadTicks(stat("Exo (play) x", 5, 2)))
        assertNull(DiagParse.threadTicks("rotto"))
    }

    @Test
    fun `i thread con lo stesso nome si sommano e i piu pesanti vengono prima`() {
        val before = mapOf(1 to DiagParse.ThreadTicks("RenderThread", 100), 2 to DiagParse.ThreadTicks("DefaultDispatch", 0), 3 to DiagParse.ThreadTicks("DefaultDispatch", 0))
        val after = mapOf(
            1 to DiagParse.ThreadTicks("RenderThread", 400),
            2 to DiagParse.ThreadTicks("DefaultDispatch", 100),
            3 to DiagParse.ThreadTicks("DefaultDispatch", 100),
            // Nato dopo il campione di prima: non si conta (non si sa da quando gira).
            4 to DiagParse.ThreadTicks("Nuovo", 999),
        )
        // 10 secondi a 100 tick al secondo: 300 tick = 30% di un core.
        assertEquals(listOf("RenderThread" to 30, "DefaultDispatch" to 20), DiagParse.topThreads(before, after, 100, 10.0))
    }

    @Test
    fun `stato termico e decoder`() {
        assertEquals("moderato", DiagParse.thermalName(2))
        assertTrue(DiagParse.isSoftwareDecoder("c2.android.vp9.decoder"))
        assertTrue(DiagParse.isSoftwareDecoder("OMX.google.h264.decoder"))
        assertFalse(DiagParse.isSoftwareDecoder("c2.qti.avc.decoder"))
        assertFalse(DiagParse.isSoftwareDecoder("c2.exynos.h264.decoder"))
    }
}
