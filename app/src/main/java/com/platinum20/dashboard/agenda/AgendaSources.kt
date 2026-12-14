package com.platinum20.dashboard.agenda

import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.TaskItem
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Adesso, per gli adattatori: il giorno, l'istante e il fuso. Ogni adattatore dice da solo dove va ogni sua cosa
 * (passato, oggi, un giorno dopo, Appunti); [Agenda.build] le mette solo in fila.
 */
class AgendaClock(val now: LocalDateTime, val zone: ZoneId) {
    val today: LocalDate = now.toLocalDate()
    val nowMs: Long = now.atZone(zone).toInstant().toEpochMilli()
    fun startOf(day: LocalDate): Long = day.atStartOfDay(zone).toInstant().toEpochMilli()
    fun dayOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
}

/** Dove va una cosa: sulla linea nel suo giorno, sotto oggi fra le cose fatte oggi, o negli Appunti. */
enum class AgendaSlot { LINE, DONE_TODAY, LOOSE }

/** Una cosa con il suo posto, come la dà l'adattatore. */
data class Placed(val item: AgendaItem, val slot: AgendaSlot = AgendaSlot.LINE)

/** Da 24 ore in su: un evento lungo ha due voci, «Inizio» nel suo giorno e «Fine» nel giorno in cui finisce. */
fun CalendarEvent.isLong(): Boolean =
    if (allDay) end - begin > 25 * 3_600_000L else end - begin >= 24 * 3_600_000L

/** L'ultimo giorno: per tutto il giorno la fine è la mezzanotte dopo, quindi il giorno prima (dom 6 – mar 8). */
fun CalendarEvent.lastDay(zone: ZoneId): LocalDate =
    Instant.ofEpochMilli(end).atZone(zone).toLocalDate().let { if (allDay) it.minusDays(1) else it }

/** Che tipo di evento è: turno (Creators Pro), viaggio (dalle mail) o un evento qualsiasi. */
fun CalendarEvent.agendaKind(): AgendaKind = when {
    trip != null -> AgendaKind.TRIP
    // I turni sono eventi fatti da Canvas (id negativi), letti da Creators Pro.
    eventId < -1 -> AgendaKind.SHIFT
    else -> AgendaKind.EVENT
}

/** Che tipo di cosa è un promemoria: da spuntare (Appunti), una data di tutto il giorno o un promemoria che si ripete. */
fun TaskItem.agendaKind(): AgendaKind = when {
    tickable -> AgendaKind.TODO
    allDay -> AgendaKind.DATE
    else -> AgendaKind.REMINDER
}

/** Gli adattatori, uno per fonte. */
object AgendaSources {

    /**
     * Gli eventi del calendario (eventi, turni, viaggi, scadenze dei documenti). [split] = un evento lungo è due voci,
     * Inizio e Fine (pagina e Home); senza, sta solo nel giorno in cui è adesso (il blocco «Agenda del giorno»).
     */
    fun events(events: List<CalendarEvent>, c: AgendaClock, split: Boolean = true): List<Placed> {
        val out = mutableListOf<Placed>()
        fun add(e: CalendarEvent, day: LocalDate, at: Long, end: Boolean = false) {
            val key = "event-${e.eventId}-${e.begin}" + if (end) "-end" else ""
            out += Placed(AgendaItem(key, e.agendaKind(), day, at, event = e, endOf = end))
        }
        fun at(e: CalendarEvent, day: LocalDate, ms: Long) = if (e.allDay) c.startOf(day) else ms
        events.distinctBy { it.eventId to it.begin }.forEach { e ->
            val first = c.dayOf(e.begin)
            if (split && e.isLong()) {
                // Inizio nel suo giorno (anche se già passato), Fine nel giorno in cui finisce.
                add(e, first, at(e, first, e.begin))
                add(e, e.lastDay(c.zone), at(e, e.lastDay(c.zone), e.end), end = true)
                return@forEach
            }
            when {
                // Finito e di un giorno passato: resta nel suo giorno.
                e.end <= c.nowMs && first.isBefore(c.today) -> if (split) add(e, first, at(e, first, e.begin))
                // Iniziato ieri e ancora in corso conta oggi; quello di oggi già finito resta sotto OGGI.
                e.end > c.nowMs || first == c.today -> {
                    val day = maxOf(first, c.today)
                    add(e, day, if (e.allDay) c.startOf(day) else maxOf(e.begin, c.startOf(day)))
                }
            }
        }
        return out
    }

    /**
     * I promemoria: da spuntare → Appunti (oggi quelli fatti oggi); date e promemoria che si ripetono → la prossima
     * volta sulla linea, nel passato se non si ripetono; quelli fatti nel giorno in cui li hai fatti.
     */
    fun tasks(tasks: List<TaskItem>, c: AgendaClock, past: Boolean = true): List<Placed> {
        val out = mutableListOf<Placed>()
        // Da fare aperte: prima quelle con la data dalla più vicina, poi le altre dalla più vecchia.
        tasks.filter { !it.done && it.tickable }
            .sortedWith(compareBy<TaskItem>({ it.dueAt == null }, { it.dueAt ?: 0L }, { it.createdAt }))
            .forEach { t -> out += Placed(item(t, c.today, Long.MAX_VALUE), AgendaSlot.LOOSE) }
        tasks.filter { !it.done && !it.tickable }.forEach { t ->
            val next = t.nextAt(c.today, c.zone)?.toLocalDate()
            when {
                next != null && !next.isBefore(c.today) ->
                    out += Placed(item(t, next, if (t.allDay) c.startOf(next) else t.nextAt(c.today, c.zone)!!.atZone(c.zone).toInstant().toEpochMilli()))
                // Una data che non si ripete, passata: resta nel suo giorno come un evento.
                past && t.repeat == null -> t.day(c.zone)?.takeIf { it.isBefore(c.today) }
                    ?.let { day -> out += Placed(item(t, day, if (t.allDay) c.startOf(day) else t.dueAt!!)) }
            }
        }
        // Le cose fatte: nel giorno in cui le hai fatte; quelle di oggi in fondo a OGGI, le da spuntare negli Appunti.
        tasks.filter { it.done }.sortedBy { it.doneAt ?: 0L }.forEach { t ->
            val at = t.doneAt ?: t.dueAt ?: t.createdAt
            val day = c.dayOf(at)
            when {
                day == c.today -> out += Placed(item(t, day, t.doneAt ?: c.nowMs),
                    if (t.tickable) AgendaSlot.LOOSE else AgendaSlot.DONE_TODAY)
                past && day.isBefore(c.today) && at <= c.nowMs && !t.tickable -> out += Placed(item(t, day, at))
            }
        }
        return out
    }

    private fun item(t: TaskItem, day: LocalDate, at: Long) = AgendaItem("task-${t.id}", t.agendaKind(), day, at, task = t)

    /**
     * Le note: quelle di una Raccolta con la data stanno in quel giorno (da oggi in poi: la data è un promemoria,
     * non uno storico); tutte le note vive stanno negli Appunti, fissate prima e poi dalla più nuova.
     * Video, brani e articoli salvati e le pagine della guida non ci sono come note ([looseItems] li aggiunge).
     */
    fun notes(notes: List<Note>, c: AgendaClock): List<Placed> {
        val live = notes.filter { it.archivedAt == null }
        val dated = live.filter { it.due?.isBefore(c.today) == false }
            .map { n -> Placed(AgendaItem("notedue-${n.id}", AgendaKind.NOTE_DUE, n.due!!, c.startOf(n.due), note = n)) }
        val loose = live.filterNot(com.platinum20.dashboard.capture.SavedLinks::livesElsewhere)
            .filterNot(com.platinum20.dashboard.notes.ExampleNotes::isGuidePage)
            .sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.createdAt })
            .map { n -> Placed(AgendaItem("note-${n.id}", AgendaKind.NOTE, c.today, Long.MAX_VALUE, note = n), AgendaSlot.LOOSE) }
        return dated + loose
    }

    /** Il rinnovo dell'offerta SIM, da oggi in poi. */
    fun sim(renewal: LocalDate?, c: AgendaClock): List<Placed> =
        renewal?.takeIf { !it.isBefore(c.today) }
            ?.let { listOf(Placed(AgendaItem("sim-renewal", AgendaKind.SIM, it, c.startOf(it)))) }.orEmpty()
}
