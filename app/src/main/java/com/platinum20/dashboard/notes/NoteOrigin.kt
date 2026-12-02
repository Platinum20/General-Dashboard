package com.platinum20.dashboard.notes

/**
 * Le parole in alto nella nota che dicono di chi è e da dove viene (versione 5 delle scelte del 1 dicembre):
 * «appunti dell'evento», «da ANSA», «dal video», «3 versioni». Pura, per i test.
 */
object NoteOrigin {
    private val hosts = listOf(
        "ansa.it" to "da ANSA", "agi.it" to "da AGI", "open.online" to "da Open", "rainews.it" to "da RaiNews",
        "fanpage.it" to "da Fanpage", "internazionale.it" to "da Internazionale",
        "youtube.com" to "dal video", "youtu.be" to "dal video", "spotify.com" to "da Spotify",
    )
    private val linkRx = Regex("""https?://([^/\s)]+)""")

    /** Gli appunti attaccati a un evento o a un'abitudine. */
    fun about(key: String?): String? = when {
        key == null -> null
        key.startsWith("ev:") -> "appunti dell'evento"
        key.startsWith("habit:") -> "appunti dell'abitudine"
        else -> null
    }

    /** Da dove viene: il primo link della nota, se è di una testata o di un video. */
    fun from(text: String): String? {
        val host = linkRx.find(text)?.groupValues?.get(1)?.lowercase()?.removePrefix("www.")?.removePrefix("m.") ?: return null
        return hosts.firstOrNull { (h, _) -> host == h || host.endsWith(".$h") }?.second
    }

    fun versions(n: Int): String? = when {
        n <= 0 -> null
        n == 1 -> "1 versione"
        else -> "$n versioni"
    }
}
