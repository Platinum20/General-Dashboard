package com.platinum20.dashboard.ui.screens

import com.platinum20.dashboard.agenda.AgendaDay
import com.platinum20.dashboard.agenda.AgendaItem
import com.platinum20.dashboard.agenda.AgendaKind
import com.platinum20.dashboard.agenda.isLong
import com.platinum20.dashboard.notes.NoteText
import com.platinum20.dashboard.today.BriefKind
import com.platinum20.dashboard.today.Upcoming
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Le righe dell'Agenda come si disegnano: da [AgendaDay] (il modello unico) a [TimelineEntry] (la riga della linea).
 * Una riga per cosa, il giorno sulla prima riga di ogni giorno, il mese dove cambia. La lista, la settimana, il mese,
 * l'anno e la card in Home leggono tutti queste righe.
 */

/** La chiave del colore scelto per la riga: Da fare, note, turni e viaggi (gli eventi lo tengono nel calendario). */
internal fun itemColorKey(r: AgendaItem): String? = when (r.kind) {
    AgendaKind.SHIFT, AgendaKind.TRIP -> com.platinum20.dashboard.notes.ItemColors.event(r.event!!.eventId)
    AgendaKind.TODO, AgendaKind.DATE, AgendaKind.REMINDER -> com.platinum20.dashboard.notes.ItemColors.task(r.task!!.id)
    AgendaKind.NOTE, AgendaKind.NOTE_DUE -> com.platinum20.dashboard.notes.ItemColors.note(r.note!!.id)
    else -> null
}

/** Il nome della riga e il suo tipo per la linea. */
private fun AgendaItem.title(): Pair<BriefKind, String> = when (kind) {
    AgendaKind.TODAY -> BriefKind.FREE to "Oggi"
    AgendaKind.NOTE, AgendaKind.NOTE_DUE -> BriefKind.FREE to note!!.title.ifEmpty { if (note.photo.isNotEmpty()) "Foto" else "Nota" }
    // Tutto il giorno (compleanni, scadenze): niente ora; gli anni che compie stanno nella riga sotto.
    AgendaKind.DATE -> BriefKind.DATE to RowText.date(task!!)
    AgendaKind.TODO, AgendaKind.REMINDER -> BriefKind.TASK to task!!.text
    AgendaKind.EVENT, AgendaKind.SHIFT, AgendaKind.TRIP -> BriefKind.EVENT to RowText.event(event!!)
    AgendaKind.SIM -> BriefKind.EVENT to Upcoming.SIM_RENEWAL
}

/** Il pallino colorato per tipo sulla linea (Antonio, 2026-11-11). */
private fun AgendaItem.dot(): RowDot? = when (kind) {
    AgendaKind.SIM -> RowDot.SIM
    AgendaKind.NOTE, AgendaKind.NOTE_DUE -> RowDot.NOTE
    AgendaKind.TRIP -> RowDot.TRAIN
    else -> null
}

/** Finito oggi: l'evento è passato, il promemoria è fatto. Resta sotto OGGI, ma tenue (idea R2-2). */
private fun AgendaItem.finished(nowMs: Long): Boolean = when {
    event != null -> event.end <= nowMs && (!event.isLong() || endOf)
    task != null -> task.done
    else -> false
}

/**
 * La linea dell'Agenda, uguale nella pagina e nella card di Oggi: una riga per cosa, il giorno sulla prima riga di
 * ogni giorno. Fra due giorni lontani nessuno spazio in più: la lista resta compatta (Antonio, 1.401).
 */
internal fun agendaEntries(
    days: List<AgendaDay>,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
    /** La pagina: ogni mese ha il suo segno, anche il primo e quello di oggi (Antonio). */
    months: Boolean = false,
    /** Tutte le note: gli appunti di un evento danno la riga "✎ …" sotto il nome ([com.platinum20.dashboard.notes.AttachedNotes]). */
    notes: List<com.platinum20.dashboard.notes.Note> = emptyList(),
    /** I colori scelti dal pallino delle pagine: chiave di [com.platinum20.dashboard.notes.ItemColors] → colore. */
    colors: Map<String, Int> = com.platinum20.dashboard.notes.ItemColors.colors.value,
    /** I segni della pagina (non della card in Home): «libero» nelle settimane di turni. */
    marks: Boolean = false,
    nowMs: Long = System.currentTimeMillis(),
): List<Pair<TimelineEntry, AgendaItem>> {
    val attached = notes.filter { it.about != null }
    val returns = AgendaMarks.returnTrips(days.flatMap { g -> g.rows.mapNotNull { it.event } }, today, zone)
    // Due cose insieme lo stesso giorno: il pallino rosso (idea R2-10). Solo righe con un orario, mai le «Fine».
    val clashes = days.filter { !it.past }.flatMap { g ->
        AgendaMarks.overlaps(g.rows.filter { r -> r.event?.let(AgendaMarks::counts) == true && !r.endOf }
            .map { Triple(it.key, it.event!!.begin, it.event.end) }, nowMs)
    }.toSet()
    val freeDays = if (!marks) emptySet() else AgendaMarks.freeDays(
        days.filter { !it.past && it.rows.any { r -> !r.today } }
            .associate { g -> g.day to g.rows.any { r -> r.kind == AgendaKind.SHIFT && !r.event!!.cancelled } },
        today,
    )
    val hour = DateTimeFormatter.ofPattern("HH:mm")
    fun Long.time() = Instant.ofEpochMilli(this).atZone(zone).format(hour)
    // Il mese si confronta con la riga prima; da adesso in poi con oggi, così sotto "OGGI" non si ripete il mese.
    var monthPrevious: LocalDate? = null
    var shown: YearMonth? = null
    var reachedNow = false
    var rowsBefore = 0
    return joinLongSpans(days.flatMap { g ->
        val dayAfterDay = rowsBefore > 0
        rowsBefore += g.rows.size
        val day = g.day
        if (!reachedNow && !g.past) {
            reachedNow = true
            // Nella pagina il mese di oggi ha il suo segno: non si salta.
            if (!months) monthPrevious = today
        }
        val month = if (months && monthPrevious == null) Upcoming.monthLabel(day, today) else Upcoming.monthBreak(monthPrevious, day, today)
        monthPrevious = day
        // Da qui in giù il mese si legge già: nel segno appena messo, o sotto "OGGI" il mese di oggi.
        if (month != null) shown = YearMonth.from(day) else if (!g.past && shown == null) shown = YearMonth.from(today)
        val label = Upcoming.dayLabel(day, today, shown)
        g.rows.mapIndexed { i, r ->
            val (kind, text) = r.title()
            val e = r.event
            val memoNote = e?.takeIf { attached.isNotEmpty() }?.let {
                com.platinum20.dashboard.notes.AttachedNotes.forEvent(attached, it.eventId, it.begin, zone)
                    ?.let { n -> com.platinum20.dashboard.notes.AttachedNotes.line(com.platinum20.dashboard.notes.AttachedNotes.body(n)) }
            }
            // Una festività: la sua riga con l'icona della festa, non la matita delle note (Antonio, 2026-12-07).
            val holidayLine = e?.let { com.platinum20.dashboard.calendar.EventFacts.holiday(it.description) }
                ?.takeIf { memoNote == null || memoNote == "✎ $it" }
            val memo = memoNote.takeIf { holidayLine == null }
            // Un evento lungo è due righe semplici, inizio e «Fine»: la barra fino al giorno dopo confondeva (Antonio).
            val long = e?.takeIf { it.isLong() }
            val stops = e?.takeIf { long == null }?.let { ev ->
                tripStops(ev, today, zone, now = nowMs, back = returns[ev.eventId to ev.begin]?.takeIf { ev.end > nowMs })
                    ?.let { st -> if (r.key in clashes) st.copy(clash = true) else st }
            }
            TimelineEntry(
                key = r.key,
                kind = kind,
                text = text,
                dayLabel = if (i == 0) label else null,
                dayNumber = if (i == 0) day.dayOfMonth else null,
                color = e?.color ?: 0,
                custom = itemColorKey(r)?.let { colors[it] } ?: 0,
                done = r.task?.done == true,
                past = g.past,
                dot = r.dot(),
                trailing = r.note?.let { NoteText.badge(it.text) },
                month = if (i == 0) month else null,
                todayHeader = r.today,
                divider = i == 0 && dayAfterDay && !r.today,
                time = when {
                    r.task != null && !r.task.allDay -> r.task.dueAt?.time()
                    e != null && r.endOf -> e.end.takeIf { !e.allDay }?.time()
                    e != null && !e.allDay -> e.begin.time()
                    else -> null
                },
                trip = if (memo != null) stops?.copy(memo = memo) else stops,
                span = long?.let { if (r.endOf) LongSpan.END else LongSpan.START },
                detail = r.task?.takeIf { it.allDay && !g.past }
                    ?.let { com.platinum20.dashboard.notes.WhenText.dateLine(it.yearsAtNext(today, zone), day, today) }
                    ?: long?.let { if (r.endOf) "Fine" else longEventLine(it) }
                    ?: holidayLine
                    ?: e?.takeIf { it.allDay }?.let { allDayLine(it, zone) }
                    ?: r.note?.let(::photoLine)
                    ?: memo?.takeIf { stops == null },
                // Nell'Agenda restano solo le foto (1.482): i video e gli articoli salvati stanno in Media e in News.
                image = r.note?.photo?.takeIf { it.isNotEmpty() },
                detailUrgent = e?.allDay == true && e.cancelled,
                finished = !g.past && day == today && !r.today && r.finished(nowMs),
                struck = e?.cancelled == true,
                holiday = holidayLine != null,
                dayNote = if (i == 0 && day in freeDays) "libero" else null,
            ) to r
        }
    })
}

/**
 * Inizio e Fine una subito dopo l'altra, senza niente in mezzo sulla linea (Antonio, 2026-12-01): la linea va
 * dritta dall'una all'altra invece di spezzarsi col tratteggio. I giorni vuoti non contano, non hanno righe.
 */
internal fun joinLongSpans(rows: List<Pair<TimelineEntry, AgendaItem>>): List<Pair<TimelineEntry, AgendaItem>> =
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
 * Dove va la riga "Abitudini" nel calendario (1.357): dentro OGGI, subito prima del primo giorno dopo oggi;
 * se dopo oggi non c'è niente, in fondo. [days] = per ogni riga della linea il suo giorno e se è passata.
 */
internal fun habitsIndex(days: List<Pair<LocalDate, Boolean>>, nowAt: Int, today: LocalDate): Int {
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
internal fun calendarCardCut(days: List<LocalDate>, today: LocalDate): Pair<Int, Int> {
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
internal fun calendarMonthCount(rows: List<AgendaItem>, today: LocalDate): Int {
    val month = java.time.YearMonth.from(today)
    return rows.count { r -> !r.today && !r.day.isBefore(today) && java.time.YearMonth.from(r.day) == month }
}

/**
 * La card Agenda della Home senza OGGI quando oggi non ha niente (Antonio, 2026-11-26): parte dal primo giorno con
 * qualcosa. Se oggi c'è anche una sola cosa (fatta, in ritardo, finita) OGGI resta. La pagina intera tiene sempre OGGI.
 */
internal fun List<AgendaDay>.withoutEmptyToday(today: LocalDate): List<AgendaDay> =
    filterNot { g -> g.day == today && !g.past && g.rows.all { it.today } }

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

