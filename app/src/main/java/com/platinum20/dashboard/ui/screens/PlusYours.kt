package com.platinum20.dashboard.ui.screens

import android.content.Context
import com.platinum20.dashboard.usage.FeatureUse

/** Le file del + della nota che si contano (la Raccolta ha le etichette, che cambiano: resta fuori). */
private const val UNCOUNTED = "Raccolta"

/**
 * Il + della nota con «Le tue» in cima (revisione congrua giro 4, proposte 13 e 14): ogni tocco su un chip si conta
 * ([FeatureUse]); le quattro più usate salgono in una fila loro e lasciano la loro fila; quelle tolte in
 * Impostazioni › Note non ci sono più.
 */
internal fun plusWithYours(context: Context, groups: List<BubbleAction>): List<BubbleAction> {
    FeatureUse.init(context)
    val st = FeatureUse.state.value
    val counted = groups.map { g ->
        if (g.title == UNCOUNTED) g
        else g.copy(chips = g.chips.filter { it.label !in st.hidden }.map { c -> c.copy(onClick = { FeatureUse.used(context, c.label); c.onClick() }) })
    }
    val all = counted.filter { it.title != UNCOUNTED }.flatMap { it.chips }
    val top = FeatureUse.top(all.map { it.label }, st.counts)
    if (top.isEmpty()) return counted
    val yours = top.mapNotNull { l -> all.firstOrNull { it.label == l } }
    return listOf(choice("Le tue", *yours.toTypedArray())) +
        counted.map { g -> if (g.title == UNCOUNTED) g else g.copy(chips = g.chips.filter { it.label !in top }) }
}

/** Tutto quello che il + della nota può aggiungere, per la lista in Impostazioni › Note (stessi nomi dei chip). */
internal val NOTE_PLUS = listOf(
    "Foto", "Scatta", "Detta", "Vocale", "Tabella", "Colonne", "Bacheca", "Disegno", "Pulsante", "Codice", "File", "Agenda",
    "Pacco", "Abitudine", "Quanto manca", "Sotto-nota", "Un'altra nota",
)

