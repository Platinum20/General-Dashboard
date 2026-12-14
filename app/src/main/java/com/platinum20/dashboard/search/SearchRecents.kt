package com.platinum20.dashboard.search

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Le ultime ricerche di Cerca: si usa soprattutto per tornare a cose già viste, quindi sotto il
 * campo vuoto ci sono quelle. Restano solo sul telefono.
 */
object SearchRecents {
    /** Quante se ne tengono: per filtro se ne mostrano al massimo [SHOWN]. */
    const val MAX = 20
    const val SHOWN = 5
    private const val PREFS = "search_recents"
    private const val KEY = "list"
    private const val KEY_OPENED = "opened"
    const val MAX_OPENED = 20
    private lateinit var prefs: SharedPreferences
    private val _list = MutableStateFlow<List<String>>(emptyList())
    val list: StateFlow<List<String>> = _list.asStateFlow()

    /**
     * Una cosa aperta da Cerca (2026-11-26, punto 9): sotto il campo vuoto si torna lì con un tocco.
     * [route] = dove si apre (Routes), [icon] = che tipo di cosa è, per l'icona.
     */
    data class Opened(val title: String, val line: String, val route: String, val icon: String, val at: Long = 0L)

    private val _opened = MutableStateFlow<List<Opened>>(emptyList())
    val opened: StateFlow<List<Opened>> = _opened.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _list.value = prefs.getString(KEY, null)?.split('\n')?.filter { it.isNotBlank() }.orEmpty()
        _opened.value = decode(prefs.getString(KEY_OPENED, null))
    }

    fun open(item: Opened) {
        if (!::prefs.isInitialized) return
        _opened.value = addOpened(_opened.value, item.copy(at = System.currentTimeMillis()))
        prefs.edit().putString(KEY_OPENED, encode(_opened.value)).apply()
    }

    fun forgetOpened(item: Opened) {
        if (!::prefs.isInitialized) return
        _opened.value = _opened.value.filterNot { it.route == item.route }
        prefs.edit().putString(KEY_OPENED, encode(_opened.value)).apply()
    }

    /** Si ricorda la ricerca uscendo da Cerca, col filtro che era aperto: le lettere a metà non contano. */
    fun keep(query: String, filter: String = ALL) {
        if (!::prefs.isInitialized) return
        val next = add(_list.value, query, filter)
        if (next == _list.value) return
        _list.value = next
        prefs.edit().putString(KEY, next.joinToString("\n")).apply()
    }

    /** [entry] = una voce di [list], filtro compreso. */
    fun forget(entry: String) {
        if (!::prefs.isInitialized) return
        _list.value = _list.value.filterNot { queryOf(it).equals(queryOf(entry), ignoreCase = true) }
        prefs.edit().putString(KEY, _list.value.joinToString("\n")).apply()
    }

    /** Il filtro di Cerca che vale per tutto (SearchFilter.ALL). */
    const val ALL = "ALL"

    /**
     * Pura: la più nuova in cima, senza doppioni (anche con maiuscole diverse), al massimo [MAX]. Ogni voce ricorda il
     * filtro aperto (Antonio, 2026-12-07: a campo vuoto Cerca mostra solo quello del filtro): "FILTRO\tparole",
     * senza prefisso = Tutto (anche le voci di prima).
     */
    fun add(list: List<String>, query: String, filter: String = ALL): List<String> {
        val q = query.trim().replace('\n', ' ').replace('\t', ' ')
        if (q.length < 2) return list
        val entry = if (filter == ALL) q else "$filter\t$q"
        return (listOf(entry) + list.filterNot { queryOf(it).equals(q, ignoreCase = true) }).take(MAX)
    }

    /** Pura: le parole di una voce, senza filtro. */
    fun queryOf(entry: String): String = entry.substringAfter('\t')

    /** Pura: il filtro di una voce ([ALL] per le vecchie). */
    fun filterOf(entry: String): String = if ('\t' in entry) entry.substringBefore('\t') else ALL

    /** Pura: la più nuova in cima, una volta sola per pagina, al massimo [MAX_OPENED]. */
    fun addOpened(list: List<Opened>, item: Opened): List<Opened> =
        (listOf(item) + list.filterNot { it.route == item.route }).take(MAX_OPENED)

    fun encode(list: List<Opened>): String = org.json.JSONArray().apply {
        list.forEach { o -> put(org.json.JSONObject().put("t", o.title).put("l", o.line).put("r", o.route).put("i", o.icon).put("a", o.at)) }
    }.toString()

    fun decode(raw: String?): List<Opened> = runCatching {
        val arr = org.json.JSONArray(raw ?: return emptyList())
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Opened(o.optString("t"), o.optString("l"), o.getString("r"), o.optString("i"), o.optLong("a"))
        }.filter { it.icon != "parcel" } // i pacchi non ci sono più (2026-12-14)
    }.getOrDefault(emptyList())

    /**
     * Il giorno a destra di un risultato (versione 5, idea 44): la regola unica di DayWords (giro 2, 2): «oggi», «venerdì» nella settimana
     * intorno, se no «3 dic» (con l'anno se non è questo).
     */
    fun dayLabel(ms: Long, today: java.time.LocalDate, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String {
        val d = java.time.Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
        return com.platinum20.dashboard.today.DayWords.day(d, today)
    }

    /** «aperto oggi», «aperto ieri», «aperto lun 1» (idea 82); null se è passato più di una settimana. */
    fun openedLabel(at: Long, today: java.time.LocalDate, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String? {
        if (at <= 0) return null
        val d = java.time.Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
        if (java.time.temporal.ChronoUnit.DAYS.between(d, today) > 6) return null
        return "aperto " + dayLabel(at, today, zone)
    }
}
