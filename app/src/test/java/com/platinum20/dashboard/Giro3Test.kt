package com.platinum20.dashboard

import com.platinum20.dashboard.media.NowLine
import com.platinum20.dashboard.media.ResumeKind
import com.platinum20.dashboard.net.userMessage
import com.platinum20.dashboard.sim.SimStatus
import com.platinum20.dashboard.ui.screens.simHeroOver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate

/** Giro 3 della revisione congrua: la riga di quello che suona e la riga sopra l'anello della SIM. */
class Giro3RigheTest {
    @Test
    fun quelloCheSuona() {
        assertEquals("Madame · Spotify", NowLine.detail("Madame", "Spotify"))
        assertEquals("Spotify", NowLine.detail("", "Spotify"))
        assertEquals("Radio", NowLine.detail("Radio", "Radio"))
        assertEquals("", NowLine.label(playing = true))
        assertEquals("In pausa", NowLine.label(playing = false))
        assertEquals("YouTube", NowLine.source(ResumeKind.MUSIC))
    }

    @Test
    fun rigaSopraAnello() {
        val today = LocalDate.of(2026, 12, 7)
        assertEquals("WINDTRE · SI RINNOVA IL 12", simHeroOver(SimStatus(renewal = LocalDate.of(2026, 12, 12)), today))
        assertEquals("WINDTRE · SI RINNOVA DOMANI", simHeroOver(SimStatus(renewal = today.plusDays(1)), today))
        assertEquals("GO 150 · SI RINNOVA IL 3 GEN", simHeroOver(SimStatus(renewal = LocalDate.of(2027, 1, 3), offer = "Go 150"), today))
        assertEquals("WINDTRE", simHeroOver(SimStatus(), today))
    }

    @Test
    fun erroriSenzaPunto() {
        assertEquals("Niente connessione a Internet", java.net.UnknownHostException("x").userMessage("f"))
        assertEquals("Il servizio non risponde", RuntimeException("HTTP 500").userMessage("f"))
        assertEquals("Spotify si è scollegato", RuntimeException("Spotify si è scollegato.").userMessage("f"))
        assertFalse(RuntimeException("Boh.").userMessage("f").endsWith("."))
    }
}
