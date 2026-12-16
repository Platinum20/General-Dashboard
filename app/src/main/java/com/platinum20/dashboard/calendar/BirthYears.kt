package com.platinum20.dashboard.calendar

import android.content.Context

/**
 * L'anno vero di un compleanno o anniversario, tenuto da Canvas per evento. Spostare l'inizio della serie nel
 * calendario non regge: Google rimette la data dei suoi compleanni dopo la sincronizzazione (Antonio, 2026-12-16:
 * "non si salva ancora l'anno"). Gli eventi la cui serie parte già dall'anno vero continuano a valere da soli.
 */
object BirthYears {
    private const val PREFS = "birth_years"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Tutti gli anni scritti, per evento (una lettura sola per una lista di eventi). */
    fun all(context: Context): Map<Long, Int> =
        prefs(context).all.mapNotNull { (k, v) -> k.toLongOrNull()?.let { id -> (v as? Int)?.let { id to it } } }.toMap()

    fun get(context: Context, eventId: Long): Int? =
        prefs(context).getInt(eventId.toString(), 0).takeIf { it > 0 }

    /** [year] null toglie l'anno. Le liste si rileggono subito. */
    fun set(context: Context, eventId: Long, year: Int?) {
        prefs(context).edit().apply { if (year == null) remove(eventId.toString()) else putInt(eventId.toString(), year) }.commit()
        CalendarChanges.bump()
    }

    /** L'inizio della serie da usare per contare gli anni: quello dell'anno scritto, se c'è. */
    fun firstBegin(year: Int?, firstBegin: Long): Long =
        if (year != null && firstBegin != 0L) EventFacts.startInYear(firstBegin, year) else firstBegin
}
