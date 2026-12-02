package com.platinum20.dashboard.today

/** Il saluto in cima a Oggi e la riga del meteo di "Adesso". */
object Greeting {
    /** "Buonanotte" fino alle 5, poi "Buongiorno": chi si sveglia presto non si sente dire buonanotte. */
    fun forHour(hour: Int): String = when (hour) {
        in 5..12 -> "Buongiorno"
        in 13..17 -> "Buon pomeriggio"
        in 18..23 -> "Buonasera"
        else -> "Buonanotte"
    }

    /** Spazio che non va a capo: "pioggia 48%" e "22° / 10°" restano su una riga sola. */
    const val NBSP = ' '

    /** Le parti della riga del meteo unite da " · ", senza mai spezzare una parola dal suo numero. */
    fun weatherLine(vararg parts: String?): String =
        parts.filterNotNull().filter { it.isNotBlank() }.joinToString(" · ") { it.replace(' ', NBSP) }

    /** Il titolo della Home (1.402): "Martedì 10", corto perché stia su una riga anche col carattere grande. */
    fun dateTitle(day: java.time.LocalDate): String =
        day.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d", java.util.Locale.ITALIAN))
            .replaceFirstChar { it.uppercase() }

    /**
     * La riga piccola sopra: il saluto e il mese, che il titolo corto non dice ("Buonanotte · novembre"). Con un
     * impegno ancora da venire oggi, al posto del mese quello (idea R3-14): "Buonasera · alle 18:00 Dentista".
     */
    fun subtitle(hour: Int, day: java.time.LocalDate, next: String? = null): String {
        val head = forHour(hour) + " · "
        // Sta in una riga (foto di Antonio, 2 dic: "Turno su Debora e C..."): si taglia a parola intera.
        return head + (next?.let { cutWords(it, SUBTITLE_MAX - head.length) }
            ?: day.month.getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, java.util.Locale.ITALIAN))
    }

    /** Quanto ci sta nella riga sopra il titolo della Home. */
    const val SUBTITLE_MAX = 40

    /** [s] entro [max] caratteri, tagliato all'ultima parola intera con "…". */
    fun cutWords(s: String, max: Int): String {
        if (s.length <= max) return s
        val cut = s.take(max - 1).substringBeforeLast(' ').trimEnd()
        return (if (cut.length < max / 2) s.take(max - 1).trimEnd() else cut) + "…"
    }

    /** Il prossimo impegno di oggi con un'ora, per il saluto: "18:00 Dentista"; null se non c'è. */
    fun nextToday(events: List<com.platinum20.dashboard.calendar.CalendarEvent>, nowMs: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String? {
        val today = java.time.Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val next = events.filter { !it.allDay && !it.cancelled && it.begin > nowMs && java.time.Instant.ofEpochMilli(it.begin).atZone(zone).toLocalDate() == today }
            .minByOrNull { it.begin } ?: return null
        val at = java.time.Instant.ofEpochMilli(next.begin).atZone(zone).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
        return "$at " + com.platinum20.dashboard.ui.screens.RowText.event(next)
    }

}
