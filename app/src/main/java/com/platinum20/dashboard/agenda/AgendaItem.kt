package com.platinum20.dashboard.agenda

import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.TaskItem
import java.time.LocalDate

/**
 * Che cosa è una cosa dell'Agenda. Lo decide l'adattatore della sua fonte ([AgendaSources]), una volta sola:
 * chi la legge (lista, settimana, mese, anno, card in Home, Appunti, Cerca, note) guarda solo questo.
 */
enum class AgendaKind {
    /** Il segno «OGGI» in cima a oggi: non è una cosa, dice dove sei. */
    TODAY,
    /** Un evento del calendario del telefono (anche le scadenze dei documenti, che sono eventi). */
    EVENT,
    /** Un turno di Creators Pro: «Turno su A, B e C». */
    SHIFT,
    /** Un viaggio: treno, aereo, bus o traghetto letto dalle mail. */
    TRIP,
    /** Un promemoria con l'ora che si ripete (non si spunta: passa da solo). */
    REMINDER,
    /** Una data di tutto il giorno: compleanni, scadenze. */
    DATE,
    /** Una cosa da fare da spuntare (con o senza ora): sta negli Appunti, non sulla linea. */
    TODO,
    /** Una nota di una Raccolta con la sua data: quel giorno sulla linea. */
    NOTE_DUE,
    /** Una nota, una foto o una cosa salvata: sta negli Appunti. */
    NOTE,
    /** Il rinnovo dell'offerta SIM. */
    SIM,
}

/**
 * Una cosa dell'Agenda, da qualunque fonte arrivi. [day] = il giorno in cui sta; [at] = l'ordine dentro il giorno
 * (prima tutto il giorno, poi per orario). Solo uno fra [event], [task] e [note] c'è, quello della sua fonte.
 */
data class AgendaItem(
    val key: String,
    val kind: AgendaKind,
    val day: LocalDate,
    val at: Long,
    val event: CalendarEvent? = null,
    val task: TaskItem? = null,
    val note: Note? = null,
    /** La riga «Fine» di un evento lungo, nel giorno in cui finisce. */
    val endOf: Boolean = false,
) {
    val today: Boolean get() = kind == AgendaKind.TODAY

    /** Senza un giorno suo: sta negli Appunti, mai sulla linea dell'Agenda. */
    val loose: Boolean get() = kind == AgendaKind.TODO || kind == AgendaKind.NOTE

    companion object {
        /** Una cosa da fare o una data fuori dalla linea (Cerca, archivio degli Appunti): la sua riga, nel suo giorno. */
        fun of(t: TaskItem, day: LocalDate): AgendaItem = AgendaItem("task-${t.id}", t.agendaKind(), day, t.dueAt ?: Long.MAX_VALUE, task = t)
        fun of(n: Note, day: LocalDate): AgendaItem = AgendaItem("note-${n.id}", AgendaKind.NOTE, day, Long.MAX_VALUE, note = n)
        fun of(e: CalendarEvent, day: LocalDate): AgendaItem = AgendaItem("event-${e.eventId}-${e.begin}", e.agendaKind(), day, e.begin, event = e)
    }
}

/** Un giorno dell'Agenda; [past] = prima di oggi, sopra «OGGI» scorrendo in su. */
data class AgendaDay(
    val day: LocalDate,
    val rows: List<AgendaItem>,
    val past: Boolean = false,
) {
    val key: String get() = if (past) "p${day.toEpochDay()}" else "d${day.toEpochDay()}"
}

/**
 * Tutta l'Agenda in un colpo: [days] = il passato, oggi (sempre, col suo segno) e i giorni dopo, in ordine;
 * [loose] = le cose senza giorno (da fare e note), che leggono gli Appunti.
 */
data class AgendaBook(
    val days: List<AgendaDay>,
    val loose: List<AgendaItem>,
) {
    fun on(day: LocalDate): AgendaDay? = days.firstOrNull { it.day == day && !it.past }

    companion object {
        val EMPTY = AgendaBook(emptyList(), emptyList())
    }
}
