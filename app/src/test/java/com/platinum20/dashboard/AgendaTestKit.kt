package com.platinum20.dashboard

import com.platinum20.dashboard.agenda.AgendaBook
import com.platinum20.dashboard.agenda.AgendaDay
import com.platinum20.dashboard.agenda.AgendaItem
import com.platinum20.dashboard.agenda.AgendaKind
import com.platinum20.dashboard.notes.TaskItem
import java.time.LocalDate

/** Da oggi in poi: quello che legge la card in Home. */
internal fun AgendaBook.ahead(): List<AgendaDay> = days.filter { !it.past }

/** Prima di oggi: sopra OGGI nella pagina. */
internal fun AgendaBook.before(): List<AgendaDay> = days.filter { it.past }

/** Tutte le righe della linea, senza il segno OGGI. */
internal fun List<AgendaDay>.items(): List<AgendaItem> = flatMap { it.rows }.filterNot { it.today }

/** Un promemoria con l'ora già messo nel suo giorno, per costruire una linea a mano. */
internal fun taskRow(id: Long, text: String, due: Long, day: LocalDate) =
    AgendaItem("task-$id", AgendaKind.REMINDER, day, due, task = TaskItem(id, text, dueAt = due))
