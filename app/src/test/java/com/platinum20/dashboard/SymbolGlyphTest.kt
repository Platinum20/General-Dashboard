package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.inkOrigin
import org.junit.Assert.assertEquals
import org.junit.Test

class SymbolGlyphTest {
    @Test
    fun inkSitsInTheMiddle() {
        // Un segno alto 20 sopra la linea di base, largo 10: in un riquadro 30×30 il centro dell'inchiostro va a 15,15.
        val (x, y) = inkOrigin(30f, 30f, left = 2, top = -20, right = 12, bottom = 0)
        assertEquals(15f, x + (2 + 12) / 2f, 0.001f)
        assertEquals(15f, y + (-20 + 0) / 2f, 0.001f)
    }

    @Test
    fun lowSymbolGoesUp() {
        // Un segno che scende sotto la linea di base si scrive più in alto di uno che sta sopra.
        val (_, high) = inkOrigin(30f, 30f, 0, -20, 10, 0)
        val (_, low) = inkOrigin(30f, 30f, 0, -10, 10, 6)
        assert(low < high)
    }
}
