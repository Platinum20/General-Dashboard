package com.platinum20.dashboard.today

import android.content.Context
import com.platinum20.dashboard.agenda.Agenda
import com.platinum20.dashboard.agenda.AgendaKind
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.CalendarRepository
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.sim.SimStore
import com.platinum20.dashboard.ui.screens.agendaEntries
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Le cose di un giorno lette fuori dalla pagina Agenda: il blocco «Agenda del giorno» nelle note e la notifica del
 * mattino. Stesso modello e stesse parole dell'Agenda ([Agenda.build], [agendaEntries]), senza le cose senza data.
 */
object DayAgenda {
    /** Una cosa del giorno: evento, turno, treno, promemoria, data, nota con scadenza, rinnovo SIM. */
    data class Item(
        val kind: AgendaKind,
        val id: Long,
        val title: String,
        /** L'ora (la colonna a sinistra, come nell'app). */
        val time: String?,
        val color: Int? = null,
        val begin: Long = 0,
        val end: Long = 0,
        /** Spuntata quel giorno: resta, segnata fatta (come nell'app). */
        val done: Boolean = false,
        /** Quando (ms): l'ora di un promemoria o l'inizio di un evento. */
        val at: Long = 0,
        /** La riga sotto, la stessa dell'Agenda («6 h 30 min · Via Roma»). */
        val detail: String? = null,
    ) {
        val key: String get() = "${kind.name}:$id:$begin"
    }

    /** Quanti giorni di calendario si leggono da oggi. */
    const val DAYS = 7

    /** Le cose di oggi, lette da sole (la notifica del mattino). */
    suspend fun today(context: Context, zone: ZoneId): List<Item> {
        NotesStore.init(context)
        SimStore.init(context)
        val data = NotesStore.data.value
        val today = LocalDate.now(zone)
        val events = runCatching { CalendarRepository.eventsFrom(context, today, DAYS) }.getOrDefault(emptyMap())
        return of(data.tasks, events.values.flatten(), data.notes, SimStore.status.value?.renewal?.takeIf { SimStore.linked.value },
            LocalDateTime.now(zone), zone)
    }

    /** Le cose del giorno di [now], come sotto quel giorno in Agenda. */
    fun of(
        tasks: List<TaskItem>,
        events: List<CalendarEvent>,
        notes: List<Note>,
        simRenewal: LocalDate?,
        now: LocalDateTime,
        zone: ZoneId,
    ): List<Item> {
        val day = now.toLocalDate()
        val book = Agenda.build(tasks, events, notes, simRenewal, now, zone, split = false)
        val group = book.on(day) ?: return emptyList()
        return agendaEntries(listOf(group), day, zone).mapNotNull { (entry, row) ->
            // La riga di OGGI è un segno, non una voce.
            if (row.today) return@mapNotNull null
            val id = row.event?.eventId ?: row.task?.id ?: row.note?.id ?: 0L
            Item(
                row.kind, id, entry.text,
                time = entry.time,
                color = entry.color.takeIf { it != 0 },
                begin = row.event?.begin ?: 0,
                end = row.event?.end ?: 0,
                done = entry.done,
                at = row.at,
                detail = (entry.detail ?: entry.trip?.middle)?.takeIf { it.isNotBlank() },
            )
        }
    }
}
