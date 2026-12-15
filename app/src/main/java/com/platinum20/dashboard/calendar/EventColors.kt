package com.platinum20.dashboard.calendar

/**
 * I colori di un evento, scelti toccando il pallino nella sua pagina (Antonio 2026-12-06). Pura, per i test.
 *
 * Google vuole una delle sue chiavi ("1".."11", tabella Colors del telefono), se no il colore non arriva al
 * sito e al prossimo giro di sync torna com'era; i calendari solo sul telefono prendono il colore scritto.
 */
object EventColors {
    /** Un colore che si può dare: [key] = la chiave del calendario (null = colore scritto e basta). */
    data class Choice(val name: String, val argb: Int, val key: String? = null)

    /**
     * Gli 11 colori di Google, LA fila di colori di tutta l'app (eventi, note, colore e sfondo del testo), in ordine
     * d'arcobaleno (Antonio 2026-12-15): rosso, arancio, giallo, verdi, blu, viola, rosa, grigio per ultimo.
     */
    val DEFAULT: List<Choice> = listOf(
        Choice("Pomodoro", 0xFFD50000.toInt()),
        Choice("Mandarino", 0xFFF4511E.toInt()),
        Choice("Banana", 0xFFF6BF26.toInt()),
        Choice("Salvia", 0xFF33B679.toInt()),
        Choice("Basilico", 0xFF0B8043.toInt()),
        Choice("Pavone", 0xFF039BE5.toInt()),
        Choice("Mirtillo", 0xFF3F51B5.toInt()),
        Choice("Lavanda", 0xFF7986CB.toInt()),
        Choice("Uva", 0xFF8E24AA.toInt()),
        Choice("Fenicottero", 0xFFE67C73.toInt()),
        Choice("Grafite", 0xFF616161.toInt()),
    )

    /** Le chiavi di Google Calendar e il loro nome. */
    private val GOOGLE_KEYS = mapOf(
        "1" to "Lavanda", "2" to "Salvia", "3" to "Uva", "4" to "Fenicottero", "5" to "Banana", "6" to "Mandarino",
        "7" to "Pavone", "8" to "Grafite", "9" to "Mirtillo", "10" to "Basilico", "11" to "Pomodoro",
    )

    /**
     * I colori da mostrare, sempre tutti gli 11: quelli che il calendario dichiara ([offered] = chiave → colore) con la
     * loro chiave e il nome giusto, e i nostri per i nomi che mancano, scritti a mano (Antonio 2026-12-07: il suo
     * calendario ne dichiarava solo 5 e il fumetto mostrava solo quelli).
     */
    fun palette(offered: List<Pair<String, Int>>, google: Boolean): List<Choice> {
        val order = DEFAULT.map { it.name }
        val own = offered.map { (key, argb) ->
            val name = (if (google) GOOGLE_KEYS[key] else null) ?: nearest(argb).name
            Choice(name, argb or 0xFF000000.toInt(), key)
        }.distinctBy { it.key }.distinctBy { it.name }
        val missing = DEFAULT.filter { d -> own.none { it.name == d.name } }
        return (own + missing).sortedBy { c -> order.indexOf(c.name).let { if (it < 0) order.size else it } }
    }

    /** Il colore di adesso fra quelli offerti: per chiave se c'è, se no per colore scritto; null = quello del calendario. */
    fun current(palette: List<Choice>, key: String?, eventColor: Int): Choice? =
        if (!key.isNullOrBlank()) palette.firstOrNull { it.key == key }
        else if (eventColor != 0) palette.firstOrNull { it.argb or 0xFF000000.toInt() == eventColor or 0xFF000000.toInt() }
        else null

    /** Toccare il colore che c'è già lo toglie (torna quello del calendario), un altro lo mette. */
    fun pick(now: Choice?, tapped: Choice): Choice? = if (now == tapped) null else tapped

    /** Il nostro colore più vicino, per dare un nome a quelli di altri calendari (Samsung, Exchange). */
    internal fun nearest(argb: Int): Choice = DEFAULT.minBy { d ->
        val dr = (d.argb shr 16 and 0xFF) - (argb shr 16 and 0xFF)
        val dg = (d.argb shr 8 and 0xFF) - (argb shr 8 and 0xFF)
        val db = (d.argb and 0xFF) - (argb and 0xFF)
        dr * dr + dg * dg + db * db
    }
}
