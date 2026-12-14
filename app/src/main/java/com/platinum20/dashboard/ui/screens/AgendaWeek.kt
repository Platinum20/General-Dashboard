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
import java.util.Locale

/**
 * L'Agenda a settimana (Antonio, 2026-12-08, bozza «A»: colonne con le ore) e ad anno (bozza «B»: cerchi più pieni
 * nei giorni più pieni). Qui solo i conti, puri: le stesse righe della lista ([agendaEntries]) messe nelle ore.
 */

/** Che vista ha l'Agenda: le quattro icone in alto a destra. */
/** In questo ordine anche le icone (Antonio 2026-12-08: agenda › settimana › mese › anno). */
enum class AgendaView { LIST, WEEK, MONTH, YEAR }

/** Un blocco nelle colonne: giorno [col] (0 = lunedì), da [from] a [to] minuti, nella colonnina [lane] di [lanes]. */
internal data class WeekBlock(
    val item: MonthItem,
    val col: Int,
    val from: Int,
    val to: Int,
    val lane: Int = 0,
    val lanes: Int = 1,
    /** Il pezzo dopo mezzanotte di un turno 22–3: si legge «… segue». */
    val follows: Boolean = false,
)

internal data class WeekPage(
    val monday: LocalDate,
    /** Le cose senza ora di ogni giorno (feste, compleanni, Da fare con la data): in alto, sopra le ore. */
    val allDay: List<List<MonthItem>>,
    /** Gli eventi di più giorni: barre sopra le ore, come nel mese. */
    val spans: List<WeekSpan>,
    val blocks: List<WeekBlock>,
) {
    val days: List<LocalDate> get() = (0..6).map { monday.plusDays(it.toLong()) }

    /** Ogni cosa una volta: il pezzo dopo mezzanotte non conta due volte. */
    val count: Int get() = allDay.sumOf { it.size } + spans.size + blocks.count { !it.follows }

    /** Le corsie delle barre in alto. */
    val spanLanes: Int get() = (spans.maxOfOrNull { it.lane } ?: -1) + 1

    /** L'ora da cui si apre la griglia: la prima cosa della settimana, un'ora prima; se non c'è niente, le 8. */
    fun firstHour(): Int = (blocks.filter { !it.follows }.minOfOrNull { it.from }?.let { it / 60 - 1 } ?: 8).coerceIn(0, 16)

    /** Tutto quello di un giorno, per la bolla del giorno: come nel mese. */
    fun dayRows(day: LocalDate): List<Pair<String, MonthItem>> {
        val col = (day.toEpochDay() - monday.toEpochDay()).toInt()
        if (col !in 0..6) return emptyList()
        return spans.filter { col in it.from..it.to }.map { it.span.key to MonthItem(it.span.key, it.span.text, it.span.color, spanLine(it.span, day), it.span.row) } +
            allDay[col].map { it.key to it } +
            blocks.filter { it.col == col && !it.follows }.sortedBy { it.from }.map { it.item.key to it.item }
    }
}

/** Il lunedì della settimana di [day]. */
internal fun mondayOf(day: LocalDate): LocalDate = day.minusDays((day.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())

/** Le settimane che si sfogliano: quelle dei mesi che si sfogliano nel mese ([monthRange]). */
internal fun weekRange(months: List<YearMonth>): List<LocalDate> {
    if (months.isEmpty()) return emptyList()
    val first = mondayOf(months.first().atDay(1))
    val last = mondayOf(months.last().atEndOfMonth())
    return generateSequence(first) { it.plusWeeks(1) }.takeWhile { !it.isAfter(last) }.toList()
}

private val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)

/** «7 – 13 dic», «29 dic – 4 gen», con l'anno solo se non è quello di adesso. */
internal fun weekTitle(monday: LocalDate, today: LocalDate): String {
    val sunday = monday.plusDays(6)
    val year = if (sunday.year != today.year) " ${sunday.year}" else ""
    return if (monday.month == sunday.month) "${monday.dayOfMonth} – ${sunday.format(dayMonth)}$year"
    else "${monday.format(dayMonth)} – ${sunday.format(dayMonth)}$year"
}

/** «09:30» della lista in minuti; null se non è un'ora. */
private fun minutesOf(time: String?): Int? {
    val m = Regex("^(\\d{1,2})[:.](\\d{2})$").find(time?.trim() ?: return null) ?: return null
    return m.groupValues[1].toInt() * 60 + m.groupValues[2].toInt()
}

/** Quanto è alto un promemoria con l'ora sola, senza fine: mezz'ora. */
internal const val WEEK_POINT_MINUTES = 30

/**
 * La settimana da [monday]: gli eventi con l'ora come blocchi alti quanto durano (un turno che passa la mezzanotte
 * continua il giorno dopo), le cose senza ora in alto, gli eventi lunghi come barre. Le cose che si accavallano si
 * dividono la colonna.
 */
internal fun weekPage(monday: LocalDate, entries: List<Pair<TimelineEntry, AgendaItem>>, zone: ZoneId = ZoneId.systemDefault()): WeekPage {
    val sunday = monday.plusDays(6)
    val allDay = List(7) { mutableListOf<MonthItem>() }
    val spans = mutableListOf<MonthSpan>()
    val raw = mutableListOf<WeekBlock>()
    entries.forEach { (e, r) ->
        val day = r.day
        if (r.today || e.todayHeader || r.endOf) return@forEach
        val long = r.event?.takeIf { it.isLong() }
        if (long != null) {
            val end = maxOf(long.lastDay(zone), day)
            if (!end.isBefore(monday) && !day.isAfter(sunday) && spans.none { it.key == r.key })
                spans += MonthSpan(r.key, e.text, e.dotColor(), day, end, r)
            return@forEach
        }
        val col = (day.toEpochDay() - monday.toEpochDay()).toInt()
        val item = MonthItem(
            r.key, e.text, e.dotColor(), monthDetail(e, r, zone), r, monthShort(e.text, r, zone), monthLead(e, r, zone),
            holiday = e.holiday, dayOff = e.holiday && isDayOff(e.detail),
        )
        val ev = r.event
        if (ev != null && !ev.allDay) {
            val start = Instant.ofEpochMilli(ev.begin).atZone(zone).toLocalDateTime()
            val stop = Instant.ofEpochMilli(maxOf(ev.end, ev.begin)).atZone(zone).toLocalDateTime()
            val from = start.hour * 60 + start.minute
            val minutes = java.time.Duration.between(start, stop).toMinutes().toInt()
            val to = from + minutes.coerceAtLeast(15)
            if (col in 0..6) raw += WeekBlock(item, col, from, to.coerceAtMost(24 * 60))
            // Dopo mezzanotte (il turno 22–3): il resto il giorno dopo, dalle 0.
            if (to > 24 * 60 && col + 1 in 0..6) raw += WeekBlock(item, col + 1, 0, (to - 24 * 60).coerceAtMost(24 * 60), follows = true)
            return@forEach
        }
        if (col !in 0..6) return@forEach
        val at = if (ev == null) minutesOf(e.time) else null
        if (at != null) raw += WeekBlock(item, col, at, (at + WEEK_POINT_MINUTES).coerceAtMost(24 * 60))
        else allDay[col] += item
    }
    val weekSpans = placeSpans(monday, spans)
    return WeekPage(monday, allDay, weekSpans, (0..6).flatMap { c -> lanesFor(raw.filter { it.col == c }) })
}

/** Le barre della settimana su corsie libere: la più lunga prima, la prima corsia libera (come [monthWeeks]). */
internal fun placeSpans(monday: LocalDate, spans: List<MonthSpan>): List<WeekSpan> {
    val sunday = monday.plusDays(6)
    val lanes = mutableListOf<BooleanArray>()
    return spans.filter { !it.end.isBefore(monday) && !it.start.isAfter(sunday) }
        .sortedWith(compareBy<MonthSpan> { it.start }.thenByDescending { it.end })
        .map { s ->
            val from = (maxOf(s.start, monday).toEpochDay() - monday.toEpochDay()).toInt()
            val to = (minOf(s.end, sunday).toEpochDay() - monday.toEpochDay()).toInt()
            var lane = lanes.indexOfFirst { used -> (from..to).none { used[it] } }
            if (lane < 0) { lanes += BooleanArray(7); lane = lanes.lastIndex }
            (from..to).forEach { lanes[lane][it] = true }
            WeekSpan(s, from, to, lane)
        }
}

/**
 * I blocchi di un giorno che si accavallano si mettono affiancati: ogni gruppo che si tocca si divide la colonna in
 * tante colonnine quante ne servono al massimo, ognuno nella prima libera.
 */
internal fun lanesFor(blocks: List<WeekBlock>): List<WeekBlock> {
    val sorted = blocks.sortedWith(compareBy<WeekBlock> { it.from }.thenByDescending { it.to })
    val out = mutableListOf<WeekBlock>()
    var group = mutableListOf<WeekBlock>()
    var groupEnd = -1
    fun flush() {
        if (group.isEmpty()) return
        val ends = mutableListOf<Int>()
        val placed = group.map { b ->
            var lane = ends.indexOfFirst { it <= b.from }
            if (lane < 0) { ends += b.to; lane = ends.lastIndex } else ends[lane] = b.to
            b.copy(lane = lane)
        }
        out += placed.map { it.copy(lanes = ends.size) }
        group = mutableListOf()
    }
    sorted.forEach { b ->
        if (b.from >= groupEnd) { flush(); groupEnd = b.to } else groupEnd = maxOf(groupEnd, b.to)
        group += b
    }
    flush()
    return out
}

/** Dove si apre la settimana venendo da [day] (il giorno che si guardava): nella sua settimana. */
internal fun weekFor(day: LocalDate): LocalDate = mondayOf(day)

/** Il giorno che si guarda passando a un'altra vista: oggi se la settimana (o il mese) è quella di adesso. */
internal fun anchorOfWeek(monday: LocalDate, today: LocalDate): LocalDate =
    if (mondayOf(today) == monday) today else monday

internal fun anchorOfMonth(month: YearMonth, today: LocalDate): LocalDate =
    if (YearMonth.from(today) == month) today else month.atDay(1)

/** L'anno: quante cose in ogni giorno (le barre lunghe contano in ogni giorno che attraversano). */
internal fun yearLoad(year: Int, entries: List<Pair<TimelineEntry, AgendaItem>>, zone: ZoneId = ZoneId.systemDefault()): Map<LocalDate, Int> {
    val first = LocalDate.of(year, 1, 1)
    val last = LocalDate.of(year, 12, 31)
    val out = mutableMapOf<LocalDate, Int>()
    val seenLong = mutableSetOf<String>()
    entries.forEach { (e, r) ->
        val day = r.day
        if (r.today || e.todayHeader || r.endOf) return@forEach
        val long = r.event?.takeIf { it.isLong() }
        if (long != null) {
            if (!seenLong.add(r.key)) return@forEach
            var d = maxOf(day, first)
            val end = minOf(maxOf(long.lastDay(zone), day), last)
            while (!d.isAfter(end)) { out[d] = (out[d] ?: 0) + 1; d = d.plusDays(1) }
            return@forEach
        }
        if (day.year == year) out[day] = (out[day] ?: 0) + 1
    }
    return out
}

/** Quanto è pieno il cerchio di un giorno: 0 vuoto, 1 una cosa, 2 due, 3 tre o più. */
internal fun heatLevel(count: Int): Int = count.coerceIn(0, 3)

/** Gli anni che si sfogliano: quelli dei mesi del mese. */
internal fun yearRange(months: List<YearMonth>, today: LocalDate): List<Int> =
    (months.map { it.year } + today.year).distinct().sorted().let { ys -> (ys.first()..ys.last()).toList() }

/** Quante cose ha l'anno, contate una volta: l'intestazione «2026 · 312 impegni». */
internal fun yearCount(year: Int, entries: List<Pair<TimelineEntry, AgendaItem>>, zone: ZoneId = ZoneId.systemDefault()): Int =
    entries.filter { (e, r) -> r.day.year == year && !r.today && !e.todayHeader && !r.endOf }.distinctBy { it.second.key }.size
