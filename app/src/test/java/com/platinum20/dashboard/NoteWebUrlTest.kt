package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** L'indirizzo scritto a mano per «Link» e «Anteprima» (2026-12-14). */
class NoteWebUrlTest {
    @Test
    fun addsHttpsOnlyWhenMissing() {
        assertEquals("https://canvas.it", NoteFormat.webUrl(" canvas.it "))
        assertEquals("http://a.b/c", NoteFormat.webUrl("http://a.b/c"))
        assertNull(NoteFormat.webUrl("ciao"))
        assertNull(NoteFormat.webUrl("due parole.it"))
        assertNull(NoteFormat.webUrl(""))
    }

    @Test
    fun selectedTextBecomesALink() {
        val e = NoteFormat.link("vai qui ora", 4, 7, "https://canvas.it")
        assertEquals("vai [qui](https://canvas.it) ora", e.text)
    }
}
