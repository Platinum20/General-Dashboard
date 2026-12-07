package com.platinum20.dashboard.notes

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Il colore scelto per le cose dell'Agenda che non stanno nel calendario del telefono (Antonio 2026-12-07: "devo
 * poter cambiare il colore di qualunque cosa in agenda"): Da fare, date, pacchi, abitudini, turni e viaggi.
 * Gli eventi normali tengono il colore nel calendario ([com.platinum20.dashboard.calendar.EventColors]).
 * Chiave → colore ARGB; niente chiave = il colore del tipo.
 */
object ItemColors {
    private const val PREFS = "item_colors"
    private const val KEY = "colors"

    private val _colors = MutableStateFlow<Map<String, Int>>(emptyMap())
    val colors: StateFlow<Map<String, Int>> = _colors.asStateFlow()
    private var appContext: Context? = null

    fun task(id: Long) = "task:$id"
    fun parcel(id: Long) = "parcel:$id"
    fun habit(id: Long) = "habit:$id"
    fun note(id: Long) = "note:$id"
    /** Turni e viaggi: l'id dell'evento in Canvas (i turni hanno id negativi stabili). */
    fun event(id: Long) = "ev:$id"

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        _colors.value = parse(context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))
    }

    fun of(key: String): Int = _colors.value[key] ?: 0

    /** [argb] null = torna il colore del tipo. */
    fun set(context: Context, key: String, argb: Int?) {
        init(context)
        val next = if (argb == null) _colors.value - key else _colors.value + (key to argb)
        _colors.value = next
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putString(KEY, format(next))?.apply()
    }

    /** Pura: "task:1=-16777216;ev:-12=…". Le righe rotte si saltano. */
    internal fun parse(text: String?): Map<String, Int> = text.orEmpty().split(';').mapNotNull { part ->
        val at = part.lastIndexOf('=')
        if (at <= 0) null else part.substring(at + 1).toIntOrNull()?.let { part.substring(0, at) to it }
    }.toMap()

    internal fun format(colors: Map<String, Int>): String = colors.entries.joinToString(";") { "${it.key}=${it.value}" }
}
