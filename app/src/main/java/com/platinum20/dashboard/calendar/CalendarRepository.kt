package com.platinum20.dashboard.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.ContentValues
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.platinum20.dashboard.shifts.Shift
import com.platinum20.dashboard.shifts.ShiftStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

data class CalendarEvent(
    val eventId: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
    val location: String,
    val color: Int,
    /** Un viaggio in treno ([Trips.shape]): partenza e arrivo sulla stessa riga. */
    val trip: Trip? = null,
    /** Per un turno: quante persone sono in turno (io compreso), mostrato come icona accanto alla durata. */
    val people: Int? = null,
    /** Per un turno: chi altro è in turno con me, per "In doppio con …" nella riga di mezzo. */
    val mates: List<String> = emptyList(),
    /** Le note dell'evento: per un treno ci sono carrozza e posto del biglietto ([Trips.shape]). */
    val description: String = "",
    /** Annullato da chi l'ha creato: barrato, con «Annullato» in arancio (idea 1). */
    val cancelled: Boolean = false,
    /** Un invito a cui ho detto «forse» o non ho ancora risposto: «da confermare» (idea 2). */
    val tentative: Boolean = false,
    /** La regola con cui si ripete ("FREQ=WEEKLY;BYDAY=MO"), vuota se è una volta sola. */
    val rrule: String = "",
    /** L'inizio della prima volta della serie: per gli anni di un anniversario (idea 51). 0 = non si sa. */
    val firstBegin: Long = 0L,
    /** Chi c'è oltre a me, per nome ([EventFacts.guestNames]). */
    val guests: List<String> = emptyList(),
    /** Gli avvisi, in minuti prima dell'inizio. */
    val alertMinutes: List<Int> = emptyList(),
)

/** Il colore dei turni nel calendario. */
private const val SHIFT_COLOR = 0xFF7A5AF8.toInt()

/** Il turno nel calendario: sotto durata e compagnia, venduto, scaglione e guadagno, dalla busta paga ("$504,67 · 12% → $60,56"). */
internal fun shiftEvent(s: Shift, pay: com.platinum20.dashboard.shifts.ShiftEarning? = null, now: Long = System.currentTimeMillis()) =
    CalendarEvent(s.eventId, com.platinum20.dashboard.shifts.ShiftParse.shortTitle(s.title), s.start, s.end, allDay = false, location = com.platinum20.dashboard.shifts.ShiftPay.shown(pay, s.start, s.end, now)?.takeIf(com.platinum20.dashboard.shifts.ShiftPay::worked)?.let(com.platinum20.dashboard.shifts.ShiftPay::soldLine).orEmpty(), people = s.mates.size + 1, mates = s.mates, color = SHIFT_COLOR)

/** La scheda di un turno: solo lettura, si cambia su Creators Pro. Nelle note com'è andato e il mese. */
internal fun shiftDetail(
    s: Shift,
    pay: com.platinum20.dashboard.shifts.ShiftEarning? = null,
    month: com.platinum20.dashboard.shifts.PayMonth? = null,
) = EventDetail(
    id = s.eventId, title = com.platinum20.dashboard.shifts.ShiftParse.shortTitle(s.title), begin = s.start, end = s.end, allDay = false, location = "",
    description = com.platinum20.dashboard.shifts.ShiftPay.detail(pay, month), recurring = false, calendarId = -1, calendarName = "Creators Pro", writable = false, color = SHIFT_COLOR,
)

/** Eventi dei calendari del telefono (Google, Samsung, Outlook…), letti dal provider di sistema. */
object CalendarRepository {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun canWrite(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Eventi del giorno indicato, prima quelli di tutto il giorno e poi in ordine di orario. */
    suspend fun eventsOn(context: Context, day: LocalDate = LocalDate.now()): List<CalendarEvent> =
        eventsFrom(context, day, days = 1)[day].orEmpty()

    /** Eventi dei [days] giorni da [first] in poi, giorno per giorno (un evento di più giorni compare in ognuno). */
    suspend fun eventsFrom(context: Context, first: LocalDate, days: Int): Map<LocalDate, List<CalendarEvent>> = withContext(Dispatchers.IO) {
        val zone = ZoneId.systemDefault()
        val start = first.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = first.plusDays(days.toLong()).atStartOfDay(zone).toInstant().toEpochMilli()

        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, start - DAY_MS)
            ContentUris.appendId(it, end + DAY_MS)
        }.build()
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.DESCRIPTION,
            CalendarContract.Instances.STATUS,
            CalendarContract.Instances.SELF_ATTENDEE_STATUS,
            CalendarContract.Instances.RRULE,
            CalendarContract.Instances.DTSTART,
            CalendarContract.Instances.HAS_ALARM,
            CalendarContract.Instances.OWNER_ACCOUNT,
        )
        val events = mutableListOf<CalendarEvent>()
        val owners = HashMap<Long, String>()
        val alarmed = HashSet<Long>()
        val years = BirthYears.all(context)
        if (hasPermission(context)) runCatching {
            // Solo i calendari visibili nell'app Calendario, senza gli inviti rifiutati.
            val selection = "${CalendarContract.Instances.VISIBLE} = 1 AND " +
                "${CalendarContract.Instances.SELF_ATTENDEE_STATUS} != ${CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED}"
            context.contentResolver.query(uri, projection, selection, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
                while (c.moveToNext()) {
                    events += CalendarEvent(
                        eventId = c.getLong(0),
                        title = c.getString(1)?.takeIf { it.isNotBlank() } ?: "(Senza titolo)",
                        begin = c.getLong(2),
                        end = c.getLong(3),
                        allDay = c.getInt(4) == 1,
                        location = c.getString(5).orEmpty(),
                        color = c.getInt(6),
                        description = c.getString(7).orEmpty(),
                        cancelled = !c.isNull(8) && c.getInt(8) == CalendarContract.Events.STATUS_CANCELED,
                        tentative = !c.isNull(9) && c.getInt(9).let {
                            it == CalendarContract.Attendees.ATTENDEE_STATUS_TENTATIVE || it == CalendarContract.Attendees.ATTENDEE_STATUS_INVITED
                        },
                        rrule = c.getString(10).orEmpty(),
                        firstBegin = BirthYears.firstBegin(years[c.getLong(0)], if (c.isNull(11)) 0L else c.getLong(11)),
                    )
                    owners[c.getLong(0)] = c.getString(13).orEmpty()
                    if (!c.isNull(12) && c.getInt(12) == 1) alarmed += c.getLong(0)
                }
            }
        }
        // Invitati e avvisi in poche domande sole al calendario (non una per evento): con chi e «🔔 30 min prima».
        if (events.isNotEmpty()) {
            val guests = guests(context, owners)
            val alerts = alerts(context, alarmed)
            if (guests.isNotEmpty() || alerts.isNotEmpty()) events.replaceAll { e ->
                e.copy(guests = guests[e.eventId].orEmpty(), alertMinutes = alerts[e.eventId].orEmpty())
            }
        }
        // I turni di Creators Pro: eventi come gli altri, ma solo in Canvas (non nel calendario del telefono).
        ShiftStore.init(context)
        val shifts = ShiftStore.shifts.value.filter { it.end > start && it.start < end }.map { shiftEvent(it, ShiftStore.payFor(it)) }
        // I treni di Gmail: un viaggio solo, con partenza e arrivo.
        CalendarDays.group((Trips.shape(events) + shifts).sortedBy { it.begin }, first, days, zone)
    }

    /** Tutto quello che serve per la scheda di un evento; null se non esiste più. */
    suspend fun event(context: Context, id: Long): EventDetail? = withContext(Dispatchers.IO) {
        if (id < -1) {
            ShiftStore.init(context)
            return@withContext ShiftStore.shifts.value.firstOrNull { it.eventId == id }?.let {
                shiftDetail(it, ShiftStore.payFor(it), com.platinum20.dashboard.shifts.ShiftPay.monthOf(it.start, ShiftStore.payMonths.value))
            }
        }
        if (!hasPermission(context)) return@withContext null
        val projection = arrayOf(
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.ALL_DAY,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.RRULE,
            CalendarContract.Events.CALENDAR_ID,
            CalendarContract.Events.CALENDAR_DISPLAY_NAME,
            CalendarContract.Events.CALENDAR_ACCESS_LEVEL,
            CalendarContract.Events.DISPLAY_COLOR,
            CalendarContract.Events.DURATION,
            CalendarContract.Events.ACCOUNT_TYPE,
            CalendarContract.Events.ORGANIZER,
            CalendarContract.Events.OWNER_ACCOUNT,
            CalendarContract.Events.EVENT_COLOR,
            CalendarContract.Events.EVENT_COLOR_KEY,
            CalendarContract.Events.ACCOUNT_NAME,
        )
        runCatching {
            context.contentResolver.query(
                ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id), projection, null, null, null,
            )?.use { c ->
                if (!c.moveToFirst()) return@use null
                val begin = c.getLong(1)
                val end = if (c.isNull(2)) begin + CalendarDays.durationMs(c.getString(11)) else c.getLong(2)
                EventDetail(
                    id = id,
                    title = c.getString(0).orEmpty(),
                    begin = begin,
                    end = end,
                    allDay = c.getInt(3) == 1,
                    location = c.getString(4).orEmpty(),
                    description = c.getString(5).orEmpty(),
                    recurring = !c.getString(6).isNullOrBlank(),
                    calendarId = c.getLong(7),
                    calendarName = c.getString(8).orEmpty(),
                    writable = c.getInt(9) >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR,
                    color = c.getInt(10),
                    rrule = c.getString(6).orEmpty(),
                    reminders = reminders(context, id),
                    accountType = c.getString(12).orEmpty(),
                    organizer = c.getString(13).orEmpty(),
                    owner = c.getString(14).orEmpty(),
                    eventColor = if (c.isNull(15)) 0 else c.getInt(15),
                    colorKey = c.getString(16)?.takeIf { it.isNotBlank() },
                    accountName = c.getString(17).orEmpty(),
                )
            }
        }.getOrNull()
    }

    /** Chi c'è con me in ogni evento: una domanda ogni [CHUNK] eventi. [owners] = evento → account del calendario. */
    private fun guests(context: Context, owners: Map<Long, String>): Map<Long, List<String>> {
        val rows = HashMap<Long, MutableList<EventFacts.Guest>>()
        owners.keys.chunked(CHUNK).forEach { ids ->
            runCatching {
                context.contentResolver.query(
                    CalendarContract.Attendees.CONTENT_URI,
                    arrayOf(
                        CalendarContract.Attendees.EVENT_ID,
                        CalendarContract.Attendees.ATTENDEE_NAME,
                        CalendarContract.Attendees.ATTENDEE_EMAIL,
                        CalendarContract.Attendees.ATTENDEE_TYPE,
                        CalendarContract.Attendees.ATTENDEE_STATUS,
                    ),
                    "${CalendarContract.Attendees.EVENT_ID} IN (${ids.joinToString(",")})", null, null,
                )?.use { c ->
                    while (c.moveToNext()) rows.getOrPut(c.getLong(0)) { mutableListOf() } += EventFacts.Guest(
                        name = c.getString(1).orEmpty(),
                        email = c.getString(2).orEmpty(),
                        resource = !c.isNull(3) && c.getInt(3) == CalendarContract.Attendees.TYPE_RESOURCE,
                        declined = !c.isNull(4) && c.getInt(4) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED,
                    )
                }
            }
        }
        return rows.mapValues { (id, list) -> EventFacts.guestNames(owners[id].orEmpty(), list) }.filterValues { it.isNotEmpty() }
    }

    /** Gli avvisi a schermo (non le mail) degli eventi che ne hanno, in minuti prima. */
    private fun alerts(context: Context, ids: Set<Long>): Map<Long, List<Int>> {
        val out = HashMap<Long, MutableList<Int>>()
        ids.chunked(CHUNK).forEach { chunk ->
            runCatching {
                context.contentResolver.query(
                    CalendarContract.Reminders.CONTENT_URI,
                    arrayOf(CalendarContract.Reminders.EVENT_ID, CalendarContract.Reminders.MINUTES, CalendarContract.Reminders.METHOD),
                    "${CalendarContract.Reminders.EVENT_ID} IN (${chunk.joinToString(",")})", null, null,
                )?.use { c ->
                    while (c.moveToNext()) {
                        val method = if (c.isNull(2)) CalendarContract.Reminders.METHOD_DEFAULT else c.getInt(2)
                        if (method != CalendarContract.Reminders.METHOD_ALERT && method != CalendarContract.Reminders.METHOD_DEFAULT) continue
                        val minutes = if (c.isNull(1)) continue else c.getInt(1)
                        // -1 = "l'avviso di default del calendario": non si sa quanto prima, non si scrive.
                        if (minutes >= 0) out.getOrPut(c.getLong(0)) { mutableListOf() } += minutes
                    }
                }
            }
        }
        return out
    }

    /** Quanti eventi per domanda: sotto il limite di SQLite e veloce anche con un anno di calendario. */
    private const val CHUNK = 300

    /** Gli avvisi dell'evento (minuti prima); vuota se non ne ha o non si leggono. */
    private fun reminders(context: Context, id: Long): List<Int> = runCatching {
        CalendarContract.Reminders.query(context.contentResolver, id, arrayOf(CalendarContract.Reminders.MINUTES))?.use { c ->
            buildList { while (c.moveToNext()) add(c.getInt(0)) }
        }.orEmpty()
    }.getOrDefault(emptyList())

    /** I calendari in cui si può scrivere, il principale per primo. */
    suspend fun writableCalendars(context: Context): List<CalendarInfo> = withContext(Dispatchers.IO) {
        if (!hasPermission(context)) return@withContext emptyList()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.IS_PRIMARY,
        )
        val selection = "${CalendarContract.Calendars.VISIBLE} = 1 AND " +
            "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ${CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR}"
        val list = mutableListOf<CalendarInfo>()
        runCatching {
            context.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, projection, selection, null, null)?.use { c ->
                while (c.moveToNext()) {
                    list += CalendarInfo(
                        id = c.getLong(0),
                        name = c.getString(1).orEmpty().ifBlank { c.getString(2).orEmpty() },
                        account = c.getString(2).orEmpty(),
                        color = c.getInt(3),
                        primary = c.getInt(4) == 1,
                    )
                }
            }
        }
        list.sortedByDescending { it.primary }
    }

    /** Crea o aggiorna l'evento; restituisce il suo id, null se il calendario ha rifiutato. */
    suspend fun save(context: Context, draft: EventDraft, zone: ZoneId = ZoneId.systemDefault()): Long? = withContext(Dispatchers.IO) {
        if (!canWrite(context)) return@withContext null
        val values = ContentValues()
        draft.toValues(zone).forEach { (key, value) ->
            when (value) {
                null -> values.putNull(key)
                is Long -> values.put(key, value)
                is Int -> values.put(key, value)
                else -> values.put(key, value.toString())
            }
        }
        runCatching {
            val id = draft.id
            if (id == null) {
                context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)?.let { ContentUris.parseId(it) }
            } else {
                val rows = context.contentResolver.update(
                    ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id), values, null, null,
                )
                id.takeIf { rows > 0 }
            }
        }.getOrNull()?.also { CalendarChanges.bump() }
    }

    /** Un evento nuovo da campi già pronti (i promemoria diventati eventi); il suo id, null se il calendario rifiuta. */
    suspend fun insert(context: Context, fields: Map<String, Any?>): Long? = withContext(Dispatchers.IO) {
        if (!canWrite(context)) return@withContext null
        val values = ContentValues()
        fields.forEach { (key, value) ->
            when (value) {
                null -> values.putNull(key)
                is Long -> values.put(key, value)
                is Int -> values.put(key, value)
                else -> values.put(key, value.toString())
            }
        }
        runCatching {
            context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)?.let { ContentUris.parseId(it) }?.takeIf { it > 0 }
        }.getOrNull()?.also { CalendarChanges.bump() }
    }

    /**
     * Ripara le serie che ogni anno finiscono al primo anno senza una fine scritta nella regola (l'anno vero messo
     * dalla 1.744 senza regola e durata): le riscrive intere, così il calendario le fa ripetere di nuovo.
     * Restituisce quante.
     */
    private data class CutSeries(val id: Long, val start: Long, val rule: String, val duration: String, val allDay: Boolean)

    suspend fun repairYearly(context: Context): Int = withContext(Dispatchers.IO) {
        if (!canWrite(context)) return@withContext 0
        val broken = runCatching {
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                arrayOf(CalendarContract.Events._ID, CalendarContract.Events.DTSTART, CalendarContract.Events.RRULE, CalendarContract.Events.DURATION, CalendarContract.Events.ALL_DAY, CalendarContract.Events.LAST_DATE),
                "${CalendarContract.Events.RRULE} LIKE '%FREQ=YEARLY%' AND ${CalendarContract.Events.DELETED} = 0 AND " +
                    "${CalendarContract.Events.LAST_DATE} IS NOT NULL AND ${CalendarContract.Events.ORIGINAL_ID} IS NULL",
                null, null,
            )?.use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val rule = c.getString(2).orEmpty()
                        if (!EventEdits.yearlyCut(rule, c.getLong(1), c.getLong(5))) continue
                        add(CutSeries(c.getLong(0), c.getLong(1), rule, c.getString(3).orEmpty(), c.getInt(4) == 1))
                    }
                }
            }.orEmpty()
        }.getOrDefault(emptyList())
        var fixed = 0
        for (b in broken) {
            val length = EventEdits.durationMs(b.duration) ?: if (b.allDay) DAY_MS else 3_600_000L
            if (update(context, b.id, EventEdits.seriesStartValues(b.start, b.rule, length, b.allDay, java.time.ZoneId.systemDefault()))) fixed++
        }
        fixed
    }

    /** "Solo questa volta" su una serie: aggiunge l'eccezione e restituisce il suo id, null se il calendario rifiuta. */
    suspend fun addException(context: Context, seriesId: Long, fields: Map<String, Any?>): Long? = withContext(Dispatchers.IO) {
        if (!canWrite(context) || seriesId < 0) return@withContext null
        val values = ContentValues()
        fields.forEach { (key, value) ->
            when (value) {
                null -> values.putNull(key)
                is Long -> values.put(key, value)
                is Int -> values.put(key, value)
                else -> values.put(key, value.toString())
            }
        }
        runCatching {
            context.contentResolver.insert(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_EXCEPTION_URI, seriesId), values)
                ?.let { ContentUris.parseId(it) }?.takeIf { it > 0 }
        }.getOrNull()?.also { CalendarChanges.bump() }
    }

    /** Cambia alcuni campi di un evento (titolo, luogo, ripetizione) dentro la sua pagina; false se non riesce. */
    suspend fun update(context: Context, id: Long, fields: Map<String, Any?>): Boolean = withContext(Dispatchers.IO) {
        if (!canWrite(context) || id < 0) return@withContext false
        val values = ContentValues()
        fields.forEach { (key, value) ->
            when (value) {
                null -> values.putNull(key)
                is Long -> values.put(key, value)
                is Int -> values.put(key, value)
                else -> values.put(key, value.toString())
            }
        }
        runCatching {
            context.contentResolver.update(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id), values, null, null) > 0
        }.getOrDefault(false).also { if (it) CalendarChanges.bump() }
    }

    /** I colori che il calendario dell'evento accetta (tabella Colors); vuota = nessuna chiave, si scrive il colore. */
    suspend fun eventColors(context: Context, accountName: String, accountType: String): List<EventColors.Choice> = withContext(Dispatchers.IO) {
        val offered = runCatching {
            context.contentResolver.query(
                CalendarContract.Colors.CONTENT_URI,
                arrayOf(CalendarContract.Colors.COLOR_KEY, CalendarContract.Colors.COLOR),
                "${CalendarContract.Colors.ACCOUNT_NAME} = ? AND ${CalendarContract.Colors.ACCOUNT_TYPE} = ? AND ${CalendarContract.Colors.COLOR_TYPE} = ?",
                arrayOf(accountName, accountType, CalendarContract.Colors.TYPE_EVENT.toString()), null,
            )?.use { c -> buildList { while (c.moveToNext()) c.getString(0)?.let { add(it to c.getInt(1)) } } }
        }.getOrNull().orEmpty()
        EventColors.palette(offered, accountType == "com.google")
    }

    /** Il colore del solo evento ([choice] null = torna quello del calendario). */
    suspend fun setColor(context: Context, id: Long, choice: EventColors.Choice?): Boolean = update(
        context, id,
        when {
            choice == null -> mapOf(CalendarContract.Events.EVENT_COLOR_KEY to null, CalendarContract.Events.EVENT_COLOR to null)
            // Con la chiave il calendario scrive da solo il colore giusto (e Google lo sincronizza).
            choice.key != null -> mapOf(CalendarContract.Events.EVENT_COLOR_KEY to choice.key)
            else -> mapOf(CalendarContract.Events.EVENT_COLOR_KEY to null, CalendarContract.Events.EVENT_COLOR to choice.argb)
        },
    )

    /** L'avviso dell'evento: toglie quelli di prima e ne mette uno ([minutes] null = nessuno). */
    suspend fun setAlarm(context: Context, id: Long, minutes: Int?): Boolean = withContext(Dispatchers.IO) {
        if (!canWrite(context) || id < 0) return@withContext false
        runCatching {
            val cr = context.contentResolver
            cr.delete(CalendarContract.Reminders.CONTENT_URI, "${CalendarContract.Reminders.EVENT_ID} = ?", arrayOf(id.toString()))
            if (minutes != null) {
                cr.insert(CalendarContract.Reminders.CONTENT_URI, ContentValues().apply {
                    put(CalendarContract.Reminders.EVENT_ID, id)
                    put(CalendarContract.Reminders.MINUTES, minutes)
                    put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                })
            }
            true
        }.getOrDefault(false).also { if (it) CalendarChanges.bump() }
    }

    /** Elimina l'evento (per quelli che si ripetono, tutta la serie). */
    suspend fun delete(context: Context, id: Long): Boolean = withContext(Dispatchers.IO) {
        if (!canWrite(context)) return@withContext false
        runCatching {
            context.contentResolver.delete(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id), null, null) > 0
        }.getOrDefault(false).also { if (it) CalendarChanges.bump() }
    }

    private const val DAY_MS = 24 * 60 * 60_000L
}
