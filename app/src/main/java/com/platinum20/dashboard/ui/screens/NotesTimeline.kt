package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.platinum20.dashboard.notes.NoteText
import com.platinum20.dashboard.media.coverImage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.notes.Parcel
import com.platinum20.dashboard.notes.TaskItem
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * "Prossimi giorni": tutto quello che arriva un giorno (promemoria, date da ricordare, pacchi, eventi del
 * calendario) in una lista sola divisa per giorno, con quanto manca a destra. In Oggi la stessa
 * lista si ferma a una settimana; qui va avanti finché c'è qualcosa.
 */
internal data class DueRow(
    val key: String,
    val day: LocalDate?,
    /** Per l'ordine dentro il giorno: prima le cose di tutto il giorno, poi per orario. */
    val at: Long,
    val task: TaskItem? = null,
    val parcel: Parcel? = null,
    val event: CalendarEvent? = null,
    /** Il rinnovo dell'offerta SIM: tocco = pagina SIM. */
    val simRenewal: Boolean = false,
    /** Una nota senza data: sta sempre in Oggi finché c'è (Antonio, calendario unico). */
    val note: com.platinum20.dashboard.notes.Note? = null,
    /** La riga "OGGI" in cima a oggi: si disegna come il segno di oggi, non come una voce. */
    val today: Boolean = false,
    /** Un promemoria o un pacco in ritardo, portato a oggi: qui il giorno in cui scadeva. */
    val overdueFrom: LocalDate? = null,
    /** La riga «Fine» di un evento lungo ([isLong]), nel giorno in cui finisce (Antonio, 2026-12-01). */
    val endOf: Boolean = false,
    /** Un giorno senza niente: c'è lo stesso, col suo nome e «libero» ([AgendaScale.withEmptyDays]). */
    val emptyDay: Boolean = false,
)

/** La chiave del colore scelto per la riga: Da fare, pacchi, note, turni e viaggi (gli eventi lo tengono nel calendario). */
internal fun itemColorKey(r: DueRow): String? = when {
    r.task != null -> com.platinum20.dashboard.notes.ItemColors.task(r.task.id)
    r.parcel != null -> com.platinum20.dashboard.notes.ItemColors.parcel(r.parcel.id)
    r.note != null -> com.platinum20.dashboard.notes.ItemColors.note(r.note.id)
    r.event != null && (r.event.trip != null || r.event.eventId < -1) -> com.platinum20.dashboard.notes.ItemColors.event(r.event.eventId)
    else -> null
}

/** Da 24 ore in su, con un orario: la fine va su una riga sua nel giorno in cui finisce, non attaccata all'inizio. */
internal fun CalendarEvent.isLong(): Boolean =
    if (allDay) end - begin > 25 * 3_600_000L else end - begin >= 24 * 3_600_000L

/**
 * Il giorno della voce «Fine»: per un evento di tutto il giorno la fine è la mezzanotte dopo l'ultimo giorno,
 * quindi l'ultimo giorno è quello prima (la vacanza da dom 6 a mar 8 finisce mar 8, non mer 9).
 */
internal fun CalendarEvent.lastDay(zone: ZoneId): LocalDate =
    Instant.ofEpochMilli(end).atZone(zone).toLocalDate().let { if (allDay) it.minusDays(1) else it }

/** Un giorno della lista. [late] = "Scaduti" in cima; [day] null e non late = pacchi senza data, in fondo. */
internal data class DueDay(
    val day: LocalDate?,
    val late: Boolean,
    val rows: List<DueRow>,
    /** Un giorno già passato (cose fatte, pacchi arrivati, eventi finiti): sta sopra, scorrendo in su. */
    val past: Boolean = false,
) {
    val key: String get() = when {
        past -> "p${day?.toEpochDay()}"
        late -> "late"
        day == null -> "nodate"
        else -> "d${day.toEpochDay()}"
    }
}

/** Quanti giorni indietro si guarda: scorrendo in su in Prossimi giorni si torna nel passato. */
internal const val PAST_DAYS = 60

/**
 * Il passato di Prossimi giorni, dal più vecchio a adesso: promemoria fatti (nel giorno in cui li hai fatti),
 * pacchi arrivati, eventi del calendario già finiti negli ultimi [PAST_DAYS] giorni. Va sopra [dueDays].
 */
internal fun pastDays(
    tasks: List<TaskItem>,
    parcels: List<Parcel>,
    events: List<CalendarEvent>,
    now: LocalDateTime = LocalDateTime.now(),
    zone: ZoneId = ZoneId.systemDefault(),
    /** Il calendario unico: le cose fatte oggi stanno sotto OGGI (in [dueDays]), qui solo i giorni prima. */
    withToday: Boolean = false,
): List<DueDay> {
    val today = now.toLocalDate()
    val nowMs = now.atZone(zone).toInstant().toEpochMilli()
    fun startOf(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
    fun dayOf(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    val rows = mutableListOf<DueRow>()
    // I promemoria con data spuntati vanno nel giorno in cui li hai fatti (o della scadenza, per i vecchi).
    // Nel calendario unico anche quelli senza data: fatti nel giorno in cui li hai spuntati (Antonio).
    tasks.filter { it.done && (it.dueAt != null || withToday) }.forEach { t ->
        val at = t.doneAt ?: t.dueAt ?: t.createdAt
        if (at <= nowMs) rows += DueRow("task-${t.id}", dayOf(at), at, task = t)
    }
    // Un promemoria o una data che non si ripete, passato: resta nel suo giorno come un evento, non diventa "scaduto".
    tasks.filter { !it.done && it.repeat == null && it.dueAt != null && !it.tickable }.forEach { t ->
        val day = t.day(zone) ?: return@forEach
        if (day.isBefore(today)) rows += DueRow("task-${t.id}", day, if (t.allDay) startOf(day) else t.dueAt!!, task = t)
    }
    parcels.forEach { p -> p.deliveredOn?.let { rows += DueRow("parcel-${p.id}", it, startOf(it), parcel = p) } }
    // Un evento lungo già iniziato ha la sua voce d'inizio nel giorno in cui è iniziato, anche se non è finito.
    events.filter { it.end > nowMs && it.isLong() && it.begin <= nowMs }.distinctBy { it.eventId to it.begin }.forEach { e ->
        rows += DueRow("event-${e.eventId}-${e.begin}", dayOf(e.begin), e.begin, event = e)
    }
    events.filter { it.end <= nowMs }.distinctBy { it.eventId to it.begin }.forEach { e ->
        rows += DueRow("event-${e.eventId}-${e.begin}", dayOf(e.begin), if (e.allDay) startOf(dayOf(e.begin)) else e.begin, event = e)
        // Anche nel passato la fine di un evento lungo sta nel suo giorno.
        if (e.isLong() && e.lastDay(zone).isAfter(dayOf(e.begin)))
            rows += DueRow("event-${e.eventId}-${e.begin}-end", e.lastDay(zone), if (e.allDay) startOf(e.lastDay(zone)) else e.end, event = e, endOf = true)
    }
    return rows.filter { if (withToday) it.day!!.isBefore(today) else !it.day!!.isAfter(today) }
        .groupBy { it.day!! }.toSortedMap()
        .map { (day, r) -> DueDay(day, false, r.sortedBy { it.at }, past = true) }
}

/** Quanti giorni di calendario si guardano per gli eventi: più di un anno, così c'è anche l'anno dopo (Antonio). */
internal const val EVENT_DAYS = com.platinum20.dashboard.today.Upcoming.DAYS

internal fun dueDays(
    tasks: List<TaskItem>,
    parcels: List<Parcel>,
    events: List<CalendarEvent>,
    now: LocalDateTime = LocalDateTime.now(),
    zone: ZoneId = ZoneId.systemDefault(),
    simRenewal: LocalDate? = null,
    /**
     * Il calendario unico (Antonio): Oggi c'è sempre, in cima, con le cose in ritardo,
     * i promemoria e le note senza data (sono "sempre a oggi" e a mezzanotte passano a domani da sole).
     */
    withToday: Boolean = false,
    notes: List<com.platinum20.dashboard.notes.Note> = emptyList(),
    /** La riga «Fine» degli eventi lunghi (calendario e card in Home; i widget no). */
    endRows: Boolean = false,
): List<DueDay> {
    val today = now.toLocalDate()
    val nowMs = now.atZone(zone).toInstant().toEpochMilli()
    fun startOf(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
    fun dayOf(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

    val late = mutableListOf<DueRow>()
    val dated = mutableListOf<DueRow>()
    val undated = mutableListOf<DueRow>()
    tasks.filter { !it.done && it.dueAt != null && !it.tickable }.forEach { t ->
        // Come un evento: la prossima volta; di un giorno passato e non ripetuto sta nel passato, mai fra gli scaduti.
        val next = t.nextAt(today, zone) ?: return@forEach
        val day = next.toLocalDate()
        if (day.isBefore(today)) return@forEach
        dated += DueRow("task-${t.id}", day, if (t.allDay) startOf(day) else next.atZone(zone).toInstant().toEpochMilli(), task = t)
    }
    parcels.filter { !it.delivered }.forEach { p ->
        val day = p.expected
        when {
            day == null -> undated += DueRow("parcel-${p.id}", null, Long.MAX_VALUE, parcel = p)
            day.isBefore(today) -> late += DueRow("parcel-${p.id}", day, startOf(day), parcel = p)
            else -> dated += DueRow("parcel-${p.id}", day, startOf(day), parcel = p)
        }
    }
    // Nel calendario unico anche gli eventi di oggi già finiti stanno sotto OGGI: [pastDays] tiene solo i giorni
    // prima, e senza questo il turno fatto oggi spariva (Antonio).
    events.filter { it.end > nowMs || (withToday && dayOf(it.begin) == today) }.distinctBy { it.eventId to it.begin }.forEach { e ->
        // Un evento lungo ha solo due voci, inizio e fine (Antonio, 2026-12-01): l'inizio nel suo giorno, la fine nel
        // suo; nei giorni in mezzo non compare. Se è già iniziato, l'inizio sta nel passato ([pastDays]).
        if (endRows && e.isLong()) {
            // Anche le giornate intere di più giorni (la vacanza): Inizio e Fine come gli altri (revisione 2026-12-01).
            if (!dayOf(e.begin).isBefore(today)) dated += DueRow("event-${e.eventId}-${e.begin}", dayOf(e.begin), if (e.allDay) startOf(dayOf(e.begin)) else e.begin, event = e)
            dated += DueRow("event-${e.eventId}-${e.begin}-end", e.lastDay(zone), if (e.allDay) startOf(e.lastDay(zone)) else e.end, event = e, endOf = true)
            return@forEach
        }
        // Un evento iniziato ieri e ancora in corso conta oggi.
        val day = maxOf(dayOf(e.begin), today)
        dated += DueRow("event-${e.eventId}-${e.begin}", day, if (e.allDay) startOf(day) else maxOf(e.begin, startOf(day)), event = e)
    }
    // Finito oggi ma iniziato un altro giorno: l'inizio sta nel passato, la «Fine» sotto OGGI.
    if (endRows) events.filter { it.isLong() && it.end <= nowMs && dayOf(it.end) == today && dayOf(it.begin).isBefore(today) }
        .distinctBy { it.eventId to it.begin }
        .forEach { e -> dated += DueRow("event-${e.eventId}-${e.begin}-end", today, e.end, event = e, endOf = true) }
    simRenewal?.takeIf { !it.isBefore(today) }?.let { dated += DueRow("sim-renewal", it, startOf(it), simRenewal = true) }
    if (withToday) {
        val todayRows = buildList {
            add(DueRow("today", today, Long.MIN_VALUE, today = true))
            // Cose in ritardo, eventi, turni e treni di oggi tutti insieme in ordine d'orario (Antonio, 1.400).
            addAll((late.sortedBy { it.at }.map { it.copy(day = today, overdueFrom = it.day) } +
                dated.filter { it.day == today }).sortedBy { it.at })
            // Le cose da fare, con la data per prime dalla più vicina (in Da fare, non sulla linea: [isLoose]).
            tasks.filter { !it.done && it.tickable }.sortedWith(compareBy<TaskItem>({ it.dueAt == null }, { it.dueAt ?: 0L }, { it.createdAt }))
                .forEach { t -> add(DueRow("task-${t.id}", today, Long.MAX_VALUE, task = t)) }
            undated.forEach { add(it.copy(day = today)) }
            // Le cose spuntate oggi restano in Oggi, segnate fatte (Antonio).
            tasks.filter { t -> t.done && dayOf(t.doneAt ?: t.dueAt ?: t.createdAt) == today }.sortedBy { it.doneAt ?: 0L }
                .forEach { t -> add(DueRow("task-${t.id}", today, t.doneAt ?: nowMs, task = t)) }
            // Le note fissate per prime, poi dalla più nuova. Video, brani e articoli salvati non ci sono come note:
            // [looseItems] li mette in "Senza scadenza" con la loro anteprima (2026-11-12).
            notes.filterNot(com.platinum20.dashboard.capture.SavedLinks::livesElsewhere).filter { it.archivedAt == null }.sortedWith(compareByDescending<com.platinum20.dashboard.notes.Note> { it.pinned }.thenByDescending { it.createdAt })
                .forEach { n -> add(DueRow("note-${n.id}", today, Long.MAX_VALUE, note = n)) }
        }
        return buildList {
            add(DueDay(today, false, todayRows))
            dated.filter { it.day != today }.groupBy { it.day!! }.toSortedMap().forEach { (day, rows) -> add(DueDay(day, false, rows.sortedBy { it.at })) }
        }
    }
    return buildList {
        if (late.isNotEmpty()) add(DueDay(null, true, late.sortedBy { it.at }))
        dated.groupBy { it.day!! }.toSortedMap().forEach { (day, rows) -> add(DueDay(day, false, rows.sortedBy { it.at })) }
        if (undated.isNotEmpty()) add(DueDay(null, false, undated))
    }
}

private val longDay = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)
private val longDayYear = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN)

/** Il titolo di un giorno: "Scaduti", "Oggi", "Domani", "Mercoledì 28 ottobre" (con l'anno se non è questo). */
internal fun DueDay.label(today: LocalDate = LocalDate.now()): String = when {
    late -> "Scaduti"
    day == null -> "Senza data"
    day == today -> "Oggi"
    day == today.plusDays(1) -> "Domani"
    else -> day.format(if (day.year == today.year) longDay else longDayYear).replaceFirstChar { it.uppercase() }
}

/** Corto, per la linea dei giorni e per le righe dell'anteprima: "Mer 28", "Mar 9 mar" se è più in là di un mese. */
internal fun DueDay.shortLabel(today: LocalDate = LocalDate.now()): String {
    val d = day
    return when {
        late -> "Scaduti"
        d == null -> "Senza data"
        d == today -> "Oggi"
        d == today.plusDays(1) -> "Domani"
        else -> d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ITALIAN).replaceFirstChar { it.uppercase() } + " ${d.dayOfMonth}" +
            if (d.isAfter(today.plusDays(27))) " " + d.month.getDisplayName(TextStyle.SHORT, Locale.ITALIAN) else ""
    }
}

/** Il numero grande a destra e la parola piccola sotto: "Oggi", "Domani", "5 giorni", "Scaduto". */
internal fun dueBadge(day: LocalDate?, today: LocalDate = LocalDate.now(), late: Boolean = false): Pair<String, String?> {
    if (late) return "Scaduto" to null
    if (day == null) return "?" to null
    return when (val days = ChronoUnit.DAYS.between(today, day)) {
        0L -> "Oggi" to null
        1L -> "Domani" to null
        else -> "$days" to "giorni"
    }
}

@Composable
internal fun DueBadge(big: String, small: String?, error: Boolean = false, muted: Boolean = false, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.End, modifier = modifier) {
        Text(
            big,
            style = if (big.length > 3) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
            color = when {
                error -> MaterialTheme.colorScheme.error
                muted -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
        if (small != null) {
            Text(small, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private val clock = DateTimeFormatter.ofPattern("HH:mm")

/** Un evento del calendario fra le cose con scadenza: si tocca per la sua scheda. */
@Composable
internal fun EventCard(event: CalendarEvent, day: LocalDate?, onClick: () -> Unit) {
    val zone = ZoneId.systemDefault()
    val from = Instant.ofEpochMilli(event.begin).atZone(zone)
    val to = Instant.ofEpochMilli(event.end).atZone(zone)
    val (big, small) = dueBadge(day)
    CanvasCard(onClick = onClick, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().bouncyPress()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(event.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(
                        "Evento",
                        if (event.allDay) "tutto il giorno" else "${from.format(clock)}–${to.format(clock)}",
                        event.location.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DueBadge(big, small)
        }
    }
}

/** In cima a Prossimi giorni finché il calendario non è consentito: gli impegni stanno qui insieme al resto. */
@Composable
internal fun CalendarInvite(onAllow: () -> Unit, onLater: () -> Unit) {
    CanvasCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp)) {
            Text("Anche gli impegni del calendario", style = MaterialTheme.typography.titleMedium)
            Text(
                "Li metto qui, nel loro giorno, insieme al resto",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                CanvasButton("Non ora", onLater)
                CanvasButton("Consenti", onAllow, primary = true)
            }
        }
    }
}

/** "A", "A e B", "A, B e C". */
internal fun andList(names: List<String>): String =
    if (names.size <= 1) names.joinToString() else names.dropLast(1).joinToString(", ") + " e " + names.last()

/**
 * Le righe del viaggio nella pagina del treno, senza la linea partenza/arrivo (Antonio, A, 2026-12-01):
 * da dove a dove (col giorno se arriva un altro giorno e il cambio), poi il biglietto. Ore, durata e
 * orari programmati stanno nel blocco colorato; il ritardo nella riga dell'ultimo rilevamento.
 */
internal fun trainPageRows(stops: TripStops, trip: com.platinum20.dashboard.calendar.Trip, platform: String? = null): List<String> = listOfNotNull(
    (if (trip.from == null) "Per ${stops.to}" else "${stops.from} → ${stops.to}") + trip.via.takeIf { it.isNotEmpty() }?.let { " · cambio a " + andList(it) }.orEmpty(),
    // Il biglietto su una riga ("Intercity 605 · Carrozza 7 · Posto 16A"), il binario o terminal e gate su una sua:
    // tutto insieme andava a capo (Antonio, 1.670).
    // Un regionale senza carrozza e posto: lo dice, così non si cerca un posto che non c'è (idea 62).
    com.platinum20.dashboard.calendar.Trips.ticketLine(trip.copy(terminal = null, gate = null))
        ?.let { if (DetailMarks.unreserved(trip)) "$it · senza posto" else it },
    listOfNotNull(platform?.let { "Binario $it" }, trip.terminal?.let { "Terminal $it" }, trip.gate?.let { "Gate $it" })
        .joinToString(" · ").ifEmpty { null },
)

/**
 * Un evento con inizio e fine sulla linea del tempo, come i treni (Antonio): in alto l'ora d'inizio e il nome
 * (per un treno la stazione di partenza), in basso l'ora di fine (per un treno l'arrivo), in mezzo quanto dura
 * con il treno o il luogo. Se finisce un altro giorno (notte), accanto alla fine c'è quel giorno.
 * [labels] = sulla pagina dell'evento, dove il nome c'è già: "Inizio" e "Fine" al posto del nome.
 * Null per gli eventi di tutto il giorno o senza durata: quelli restano una riga semplice.
 */
internal fun tripStops(
    event: CalendarEvent,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
    labels: Boolean = false,
    /** Il treno adesso (viaggio vivo, 1.467): ritardo e binario accanto alla durata; l'ultima lettura resta anche senza rete. */
    live: com.platinum20.dashboard.trips.TrainStatus? = event.trip?.let { com.platinum20.dashboard.trips.TrainLive.known(event.eventId) },
    /** Adesso, per dire quanto è vecchia la lettura del ritardo. */
    now: Long = System.currentTimeMillis(),
    /** Il treno del ritorno, sull'andata: "↩ ritorno dom 7" (idea 9, [returnTrips]). */
    back: String? = null,
): TripStops? {
    if (event.allDay || event.end <= event.begin) return null
    val trip = event.trip
    val hour = DateTimeFormatter.ofPattern("HH:mm")
    val from = Instant.ofEpochMilli(event.begin).atZone(zone)
    val to = Instant.ofEpochMilli(event.end).atZone(zone)
    val endDay = to.toLocalDate().takeIf { it != from.toLocalDate() }
        ?.let { com.platinum20.dashboard.today.Upcoming.dayLabel(it, today) }
    val duration = com.platinum20.dashboard.calendar.Trips.duration(event.begin, event.end)
    if (trip != null) {
        // Il ritardo sposta partenza e arrivo (2026-11-20): gli orari veri in arancio, i programmati barrati accanto.
        // Solo con un dato fresco; la durata resta quella del biglietto. Il giorno accanto segue l'orario spostato.
        val shift = com.platinum20.dashboard.trips.TrainLive.shiftMs(live)
        val leave = Instant.ofEpochMilli(event.begin + shift).atZone(zone)
        val arrive = Instant.ofEpochMilli(event.end + shift).atZone(zone)
        val leaveDay = leave.toLocalDate().takeIf { it != from.toLocalDate() }
            ?.let { com.platinum20.dashboard.today.Upcoming.dayLabel(it, today) }
        val arriveDay = arrive.toLocalDate().takeIf { it != from.toLocalDate() }
            ?.let { com.platinum20.dashboard.today.Upcoming.dayLabel(it, today) }
        val delayText = live?.takeIf { shift > 0 }?.let(com.platinum20.dashboard.trips.TrainLive::delayText)
        return TripStops(
        departAt = leave.format(hour),
        // Nel calendario da dove parte in alto e dove arriva in fondo: "Treno da Taranto" … "Arrivo a Pescara"
        // (Antonio, 1.475; il titolo resta "Treno per …" altrove). Sulla pagina del viaggio le due stazioni.
        from = (if (labels) trip.from ?: "Partenza" else trip.from?.let { "${trip.mode.noun} da $it" } ?: RowText.event(event)) +
            leaveDay?.let { " · $it" }.orEmpty(),
        arriveAt = arrive.format(hour),
        to = (if (labels) trip.to else "Arrivo a ${trip.to}") + arriveDay?.let { " · $it" }.orEmpty(),
        // In mezzo la durata, sotto treno, carrozza e posto (Antonio, 1.438).
        // Il binario sta sotto, a sinistra del treno (Antonio, 2026-11-21): qui solo il ritardo.
        // Il cambio, se il viaggio ha delle tratte (Antonio, 2026-11-30): "9 h 44 min · cambio a Bari Centrale".
        // Il ritardo subito dopo la durata, così non si taglia mai (arancio = attenzione); poi diretto o cambio e il
        // ritorno (idee 8, 9, 61). «in orario» solo prima di arrivare: a viaggio finito non dice più niente.
        middle = listOfNotNull(duration,
            live?.takeIf { !(it.delay == 0 && !it.cancelled && now >= event.end) }?.let(com.platinum20.dashboard.trips.TrainLive::delayText)
                ?.let { if (it == "In orario") "in orario" else it },
            // Una lettura vecchia lo dice (regola 4): gli orari restano quelli col ritardo, ma sai da quando.
            live?.takeIf { !com.platinum20.dashboard.trips.TrainLive.isFresh(it, now) }
                ?.let { "letto " + com.platinum20.dashboard.trips.TrainLive.ago(now - it.readAt) },
            changesLine(trip),
            back,
        ).joinToString(" · "),
        plannedDepart = from.format(hour).takeIf { shift > 0 },
        plannedArrive = to.format(hour).takeIf { shift > 0 },
        late = delayText,
        // Sotto treno, carrozza e posto.
        // La sigla del treno al posto del nome lungo: "IC 605 · Carrozza 7" (idea 60).
        below = com.platinum20.dashboard.calendar.Trips.ticketLine(
            if (trip.mode == com.platinum20.dashboard.calendar.TripMode.TRAIN) trip.copy(train = trip.train?.let(com.platinum20.dashboard.calendar.Trips::sigla)) else trip,
            live?.takeIf { !it.cancelled }?.platform,
        )?.ifEmpty { null },
        // Il pallino "sei qui" segue il treno vero.
        begin = event.begin + shift,
        end = event.end + shift,
        )
    }
    return run {
    // Il nome accanto all'ora d'inizio, come "Treno per …" e "Turno su A, B e C": niente riga in più (Antonio, 1.401).
    val creators = if (event.eventId < -1 && !labels) com.platinum20.dashboard.shifts.ShiftParse.creators(event.title) else emptyList()
    TripStops(
        departAt = from.format(hour),
        from = if (labels) "Inizio" else RowText.event(event),
        arriveAt = to.format(hour),
        to = listOfNotNull("Fine".takeIf { labels }, endDay).joinToString(" · "),
        // Il luogo sta già nella sua riga sulla pagina dell'evento.
        // Per un turno: durata, icona e "Da solo"/"In doppio con …"; sotto, su una riga sua, il venduto (Antonio).
        // Gli altri eventi su due righe (Antonio, 2026-12-02): sopra il tempo, stato › durata › si ripete › avviso;
        // sotto le informazioni, luogo o online › con chi › anniversario. Annullato in arancio ([TripStops.late]).
        middle = if (creators.isNotEmpty()) duration
        else if (labels) duration
        else listOfNotNull(eventState(event), duration,
            event.facts(zone).repeat, com.platinum20.dashboard.calendar.EventFacts.alertLine(event.alertMinutes).takeIf { !event.cancelled },
        ).joinToString(" · "),
        late = "Annullato".takeIf { event.cancelled && !labels },
        struck = event.cancelled && !labels,
        people = event.people.takeIf { creators.isNotEmpty() },
        extra = if (creators.isNotEmpty()) com.platinum20.dashboard.shifts.ShiftParse.company(event.mates.map(com.platinum20.dashboard.shifts.ShiftParse::firstName)) else "",
        below = if (creators.isNotEmpty()) event.location.trim().takeIf { it.isNotEmpty() }
        else if (labels) null
        else listOfNotNull(placeLine(event), com.platinum20.dashboard.calendar.EventFacts.withLine(event.guests), event.facts(zone).anniversary)
            .joinToString(" · ").ifEmpty { null },
        begin = event.begin,
        end = event.end,
    )
    }
}

/** "diretto" (un treno solo, che conosciamo) o "1 cambio a Foggia" (idea 8); null se non si sa. */
internal fun changesLine(trip: com.platinum20.dashboard.calendar.Trip): String? = when {
    trip.via.size == 1 -> "1 cambio a ${trip.via[0]}"
    trip.via.size > 1 -> "${trip.via.size} cambi a " + andList(trip.via)
    trip.mode == com.platinum20.dashboard.calendar.TripMode.TRAIN && trip.train != null -> "diretto"
    else -> null
}

/** Lo stato di un evento, prima di tutto il resto: «Annullato» o «da confermare» (idee 1 e 2). */
internal fun eventState(e: CalendarEvent): String? = when {
    e.cancelled -> "Annullato"
    e.tentative -> "da confermare"
    else -> null
}

/** Il luogo, o «online» se è una videochiamata e il luogo è solo il link (idea 3). */
internal fun placeLine(e: CalendarEvent): String? {
    val place = e.location.trim()
    if (com.platinum20.dashboard.calendar.EventFacts.isOnline(place, e.description) &&
        com.platinum20.dashboard.calendar.EventFacts.placeIsLink(place)) return "online"
    return place.takeIf { it.isNotEmpty() && !it.startsWith("http", ignoreCase = true) }
}

/** Si ripete e anniversario di un evento: l'anniversario prende il posto di «ogni anno». */
internal data class EventRepeat(val repeat: String?, val anniversary: String?)

internal fun CalendarEvent.facts(zone: ZoneId): EventRepeat = EventRepeat(
    repeat = com.platinum20.dashboard.calendar.EventFacts.repeatLine(rrule, begin, allDay, zone),
    anniversary = com.platinum20.dashboard.calendar.EventFacts.anniversary(title, rrule, firstBegin, begin, allDay, zone),
)

/** La riga sotto un evento di tutto il giorno: stato, anniversario, con chi, si ripete; null se non c'è niente. */
internal fun allDayLine(e: CalendarEvent, zone: ZoneId): String? = listOfNotNull(
    eventState(e), e.facts(zone).anniversary, placeLine(e), com.platinum20.dashboard.calendar.EventFacts.withLine(e.guests), e.facts(zone).repeat,
).joinToString(" · ").ifEmpty { null }

/**
 * Prossimi giorni come linea del tempo, uguale alla card di Oggi ma con tutto: una riga per cosa, il giorno
 * sulla prima riga di ogni giorno. Fra due giorni lontani nessuno spazio in più: la lista resta compatta (Antonio, 1.401).
 */
internal fun timelineEntries(
    groups: List<DueDay>,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
    /**
     * Il calendario unico: ogni mese ha il suo segno, anche il primo e quello di oggi (Antonio).
     */
    months: Boolean = false,
    /** Tutte le note: gli appunti di un evento danno la riga "📝 …" sotto il nome ([AttachedNotes]). */
    notes: List<com.platinum20.dashboard.notes.Note> = emptyList(),
    /** I colori scelti dal pallino delle pagine (Da fare, pacchi, turni, viaggi): chiave di [com.platinum20.dashboard.notes.ItemColors] → colore. */
    colors: Map<String, Int> = com.platinum20.dashboard.notes.ItemColors.colors.value,
    /**
     * I segni della pagina Agenda (non della card in Home, che mostra solo oggi e domani): la settimana nuova,
     * le ore libere fra due impegni e «libero» nelle settimane di turni.
     */
    marks: Boolean = false,
    nowMs: Long = System.currentTimeMillis(),
): List<Pair<TimelineEntry, DueRow>> {
    // Nella pagina Agenda ci sono tutti i giorni e il tempo si vede negli spazi ([AgendaScale], proposta C).
    @Suppress("NAME_SHADOWING")
    val groups = if (marks) AgendaScale.withEmptyDays(groups, today) else groups
    val gaps = if (marks) AgendaScale.gaps(groups, today, zone) else emptyMap()
    val attached = notes.filter { it.about != null }
    val allEvents = groups.flatMap { g -> g.rows.mapNotNull { it.event } }
    val returns = AgendaMarks.returnTrips(allEvents, today, zone)
    // Due cose insieme lo stesso giorno: il pallino rosso (idea R2-10). Solo righe con un orario, mai le «Fine».
    val clashes = groups.filter { !it.past && !it.late && it.day != null }.flatMap { g ->
        AgendaMarks.overlaps(g.rows.filter { r -> r.event?.let(AgendaMarks::counts) == true && !r.endOf }
            .map { Triple(it.key, it.event!!.begin, it.event.end) }, nowMs)
    }.toSet()
    val freeDays = if (!marks) emptySet() else AgendaMarks.freeDays(
        groups.filter { !it.past && !it.late && it.day != null && it.rows.any { r -> !r.today } }
            .associate { g -> g.day!! to g.rows.any { r -> r.event?.let { it.eventId < -1 && !it.cancelled } == true } },
        today,
    )
    var weekPrevious: LocalDate? = null
    val hour = DateTimeFormatter.ofPattern("HH:mm")
    fun Long.time() = Instant.ofEpochMilli(this).atZone(zone).format(hour)
    // Il mese si confronta con la riga prima; da adesso in poi con oggi, così sotto "OGGI" non si ripete il mese.
    var monthPrevious: LocalDate? = null
    var shown: java.time.YearMonth? = null
    var reachedNow = false
    var rowsBefore = 0
    return joinLongSpans(groups.flatMap { g ->
        val dayAfterDay = rowsBefore > 0
        rowsBefore += g.rows.size
        val day = g.day
        if (!reachedNow && !g.past && !g.late && day != null) {
            reachedNow = true
            // Nel calendario unico il mese di oggi ha il suo segno: non si salta.
            if (!months) monthPrevious = today
        }
        val month = when {
            g.late || day == null -> null
            months && monthPrevious == null -> com.platinum20.dashboard.today.Upcoming.monthLabel(day!!, today)
            else -> com.platinum20.dashboard.today.Upcoming.monthBreak(monthPrevious, day!!, today)
        }
        // Niente più "PIÙ AVANTI" (Antonio, 1.389): dopo oggi ogni giorno ha già la sua riga ("——— Domani ●").
        val later = false
        if (day != null && !g.late) {
            monthPrevious = day
            // Da qui in giù il mese si legge già: nel segno appena messo, o sotto "OGGI" il mese di oggi.
            if (month != null) shown = java.time.YearMonth.from(day)
            else if (!g.past && shown == null) shown = java.time.YearMonth.from(today)
        }
        val label = when {
            g.late -> "Scaduti"
            day == null -> "Senza data"
            else -> com.platinum20.dashboard.today.Upcoming.dayLabel(day, today, shown)
        }
        // La settimana nuova: non su OGGI né dove c'è il mese, che dicono già dove sei.
        val week = if (marks && day != null && !g.late && month == null && day != today) AgendaMarks.weekLabel(day, weekPrevious) else null
        if (day != null && !g.late) weekPrevious = day
        g.rows.mapIndexed { i, r ->
            val (kind, text) = when {
                r.today -> com.platinum20.dashboard.today.BriefKind.FREE to "Oggi"
                r.note != null -> com.platinum20.dashboard.today.BriefKind.FREE to r.note.title.ifEmpty { if (r.note.photo.isNotEmpty()) "Foto" else "Nota" }
                // In ritardo da un altro giorno: quel giorno al posto dell'ora ("Ieri  bolletta").
                r.task != null && r.overdueFrom != null && r.overdueFrom != today -> com.platinum20.dashboard.today.BriefKind.TASK to
                    (com.platinum20.dashboard.today.Upcoming.dayLabel(r.overdueFrom, today) + "  " + r.task.text)
                // Tutto il giorno (compleanni, scadenze): niente ora.
                // Gli anni che compie stanno nella riga sotto ([TimelineEntry.detail]), con quanto manca.
                r.task != null && r.task.allDay -> com.platinum20.dashboard.today.BriefKind.DATE to RowText.date(r.task)
                // L'ora va sulla riga sotto il nome (Antonio): vedi [TimelineEntry.time].
                r.task != null -> com.platinum20.dashboard.today.BriefKind.TASK to r.task.text
                r.event != null -> com.platinum20.dashboard.today.BriefKind.EVENT to RowText.event(r.event)
                // Pacchi e rinnovo SIM sono eventi del giorno (Antonio): stessa riga e stesso filtro degli eventi.
                // Un reso torna indietro: «↩ Reso …» al posto di «Pacco …» (idea 63).
                r.parcel != null -> com.platinum20.dashboard.today.BriefKind.EVENT to
                    ((if (r.parcel.returning) "↩︎ Reso " else "Pacco ") + r.parcel.title.removePrefix("Pacco ").ifBlank { r.parcel.title })
                r.simRenewal -> com.platinum20.dashboard.today.BriefKind.EVENT to com.platinum20.dashboard.today.Upcoming.SIM_RENEWAL
                else -> com.platinum20.dashboard.today.BriefKind.FREE to ""
            }
            val memo = r.event?.takeIf { attached.isNotEmpty() }?.let { e ->
                com.platinum20.dashboard.notes.AttachedNotes.forEvent(attached, e.eventId, e.begin, zone)
                    ?.let { com.platinum20.dashboard.notes.AttachedNotes.line(com.platinum20.dashboard.notes.AttachedNotes.body(it)) }
            }
            // Un evento lungo è due righe semplici, inizio e «Fine»: la barra fino al giorno dopo confondeva (Antonio).
            val long = r.event?.takeIf { it.isLong() }
            val stops = r.event?.takeIf { long == null }?.let { e ->
                tripStops(e, today, zone, now = nowMs, back = returns[e.eventId to e.begin]?.takeIf { e.end > nowMs })
                    ?.let { st -> if (r.key in clashes) st.copy(clash = true) else st }
                    // Anche la durata in scala: fra inizio e fine lo spazio del tempo che dura.
                    ?.let { st -> if (marks && !g.past) st.copy(scaledMid = AgendaScale.dp((e.end - e.begin) / 60_000L)) else st }
            }
            // Finito oggi: l'evento è passato, il promemoria con l'ora è fatto. Resta sotto OGGI, ma tenue (idea R2-2).
            val finished = !g.past && day == today && !r.today && when {
                r.event != null -> r.event.end <= nowMs && (!r.event.isLong() || r.endOf)
                r.task != null -> r.task.done
                r.parcel != null -> r.parcel.delivered
                else -> false
            }
            // Le ore libere dall'impegno prima, se la riga prima è un impegno con l'orario dello stesso giorno (idea 7).
            val previous = g.rows.getOrNull(i - 1)?.event?.takeIf { i > 0 && AgendaMarks.counts(it) && !g.rows[i - 1].endOf }
            val freeBefore = if (!marks || g.past || previous == null || r.endOf) null else r.event?.takeIf(AgendaMarks::counts)?.let { e ->
                val ended = g.rows.take(i).mapNotNull { it.event?.takeIf(AgendaMarks::counts) }.maxOf { it.end }
                // Da adesso, se il primo è già finito: il tempo che resta davvero.
                val minutes = (e.begin - maxOf(ended, nowMs)) / 60_000L
                AgendaMarks.freeLabel(minutes).takeIf { minutes >= AgendaMarks.FREE_MIN && e.begin > nowMs }
            }
            val parcel = r.parcel?.let { parcelStatus(it, g.past, today) }
            val longLine = long?.let { if (r.endOf) "Fine" else longEventLine(it) }
            TimelineEntry(
                key = r.key,
                kind = kind,
                text = text,
                dayLabel = if (i == 0) label else null,
                dayNumber = if (i == 0 && !g.late) day?.dayOfMonth else null,
                color = r.event?.color ?: 0,
                custom = itemColorKey(r)?.let { colors[it] } ?: 0,
                late = g.late || r.overdueFrom != null,
                done = r.task?.done == true,
                past = g.past,
                // Il pallino colorato per tipo sulla linea (Antonio, 2026-11-11).
                dot = when {
                    r.simRenewal -> RowDot.SIM
                    r.parcel != null -> RowDot.PARCEL
                    r.note != null -> RowDot.NOTE
                    r.event?.trip != null -> RowDot.TRAIN
                    else -> null
                },
                trailing = r.note?.let { NoteText.badge(it.text) },
                month = if (i == 0) month else null,
                todayHeader = r.today,
                later = i == 0 && later,
                divider = i == 0 && dayAfterDay && !r.today,
                time = when {
                    r.task != null && r.overdueFrom == null && !r.task.allDay -> r.task.dueAt?.takeIf { !g.late }?.time()
                    r.event != null && r.endOf -> r.event.end.takeIf { !r.event.allDay }?.time()
                    r.event != null && !r.event.allDay -> r.event.begin.time()
                    else -> null
                },
                trip = if (memo != null) stops?.copy(memo = memo) else stops,
                span = long?.let { if (r.endOf) LongSpan.END else LongSpan.START },
                detail = r.task?.takeIf { it.allDay && !g.past && day != null }
                    ?.let { com.platinum20.dashboard.notes.WhenText.dateLine(it.yearsAtNext(today, zone), day!!, today) }
                    ?: longLine
                    ?: r.event?.takeIf { it.allDay }?.let { allDayLine(it, zone) }
                    ?: parcel?.line
                    ?: r.note?.let(::photoLine)
                    ?: memo?.takeIf { stops == null },
                // Nel calendario restano solo le foto (1.482): i video e gli articoli salvati stanno in Media e in News.
                image = r.note?.photo?.takeIf { it.isNotEmpty() },
                detailUrgent = parcel?.urgent == true || (r.event?.allDay == true && r.event.cancelled),
                finished = finished,
                struck = r.event?.cancelled == true,
                week = if (i == 0) week else null,
                dayNote = if (i == 0 && day != null && (r.emptyDay || day in freeDays)) "libero" else null,
                emptyDay = r.emptyDay,
                gapAboveDay = gaps[r.key]?.aboveDay ?: 0f,
                gapBefore = gaps[r.key]?.before ?: 0f,
                gapDashed = gaps[r.key]?.dashed == true,
                freeBefore = freeBefore,
            ) to r
        }
    })
}

/**
 * Inizio e Fine una subito dopo l'altra, senza niente in mezzo sulla linea (Antonio, 2026-12-01): la linea va
 * dritta dall'una all'altra invece di spezzarsi col tratteggio. I giorni vuoti non contano, non hanno righe.
 */
internal fun joinLongSpans(rows: List<Pair<TimelineEntry, DueRow>>): List<Pair<TimelineEntry, DueRow>> =
    rows.mapIndexed { i, (e, r) ->
        val next = rows.getOrNull(i + 1)?.second
        val prev = rows.getOrNull(i - 1)?.second
        when {
            e.span == LongSpan.START && next?.endOf == true && next.key == r.key + "-end" -> e.copy(span = LongSpan.START_JOINED) to r
            e.span == LongSpan.END && prev != null && !prev.endOf && r.key == prev.key + "-end" -> e.copy(span = LongSpan.END_JOINED) to r
            else -> e to r
        }
    }


/**
 * Dopo un taglio (la card in Home mostra solo oggi e domani) o una riga in più in mezzo (le abitudini): una
 * linea unita senza più l'altra metà accanto torna lineetta e tratteggio.
 */
internal fun List<TimelineEntry>.keepJoinsWhole(): List<TimelineEntry> = mapIndexed { i, e ->
    when {
        e.span == LongSpan.START_JOINED && getOrNull(i + 1)?.span != LongSpan.END_JOINED -> e.copy(span = LongSpan.START)
        e.span == LongSpan.END_JOINED && getOrNull(i - 1)?.span != LongSpan.START_JOINED -> e.copy(span = LongSpan.END)
        else -> e
    }
}

/** La riga sotto l'inizio di un evento lungo: "Inizio · 7 d 1 h" (la fine ha la sua voce, con "Fine"). */
/**
 * La riga sotto un pacco (revisione Agenda 2026-12-01): il nome è «Pacco Amazon», lo stato sta qui.
 * Consegnato nel passato, in ritardo (in arancio) se doveva arrivare un giorno prima, senza data se non si sa.
 * Il pacco atteso oggi non ha riga: sta già sotto OGGI.
 */
internal fun parcelLine(p: com.platinum20.dashboard.notes.Parcel, past: Boolean, today: LocalDate): String? = parcelStatus(p, past, today).line

/** La riga sotto un pacco e se va in arancio (attenzione). */
internal data class ParcelStatus(val line: String?, val urgent: Boolean = false)

/** Senza notizie dal corriere da tanti giorni, un pacco senza data è «fermo» (idea 94). */
internal const val PARCEL_STILL_DAYS = 5L

/**
 * La riga sotto un pacco (idee R2-9, 21, 23, 63, 94): chi lo porta e com'è messo, «Amazon · in consegna oggi
 * fra le 14 e le 16», «BRT · codice …4821», «Da ritirare · Locker Via Roma» e «fermo da 5 giorni» in arancio.
 * Il corriere si scrive solo se si riconosce e non è già nel nome.
 */
internal fun parcelStatus(p: com.platinum20.dashboard.notes.Parcel, past: Boolean, today: LocalDate): ParcelStatus {
    val carrier = p.carrier.takeIf { it != com.platinum20.dashboard.notes.Carrier.OTHER }?.label
        ?.takeIf { !p.title.contains(it, ignoreCase = true) }
    val late = p.expected?.takeIf { it.isBefore(today) }?.let { java.time.temporal.ChronoUnit.DAYS.between(it, today) }
    val still = p.news?.let { java.time.temporal.ChronoUnit.DAYS.between(it, today) }?.takeIf { it >= PARCEL_STILL_DAYS && p.expected == null }
    val word = com.platinum20.dashboard.notes.ParcelWord.of(p, past, today)
    // Prima una delle cinque parole fisse (revisione congrua 45), poi il dettaglio.
    fun say(vararg rest: String?, urgent: Boolean = false) = ParcelStatus((listOf(word.label) + rest.filterNotNull().filter { it.isNotEmpty() }).joinToString(" · "), urgent)
    return when {
        past -> say()
        p.pickup != null -> say(p.pickup, urgent = true)
        late != null -> say(if (late == 1L) "in ritardo da ieri" else "in ritardo da $late giorni", urgent = true)
        still != null -> say("fermo da $still giorni", urgent = true)
        p.returning -> say(carrier, "torna al venditore")
        p.expected == today -> say(carrier, p.window)
        p.expected == null -> say(carrier, "senza data di arrivo")
        else -> say(carrier, p.window ?: if (carrier == null && p.code.length >= 4) "codice …" + p.code.takeLast(4) else null)
    }
}

internal fun longEventLine(e: CalendarEvent): String = "Inizio · " +
    if (e.allDay) ((e.end - e.begin + 12 * 3_600_000L) / 86_400_000L).let { "$it giorni" }
    else com.platinum20.dashboard.calendar.Trips.duration(e.begin, e.end)

/** Una riga della linea del tempo delle Note: un promemoria da spuntare o una nota. */
internal data class UndatedRow(val task: TaskItem? = null, val note: com.platinum20.dashboard.notes.Note? = null)

/**
 * Note come linea del tempo, nello stesso verso di Prossimi giorni (Antonio): promemoria senza data e note
 * per quando li hai scritti, le più vecchie in alto e le più nuove in fondo, vicino al +. Le note fissate
 * stanno in fondo, sotto le altre, con "Fissate" al posto del giorno. [limit] = solo le ultime (le card in Oggi).
 */
internal fun undatedEntries(
    tasks: List<TaskItem>,
    notes: List<com.platinum20.dashboard.notes.Note>,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
    /** I promemoria senza data già fatti: sulla linea nel giorno in cui li hai spuntati (Antonio). */
    done: List<TaskItem> = emptyList(),
    limit: Int? = null,
): List<Pair<TimelineEntry, UndatedRow>> {
    fun dayOf(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    val pinned = notes.filter { it.pinned }.sortedBy { it.createdAt }.let { p -> limit?.let { p.takeLast(it) } ?: p }
    val all = (tasks.map { it.createdAt to UndatedRow(task = it) } + notes.filter { !it.pinned }.map { it.createdAt to UndatedRow(note = it) } +
        done.map { (it.doneAt ?: it.createdAt) to UndatedRow(task = it) })
        .sortedBy { it.first }
    val rows = limit?.let { all.takeLast((it - pinned.size).coerceAtLeast(0)) } ?: all
    val out = mutableListOf<Pair<TimelineEntry, UndatedRow>>()
    var previous: LocalDate? = null
    var shown: java.time.YearMonth? = java.time.YearMonth.from(today)
    rows.forEach { (at, row) ->
        val day = dayOf(at)
        val first = day != previous
        // In cima il mese della prima riga, se non è quello di oggi; poi a ogni cambio di mese.
        val month = com.platinum20.dashboard.today.Upcoming.monthBreak(previous ?: today, day, today)
        if (month != null) shown = java.time.YearMonth.from(day)
        val label = if (first) com.platinum20.dashboard.today.Upcoming.dayLabel(day, today, shown) else null
        val entry = when {
            row.task != null -> TimelineEntry("task-${row.task.id}", com.platinum20.dashboard.today.BriefKind.TASK, row.task.text,
                label, month = month, done = row.task.done, dayNumber = label?.let { day.dayOfMonth })
            else -> TimelineEntry("note-${row.note!!.id}", com.platinum20.dashboard.today.BriefKind.FREE, row.note.title.ifEmpty { "Nota" },
                label,
                trailing = NoteText.badge(row.note.text), month = month, dayNumber = label?.let { day.dayOfMonth })
        }
        out += entry to row
        previous = day
    }
    pinned.forEachIndexed { i, n ->
        out += TimelineEntry("note-${n.id}", com.platinum20.dashboard.today.BriefKind.FREE, n.title, if (i == 0) "Fissate" else null, trailing = NoteText.badge(n.text)) to UndatedRow(note = n)
    }
    return out
}

/**
 * Le chiavi delle righe della linea nella lista: la stessa cosa può comparire due volte (passato e futuro),
 * e due chiavi uguali in una LazyColumn la fanno chiudere. Le ripetute prendono un numero.
 */
internal fun timelineKeys(keys: List<String>): List<String> {
    val seen = HashMap<String, Int>()
    return keys.map { k ->
        val n = (seen[k] ?: 0) + 1
        seen[k] = n
        if (n == 1) "tl-$k" else "tl-$k#$n"
    }
}

/**
 * Lo spazio vuoto in fondo perché "OGGI" possa stare in cima allo schermo. [below] = quanto c'è sotto OGGI,
 * null finché non è misurato: allora niente spazio. Prima era Int.MAX_VALUE e sottraendo il margine
 * il conto andava in overflow, un'altezza enorme che faceva chiudere la pagina all'apertura.
 */
internal fun nowRoom(viewport: Int, bottomPadding: Int, below: Int?): Int =
    if (below == null) 0 else (viewport.toLong() - bottomPadding - below).coerceIn(0, viewport.coerceAtLeast(0).toLong()).toInt()

/**
 * Dove va il segno "OGGI" in una linea che è quasi tutta passato (Note): prima della prima riga di oggi
 * o delle fissate, altrimenti in fondo ([entries] size). Sopra il passato, sotto oggi.
 */
internal fun nowIndex(entries: List<TimelineEntry>): Int =
    entries.indexOfFirst { it.dayLabel == "Oggi" || it.dayLabel == "Fissate" }.takeIf { it >= 0 } ?: entries.size

/**
 * Dove va la riga "Abitudini" nel calendario (1.357): dentro OGGI, subito prima del primo giorno dopo oggi;
 * se dopo oggi non c'è niente, in fondo. [days] = per ogni riga della linea il suo giorno e se è passata.
 */
internal fun habitsIndex(days: List<Pair<LocalDate?, Boolean>>, nowAt: Int, today: LocalDate): Int {
    if (nowAt < 0) return days.size
    for (i in (nowAt + 1) until days.size) {
        val (day, past) = days[i]
        if (!past && day != null && day.isAfter(today)) return i
    }
    return days.size
}

/**
 * Quante righe mostra la card Calendario in Home dopo quelle di oggi: tutto domani, e comunque sempre le prossime
 * [CALENDAR_CARD_NEXT] cose anche se sono più avanti (Antonio, 2026-11-22: "i prossimi 3 eventi sempre");
 * e quante altre cose restano nel mese in corso.
 * [days] = per ogni riga dopo oggi il suo giorno (null = senza data), in ordine.
 */
internal fun calendarCardCut(days: List<LocalDate?>, today: LocalDate): Pair<Int, Int> {
    val tomorrow = today.plusDays(1)
    val future = days.takeWhile { it != null && it.isAfter(today) }.size
    val shown = maxOf(days.takeWhile { it == tomorrow }.size, minOf(CALENDAR_CARD_NEXT, future))
    val month = java.time.YearMonth.from(today)
    val more = days.drop(shown).count { it != null && it.isAfter(today) && java.time.YearMonth.from(it) == month }
    return shown to more
}

/** Le cose dopo oggi che la card Calendario mostra sempre, anche con oggi e domani vuoti. */
internal const val CALENDAR_CARD_NEXT = 3

/** Il numero a destra del titolo della card Calendario: le cose da oggi a fine mese (non la riga OGGI). */
internal fun calendarMonthCount(rows: List<DueRow>, today: LocalDate): Int {
    val month = java.time.YearMonth.from(today)
    return rows.count { r -> !r.today && r.day != null && !r.day.isBefore(today) && java.time.YearMonth.from(r.day) == month }
}

/**
 * La riga sotto una nota con foto (1.482): "Foto", e se nel testo c'è altro oltre al titolo il suo inizio
 * ("Foto · scade a marzo 2028"). Una riga sola.
 */
internal fun photoLine(note: com.platinum20.dashboard.notes.Note): String? {
    if (note.photo.isEmpty()) return null
    val more = note.text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.drop(1).firstOrNull()
        ?.let(com.platinum20.dashboard.notes.NoteFormat::plain)
    // Con più foto si dice quante (1.529).
    val head = if (note.photos.size > 1) "${note.photos.size} foto" else "Foto"
    return if (more == null) head else "$head · $more"
}

/**
 * Una cosa senza scadenza (Antonio, 2026-11-12): le cose da fare, le note, le foto e i pacchi senza data. Non stanno
 * nei giorni del calendario: tutte insieme nella card "Per dopo" della Home (1.490). Video, brani e articoli salvati
 * stanno in Media e News.
 */
internal fun isLoose(row: DueRow): Boolean =
    // 1.532 (Antonio): i pacchi senza data tornano nel Calendario, sotto OGGI: un pacco atteso sta succedendo adesso.
    row.note != null || row.task?.tickable == true

/** I giorni senza le cose senza scadenza: stanno in fondo alla card della Home. OGGI resta sempre. */
internal fun List<DueDay>.withoutLoose(): List<DueDay> =
    map { g -> g.copy(rows = g.rows.filterNot(::isLoose)) }.filter { it.rows.isNotEmpty() }

/**
 * La card Agenda della Home senza OGGI quando oggi non ha niente (Antonio, 2026-11-26): parte dal primo giorno con
 * qualcosa. Se oggi c'è anche una sola cosa (fatta, in ritardo, finita) OGGI resta. La pagina intera tiene sempre OGGI.
 */
internal fun List<DueDay>.withoutEmptyToday(today: LocalDate): List<DueDay> =
    filterNot { g -> g.day == today && !g.past && !g.late && g.rows.all { it.today } }

internal enum class LooseKind { TODO, NOTE, PHOTO, PARCEL, SAVED }

/** Una riga della card "Per dopo": a sinistra la spunta o l'immagine, il nome, al massimo una riga sotto. */
internal data class LooseItem(
    val key: String,
    val kind: LooseKind,
    val title: String,
    val line: String? = null,
    /** Indirizzo dell'anteprima o percorso della foto; vuoto = l'icona del tipo. */
    val image: String = "",
    val done: Boolean = false,
    val row: DueRow? = null,
    /** Fissata in cima (Antonio, 2026-11-13): qualsiasi cosa di Per dopo, non solo le note. */
    val pinned: Boolean = false,
    /** Quando è finita nell'archivio (fatta o archiviata): divide la pagina per giorno o per mese. */
    val at: Long? = null,
    /** Un video, un brano o un podcast salvato (2026-11-21, Antonio): sta anche in Appunti, con la sua copertina. */
    val saved: com.platinum20.dashboard.capture.SavedLinks.Later? = null,
    /** Il simbolo della nota (2026-12-02): si disegna nel riquadro a sinistra, non più davanti al titolo. */
    val symbol: String? = null,
    /** Un articolo salvato dalle News (Antonio 2 dic): sta anche in Appunti, con la sua foto; si apre nel lettore. */
    val article: com.platinum20.dashboard.capture.SavedLinks.ToRead? = null,
    /** La riga sotto in arancio: una cosa da fare con data già passata ("Ieri alle 09:00"). */
    val urgent: Boolean = false,
    /** Importante (idea 10): «!» arancio davanti al nome, in cima alle cose da fare. */
    val important: Boolean = false,
    /** Un'altra cosa da fare uguale (idea 55): la bolla offre «Unisci». */
    val twin: Long? = null,
)

/**
 * Quando va fatta una cosa da fare con data, sotto il nome in Da fare (Antonio, 2026-12-01):
 * "Oggi alle 18:00", "Ieri alle 09:00", "Ven 4 alle 10:00".
 */
internal fun todoWhen(dueAt: Long, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): String {
    val at = Instant.ofEpochMilli(dueAt).atZone(zone)
    return com.platinum20.dashboard.today.Upcoming.dayLabel(at.toLocalDate(), today) + " alle " + at.format(DateTimeFormatter.ofPattern("HH:mm"))
}

/** La riga sotto una cosa da fare in Da fare: il testo e se va in arancio. */
internal data class TodoLine(val text: String?, val urgent: Boolean = false)

/** Da quanti giorni aspetta una cosa senza data perché si dica (idea R3-6). */
internal const val TODO_OLD_DAYS = 7L

/** Da quante volte rimandata si dice in arancio (idea 54). */
internal const val TODO_SNOOZES = 2

/** Due cose da fare uguali (idea 55): lo stesso testo, senza maiuscole, spazi e punti in fondo. */
internal fun sameTodo(a: String, b: String): Boolean {
    fun norm(t: String) = t.trim().lowercase(java.util.Locale.ITALIAN).replace(Regex("\\s+"), " ").trimEnd('.', '!', '?')
    return norm(a).isNotEmpty() && norm(a) == norm(b)
}

/** L'altra cosa da fare aperta uguale a [t], se c'è (idea 55). */
internal fun twinOf(t: TaskItem, tasks: List<TaskItem>): TaskItem? =
    tasks.firstOrNull { it.id != t.id && !it.done && sameTodo(it.text, t.text) }

/**
 * La riga sotto una cosa da fare (idee R3-6, 11, 53, 54, 55): sempre nello stesso ordine, quando › rimandata ›
 * c'è due volte › luogo › passi fatti › appunti, e per una senza data «da 12 giorni». In arancio se è già passata o
 * se è stata rimandata tante volte.
 */
internal fun todoLine(t: TaskItem, today: LocalDate, twin: Boolean = false, zone: ZoneId = ZoneId.systemDefault()): TodoLine {
    if (t.done) return TodoLine(t.notes.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() })
    val due = t.dueAt
    val late = due != null && Instant.ofEpochMilli(due).atZone(zone).toLocalDate().isBefore(today)
    val snoozed = t.snoozes >= TODO_SNOOZES
    // La prima riga degli appunti conta anche lei: per Checklist la prima riga è il titolo.
    val steps = com.platinum20.dashboard.notes.Checklist.progress("\n" + t.notes)
    val note = t.notes.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }?.takeIf { steps == null }
    val age = java.time.temporal.ChronoUnit.DAYS.between(Instant.ofEpochMilli(t.createdAt).atZone(zone).toLocalDate(), today)
    val parts = listOfNotNull(
        due?.let { todoWhen(it, today, zone) },
        if (snoozed) "rimandata ${t.snoozes} volte" else null,
        if (twin) "c'è due volte" else null,
        t.place.trim().takeIf { it.isNotEmpty() }?.let { "⌖ $it" },
        steps?.let { (done, total) -> "$done di $total" },
        note?.let { "✎ $it" },
        if (due == null && age >= TODO_OLD_DAYS) "da $age giorni" else null,
    )
    return TodoLine(parts.joinToString(" · ").ifEmpty { null }, urgent = late || snoozed)
}

/**
 * Le fissate prima di tutto, di qualsiasi tipo (Antonio, 2026-11-13: prima una nota fissata restava sotto le cose da
 * fare e sembrava che "Fissa in alto" non facesse niente); fra loro e fra le altre l'ordine resta quello di sempre.
 */
internal fun List<LooseItem>.pinnedFirst(): List<LooseItem> = sortedByDescending { it.pinned }

/**
 * Tutte le cose senza scadenza, nessuna nascosta: le fissate in cima, poi quelle da fare, poi i pacchi in arrivo, le note fissate,
 * poi note, foto e cose salvate dalla più nuova; in fondo le cose spuntate oggi (per poterle rimettere).
 */
internal fun looseItems(groups: List<DueDay>, notes: List<com.platinum20.dashboard.notes.Note>, today: LocalDate): List<LooseItem> {
    val rows = groups.filter { it.day == today && !it.past && !it.late }.flatMap { g -> g.rows.filter(::isLoose) }.distinctBy { it.key }
    val tasks = rows.mapNotNull { it.task }
    val todo = rows.filter { it.task != null }.map { r ->
        val t = r.task!!
        val twin = if (t.done) null else twinOf(t, tasks)
        val line = todoLine(t, today, twin != null)
        LooseItem(r.key, LooseKind.TODO, t.text, line.text,
            done = t.done, row = r, pinned = t.pinned, urgent = line.urgent, important = t.important && !t.done, twin = twin?.id)
    }.sortedByDescending { it.important }
    val dated = buildList<Pair<Pair<Boolean, Long>, LooseItem>> {
        rows.mapNotNull { r -> r.note?.takeIf { it.archivedAt == null }?.let { r to it } }.forEach { (r, n) ->
            add((n.pinned to n.createdAt) to noteItem(r, n))
        }
        // I media salvati (2026-11-21, Antonio): oltre che in Media anche in Appunti, con la copertina. Dal 2 dic anche
        // gli articoli salvati dalle News: tutto quello che salvi finisce qui.
        com.platinum20.dashboard.capture.SavedLinks.later(notes.filter { it.archivedAt == null }).forEach { l ->
            add((l.note.pinned to l.note.createdAt) to savedItem(l))
        }
        com.platinum20.dashboard.capture.SavedLinks.toRead(notes.filter { it.archivedAt == null }).forEach { a ->
            add((a.note.pinned to a.note.createdAt) to articleItem(a))
        }
    }.sortedWith(compareByDescending<Pair<Pair<Boolean, Long>, LooseItem>> { it.first.first }.thenByDescending { it.first.second }).map { it.second }
    return (todo.filter { !it.done } + dated + todo.filter { it.done }).distinctBy { it.key }.pinnedFirst()
}

private fun noteItem(r: DueRow, n: com.platinum20.dashboard.notes.Note): LooseItem {
    val photo = n.photo.isNotEmpty()
    // Con delle voci da spuntare "2 di 4 fatte · Documenti, Ombrello" (1.555), se no la prima riga senza segni.
    val more = com.platinum20.dashboard.notes.NoteLines.cardLine(n.body)
    return LooseItem(r.key, if (photo) LooseKind.PHOTO else LooseKind.NOTE, n.plainTitle.ifBlank { if (photo) "Foto" else "Nota" },
        if (photo) photoLine(n) else noteLine(more), image = n.photo, row = r, pinned = n.pinned, symbol = n.emoji)
}

/** La seconda riga di un appunto dice il tipo (1.616, Antonio: "capisci meglio"): "Nota · Libro per mamma…". */
internal fun noteLine(more: String?): String = if (more.isNullOrBlank()) "Nota" else "Nota · $more"

/**
 * La card Da fare unita agli Appunti (1.616, Antonio 2026-11-24, mockup da-fare-appunti A3): gli appunti senza le note
 * già mostrate come lista più su, così una nota compare una volta sola.
 */
internal fun List<LooseItem>.withoutLists(listIds: Set<Long>): List<LooseItem> = filterNot { it.row?.note?.id in listIds }

/** Quante cose da fare mostra la card in Home; le altre stanno nella pagina ("altre N ›"). */
internal const val HOME_TODO_MAX = 5

/** Il sottotitolo della pagina unita: "3 da fare · 2 appunti · 12 fatte". Lo zero non si dice. */
internal fun laterPageLine(active: Int, jottings: Int, archived: Int): String = listOfNotNull(
    active.takeIf { it > 0 }?.let { "$it da fare" },
    jottings.takeIf { it > 0 }?.let { if (it == 1) "1 appunto" else "$it appunti" },
    archived.takeIf { it > 0 }?.let { if (it == 1) "1 fatta o archiviata" else "$it fatte o archiviate" },
).joinToString(" · ").ifEmpty { "Niente da fare" }

private fun savedItem(l: com.platinum20.dashboard.capture.SavedLinks.Later): LooseItem = LooseItem(
    "saved-${l.note.id}", LooseKind.SAVED, l.item.title.ifBlank { LaterText.subtitle(l.item) }, LaterText.subtitle(l.item),
    image = l.item.coverImage(),
    pinned = l.note.pinned, saved = l,
)

internal fun articleItem(a: com.platinum20.dashboard.capture.SavedLinks.ToRead): LooseItem = LooseItem(
    "article-${a.note.id}", LooseKind.SAVED, a.article.title.ifBlank { a.article.source }, a.article.source.ifBlank { "Articolo" },
    image = a.article.image, pinned = a.note.pinned, article = a,
)

/**
 * Gli appunti divisi (Antonio 2 dic): prima le note e le foto, poi in fondo, ognuno dopo un divisore, i media salvati
 * («Media») e gli articoli salvati («News»).
 */
internal data class AppuntiParts(val notes: List<LooseItem>, val media: List<LooseItem>, val news: List<LooseItem>)

internal fun List<LooseItem>.appuntiParts(): AppuntiParts = AppuntiParts(
    notes = filter { it.saved == null && it.article == null },
    media = filter { it.saved != null },
    news = filter { it.article != null },
)

/** La card "Da fare" (1.532, Antonio): solo le cose da spuntare. */
internal fun List<LooseItem>.todos(): List<LooseItem> = filter { it.kind == LooseKind.TODO }

/** La card "Appunti" (1.532, Antonio): note e foto, quello che non si spunta. */
internal fun List<LooseItem>.jottings(): List<LooseItem> = filter { it.kind == LooseKind.NOTE || it.kind == LooseKind.PHOTO || it.kind == LooseKind.SAVED }

/** L'archivio di Appunti: le note messe da parte, dall'ultima archiviata. Le cose salvate (video, articoli) no: stanno in Media e News. */
internal fun archivedNotes(notes: List<com.platinum20.dashboard.notes.Note>): List<LooseItem> = notes
    .filter { it.archivedAt != null && !com.platinum20.dashboard.capture.SavedLinks.livesElsewhere(it) }
    .sortedByDescending { it.archivedAt }
    .map { n -> noteItem(DueRow("note-${n.id}", null, Long.MAX_VALUE, note = n), n).copy(at = n.archivedAt) }
    .pinnedFirst()

/**
 * L'archivio di Da fare (Antonio, 2026-11-12): le cose da fare spuntate, dalla più recente. Nella card restano solo
 * quelle da fare; queste si vedono toccando la card.
 */
internal fun archivedItems(tasks: List<TaskItem>): List<LooseItem> = tasks
    .filter { it.tickable && it.done }
    .sortedByDescending { it.doneAt ?: it.createdAt }
    .map { t ->
        val row = DueRow("task-${t.id}", null, Long.MAX_VALUE, task = t)
        LooseItem(row.key, LooseKind.TODO, t.text, t.notes.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }, done = true, row = row, pinned = t.pinned, at = t.doneAt ?: t.createdAt)
    }
    .pinnedFirst()

/** Un gruppo di cose vecchie nella pagina di Da fare o Appunti: "Ieri", "Lun 16", "Ottobre". */
internal data class ArchiveGroup(val label: String, val items: List<LooseItem>)

private val ARCHIVE_DAYS = listOf("Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom")
private val ARCHIVE_MONTHS = listOf("Gennaio", "Febbraio", "Marzo", "Aprile", "Maggio", "Giugno", "Luglio", "Agosto", "Settembre", "Ottobre", "Novembre", "Dicembre")

/**
 * Le cose vecchie sopra la linea ADESSO, come il passato nel Calendario (1.539, Antonio, mockup archivi-card 1):
 * la più vecchia in cima, quella appena fatta subito sopra la linea. Le fatte per giorno, gli archiviati per mese.
 */
internal fun archiveGroups(items: List<LooseItem>, byMonth: Boolean, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<ArchiveGroup> {
    fun day(item: LooseItem) = java.time.Instant.ofEpochMilli(item.at ?: 0L).atZone(zone).toLocalDate()
    fun label(d: LocalDate): String = if (byMonth) {
        ARCHIVE_MONTHS[d.monthValue - 1] + if (d.year != today.year) " ${d.year}" else ""
    } else when (d) {
        today -> "Oggi"
        today.minusDays(1) -> "Ieri"
        // Nell'ultima settimana il giorno della settimana, prima la data: "Lun 16", "3 ott", "3 ott 2025".
        else -> if (today.toEpochDay() - d.toEpochDay() < 7) "${ARCHIVE_DAYS[d.dayOfWeek.value - 1]} ${d.dayOfMonth}"
        else "${d.dayOfMonth} ${ARCHIVE_MONTHS[d.monthValue - 1].take(3).lowercase()}" + if (d.year != today.year) " ${d.year}" else ""
    }
    fun key(d: LocalDate) = if (byMonth) d.withDayOfMonth(1) else d
    return items.sortedBy { it.at ?: 0L }
        .groupBy { key(day(it)) }
        .toSortedMap()
        .map { (d, list) -> ArchiveGroup(label(d), list) }
}

/** Il sottotitolo della pagina: "4 da fare · 12 fatte", "3 appunti · 8 archiviati". Lo zero non si dice. */
internal fun loosePageLine(todo: Boolean, active: Int, archived: Int): String = listOfNotNull(
    active.takeIf { it > 0 }?.let { if (todo) "$it da fare" else if (it == 1) "1 appunto" else "$it appunti" },
    archived.takeIf { it > 0 }?.let { if (todo) (if (it == 1) "1 fatta" else "$it fatte") else (if (it == 1) "1 archiviato" else "$it archiviati") },
).joinToString(" · ").ifEmpty { if (todo) "Niente da fare" else "Niente appunti" }

/** La card mostra solo le cose ancora da fare: le spuntate stanno nell'archivio. */
internal fun List<LooseItem>.pending(): List<LooseItem> = filterNot { it.done }

/** Il numero a destra del titolo della card Appunti: solo la cifra (giro 2, 7). */
internal fun looseCount(count: Int): String = "$count"

/** Il numero a destra del titolo della card Agenda: le cose fino a fine mese, solo la cifra come ogni card (giro 2, 7). */
@Suppress("UNUSED_PARAMETER")
internal fun calendarCountLabel(count: Int, today: LocalDate): String = "$count"

/**
 * Tenendo premuto un giorno dell'Agenda, «Aggiungi in questo giorno» apre il + con la data già scritta, come la
 * scriveresti tu: "domani ", "venerdì ", "12 gennaio ". Il + la legge da solo ([com.platinum20.dashboard.notes.QuickParse]).
 * Null per i giorni passati: lì si può solo condividere.
 */
internal fun dayAddPrefix(day: LocalDate, today: LocalDate): String? {
    val ahead = java.time.temporal.ChronoUnit.DAYS.between(today, day)
    return when {
        ahead < 0 -> null
        ahead == 0L -> "oggi "
        ahead == 1L -> "domani "
        ahead < 7 -> day.format(java.time.format.DateTimeFormatter.ofPattern("EEEE", java.util.Locale.ITALIAN)) + " "
        else -> day.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM", java.util.Locale.ITALIAN)) + " "
    }
}

/** Il testo di «Condividi la giornata»: il giorno in cima, poi una riga per cosa, con l'ora davanti se c'è. */
internal fun dayShareText(title: String, rows: List<Pair<String?, String>>): String = buildString {
    append(title)
    rows.filter { it.second.isNotBlank() }.forEach { (time, text) ->
        append('\n')
        if (!time.isNullOrBlank()) append(time).append(' ')
        append(text.trim())
    }
}
