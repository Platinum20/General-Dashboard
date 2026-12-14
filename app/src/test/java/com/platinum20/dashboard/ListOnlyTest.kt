package com.platinum20.dashboard

import com.platinum20.dashboard.agenda.AgendaDay
import com.platinum20.dashboard.agenda.AgendaKind
import com.platinum20.dashboard.agenda.AgendaItem
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.Trip
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.ui.screens.AgendaOnly
import com.platinum20.dashboard.ui.screens.AppuntiKind
import com.platinum20.dashboard.ui.screens.AppuntiOnly
import com.platinum20.dashboard.ui.screens.agendaOnlyOf
import com.platinum20.dashboard.ui.screens.keeps
import com.platinum20.dashboard.ui.screens.onlyOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** «Solo i turni» / «Solo le note» dal fumetto di una riga (bozza B, 2026-12-07). */
class ListOnlyTest {
    private val d1 = LocalDate.of(2026, 12, 7)
    private val d2 = d1.plusDays(1)
    private fun ev(id: Long, people: Int? = null, trip: Trip? = null) =
        CalendarEvent(id, "E$id", 0L, 1L, false, "", 0, trip = trip, people = people)
    private val shift = AgendaItem("s", AgendaKind.SHIFT, d1, 1L, event = ev(-5, people = 2))
    private val train = AgendaItem("t", AgendaKind.TRIP, d2, 2L, event = ev(7, trip = Trip("Bari", "Pescara", "IC 614")))
    private val dinner = AgendaItem("e", AgendaKind.EVENT, d2, 3L, event = ev(8))
    private val todo = AgendaItem("k", AgendaKind.REMINDER, d2, 4L, task = TaskItem(1, "Bolletta", dueAt = 4L))
    private val todayRow = AgendaItem("oggi", AgendaKind.TODAY, d1, 0L)

    @Test fun tipoDiOgniRiga() {
        assertEquals(AgendaOnly.TURNI, agendaOnlyOf(shift))
        assertEquals(AgendaOnly.VIAGGI, agendaOnlyOf(train))
        assertEquals(AgendaOnly.EVENTI, agendaOnlyOf(dinner))
        // Tutto eventi: una data non ancora spostata e una nota con la data stanno con gli eventi.
        assertEquals(AgendaOnly.EVENTI, agendaOnlyOf(todo))
        val dated = AgendaItem("notedue-3", AgendaKind.NOTE_DUE, d2, 5L, note = com.platinum20.dashboard.notes.Note(3, "Visita"))
        assertEquals(AgendaOnly.EVENTI, agendaOnlyOf(dated))
        assertNull(agendaOnlyOf(todayRow))
    }

    @Test fun nelFiltroNienteNoteNeDaFare() {
        assertEquals(listOf("turni", "viaggi", "eventi"), AgendaOnly.entries.map { it.short })
    }

    @Test fun soloTurniTieneOggiETogliGiorniVuoti() {
        val days = listOf(AgendaDay(d1, listOf(todayRow, shift)), AgendaDay(d2, listOf(train, dinner, todo)))
        val out = days.onlyOf(AgendaOnly.TURNI)
        assertEquals(1, out.size)
        assertEquals(listOf(todayRow, shift), out[0].rows)
        assertEquals(days, days.onlyOf(null))
        val trains = days.onlyOf(AgendaOnly.VIAGGI)
        assertEquals(listOf(listOf(todayRow), listOf(train)), trains.map { it.rows })
    }

    @Test fun appuntiPerTipoEPerTag() {
        val notes: AppuntiOnly? = AppuntiOnly.Kind(AppuntiKind.NOTE)
        assertTrue(notes.keeps(AppuntiKind.NOTE, "Lisbona"))
        assertFalse(notes.keeps(AppuntiKind.LISTE, "Valigia"))
        val tag: AppuntiOnly? = AppuntiOnly.Tag("viaggi")
        assertTrue(tag.keeps(AppuntiKind.LISTE, "Valigia #viaggi"))
        assertTrue(tag.keeps(AppuntiKind.DA_FARE, "Prenotare #Viaggi"))
        assertFalse(tag.keeps(AppuntiKind.NOTE, "Spesa #casa"))
        val none: AppuntiOnly? = null
        assertTrue(none.keeps(AppuntiKind.FOTO, ""))
        assertEquals("Solo #viaggi", AppuntiOnly.Tag("viaggi").pill)
        assertEquals("Solo note", AppuntiOnly.Kind(AppuntiKind.NOTE).pill)
    }
}
