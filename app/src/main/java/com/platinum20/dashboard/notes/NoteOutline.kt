package com.platinum20.dashboard.notes

/**
 * Sotto-note e indice (idee da Notion, Antonio 2026-12-08): un pezzo scelto della nota diventa una sotto-nota (la prima
 * riga è il titolo, al suo posto resta la riga che la apre) e in fondo alla nota l'indice delle sue sotto-note. Pure.
 */
object NoteOutline {
    /** Il pezzo da spostare: righe intere da [start] a [end], il titolo e il resto. */
    data class Cut(val start: Int, val end: Int, val title: String, val body: String)

    /** Le righe toccate dalla selezione [from]..[to], intere. Null = niente di scritto. */
    fun cut(text: String, from: Int, to: Int): Cut? {
        val a = NoteLines.lineAt(text, from.coerceIn(0, text.length))
        val last = if (to > from && text.getOrNull(to - 1) == '\n') to - 1 else to
        val b = NoteLines.lineAt(text, last.coerceIn(0, text.length))
        if (b.end < a.start) return null
        val lines = text.substring(a.start, b.end).split('\n')
        val first = lines.indexOfFirst { NoteLines.plainLine(it).isNotEmpty() }
        if (first < 0) return null
        val title = NoteLines.plainLine(lines[first])
        val body = lines.drop(first + 1).joinToString("\n").trim('\n')
        return Cut(a.start, b.end, title, body)
    }

    /** Il testo della sotto-nota nuova: titolo e righe, i segni compresi. */
    fun noteText(cut: Cut): String = NoteText.join(cut.title, cut.body)

    /** La nota con al posto del pezzo la riga che apre la sotto-nota [id]. */
    fun replace(text: String, cut: Cut, id: Long): NoteLines.Edit {
        val line = NoteLines.pageLine(cut.title, id)
        val t = text.substring(0, cut.start) + line + text.substring(cut.end)
        return NoteLines.Edit(t, cut.start + line.length)
    }

    /** Le sotto-note di una nota (le righe che aprono una pagina), in ordine, senza doppioni. */
    fun subPages(text: String): List<Long> = NoteLines.parse(text).filter { it.kind == NoteLines.Kind.PAGE }
        .mapNotNull { NoteLines.pageId(text.substring(it.start, it.end)) }.distinct()

    /** La riga sotto il nome di una sotto-nota nell'indice: "3 aperte", "finita" o null (allora quando è cambiata). */
    fun state(text: String): String? {
        val checks = NoteLines.parse(text).filter { it.kind == NoteLines.Kind.CHECK }
        if (checks.isEmpty()) return null
        val open = checks.count { !it.done }
        return when (open) {
            0 -> "finita"
            1 -> "1 aperta"
            else -> "$open aperte"
        }
    }
}
