package com.platinum20.dashboard

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.platinum20.dashboard.ui.screens.BAND_TAG
import com.platinum20.dashboard.ui.screens.bandSpan
import com.platinum20.dashboard.ui.screens.inlineMarks
import com.platinum20.dashboard.ui.screens.richText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** 2026-11-30: l'evidenziatore alto quanto le lettere, non quanto la riga con la sua aria. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class NoteBandsTest {
    @Test
    fun striscaAltaQuantoLeLettere() {
        val y = bandSpan(baseline = 100f, fontPx = 40f, padPx = 2f)
        // Sopra non va oltre le maiuscole, sotto copre le gambe (g, p) e poco più.
        assertTrue(y.start >= 100f - 40f * 1.0f - 2f)
        assertTrue(y.endInclusive in 108f..115f)
    }

    @Test
    fun evidenziatoreDiventaStriscia() {
        val t = richText("prima ==evidente== dopo", Color.Gray, marker = Color.Yellow, bands = true).text
        assertTrue("niente sfondo nel testo", t.spanStyles.none { it.item.background.isSpecified })
        val b = t.getStringAnnotations(BAND_TAG, 0, t.length).single()
        assertTrue(t.text.substring(b.start, b.end).contains("evidente"))
        assertEquals(Color.Yellow, Color(b.item.toInt()))
        // Senza strisce resta lo sfondo di prima (le altre parti dell'app).
        assertTrue(richText("==x==", Color.Gray, marker = Color.Yellow).text.spanStyles.any { it.item.background == Color.Yellow })
    }

    @Test
    fun anchePerColonneETabelle() {
        val t = inlineMarks("a ==b== c", Color.Blue, Color.Yellow, bands = true).text
        assertTrue(t.spanStyles.none { it.item.background.isSpecified })
        val b = t.getStringAnnotations(BAND_TAG, 0, t.length).single()
        assertTrue(t.text.substring(b.start, b.end).contains("b"))
    }
}
