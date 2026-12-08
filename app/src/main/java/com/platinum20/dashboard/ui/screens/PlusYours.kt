package com.platinum20.dashboard.ui.screens

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector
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
    // Le mai usate in 30 giorni vanno da parte in «Altre» (giro 5, 12): un tocco le apre nello stesso fumetto.
    val asleep = FeatureUse.asleep(all.map { it.label }, st, System.currentTimeMillis()).toSet()
    val yours = top.mapNotNull { l -> all.firstOrNull { it.label == l } }
    val rest = counted.map { g -> if (g.title == UNCOUNTED) g else g.copy(chips = g.chips.filter { it.label !in top && it.label !in asleep }) }
    val others = all.filter { it.label in asleep }
    val more = if (others.isEmpty()) null else choice(
        "Altre",
        BubbleChip("Altre · ${others.size}", icon = Icons.Outlined.MoreHoriz) {
            ActionBubble.morph(BubbleHead("Altre", "mai usate in ${FeatureUse.DAYS} giorni"), listOf(choice("Altre", *others.toTypedArray())))
        },
    )
    return listOfNotNull(yours.takeIf { it.isNotEmpty() }?.let { choice("Le tue", *it.toTypedArray()) }) + rest + listOfNotNull(more)
}

/** Tutto quello che il + della nota può aggiungere, per la lista in Impostazioni › Note (stessi nomi dei chip). */
internal val NOTE_PLUS = listOf(
    "Foto", "Scatta", "Detta", "Vocale", "Tabella", "Colonne", "Bacheca", "Disegno", "Pulsante", "Codice", "File", "Agenda",
    "Pacco", "Abitudine", "Quanto manca", "Sotto-nota", "Un'altra nota",
)


/**
 * Il segno di ogni cosa del +, lo stesso del suo chip (giro 5, 5): in Impostazioni › Note le righe si riconoscono al
 * volo come nel +. Le icone vengono da NoteEditor (foto e voce, Disegno, File) e da [slashEntries] (il resto).
 */
internal fun notePlusIcon(label: String): ImageVector = when (label) {
    "Foto" -> Icons.Outlined.Image
    "Scatta" -> Icons.Outlined.PhotoCamera
    "Detta" -> Icons.Outlined.Mic
    "Vocale" -> Icons.Outlined.GraphicEq
    "Tabella" -> Icons.Outlined.TableChart
    "Colonne" -> Icons.Outlined.ViewColumn
    "Bacheca" -> Icons.Outlined.ViewKanban
    "Disegno" -> Icons.Outlined.Draw
    "Pulsante" -> Icons.Outlined.SmartButton
    "Codice" -> Icons.Outlined.Code
    "File" -> Icons.Outlined.AttachFile
    "Agenda" -> Icons.Outlined.Today
    "Pacco" -> Icons.Outlined.LocalShipping
    "Abitudine" -> Icons.Outlined.LocalFireDepartment
    "Quanto manca" -> Icons.Outlined.HourglassBottom
    "Sotto-nota" -> Icons.Outlined.Description
    "Un'altra nota" -> Icons.Outlined.AlternateEmail
    else -> Icons.Outlined.Add
}
