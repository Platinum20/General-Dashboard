package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.FitOnce
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** La nota delle impostazioni della guida che saliva e scendeva (2026-12-02): due tabelle con la stessa intestazione. */
class FitOnceTest {
    @Test
    fun dueRigheUgualiSiMisuranoUnaVoltaPerDisegno() {
        val f = FitOnce()
        val drawing = Any()
        assertTrue(f.first("| Pagina | Cosa ci trovi |", drawing, 120))
        assertFalse(f.first("| Pagina | Cosa ci trovi |", drawing, 120))
        // Un disegno nuovo si misura di nuovo.
        assertTrue(f.first("| Pagina | Cosa ci trovi |", Any(), 120))
    }

    @Test
    fun unaFotoCheCaricaSiRimisura() {
        val f = FitOnce()
        val drawing = Any()
        assertTrue(f.first("foto", drawing, 10))
        assertTrue(f.first("foto", drawing, 600))
    }
}
