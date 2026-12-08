package com.platinum20.dashboard.notes

import java.time.LocalDate

/**
 * I modelli per una nota nuova (idea Notion 5, Antonio 2026-12-08): quelli pronti (Viaggio, Ricetta, Riunione, Diario,
 * Libro, Lavori) e i tuoi, cioè le note con #modello. Tutto puro.
 */
object NoteTemplates {
    data class Template(val name: String, val detail: String, val text: String, val noteId: Long? = null)

    private val months = listOf("gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre")

    /** I modelli pronti, nell'ordine in cui si vedono. */
    fun ready(today: LocalDate = LocalDate.now()): List<Template> = listOf(
        Template("Viaggio", "date, valigia, da vedere, documenti", listOf(
            "Viaggio",
            "## Quando",
            "Andata: ",
            "Ritorno: ",
            "## Valigia",
            "[ ] Documenti",
            "[ ] Caricabatterie",
            "[ ] Vestiti",
            "[ ] Spazzolino",
            "## Da vedere",
            "- ",
            "## Biglietti e prenotazioni",
            "- ",
        ).joinToString("\n")),
        Template("Ricetta", "dosi, passaggi numerati, foto", listOf(
            "Ricetta",
            "## Dosi",
            "- ",
            "## Passaggi",
            "1. ",
            "## Note",
            "",
        ).joinToString("\n")),
        Template("Riunione", "chi c'è, punti, cose da fare", listOf(
            "Riunione del ${today.dayOfMonth} ${months[today.monthValue - 1]}",
            "## Chi c'è",
            "- ",
            "## Punti",
            "1. ",
            "## Cose da fare",
            "[ ] ",
        ).joinToString("\n")),
        Template("Diario", "com'è andata oggi", listOf(
            "Diario del ${today.dayOfMonth} ${months[today.monthValue - 1]}",
            "## Com'è andata",
            "",
            "## Una cosa bella",
            "",
        ).joinToString("\n")),
        Template("Libro", "autore, cosa ti è piaciuto, frasi", listOf(
            "Libro",
            "Autore: ",
            "## Cosa mi è piaciuto",
            "- ",
            "## Frasi da ricordare",
            "> ",
        ).joinToString("\n")),
        Template("Lavori", "da fare, materiali, fatto", listOf(
            "Lavori",
            "## Da fare",
            "[ ] ",
            "## Materiali",
            "- ",
        ).joinToString("\n")),
    )

    /** I tuoi modelli: le note con #modello (non attaccate a un evento), prima le ultime toccate. */
    fun own(notes: List<Note>): List<Template> = notes
        .filter { it.about == null && NoteLife.TEMPLATE_TAG in NoteSmart.tags(it.text).map { t -> t.lowercase() } }
        .sortedByDescending { it.updatedAt }
        .map { n ->
            val text = NoteLife.copyText(n.text)
            Template(NoteFormat.plain(NoteText.split(text).first).trim().ifBlank { "Modello" }, "il tuo modello", text, n.id)
        }

    /** Il testo della nota nuova da un modello: titolo e corpo, come li vuole l'editor. */
    fun start(t: Template): Pair<String, String> = NoteText.split(t.text)
}
