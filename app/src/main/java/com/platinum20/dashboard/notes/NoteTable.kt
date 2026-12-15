package com.platinum20.dashboard.notes

/**
 * La tabella semplice (1.588): righe "| Nome | Scarpe | Maglia |" una sotto l'altra, la prima fa da intestazione.
 * Nel testo restano così (si copiano ovunque); l'editor le nasconde e ci disegna sopra le caselle, in cui si scrive
 * direttamente come su Notion (1.590).
 */
object NoteTable {
    private val rowRx = Regex("""^\|.*\|\s*$""")

    /** Una nuova tabella (1.590): due per due, vuota; si comincia a scrivere nella prima casella. */
    val NEW: List<List<String>> = listOf(listOf("", ""), listOf("", ""))

    fun isRow(line: String): Boolean = rowRx.matches(line)

    /** Le caselle di una riga, senza gli spazi intorno. */
    fun cells(line: String): List<String> = line.trim().removePrefix("|").removeSuffix("|").split('|').map { it.trim() }

    /** La riga di testo per [cells] ("|" dentro una casella diventa "/"). */
    fun row(cells: List<String>): String = cells.joinToString(" | ", "| ", " |") { it.replace('|', '/').replace('\n', ' ').trim() }

    /** Le righe della tabella che contiene la riga [index] (righe di tabella una dopo l'altra), o null. */
    fun blockAt(text: String, index: Int): IntRange? {
        val lines = NoteLines.parse(text)
        if (lines.getOrNull(index)?.kind != NoteLines.Kind.TABLE) return null
        var a = index
        while (a > 0 && lines[a - 1].kind == NoteLines.Kind.TABLE) a--
        var b = index
        while (b < lines.size - 1 && lines[b + 1].kind == NoteLines.Kind.TABLE) b++
        return a..b
    }

    /** Le caselle di tutta la tabella, righe pareggiate allo stesso numero di colonne. */
    fun grid(text: String, block: IntRange): List<List<String>> {
        val lines = NoteLines.parse(text)
        val rows = block.map { cells(text.substring(lines[it].start, lines[it].end)) }
        val cols = rows.maxOf { it.size }
        return rows.map { it + List(cols - it.size) { "" } }
    }

    /** Il testo con la tabella delle righe [block] sostituita da [grid]; una griglia vuota toglie la tabella. */
    fun replace(text: String, block: IntRange, grid: List<List<String>>): String {
        val all = text.split('\n')
        val rows = grid.filter { it.isNotEmpty() }.map { row(it) }
        return (all.subList(0, block.first) + rows + all.subList(block.last + 1, all.size)).joinToString("\n")
    }

    /** Una tabella nuova sotto la riga di [offset] (o al suo posto, se è vuota); restituisce testo e riga della tabella. */
    fun insert(text: String, offset: Int): Pair<String, Int> {
        val l = NoteLines.lineAt(text, offset.coerceIn(0, text.length))
        val rows = NEW.joinToString("\n") { row(it) }
        return if (text.substring(l.start, l.end).isBlank()) {
            (text.substring(0, l.start) + rows + text.substring(l.end)) to l.index
        } else {
            (text.substring(0, l.end) + "\n" + rows + text.substring(l.end)) to l.index + 1
        }
    }

    /** La casella [r],[c] diventa [value] (senza "|" e a capo, che romperebbero la riga). */
    fun setCell(grid: List<List<String>>, r: Int, c: Int, value: String): List<List<String>> {
        val v = value.replace('|', '/').replace('\n', ' ')
        return grid.mapIndexed { i, row -> if (i == r) row.mapIndexed { j, x -> if (j == c) v else x } else row }
    }

    /** Una riga vuota al posto [at] (0 = in cima). */
    fun addRow(grid: List<List<String>>, at: Int): List<List<String>> {
        val cols = grid.maxOfOrNull { it.size } ?: 1
        return grid.toMutableList().apply { add(at.coerceIn(0, size), List(cols) { "" }) }
    }

    /** Una colonna vuota al posto [at] (0 = a sinistra) in ogni riga. */
    fun addColumn(grid: List<List<String>>, at: Int): List<List<String>> =
        grid.map { row -> row.toMutableList().apply { add(at.coerceIn(0, size), "") } }

    /** Senza la riga [at]; senza righe la tabella se ne va. */
    fun dropRow(grid: List<List<String>>, at: Int): List<List<String>> = grid.filterIndexed { i, _ -> i != at }

    /** Senza la colonna [at]; senza colonne la tabella se ne va. */
    fun dropColumn(grid: List<List<String>>, at: Int): List<List<String>> =
        grid.map { row -> row.filterIndexed { j, _ -> j != at } }.let { g -> if (g.all { it.isEmpty() }) emptyList() else g }

    // ---- Idee Notion, gruppo B (Antonio 2026-12-08): colonne con un tipo, ordine, riga che conta ----

    /**
     * Il tipo di una colonna, scritto davanti al suo titolo e visibile: "☐ Fatto" = spunte, "◷ Quando" = date (vanno in
     * Agenda), "★ Voto" = stelle. Senza segno la colonna è testo. Cancellare il segno la fa tornare testo.
     */
    enum class ColType(val mark: String, val label: String) { TEXT("", "Testo"), CHECK("☐ ", "Spunta"), DATE("◷ ", "Data"), STARS("★ ", "Stelle") }

    fun typeOf(header: String): ColType = ColType.entries.drop(1).firstOrNull { header.trimStart().startsWith(it.mark.trim()) } ?: ColType.TEXT

    /** Il titolo della colonna senza il segno del tipo. */
    fun headerName(header: String): String = typeOf(header).let { t -> if (t == ColType.TEXT) header.trim() else header.trimStart().removePrefix(t.mark.trim()).trim() }

    fun types(grid: List<List<String>>): List<ColType> = grid.firstOrNull().orEmpty().map(::typeOf)

    // La riga che conta: l'ultima riga comincia con "Σ"; in ogni casella cosa contare ("conta", "media"…).
    const val FOOT = "Σ"

    enum class Fn(val key: String, val label: String) { COUNT("conta", "Conta"), SUM("somma", "Somma"), AVG("media", "Media"), MAX("max", "Massimo"), MIN("min", "Minimo") }

    fun hasFooter(grid: List<List<String>>): Boolean = grid.size > 1 && grid.last().firstOrNull()?.startsWith(FOOT) == true

    /** Le righe con i dati: senza intestazione e senza la riga che conta. */
    fun bodyRange(grid: List<List<String>>): IntRange = 1 until (if (hasFooter(grid)) grid.size - 1 else grid.size)

    fun footFn(grid: List<List<String>>, c: Int): Fn? {
        if (!hasFooter(grid)) return null
        val raw = grid.last().getOrNull(c)?.let { if (c == 0) it.removePrefix(FOOT) else it }?.trim().orEmpty()
        return Fn.entries.firstOrNull { it.key == raw }
    }

    /** Cosa contare in fondo alla colonna [c]; senza niente in nessuna colonna la riga se ne va. */
    fun setFooter(grid: List<List<String>>, c: Int, fn: Fn?): List<List<String>> {
        val cols = grid.maxOfOrNull { it.size } ?: return grid
        val foot = if (hasFooter(grid)) grid.last() else List(cols) { "" }
        val keys = List(cols) { j -> if (j == c) fn?.key.orEmpty() else (footFn(grid, j)?.key.orEmpty()) }
        val body = if (hasFooter(grid)) grid.dropLast(1) else grid
        if (keys.all { it.isEmpty() }) return body
        val row = keys.mapIndexed { j, k -> if (j == 0) (FOOT + " " + k).trim() else k }
        return body + listOf(row.take(maxOf(cols, foot.size)))
    }

    private val numberRx = Regex("""-?\d+(?:[.,]\d+)?""")

    /** Il numero scritto in una casella ("8", "8,5", "12 €"), null se non comincia con un numero. */
    fun number(cell: String): Double? {
        val t = NoteFormat.plain(cell).trim()
        if (!Regex("""^[€$£]?\s?-?\d""").containsMatchIn(t)) return null
        return numberRx.find(t)?.value?.replace(',', '.')?.toDoubleOrNull()
    }

    fun isDone(cell: String): Boolean = NoteFormat.plain(cell).trim().lowercase() in setOf("✓", "x", "sì", "si", "fatto", "fatta", "☑")

    fun checkCell(done: Boolean): String = if (done) "✓" else ""

    fun stars(cell: String): Int {
        val t = NoteFormat.plain(cell).trim()
        val n = t.count { it == '★' }
        return if (n > 0) n.coerceAtMost(5) else (number(t)?.toInt() ?: 0).coerceIn(0, 5)
    }

    fun starsCell(n: Int): String = "★".repeat(n.coerceIn(0, 5))

    private val dateRx = Regex("""(\d{1,2})/(\d{1,2})(?:/(\d{2,4}))?""")

    /** La data di una casella "15/01/2027" (anche dentro il link all'Agenda); senza anno, quest'anno. */
    fun cellDate(cell: String, today: java.time.LocalDate = java.time.LocalDate.now()): java.time.LocalDate? {
        val m = dateRx.find(NoteFormat.plain(cell)) ?: return null
        val y = m.groupValues[3].toIntOrNull()?.let { if (it < 100) 2000 + it else it } ?: today.year
        return runCatching { java.time.LocalDate.of(y, m.groupValues[2].toInt(), m.groupValues[1].toInt()) }.getOrNull()
    }

    /** La data in Agenda legata alla casella (la cosa da fare "data:ID"), se c'è. */
    fun cellTask(cell: String): Long? = Regex("""\(data:(\d+)\)""").find(cell)?.groupValues?.get(1)?.toLongOrNull()

    private val dmy = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")

    /** "[15/01/2027](data:12)": la data e la sua riga in Agenda; senza [task] solo la data. */
    fun dateCell(day: java.time.LocalDate, task: Long?): String = day.format(dmy).let { d -> if (task != null) "[$d](data:$task)" else d }

    /** Le date legate all'Agenda in [rows] (per toglierle insieme alla riga o alla tabella). */
    fun tasksIn(grid: List<List<String>>, rows: Iterable<Int> = grid.indices): List<Long> =
        rows.flatMap { r -> grid.getOrNull(r).orEmpty().mapNotNull(::cellTask) }

    /** La colonna [c] diventa di tipo [type]: il segno nel titolo, e le caselle si convertono dove si può. */
    fun retype(grid: List<List<String>>, c: Int, type: ColType, today: java.time.LocalDate = java.time.LocalDate.now()): List<List<String>> {
        if (grid.isEmpty()) return grid
        val body = bodyRange(grid)
        return grid.mapIndexed { r, row ->
            row.mapIndexed { j, cell ->
                when {
                    j != c -> cell
                    r == 0 -> (type.mark + headerName(cell)).trim().let { if (type != ColType.TEXT && headerName(cell).isEmpty()) type.mark + type.label else it }
                    r !in body -> cell
                    else -> when (type) {
                        ColType.CHECK -> checkCell(isDone(cell))
                        ColType.STARS -> starsCell(stars(cell))
                        ColType.DATE -> cellDate(cell, today)?.let { dateCell(it, cellTask(cell)) } ?: cell
                        ColType.TEXT -> if (cellTask(cell) != null) NoteFormat.plain(cell) else cell
                    }
                }
            }
        }
    }

    /** Come si ordina una colonna: dice anche le parole dei due chip. */
    enum class SortKind(val up: String, val down: String) {
        TEXT("A → Z", "Z → A"), NUMBER("Dal più basso", "Dal più alto"), DATE("Dal più vecchio", "Dal più recente"), CHECK("Fatte in fondo", "Fatte in cima")
    }

    fun sortKind(grid: List<List<String>>, c: Int): SortKind {
        val type = grid.firstOrNull()?.getOrNull(c)?.let(::typeOf) ?: ColType.TEXT
        return when (type) {
            ColType.CHECK -> SortKind.CHECK
            ColType.STARS -> SortKind.NUMBER
            ColType.DATE -> SortKind.DATE
            ColType.TEXT -> {
                val cells = bodyRange(grid).mapNotNull { grid[it].getOrNull(c)?.takeIf { x -> NoteFormat.plain(x).isNotBlank() } }
                when {
                    cells.isNotEmpty() && cells.all { number(it) != null } -> SortKind.NUMBER
                    cells.isNotEmpty() && cells.all { cellDate(it) != null } -> SortKind.DATE
                    else -> SortKind.TEXT
                }
            }
        }
    }

    /**
     * Le righe in ordine per la colonna [c] ([desc] = il secondo chip: Z → A, dal più alto, dal più recente, fatte in
     * cima). L'intestazione resta in cima e la riga che conta in fondo; le caselle vuote vanno sempre in fondo.
     */
    fun sort(grid: List<List<String>>, c: Int, desc: Boolean): List<List<String>> {
        if (grid.size < 3) return grid
        val body = bodyRange(grid)
        val kind = sortKind(grid, c)
        val type = typeOf(grid[0].getOrElse(c) { "" })
        val collator = java.text.Collator.getInstance(java.util.Locale.ITALIAN).apply { strength = java.text.Collator.PRIMARY }
        val rows = body.map { grid[it] }
        fun empty(row: List<String>) = when (kind) {
            SortKind.CHECK -> false
            else -> NoteFormat.plain(row.getOrElse(c) { "" }).isBlank() || (type == ColType.STARS && stars(row.getOrElse(c) { "" }) == 0)
        }
        val (full, blank) = rows.partition { !empty(it) }
        val cmp: Comparator<List<String>> = when (kind) {
            SortKind.CHECK -> compareBy { isDone(it.getOrElse(c) { "" }) }
            SortKind.NUMBER -> compareBy { r -> if (type == ColType.STARS) stars(r.getOrElse(c) { "" }).toDouble() else number(r.getOrElse(c) { "" }) ?: 0.0 }
            SortKind.DATE -> compareBy { r -> cellDate(r.getOrElse(c) { "" }) ?: java.time.LocalDate.MIN }
            SortKind.TEXT -> Comparator { a, b -> collator.compare(NoteFormat.plain(a.getOrElse(c) { "" }).trim(), NoteFormat.plain(b.getOrElse(c) { "" }).trim()) }
        }
        val sorted = full.sortedWith(if (desc) cmp.reversed() else cmp) + blank
        return listOf(grid[0]) + sorted + (if (hasFooter(grid)) listOf(grid.last()) else emptyList())
    }

    private fun fmt(d: Double): String =
        if (d == Math.floor(d) && kotlin.math.abs(d) < 1e12) d.toLong().toString() else String.format(java.util.Locale.ITALIAN, "%.1f", d)

    private val shortDay = java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.ITALIAN)

    /** Quello che si legge nella riga che conta, sotto la colonna [c]: «5 righe», «media 8», «3 di 5 fatte». */
    fun footerLabel(grid: List<List<String>>, c: Int): String {
        val fn = footFn(grid, c) ?: return ""
        val type = typeOf(grid.firstOrNull()?.getOrNull(c).orEmpty())
        val cells = bodyRange(grid).map { grid[it].getOrElse(c) { "" } }
        if (type == ColType.CHECK) {
            val done = cells.count(::isDone)
            return if (fn == Fn.COUNT) "$done di ${cells.size} fatte" else "$done fatte"
        }
        if (fn == Fn.COUNT) {
            val n = cells.count { NoteFormat.plain(it).isNotBlank() && !(type == ColType.STARS && stars(it) == 0) }
            return if (n == 1) "1 riga" else "$n righe"
        }
        if (type == ColType.DATE) {
            val days = cells.mapNotNull { cellDate(it) }
            val d = when (fn) { Fn.MIN -> days.minOrNull(); Fn.MAX -> days.maxOrNull(); else -> null } ?: return "—"
            return (if (fn == Fn.MIN) "prima " else "ultima ") + d.format(shortDay)
        }
        val nums = cells.mapNotNull { if (type == ColType.STARS) stars(it).takeIf { s -> s > 0 }?.toDouble() else number(it) }
        if (nums.isEmpty()) return "—"
        return when (fn) {
            Fn.SUM -> "somma " + fmt(nums.sum())
            Fn.AVG -> "media " + fmt(Math.round(nums.average() * 10) / 10.0)
            Fn.MAX -> "max " + fmt(nums.max())
            Fn.MIN -> "min " + fmt(nums.min())
            Fn.COUNT -> ""
        }
    }

    /** Le scelte della riga che conta per una colonna di tipo [type] (le date: la prima e l'ultima). */
    fun fnsFor(type: ColType): List<Fn> = when (type) {
        ColType.CHECK -> listOf(Fn.COUNT)
        ColType.DATE -> listOf(Fn.COUNT, Fn.MIN, Fn.MAX)
        else -> Fn.entries
    }

    /**
     * Quanto è larga ogni colonna (Antonio 2026-12-15: le caselle non vanno più a capo, la tabella si allarga a destra e
     * scorre di lato). [natural] = quanto serve al testo più lungo di ogni colonna; nessuna sotto [min]. Se tutte insieme
     * non riempiono [avail], lo spazio che avanza si divide in parti uguali: una tabella corta resta larga quanto la pagina.
     */
    fun widths(natural: List<Float>, avail: Float, min: Float): List<Float> {
        if (natural.isEmpty()) return emptyList()
        val w = natural.map { maxOf(it, min) }
        val extra = avail - w.sum()
        return if (extra > 0f) w.map { it + extra / w.size } else w
    }
}
