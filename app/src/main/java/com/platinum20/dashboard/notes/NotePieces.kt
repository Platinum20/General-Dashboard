package com.platinum20.dashboard.notes

/**
 * La nota a pezzi (2026-12-09, editor rifatto da capo): il testo scritto si divide in pezzi di testo (righe, liste,
 * titoli: ognuno è un campo suo) e pezzi-blocco (tabella, colonne, bacheca, foto, blocchi dell'app…: disegnati per
 * davvero, non righe nascoste sotto un disegno). Prima tutta la nota era un campo solo e i blocchi righe invisibili:
 * cursore dentro i blocchi, bordi storti, maniglie fuori posto, pagina che saltava. Il testo salvato resta lo stesso.
 * Funzioni pure.
 */
object NotePieces {
    /**
     * Un pezzo: [start]..[end] nel testo (fine esclusa, senza il "\n" che lo separa dal prossimo). [virtual] = la riga
     * vuota sotto un blocco che chiude la nota: non c'è ancora nel testo, scrivendoci arriva con il suo "\n".
     */
    data class Piece(val start: Int, val end: Int, val block: Boolean, val virtual: Boolean = false) {
        val length: Int get() = end - start
    }

    fun split(text: String): List<Piece> {
        val out = mutableListOf<Piece>()
        var pos = 0
        NoteLines.blocks(text).sortedBy { it.first }.forEach { b ->
            if (b.first < pos) return@forEach
            if (b.first > pos) out += Piece(pos, b.first - 1, block = false)
            out += Piece(b.first, b.last, block = true)
            pos = b.last + 1
        }
        if (pos <= text.length) out += Piece(pos, text.length, block = false)
        else out += Piece(text.length, text.length, block = false, virtual = true)
        return out
    }

    /** Il testo di un pezzo di testo. */
    fun textOf(text: String, p: Piece): String = if (p.virtual) "" else text.substring(p.start, p.end)

    /** Il testo intero con il pezzo [p] cambiato in [local]. */
    fun replace(text: String, p: Piece, local: String): String = when {
        p.virtual && local.isEmpty() -> text
        p.virtual -> text + "\n" + local
        else -> text.substring(0, p.start) + local + text.substring(p.end)
    }

    /** Da un punto nel pezzo a un punto nel testo intero (dopo [replace]). */
    fun toGlobal(p: Piece, local: Int): Int = if (p.virtual) (if (local == 0) p.start else p.start + 1 + local) else p.start + local

    /** Da un punto nel testo intero al punto nel pezzo; null se non ci sta. */
    fun toLocal(p: Piece, global: Int): Int? = when {
        p.block -> null
        p.virtual -> if (global == p.start) 0 else null
        global in p.start..p.end -> global - p.start
        else -> null
    }

    /** Il pezzo di testo in cui sta [global] (il cursore); se cade in un blocco, quello di testo subito dopo. */
    fun textAt(pieces: List<Piece>, global: Int): Int {
        pieces.forEachIndexed { i, p -> if (!p.block && toLocal(p, global) != null) return i }
        val after = pieces.indexOfFirst { !it.block && it.start >= global }
        return if (after >= 0) after else pieces.indexOfLast { !it.block }
    }

    /** Il blocco subito sopra il pezzo di testo [i], se c'è (Indietro all'inizio del pezzo lo accende e poi lo toglie). */
    fun blockAbove(pieces: List<Piece>, i: Int): Piece? = pieces.getOrNull(i - 1)?.takeIf { it.block }

    /** Il testo senza il blocco [b] e il suo "\n"; il cursore va dove cominciava. */
    fun removeBlock(text: String, b: Piece): NoteLines.Edit {
        var from = b.start
        var to = b.end
        if (to < text.length) to++ else if (from > 0) from--
        return NoteLines.Edit(text.removeRange(from, to), from.coerceAtMost(text.length - (to - from)))
    }

    /**
     * Una riga vuota sopra o sotto il blocco [b] (2026-12-14, Antonio: fra due blocchi non si poteva scrivere): il
     * cursore va nella riga nuova.
     */
    fun newLine(text: String, b: Piece, below: Boolean): NoteLines.Edit =
        if (below) NoteLines.Edit(text.substring(0, b.end) + "\n" + text.substring(b.end), b.end + 1)
        else NoteLines.Edit(text.substring(0, b.start) + "\n" + text.substring(b.start), b.start)

    /**
     * Sposta il blocco [b] su o giù di un posto: scambia il blocco con la riga (o il blocco intero) accanto. Null = è già
     * in cima o in fondo.
     */
    fun moveBlock(text: String, b: Piece, up: Boolean): NoteLines.Edit? {
        val pieces = split(text)
        val me = text.substring(b.start, b.end)
        if (up) {
            if (b.start == 0) return null
            val above = NoteLines.lineAt(text, b.start - 1)
            val other = pieces.firstOrNull { it.block && above.start in it.start..it.end }?.let { it.start until it.end } ?: (above.start until above.end)
            val them = text.substring(other.first, other.last + 1)
            val t = text.substring(0, other.first) + me + "\n" + them + text.substring(b.end)
            return NoteLines.Edit(t, other.first)
        }
        if (b.end >= text.length) return null
        val below = NoteLines.lineAt(text, b.end + 1)
        val other = pieces.firstOrNull { it.block && below.start in it.start..it.end }?.let { it.start until it.end } ?: (below.start until below.end)
        val them = text.substring(other.first, other.last + 1)
        val t = text.substring(0, b.start) + them + "\n" + me + text.substring(other.last + 1)
        return NoteLines.Edit(t, b.start + them.length + 1)
    }
}
