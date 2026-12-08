package com.platinum20.dashboard

import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.QuickEventDraft
import com.platinum20.dashboard.capture.LastTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class LastTimeTest {
    private val zone = ZoneId.of("Europe/Rome")
    private val now = LocalDateTime.of(2026, 12, 8, 10, 0)
    private fun ms(t: LocalDateTime) = t.atZone(zone).toInstant().toEpochMilli()
    private fun ev(id: Long, title: String, start: LocalDateTime, minutes: Long, place: String = "", alert: List<Int> = emptyList(), people: Int? = null, rrule: String = "") =
        CalendarEvent(id, title, ms(start), ms(start.plusMinutes(minutes)), false, place, 0, people = people, rrule = rrule, alertMinutes = alert)

    private val events = mapOf(
        LocalDate.of(2026, 11, 10) to listOf(ev(1, "Barbiere da Pino", LocalDateTime.of(2026, 11, 10, 15, 30), 30, "Via Roma 12", listOf(60))),
        LocalDate.of(2026, 12, 1) to listOf(ev(2, "Barbiere da Pino", LocalDateTime.of(2026, 12, 1, 16, 0), 45, "Via Roma 12", listOf(30))),
        LocalDate.of(2026, 12, 2) to listOf(ev(3, "Barbecue da Luca", LocalDateTime.of(2026, 12, 2, 20, 0), 180)),
        LocalDate.of(2026, 12, 3) to listOf(ev(4, "Barbiere turno", LocalDateTime.of(2026, 12, 3, 12, 0), 300, people = 2)),
        LocalDate.of(2026, 12, 20) to listOf(ev(5, "Barbiere futuro", LocalDateTime.of(2026, 12, 20, 12, 0), 30)),
    )

    @Test fun proponeIPiuRecentiUnoPerNome() {
        val found = LastTime.matches(events, "barb", now, zone)
        assertEquals(listOf("Barbecue da Luca", "Barbiere da Pino"), found.map { it.title })
        val pino = found[1]
        assertEquals(45L, pino.minutes)
        assertEquals(30, pino.alert)
        assertEquals(LocalTime.of(16, 0), pino.time)
        assertEquals("Via Roma 12", pino.location)
    }

    @Test fun nienteTurniFuturiOCorti() {
        assertTrue(LastTime.matches(events, "ba", now, zone).isEmpty())
        assertTrue(LastTime.matches(events, "barbiere t", now, zone).isEmpty())
        assertTrue(LastTime.matches(events, "barbiere f", now, zone).isEmpty())
    }

    @Test fun ilGiornoScrittoNonContaPerIlNome() {
        assertEquals("Barbiere da Pino", LastTime.matches(events, "barbiere venerdì", now, zone).single().title)
        // Il nome scritto tutto intero: la proposta c'è lo stesso (copia luogo, durata, avviso).
        assertEquals("Barbiere da Pino", LastTime.matches(events, "barbiere da pino venerdì", now, zone).single().title)
    }

    @Test fun scrittoTieneGiornoEOra() {
        val t = LastTime.matches(events, "barb", now, zone)[1]
        assertEquals("Barbiere da Pino ", LastTime.written("barb", t, now))
        assertEquals("Barbiere da Pino venerdì ", LastTime.written("barbiere venerdì", t, now))
    }

    @Test fun formaOraEDurata() {
        val t = LastTime.matches(events, "barb", now, zone)[1]
        val day = LocalDate.of(2026, 12, 11)
        val allDay = QuickEventDraft("Barbiere da Pino", day.atStartOfDay(), day.atStartOfDay(), true)
        val a = LastTime.shape(allDay, "Barbiere da Pino venerdì", t, now)
        assertEquals(day.atTime(16, 0), a.start)
        assertEquals(day.atTime(16, 45), a.end)
        val timed = QuickEventDraft("Barbiere da Pino", day.atTime(10, 0), day.atTime(11, 0), false)
        val b = LastTime.shape(timed, "Barbiere da Pino venerdì alle 10", t, now)
        assertEquals(day.atTime(10, 45), b.end)
        val c = LastTime.shape(timed, "Barbiere da Pino venerdì alle 10 per 2 ore", t, now)
        assertEquals(timed, c)
    }

    @Test fun attivaFinchéIlNomeResta() {
        val t = LastTime.matches(events, "barb", now, zone)[1]
        assertEquals(t, LastTime.active(t, "Barbiere da Pino venerdì"))
        assertNull(LastTime.active(t, "Barbiere"))
    }

    @Test fun riga() {
        val t = LastTime.matches(events, "barb", now, zone)[1]
        assertEquals("45 min · Via Roma 12 · avviso 30 min prima · l'ultima il 1 dic", LastTime.line(t, now.toLocalDate()))
        assertEquals("1 h 30", LastTime.length(90))
        assertEquals("1 giorno prima", LastTime.before(1440))
    }
}
