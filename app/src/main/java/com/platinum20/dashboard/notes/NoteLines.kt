package com.platinum20.dashboard.notes

/**
 * Le righe di una nota (1.555, Antonio scelta A di /mnt/project-files/editor-note-2/): ogni riga sceglie da sola cosa
 * essere, testo, punto ("- "), voce da spuntare ("[ ] " / "[x] ") o titoletto ("## "), e nella stessa nota si mescolano.
 * Restano segni nel testo, così le note si copiano e si condividono ovunque; l'editor li nasconde e disegna cerchi e
 * pallini. Funzioni pure: si provano senza telefono.
 */
object NoteLines {
    private val NUMBER_KEY = Regex("""^(\s*)\d+\. """)

    enum class Kind { TEXT, BULLET, CHECK, HEADING, NUMBER, QUOTE, CALLOUT, DIVIDER, TABLE, AUDIO, COLUMNS, PAGE, BOOKMARK, BOARD, IMAGE, RACCOLTA, BUTTON, CODE, FILE, DAY, SYNC, APP }

    /** Una riga: [start]..[end] ([end] = dove sta il "\n" o la fine), il segno davanti lungo [prefix]. */
    data class Line(val index: Int, val start: Int, val end: Int, val kind: Kind, val done: Boolean, val prefix: Int, val level: Int = 0, val number: Int = 0, val doing: Boolean = false) {
        val contentStart: Int get() = start + prefix
        val isList: Boolean get() = kind == Kind.BULLET || kind == Kind.CHECK || kind == Kind.NUMBER

        /**
         * Un pezzo unico (1.589): tabella, linea, vocale; dalla 1.590 anche due colonne, sotto-nota, anteprima di un link e
         * bacheca. Il cursore non ci entra, Indietro lo toglie tutto, l'editor ci disegna sopra.
         */
        val isBlock: Boolean get() = kind == Kind.DIVIDER || kind == Kind.TABLE || kind == Kind.AUDIO || kind == Kind.COLUMNS ||
            kind == Kind.PAGE || kind == Kind.BOOKMARK || kind == Kind.BOARD || kind == Kind.IMAGE || kind == Kind.RACCOLTA ||
            kind == Kind.BUTTON || kind == Kind.CODE || kind == Kind.FILE || kind == Kind.DAY || kind == Kind.SYNC || kind == Kind.APP

        /** Il segno davanti non si vede e l'editor ci disegna sopra (cerchio, numero, barra, emoji, linea). */
        val hasMark: Boolean get() = isList || kind == Kind.QUOTE || kind == Kind.CALLOUT || isBlock
    }

    /** Il risultato di una modifica: testo nuovo e cursore (o selezione) nuovo. */
    data class Edit(val text: String, val start: Int, val end: Int = start, val arm: Int? = null)

    const val CHECK = "[ ] "
    /** Una voce cominciata (1.590): "In corso" nella bacheca. */
    const val DOING = "[-] "
    /** La bacheca (1.590): da sola sulla riga, le spunte sotto sono le sue schede. */
    const val BOARD = "[bacheca]"
    const val DONE = "[x] "
    const val BULLET = "- "
    const val HEADING = "## "

    private val audioRx = Regex("""^\s*\[[^\]\n]*]\(audio:[^)\n]+\)\s*$""")
    private val columnsRx = Regex("""^‖ ([^\n]*) ‖ ([^\n]*) ‖\s*$""")
    private val imageRx = Regex("""^\[🖼[^\]\n]*]\(img:[^)\n]+\)\s*$""")
    private val pageRx = Regex("""^\[📄 [^\]\n]*]\(nota:\d+\)\s*$""")
    private val bookmarkRx = Regex("""^\[🔗[^\]\n]*]\(https?://[^)\s]+\)\s*$""")
    private val checkRx = Regex("""^\s*\[([ xX\-]?)](?: |$)""")
    private val bulletRx = Regex("""^\s*[-•*] """)
    private val numberRx = Regex("""^\s*(\d{1,3})[.)] """)

    /** Citazione (1.584): "> " davanti. Riquadro "da non dimenticare": "!!" più la sua emoji. Linea: "---" da sola. */
    const val QUOTE = "> "
    const val CALLOUT = "!! "
    const val DIVIDER = "---"
    const val CALLOUT_EMOJI = "✦"
    private val calloutRx = Regex("""^!!(\S{0,8}) """)

    /** L'emoji del riquadro: quella scritta dopo "!!", o la lampadina. */
    fun calloutEmoji(line: String): String = calloutRx.find(line)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() } ?: CALLOUT_EMOJI

    /** Cambia l'emoji del riquadro alla riga [index]. */
    fun setCalloutEmoji(text: String, index: Int, emoji: String): String {
        val l = parse(text).getOrNull(index)?.takeIf { it.kind == Kind.CALLOUT } ?: return text
        return text.substring(0, l.start) + "!!$emoji " + text.substring(l.contentStart)
    }

    /** Un livello di rientro (1.579): due spazi davanti al segno. */
    const val INDENT = "  "
    const val MAX_LEVEL = 4

    /** Quanto è rientrata una riga: due spazi o un tab = un livello. */
    fun levelOf(line: String): Int {
        var spaces = 0
        var tabs = 0
        for (c in line) { if (c == ' ') spaces++ else if (c == '\t') tabs++ else break }
        return minOf(MAX_LEVEL, spaces / 2 + tabs)
    }

    /** Che riga è e quanto è lungo il suo segno. */
    fun kindOf(line: String): Triple<Kind, Boolean, Int> {
        if (line.trim() == DIVIDER) return Triple(Kind.DIVIDER, false, line.length)
        // Una riga della tabella (1.588): "| a | b |", tutta nascosta; l'editor ci disegna sopra le caselle.
        if (NoteTable.isRow(line)) return Triple(Kind.TABLE, false, line.length)
        // Un vocale da solo sulla riga (1.589): l'editor ci disegna sopra la barra con play e avanzamento.
        if (audioRx.matches(line)) return Triple(Kind.AUDIO, false, line.length)
        // 1.590: due colonne "‖ a ‖ b ‖", una sotto-nota "[📄 Titolo](nota:12)", l'anteprima "[🔗 sito](https://…)",
        // la bacheca "[bacheca]" (le spunte subito sotto diventano le sue schede).
        if (columnsRx.matches(line)) return Triple(Kind.COLUMNS, false, line.length)
        if (pageRx.matches(line)) return Triple(Kind.PAGE, false, line.length)
        if (bookmarkRx.matches(line)) return Triple(Kind.BOOKMARK, false, line.length)
        if (line.trim() == BOARD) return Triple(Kind.BOARD, false, line.length)
        // Una foto dentro il testo (1.591): `[🖼 Foto](img:/percorso)`, dove la si mette.
        if (imageRx.matches(line)) return Triple(Kind.IMAGE, false, line.length)
        // L'inizio e la fine di un blocco sincronizzato (2026-12-08): le righe fra i due sono uguali in più note.
        if (SyncBlocks.isMarker(line)) return Triple(Kind.SYNC, false, line.length)
        // Idee Notion, gruppo B (2026-12-08): pulsante, codice, file, Agenda di un giorno ([NoteBlocks]).
        if (NoteBlocks.isButton(line)) return Triple(Kind.BUTTON, false, line.length)
        if (NoteBlocks.isCode(line)) return Triple(Kind.CODE, false, line.length)
        if (NoteBlocks.isFile(line)) return Triple(Kind.FILE, false, line.length)
        if (NoteBlocks.isDay(line)) return Triple(Kind.DAY, false, line.length)
        // Pezzi dell'app dentro la nota (2026-12-08): abitudine, quanto manca ([AppBlocks]).
        if (AppBlocks.isBlock(line)) return Triple(Kind.APP, false, line.length)
        // Una Raccolta dentro la nota (idee Notion, 2026-12-08): `[raccolta:film]`, le note con #film sempre aggiornate.
        if (Collections.isBlock(line)) return Triple(Kind.RACCOLTA, false, line.length)
        if (line.startsWith(QUOTE)) return Triple(Kind.QUOTE, false, QUOTE.length)
        calloutRx.find(line)?.let { m -> return Triple(Kind.CALLOUT, false, m.value.length) }
        checkRx.find(line)?.let { m -> return Triple(Kind.CHECK, m.groupValues[1].equals("x", ignoreCase = true), m.value.length) }
        bulletRx.find(line)?.let { m -> return Triple(Kind.BULLET, false, m.value.length) }
        numberRx.find(line)?.let { m -> return Triple(Kind.NUMBER, false, m.value.length) }
        if (line.startsWith(HEADING)) return Triple(Kind.HEADING, false, HEADING.length)
        return Triple(Kind.TEXT, false, 0)
    }

    fun parse(text: String): List<Line> {
        val out = mutableListOf<Line>()
        var start = 0
        var index = 0
        while (true) {
            val nl = text.indexOf('\n', start)
            val end = if (nl < 0) text.length else nl
            val raw = text.substring(start, end)
            val (kind, done, prefix) = kindOf(raw)
            val level = if (kind == Kind.BULLET || kind == Kind.CHECK || kind == Kind.NUMBER) levelOf(raw) else 0
            val number = if (kind == Kind.NUMBER) numberRx.find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: 1 else 0
            val doing = kind == Kind.CHECK && raw.trimStart().startsWith(DOING)
            out += Line(index, start, end, kind, done, prefix, level, number, doing)
            if (nl < 0) break
            start = nl + 1
            index++
        }
        return out
    }

    /** La riga dove cade [offset] (il "\n" in fondo appartiene alla riga che chiude). */
    fun lineAt(text: String, offset: Int): Line {
        val lines = parse(text)
        return lines.firstOrNull { offset >= it.start && offset <= it.end } ?: lines.last()
    }

    /**
     * La casella in basso scrive una riga alla volta (Antonio 2026-12-15): quando il testo arriva in fondo alla casella, da
     * [at] in poi va su una riga nuova sotto, come su un quaderno. La riga nuova è testo, allineata al testo della voce
     * (un livello più dentro sotto punti, spunte e numeri; una citazione resta citazione). Null = niente da spostare.
     */
    fun wrapAt(text: String, at: Int, cursor: Int): Edit? {
        if (at <= 0 || at >= text.length) return null
        val line = lineAt(text, at)
        if (line.isBlock || at <= line.contentStart || at >= line.end) return null
        // Righe che a capo si romperebbero (Antonio 2026-12-15): una scheda della bacheca (la riga sotto non sarebbe più una
        // scheda), un titolo o un riquadro (il resto uscirebbe dal blocco). Lì la casella va a capo da sola, il testo resta una riga.
        // Anche la citazione (Antonio 15 dic): ogni pezzo diventava una citazione a sé, tanti blocchetti.
        if (line.kind == Kind.HEADING || line.kind == Kind.CALLOUT || line.kind == Kind.QUOTE) return null
        if (boardRanges(text).any { at in it }) return null
        var cut = at
        while (cut > line.contentStart && text[cut - 1] == ' ') cut--
        if (cut <= line.contentStart) return null
        var rest = at
        while (rest < line.end && text[rest] == ' ') rest++
        val lead = text.substring(line.start, line.end).takeWhile { it == ' ' || it == '\t' }
        val more = when (line.kind) {
            Kind.BULLET, Kind.CHECK, Kind.NUMBER -> "  "
            Kind.QUOTE -> QUOTE
            else -> ""
        }
        val glue = "\n" + lead + more
        val next = text.substring(0, cut) + glue + text.substring(rest)
        val shift = glue.length - (rest - cut)
        val c = when {
            cursor >= rest -> cursor + shift
            cursor > cut -> cut + glue.length
            else -> cursor
        }
        return Edit(next, c.coerceIn(0, next.length))
    }

    /** Il testo della riga senza il segno davanti. */
    fun content(text: String, line: Line): String = text.substring(line.contentStart, line.end)

    private fun prefixFor(kind: Kind, done: Boolean = false): String = when (kind) {
        Kind.TEXT -> ""
        Kind.BULLET -> BULLET
        Kind.CHECK -> if (done) DONE else CHECK
        Kind.HEADING -> HEADING
        Kind.NUMBER -> "1. "
        Kind.QUOTE -> QUOTE
        Kind.CALLOUT -> CALLOUT
        Kind.DIVIDER, Kind.TABLE, Kind.AUDIO, Kind.COLUMNS, Kind.PAGE, Kind.BOOKMARK, Kind.BOARD, Kind.IMAGE, Kind.RACCOLTA,
        Kind.BUTTON, Kind.CODE, Kind.FILE, Kind.DAY, Kind.SYNC, Kind.APP -> ""
    }

    /**
     * I tasti Punti / Spunta / Titolo: le righe toccate dalla selezione diventano [kind]; se lo sono già tutte tornano
     * testo. La selezione segue il testo, come se il segno non ci fosse.
     */
    fun setKind(text: String, selStart: Int, selEnd: Int, kind: Kind): Edit {
        val s = minOf(selStart, selEnd).coerceIn(0, text.length)
        val e = maxOf(selStart, selEnd).coerceIn(0, text.length)
        val lines = parse(text)
        val touched = lines.filter { it.end >= s && it.start <= e }
        val target = if (touched.all { it.kind == kind }) Kind.TEXT else kind
        val sb = StringBuilder()
        // Per ogni riga toccata: dove cominciava, vecchia lunghezza del segno, nuova lunghezza.
        val shifts = mutableListOf<Triple<Int, Int, Int>>()
        var at = 0
        touched.forEach { l ->
            sb.append(text, at, l.start)
            // Il rientro resta se la riga resta in una lista.
            val indent = if (l.isList && (target == Kind.BULLET || target == Kind.CHECK || target == Kind.NUMBER)) INDENT.repeat(l.level) else ""
            val keep = indent + if (target == Kind.CHECK && l.kind == Kind.CHECK) prefixFor(Kind.CHECK, l.done) else prefixFor(target)
            sb.append(keep).append(text, l.contentStart, l.end)
            shifts += Triple(l.start, l.prefix, keep.length)
            at = l.end
        }
        sb.append(text, at, text.length)
        fun map(o: Int): Int {
            var delta = 0
            for ((start, old, new) in shifts) {
                if (o < start) break
                if (o < start + old) return start + delta + new
                delta += new - old
            }
            return o + delta
        }
        return Edit(sb.toString(), map(s), map(e))
    }

    /**
     * Dopo che la tastiera ha cambiato il testo: Invio in una lista aggiunge un'altra voce uguale, Invio su una voce
     * vuota chiude la lista, cancellare il segno trasforma la voce in testo. Null = la modifica va bene così.
     */
    fun afterEdit(old: String, new: String, cursor: Int): Edit? {
        // Invio: un "\n" in più appena prima del cursore.
        if (new.length == old.length + 1 && cursor >= 1 && cursor <= new.length && new[cursor - 1] == '\n' &&
            new.regionMatches(0, old, 0, cursor - 1) && new.regionMatches(cursor, old, cursor - 1, old.length - cursor + 1)
        ) {
            val p = cursor - 1
            // In fondo a un pezzo (una bacheca: le sue schede sono voci nascoste) Invio fa solo una riga nuova (2026-12-09).
            if (blocks(old).any { p in it }) return null
            val line = lineAt(old, p)
            // Le voci e la citazione (1.586) continuano nella riga nuova; Invio su una vuota le chiude.
            if (!(line.isList || line.kind == Kind.QUOTE) || p < line.contentStart) return null
            if (content(old, line).isBlank()) {
                // Invio su una voce vuota rientrata: torna su di un livello; non rientrata: la lista finisce.
                if (line.level > 0) {
                    val e = indent(old, line.contentStart, line.contentStart, -1)
                    return Edit(e.text, e.start)
                }
                return Edit(old.removeRange(line.start, line.end), line.start)
            }
            val indent = old.substring(line.start, line.contentStart).takeWhile { it == ' ' || it == '\t' }
            val pre = indent + when (line.kind) {
                Kind.CHECK -> CHECK
                Kind.NUMBER -> "${line.number + 1}. "
                else -> old.substring(line.start + indent.length, line.contentStart)
            }
            return Edit(new.substring(0, cursor) + pre + new.substring(cursor), cursor + pre.length)
        }
        // Scorciatoia (1.579): "# " a inizio riga diventa un titolo.
        if (new.length == old.length + 1 && cursor >= 2 && cursor <= new.length && new[cursor - 1] == ' ') {
            val line = lineAt(new, cursor)
            if (new.substring(line.start, cursor) == "# " && line.kind == Kind.TEXT) {
                return Edit(new.substring(0, line.start) + HEADING + new.substring(cursor), line.start + HEADING.length)
            }
        }
        // Un carattere cancellato dentro il segno (indietro a inizio voce): la voce torna testo.
        if (new.length == old.length - 1 && cursor in 0..new.length &&
            new.regionMatches(0, old, 0, cursor) && new.regionMatches(cursor, old, cursor + 1, old.length - cursor - 1)
        ) {
            val line = lineAt(old, cursor)
            if (line.hasMark && !line.isBlock && cursor >= line.start && cursor < line.contentStart) {
                // Una sotto-voce torna su di un livello, come Invio su una voce vuota: il testo resta voce (2026-11-26).
                if (line.isList && line.level > 0) {
                    val e = indent(old, line.contentStart, line.contentStart, -1)
                    return Edit(e.text, e.start)
                }
                return Edit(old.removeRange(line.start, line.contentStart), line.start)
            }
            // Indietro all'inizio della riga sotto una linea: se ne va la linea, non il testo.
            if (cursor >= 1 && old[cursor] == '\n') {
                val above = lineAt(old, cursor)
                if (above.kind == Kind.DIVIDER && above.end == cursor) return Edit(old.removeRange(above.start, above.end + 1), above.start)
            }
        }
        return null
    }

    /**
     * I tasti del rientro (1.579): le voci toccate dalla selezione vanno a destra ([by] = +1, diventano sotto-voci) o
     * a sinistra (-1). Le righe che non sono voci non si muovono. La selezione segue il testo.
     */
    fun indent(text: String, selStart: Int, selEnd: Int, by: Int): Edit {
        val s = minOf(selStart, selEnd).coerceIn(0, text.length)
        val e = maxOf(selStart, selEnd).coerceIn(0, text.length)
        val touched = parse(text).filter { it.end >= s && it.start <= e && it.isList }
        if (touched.isEmpty()) return Edit(text, selStart, selEnd)
        val sb = StringBuilder()
        val shifts = mutableListOf<Pair<Int, Int>>() // dove, quanto cambia
        var at = 0
        touched.forEach { l ->
            sb.append(text, at, l.start)
            val ws = text.substring(l.start, l.contentStart).takeWhile { it == ' ' || it == '\t' }
            val level = (l.level + by).coerceIn(0, MAX_LEVEL)
            val now = INDENT.repeat(level)
            sb.append(now)
            shifts += l.start to (now.length - ws.length)
            at = l.start + ws.length
        }
        sb.append(text, at, text.length)
        // Un punto a inizio riga resta a inizio riga; gli altri si spostano col rientro di tutte le righe prima.
        fun map(o: Int): Int = o + shifts.filter { it.first < o }.sumOf { it.second }
        return renumber(Edit(sb.toString(), map(s), map(e)))
    }

    /** Può andare a destra / a sinistra la riga del cursore? Per accendere o spegnere i tasti. */
    fun canIndent(text: String, offset: Int, by: Int): Boolean {
        val l = lineAt(text, offset.coerceIn(0, text.length))
        return l.isList && (if (by > 0) l.level < MAX_LEVEL else l.level > 0)
    }

    /**
     * I numeri delle liste numerate sempre 1, 2, 3 (1.579): contano le voci numerate di fila allo stesso livello; una
     * riga di testo ricomincia da 1, una voce più in fuori ricomincia le sotto-liste. Il cursore resta dov'era.
     */
    fun renumber(edit: Edit): Edit {
        val text = edit.text
        val lines = parse(text)
        if (lines.none { it.kind == Kind.NUMBER }) return edit
        val counters = IntArray(MAX_LEVEL + 1)
        val changes = mutableListOf<Triple<Int, Int, String>>() // inizio cifre, fine cifre, cifre nuove
        lines.forEach { l ->
            if (!l.isList) { counters.fill(0); return@forEach }
            for (d in l.level + 1..MAX_LEVEL) counters[d] = 0
            if (l.kind != Kind.NUMBER) { counters[l.level] = 0; return@forEach }
            counters[l.level]++
            val want = counters[l.level]
            if (want != l.number) {
                val raw = text.substring(l.start, l.contentStart)
                val m = numberRx.find(raw) ?: return@forEach
                val ds = l.start + m.groups[1]!!.range.first
                changes += Triple(ds, ds + m.groups[1]!!.value.length, want.toString())
            }
        }
        if (changes.isEmpty()) return edit
        val sb = StringBuilder()
        var at = 0
        changes.forEach { (a, b, d) -> sb.append(text, at, a).append(d); at = b }
        sb.append(text, at, text.length)
        fun map(o: Int): Int = o + changes.filter { it.second <= o }.sumOf { it.third.length - (it.second - it.first) }
        return Edit(sb.toString(), map(edit.start), map(edit.end))
    }

    /** Spunta o toglie la spunta alla riga [index]; il segno diventa sempre "[ ] " / "[x] ". */
    fun toggle(text: String, index: Int): String {
        val line = parse(text).getOrNull(index)?.takeIf { it.kind == Kind.CHECK } ?: return text
        // Il rientro della sotto-voce resta (1.599): spuntata non torna al bordo.
        return text.substring(0, line.start) + INDENT.repeat(line.level) + prefixFor(Kind.CHECK, !line.done) + text.substring(line.contentStart)
    }

    /** Cambia il tipo di una riga sola (fumetto del tieni premuto). */
    fun setLineKind(text: String, index: Int, kind: Kind): String {
        val line = parse(text).getOrNull(index) ?: return text
        return setKind(text, line.start, line.start, kind).let { if (line.kind == kind) text else it.text }
    }

    /**
     * Dove va il cursore [offset] quando la riga [index] si sposta su o giù (2026-11-26): resta nella stessa riga, allo
     * stesso punto, anche se quella riga ha cambiato posto. Prima restava allo stesso numero e finiva nella riga accanto.
     */
    fun moveCursor(text: String, index: Int, up: Boolean, offset: Int): Int {
        val all = text.split('\n')
        val to = if (up) index - 1 else index + 1
        if (index !in all.indices || to !in all.indices) return offset
        val o = offset.coerceIn(0, text.length)
        var start = 0
        var at = all.lastIndex
        for (i in all.indices) {
            if (o <= start + all[i].length) { at = i; break }
            start += all[i].length + 1
        }
        val col = o - start
        val goes = when (at) { index -> to; to -> index; else -> at }
        val order = all.toMutableList().also { it[index] = all[to]; it[to] = all[index] }
        return order.take(goes).sumOf { it.length + 1 } + col
    }

    /** Sposta la riga [index] su ([up]) o giù di una. */
    fun move(text: String, index: Int, up: Boolean): String {
        val all = text.split('\n').toMutableList()
        val to = if (up) index - 1 else index + 1
        if (index !in all.indices || to !in all.indices) return text
        all[index] = all[to].also { all[to] = all[index] }
        return all.joinToString("\n")
    }

    fun remove(text: String, index: Int): String {
        val all = text.split('\n').toMutableList()
        if (index !in all.indices) return text
        all.removeAt(index)
        return all.joinToString("\n")
    }

    private fun checks(text: String) = parse(text).filter { it.kind == Kind.CHECK }

    fun hasDone(text: String): Boolean = checks(text).any { it.done }

    /** Tutte le voci spuntate (e almeno una c'è). */
    fun allDone(text: String): Boolean = checks(text).let { it.isNotEmpty() && it.all { l -> l.done } }

    /** "Togli tutte le spunte": per rifare la stessa lista (la valigia). */
    fun uncheckAll(text: String): String {
        var t = text
        checks(text).filter { it.done }.forEach { t = toggle(t, it.index) }
        return t
    }

    /** "Togli le fatte": le voci spuntate spariscono, con le loro sotto-voci (2026-11-26: restavano orfane, rientrate nel vuoto). */
    fun removeDone(text: String): String {
        val out = mutableListOf<String>()
        var under = -1 // il livello della voce fatta appena tolta: le righe più rientrate sotto vanno via con lei
        text.split('\n').forEach { line ->
            val (k, done, _) = kindOf(line)
            val list = k.isListKind()
            if (under >= 0 && list && levelOf(line) > under) return@forEach
            under = -1
            if (k == Kind.CHECK && done) { under = levelOf(line); return@forEach }
            out += line
        }
        return out.joinToString("\n")
    }

    /**
     * Le righe che hanno solo cambiato posto (2026-11-24, proposta 2): (dove stava, dove sta) di ognuna, se fra i due testi
     * le righe sono le stesse in un altro ordine. I numeri delle liste non contano (si rifanno dopo uno spostamento).
     * Vuota se il testo è cambiato davvero: allora non c'è niente da far scivolare.
     */
    fun moved(old: String, new: String, max: Int = 8): List<Pair<Int, Int>> {
        if (old == new) return emptyList()
        fun key(line: String) = NUMBER_KEY.replace(line, "\$1#. ")
        val a = old.split('\n').map(::key)
        val b = new.split('\n').map(::key)
        if (a.size != b.size || a.sorted() != b.sorted()) return emptyList()
        val free = b.indices.groupBy { b[it] }.mapValues { it.value.toMutableList() }
        val out = mutableListOf<Pair<Int, Int>>()
        a.forEachIndexed { i, k ->
            val slots = free.getValue(k)
            // La stessa riga ripetuta: tiene il posto più vicino a dove stava.
            val j = slots.minBy { kotlin.math.abs(it - i) }
            slots.remove(j)
            if (j != i) out += i to j
        }
        return if (out.size > max) out.sortedBy { kotlin.math.abs(it.first - it.second) }.takeLast(max) else out
    }

    /** "Fatte in fondo": in ogni lista (righe da spuntare una dopo l'altra) le spuntate scendono, l'ordine resta. */
    fun doneToBottom(text: String): String {
        val all = text.split('\n')
        val out = mutableListOf<String>()
        var block = mutableListOf<String>()
        // Ogni voce scende con le sue sotto-voci (2026-11-26): prima una sotto-voce fatta finiva sotto la voce sbagliata.
        fun sorted(lines: List<String>): List<String> {
            if (lines.isEmpty()) return lines
            val top = lines.minOf { levelOf(it) }
            val groups = mutableListOf<MutableList<String>>()
            lines.forEach { l -> if (levelOf(l) == top || groups.isEmpty()) groups += mutableListOf(l) else groups.last() += l }
            val ordered = groups.map { g -> listOf(g.first()) + sorted(g.drop(1)) }
            return (ordered.filter { !kindOf(it.first()).second } + ordered.filter { kindOf(it.first()).second }).flatten()
        }
        fun flush() {
            out += sorted(block)
            block = mutableListOf()
        }
        all.forEach { line ->
            if (kindOf(line).first == Kind.CHECK) block += line else { flush(); out += line }
        }
        flush()
        return out.joinToString("\n")
    }

    /**
     * "Dalla A alla Z" (1.586): in ogni elenco le voci si mettono in ordine alfabetico, ognuna con le sue sotto-voci;
     * le spuntate restano in fondo. I numeri si rifanno.
     */
    fun sortAlpha(text: String): String {
        val all = text.split('\n')
        val out = mutableListOf<String>()
        var i = 0
        while (i < all.size) {
            if (!kindOf(all[i]).first.isListKind()) { out += all[i]; i++; continue }
            // Un elenco: righe di voci una dopo l'altra. Le voci del livello più basso portano con sé quelle sotto.
            var j = i
            while (j < all.size && kindOf(all[j]).first.isListKind()) j++
            val block = all.subList(i, j)
            val top = block.minOf { levelOf(it) }
            val groups = mutableListOf<MutableList<String>>()
            block.forEach { line -> if (levelOf(line) == top || groups.isEmpty()) groups += mutableListOf(line) else groups.last() += line }
            out += groups.sortedWith(compareBy<List<String>>({ kindOf(it.first()).second }, { plainLine(it.first()).lowercase() })).flatten()
            i = j
        }
        return renumber(Edit(out.joinToString("\n"), 0)).text
    }

    private fun Kind.isListKind() = this == Kind.BULLET || this == Kind.CHECK || this == Kind.NUMBER

    /**
     * Tocco sotto l'ultima riga (1.586): il cursore va in fondo. Se l'ultima riga è una voce scritta, se ne apre una nuova
     * uguale (stesso rientro, spunta vuota, numero dopo).
     */
    fun tapBelow(text: String): Edit {
        val last = parse(text).lastOrNull() ?: return Edit(text, text.length)
        if (content(text, last).isBlank()) return Edit(text, text.length)
        // Sotto un testo o un blocco: una riga nuova, vuota, dove si scrive subito (Antonio 2026-12-15).
        if (!last.isList) return Edit(text + "\n", text.length + 1)
        val indent = INDENT.repeat(last.level)
        val pre = indent + when (last.kind) {
            Kind.CHECK -> CHECK
            Kind.NUMBER -> "${last.number + 1}. "
            else -> BULLET
        }
        val t = text + "\n" + pre
        return Edit(t, t.length)
    }

    /**
     * Le righe che si chiudono (1.588): sotto un titolo chiuso (in [folded], per testo del titolo) si nascondono le righe
     * fino al titolo dopo. Dal 2026-12-08 anche una voce di elenco con delle sotto-voci (le voci subito sotto, più
     * rientrate) si chiude. Ogni intervallo comincia dal "\n" in fondo alla riga, così la riga resta intera; una parte già
     * dentro un'altra chiusa non si conta due volte.
     */
    fun foldRanges(text: String, folded: Set<String>): List<IntRange> {
        if (folded.isEmpty()) return emptyList()
        val lines = parse(text)
        val out = mutableListOf<IntRange>()
        lines.forEachIndexed { i, l ->
            if (l.kind != Kind.HEADING && !l.isList) return@forEachIndexed
            if (out.any { l.start in it }) return@forEachIndexed
            if (plainLine(text.substring(l.start, l.end)) !in folded) return@forEachIndexed
            val end = if (l.kind == Kind.HEADING) {
                val next = lines.drop(i + 1).firstOrNull { it.kind == Kind.HEADING }
                if (next != null) next.start - 1 else text.length
            } else {
                children(lines, i).lastOrNull()?.end ?: return@forEachIndexed
            }
            if (end > l.end) out += l.end until end
        }
        return out
    }

    /** Le sotto-voci di una voce: le voci subito sotto, più rientrate (con le loro sotto-voci). */
    private fun children(lines: List<Line>, index: Int): List<Line> {
        val l = lines[index]
        if (!l.isList) return emptyList()
        return lines.drop(index + 1).takeWhile { it.isList && it.level > l.level }
    }

    /** Quante sotto-voci ha la voce alla riga [index] (2026-12-08): zero = niente freccia. */
    fun childCount(text: String, index: Int): Int {
        val lines = parse(text)
        return if (index in lines.indices) children(lines, index).size else 0
    }

    /**
     * Per ogni titolo e voce che si può chiudere, quante righe ha sotto (indice della riga → righe), in una passata sola.
     * L'editor lo chiedeva riga per riga, e ogni volta rileggeva tutta la nota: nelle note lunghe (la Guida) scriveva a scatti.
     */
    fun foldCounts(text: String): Map<Int, Int> {
        val lines = parse(text)
        val out = HashMap<Int, Int>()
        // Titoli: le righe non vuote fino al titolo dopo, contate dal fondo.
        var filled = 0
        for (i in lines.indices.reversed()) {
            val l = lines[i]
            if (l.kind == Kind.HEADING) {
                if (filled > 0) out[i] = filled
                filled = 0
            } else if (text.substring(l.start, l.end).isNotBlank()) filled++
        }
        // Voci: le sotto-voci subito sotto, più rientrate.
        for (i in lines.indices) {
            val l = lines[i]
            if (!l.isList) continue
            var j = i + 1
            while (j < lines.size && lines[j].isList && lines[j].level > l.level) j++
            if (j > i + 1) out[i] = j - i - 1
        }
        return out
    }

    /** Tutte le righe che si possono chiudere (titoli con qualcosa sotto, voci con sotto-voci): per «Chiudi tutto». */
    fun foldKeys(text: String): Set<String> {
        val lines = parse(text)
        return lines.mapIndexedNotNull { i, l ->
            val can = when {
                l.kind == Kind.HEADING -> lines.drop(i + 1).takeWhile { it.kind != Kind.HEADING }.any { text.substring(it.start, it.end).isNotBlank() }
                l.isList -> children(lines, i).isNotEmpty()
                else -> false
            }
            if (can) plainLine(text.substring(l.start, l.end)).takeIf { it.isNotEmpty() } else null
        }.toSet()
    }

    /** Quante righe scritte stanno sotto il titolo che comincia alla riga [index], fino al titolo dopo. */
    fun sectionSize(text: String, index: Int): Int {
        val lines = parse(text)
        return lines.drop(index + 1).takeWhile { it.kind != Kind.HEADING }.count { text.substring(it.start, it.end).isNotBlank() }
    }

    /** I titoli della nota (1.586), per l'indice in cima: dove comincia la riga e il testo. */
    fun headings(text: String): List<Pair<Int, String>> =
        parse(text).filter { it.kind == Kind.HEADING }.map { it.start to plainLine(text.substring(it.start, it.end)) }.filter { it.second.isNotEmpty() }

    /** Il testo che si legge: senza segni di riga né di formato (righe fuori dall'editor). */
    fun plainLine(line: String): String = NoteFormat.plain(NoteMargins.strip(line.substring(kindOf(line).third))).trim()

    /**
     * La riga sotto il titolo nella card Appunti: con delle voci da spuntare "2 di 4 fatte · Documenti, Ombrello"
     * (quelle che mancano), altrimenti la prima riga scritta.
     */
    fun cardLine(body: String): String? {
        val lines = parse(body)
        val items = lines.filter { it.kind == Kind.CHECK }
        if (items.isNotEmpty()) {
            val done = items.count { it.done }
            val left = items.filter { !it.done }.map { plainLine(body.substring(it.start, it.end)) }.filter { it.isNotEmpty() }
            val head = if (done == items.size) "Tutto fatto · ${items.size} di ${items.size}" else "$done di ${items.size} fatte"
            return if (left.isEmpty()) head else "$head · ${left.joinToString(", ")}"
        }
        return body.lineSequence().map { plainLine(it) }.firstOrNull { it.isNotEmpty() }
    }

    /**
     * Al posto del segno di una voce: uno spazio sottile (allargato dall'editor, sopra ci va il cerchio o il pallino) e
     * uno spazio di larghezza zero. Così il posto non è mai l'ultimo carattere della riga e su una voce vuota il cursore
     * sta dopo il cerchio, non in mezzo (1.562). Tutti e due senza "a capo" (1.596): una parola lunga non lascia più il
     * cerchio da solo sulla riga.
     */
    const val PLACE = "\u202F\u2060"

    /** L'aria sopra ogni riga scritta (1.589): un carattere invisibile che l'editor disegna più grande. */
    const val BREATH = "\u200B"

    /**
     * Il testo come lo disegna l'editor: i segni dei formati [hidden] (da [NoteFormat.hidden]) spariscono, il segno di
     * ogni voce diventa [PLACE]. Il cursore non può finire dentro un segno: da lì va sempre dopo.
     */
    class Shown(
        val text: String,
        hidden: List<IntRange> = emptyList(),
        breathe: Boolean = false,
        /** I segni nascosti che diventano un posto visibile (1.596): indice dentro il segno → carattere al suo posto. */
        slots: Map<Int, String> = emptyMap(),
    ) {
        data class Cut(val start: Int, val end: Int, val with: String)

        val lines: List<Line> = parse(text)
        val cuts: List<Cut> = (lines.filter { it.hasMark && it.prefix > 0 }.map { Cut(it.start, it.contentStart, PLACE) } +
            // [breathe] (1.589): uno spazio di larghezza zero all'inizio di ogni riga scritta, che l'editor fa più alto: così
            // c'è aria fra una riga e l'altra (Invio), ma non dentro la stessa riga che va a capo da sola.
            (if (breathe) lines.filter { !(it.hasMark && it.prefix > 0) }.map { Cut(it.start, it.start, BREATH) } else emptyList()) +
            // Un segno nascosto che contiene dei posti si spezza lì: ogni posto è un pezzo a sé, con la sua posizione.
            hidden.flatMap { r ->
                val from = listOf(r.first) + slots.keys.filter { it in r && it != r.first }.sorted()
                from.mapIndexed { i, b -> Cut(b, if (i + 1 < from.size) from[i + 1] else r.last + 1, slots[b] ?: "") }
            })
            .sortedBy { it.start }
            .fold(mutableListOf<Cut>()) { acc, c -> if (acc.isNotEmpty() && c.start < acc.last().end) acc else acc.apply { add(c) } }

        val shown: String = buildString {
            var at = 0
            cuts.forEach { c ->
                append(text, at, c.start)
                append(c.with)
                at = c.end
            }
            append(text, at, text.length)
        }

        /** Un paragrafo del testo disegnato: una riga scritta, da [start] a [end] (con il suo "a capo"), e i suoi rientri. */
        data class Para(val start: Int, val end: Int, val indents: Int)

        /**
         * Un paragrafo per ogni riga scritta (fra un "a capo" e l'altro), con quanti rientri ha il testo: così anche le
         * righe che vanno a capo da sole restano allineate al testo di voci, sotto-voci e citazioni (rientro sospeso).
         * L'ultimo "a capo" del testo resta nell'ultimo paragrafo (la riga vuota in fondo). [skip] = righe nascoste.
         */
        fun paragraphs(skip: (Line) -> Boolean = { false }): List<Para> {
            val byStart = HashMap<Int, Line>()
            lines.forEach { if (!skip(it)) byStart.putIfAbsent(toShown(it.start), it) }
            val out = mutableListOf<Para>()
            var at = 0
            while (true) {
                val nl = shown.indexOf('\n', at)
                val end = if (nl < 0 || nl + 1 >= shown.length) shown.length else nl + 1
                val line = byStart[at]
                val indents = if (line != null && line.hasMark && line.prefix > 0 && !line.isBlock) 1 + line.level else 0
                out += Para(at, end, indents)
                if (end >= shown.length) break
                at = end
            }
            return out
        }

        /** Dove sta nel testo disegnato il posto che comincia a [offset] (un segno diventato visibile); null = non c'è. */
        fun slotAt(offset: Int): Int? {
            var delta = 0
            for (c in cuts) {
                if (c.start > offset) break
                if (c.start == offset && c.end > c.start && c.with.isNotEmpty()) return c.start + delta
                delta += c.with.length - (c.end - c.start)
            }
            return null
        }

        fun toShown(offset: Int): Int {
            var delta = 0
            for (c in cuts) {
                if (offset <= c.start) break
                if (offset < c.end) return c.start + delta + c.with.length
                delta += c.with.length - (c.end - c.start)
            }
            return (offset + delta).coerceIn(0, shown.length)
        }

        fun toText(offset: Int): Int {
            var delta = 0
            for (c in cuts) {
                val s = c.start + delta
                if (offset < s) break
                if (offset <= s + c.with.length) return c.end
                delta += c.with.length - (c.end - c.start)
            }
            return (offset - delta).coerceIn(0, text.length)
        }
    }

    /** Una linea sotto la riga del cursore (1.584); il cursore va nella riga dopo la linea. */
    fun insertDivider(text: String, offset: Int): Edit {
        val l = lineAt(text, offset.coerceIn(0, text.length))
        val blank = text.substring(l.contentStart, l.end).isBlank() && l.kind == Kind.TEXT
        if (blank) {
            // Su una riga vuota la linea va lì.
            val t = text.substring(0, l.start) + DIVIDER + "\n" + text.substring(l.end)
            return Edit(t, l.start + DIVIDER.length + 1)
        }
        // Sotto la riga: se dopo c'è già una riga il cursore va lì, se no se ne apre una nuova.
        val rest = text.substring(l.end)
        val t = text.substring(0, l.end) + "\n" + DIVIDER + (if (rest.isEmpty()) "\n" else "") + rest
        return Edit(t, (l.end + DIVIDER.length + 2).coerceAtMost(t.length))
    }

    /** "Cerca nella nota" (1.579): dove compare [query], senza badare a maiuscole. Vuota = niente. */
    fun matches(text: String, query: String): List<IntRange> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val out = mutableListOf<IntRange>()
        var at = text.indexOf(q, 0, ignoreCase = true)
        while (at >= 0) {
            out += at until at + q.length
            at = text.indexOf(q, at + q.length, ignoreCase = true)
        }
        return out
    }

    /**
     * Un cursore finito dentro il segno di una voce va subito dopo il segno. Su un pezzo unico (tabella, linea,
     * vocale) va in fondo a tutto il pezzo: da lì Invio apre una riga sotto, scrivere va nella riga sotto.
     */
    fun outOfPrefix(text: String, offset: Int): Int {
        // Mai dentro un pezzo (2026-12-09): all'inizio della riga sotto, se c'è; in fondo al pezzo solo se è l'ultima riga.
        blocks(text).firstOrNull { offset >= it.first && offset <= it.last }?.let { return if (it.last < text.length) it.last + 1 else it.last }
        val line = lineAt(text, offset)
        return if (line.hasMark && offset >= line.start && offset < line.contentStart) line.contentStart else offset
    }

    /** Il pezzo unico che contiene [line]: da dove comincia a dove finisce (prima del suo "\n"). Più righe di tabella di fila = una. */
    fun blockOf(text: String, line: Line): IntRange {
        // La bacheca (1.590) si porta dietro le sue schede.
        if (line.kind == Kind.BOARD) return line.start..(boardItems(text, line.index).lastOrNull()?.end ?: line.end)
        if (line.kind != Kind.TABLE) return line.start..line.end
        val lines = parse(text)
        var a = line.index
        var b = line.index
        while (a > 0 && lines[a - 1].kind == Kind.TABLE) a--
        while (b < lines.size - 1 && lines[b + 1].kind == Kind.TABLE) b++
        return lines[a].start..lines[b].end
    }

    /** Tutti i pezzi unici del testo, [blockOf] di ognuno. */
    fun blocks(text: String): List<IntRange> {
        val out = mutableListOf<IntRange>()
        parse(text).filter { it.isBlock }.forEach { l -> if (out.none { l.start in it }) out += blockOf(text, l) }
        return out
    }

    /**
     * La chiave dell'altezza misurata di ogni riga (2026-12-09): il suo testo, e per le righe uguali che vengono dopo anche
     * quante ce ne sono prima ("\u0001" + n). Una tabella nuova ha righe tutte uguali ("|  |  |") ma alte diverse (la prima
     * ha l'aria sopra): con la stessa chiave si rubavano l'altezza a vicenda e l'editor non si fermava più (su e giù).
     */
    fun sizeKeys(text: String): Map<Int, String> {
        val seen = HashMap<String, Int>()
        return parse(text).associate { l ->
            val raw = text.substring(l.start, l.end)
            val n = seen.getOrDefault(raw, 0)
            seen[raw] = n + 1
            l.index to if (n == 0) raw else raw + KEY_SEP + n
        }
    }

    const val KEY_SEP = '\u0001'

    /**
     * Il pezzo acceso (2026-12-09): Indietro all'inizio della riga sotto un pezzo lo accende ([Edit.arm] = dove comincia),
     * il cursore resta dov'è; il prossimo Indietro lo toglie. Null = nessuno (o non c'è più).
     */
    fun armedBlock(text: String, armed: Int?): IntRange? = armed?.let { a -> blocks(text).firstOrNull { it.first == a } }

    /**
     * La tastiera non rompe i pezzi unici (1.589). Scrivere attaccato a una tabella, una linea o un vocale va in una
     * riga nuova sotto; cancellare anche un solo carattere (o Indietro a inizio della riga sotto) toglie tutto il pezzo;
     * Indietro all'inizio del pezzo non lo incolla alla riga sopra. Null = la modifica non li tocca.
     */
    fun guardBlocks(old: String, new: String, cursor: Int = -1, armed: Int? = null): Edit? {
        val blocks = blocks(old)
        if (blocks.isEmpty() || old == new) return null
        // Indietro all'inizio della riga subito sotto un pezzo, vuota o scritta (2026-12-09, una regola sola per tutti i
        // pezzi): il primo lo accende ([Edit.arm], bordo blu) e il cursore resta nella riga; il secondo lo toglie, col suo
        // "\n". Il cursore non entra mai nel pezzo: prima andava in fondo a lui e la maniglia restava sotto il disegno.
        val back = cursor > 0 && cursor <= old.length && new.length == old.length - 1 && new == old.removeRange(cursor - 1, cursor)
        val under = when {
            back -> blocks.firstOrNull { it.last == cursor - 1 && old[cursor - 1] == '\n' }
            new.length == old.length - 1 -> {
                // Senza il cursore: il "\n" tolto, risalendo fra più "a capo" di fila fino a quello attaccato al pezzo.
                var d = 0
                while (d < new.length && old[d] == new[d]) d++
                if (d < old.length && old[d] == '\n' && old.removeRange(d, d + 1) == new) {
                    while (d > 0 && old[d - 1] == '\n' && blocks.none { it.last == d }) d--
                    blocks.firstOrNull { it.last == d }
                } else null
            }
            else -> null
        }
        if (under != null) {
            if (armed != under.first) return Edit(old, under.last + 1, arm = under.first)
            return Edit(old.removeRange(under.first, under.last + 1), under.first)
        }
        // Indietro altrove, con il cursore noto: è proprio lì (fra più "\n" uguali il confronto sbaglierebbe riga).
        if (back && blocks.none { cursor - 1 >= it.first - 1 && cursor - 1 <= it.last }) return null
        var a = 0
        val max = minOf(old.length, new.length)
        while (a < max && old[a] == new[a]) a++
        var s = 0
        while (s < max - a && old[old.length - 1 - s] == new[new.length - 1 - s]) s++
        val b = old.length - s
        val ins = new.substring(a, new.length - s)
        if (a == b) {
            // Solo testo in più, in [a].
            val blk = blocks.firstOrNull { a > it.first && a <= it.last } ?: blocks.firstOrNull { a == it.first && ins.any { c -> c != '\n' } } ?: return null
            // Invio in fondo al pezzo: solo una riga nuova sotto. Senza le regole delle liste: in fondo a una bacheca Invio
            // faceva una scheda vuota nascosta e il testo finiva una riga più giù (2026-12-09).
            if (a == blk.last && ins.startsWith("\n")) return Edit(new, a + ins.length)
            if (a == blk.first) {
                // Davanti al pezzo: il testo va in una riga sua, sopra.
                val piece = if (ins.endsWith("\n")) ins else ins + "\n"
                val t = old.substring(0, a) + piece + old.substring(a)
                return Edit(t, a + ins.trimEnd('\n').length)
            }
            val piece = if (ins.startsWith("\n")) ins else "\n" + ins
            val t = old.substring(0, blk.last) + piece + old.substring(blk.last)
            return Edit(t, blk.last + piece.length)
        }
        // Qualcosa tolto (o sostituito) fra [a] e [b].
        val hit = blocks.filter { a <= it.last && b > it.first }
        if (hit.isEmpty()) {
            // Indietro all'inizio del pezzo: la riga sopra resta dov'è (se era vuota se ne va lei).
            val blk = blocks.firstOrNull { b == it.first && a == it.first - 1 && ins.isEmpty() } ?: return null
            val prevEmpty = a == 0 || old[a - 1] == '\n'
            return if (prevEmpty) null else Edit(old, a)
        }
        if (ins.isNotEmpty()) return Edit(old, hit.first().last)
        if (hit.all { a <= it.first && b >= it.last }) return null
        var from = minOf(a, hit.minOf { it.first })
        val end = hit.maxOf { it.last }
        var to = maxOf(b, end)
        // Con il pezzo se ne va anche il suo "\n" (quello dopo, o quello prima se è l'ultima riga).
        if (to == end) { if (to < old.length) to++ else if (from > 0) from-- }
        return Edit(old.removeRange(from, to), from.coerceAtMost(old.length - (to - from)))
    }

    // ---- 1.590: le idee prese da Notion ----

    /**
     * "Trasforma in": le righe toccate diventano [kind] (Testo = senza segno). A differenza dei tasti della barra non fa
     * avanti e indietro: se lo sono già, restano così.
     */
    fun transform(text: String, selStart: Int, selEnd: Int, kind: Kind): Edit {
        val s = minOf(selStart, selEnd).coerceIn(0, text.length)
        val e = maxOf(selStart, selEnd).coerceIn(0, text.length)
        val touched = parse(text).filter { it.end >= s && it.start <= e }
        if (touched.isEmpty() || touched.any { it.isBlock } || touched.all { it.kind == kind }) return Edit(text, selStart, selEnd)
        if (kind != Kind.TEXT) return setKind(text, selStart, selEnd, kind)
        // Prima tutte uguali, poi lo stesso tasto le riporta a testo.
        val same = setKind(text, selStart, selEnd, Kind.BULLET)
        return setKind(same.text, same.start, same.end, Kind.BULLET)
    }

    /**
     * Una riga-pezzo ([line], senza "\n") sotto la riga di [offset], o al suo posto se è vuota. Il cursore va nella riga
     * vuota subito sotto (1.604, come su Notion), aggiunta se non c'è: prima restava in fondo al pezzo, disegnato sopra
     * la foto o la scheda.
     */
    fun insertBlock(text: String, offset: Int, line: String): Edit {
        val l = lineAt(text, offset.coerceIn(0, text.length))
        val (before, after) = if (text.substring(l.start, l.end).isBlank()) text.substring(0, l.start) to text.substring(l.end)
        else text.substring(0, l.end) + "\n" to text.substring(l.end)
        val blockEnd = before.length + line.length
        // Dopo il pezzo: c'è già una riga vuota (o il testo finisce con un a capo) → il cursore va lì.
        if (after.startsWith("\n") && (after.length == 1 || after[1] == '\n')) return Edit(before + line + after, blockEnd + 1)
        return Edit(before + line + "\n" + after, blockEnd + 1)
    }

    /** Il cursore sotto il pezzo che comincia alla riga [index], in una riga vuota (aggiunta se non c'è), come [insertBlock]. */
    fun belowBlock(text: String, index: Int): Edit {
        val line = parse(text).getOrNull(index) ?: return Edit(text, text.length)
        val end = blockOf(text, line).last
        val after = text.substring(end)
        if (after.startsWith("\n") && (after.length == 1 || after[1] == '\n')) return Edit(text, end + 1)
        return Edit(text.substring(0, end) + "\n" + after, end + 1)
    }

    /** La riga del pezzo appena messo con [insertBlock]: quella sopra il cursore. */
    fun insertedBlockIndex(edit: Edit): Int = (lineAt(edit.text, edit.start).index - 1).coerceAtLeast(0)

    // Due colonne: "‖ sinistra ‖ destra ‖"; un a capo dentro una colonna si tiene come U+2028.
    const val COLUMNS_NEW = "‖  ‖  ‖"
    private val columnsParts = Regex("""^‖ ([^\n]*) ‖ ([^\n]*) ‖\s*$""")

    fun columns(line: String): Pair<String, String> {
        val m = columnsParts.find(line) ?: return "" to ""
        return m.groupValues[1].replace('\u2028', '\n') to m.groupValues[2].replace('\u2028', '\n')
    }

    fun columnsLine(left: String, right: String): String {
        fun clean(c: String) = c.replace('‖', '|').replace('\n', '\u2028')
        return "‖ ${clean(left)} ‖ ${clean(right)} ‖"
    }

    /** Le due colonne tornano righe normali: prima quelle di sinistra, poi quelle di destra. */
    fun uncolumn(text: String, index: Int): String {
        val l = parse(text).getOrNull(index)?.takeIf { it.kind == Kind.COLUMNS } ?: return text
        val (a, b) = columns(text.substring(l.start, l.end))
        val lines = (a.split('\n') + b.split('\n')).filter { it.isNotBlank() }.joinToString("\n")
        return text.substring(0, l.start) + lines + text.substring(l.end)
    }

    /** Una foto nel testo (1.591): la riga che la mostra, e il suo file. */
    private val markRx = Regex("""(?:🖼|🎙|📄|🔗|📰|📝)\uFE0F?\s?""")

    /** Il testo senza i segni a emoji dei pezzi (foto, audio, pagina, link, articolo): per PDF e condivisione (revisione congrua 57). */
    fun withoutMarks(text: String): String = text.replace(markRx, "")

    fun imageLine(path: String): String = "[🖼 Foto](img:$path)"

    fun imagePath(line: String): String? = Regex("""\(img:([^)\n]+)\)""").find(line)?.groupValues?.get(1)

    /** Una sotto-nota: la riga che la apre. */
    fun pageLine(title: String, id: Long): String = "[📄 ${title.replace('[', '(').replace(']', ')').replace('\n', ' ').trim().ifEmpty { "Pagina" }}](nota:$id)"

    fun pageId(line: String): Long? = Regex("""\(nota:(\d+)\)""").find(line)?.groupValues?.get(1)?.toLongOrNull()

    /** L'anteprima di un link: `[🔗 sito](https://…)`. */
    fun bookmarkLine(url: String): String = "[🔗 ${host(url)}]($url)"

    fun bookmarkUrl(line: String): String? = Regex("""\((https?://[^)\s]+)\)""").find(line)?.groupValues?.get(1)

    /** "www.corriere.it/x" → "corriere.it". */
    fun host(url: String): String = url.substringAfter("://").substringBefore('/').substringBefore('?').removePrefix("www.")

    private val bareUrl = Regex("""^https?://[^\s)\]]+$""")

    /**
     * Un indirizzo da solo sulla riga e poi Invio (1.590): la riga diventa la sua anteprima (titolo e immagine).
     * Null = non è questo caso.
     */
    fun autoBookmark(old: String, new: String, cursor: Int): Edit? {
        if (new.length != old.length + 1 || cursor < 1 || cursor > new.length || new[cursor - 1] != '\n') return null
        if (!new.regionMatches(0, old, 0, cursor - 1) || !new.regionMatches(cursor, old, cursor - 1, old.length - cursor + 1)) return null
        val p = cursor - 1
        val line = lineAt(old, p)
        if (line.kind != Kind.TEXT || p != line.end) return null
        val url = old.substring(line.start, line.end).trim()
        if (!bareUrl.matches(url)) return null
        val piece = bookmarkLine(url)
        val t = old.substring(0, line.start) + piece + "\n" + old.substring(line.end)
        return Edit(t, line.start + piece.length + 1)
    }

    /** Le schede della bacheca alla riga [index]: le spunte subito sotto. */
    fun boardItems(text: String, index: Int): List<Line> {
        val lines = parse(text)
        if (lines.getOrNull(index)?.kind != Kind.BOARD) return emptyList()
        return lines.drop(index + 1).takeWhile { it.kind == Kind.CHECK }
    }

    /** Le righe nascoste sotto ogni bacheca: si vedono come schede. */
    fun boardRanges(text: String): List<IntRange> = parse(text).filter { it.kind == Kind.BOARD }.mapNotNull { b ->
        val items = boardItems(text, b.index)
        if (items.isEmpty()) null else b.end until items.last().end
    }

    /** La colonna della bacheca: 0 = da fare, 1 = in corso, 2 = fatto. */
    fun stateOf(line: Line): Int = if (line.done) 2 else if (line.doing) 1 else 0

    /** La voce alla riga [index] va in [state] (0 da fare, 1 in corso, 2 fatto). */
    fun setState(text: String, index: Int, state: Int): String {
        val line = parse(text).getOrNull(index)?.takeIf { it.kind == Kind.CHECK } ?: return text
        val indent = text.substring(line.start, line.contentStart).takeWhile { it == ' ' || it == '\t' }
        val prefix = when (state) { 1 -> DOING; 2 -> DONE; else -> CHECK }
        return text.substring(0, line.start) + indent + prefix + text.substring(line.contentStart)
    }

    /** Il testo della riga [index] (senza il segno) diventa [content]. */
    fun setContent(text: String, index: Int, content: String): String {
        val line = parse(text).getOrNull(index) ?: return text
        return text.substring(0, line.contentStart) + content.replace('\n', ' ') + text.substring(line.end)
    }

    /** Una scheda nuova in fondo alla bacheca della riga [index], in [state]. */
    fun boardAdd(text: String, index: Int, title: String, state: Int = 0): String {
        val lines = parse(text)
        val board = lines.getOrNull(index)?.takeIf { it.kind == Kind.BOARD } ?: return text
        val at = boardItems(text, index).lastOrNull()?.end ?: board.end
        val prefix = when (state) { 1 -> DOING; 2 -> DONE; else -> CHECK }
        return text.substring(0, at) + "\n" + prefix + title.replace('\n', ' ').trim() + text.substring(at)
    }
}
