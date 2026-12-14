package com.platinum20.dashboard

import com.platinum20.dashboard.agenda.Agenda
import com.platinum20.dashboard.agenda.AgendaKind
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.Trip
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.Repeat
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.today.DayAgenda
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Il modello unico dell'Agenda: ogni fonte dice che cosa è ogni sua cosa e dove va. */
class AgendaModelTest {
    private val zone = ZoneId.of("Europe/Rome")
    private val now = LocalDateTime.of(2026, 12, 14, 10, 0)
    private val today = now.toLocalDate()
    private fun ms(t: LocalDateTime) = t.atZone(zone).toInstant().toEpochMilli()

    private val shift = CalendarEvent(-7, "Turno", ms(today.atTime(14, 0)), ms(today.atTime(20, 0)), false, "", 0, people = 2)
    private val train = CalendarEvent(8, "Treno per Pescara", ms(today.plusDays(1).atTime(9, 0)), ms(today.plusDays(1).atTime(12, 0)), false, "", 0,
        trip = Trip("Bari", "Pescara", "IC 614"))
    private val dentist = CalendarEvent(9, "Dentista", ms(today.plusDays(2).atTime(9, 0)), ms(today.plusDays(2).atTime(10, 0)), false, "", 0)
    private val tasks = listOf(
        TaskItem(1, "Latte"),
        TaskItem.date(2, "Compleanno", today.plusDays(3), yearly = true, zone = zone),
        TaskItem(3, "Palestra", dueAt = ms(today.atTime(18, 0)), repeat = Repeat.WEEKLY),
    )
    private val notes = listOf(Note(4, "Visita", due = today.plusDays(4)), Note(5, "Idea"))

    @Test fun ogniFonteHaIlSuoTipo() {
        val book = Agenda.build(tasks, listOf(shift, train, dentist), notes, today.plusDays(5), now, zone)
        val kinds = book.days.items().associate { it.key to it.kind }
        assertEquals(AgendaKind.SHIFT, kinds["event--7-${shift.begin}"])
        assertEquals(AgendaKind.TRIP, kinds["event-8-${train.begin}"])
        assertEquals(AgendaKind.EVENT, kinds["event-9-${dentist.begin}"])
        assertEquals(AgendaKind.DATE, kinds["task-2"])
        assertEquals(AgendaKind.REMINDER, kinds["task-3"])
        assertEquals(AgendaKind.NOTE_DUE, kinds["notedue-4"])
        assertEquals(AgendaKind.SIM, kinds["sim-renewal"])
        // Le cose senza giorno solo negli Appunti.
        assertEquals(listOf(AgendaKind.TODO, AgendaKind.NOTE, AgendaKind.NOTE), book.loose.map { it.kind })
        assertTrue(book.days.items().none { it.loose })
    }

    @Test fun oggiCeSempreConIlSuoSegno() {
        val book = Agenda.build(now = now, zone = zone)
        assertEquals(listOf(today), book.days.map { it.day })
        assertTrue(book.days.single().rows.single().today)
    }

    @Test fun ilGiornoDiUnaNota() {
        val items = DayAgenda.of(tasks, listOf(shift, train), notes, null, today.atStartOfDay(), zone)
        // Il turno e la palestra di oggi, nell'ordine dell'ora; niente cose senza data.
        assertEquals(listOf(AgendaKind.SHIFT, AgendaKind.REMINDER), items.map { it.kind })
        assertEquals(listOf("14:00", "18:00"), items.map { it.time })
        val tomorrow = DayAgenda.of(tasks, listOf(shift, train), notes, null, LocalDate.of(2026, 12, 15).atStartOfDay(), zone)
        assertEquals(listOf(AgendaKind.TRIP), tomorrow.map { it.kind })
    }
}
