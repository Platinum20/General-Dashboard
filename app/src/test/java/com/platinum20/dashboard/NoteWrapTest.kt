package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteLines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** La casella in basso scrive una riga alla volta: arrivati in fondo, il resto va sulla riga sotto. */
class NoteWrapTest {
    @Test fun testoVaSotto() {
        val t = "Ciao come stai"
        val e = NoteLines.wrapAt(t, 10, t.length)!!
        assertEquals("Ciao come\nstai", e.text)
        assertEquals(e.text.length, e.start)
    }

    @Test fun vocesottoAllineata() {
        val t = "Prima\n- comprare il pane"
        val at = t.indexOf("pane")
        val e = NoteLines.wrapAt(t, at, t.length)!!
        assertEquals("Prima\n- comprare il\n  pane", e.text)
        assertEquals(e.text.length, e.start)
    }

    @Test fun citazioneResta() {
        // Una citazione resta UNA riga: la casella va a capo da sola, niente seconda citazione (Antonio 15 dic).
        val t = "> una frase lunga"
        assertNull(NoteLines.wrapAt(t, t.indexOf("lunga"), t.length))
    }

    @Test fun cursoreInMezzoResta() {
        val t = "uno due tre"
        val e = NoteLines.wrapAt(t, 8, 2)!!
        assertEquals("uno due\ntre", e.text)
        assertEquals(2, e.start)
    }

    @Test fun niente() {
        assertNull(NoteLines.wrapAt("- ", 2, 2))
        assertNull(NoteLines.wrapAt("abc", 0, 0))
    }
}
