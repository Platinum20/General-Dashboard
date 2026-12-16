package com.platinum20.dashboard.media.youtube

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Iscrizioni messe dal player: vanno subito anche sul tuo YouTube tramite [YtSync]. */
object YtRatings {
    private val _subscribed = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    /** Iscrizioni cambiate ora dal player, finché YouTube non rimanda la lista dei canali. */
    val subscribed: StateFlow<Map<String, Boolean>> = _subscribed.asStateFlow()

    /**
     * Iscrive o disiscrive dal canale; false se non hai fatto l'accesso a YouTube nell'app.
     * Lo stato cambia subito e torna indietro se YouTube rifiuta ([onFail]).
     */
    fun toggleSubscribe(context: Context, channelId: String, now: Boolean, onFail: () -> Unit): Boolean {
        val next = !now
        if (!YtSync.subscribe(context, channelId, next) { ok ->
                if (!ok) {
                    _subscribed.value = _subscribed.value - channelId
                    onFail()
                }
            }
        ) return false
        _subscribed.value = _subscribed.value + (channelId to next)
        return true
    }

    /** Iscritto o no: prima quello toccato ora, poi la lista dei canali di YouTube. Funzione pura, provata nei test. */
    internal fun isSubscribed(id: String, changed: Map<String, Boolean>, channels: List<YtChannel>?): Boolean =
        changed[id] ?: channels.orEmpty().any { it.id == id }
}
