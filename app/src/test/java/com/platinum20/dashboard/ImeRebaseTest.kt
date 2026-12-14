package com.platinum20.dashboard

import com.platinum20.dashboard.notes.ImeRebase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Due comandi della tastiera nello stesso istante (2026-12-09): il secondo va sul testo dell'editor, non su quello vecchio. */
class ImeRebaseTest {
    @Test
    fun typingAfterANewListItemGoesInsideIt() {
        // Invio in una voce: la tastiera ha "\n", l'editor ha messo "[ ] " dopo. Poi la tastiera scrive "x".
        val raw = "[ ] uno\n"
        val ours = "[ ] uno\n[ ] "
        val typed = "[ ] uno\nx"
        val r = ImeRebase.apply(raw, typed, ours)!!
        assertEquals("[ ] uno\n[ ] x", r.text)
        assertEquals(13, r.map(9))
    }

    @Test
    fun anEditBeforeTheEditorsChangeKeepsIt() {
        val raw = "ab\ncd"
        val ours = "ab\ncd!"
        val typed = "xab\ncd"
        val r = ImeRebase.apply(raw, typed, ours)!!
        assertEquals("xab\ncd!", r.text)
        assertEquals(1, r.map(1))
    }

    @Test
    fun nothingToDoWhenOneSideIsUnchanged() {
        assertEquals("ab", ImeRebase.apply("a", "ab", "a")!!.text)
        assertEquals("a!", ImeRebase.apply("a", "a", "a!")!!.text)
    }

    @Test
    fun overlappingEditsAreLeftAlone() {
        assertNull(ImeRebase.apply("abcdef", "abXXef", "aYYYYf"))
    }
}
