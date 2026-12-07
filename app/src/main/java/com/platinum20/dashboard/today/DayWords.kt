package com.platinum20.dashboard.today

import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * La regola unica per dire un giorno (revisione congrua 53): oggi/ieri/domani a parole, entro sei giorni
 * il nome del giorno («giovedì»), più in là «3 dic», l'anno solo se è un altro. Pura.
 */
object DayWords {
    fun day(day: LocalDate, today: LocalDate): String {
        val diff = ChronoUnit.DAYS.between(today, day)
        return when {
            diff == 0L -> "oggi"
            diff == 1L -> "domani"
            diff == -1L -> "ieri"
            diff in -6..6 -> day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ITALIAN)
            else -> short(day, today)
        }
    }

    /** «3 dic», «3 dic 2025» se l'anno non è quello di oggi. */
    fun short(day: LocalDate, today: LocalDate): String =
        "${day.dayOfMonth} " + day.month.getDisplayName(TextStyle.SHORT, Locale.ITALIAN).removeSuffix(".") +
            if (day.year != today.year) " ${day.year}" else ""

    /** Come [day], con l'ora «9:30» quando c'è. */
    fun at(at: java.time.LocalDateTime, today: LocalDate): String = day(at.toLocalDate(), today) + " alle " + "%02d:%02d".format(at.hour, at.minute)

    fun cap(s: String): String = s.replaceFirstChar { it.uppercase() }
}
