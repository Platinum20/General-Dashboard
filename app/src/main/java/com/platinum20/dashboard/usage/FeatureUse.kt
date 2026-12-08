package com.platinum20.dashboard.usage

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Quante volte usi ogni cosa del + della nota (revisione congrua giro 4, proposte 13 e 14). Solo sul telefono, mai
 * mandato da nessuna parte. Serve a due cose: in cima al + le quattro che usi di più («Le tue»), e dopo 30 giorni in
 * Impostazioni › Note quelle mai usate, che puoi togliere dal + (e rimettere).
 */
object FeatureUse {
    private const val PREFS = "feature_use"
    private const val SINCE = "since"
    private const val HIDDEN = "hidden"
    const val DAYS = 30
    const val TOP = 4

    data class State(val counts: Map<String, Int> = emptyMap(), val since: Long = 0L, val hidden: Set<String> = emptySet())

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()
    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val since = p.getLong(SINCE, 0L).takeIf { it > 0 } ?: System.currentTimeMillis().also { p.edit().putLong(SINCE, it).apply() }
        val counts = p.all.filterKeys { it.startsWith("n:") }.mapNotNull { (k, v) -> (v as? Int)?.let { k.removePrefix("n:") to it } }.toMap()
        _state.value = State(counts, since, p.getStringSet(HIDDEN, emptySet()).orEmpty().toSet())
    }

    fun used(context: Context, key: String) {
        init(context)
        val n = (_state.value.counts[key] ?: 0) + 1
        _state.value = _state.value.copy(counts = _state.value.counts + (key to n))
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("n:$key", n).apply()
    }

    fun setHidden(context: Context, key: String, hidden: Boolean) {
        init(context)
        val h = if (hidden) _state.value.hidden + key else _state.value.hidden - key
        _state.value = _state.value.copy(hidden = h)
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(HIDDEN, h).apply()
    }

    /** Pura: le [n] più usate fra [keys] (almeno una volta), dalla più usata; a pari conto l'ordine di [keys]. */
    fun top(keys: List<String>, counts: Map<String, Int>, n: Int = TOP): List<String> =
        keys.filter { (counts[it] ?: 0) > 0 }.sortedByDescending { counts[it] ?: 0 }.take(n)

    /**
     * Pura: quelle che il + mette da parte in «Altre» (giro 5, 12): dopo 30 giorni, mai usate e non tolte a mano.
     * Appena ne usi una conta 1 e torna al suo posto.
     */
    fun asleep(keys: List<String>, st: State, now: Long): List<String> =
        if (!ready(st.since, now)) emptyList() else keys.filter { (st.counts[it] ?: 0) == 0 && it !in st.hidden }

    /** Pura: sono passati i 30 giorni per dire «mai usata». */
    fun ready(since: Long, now: Long): Boolean = since > 0 && now - since >= DAYS * 24L * 60 * 60 * 1000

    /** Pura: la riga sotto il nome in Impostazioni: «usata 12 volte», «mai usata in 30 giorni», «tolta dal +». */
    fun line(count: Int, hidden: Boolean, ready: Boolean): String = when {
        hidden -> "tolta dal +"
        count == 1 -> "usata 1 volta"
        count > 1 -> "usata $count volte"
        ready -> "mai usata in $DAYS giorni · sta in «Altre»"
        else -> "mai usata finora"
    }
}
