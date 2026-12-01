package com.platinum20.dashboard

import com.platinum20.dashboard.notes.QuickParse
import com.platinum20.dashboard.ui.screens.dayAddPrefix
import com.platinum20.dashboard.ui.screens.dayShareText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Tenendo premuto un giorno in Agenda: il + si apre con la data che lui stesso capisce, e la giornata si condivide. */
class AgendaDayBubbleTest {
    private val now = LocalDateTime.of(2026, 12, 1, 16, 0) // martedì
    private val today = now.toLocalDate()

    private fun parsedDay(day: LocalDate): LocalDate? =
        QuickParse.parse(dayAddPrefix(day, today) + "alle 10 dentista", now).due?.toLocalDate()

    @Test fun ilPiuCapisceIlGiorno() {
        listOf(0L, 1L, 3L, 6L, 9L, 40L).map { today.plusDays(it) }.forEach { day ->
            assertEquals("giorno $day", day, parsedDay(day))
        }
    }

    @Test fun paroleNaturali() {
        assertEquals("oggi ", dayAddPrefix(today, today))
        assertEquals("domani ", dayAddPrefix(today.plusDays(1), today))
        assertEquals("venerdì ", dayAddPrefix(LocalDate.of(2026, 12, 4), today))
        assertEquals("12 gennaio ", dayAddPrefix(LocalDate.of(2027, 1, 12), today))
    }

    @Test fun nienteAggiungiNelPassato() {
        assertNull(dayAddPrefix(today.minusDays(1), today))
    }

    @Test fun testoDellaGiornata() {
        val text = dayShareText("Domani · mercoledì 2 dicembre", listOf("07:00" to "Turno su Debora e Chiara", null to "Rinnovo offerta SIM", null to " "))
        assertEquals("Domani · mercoledì 2 dicembre\n07:00 Turno su Debora e Chiara\nRinnovo offerta SIM", text)
    }
}
