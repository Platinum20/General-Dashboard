package com.platinum20.dashboard.notes

/**
 * I simboli delle note al posto delle emoji (Antonio, 2026-12-02: "niente emoji, simboli stile Canvas"). Segni
 * semplici a un colore, scritti come testo: prendono il colore dell'inchiostro e stanno nei titoli come prima.
 * ︎ chiede la forma testo a chi altrimenti la disegnerebbe a colori. Pura, per i test.
 */
object NoteSymbols {
    const val NOTE = "✎"
    const val LIST = "☰"
    const val TRIP = "✈︎"
    const val FOOD = "♨︎"
    const val HEALTH = "✚"
    const val HOME = "⌂"
    const val WORK = "▤"
    const val IDEA = "✦"
    const val GIFT = "♥︎"
    const val PIN = "⚑"
    const val GUIDE = "◎"
    const val PLUS = "+"
    const val CALENDAR = "▦"
    const val MUSIC = "♪"
    // Le pagine della guida (2026-12-02): un simbolo per parte dell'app.
    const val TODO = "☐"
    const val NEWS = "▥"
    const val SEARCH = "⌕"
    const val MAIL = "✉\uFE0E"
    const val SIM = "▯"
    /** Il simbolo di "SIM, turni e account" nella guida 1.679: chi ce l'ha ancora vede la stessa icona. */
    const val OLD_SIM = "◐"
    const val WEATHER = "☂\uFE0E"
    /** Le scorciatoie nella guida (era il segno dei widget, tolti: stesso segno per le note già sul telefono). */
    const val SHORTCUT = "▣"
    const val SETTINGS = "⚙\uFE0E"

    /** La fila da scegliere nella bolla "Simbolo". */
    val choices = listOf(NOTE, LIST, TRIP, FOOD, HEALTH, HOME, WORK, IDEA)

    private val all = (choices + listOf(GIFT, PIN, GUIDE, PLUS, CALENDAR, MUSIC, TODO, NEWS, SEARCH, MAIL, SIM, WEATHER, SHORTCUT, SETTINGS, OLD_SIM)).toSet()

    /** Ogni emoji di prima col simbolo che dice la stessa cosa. */
    private val fromEmoji = mapOf(
        "📝" to NOTE, "🛒" to LIST, "🧳" to TRIP, "🍝" to FOOD, "💊" to HEALTH, "🏠" to HOME, "💼" to WORK,
        "💡" to IDEA, "🎁" to GIFT, "📌" to PIN, "🧭" to GUIDE, "✍️" to PLUS, "✍" to PLUS, "➕" to PLUS,
        "📅" to CALENDAR, "🎧" to MUSIC, "📄" to NOTE,
    )

    /** Il simbolo per [mark]: già un simbolo resta, un'emoji nota diventa il suo simbolo, le altre la stellina. */
    fun of(mark: String?): String? {
        val m = mark?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (m in all) return m
        return fromEmoji[m] ?: fromEmoji[m.replace("️", "")] ?: IDEA
    }

    /** I simboli del riquadro "!!" (al posto di 💡 ⚠️ 📌 ❗ ✅ 🔑 📞 ❤️). */
    val callouts = listOf(IDEA, "⚠\uFE0E", PIN, "!", "✓", "✱", "☏", GIFT)

    private val calloutFromEmoji = mapOf(
        "💡" to IDEA, "⚠️" to "⚠\uFE0E", "⚠" to "⚠\uFE0E", "📌" to PIN, "❗" to "!", "✅" to "✓", "🔑" to "✱",
        "📞" to "☏", "❤️" to GIFT, "❤" to GIFT,
    )

    /** Il simbolo da disegnare per il segno scritto dopo "!!": un'emoji di prima diventa il suo simbolo. */
    fun callout(mark: String): String = when {
        mark in callouts -> mark
        else -> calloutFromEmoji[mark] ?: calloutFromEmoji[mark.replace("\uFE0F", "")] ?: IDEA
    }
}
