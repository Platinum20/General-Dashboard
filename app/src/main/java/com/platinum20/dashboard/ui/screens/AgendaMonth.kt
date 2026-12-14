package com.platinum20.dashboard.ui.screens

import com.platinum20.dashboard.agenda.AgendaItem
import com.platinum20.dashboard.agenda.isLong
import com.platinum20.dashboard.agenda.lastDay
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * L'Agenda a mese (Antonio, 2026-12-03, bozza «A2»): la griglia con i nomi nelle caselle e gli eventi di più giorni
 * come una barra che attraversa i giorni. Qui solo i conti, puri: cosa va in quale casella e su che corsia.
 */

/** Una cosa in una casella: il nome corto, il colore del suo pallino nella lista, la riga sotto nella bolla. */
internal data class MonthItem(
    val key: String,
    val text: String,
    val color: Int,
    val detail: String,
    val row: AgendaItem,
    /** Il nome nella casella ([monthShort]): corto, la parte che dice qualcosa. Nella bolla resta [text]. */
    val short: String = text,
    /** L'ora d'inizio, per il testo condiviso; nella bolla a sinistra c'è sempre l'icona. */
    val lead: String? = null,
    /** Una festa (Natale, Santo Stefano): nella casella è una pillola piena del suo colore. */
    val holiday: Boolean = false,
    /** Una festa in cui non si lavora («Festività pubblica»): il numero del giorno è rosso come la domenica. */
    val dayOff: Boolean = false,
)

/** «Festività pubblica» / «Public holiday»: le feste rosse; le «Ricorrenze» (festa del papà) no. */
internal fun isDayOff(holidayLine: String?): Boolean =
    holidayLine != null && Regex("^(festività pubblica|public holiday)", RegexOption.IGNORE_CASE).containsMatchIn(holidayLine)

/** Il numero rosso come nei calendari di carta: le domeniche e le feste in cui non si lavora. */
internal fun redDay(day: LocalDate, items: List<MonthItem>): Boolean =
    day.dayOfWeek == DayOfWeek.SUNDAY || items.any { it.dayOff }

/**
 * Il nome nella casella del mese (Antonio, 2026-12-03: «Turno su», «Treno pe» tagliati non dicevano niente; i nomi
 * delle colleghe neanche): il turno è «Turno 7–12»; il resto com'è nella lista («Treno per Pescara»), a capo su
 * due righe.
 */
internal fun monthShort(text: String, row: AgendaItem, zone: ZoneId = ZoneId.systemDefault()): String {
    val e = row.event
    return when {
        e != null && row.kind == com.platinum20.dashboard.agenda.AgendaKind.SHIFT && !e.allDay -> "Turno " + shortHour(e.begin, zone) + "–" + shortHour(e.end, zone)
        else -> text
    }
}

/** «7», «7:30», «22»: l'ora più corta possibile per una casella. */
internal fun shortHour(ms: Long, zone: ZoneId): String {
    val t = Instant.ofEpochMilli(ms).atZone(zone).toLocalTime()
    return if (t.minute == 0) t.hour.toString() else "%d:%02d".format(t.hour, t.minute)
}

/**
 * Quante righe prende un nome in una casella da [perLine] lettere, andando a capo fra le parole come fa il testo:
 * fino a tre (oltre, i puntini: «Treno per Pescara Centrale» ci sta intero).
 */
internal fun labelLines(text: String, perLine: Int): Int {
    var lines = 1
    var used = 0
    text.split(' ').filter { it.isNotEmpty() }.forEach { w ->
        when {
            used == 0 -> used = w.length
            used + 1 + w.length <= perLine -> used += 1 + w.length
            else -> { lines++; used = w.length }
        }
        // Una parola più lunga della riga si spezza.
        while (used > perLine) { lines++; used -= perLine }
    }
    return lines.coerceAtMost(3)
}

/**
 * Quante voci stanno in [room] righe, ognuna alta [lines]; se non ci stanno tutte l'ultima riga è «+N».
 * Torna (voci mostrate, quante restano fuori).
 */
internal fun cellFit(lines: List<Int>, room: Int): Pair<Int, Int> {
    if (lines.sum() <= room) return lines.size to 0
    var used = 0
    var shown = 0
    for (l in lines) {
        if (used + l > room - 1) break
        used += l
        shown++
    }
    return shown to (lines.size - shown)
}

/** Un evento di più giorni ([isLong]): una barra da [start] a [end], uno solo per la sua voce d'inizio. */
internal data class MonthSpan(
    val key: String,
    val text: String,
    val color: Int,
    val start: LocalDate,
    val end: LocalDate,
    val row: AgendaItem,
)

/** Il pezzo di una barra dentro una settimana: colonne da [from] a [to] (0 = lunedì), sulla corsia [lane]. */
internal data class WeekSpan(val span: MonthSpan, val from: Int, val to: Int, val lane: Int)

/** Una riga della griglia: sette giorni (null = fuori dal mese) e le barre che la attraversano. */
internal data class MonthWeek(
    val days: List<LocalDate?>,
    val spans: List<WeekSpan>,
    /** I sette giorni comunque, anche quelli del mese prima e dopo: in grigio, solo il numero (Antonio, 2026-12-07). */
    val all: List<LocalDate> = emptyList(),
) {
    val lanes: Int get() = (spans.maxOfOrNull { it.lane } ?: -1) + 1

    /** Le corsie prese da una barra nel giorno [col] (0 = lunedì), fino all'ultima presa: le altre sono libere. */
    fun lanesAt(col: Int): List<Boolean> {
        val used = spans.filter { col in it.from..it.to }.map { it.lane }.toSet()
        val top = (used.maxOrNull() ?: -1) + 1
        return (0 until top).map { it in used }
    }
}

/**
 * Come stanno le cose di un giorno nella sua casella: le prime nelle corsie lasciate libere dalle barre ([inLanes]:
 * la corsia di ognuna, su una riga sola), le altre sotto l'ultima barra di quel giorno ([below] mostrate, [more]
 * nel «+N»). Antonio, 2026-12-07: finita «Reunion con Morgan» la sua corsia restava vuota e Natale finiva in «+1».
 */
internal data class CellPlan(val inLanes: List<Int>, val top: Int, val below: Int, val more: Int)

/** [occupied] = [MonthWeek.lanesAt]; [lines] = righe di ogni nome; [room] = righe di testo che stanno sotto le barre. */
internal fun cellPlan(occupied: List<Boolean>, lines: List<Int>, room: Int): CellPlan {
    val free = occupied.indices.filter { !occupied[it] }
    val inLanes = free.take(lines.size)
    val (below, more) = cellFit(lines.drop(inLanes.size), room)
    return CellPlan(inLanes, occupied.size, below, more)
}

internal data class MonthPage(
    val month: YearMonth,
    val weeks: List<MonthWeek>,
    val items: Map<LocalDate, List<MonthItem>>,
    val spans: List<MonthSpan>,
) {
    /** Solo gli impegni di questo mese (regola dei mesi): ogni cosa una volta, un evento lungo una volta sola. */
    val count: Int get() = items.values.sumOf { it.size } + spans.size

    /** Tutto quello che c'è in un giorno, per la bolla: prima le barre che lo attraversano, poi le cose del giorno. */
    fun dayRows(day: LocalDate): List<Pair<String, MonthItem>> =
        spans.filter { !day.isBefore(it.start) && !day.isAfter(it.end) }.map { s ->
            s.key to MonthItem(s.key, s.text, s.color, spanLine(s, day), s.row)
        } + items[day].orEmpty().map { it.key to it }
}

private val shortDay = DateTimeFormatter.ofPattern("EEE d", Locale.ITALIAN)

/** La riga sotto di una barra nella bolla del giorno: dove sei dentro l'evento. */
internal fun spanLine(s: MonthSpan, day: LocalDate): String = when (day) {
    s.start -> "Inizio · fino a ${s.end.format(shortDay)}"
    s.end -> "Fine · dal ${s.start.format(shortDay)}"
    else -> "Dal ${s.start.format(shortDay)} al ${s.end.format(shortDay)}"
}

/** «Dicembre», con l'anno solo se non è quello di adesso («Gennaio 2027»). */
internal fun monthTitle(month: YearMonth, today: LocalDate): String {
    val name = month.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.ITALIAN).replaceFirstChar { it.uppercase() }
    return if (month.year == today.year) name else "$name ${month.year}"
}

internal fun monthCountLabel(count: Int): String = if (count == 1) "1 impegno" else "$count impegni"

/** I mesi che si sfogliano: dal primo letto (almeno quello prima di adesso) a un anno avanti, o oltre se c'è altro. */
internal fun monthRange(days: List<LocalDate>, today: LocalDate, loadedFrom: LocalDate? = null): List<YearMonth> {
    val now = YearMonth.from(today)
    // Indietro fin dove il calendario è già letto ([loadedFrom]), anche se quei mesi sono vuoti: arrivati in cima
    // se ne legge un altro pezzo (Antonio, 2026-12-03: si fermava al primo mese con qualcosa).
    val floor = listOfNotNull(now.minusMonths(1), loadedFrom?.let { YearMonth.from(it) }).min()
    val first = days.minOrNull()?.let { YearMonth.from(it) }?.coerceAtMost(floor) ?: floor
    val last = days.maxOrNull()?.let { YearMonth.from(it) }?.coerceAtLeast(now.plusMonths(12)) ?: now.plusMonths(12)
    return generateSequence(first) { it.plusMonths(1) }.takeWhile { !it.isAfter(last) }.toList()
}

/**
 * La riga sotto nella bolla: a sinistra c'è l'icona (Antonio, 2026-12-07: «qua voglio icone, non orario di inizio»),
 * quindi l'ora sta qui, «10:00–11:00», poi quello che la lista scrive sotto il nome; «Tutto il giorno» se non c'è altro.
 */
internal fun monthDetail(entry: TimelineEntry, row: AgendaItem, zone: ZoneId): String {
    val hour = DateTimeFormatter.ofPattern("HH:mm")
    val start = monthLead(entry, row, zone)
    val end = row.event?.takeIf { !it.allDay && it.end > it.begin }?.let { Instant.ofEpochMilli(it.end).atZone(zone).format(hour) }
    val time = start?.let { if (end != null && end != it) "$it–$end" else it }
    return listOfNotNull(time, entry.detail?.takeIf { it.isNotBlank() }).joinToString(" · ").ifEmpty { "Tutto il giorno" }
}

/** L'ora d'inizio (riga sotto nella bolla, testo condiviso); null per le cose senza ora. */
internal fun monthLead(entry: TimelineEntry, row: AgendaItem, zone: ZoneId): String? =
    row.event?.takeIf { !it.allDay }?.let { Instant.ofEpochMilli(it.begin).atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm")) } ?: entry.time

/**
 * Il mese [month] dalle righe della lista (le stesse [agendaEntries]): ogni voce nel suo giorno, la riga OGGI e le
 * «Fine» fuori (la barra dice già dove finisce), gli eventi lunghi come barre divise per settimana su corsie libere.
 */
internal fun monthPage(month: YearMonth, entries: List<Pair<TimelineEntry, AgendaItem>>, zone: ZoneId = ZoneId.systemDefault()): MonthPage {
    val first = month.atDay(1)
    val last = month.atEndOfMonth()
    val items = mutableMapOf<LocalDate, MutableList<MonthItem>>()
    val spans = mutableListOf<MonthSpan>()
    entries.forEach { (e, r) ->
        val day = r.day
        if (r.today || e.todayHeader || r.endOf) return@forEach
        val long = r.event?.takeIf { it.isLong() }
        if (long != null) {
            val end = maxOf(long.lastDay(zone), day)
            if (!end.isBefore(first) && !day.isAfter(last) && spans.none { it.key == r.key })
                spans += MonthSpan(r.key, e.text, e.dotColor(), day, end, r)
            return@forEach
        }
        if (day.isBefore(first) || day.isAfter(last)) return@forEach
        items.getOrPut(day) { mutableListOf() } += MonthItem(
            r.key, e.text, e.dotColor(), monthDetail(e, r, zone), r, monthShort(e.text, r, zone), monthLead(e, r, zone),
            holiday = e.holiday, dayOff = e.holiday && isDayOff(e.detail),
        )
    }
    return MonthPage(month, monthWeeks(month, spans), items, spans.sortedBy { it.start })
}

/** Le settimane del mese da lunedì, con le barre su corsie: la più lunga prima, la prima corsia libera. */
internal fun monthWeeks(month: YearMonth, spans: List<MonthSpan>): List<MonthWeek> {
    val first = month.atDay(1)
    var monday = first.minusDays((first.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
    val weeks = mutableListOf<MonthWeek>()
    while (!monday.isAfter(month.atEndOfMonth())) {
        val start = monday
        val days = (0..6).map { start.plusDays(it.toLong()).takeIf { d -> YearMonth.from(d) == month } }
        val inMonth = days.filterNotNull()
        val wFirst = inMonth.first()
        val wLast = inMonth.last()
        val lanes = mutableListOf<BooleanArray>()
        val placed = spans.filter { !it.end.isBefore(wFirst) && !it.start.isAfter(wLast) }
            .sortedWith(compareBy<MonthSpan> { it.start }.thenByDescending { it.end })
            .map { s ->
                val from = (maxOf(s.start, wFirst).toEpochDay() - start.toEpochDay()).toInt()
                val to = (minOf(s.end, wLast).toEpochDay() - start.toEpochDay()).toInt()
                var lane = lanes.indexOfFirst { used -> (from..to).none { used[it] } }
                if (lane < 0) { lanes += BooleanArray(7); lane = lanes.lastIndex }
                (from..to).forEach { lanes[lane][it] = true }
                WeekSpan(s, from, to, lane)
            }
        weeks += MonthWeek(days, placed, (0..6).map { start.plusDays(it.toLong()) })
        monday = monday.plusWeeks(1)
    }
    return weeks
}

/**
 * Dove riparte la lista tornando dal mese (Antonio, 2026-12-03): dal primo del mese che guardavi; dal mese di
 * adesso, null = da oggi come sempre.
 */
internal fun listStartFor(shown: YearMonth?, today: LocalDate): LocalDate? =
    shown?.takeIf { it != YearMonth.from(today) }?.atDay(1)

/** Il mese della prima riga con un giorno da [index] in giù (la cima della lista): lì si apre il mese. */
internal fun listMonthAt(days: List<LocalDate?>, index: Int): YearMonth? =
    days.drop(index.coerceAtLeast(0)).firstOrNull { it != null }?.let { YearMonth.from(it) }
