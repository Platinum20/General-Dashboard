package com.platinum20.dashboard.ui.screens

import com.platinum20.dashboard.agenda.AgendaDay
import com.platinum20.dashboard.agenda.AgendaItem
import com.platinum20.dashboard.agenda.AgendaKind

/**
 * «Solo i turni», «Solo le note»: il filtro che nasce dal fumetto di una riga (Antonio, 2026-12-07, bozza B per Agenda
 * e Appunti). Niente chip fissi in cima (tolti nella 1.465): il filtro si accende tenendo premuta una cosa di quel tipo
 * e si spegne dalla pillola in basso. Qui solo la logica, senza Compose, per i test.
 */
internal enum class AgendaOnly(val many: String, val short: String) {
    TURNI("i turni", "turni"),
    VIAGGI("i viaggi", "viaggi"),
    EVENTI("gli eventi", "eventi"),
}

/** Il tipo di una riga dell'Agenda; null per la riga OGGI e per il rinnovo SIM, che non si filtrano. */
internal fun agendaOnlyOf(r: AgendaItem): AgendaOnly? = when (r.kind) {
    AgendaKind.TODAY, AgendaKind.SIM -> null
    AgendaKind.SHIFT -> AgendaOnly.TURNI
    AgendaKind.TRIP -> AgendaOnly.VIAGGI
    // Tutto eventi (Antonio, 2026-12-08): niente «Da fare» né «Note» nel filtro. Una data che non è ancora diventata
    // evento (calendario senza permesso) e una nota di una Raccolta con la data stanno con gli eventi.
    else -> AgendaOnly.EVENTI
}

/** Solo le righe di quel tipo; i giorni rimasti vuoti spariscono, ma la riga OGGI resta (la linea sa dov'è oggi). */
internal fun List<AgendaDay>.onlyOf(only: AgendaOnly?): List<AgendaDay> = if (only == null) this else mapNotNull { d ->
    val rows = d.rows.filter { it.today || agendaOnlyOf(it) == only }
    if (rows.isEmpty()) null else d.copy(rows = rows)
}

/** I gruppi della pagina Appunti, come stanno sulla pagina. */
internal enum class AppuntiKind(val many: String, val short: String) {
    DA_FARE("le cose da fare", "da fare"),
    ABITUDINI("le abitudini", "abitudini"),
    LISTE("le liste", "liste"),
    NOTE("le note", "note"),
    FOTO("le foto", "foto"),
    SALVATI("i salvati", "salvati"),
}

/** Il filtro di Appunti: un tipo, oppure un #tag (mescola i tipi: la nota, la lista e la cosa da fare del viaggio). */
internal sealed interface AppuntiOnly {
    val pill: String
    data class Kind(val kind: AppuntiKind) : AppuntiOnly { override val pill get() = "Solo ${kind.short}" }
    data class Tag(val tag: String) : AppuntiOnly { override val pill get() = "Solo #$tag" }
}

internal fun appuntiKindOf(item: LooseItem): AppuntiKind = when (item.kind) {
    LooseKind.TODO -> AppuntiKind.DA_FARE
    LooseKind.PHOTO -> AppuntiKind.FOTO
    LooseKind.SAVED -> AppuntiKind.SALVATI
    LooseKind.NOTE -> AppuntiKind.NOTE
}

/** Il testo dove cercare i #tag di una riga: la nota o la cosa da fare (titolo e appunti). */
internal fun tagText(item: LooseItem): String = item.row?.note?.text
    ?: item.row?.task?.let { it.text + "\n" + it.notes }
    ?: ""

/** I #tag di un testo, nell'ordine in cui compaiono. */
internal fun tagsIn(text: String): List<String> = com.platinum20.dashboard.notes.NoteSmart.tags(text).toList()

/** La riga resta con quel filtro? Senza filtro sì; un tag guarda il testo, un tipo il gruppo. */
internal fun AppuntiOnly?.keeps(kind: AppuntiKind, text: String): Boolean = when (this) {
    null -> true
    is AppuntiOnly.Kind -> this.kind == kind
    is AppuntiOnly.Tag -> tagsIn(text).any { it.equals(tag, ignoreCase = true) }
}

internal fun AppuntiOnly?.keeps(item: LooseItem): Boolean = keeps(appuntiKindOf(item), tagText(item))

/** Il giorno su cui aprire l'Agenda la prossima volta (Apri nel blocco «Agenda del giorno» di una nota); lo legge e lo spegne [NotesScreen]. */
internal object AgendaStart {
    @Volatile var day: java.time.LocalDate? = null
}
