package com.platinum20.dashboard.calendar

import android.content.Context
import android.provider.CalendarContract
import com.platinum20.dashboard.notes.Alert
import com.platinum20.dashboard.notes.ItemColors
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.Repeat
import com.platinum20.dashboard.notes.TaskItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Promemoria ed eventi sono una cosa sola (Antonio, 2026-12-07: "a parte dove sono salvati, cosa cambia? Nulla"):
 * ogni cosa con la data che non si spunta (compleanni, date da ricordare, ricorrenti) diventa un evento del
 * calendario del telefono, con ripetizione, avviso, luogo, note e colore. L'anno vero di un compleanno diventa
 * l'inizio della serie, così l'evento dice "compie N anni" ([EventFacts.anniversary]).
 * I Da fare (senza data, o con giorno e ora, che si spuntano) restano in Appunti. Anche la scadenza e il «Rinnovare»
 * dei Documenti diventano eventi (Antonio, 2026-12-08: "allora tutto eventi"), legati al documento ([moveDocs]).
 * Senza permesso di scrivere nel calendario non si sposta niente: restano come prima.
 */
object PromemoriaMove {
    private val lock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Un evento timed preso da un promemoria dura un'ora, come un evento nuovo. */
    private const val TIMED_MINUTES = 60L

    /**
     * Quelli da spostare: hanno una data, non si spuntano e non sono chiusi. [keep] = le date che Canvas tiene
     * legate a qualcos'altro (scadenza e "Rinnovare" dei Documenti): le cambia e le toglie da sé, restano dove sono.
     */
    fun toMove(tasks: List<TaskItem>, keep: Set<Long> = emptySet()): List<TaskItem> =
        tasks.filter { it.dueAt != null && !it.tickable && !it.done && it.id !in keep }

    /** Le date dei Documenti, che il documento aggiorna da solo. */
    private fun documentDates(context: Context): Set<Long> {
        com.platinum20.dashboard.docs.DocumentsStore.init(context)
        return com.platinum20.dashboard.docs.DocumentsStore.docs.value.flatMap { listOfNotNull(it.countdownId, it.remindId) }.toSet()
    }

    /**
     * Il primo giorno della serie. Un compleanno con l'anno vero parte da quell'anno; un ricorrente parte dalla
     * prossima volta (niente mesi di volte passate in Agenda); il resto dal giorno salvato.
     */
    fun start(t: TaskItem, today: LocalDate, zone: ZoneId): LocalDateTime? {
        val saved = Instant.ofEpochMilli(t.dueAt ?: return null).atZone(zone).toLocalDateTime()
        val r = t.repeat ?: return saved
        val next = t.nextAt(today, zone) ?: saved
        val first = t.firstYear
        // Come [TaskItem.yearsAtNext]: con l'anno corrente o quello prima l'anno vero non si sa.
        return if (r == Repeat.YEARLY && first != null && first <= next.year - 2) next.withYear(first) else next
    }

    /** I campi dell'evento nuovo, come li vuole il provider (con la regola DURATION, senza DTEND). */
    fun values(t: TaskItem, calendarId: Long, today: LocalDate, zone: ZoneId): Map<String, Any?>? {
        val at = start(t, today, zone) ?: return null
        val v = linkedMapOf<String, Any?>(
            CalendarContract.Events.CALENDAR_ID to calendarId,
            CalendarContract.Events.TITLE to t.text.trim().ifEmpty { "Promemoria" },
            CalendarContract.Events.EVENT_LOCATION to t.place.trim(),
            CalendarContract.Events.DESCRIPTION to t.notes.trim(),
        )
        val begin: Long
        val length: Long
        if (t.allDay) {
            begin = at.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            length = DAY_MS
            v[CalendarContract.Events.ALL_DAY] = 1
            v[CalendarContract.Events.EVENT_TIMEZONE] = "UTC"
        } else {
            begin = at.atZone(zone).toInstant().toEpochMilli()
            length = TIMED_MINUTES * 60_000L
            v[CalendarContract.Events.ALL_DAY] = 0
            v[CalendarContract.Events.EVENT_TIMEZONE] = zone.id
        }
        v[CalendarContract.Events.DTSTART] = begin
        val r = t.repeat
        if (r == null) {
            v[CalendarContract.Events.DTEND] = begin + length
        } else {
            v[CalendarContract.Events.RRULE] = EventEdits.ruleOf(r)
            v[CalendarContract.Events.DURATION] = EventEdits.durationOf(length, t.allDay)
        }
        return v
    }

    /**
     * L'avviso in minuti prima dell'inizio; null = nessuno. Per tutto il giorno il calendario conta da mezzanotte e
     * non sa dire "alle 9 del giorno stesso": diventa "il giorno prima alle 9", come gli avvisi degli eventi.
     */
    fun alarmMinutes(t: TaskItem): Int? = when {
        t.alert == Alert.NONE -> null
        t.allDay -> 15 * 60
        t.alert == Alert.DAY_BEFORE -> 24 * 60
        else -> t.alert.minutesBefore.toInt()
    }

    /** Sposta quello che c'è da spostare, senza aspettare (all'apertura e all'uscita dall'app). */
    fun runLater(context: Context) {
        val app = context.applicationContext
        scope.launch {
            runCatching { run(app) }
            // Le serie di compleanni tagliate dalla 1.744 (anno vero scritto) tornano a ripetersi.
            runCatching { CalendarRepository.repairYearly(app) }.getOrNull()?.takeIf { it > 0 }?.let {
                com.platinum20.dashboard.diag.DiagLog.event("compleanni", "$it serie riparate")
            }
        }
    }

    /**
     * Le date dei Documenti diventano i loro eventi: se il documento ne ha già uno lo aggiorna (nome, giorno),
     * altrimenti lo crea. La data si toglie solo dopo che l'evento c'è.
     */
    private suspend fun moveDocs(context: Context, calendarId: Long, today: LocalDate, zone: ZoneId): Int {
        val docs = com.platinum20.dashboard.docs.DocumentsStore
        docs.init(context)
        var moved = 0
        for (doc in docs.docs.value) {
            for (remind in listOf(false, true)) {
                val taskId = (if (remind) doc.remindId else doc.countdownId) ?: continue
                val task = NotesStore.task(taskId) ?: continue
                val values = values(task, calendarId, today, zone) ?: continue
                val old = if (remind) doc.remindEvent else doc.countdownEvent
                val event = old?.takeIf { CalendarRepository.update(context, it, values - CalendarContract.Events.CALENDAR_ID) }
                    ?: CalendarRepository.insert(context, values)
                    ?: continue
                // Come prima: l'avviso alle 9 del giorno, che il calendario dice «il giorno prima alle 9».
                CalendarRepository.setAlarm(context, event, alarmMinutes(task))
                withContext(Dispatchers.Main) {
                    docs.movedToEvent(doc.id, remind, taskId, event)
                    NotesStore.deleteTask(taskId)
                }
                moved++
            }
        }
        return moved
    }

    /** Quanti promemoria sono diventati eventi. Uno alla volta: si cancella solo dopo che l'evento c'è. */
    suspend fun run(context: Context): Int = lock.withLock {
        if (!CalendarRepository.canWrite(context)) return@withLock 0
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val docDates = documentDates(context)
        val todo = toMove(NotesStore.data.value.tasks, docDates)
        if (todo.isEmpty() && docDates.isEmpty()) return@withLock 0
        val calendar = CalendarRepository.writableCalendars(context).firstOrNull() ?: return@withLock 0
        var moved = moveDocs(context, calendar.id, today, zone)
        val keep = documentDates(context)
        for (t in todo) {
            // Nel frattempo può essere stata cambiata o tolta: si rilegge.
            val now = NotesStore.task(t.id)?.takeIf { toMove(listOf(it), keep).isNotEmpty() } ?: continue
            val values = values(now, calendar.id, today, zone) ?: continue
            val id = CalendarRepository.insert(context, values) ?: continue
            alarmMinutes(now)?.let { CalendarRepository.setAlarm(context, id, it) }
            val color = ItemColors.of(ItemColors.task(now.id))
            if (color != 0) CalendarRepository.update(context, id, mapOf(CalendarContract.Events.EVENT_COLOR to color))
            withContext(Dispatchers.Main) {
                if (color != 0) ItemColors.set(context, ItemColors.task(now.id), null)
                NotesStore.deleteTask(now.id)
            }
            moved++
        }
        if (moved > 0) com.platinum20.dashboard.diag.DiagLog.event("promemoria", "$moved diventati eventi")
        moved
    }

    private const val DAY_MS = 24 * 60 * 60_000L
}
