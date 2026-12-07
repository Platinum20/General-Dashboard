package com.platinum20.dashboard.ui.screens

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ln

/**
 * Il tempo che si vede nell'Agenda (Antonio, 2026-12-07, proposta C): ci sono tutti i giorni, anche vuoti, e lo
 * spazio fra le cose e l'altezza di ogni evento crescono col tempo, in scala logaritmica: un'ora è un filo, un
 * giorno un po' di più, una settimana non riempie lo schermo. Logica pura.
 */
internal object AgendaScale {

    /** Quanti dp vale la prima ora: 1 h = 16, 3 h = 32, un giorno ≈ 75, una settimana ≈ 119. */
    const val HOUR_DP = 16f

    /** Lo spazio per [minutes] minuti: [HOUR_DP] × log2(1 + ore). Zero o meno = niente spazio. */
    fun dp(minutes: Long): Float =
        if (minutes <= 0) 0f else (HOUR_DP * ln(1.0 + minutes / 60.0) / ln(2.0)).toFloat()

    /** La riga di un giorno vuoto: si disegna come un giorno, con «libero» accanto, e nient'altro. */
    fun emptyKey(day: LocalDate) = "empty:${day.toEpochDay()}"

    /**
     * I giorni da oggi in avanti con in mezzo anche quelli vuoti: ognuno con una riga sola, il giorno vuoto.
     * Il passato, gli scaduti e le cose senza data restano come sono.
     */
    fun withEmptyDays(groups: List<DueDay>, today: LocalDate): List<DueDay> {
        val out = ArrayList<DueDay>(groups.size)
        var previous: LocalDate? = null
        for (g in groups) {
            val day = g.day
            if (!g.past && !g.late && day != null && !day.isBefore(today)) {
                var d = previous?.plusDays(1)
                while (d != null && d.isBefore(day)) {
                    out += DueDay(d, late = false, rows = listOf(DueRow(emptyKey(d), d, at = 0L, emptyDay = true)))
                    d = d.plusDays(1)
                }
                previous = day
            }
            out += g
        }
        return out
    }

    /**
     * Lo spazio prima di una riga: [aboveDay] sopra il nome del giorno (la sera e la notte del giorno prima),
     * [before] fra il nome del giorno o la riga prima e questa. [dashed]: sopra c'è un giorno vuoto.
     */
    data class Gap(val aboveDay: Float = 0f, val before: Float = 0f, val dashed: Boolean = false)

    /**
     * Gli spazi di ogni riga, per chiave, da oggi in avanti. Si segue un orologio: il nome di un giorno lo porta
     * alla mezzanotte, un evento alla sua fine, un promemoria con l'ora alla sua ora; le cose di tutto il giorno
     * non lo muovono. Un evento lungo lo porta al suo inizio (la «Fine» arriva giorni dopo).
     */
    fun gaps(groups: List<DueDay>, today: LocalDate, zone: ZoneId): Map<String, Gap> {
        val out = HashMap<String, Gap>()
        var clock: Long? = null
        var afterEmpty = false
        for (g in groups) {
            val day = g.day
            if (g.past || g.late || day == null || day.isBefore(today)) continue
            val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
            val above = clock?.let { dp((dayStart - it) / 60_000L) } ?: 0f
            clock = maxOf(clock ?: dayStart, dayStart)
            g.rows.forEachIndexed { i, r ->
                var start: Long? = null
                var until: Long? = null
                val e = r.event
                val t = r.task
                when {
                    e != null && !e.allDay && e.isLong() -> { start = if (r.endOf) e.end else e.begin; until = start }
                    e != null && !e.allDay -> { start = e.begin; until = e.end }
                    t != null && !t.allDay && r.overdueFrom == null -> t.dueAt?.let { start = it; until = it }
                }
                val before = start?.let { dp((it - clock!!) / 60_000L) } ?: 0f
                until?.let { clock = maxOf(clock!!, it) }
                if (i == 0 || before > 0f) out[r.key] = Gap(if (i == 0) above else 0f, before, i == 0 && afterEmpty)
            }
            afterEmpty = g.rows.all { it.emptyDay }
        }
        return out
    }
}
