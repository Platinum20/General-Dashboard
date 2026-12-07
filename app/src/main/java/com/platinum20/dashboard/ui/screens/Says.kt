package com.platinum20.dashboard.ui.screens

/**
 * Le parole dei tasti lette da TalkBack, una per tasto in tutta l'app (revisione congrua 67): lo stesso tasto
 * dice la stessa cosa nel player, nelle schede e nei video.
 */
object Says {
    const val BACK = "Indietro"
    const val CLOSE = "Chiudi"
    const val MORE = "Altro"
    const val SHARE = "Condividi"
    const val QUEUE = "Coda"
    const val PREVIOUS = "Precedente"
    const val NEXT = "Successivo"
    const val FULLSCREEN = "Schermo intero"
    const val FULLSCREEN_EXIT = "Esci da schermo intero"

    /** La freccia indietro: dove si torna, se si sa. */
    fun backTo(where: String?): String = where?.let { "Torna a $it" } ?: BACK
}
