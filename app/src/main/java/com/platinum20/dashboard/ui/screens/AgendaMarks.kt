package com.platinum20.dashboard.ui.screens

import com.platinum20.dashboard.calendar.CalendarEvent
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * I segni piccoli dell'Agenda scelti il 1 dicembre 2026: dove comincia la settimana, le ore libere fra due
 * impegni, due cose insieme, il giorno libero nelle settimane di turni, il ritorno di un treno. Logica pura.
 */
internal object AgendaMarks {

    /** Il lunedì della settimana di [day]. */
    fun weekOf(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /**
     * «SETTIMANA 49» sopra il primo giorno di una settimana nuova (idea R2-8): il numero della settimana dell'anno
     * (ISO, da lunedì, Antonio 2026-12-02). Null se [previous] è della stessa settimana o non c'è.
     */
    fun weekLabel(day: LocalDate, previous: LocalDate?): String? {
        if (previous == null || weekOf(day) == weekOf(previous)) return null
        return "SETTIMANA " + day.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
    }

    /** Da quanto tempo libero in su vale la pena dirlo, fra due impegni (idea 7). */
    const val FREE_MIN = 60L

    /** "1 h libera", "2 h libere", "1 h 30 min libere". */
    fun freeLabel(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        // Mezz'ora in giù non conta: si arrotonda ai 30 minuti, "1 h 30 min" e non "1 h 37 min".
        val half = if (m >= 30) 30 else 0
        val text = if (half == 0) "$h h" else "$h h $half min"
        return if (h == 1L && half == 0) "$text libera" else "$text libere"
    }

    /** Un impegno con un orario che conta per le ore libere e gli accavallamenti: non annullato, non di tutto il giorno, non lungo. */
    fun counts(e: CalendarEvent): Boolean = !e.allDay && !e.cancelled && !e.isLong() && e.end > e.begin

    /**
     * Le righe che si accavallano con un'altra lo stesso giorno (idea R2-10): solo cose non ancora finite.
     * [rows] = (chiave, inizio, fine).
     */
    fun overlaps(rows: List<Triple<String, Long, Long>>, nowMs: Long): Set<String> {
        val live = rows.filter { it.third > nowMs }.sortedBy { it.second }
        val out = HashSet<String>()
        for (i in live.indices) for (j in i + 1 until live.size) {
            val a = live[i]
            val b = live[j]
            if (b.second >= a.third) break
            out += a.first
            out += b.first
        }
        return out
    }

    /**
     * I giorni «libero» (idea R3-3): nelle settimane con almeno un turno, i giorni mostrati che non ne hanno.
     * [days] = giorno → se ha un turno. Oggi e il passato no.
     */
    fun freeDays(days: Map<LocalDate, Boolean>, today: LocalDate): Set<LocalDate> {
        val worked = days.filterValues { it }.keys.map(::weekOf).toSet()
        return days.filter { (day, shift) -> !shift && day.isAfter(today) && weekOf(day) in worked }.keys
    }

    private val shortDay = DateTimeFormatter.ofPattern("EEE d", Locale.ITALIAN)

    /** Il primo nome di una stazione, per confrontare andata e ritorno ("Roma Termini" e "Roma T." sono Roma). */
    private fun place(name: String?): String? = name?.trim()?.lowercase(Locale.ITALIAN)
        ?.split(' ', '-', '.')?.firstOrNull { it.length >= 3 }

    /**
     * Andata e ritorno (idea 9): per ogni treno il primo che dopo, entro [RETURN_DAYS] giorni, fa la strada al
     * contrario. Chiave = eventId e inizio dell'andata, valore = "↩ ritorno dom 7" (o "↩ ritorno domani").
     */
    fun returnTrips(events: List<CalendarEvent>, today: LocalDate, zone: ZoneId): Map<Pair<Long, Long>, String> {
        val trains = events.filter { it.trip != null && it.trip.from != null && !it.cancelled }.distinctBy { it.eventId to it.begin }.sortedBy { it.begin }
        val out = HashMap<Pair<Long, Long>, String>()
        trains.forEachIndexed { i, go ->
            val from = place(go.trip!!.from) ?: return@forEachIndexed
            val to = place(go.trip.to) ?: return@forEachIndexed
            if (from == to) return@forEachIndexed
            val back = trains.drop(i + 1).firstOrNull { b ->
                b.begin >= go.end && b.begin - go.end <= RETURN_DAYS * 86_400_000L &&
                    place(b.trip!!.from) == to && place(b.trip.to) == from
            } ?: return@forEachIndexed
            val day = Instant.ofEpochMilli(back.begin).atZone(zone).toLocalDate()
            val label = when (day) {
                Instant.ofEpochMilli(go.begin).atZone(zone).toLocalDate() -> "in giornata"
                today -> "oggi"
                today.plusDays(1) -> "domani"
                else -> day.format(shortDay).replace(".", "")
            }
            out[go.eventId to go.begin] = "↩︎ ritorno $label"
        }
        return out
    }

    const val RETURN_DAYS = 30L
}

/** Le due pillole dell'Agenda (idee 86 e 87): quando compaiono. Logica pura. */
internal object AgendaPills {
    /** Da quante righe lontano da OGGI compare «Oggi». */
    const val FAR_ROWS = 12

    /** «Oggi ↑» scorrendo lontano nel futuro, «Oggi ↓» lontano nel passato; null vicino a OGGI. */
    fun today(firstVisible: Int, nowItem: Int?): String? = when {
        nowItem == null -> null
        firstVisible > nowItem + FAR_ROWS -> "Oggi ↑"
        firstVisible < nowItem - FAR_ROWS -> "Oggi ↓"
        else -> null
    }

    /** Le righe nuove ancora sopra lo schermo: «↑ 2 nuove» finché non si vedono. */
    fun newAbove(newItems: List<Int>, firstVisible: Int): List<Int> = newItems.filter { it < firstVisible }.sorted()

    /**
     * Nella vista mese: «← Oggi» guardando un mese dopo quello di adesso (oggi sta a sinistra), «Oggi →» guardando
     * un mese prima; null sul mese di adesso (Antonio, 2026-12-07).
     */
    fun todayMonth(shown: java.time.YearMonth, now: java.time.YearMonth): String? = when {
        shown.isAfter(now) -> "← Oggi"
        shown.isBefore(now) -> "Oggi →"
        else -> null
    }

    fun newLabel(count: Int): String = if (count == 1) "↑ 1 nuova" else "↑ $count nuove"
}
