package com.platinum20.dashboard

import android.provider.CalendarContract
import com.platinum20.dashboard.calendar.EventEdits
import com.platinum20.dashboard.notes.Repeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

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

    private val rome = ZoneId.of("Europe/Rome")
    private fun ms(t: LocalDateTime) = t.atZone(rome).toInstant().toEpochMilli()

    @Test
    fun soloQuestaVoltaAgganciataAllaVoltaGiusta() {
        val instance = ms(s)
        val v = EventEdits.exceptionValues(instance, false, EventEdits.When(s.withHour(19), s.withHour(20), false), rome)
        assertEquals(instance, v[CalendarContract.Events.ORIGINAL_INSTANCE_TIME])
        assertEquals(ms(s.withHour(19)), v[CalendarContract.Events.DTSTART])
        assertEquals("P3600S", v[CalendarContract.Events.DURATION])
        assertFalse(v.containsKey(CalendarContract.Events.DTEND))
        assertEquals("Europe/Rome", v[CalendarContract.Events.EVENT_TIMEZONE])
    }

    @Test
    fun tutteLeVolteSpostaLaSerieSenzaSlittareConLOraLegale() {
        // La serie parte a luglio (ora legale), la volta toccata è a dicembre: alle 19 resta alle 19.
        val series = LocalDateTime.of(2026, 7, 2, 18, 30)
        val v = EventEdits.seriesValues(ms(series), ms(s), false, EventEdits.When(s.withHour(19), s.withHour(21).withMinute(0), false), rome)
        assertEquals(ms(series.withHour(19)), v[CalendarContract.Events.DTSTART])
        assertEquals("P5400S", v[CalendarContract.Events.DURATION])
        assertNull(v[CalendarContract.Events.DTEND])
        // Spostata di un giorno: anche la serie parte un giorno dopo.
        val next = EventEdits.seriesValues(ms(series), ms(s), false, EventEdits.When(s.plusDays(1), s.plusDays(1).plusHours(1), false), rome)
        assertEquals(ms(series.plusDays(1)), next[CalendarContract.Events.DTSTART])
    }

    @Test
    fun tutteLeVolteDiTuttoIlGiorno() {
        val utc = { d: LocalDate -> d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
        val day = LocalDate.of(2026, 12, 5)
        val w = EventEdits.When(day.plusDays(2).atStartOfDay(), day.plusDays(2).atStartOfDay(), true)
        val v = EventEdits.seriesValues(utc(LocalDate.of(2026, 1, 5)), utc(day), true, w, rome)
        assertEquals(utc(LocalDate.of(2026, 1, 7)), v[CalendarContract.Events.DTSTART])
        assertEquals("P1D", v[CalendarContract.Events.DURATION])
        assertEquals("UTC", v[CalendarContract.Events.EVENT_TIMEZONE])
    }
}
