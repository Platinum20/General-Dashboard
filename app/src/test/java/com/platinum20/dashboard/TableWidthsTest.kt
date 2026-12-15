package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteTable
import org.junit.Assert.assertEquals
import org.junit.Test

class TableWidthsTest {
    @Test fun shortTableFillsThePage() {
        // 50 sale al minimo 80; i 120 che avanzano si dividono a metà.
        assertEquals(listOf(140f, 160f), NoteTable.widths(listOf(50f, 100f), 300f, 80f))
    }

    @Test fun longCellWidensTheTable() {
        val w = NoteTable.widths(listOf(500f, 20f), 300f, 80f)
        assertEquals(listOf(500f, 80f), w)
    }

    @Test fun empty() {
        assertEquals(emptyList<Float>(), NoteTable.widths(emptyList(), 300f, 80f))
    }
}
