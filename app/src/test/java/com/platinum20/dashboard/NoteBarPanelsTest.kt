package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteFormat
import com.platinum20.dashboard.ui.screens.BAR_ORDER
import com.platinum20.dashboard.ui.screens.tileRows
import com.platinum20.dashboard.ui.screens.tileRowsBy
import com.platinum20.dashboard.ui.screens.TRANSFORM_ROWS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2026-12-15: barra e pannelli delle note come le bolle; sottolineato vero. */
class NoteBarPanelsTest {
    @Test
    fun fileDeiTasti() {
        assertEquals(listOf(listOf(1, 2, 3, 4), listOf(5, 6, 7)), tileRows((1..7).toList(), 4))
        assertEquals(listOf(listOf(1, 2, 3), listOf(4, 5, 6, 7)), tileRows((1..7).toList(), 3))
        assertEquals(listOf(listOf(1, 2, 3), listOf(4, 5, 6)), tileRows((1..6).toList()))
        assertEquals(listOf(listOf(1, 2, 3)), tileRows((1..3).toList()))
        assertEquals(listOf(listOf(1, 2, 3, 4), listOf(5)), tileRows((1..5).toList()))
        // Trasforma: 2 + 2 + 3 (Antonio 2026-12-15).
        assertEquals(listOf(listOf(1, 2), listOf(3, 4), listOf(5, 6, 7)), tileRowsBy((1..7).toList(), TRANSFORM_ROWS))
        assertEquals(listOf(listOf(1, 2), listOf(3, 4, 5, 6), listOf(7)), tileRowsBy((1..7).toList(), listOf(2)))
        assertTrue(tileRows(emptyList<Int>()).isEmpty())
    }

    @Test
    fun ordineDellaBarra() {
        assertEquals(listOf("Annulla", "Ripeti", "Dentro", "Fuori", "Formati", "Trasforma in", "Aggiungi"), BAR_ORDER)
    }

    @Test
    fun sottolineatoVero() {
        val e = NoteFormat.toggle("ciao mondo", 0, 4, NoteFormat.UNDERLINE)
        assertEquals("++ciao++ mondo", e.text)
        assertEquals("ciao mondo", NoteFormat.plain(e.text))
        assertTrue(NoteFormat.spans(e.text).any { it.kind == NoteFormat.Kind.UNDERLINE && it.start == 2 && it.end == 6 })
        assertTrue(NoteFormat.Kind.UNDERLINE in NoteFormat.active(e.text, 3, 5))
        // Di nuovo: si toglie.
        assertEquals("ciao mondo", NoteFormat.toggle(e.text, 2, 6, NoteFormat.UNDERLINE).text)
        // "C++ e C++" non è un sottolineato.
        assertTrue(NoteFormat.spans("C++ e C++").none { it.kind == NoteFormat.Kind.UNDERLINE })
    }

    @Test
    fun aCapoDaSoloNonRompeIBlocchi() {
        val nl = com.platinum20.dashboard.notes.NoteLines
        // Una riga di testo normale va a capo.
        assertEquals("ciao\nmondo", nl.wrapAt("ciao mondo", 5, 10)!!.text)
        // Una scheda della bacheca, un titolo e un riquadro restano una riga sola (Antonio 2026-12-15).
        val board = "${nl.BOARD}\n[ ] ciao mondo"
        assertEquals(null, nl.wrapAt(board, board.length - 5, board.length))
        assertEquals(null, nl.wrapAt("## ciao mondo", 8, 13))
    }
}
