package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteSymbols
import com.platinum20.dashboard.ui.screens.leadSymbol
import org.junit.Assert.assertEquals
import org.junit.Test

class LeadSymbolTest {
    @Test fun ilSimboloDavantiDiventaIcona() {
        assertEquals(NoteSymbols.SIM to "SIM, turni e account", leadSymbol("${NoteSymbols.SIM} SIM, turni e account"))
        assertEquals(NoteSymbols.TODO to "Appunti e abitudini", leadSymbol("${NoteSymbols.TODO} Appunti e abitudini"))
        assertEquals(null to "Spesa di sabato", leadSymbol("Spesa di sabato"))
        assertEquals(null to "Bollo", leadSymbol("Bollo"))
    }
}
