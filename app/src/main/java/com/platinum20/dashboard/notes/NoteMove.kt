package com.platinum20.dashboard.notes

/**
 * Spostare righe e blocchi tenendoli premuti (Antonio 2026-12-15): la riga va dove sta la lineetta blu, con le sue
 * sotto-voci; di lato cambia livello (sotto-voce o fuori). Un blocco (tabella, colonne, foto…) si sposta tutto intero.
 * Funzioni pure.
 */
object NoteMove {
    /** Le righe che si muovono insieme a quella [index]: un blocco intero, una voce con le sue sotto-voci, o la riga sola. */
    fun span(text: String, index: Int): IntRange {
        val lines = NoteLines.parse(text)
        val l = lines.getOrNull(index) ?: return index..index
        if (l.isBlock) {
            val b = NoteLines.blocks(text).firstOrNull { l.start >= it.first && l.start <= it.last } ?: return index..index
            val first = lines.indexOfFirst { it.start >= b.first }.takeIf { it >= 0 } ?: index
            val last = lines.indexOfLast { it.start <= b.last }.takeIf { it >= first } ?: index
            return first..last
        }
        if (l.isList) return index..(index + NoteLines.childCount(text, index))
        return index..index
    }

    /** La riga sopra il posto [before] senza contare quelle che si spostano; null = in cima. */
    private fun above(span: IntRange, before: Int): Int? = (before - 1 downTo 0).firstOrNull { it !in span }

    /** I livelli possibili per [span] messo prima della riga [before]: una voce può stare al massimo un livello sotto quella sopra. */
    fun levels(text: String, span: IntRange, before: Int): IntRange {
        val lines = NoteLines.parse(text)
        val first = lines.getOrNull(span.first) ?: return 0..0
        if (!first.isList) return 0..0
        val up = above(span, before)?.let { lines.getOrNull(it) }
        val max = if (up != null && up.isList) minOf(NoteLines.MAX_LEVEL, up.level + 1) else 0
        return 0..max
    }

    /** Non si muove niente: stesso posto e stesso livello. */
    fun same(text: String, span: IntRange, before: Int, level: Int?): Boolean {
        val placeSame = before in span.first..(span.last + 1)
        val first = NoteLines.parse(text).getOrNull(span.first)
        return placeSame && (level == null || first == null || !first.isList || first.level == level)
    }

    /**
     * Le righe [span] prima della riga [before] (numerata nel testo di adesso; uguale al numero delle righe = in fondo).
     * [level] = il livello della prima voce (le sotto-voci la seguono); null = come prima. Il cursore va all'inizio della riga spostata.
     */
    fun move(text: String, span: IntRange, before: Int, level: Int?): NoteLines.Edit {
        val all = text.split('\n')
        if (span.first !in all.indices || span.last !in all.indices) return NoteLines.Edit(text, 0)
        val parsed = NoteLines.parse(text)
        var moving = all.subList(span.first, span.last + 1).toList()
        val first = parsed.getOrNull(span.first)
        if (level != null && first != null && first.isList) {
            val delta = level - first.level
            if (delta != 0) moving = moving.mapIndexed { i, s ->
                val p = parsed.getOrNull(span.first + i)
                if (p == null || !p.isList) s
                else NoteLines.INDENT.repeat((p.level + delta).coerceIn(0, NoteLines.MAX_LEVEL)) + s.trimStart(' ', '\t')
            }
        }
        val rest = all.filterIndexed { i, _ -> i !in span }
        val at = when {
            before <= span.first -> before
            before > span.last -> before - (span.last - span.first + 1)
            else -> span.first
        }.coerceIn(0, rest.size)
        val out = rest.subList(0, at) + moving + rest.subList(at, rest.size)
        val joined = out.joinToString("\n")
        val cursor = out.take(at).sumOf { it.length + 1 }.coerceAtMost(joined.length)
        val e = NoteLines.renumber(NoteLines.Edit(joined, cursor))
        return NoteLines.Edit(e.text, NoteLines.outOfPrefix(e.text, e.start))
    }

    /** Il posto più vicino al dito [y]: l'indice in [tops] (il bordo alto di ogni riga), o tops.size = dopo l'ultima ([bottom]). */
    fun nearest(tops: List<Float>, bottom: Float, y: Float): Int {
        if (tops.isEmpty()) return 0
        val gaps = tops + bottom
        return gaps.indices.minBy { kotlin.math.abs(gaps[it] - y) }
    }
}
