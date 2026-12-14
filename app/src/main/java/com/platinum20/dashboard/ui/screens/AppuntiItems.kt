package com.platinum20.dashboard.ui.screens

import com.platinum20.dashboard.agenda.AgendaItem
import com.platinum20.dashboard.media.coverImage
import com.platinum20.dashboard.notes.TaskItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Le righe degli Appunti (card in Home e pagina): le cose senza giorno dell'Agenda ([com.platinum20.dashboard.agenda.AgendaBook.loose]:
 * da fare e note) più quello che hai salvato (video, brani, articoli), con la loro riga sotto.
 */

private fun dayOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

/**
 * La riga sotto una nota con foto (1.482): "Foto", e se nel testo c'è altro oltre al titolo il suo inizio
 * ("Foto · scade a marzo 2028"). Una riga sola.
 */
internal fun photoLine(note: com.platinum20.dashboard.notes.Note): String? {
    if (note.photo.isEmpty()) return null
    val more = note.text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.drop(1).firstOrNull()
        ?.let(com.platinum20.dashboard.notes.NoteFormat::plain)
    // Con più foto si dice quante (1.529).
    val head = if (note.photos.size > 1) "${note.photos.size} foto" else "Foto"
    return if (more == null) head else "$head · $more"
}

internal enum class LooseKind { TODO, NOTE, PHOTO, SAVED }

/** Una riga della card "Per dopo": a sinistra la spunta o l'immagine, il nome, al massimo una riga sotto. */
internal data class LooseItem(
    val key: String,
    val kind: LooseKind,
    val title: String,
    val line: String? = null,
    /** Indirizzo dell'anteprima o percorso della foto; vuoto = l'icona del tipo. */
    val image: String = "",
    val done: Boolean = false,
    /** La cosa dell'Agenda dietro la riga (da fare o nota): la apre e ne dà le azioni. */
    val row: AgendaItem? = null,
    /** Fissata in cima (Antonio, 2026-11-13): qualsiasi cosa di Per dopo, non solo le note. */
    val pinned: Boolean = false,
    /** Quando è finita nell'archivio (fatta o archiviata): divide la pagina per giorno o per mese. */
    val at: Long? = null,
    /** Un video, un brano o un podcast salvato (2026-11-21, Antonio): sta anche in Appunti, con la sua copertina. */
    val saved: com.platinum20.dashboard.capture.SavedLinks.Later? = null,
    /** Il simbolo della nota (2026-12-02): si disegna nel riquadro a sinistra, non più davanti al titolo. */
    val symbol: String? = null,
    /** Un articolo salvato dalle News (Antonio 2 dic): sta anche in Appunti, con la sua foto; si apre nel lettore. */
    val article: com.platinum20.dashboard.capture.SavedLinks.ToRead? = null,
    /** La riga sotto in arancio: una cosa da fare con data già passata ("Ieri alle 09:00"). */
    val urgent: Boolean = false,
    /** Importante (idea 10): «!» arancio davanti al nome, in cima alle cose da fare. */
    val important: Boolean = false,
    /** Un'altra cosa da fare uguale (idea 55): la bolla offre «Unisci». */
    val twin: Long? = null,
)

/**
 * Quando va fatta una cosa da fare con data, sotto il nome in Da fare (Antonio, 2026-12-01):
 * "Oggi alle 18:00", "Ieri alle 09:00", "Ven 4 alle 10:00".
 */
internal fun todoWhen(dueAt: Long, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): String {
    val at = Instant.ofEpochMilli(dueAt).atZone(zone)
    return com.platinum20.dashboard.today.Upcoming.dayLabel(at.toLocalDate(), today) + " alle " + at.format(DateTimeFormatter.ofPattern("HH:mm"))
}

/** La riga sotto una cosa da fare in Da fare: il testo e se va in arancio. */
internal data class TodoLine(val text: String?, val urgent: Boolean = false)

/** Da quanti giorni aspetta una cosa senza data perché si dica (idea R3-6). */
internal const val TODO_OLD_DAYS = 7L

/** Da quante volte rimandata si dice in arancio (idea 54). */
internal const val TODO_SNOOZES = 2

/** Due cose da fare uguali (idea 55): lo stesso testo, senza maiuscole, spazi e punti in fondo. */
internal fun sameTodo(a: String, b: String): Boolean {
    fun norm(t: String) = t.trim().lowercase(java.util.Locale.ITALIAN).replace(Regex("\\s+"), " ").trimEnd('.', '!', '?')
    return norm(a).isNotEmpty() && norm(a) == norm(b)
}

/** L'altra cosa da fare aperta uguale a [t], se c'è (idea 55). */
internal fun twinOf(t: TaskItem, tasks: List<TaskItem>): TaskItem? =
    tasks.firstOrNull { it.id != t.id && !it.done && sameTodo(it.text, t.text) }

/**
 * La riga sotto una cosa da fare (idee R3-6, 11, 53, 54, 55): sempre nello stesso ordine, quando › rimandata ›
 * c'è due volte › luogo › passi fatti › appunti, e per una senza data «da 12 giorni». In arancio se è già passata o
 * se è stata rimandata tante volte.
 */
internal fun todoLine(t: TaskItem, today: LocalDate, twin: Boolean = false, zone: ZoneId = ZoneId.systemDefault()): TodoLine {
    if (t.done) return TodoLine(t.notes.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() })
    val due = t.dueAt
    val late = due != null && Instant.ofEpochMilli(due).atZone(zone).toLocalDate().isBefore(today)
    val snoozed = t.snoozes >= TODO_SNOOZES
    // La prima riga degli appunti conta anche lei: per Checklist la prima riga è il titolo.
    val steps = com.platinum20.dashboard.notes.Checklist.progress("\n" + t.notes)
    val note = t.notes.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }?.takeIf { steps == null }
    val age = java.time.temporal.ChronoUnit.DAYS.between(Instant.ofEpochMilli(t.createdAt).atZone(zone).toLocalDate(), today)
    val parts = listOfNotNull(
        due?.let { todoWhen(it, today, zone) },
        if (snoozed) "rimandata ${t.snoozes} volte" else null,
        if (twin) "c'è due volte" else null,
        t.place.trim().takeIf { it.isNotEmpty() }?.let { "⌖ $it" },
        steps?.let { (done, total) -> "$done di $total" },
        note?.let { "✎ $it" },
        if (due == null && age >= TODO_OLD_DAYS) "da $age giorni" else null,
    )
    return TodoLine(parts.joinToString(" · ").ifEmpty { null }, urgent = late || snoozed)
}

/**
 * Le fissate prima di tutto, di qualsiasi tipo (Antonio, 2026-11-13: prima una nota fissata restava sotto le cose da
 * fare e sembrava che "Fissa in alto" non facesse niente); fra loro e fra le altre l'ordine resta quello di sempre.
 */
internal fun List<LooseItem>.pinnedFirst(): List<LooseItem> = sortedByDescending { it.pinned }

/**
 * Tutte le cose senza scadenza, nessuna nascosta: le fissate in cima, poi quelle da fare, le note fissate,
 * poi note, foto e cose salvate dalla più nuova; in fondo le cose spuntate oggi (per poterle rimettere).
 */
internal fun looseItems(loose: List<AgendaItem>, notes: List<com.platinum20.dashboard.notes.Note>, today: LocalDate): List<LooseItem> {
    val rows = loose.distinctBy { it.key }
    val tasks = rows.mapNotNull { it.task }
    val todo = rows.filter { it.task != null }.map { r ->
        val t = r.task!!
        val twin = if (t.done) null else twinOf(t, tasks)
        val line = todoLine(t, today, twin != null)
        LooseItem(r.key, LooseKind.TODO, t.text, line.text,
            done = t.done, row = r, pinned = t.pinned, urgent = line.urgent, important = t.important && !t.done, twin = twin?.id)
    }.sortedByDescending { it.important }
    val live = notes.filter { it.archivedAt == null }
    val others = buildList<Pair<Pair<Boolean, Long>, LooseItem>> {
        rows.mapNotNull { r -> r.note?.let { r to it } }.forEach { (r, n) -> add((n.pinned to n.createdAt) to noteItem(r, n)) }
        // I media salvati (2026-11-21, Antonio): oltre che in Media anche in Appunti, con la copertina. Dal 2 dic anche
        // gli articoli salvati dalle News: tutto quello che salvi finisce qui.
        com.platinum20.dashboard.capture.SavedLinks.later(live).forEach { l -> add((l.note.pinned to l.note.createdAt) to savedItem(l)) }
        com.platinum20.dashboard.capture.SavedLinks.toRead(live).forEach { a -> add((a.note.pinned to a.note.createdAt) to articleItem(a)) }
    }.sortedWith(compareByDescending<Pair<Pair<Boolean, Long>, LooseItem>> { it.first.first }.thenByDescending { it.first.second }).map { it.second }
    return (todo.filter { !it.done } + others + todo.filter { it.done }).distinctBy { it.key }.pinnedFirst()
}

private fun noteItem(r: AgendaItem, n: com.platinum20.dashboard.notes.Note): LooseItem {
    val photo = n.photo.isNotEmpty()
    // Con delle voci da spuntare "2 di 4 fatte · Documenti, Ombrello" (1.555), se no la prima riga senza segni.
    val more = com.platinum20.dashboard.notes.NoteLines.cardLine(n.body)
    return LooseItem(r.key, if (photo) LooseKind.PHOTO else LooseKind.NOTE, n.plainTitle.ifBlank { if (photo) "Foto" else "Nota" },
        if (photo) photoLine(n) else noteLine(more), image = n.photo, row = r, pinned = n.pinned, symbol = n.emoji)
}

/** La seconda riga di un appunto dice il tipo (1.616, Antonio: "capisci meglio"): "Nota · Libro per mamma…". */
internal fun noteLine(more: String?): String = if (more.isNullOrBlank()) "Nota" else "Nota · $more"

/**
 * La card Da fare unita agli Appunti (1.616, Antonio 2026-11-24, mockup da-fare-appunti A3): gli appunti senza le note
 * già mostrate come lista più su, così una nota compare una volta sola.
 */
internal fun List<LooseItem>.withoutLists(listIds: Set<Long>): List<LooseItem> = filterNot { it.row?.note?.id in listIds }

/** Quante cose da fare mostra la card in Home; le altre stanno nella pagina ("altre N ›"). */
internal const val HOME_TODO_MAX = 5

/** Il sottotitolo della pagina unita: "3 da fare · 2 appunti" (le cose fatte stanno sopra ADESSO, non si contano). Lo zero non si dice. */
internal fun laterPageLine(active: Int, jottings: Int): String = listOfNotNull(
    active.takeIf { it > 0 }?.let { "$it da fare" },
    jottings.takeIf { it > 0 }?.let { if (it == 1) "1 appunto" else "$it appunti" },
).joinToString(" · ").ifEmpty { "Niente da fare" }

private fun savedItem(l: com.platinum20.dashboard.capture.SavedLinks.Later): LooseItem = LooseItem(
    "saved-${l.note.id}", LooseKind.SAVED, l.item.title.ifBlank { LaterText.subtitle(l.item) }, LaterText.subtitle(l.item),
    image = l.item.coverImage(),
    pinned = l.note.pinned, saved = l,
)

internal fun articleItem(a: com.platinum20.dashboard.capture.SavedLinks.ToRead): LooseItem = LooseItem(
    "article-${a.note.id}", LooseKind.SAVED, a.article.title.ifBlank { a.article.source }, a.article.source.ifBlank { "Articolo" },
    image = a.article.image, pinned = a.note.pinned, article = a,
)

/**
 * Gli appunti divisi (Antonio 2 dic): prima le note e le foto, poi in fondo, ognuno dopo un divisore, i media salvati
 * («Media») e gli articoli salvati («News»).
 */
internal data class AppuntiParts(val notes: List<LooseItem>, val media: List<LooseItem>, val news: List<LooseItem>)

internal fun List<LooseItem>.appuntiParts(): AppuntiParts = AppuntiParts(
    notes = filter { it.saved == null && it.article == null },
    media = filter { it.saved != null },
    news = filter { it.article != null },
)

/** La card "Da fare" (1.532, Antonio): solo le cose da spuntare. */
internal fun List<LooseItem>.todos(): List<LooseItem> = filter { it.kind == LooseKind.TODO }

/** La card "Appunti" (1.532, Antonio): note e foto, quello che non si spunta. */
internal fun List<LooseItem>.jottings(): List<LooseItem> = filter { it.kind == LooseKind.NOTE || it.kind == LooseKind.PHOTO || it.kind == LooseKind.SAVED }

/** L'archivio di Appunti: le note messe da parte, dall'ultima archiviata. Le cose salvate (video, articoli) no: stanno in Media e News. */
internal fun archivedNotes(notes: List<com.platinum20.dashboard.notes.Note>): List<LooseItem> = notes
    .filter { it.archivedAt != null && !com.platinum20.dashboard.capture.SavedLinks.livesElsewhere(it) }
    .sortedByDescending { it.archivedAt }
    .map { n -> noteItem(AgendaItem.of(n, dayOf(n.archivedAt!!)), n).copy(at = n.archivedAt) }
    .pinnedFirst()

/**
 * L'archivio di Da fare (Antonio, 2026-11-12): le cose da fare spuntate, dalla più recente. Nella card restano solo
 * quelle da fare; queste si vedono toccando la card.
 */
internal fun archivedItems(tasks: List<TaskItem>): List<LooseItem> = tasks
    .filter { it.tickable && it.done }
    .sortedByDescending { it.doneAt ?: it.createdAt }
    .map { t ->
        val row = AgendaItem.of(t, dayOf(t.doneAt ?: t.createdAt))
        LooseItem(row.key, LooseKind.TODO, t.text, t.notes.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }, done = true, row = row, pinned = t.pinned, at = t.doneAt ?: t.createdAt)
    }
    .pinnedFirst()

/** Un gruppo di cose vecchie nella pagina di Da fare o Appunti: "Ieri", "Lun 16", "Ottobre". */
internal data class ArchiveGroup(val label: String, val items: List<LooseItem>)

private val ARCHIVE_DAYS = listOf("Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom")
private val ARCHIVE_MONTHS = listOf("Gennaio", "Febbraio", "Marzo", "Aprile", "Maggio", "Giugno", "Luglio", "Agosto", "Settembre", "Ottobre", "Novembre", "Dicembre")

/**
 * Le cose vecchie sopra la linea ADESSO, come il passato nel Calendario (1.539, Antonio, mockup archivi-card 1):
 * la più vecchia in cima, quella appena fatta subito sopra la linea. Le fatte per giorno, gli archiviati per mese.
 */
internal fun archiveGroups(items: List<LooseItem>, byMonth: Boolean, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<ArchiveGroup> {
    fun day(item: LooseItem) = java.time.Instant.ofEpochMilli(item.at ?: 0L).atZone(zone).toLocalDate()
    fun label(d: LocalDate): String = if (byMonth) {
        ARCHIVE_MONTHS[d.monthValue - 1] + if (d.year != today.year) " ${d.year}" else ""
    } else when (d) {
        today -> "Oggi"
        today.minusDays(1) -> "Ieri"
        // Nell'ultima settimana il giorno della settimana, prima la data: "Lun 16", "3 ott", "3 ott 2025".
        else -> if (today.toEpochDay() - d.toEpochDay() < 7) "${ARCHIVE_DAYS[d.dayOfWeek.value - 1]} ${d.dayOfMonth}"
        else "${d.dayOfMonth} ${ARCHIVE_MONTHS[d.monthValue - 1].take(3).lowercase()}" + if (d.year != today.year) " ${d.year}" else ""
    }
    fun key(d: LocalDate) = if (byMonth) d.withDayOfMonth(1) else d
    return items.sortedBy { it.at ?: 0L }
        .groupBy { key(day(it)) }
        .toSortedMap()
        .map { (d, list) -> ArchiveGroup(label(d), list) }
}

/** La card mostra solo le cose ancora da fare: le spuntate stanno nell'archivio. */
internal fun List<LooseItem>.pending(): List<LooseItem> = filterNot { it.done }


/** Una parte della card Appunti in Home, nell'ordine in cui si vede. */
internal sealed interface AppuntiPart {
    /** Le cose trovate da sole (notifiche, SMS, posta) che aspettano Aggiungi. */
    data object Found : AppuntiPart
    /** Le cose da fare, al massimo [HOME_TODO_MAX]; [more] = quante restano nella pagina. */
    data class Todos(val items: List<LooseItem>, val more: Int) : AppuntiPart
    data class Habits(val habits: List<com.platinum20.dashboard.notes.Habit>) : AppuntiPart
    /** Le note con delle spunte, una riga ciascuna. */
    data class Lists(val rows: List<com.platinum20.dashboard.notes.NoteLists.Row>) : AppuntiPart
    data class Notes(val items: List<LooseItem>) : AppuntiPart
    /** I salvati, «Media» o «News», ognuno col suo titoletto. */
    data class Saved(val label: String, val items: List<LooseItem>) : AppuntiPart
}

/** La card Appunti in Home: le sue parti non vuote in ordine e il numero accanto al titolo. */
internal data class AppuntiCard(val parts: List<AppuntiPart>, val count: Int) {
    val empty: Boolean get() = parts.isEmpty()
}

/**
 * Che cosa mostra la card Appunti (Antonio, 2026-11-24 A3): le cose trovate da sole, le cose da fare, le abitudini,
 * le liste delle note, una riga sottile, le note e foto, in fondo i salvati Media e News. Una nota già mostrata come
 * lista non torna fra le note. Il numero conta quello che c'è ancora da fare: cose da fare, abitudini di oggi, liste
 * aperte, cose trovate.
 */
internal fun appuntiCard(
    todos: List<LooseItem>,
    jottings: List<LooseItem>,
    habits: List<com.platinum20.dashboard.notes.Habit>,
    lists: List<com.platinum20.dashboard.notes.NoteLists.Row>,
    found: Int,
    today: LocalDate,
): AppuntiCard {
    val below = jottings.withoutLists(lists.map { it.noteId }.toSet()).appuntiParts()
    val shown = todos.take(HOME_TODO_MAX)
    val parts = buildList {
        if (found > 0) add(AppuntiPart.Found)
        if (shown.isNotEmpty()) add(AppuntiPart.Todos(shown, todos.size - shown.size))
        if (habits.isNotEmpty()) add(AppuntiPart.Habits(habits))
        if (lists.isNotEmpty()) add(AppuntiPart.Lists(lists))
        if (below.notes.isNotEmpty()) add(AppuntiPart.Notes(below.notes))
        if (below.media.isNotEmpty()) add(AppuntiPart.Saved("Media", below.media))
        if (below.news.isNotEmpty()) add(AppuntiPart.Saved("News", below.news))
    }
    return AppuntiCard(parts, todos.size + habits.count { !it.isDone(today) } + lists.count { it.open > 0 } + found)
}
