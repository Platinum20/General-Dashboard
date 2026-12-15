package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteLines
import org.junit.Assert.assertNull
import org.junit.Test

class NoteQuoteWrapTest {
    @Test
    fun laCitazioneNonSiSpezzaInPiuCitazioni() {
        val t = "> una citazione lunga che va a capo"
        assertNull(NoteLines.wrapAt(t, 16, t.length))
    }
}
