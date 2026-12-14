package com.platinum20.dashboard.agenda

import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.TaskItem
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * L'Agenda intera da tutte le fonti: un'unica strada per la pagina (lista, settimana, mese, anno), la card in Home,
 * gli Appunti, Cerca e il blocco «Agenda del giorno». Gli adattatori ([AgendaSources]) dicono dove va ogni cosa;
 * qui si mettono in fila: il passato dal più vecchio, OGGI sempre (col suo segno in cima), poi i giorni dopo.
 */
object Agenda {
    fun build(
        tasks: List<TaskItem> = emptyList(),
        events: List<CalendarEvent> = emptyList(),
        notes: List<Note> = emptyList(),
        simRenewal: LocalDate? = null,
        now: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault(),
        /** Eventi lunghi come Inizio e Fine e il passato (pagina e Home); senza, solo da oggi in poi. */
        split: Boolean = true,
    ): AgendaBook {
        val c = AgendaClock(now, zone)
        val placed = AgendaSources.events(events, c, split) + AgendaSources.tasks(tasks, c, past = split) +
            AgendaSources.notes(notes, c) + AgendaSources.sim(simRenewal, c)
        return arrange(placed, c)
    }

    /** Mette in fila le cose già al loro posto. */
    fun arrange(placed: List<Placed>, c: AgendaClock): AgendaBook {
        val line = placed.filter { it.slot == AgendaSlot.LINE }.map { it.item }
        val todayRows = buildList {
            add(AgendaItem("today", AgendaKind.TODAY, c.today, Long.MIN_VALUE))
            addAll(line.filter { it.day == c.today }.sortedBy { it.at })
            addAll(placed.filter { it.slot == AgendaSlot.DONE_TODAY }.map { it.item })
        }
        val days = buildList {
            line.filter { it.day.isBefore(c.today) }.groupBy { it.day }.toSortedMap()
                .forEach { (day, rows) -> add(AgendaDay(day, rows.sortedBy { it.at }, past = true)) }
            add(AgendaDay(c.today, todayRows))
            line.filter { it.day.isAfter(c.today) }.groupBy { it.day }.toSortedMap()
                .forEach { (day, rows) -> add(AgendaDay(day, rows.sortedBy { it.at })) }
        }
        return AgendaBook(days, placed.filter { it.slot == AgendaSlot.LOOSE }.map { it.item })
    }
}
