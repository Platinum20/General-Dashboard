package com.platinum20.dashboard.notes

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Lo stato di un pacco detto con cinque parole fisse, uguali nella riga dell'Agenda, nella pagina, in Cerca
 * e nelle notifiche (revisione congrua 45). Pura.
 */
enum class ParcelWord(val label: String) {
    IN_VIAGGIO("In viaggio"),
    IN_CONSEGNA("In consegna oggi"),
    DA_RITIRARE("Da ritirare"),
    CONSEGNATO("Consegnato"),
    PROBLEMA("Problema");

    companion object {
        /** Fermo da questi giorni senza data di arrivo = un problema. */
        const val STILL_DAYS = 5L

        fun of(p: Parcel, delivered: Boolean, today: LocalDate): ParcelWord = when {
            delivered || p.delivered -> CONSEGNATO
            p.pickup != null -> DA_RITIRARE
            p.expected?.isBefore(today) == true -> PROBLEMA
            p.expected == null && p.news?.let { ChronoUnit.DAYS.between(it, today) >= STILL_DAYS } == true -> PROBLEMA
            p.expected == today && !p.returning -> IN_CONSEGNA
            else -> IN_VIAGGIO
        }
    }
}
