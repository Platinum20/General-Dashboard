package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteTable
import org.junit.Assert.assertEquals
import org.junit.Test

class TableWidthsTest {
    @Test fun shortTableFillsThePage() {
        assertEquals(listOf(150f, 150f), NoteTable.widths(listOf(50f, 100f), 300f, 80f))
    }

    @Test fun longCellWidensTheTable() {
        val w = NoteTable.widths(listOf(500f, 20f), 300f, 80f)
        assertEquals(listOf(500f, 80f), w)
    }

    @Test fun empty() {
        assertEquals(emptyList<Float>(), NoteTable.widths(emptyList(), 300f, 80f))
    }
}
