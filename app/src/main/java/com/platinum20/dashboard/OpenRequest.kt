package com.platinum20.dashboard

import android.content.Intent
import com.platinum20.dashboard.ui.screens.ItemKind
import com.platinum20.dashboard.ui.screens.card

/** Cosa aprire quando l'app parte da widget o notifica. */
data class OpenRequest(
    val target: String,
    val url: String = "",
    val source: String = "",
    val title: String = "",
) {
    fun writeTo(intent: Intent) {
        intent.putExtra(EXTRA_TARGET, target)
            .putExtra(EXTRA_URL, url)
            .putExtra(EXTRA_SOURCE, source)
            .putExtra(EXTRA_TITLE, title)
    }

    companion object {
        const val HOME = "home"
        const val WEATHER = "weather"
        const val RECAP = "recap"
        const val ARTICLE = "article"
        const val NOTES = "notes"
        const val MEDIA = "media"
        /** Video, audio o link condiviso da un'altra app (url = indirizzo o content://). */
        const val PLAY = "play"
        const val UPDATES = "updates"
        /** Dai widget: scheda di un promemoria (url = id, source = ItemKind), di un evento (url = "id/inizio/fine"). */
        const val ITEM = "item"
        const val EVENT = "event"
        const val SIM = "sim"
        /** Dal widget Da fare: la pagina intera di Da fare (come toccando la card della Home). */
        const val LATER = "later"
        /** Dal widget Nota: la nota nell'editor (url = id). */
        const val NOTE = "note"
        /** Widget Scrivi e "+" del Calendario: la barra si apre già pronta per scrivere, o in ascolto. */
        const val WRITE = "write"
        const val VOICE = "voice"

        private const val EXTRA_TARGET = "open_target"
        private const val EXTRA_URL = "open_url"
        private const val EXTRA_SOURCE = "open_source"
        private const val EXTRA_TITLE = "open_title"

        fun from(intent: Intent?): OpenRequest? {
            val target = intent?.getStringExtra(EXTRA_TARGET) ?: return null
            return OpenRequest(
                target,
                intent.getStringExtra(EXTRA_URL).orEmpty(),
                intent.getStringExtra(EXTRA_SOURCE).orEmpty(),
                intent.getStringExtra(EXTRA_TITLE).orEmpty(),
            )
        }
    }
}
