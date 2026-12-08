package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteLines
import org.junit.Assert.assertEquals
import org.junit.Test

/** Quante righe chiude ogni titolo e ogni voce, in una passata (le note lunghe andavano a scatti): uguale ai conti di prima. */
class NoteFoldCountsTest {
    private val text = listOf(
        "## Da vedere", "- Belém", "  - Torre", "  - Monastero", "- Alfama", "", "## Vuoto", "## Da mangiare", "[ ] Pastéis", "  [ ] Due", "testo",
    ).joinToString("\n")

    @Test
    fun ugualeAiContiRigaPerRiga() {
        val counts = NoteLines.foldCounts(text)
        val lines = NoteLines.parse(text)
        lines.indices.forEach { i ->
            val want = when {
                lines[i].kind == NoteLines.Kind.HEADING -> NoteLines.sectionSize(text, i)
                lines[i].isList -> NoteLines.childCount(text, i)
                else -> 0
            }
            assertEquals("riga $i", want, counts[i] ?: 0)
        }
        assertEquals(2, counts[1])
        assertEquals(null, counts[6])
    }
}
