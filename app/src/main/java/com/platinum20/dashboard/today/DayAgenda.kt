package com.platinum20.dashboard.today

import android.content.Context
import com.platinum20.dashboard.calendar.CalendarRepository
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.sim.SimStore
import com.platinum20.dashboard.ui.screens.DueDay
import com.platinum20.dashboard.ui.screens.dueDays
import com.platinum20.dashboard.ui.screens.isLoose
import com.platinum20.dashboard.ui.screens.timelineEntries
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Le cose di un giorno lette fuori dalla pagina Agenda: il blocco «Agenda del giorno» nelle note e la notifica del
 * mattino. Stesse righe e stesse parole dell'Agenda ([timelineEntries]), senza le cose senza data.
 */
object DayAgenda {
    /** Una cosa del giorno: evento, turno, treno, promemoria, data, nota. */
    data class Item(
        val kind: Kind,
        val id: Long,
        val title: String,
        /** L'ora (la colonna a sinistra, come nell'app). */
        val time: String?,
        val late: Boolean = false,
        val color: Int? = null,
        val begin: Long = 0,
        val end: Long = 0,
        /** Spuntata oggi: resta, segnata fatta (come nell'app). */
        val done: Boolean = false,
        /** Quando (ms): l'ora di un promemoria o l'inizio di un evento. */
        val at: Long = 0,
        /** La riga sotto, la stessa dell'Agenda («6 h 30 min · Via Roma»). */
        val detail: String? = null,
    ) {
        val key: String get() = "${kind.name}:$id:$begin"
    }

    enum class Kind { TASK, DATE, EVENT, PARCEL, NOTE, SIM }

    /** Quanti giorni di calendario si leggono da oggi. */
    const val DAYS = 7

    /** Gli stessi giorni dell'Agenda (Home e pagina): [dueDays] con Oggi. */
    internal suspend fun loadDays(context: Context, zone: ZoneId): List<DueDay> {
        NotesStore.init(context)
        SimStore.init(context)
        val data = NotesStore.data.value
        val today = LocalDate.now(zone)
        val events = runCatching { CalendarRepository.eventsFrom(context, today, DAYS) }.getOrDefault(emptyMap())
        return dueDays(
            data.tasks, data.parcels, events.values.flatten(),
            now = LocalDateTime.now(zone), zone = zone,
            simRenewal = SimStore.status.value?.renewal?.takeIf { SimStore.linked.value },
            withToday = true, notes = data.notes,
        )
    }

    /** Tutte le cose di [today], come sotto OGGI nell'app. */
    internal fun todayItems(days: List<DueDay>, today: LocalDate, zone: ZoneId): List<Item> =
        days.firstOrNull { it.day == today && !it.past && !it.late }?.let { items(it, today, zone) }.orEmpty()

    private fun items(group: DueDay, today: LocalDate, zone: ZoneId): List<Item> =
        timelineEntries(listOf(group), today, zone).mapNotNull { (entry, row) ->
            // La riga di OGGI è un segno, non una voce.
            if (row.today) return@mapNotNull null
            // Le cose senza data stanno solo negli Appunti, come nell'app.
            if (isLoose(row)) return@mapNotNull null
            val (kind, id) = when {
                row.event != null -> Kind.EVENT to row.event.eventId
                row.task != null -> (if (row.task.allDay) Kind.DATE else Kind.TASK) to row.task.id
                row.parcel != null -> Kind.PARCEL to row.parcel.id
                row.note != null -> Kind.NOTE to row.note.id
                row.simRenewal -> Kind.SIM to 0L
                else -> return@mapNotNull null
            }
            Item(
                kind, id, entry.text,
                time = entry.time,
                late = entry.late,
                color = entry.color.takeIf { it != 0 },
                begin = row.event?.begin ?: 0,
                end = row.event?.end ?: 0,
                done = entry.done,
                at = row.at,
                detail = (entry.detail ?: entry.trip?.middle)?.takeIf { it.isNotBlank() },
            )
        }
}
