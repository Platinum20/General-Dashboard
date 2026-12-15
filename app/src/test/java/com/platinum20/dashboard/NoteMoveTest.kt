package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteMove
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteMoveTest {
    private val text = "a\n- uno\n  - sotto\n- due\nb"

    @Test fun aVoiceMovesWithItsChildren() {
        assertEquals(1..2, NoteMove.span(text, 1))
        val e = NoteMove.move(text, 1..2, 4, null)
        assertEquals("a\n- due\n- uno\n  - sotto\nb", e.text)
    }

    @Test fun moveUpToTheTop() {
        val e = NoteMove.move(text, 4..4, 0, null)
        assertEquals("b\na\n- uno\n  - sotto\n- due", e.text)
        assertEquals(0, e.start)
    }

    @Test fun sidewaysMakesASubItem() {
        // "- due" sotto "- uno … sotto", un livello dentro.
        assertEquals(0..2, NoteMove.levels(text, 3..3, 3))
        val e = NoteMove.move(text, 3..3, 3, 1)
        assertEquals("a\n- uno\n  - sotto\n  - due\nb", e.text)
    }

    @Test fun sameSpotDoesNothing() {
        assertTrue(NoteMove.same(text, 1..2, 1, 0))
        assertTrue(NoteMove.same(text, 1..2, 3, null))
    }

    @Test fun textLinesHaveNoLevels() {
        assertEquals(0..0, NoteMove.levels(text, 0..0, 3))
    }

    @Test fun nearestGap() {
        assertEquals(0, NoteMove.nearest(listOf(0f, 50f, 100f), 150f, 10f))
        assertEquals(3, NoteMove.nearest(listOf(0f, 50f, 100f), 150f, 140f))
    }
}
