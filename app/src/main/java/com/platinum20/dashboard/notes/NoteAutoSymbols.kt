package com.platinum20.dashboard.notes

/**
 * I simboli che si fanno da soli mentre scrivi (idea Notion 11, Antonio 2026-12-08): -> diventa →, <- diventa ←,
 * 1/2 diventa ½, 3x2 diventa 3×2. Tutto puro: guarda solo l'ultima lettera scritta. Il tasto indietro subito dopo
 * rimette com'era ([undo]). Si spegne in Impostazioni › Note.
 */
object NoteAutoSymbols {
    /** Una sostituzione appena fatta: [symbol] sta in [start], il cursore era in [end]; [original] è quello scritto. */
    data class Done(val start: Int, val symbol: Char, val original: String, val end: Int)

    data class Result(val text: String, val cursor: Int, val done: Done)

    private val fractions = mapOf("1/2" to '½', "1/4" to '¼', "3/4" to '¾', "1/3" to '⅓', "2/3" to '⅔')
    private val fractionRx = Regex("""(?<![\d/\p{L}.,])(1/2|1/4|3/4|1/3|2/3)$""")
    private val timesRx = Regex("""(?<![\p{L}\d.,])\d{1,4}[xX]\d$""")

    /**
     * [old] → [new] con una lettera sola scritta prima di [cursor]: se così si completa un simbolo, il testo nuovo e
     * dove va il cursore. Null = niente da fare.
     */
    fun fix(old: String, new: String, cursor: Int): Result? {
        if (new.length != old.length + 1 || cursor < 1 || cursor > new.length) return null
        if (new.removeRange(cursor - 1, cursor) != old) return null
        val before = new.substring(0, cursor)
        // Dentro un indirizzo o un link: le lettere restano come sono.
        val word = before.substring(before.indexOfLast { it.isWhitespace() } + 1)
        if ("://" in word || "](" in word || "`" in word) return null
        val typed = before.last()
        fun swap(from: Int, length: Int, symbol: Char, original: String): Result {
            val text = new.substring(0, from) + symbol + new.substring(from + length)
            val end = cursor - length + 1
            return Result(text, end, Done(from, symbol, original, end))
        }
        when {
            before.endsWith("->") && !before.endsWith("<->") -> return swap(cursor - 2, 2, '→', "->")
            before.endsWith("←>") -> return swap(cursor - 2, 2, '↔', "<->")
            before.endsWith("<-") -> return swap(cursor - 2, 2, '←', "<-")
            typed.isDigit() && timesRx.containsMatchIn(before) -> return swap(cursor - 2, 1, '×', before[cursor - 2].toString())
            !typed.isDigit() && typed != '/' -> {
                val head = before.dropLast(1)
                val m = fractionRx.find(head) ?: return null
                val symbol = fractions[m.value] ?: return null
                val text = new.substring(0, m.range.first) + symbol + new.substring(m.range.last + 1)
                val end = cursor - m.value.length + 1
                return Result(text, end, Done(m.range.first, symbol, m.value, end))
            }
        }
        return null
    }

    /**
     * Il tasto indietro subito dopo una sostituzione [done]: rimette quello che avevi scritto. Null = è un'altra modifica.
     */
    fun undo(done: Done, old: String, new: String, cursor: Int): Pair<String, Int>? {
        if (new.length != old.length - 1 || cursor != done.end - 1) return null
        if (old.removeRange(cursor, cursor + 1) != new) return null
        return when {
            // Cancellato proprio il simbolo (→): torna "->".
            cursor == done.start && old.getOrNull(cursor) == done.symbol ->
                (new.substring(0, cursor) + done.original + new.substring(cursor)) to cursor + done.original.length
            // Cancellata la lettera dopo il simbolo (lo spazio dopo ½): torna "1/2".
            done.start < cursor && new.getOrNull(done.start) == done.symbol ->
                (new.substring(0, done.start) + done.original + new.substring(done.start + 1)) to cursor + done.original.length - 1
            else -> null
        }
    }
}
