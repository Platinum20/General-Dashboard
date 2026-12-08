package com.platinum20.dashboard.notes

/**
 * Il blocco sincronizzato (idee da Notion, Antonio 2026-12-08): un pezzo di nota che vive in più note insieme. Nel testo
 * sta fra due righe-segno, `[⇄](blocco:ID)` e `[⇄ fine](blocco:ID)`; quando una nota si salva, le righe fra i due
 * segni vanno uguali in ogni altra nota con lo stesso blocco. Le spunte restano di ogni nota: una voce fatta qui non
 * diventa fatta là. Funzioni pure, provate nei test.
 */
object SyncBlocks {
    const val SCHEME = "blocco:"
    private val startRx = Regex("""^\[⇄]\(blocco:(\d+)\)\s*$""")
    private val endRx = Regex("""^\[⇄ fine]\(blocco:(\d+)\)\s*$""")
    private val checkRx = Regex("""^(\s*)\[[ xX\-]?](?= |$)""")

    fun startLine(id: Long) = "[⇄]($SCHEME$id)"
    fun endLine(id: Long) = "[⇄ fine]($SCHEME$id)"

    fun isMarker(line: String): Boolean = startRx.matches(line) || endRx.matches(line)
    fun isStart(line: String): Boolean = startRx.matches(line)
    fun idOf(line: String): Long? = (startRx.find(line) ?: endRx.find(line))?.groupValues?.get(1)?.toLongOrNull()

    /** Un blocco: le righe (indici) del segno d'inizio e di quello di fine. */
    data class Block(val id: Long, val start: Int, val end: Int)

    /** I blocchi con inizio e fine, in ordine; un segno senza il suo compagno non conta. */
    fun blocks(text: String): List<Block> {
        val lines = text.split('\n')
        val out = mutableListOf<Block>()
        var open: Pair<Long, Int>? = null
        lines.forEachIndexed { i, l ->
            startRx.find(l)?.let { m -> open = m.groupValues[1].toLong() to i; return@forEachIndexed }
            endRx.find(l)?.let { m ->
                val o = open
                if (o != null && o.first == m.groupValues[1].toLong() && out.none { it.id == o.first }) out += Block(o.first, o.second, i)
                open = null
            }
        }
        return out
    }

    fun ids(text: String): Set<Long> = if (!text.contains(SCHEME)) emptySet() else blocks(text).map { it.id }.toSet()

    /** Le righe dentro ogni blocco. */
    fun contents(text: String): Map<Long, List<String>> {
        val lines = text.split('\n')
        return blocks(text).associate { b -> b.id to lines.subList(b.start + 1, b.end).toList() }
    }

    /** Tutti i blocchi di tutte le note (per "@"): il primo trovato vince. */
    fun all(texts: List<String>): Map<Long, List<String>> {
        val out = LinkedHashMap<Long, List<String>>()
        texts.forEach { t -> contents(t).forEach { (id, c) -> if (id !in out) out[id] = c } }
        return out
    }

    /** Il nome di un blocco: la sua prima riga scritta, senza segni. */
    fun title(lines: List<String>): String = lines.map(NoteLines::plainLine).firstOrNull { it.isNotEmpty() } ?: "Blocco vuoto"

    /** In quante note c'è il blocco [id]. */
    fun count(texts: List<String>, id: Long): Int = texts.count { id in ids(it) }

    /**
     * Il testo di [target] con i blocchi che ha in comune con [source] presi da [source]. Le spunte di [target] restano:
     * una voce con lo stesso testo tiene la sua; una voce nuova arriva da fare.
     */
    fun spread(source: String, target: String): String {
        val from = contents(source)
        if (from.isEmpty()) return target
        val mine = blocks(target).filter { it.id in from }
        if (mine.isEmpty()) return target
        val lines = target.split('\n').toMutableList()
        // Dal fondo, così gli indici di sopra non si spostano.
        mine.sortedByDescending { it.start }.forEach { b ->
            val old = lines.subList(b.start + 1, b.end).toList()
            val done = old.filter { NoteLines.kindOf(it).first == NoteLines.Kind.CHECK }
                .associate { NoteLines.plainLine(it) to NoteLines.kindOf(it).second }
            val fresh = from.getValue(b.id).map { l ->
                if (NoteLines.kindOf(l).first != NoteLines.Kind.CHECK) l
                else withDone(l, done[NoteLines.plainLine(l)] ?: false)
            }
            for (i in b.end - 1 downTo b.start + 1) lines.removeAt(i)
            lines.addAll(b.start + 1, fresh)
        }
        return lines.joinToString("\n")
    }

    private fun withDone(line: String, done: Boolean): String = checkRx.replace(line) { m -> m.groupValues[1] + if (done) "[x]" else "[ ]" }

    /** Le righe da [from] a [to] (intere) diventano un blocco [id]: il segno sopra e quello sotto. */
    fun wrap(text: String, from: Int, to: Int, id: Long): NoteLines.Edit {
        val a = NoteLines.lineAt(text, from.coerceIn(0, text.length))
        val b = NoteLines.lineAt(text, (if (to > from && to > 0 && text.getOrNull(to - 1) == '\n') to - 1 else to).coerceIn(0, text.length))
        val t = text.substring(0, a.start) + startLine(id) + "\n" + text.substring(a.start, b.end) + "\n" + endLine(id) + text.substring(b.end)
        return NoteLines.Edit(t, a.start + startLine(id).length + 1 + (b.end - a.start))
    }

    /** Il blocco [id] con le sue righe [lines] messo sotto la riga di [offset]. */
    fun insert(text: String, offset: Int, id: Long, lines: List<String>): NoteLines.Edit {
        val piece = (listOf(startLine(id)) + lines.ifEmpty { listOf("") } + endLine(id)).joinToString("\n")
        return NoteLines.insertBlock(text, offset, piece)
    }

    /** Il blocco [id] di questa nota torna testo normale: i segni vanno via, le righe restano e non cambiano più con le altre. */
    fun unwrap(text: String, id: Long): String {
        val b = blocks(text).firstOrNull { it.id == id } ?: return text
        val lines = text.split('\n').toMutableList()
        lines.removeAt(b.end)
        lines.removeAt(b.start)
        return lines.joinToString("\n")
    }

    /** Il blocco [id] tolto da questa nota, righe comprese (nelle altre resta). */
    fun remove(text: String, id: Long): String {
        val b = blocks(text).firstOrNull { it.id == id } ?: return text
        val lines = text.split('\n').toMutableList()
        for (i in b.end downTo b.start) lines.removeAt(i)
        return lines.joinToString("\n")
    }

    /** Il testo senza i segni dei blocchi (le righe dentro restano): per condividere, il PDF, la voce. */
    fun strip(text: String): String = if (!text.contains(SCHEME)) text else text.split('\n').filterNot(::isMarker).joinToString("\n")
}
