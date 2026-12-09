package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.EmptyText
import org.junit.Assert.assertEquals
import org.junit.Test

/** Revisione congrua giro 5: pagine vuote con titolo e riga sotto, ogni cosa del + col suo segno. */
class CongruaGiro5Test {
    @Test
    fun paginaVuotaDivisa() {
        assertEquals("Niente brani col cuore" to "tocca ♡ su un brano", EmptyText.split("Niente brani col cuore · tocca ♡ su un brano"))
        assertEquals("Niente episodi da ascoltare" to "", EmptyText.split("Niente episodi da ascoltare"))
    }

}
