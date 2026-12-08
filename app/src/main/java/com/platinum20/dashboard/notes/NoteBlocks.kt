package com.platinum20.dashboard.notes

import java.net.URLDecoder
import java.net.URLEncoder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * I pezzi presi da Notion, gruppo B (Antonio 2026-12-08, /mnt/project-files/idee-notion/): il pulsante che scrive righe
 * pronte, il blocco codice, un file dentro la nota e l'Agenda di un giorno. Ognuno è una riga sola del testo, nascosta;
 * l'editor ci disegna sopra. Pure, provate nei test.
 */
object NoteBlocks {
    // ---- Il pulsante: `[Allenamento di oggi](tasto:data,sotto:<righe>)` ----

    /** Cosa fa un pulsante: [lines] sono righe vere della nota (con il loro segno: "[ ] ", "- " o niente). */
    data class Button(val label: String, val lines: List<String>, val withDate: Boolean = true, val atEnd: Boolean = false)

    /** Il pulsante nuovo dal +: la data di oggi e una spunta vuota; il fumetto si apre subito per dire cosa scrive. */
    val NEW_BUTTON = Button("Aggiungi oggi", listOf(NoteLines.CHECK))

    private val buttonRx = Regex("""^\[([^\]\n]*)]\(tasto:(data|nodata),(sotto|fondo):([^)\s]*)\)\s*$""")

    fun buttonLine(b: Button): String {
        val label = b.label.replace('[', '(').replace(']', ')').replace('\n', ' ').trim().ifEmpty { "Pulsante" }
        val lines = URLEncoder.encode(b.lines.joinToString("\n"), "UTF-8").replace("+", "%20")
        return "[$label](tasto:${if (b.withDate) "data" else "nodata"},${if (b.atEnd) "fondo" else "sotto"}:$lines)"
    }

    fun button(line: String): Button? {
        val m = buttonRx.find(line) ?: return null
        val lines = runCatching { URLDecoder.decode(m.groupValues[4], "UTF-8") }.getOrDefault("")
        return Button(m.groupValues[1], if (lines.isEmpty()) emptyList() else lines.split('\n'), m.groupValues[2] == "data", m.groupValues[3] == "fondo")
    }

    fun isButton(line: String): Boolean = buttonRx.matches(line)

    private val dayTitle = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)

    /** "Martedì 8 dicembre": il titoletto che il pulsante mette sopra le righe. */
    fun dayTitle(day: LocalDate): String = day.format(dayTitle).replaceFirstChar { it.uppercase() }

    /**
     * Il tocco sul pulsante alla riga [index]: sotto di lui (o in fondo alla nota) arrivano il titoletto con il giorno e
     * le righe scelte. Il cursore va in fondo alla prima riga scritta, pronto per scriverci.
     */
    fun press(text: String, index: Int, today: LocalDate): NoteLines.Edit {
        val lines = NoteLines.parse(text)
        val l = lines.getOrNull(index) ?: return NoteLines.Edit(text, text.length)
        val b = button(text.substring(l.start, l.end)) ?: return NoteLines.Edit(text, text.length)
        val add = buildList {
            if (b.withDate) add(NoteLines.HEADING + dayTitle(today))
            addAll(b.lines)
        }.ifEmpty { listOf("") }
        val block = add.joinToString("\n")
        val idx = if (b.withDate && add.size > 1) 1 else 0
        val inBlock = (0 until idx).sumOf { add[it].length + 1 } + add[idx].length
        if (b.atEnd) {
            val base = text.trimEnd('\n')
            val out = base + "\n" + block + (if (text.endsWith("\n")) "\n" else "")
            return NoteLines.Edit(out, (base.length + 1 + inBlock).coerceAtMost(out.length))
        }
        val out = text.substring(0, l.end) + "\n" + block + text.substring(l.end)
        return NoteLines.Edit(out, (l.end + 1 + inBlock).coerceAtMost(out.length))
    }

    /** Le righe che il fumetto mostra da cambiare: senza segno davanti (il segno lo dice il chip «Come»). */
    fun plainLines(b: Button): List<String> = b.lines.map { NoteLines.content(it, NoteLines.parse(it).first()) }

    /** Che segno hanno le righe del pulsante: quello della prima riga con un segno. */
    fun linesKind(b: Button): NoteLines.Kind =
        b.lines.map { NoteLines.parse(it).first().kind }.firstOrNull { it == NoteLines.Kind.CHECK || it == NoteLines.Kind.BULLET } ?: NoteLines.Kind.TEXT

    /** Le righe scritte nel fumetto, ognuna col segno di [kind]. Una riga vuota sola = una voce vuota da riempire. */
    fun withKind(plain: List<String>, kind: NoteLines.Kind): List<String> {
        val prefix = when (kind) {
            NoteLines.Kind.CHECK -> NoteLines.CHECK
            NoteLines.Kind.BULLET -> NoteLines.BULLET
            else -> ""
        }
        val rows = plain.map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("") }
        return rows.map { prefix + it }
    }

    /** Una riga del pulsante, leggibile fuori dall'editor (PDF, Cerca): il suo nome. */
    fun buttonLabel(line: String): String = buttonRx.find(line)?.groupValues?.get(1).orEmpty()

    /** Le righe del pulsante in una frase: «la data di oggi + Panca, Trazioni». */
    fun summary(b: Button): String {
        val names = plainLines(b).filter { it.isNotBlank() }.map { it.substringBefore(' ').ifEmpty { it } }
        val parts = listOfNotNull(if (b.withDate) "la data di oggi" else null, names.take(4).joinToString(", ").ifEmpty { null })
        return parts.joinToString(" + ").ifEmpty { "una riga vuota" }
    }

    // ---- Il blocco codice: "```riga 1⏎riga 2```" su una riga sola (gli a capo come U+2028, come le colonne) ----

    private val codeRx = Regex("""^```([^\n]*)```\s*$""")
    const val NEW_CODE = "``````"

    fun isCode(line: String): Boolean = codeRx.matches(line)

    fun code(line: String): String = codeRx.find(line)?.groupValues?.get(1)?.replace(' ', '\n').orEmpty()

    fun codeLine(code: String): String = "```" + code.replace("\r", "").replace('\n', ' ') + "```"

    // ---- Un file: `[Contratto 2026.pdf](file:/percorso/senza/spazi.pdf)` ----

    private val fileRx = Regex("""^\[([^\]\n]*)]\(file:([^)\s]+)\)\s*$""")

    fun isFile(line: String): Boolean = fileRx.matches(line)

    fun fileLine(name: String, path: String): String =
        "[${name.replace('[', '(').replace(']', ')').replace('\n', ' ').trim().ifEmpty { "File" }}](file:$path)"

    fun fileName(line: String): String = fileRx.find(line)?.groupValues?.get(1).orEmpty()

    fun filePath(line: String): String? = fileRx.find(line)?.groupValues?.get(2)

    /** I percorsi dei file dentro [text]. */
    fun filePaths(text: String): List<String> = text.lines().mapNotNull(::filePath)

    /** Il nome del file sul telefono: niente spazi né parentesi (il percorso sta dentro un link). */
    fun safeName(name: String): String =
        name.replace(Regex("""[^\p{L}\p{N}._-]+"""), "_").trim('_').take(60).ifEmpty { "file" }

    /** "PDF", "DOCX", "TXT": il tipo sul riquadro del file. */
    fun ext(name: String): String = name.substringAfterLast('.', "").uppercase().take(4).ifEmpty { "FILE" }

    fun isPdf(name: String): Boolean = name.lowercase().endsWith(".pdf")

    /** Si leggono come testo dentro Canvas. */
    fun isText(name: String): Boolean = name.substringAfterLast('.', "").lowercase() in setOf("txt", "md", "csv", "json", "log", "ics", "xml")

    fun isImage(name: String): Boolean = name.substringAfterLast('.', "").lowercase() in setOf("jpg", "jpeg", "png", "webp", "gif", "heic")

    /** "1,4 MB", "820 KB". */
    fun size(bytes: Long): String = when {
        bytes >= 1_000_000 -> String.format(Locale.ITALIAN, "%.1f MB", bytes / 1_000_000.0)
        bytes >= 1_000 -> "${bytes / 1_000} KB"
        else -> "$bytes byte"
    }

    /** La riga sotto il nome: «12 pagine · 1,4 MB». */
    fun fileDetail(pages: Int?, bytes: Long): String =
        listOfNotNull(pages?.let { if (it == 1) "1 pagina" else "$it pagine" }, size(bytes)).joinToString(" · ")

    // ---- L'Agenda di un giorno: `[Agenda del giorno](giorno:2026-12-08)` ----

    private val dayRx = Regex("""^\[[^\]\n]*]\(giorno:(\d{4}-\d{2}-\d{2})\)\s*$""")

    fun isDay(line: String): Boolean = dayRx.matches(line)

    fun dayLine(day: LocalDate): String = "[Agenda del giorno](giorno:$day)"

    fun day(line: String): LocalDate? = dayRx.find(line)?.groupValues?.get(1)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    private val dayHead = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)
    private val dayHeadYear = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN)

    /** L'intestazione del blocco: «AGENDA DI OGGI», «AGENDA DI LUNEDÌ 7 DICEMBRE». */
    fun dayHead(day: LocalDate, today: LocalDate): String = when (day) {
        today -> "Agenda di oggi"
        today.minusDays(1) -> "Agenda di ieri"
        today.plusDays(1) -> "Agenda di domani"
        else -> "Agenda di " + day.format(if (day.year == today.year) dayHead else dayHeadYear)
    }

    /** Il testo leggibile di una riga-blocco nuova (PDF, Cerca, Condividi, Ascolta); null = non è uno di questi. */
    fun readable(line: String): String? = when {
        isButton(line) -> null
        isCode(line) -> code(line).replace('\n', ' ')
        isFile(line) -> fileName(line)
        isDay(line) -> day(line)?.let { "Agenda del " + it.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ITALIAN)) }
        else -> null
    }
}
