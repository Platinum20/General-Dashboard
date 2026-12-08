package com.platinum20.dashboard.notes

import java.time.LocalDate

/**
 * Le Raccolte (idee Notion, 2026-12-08): la pagina di un'#etichetta diventa una bacheca, una galleria o una tabella,
 * e ogni nota ha uno stato (Da fare, In corso, Fatto, o i nomi scelti) e una data che va in Agenda.
 * Qui solo la logica pura: chi sta in quale colonna, il filtro, l'ordine, il blocco «Raccolta» dentro una nota.
 */
enum class CollectionView(val label: String) { LISTA("Lista"), BACHECA("Bacheca"), GALLERIA("Galleria"), TABELLA("Tabella") }

enum class CollectionSort(val label: String) { RECENTI("Recenti"), NOME("Nome"), DATA("Data"), STATO("Stato") }

/** Come si mostra la raccolta di un'etichetta. [filter] = solo le note con quello stato; null = tutte. */
data class CollectionSetup(
    val tag: String,
    val view: CollectionView = CollectionView.LISTA,
    val states: List<String> = Collections.DEFAULT_STATES,
    val filter: String? = null,
    val sort: CollectionSort = CollectionSort.RECENTI,
)

object Collections {
    val DEFAULT_STATES = listOf("Da fare", "In corso", "Fatto")
    const val MAX_STATES = 6

    fun norm(tag: String): String = tag.trim().removePrefix("#").lowercase()

    /** La raccolta di [tag] come l'ha lasciata: se non l'ha mai toccata, una Lista con gli stati di partenza. */
    fun setup(all: List<CollectionSetup>, tag: String): CollectionSetup = norm(tag).let { t -> all.firstOrNull { it.tag == t } ?: CollectionSetup(t) }

    /** Lo stato della nota in questa raccolta: quello scelto se esiste ancora, se no il primo («Da fare»). */
    fun statusOf(note: Note, setup: CollectionSetup): String = note.status?.takeIf { it in setup.states } ?: setup.states.first()

    /** Le note da mostrare: col filtro e nell'ordine scelto. */
    fun shown(notes: List<Note>, setup: CollectionSetup): List<Note> {
        val kept = if (setup.filter == null || setup.filter !in setup.states) notes else notes.filter { statusOf(it, setup) == setup.filter }
        return when (setup.sort) {
            CollectionSort.RECENTI -> kept.sortedByDescending { it.updatedAt }
            CollectionSort.NOME -> kept.sortedBy { it.plainTitle.lowercase() }
            CollectionSort.DATA -> kept.sortedWith(compareBy<Note>({ it.due == null }, { it.due }, { -it.updatedAt }))
            CollectionSort.STATO -> kept.sortedWith(compareBy<Note>({ setup.states.indexOf(statusOf(it, setup)) }, { -it.updatedAt }))
        }
    }

    /** Le colonne della bacheca: una per stato, nell'ordine degli stati (col filtro resta solo la sua). */
    fun columns(notes: List<Note>, setup: CollectionSetup): List<Pair<String, List<Note>>> {
        val list = shown(notes, setup)
        val states = setup.filter?.takeIf { it in setup.states }?.let { listOf(it) } ?: setup.states
        return states.map { s -> s to list.filter { statusOf(it, setup) == s } }
    }

    /** La riga sotto il titolo della pagina: «5 note», «2 di 5 · solo Fatto · per nome». */
    fun subtitle(shown: Int, total: Int, setup: CollectionSetup): String = listOfNotNull(
        if (shown == total) (if (total == 1) "1 nota" else "$total note") else "$shown di $total",
        setup.filter?.takeIf { it in setup.states }?.let { "solo $it" },
        setup.sort.takeIf { it != CollectionSort.RECENTI }?.let { "per ${it.label.lowercase()}" },
    ).joinToString(" · ")

    /** Uno stato rinominato: anche le note che lo avevano lo seguono. Nome vuoto o già usato = niente. */
    fun rename(setup: CollectionSetup, from: String, to: String): CollectionSetup? {
        val name = to.trim()
        if (name.isEmpty() || from !in setup.states || (name != from && name in setup.states)) return null
        return setup.copy(states = setup.states.map { if (it == from) name else it }, filter = setup.filter?.let { if (it == from) name else it })
    }

    /** Un nome nuovo per uno stato in più: «Stato 4», «Stato 5»… mai uguale a uno che c'è. */
    fun newStateName(setup: CollectionSetup): String =
        generateSequence(setup.states.size + 1) { it + 1 }.map { "Stato $it" }.first { it !in setup.states }

    /** Toglie uno stato (ne resta almeno uno): le sue note passano al primo. */
    fun removeState(setup: CollectionSetup, state: String): CollectionSetup? {
        if (setup.states.size <= 1 || state !in setup.states) return null
        return setup.copy(states = setup.states - state, filter = setup.filter?.takeIf { it != state })
    }

    /** Le raccolte di una nota: le sue #etichette che hanno una vista diversa da Lista. */
    fun of(all: List<CollectionSetup>, note: Note): List<CollectionSetup> {
        val tags = NoteSmart.tags(note.text).map(::norm).toSet()
        return all.filter { it.tag in tags && it.view != CollectionView.LISTA }
    }

    // ---- Il blocco «Raccolta» dentro una nota: "[raccolta:film]" o "[raccolta:film|Da vedere]", da solo sulla riga ----

    private val blockRx = Regex("""^\[raccolta:([\p{L}\d_]{2,40})(?:\|([^\]\n]{1,40}))?]\s*$""")

    fun blockLine(tag: String, filter: String? = null): String = "[raccolta:${norm(tag)}${filter?.let { "|$it" }.orEmpty()}]"

    fun isBlock(line: String): Boolean = blockRx.matches(line)

    /** L'etichetta e il filtro di un blocco; null se la riga non è un blocco. */
    fun parseBlock(line: String): Pair<String, String?>? = blockRx.matchEntire(line)?.let { it.groupValues[1].lowercase() to it.groupValues[2].ifEmpty { null } }

    /** Le note di un blocco: quelle con l'etichetta (non archiviate, non la nota che lo contiene), col filtro e l'ordine. */
    fun blockNotes(all: List<Note>, setups: List<CollectionSetup>, tag: String, filter: String?, self: Long?): List<Note> {
        val s = setup(setups, tag)
        val members = all.filter { it.archivedAt == null && it.id != self && norm(tag) in NoteSmart.tags(it.text).map(::norm) }
        return shown(members, s.copy(filter = filter ?: s.filter))
    }

    /** La data di una nota della raccolta, a parole corte («Domani», «Ven 12»). */
    fun dueLabel(due: LocalDate, today: LocalDate = LocalDate.now()): String = com.platinum20.dashboard.today.DayWords.day(due, today)
}
