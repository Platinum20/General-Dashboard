package com.platinum20.dashboard

import android.provider.CalendarContract
import com.platinum20.dashboard.calendar.EventEdits
import com.platinum20.dashboard.notes.Repeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class EventEditsTest {
    private val s = LocalDateTime.of(2026, 12, 5, 18, 30)
    private val w = EventEdits.When(s, s.plusHours(1), false)

    @Test
    fun spostandoLInizioLaDurataResta() {
        val moved = EventEdits.moveStart(w, s.withHour(19))
        assertEquals(s.withHour(19), moved.start)
        assertEquals(s.withHour(20), moved.end)
    }

    @Test
    fun laFinePrimaDellInizioSpostaLInizio() {
        val moved = EventEdits.moveEnd(w, s.withHour(17))
        assertEquals(s.withHour(16), moved.start)
        assertEquals(s.withHour(17), moved.end)
        assertEquals(s.withHour(20), EventEdits.moveEnd(w, s.withHour(20)).end)
    }

    @Test
    fun tuttoIlGiornoAvantiEIndietro() {
        val day = EventEdits.allDay(w, true)
        assertTrue(day.allDay)
        assertEquals(s.toLocalDate().atStartOfDay(), day.start)
        val back = EventEdits.allDay(day, false)
        assertEquals(s.toLocalDate().atTime(9, 0), back.start)
        assertEquals(s.toLocalDate().atTime(10, 0), back.end)
    }

    @Test
    fun avvisiEParole() {
        assertEquals(listOf(0, 10, 30, 60, 1440), EventEdits.alarms(false).map { it.minutes })
        assertEquals(listOf(900, 2340), EventEdits.alarms(true).map { it.minutes })
        assertEquals("Avviso il giorno prima alle 9", EventEdits.alarmLine(listOf(900), true))
        assertEquals("Avviso 30 minuti prima", EventEdits.alarmLine(listOf(30), false))
        assertEquals("Nessun avviso", EventEdits.alarmLine(emptyList(), true))
    }

    @Test
    fun invitoSoloSeOrganizzaUnAltro() {
        assertTrue(EventEdits.invited("paola@example.com", "antonio@example.com"))
        assertFalse(EventEdits.invited("Antonio@example.com", "antonio@example.com"))
        assertFalse(EventEdits.invited("", "antonio@example.com"))
    }

    @Test
    fun ripetizioneLettaEScritta() {
        assertEquals(Repeat.WEEKLY, EventEdits.repeatOf("FREQ=WEEKLY;BYDAY=MO,TH"))
        assertNull(EventEdits.repeatOf("FREQ=WEEKLY;INTERVAL=2"))
        val on = EventEdits.repeatValues(Repeat.WEEKLY, 0L, 90 * 60_000L, false)
        assertEquals("FREQ=WEEKLY", on[CalendarContract.Events.RRULE])
        assertEquals("P5400S", on[CalendarContract.Events.DURATION])
        assertNull(on[CalendarContract.Events.DTEND])
        val off = EventEdits.repeatValues(null, 0L, 90 * 60_000L, false)
        assertEquals(90 * 60_000L, off[CalendarContract.Events.DTEND])
        assertEquals("P1D", EventEdits.repeatValues(Repeat.YEARLY, 0L, 24 * 3600_000L, true)[CalendarContract.Events.DURATION])
    }
}
