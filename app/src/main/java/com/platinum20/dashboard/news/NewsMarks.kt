package com.platinum20.dashboard.news

/**
 * I segni davanti alla fonte di una notizia (versione 4 delle scelte del 1 dicembre): il tema («Sport»), «Opinione»,
 * «⌖ Bari» per le notizie di qui, «▶ video», «salvata», e se è in diretta (in blu, il colore di adesso). Tutto
 * dal titolo e dall'indirizzo, niente rete. Pura, per i test.
 */
object NewsMarks {
    private val liveRx = Regex("""\b(diretta|live)\b""", RegexOption.IGNORE_CASE)
    private val opinionPath = listOf("/opinion", "/commenti", "/commento", "/editorial", "/blog/", "/idee/", "/punti-di-vista")
    private val localRx = Regex("""\b(Bari|barese|Puglia|pugliese)\b""")
    private val topics = listOf(
        listOf("sport", "calcio") to "Sport",
        listOf("politica") to "Politica",
        listOf("economia", "finanza") to "Economia",
        listOf("tecnologia", "tech", "scienza-tecnica", "tecnologie") to "Tecnologia",
        listOf("scienza", "scienze") to "Scienza",
        listOf("cultura", "spettacolo", "spettacoli", "musica", "cinema") to "Cultura",
        listOf("esteri", "mondo", "world") to "Esteri",
        listOf("cronaca") to "Cronaca",
        listOf("salute") to "Salute",
    )

    fun live(item: NewsItem): Boolean =
        liveRx.containsMatchIn(item.title) || "/diretta" in item.link || "-live-" in item.link

    fun opinion(item: NewsItem): Boolean =
        opinionPath.any { it in item.link.lowercase() } || item.title.trim().startsWith("Opinione", ignoreCase = true)

    /** La città o la regione, se la notizia è di qui; null se no. */
    fun local(item: NewsItem): String? =
        localRx.find(item.title)?.value?.let { if (it.startsWith("Bari") || it == "barese") "Bari" else "Puglia" }

    /** Il tema dalla sezione dell'indirizzo ("/sport/…" → "Sport"); null se non si capisce. */
    fun topic(item: NewsItem): String? {
        val path = runCatching { java.net.URI(item.link.trim()).path }.getOrNull().orEmpty().lowercase()
        val segments = path.split('/').filter { it.isNotBlank() }.dropLast(1)
        return topics.firstOrNull { (keys, _) -> segments.any { it in keys } }?.second
    }

    fun video(item: NewsItem): Boolean {
        val l = item.link.lowercase()
        return "/video/" in l || "/video-" in l || item.title.trim().startsWith("VIDEO", ignoreCase = false)
    }

    /** Le parole davanti alla fonte, nell'ordine: Opinione o tema, ⌖ luogo, ▶ video, salvata. */
    fun words(item: NewsItem, saved: Boolean = false): List<String> = listOfNotNull(
        if (opinion(item)) "Opinione" else topic(item),
        local(item)?.let { "⌖ $it" },
        "▶ video".takeIf { video(item) },
        SAVED.takeIf { saved },
    )

    const val LIVE = "● diretta"

    /** La parola che nella riga diventa il segnalibro. */
    const val SAVED = "salvata"
}
