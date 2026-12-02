package com.platinum20.dashboard

import com.platinum20.dashboard.notes.ExampleNotes
import com.platinum20.dashboard.notes.NoteSymbols
import com.platinum20.dashboard.ui.screens.symbolIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** I simboli delle note si disegnano tutti come icone a contorno della stessa misura (Antonio, 2026-12-02). */
class SymbolIconTest {
    @Test
    fun ogniSimboloHaLaSuaIcona() {
        val symbols = NoteSymbols.choices + ExampleNotes.GuidePage.entries.map { it.symbol } + NoteSymbols.callouts
        symbols.forEach { assertNotNull(it, symbolIcon(it)) }
    }

    @Test
    fun leSezioniDellaGuidaHannoIconeDiverse() {
        val icons = ExampleNotes.GuidePage.entries.map { symbolIcon(it.symbol) }
        assertEquals(icons.size, icons.toSet().size)
        // Il simbolo vecchio di "SIM, turni e account" mostra la stessa icona del nuovo.
        assertEquals(symbolIcon(NoteSymbols.SIM), symbolIcon(NoteSymbols.OLD_SIM))
    }

    @Test
    fun unSegnoSconosciutoResta() {
        assertNull(symbolIcon("Ω"))
    }
}
