package com.platinum20.dashboard

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.platinum20.dashboard.notes.NoteLines
import com.platinum20.dashboard.ui.screens.BAND_TAG
import com.platinum20.dashboard.ui.screens.airLift
import com.platinum20.dashboard.ui.screens.lineAir
import com.platinum20.dashboard.ui.screens.bandSpan
import com.platinum20.dashboard.ui.screens.editorShown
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

    @Test
    fun ariaSoloSopraLaRiga() {
        assertEquals(0f, airLift(16f), 0.001f)
        assertTrue(airLift(34f) > airLift(25f))
        // Il carattere dell'aria nelle righe di testo non cresce più: sale (niente gamba sotto la prima riga).
        val t = richText("uno\ndue che va a capo", Color.Gray).text
        assertTrue(t.spanStyles.none { it.item.fontSize.isSp && it.item.fontSize.value > 20f })
        assertTrue(t.spanStyles.any { it.item.baselineShift != null })
    }

    @Test
    fun titoloSottoUnRiquadroHaLaSuaAria() {
        fun air(text: String, i: Int) = NoteLines.parse(text).let { lineAir(it[i], it.getOrNull(i - 1)).value }
        assertTrue(air("!!💡 riquadro\n## Titolo", 1) > air("testo\n## Titolo", 1))
        assertTrue(air("!!💡 riquadro\n---", 1) > air("testo\n---", 1))
    }

    @Test
    fun sezioneChiusaSenzaRigaVuota() {
        val text = "## Pagine\n[📄 Una](nota:2)\n[📄 Due](nota:3)\n## Dopo"
        val folds = NoteLines.foldRanges(text, setOf("Pagine"))
        val shown = editorShown(text, folds).shown.toString()
        // Fra i due titoli c'è solo l'a capo (e l'aria): nessun posto dei link nascosti.
        val between = shown.substringAfter("Pagine").substringBefore("Dopo").replace("#", "")
        assertEquals(1, between.count { it == '\n' })
        assertTrue(between, between.all { it == '\n' || it == '\u200B' || it.isWhitespace() })
    }
}
