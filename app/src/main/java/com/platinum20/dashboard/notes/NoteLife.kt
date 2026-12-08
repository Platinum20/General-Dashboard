package com.platinum20.dashboard.notes

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Quando una nota si rifà da sola (idea Notion 3, Antonio 2026-12-08): ogni giorno, ogni settimana in un giorno
 * (1 = lunedì … 7 = domenica) o ogni mese in un giorno (1…28, così c'è in tutti i mesi). [last] = l'ultima copia fatta.
 */
data class NoteRemake(val every: Every, val day: Int = 1, val last: LocalDate? = null) {
    enum class Every { DAY, WEEK, MONTH }

    /** Il primo giorno buono dopo [after] (escluso). */
    fun nextAfter(after: LocalDate): LocalDate = when (every) {
        Every.DAY -> after.plusDays(1)
        Every.WEEK -> {
            var d = after.plusDays(1)
            while (d.dayOfWeek.value != day.coerceIn(1, 7)) d = d.plusDays(1)
            d
        }
        Every.MONTH -> {
            val dom = day.coerceIn(1, 28)
            val here = after.withDayOfMonth(dom)
            if (here.isAfter(after)) here else after.plusMonths(1).withDayOfMonth(dom)
        }
    }

    /** Da rifare oggi: mai fatta, o è passato il giorno dopo l'ultima. */
    fun due(today: LocalDate): Boolean {
        val l = last ?: return matches(today)
        return !nextAfter(l).isAfter(today)
    }

    /** Oggi è uno dei giorni della regola. */
    fun matches(date: LocalDate): Boolean = when (every) {
        Every.DAY -> true
        Every.WEEK -> date.dayOfWeek.value == day
        Every.MONTH -> date.dayOfMonth == day
    }

    /** "ogni giorno", "ogni lunedì", "ogni mese, il 3". */
    val label: String
        get() = when (every) {
            Every.DAY -> "ogni giorno"
            Every.WEEK -> "ogni " + NoteLife.dayName(day)
            Every.MONTH -> "ogni mese, " + if (day == 8 || day == 11) "l'$day" else "il $day"
        }

    /** Per il file delle note: "WEEK:1:2026-12-07". */
    fun encode(): String = listOfNotNull(every.name, day.toString(), last?.toString()).joinToString(":")

    companion object {
        fun decode(raw: String?): NoteRemake? {
            if (raw.isNullOrBlank()) return null
            val p = raw.split(':')
            val every = runCatching { Every.valueOf(p[0]) }.getOrNull() ?: return null
            val day = p.getOrNull(1)?.toIntOrNull() ?: 1
            val last = p.getOrNull(2)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            return NoteRemake(every, day, last)
        }
    }
}

/**
 * La vita di una nota (idee Notion 1 e 3, Antonio 2026-12-08), tutto puro: il Cestino di 30 giorni e le note che si
 * rifanno da sole.
 */
object NoteLife {
    /** Quanto resta una nota nel Cestino prima di sparire per sempre. */
    const val TRASH_DAYS = 30L

    /** Il tag che fa di una nota uno dei tuoi modelli. */
    const val TEMPLATE_TAG = "modello"

    private val days = listOf("lunedì", "martedì", "mercoledì", "giovedì", "venerdì", "sabato", "domenica")
    private val shortDays = listOf("Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom")

    fun dayName(day: Int): String = days[(day.coerceIn(1, 7)) - 1]
    fun shortDay(day: Int): String = shortDays[(day.coerceIn(1, 7)) - 1]

    /** Una nota eliminata va nel Cestino (senza le copie con lo stesso id) con il momento in cui è stata tolta. */
    fun toTrash(d: NotesData, id: Long, now: Long): NotesData {
        val n = d.notes.firstOrNull { it.id == id } ?: return d
        return d.copy(notes = d.notes.filter { it.id != id }, trash = listOf(n.copy(deletedAt = now)) + d.trash.filter { it.id != id })
    }

    /** Dal Cestino torna fra le note, com'era (fuori dall'archivio se ci era finita). */
    fun fromTrash(d: NotesData, id: Long): NotesData {
        val n = d.trash.firstOrNull { it.id == id } ?: return d
        return d.copy(trash = d.trash.filter { it.id != id }, notes = listOf(n.copy(deletedAt = null)) + d.notes.filter { it.id != id })
    }

    /** Il Cestino senza le note che ci stanno da più di 30 giorni. */
    fun purge(d: NotesData, now: Long): NotesData {
        val limit = now - TRASH_DAYS * 24 * 60 * 60 * 1000
        val keep = d.trash.filter { (it.deletedAt ?: now) > limit }
        return if (keep.size == d.trash.size) d else d.copy(trash = keep)
    }

    /** Quanti giorni restano a una nota nel Cestino (almeno 1, finché c'è). */
    fun daysLeft(deletedAt: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val gone = Instant.ofEpochMilli(deletedAt).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return (TRASH_DAYS - ChronoUnit.DAYS.between(gone, today)).coerceAtLeast(1)
    }

    /** La riga sotto il nome nel Cestino: "eliminata ieri · resta 29 giorni". */
    fun trashLine(deletedAt: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val gone = Instant.ofEpochMilli(deletedAt).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val whenGone = when (ChronoUnit.DAYS.between(gone, today)) {
            0L -> "oggi"
            1L -> "ieri"
            else -> "il ${gone.dayOfMonth} ${months[gone.monthValue - 1]}"
        }
        val left = daysLeft(deletedAt, now, zone)
        return "eliminata $whenGone · " + if (left == 1L) "resta 1 giorno" else "resta $left giorni"
    }

    private val months = listOf("gen", "feb", "mar", "apr", "mag", "giu", "lug", "ago", "set", "ott", "nov", "dic")

    /** Il testo della copia nuova: lo stesso titolo, le spunte vuote, senza #modello (la copia non è un modello). */
    fun copyText(text: String): String {
        val tag = Regex("(^|\\s)#${TEMPLATE_TAG}(?![\\p{L}\\d_])", RegexOption.IGNORE_CASE)
        return NoteLines.uncheckAll(text).lines().mapNotNull { line ->
            if (!tag.containsMatchIn(line)) return@mapNotNull line
            line.replace(tag, "").trimEnd().takeIf { it.isNotBlank() }
        }.joinToString("\n").trimEnd()
    }

    /**
     * Le note con una regola che oggi va rifatta: la copia di prima (se c'è ancora fuori dall'archivio) va in archivio,
     * quella nuova arriva in cima con le spunte vuote. [newId] dà gli id nuovi.
     */
    fun remakeDue(d: NotesData, today: LocalDate, now: Long, newId: () -> Long): NotesData {
        val due = d.notes.filter { it.remake?.due(today) == true && it.deletedAt == null }
        if (due.isEmpty()) return d
        var notes = d.notes
        val made = mutableListOf<Note>()
        due.forEach { model ->
            notes = notes.map {
                when {
                    it.madeFrom == model.id && it.archivedAt == null -> it.copy(archivedAt = now)
                    it.id == model.id -> it.copy(remake = model.remake?.copy(last = today))
                    else -> it
                }
            }
            made += Note(newId(), copyText(model.text), now, createdAt = now, emoji = model.emoji, madeFrom = model.id)
        }
        return d.copy(notes = made + notes)
    }

    /** "12 novembre", "ieri alle 22:10", "oggi alle 9:05": quando, per le Info della nota. */
    fun infoWhen(at: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val t = Instant.ofEpochMilli(at).atZone(zone)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val hour = "${t.hour}:${t.minute.toString().padStart(2, '0')}"
        return when (ChronoUnit.DAYS.between(t.toLocalDate(), today)) {
            0L -> "oggi alle $hour"
            1L -> "ieri alle $hour"
            else -> "${t.dayOfMonth} " + fullMonths[t.monthValue - 1] + if (t.year != today.year) " ${t.year}" else ""
        }
    }

    private val fullMonths = listOf("gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre")

    /** "840 parole · 4 minuti da leggere" (200 parole al minuto, almeno 1). */
    fun lengthLine(text: String): String {
        val w = NoteText.words(NoteFormat.plain(text))
        val minutes = ((w + 199) / 200).coerceAtLeast(1)
        return (if (w == 1) "1 parola" else "$w parole") + " · " + if (minutes == 1) "1 minuto da leggere" else "$minutes minuti da leggere"
    }

    /** "3 sotto-note, 5 foto, 1 tabella": cosa c'è dentro, null se solo testo. */
    fun insideLine(text: String, photos: Int): String? {
        val lines = NoteLines.parse(text)
        var tables = 0
        var inTable = false
        lines.forEach { l ->
            val t = l.kind == NoteLines.Kind.TABLE
            if (t && !inTable) tables++
            inTable = t
        }
        val pages = lines.count { it.kind == NoteLines.Kind.PAGE }
        val images = lines.count { it.kind == NoteLines.Kind.IMAGE } + photos
        val audio = lines.count { it.kind == NoteLines.Kind.AUDIO }
        val checks = Checklist.progress(text)?.second ?: 0
        val parts = listOfNotNull(
            pages.takeIf { it > 0 }?.let { if (it == 1) "1 sotto-nota" else "$it sotto-note" },
            images.takeIf { it > 0 }?.let { "$it foto" },
            tables.takeIf { it > 0 }?.let { if (it == 1) "1 tabella" else "$it tabelle" },
            audio.takeIf { it > 0 }?.let { if (it == 1) "1 vocale" else "$it vocali" },
            checks.takeIf { it > 0 }?.let { if (it == 1) "1 spunta" else "$it spunte" },
        )
        return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }
}
