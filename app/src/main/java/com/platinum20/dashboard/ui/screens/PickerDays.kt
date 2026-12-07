package com.platinum20.dashboard.ui.screens

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * I conti del fumetto che sceglie giorno e ora ([DayChooser], [TimeChooser]): puri, così si provano senza schermo.
 * Il giorno si sceglie dal calendario del mese ([DayChooser]); qui i nomi brevi che dice il tasto di conferma.
 */
internal object PickerDays {
    /** Fino a quanti giorni da oggi il tasto dice il giorno corto ("Gio 3"); più in là con l'anno. */
    const val CHIP_DAYS = 60

    /** Gli orari veloci sotto le rotelle. */
    val quickTimes: List<LocalTime> = listOf(LocalTime.of(9, 0), LocalTime.of(13, 0), LocalTime.of(18, 0), LocalTime.of(21, 0))

    private val weekday = DateTimeFormatter.ofPattern("EEE d", Locale.ITALIAN)
    private val dayMonth = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ITALIAN)
    private val dayMonthYear = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)
    private val time = DateTimeFormatter.ofPattern("HH:mm")

    fun days(today: LocalDate): List<LocalDate> = (0 until CHIP_DAYS).map { today.plusDays(it.toLong()) }

    /** Il giorno è fra le chip: altrimenti la chip «Altro…» lo mostra già scelto. */
    fun onChips(day: LocalDate, today: LocalDate): Boolean = day in days(today)

    /** "Oggi", "Domani", "Gio 3". */
    /** "Oggi", "Domani", "Gio 3"; dal mese dopo anche il mese: "Ven 1 gen". */
    fun chipLabel(day: LocalDate, today: LocalDate): String = when {
        day == today -> "Oggi"
        day == today.plusDays(1) -> "Domani"
        day.month == today.month && day.year == today.year -> day.format(weekday).cap()
        else -> day.format(dayMonth).cap()
    }

    /** Il chip Inizio/Fine del fumetto Quando: l'ora ("18:30"), o il giorno per tutto il giorno ("Ven 6"). */
    fun chipLabel(at: java.time.LocalDateTime, allDay: Boolean, today: LocalDate): String =
        if (allDay) chipLabel(at.toLocalDate(), today) else at.toLocalTime().format(time)

    /** L'ultima chip: «Altro…», oppure il giorno lontano già scelto ("Lun 4 gen"). */
    fun otherLabel(day: LocalDate, today: LocalDate): String = when {
        onChips(day, today) -> "Altro…"
        day.year == today.year -> day.format(dayMonth).cap()
        else -> day.format(dayMonthYear)
    }

    /** Il tasto di conferma dice cosa si sceglie: "Ven 4 · 18:30", "Domani · 9:00", "Lun 4 gen". */
    fun confirmLabel(day: LocalDate, at: LocalTime?, today: LocalDate): String {
        val d = if (onChips(day, today)) chipLabel(day, today) else otherLabel(day, today)
        return if (at == null) d else "$d · ${at.format(time)}"
    }

    private fun String.cap() = replaceFirstChar { it.uppercase() }.replace(".", "")
}
