package com.platinum20.dashboard.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.NoteLife
import com.platinum20.dashboard.notes.NoteOrigin
import com.platinum20.dashboard.notes.NoteRemake
import com.platinum20.dashboard.notes.NoteTemplates
import com.platinum20.dashboard.notes.NotesStore
import java.time.LocalDate

/*
 * Le idee Notion sulla vita di una nota (Antonio 2026-12-08): Info, Blocca, Rifalla da sola, i modelli per una nota
 * nuova e la linea "a che punto sei" sotto il titolo. La logica pura sta in notes/NoteLife.kt e NoteTemplates.kt.
 */

/** Blocca / Sblocca (idea 2): la stessa riga nell'Altro della nota e tenendo premuta la nota in Appunti. */
internal fun noteLockAction(context: android.content.Context, n: Note): BubbleAction =
    if (n.locked) act(BubbleGroup.METTI, Icons.Outlined.LockOpen, "Sblocca", "torni a scriverci") {
        NotesStore.setNoteLocked(n.id, false)
    } else act(BubbleGroup.METTI, Icons.Outlined.Lock, "Blocca", "si legge e si spunta, non si scrive") {
        NotesStore.setNoteLocked(n.id, true)
        CaptureFeedback.tell(context, "Nota bloccata", Icons.Outlined.Lock, "Annulla") { NotesStore.setNoteLocked(n.id, false) }
    }

/** Info della nota (idea 10): quando l'hai creata e cambiata, quanto è lunga, cosa c'è dentro. */
internal fun showNoteInfo(n: Note, now: Long = System.currentTimeMillis(), onVersions: (() -> Unit)? = null) {
    fun row(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String) =
        BubbleAction(icon, title, detail, group = BubbleGroup.VAI, stay = true)
    ActionBubble.show(
        BubbleHead("Info", n.plainTitle.ifBlank { "Nota" }),
        *listOfNotNull(
            row(Icons.Outlined.Event, "Creata", listOfNotNull(NoteLife.infoWhen(n.createdAt, now), NoteOrigin.from(n.text)).joinToString(" · ")),
            row(Icons.Outlined.EditCalendar, "Cambiata", NoteLife.infoWhen(n.updatedAt, now)),
            row(Icons.AutoMirrored.Outlined.Notes, "Lunghezza", NoteLife.lengthLine(n.text)),
            NoteLife.insideLine(n.text, n.photos.size)?.let { row(Icons.Outlined.Inventory2, "Dentro", it) },
            n.remake?.let { row(Icons.Outlined.Autorenew, "Si rifà da sola", it.label) },
            if (n.locked) row(Icons.Outlined.Lock, "Bloccata", "⋯ › Sblocca per scriverci") else null,
            // Quello che diceva la riga in alto, tolta il 2026-12-15: fissata, di chi è, quante versioni vecchie.
            if (n.pinned) row(Icons.Outlined.PushPin, "Fissata", "in cima agli Appunti") else null,
            NoteOrigin.about(n.about)?.let { row(Icons.Outlined.Link, "Attaccata", it) },
            NoteOrigin.versions(com.platinum20.dashboard.notes.NoteVersions.of(n.id).size)?.let {
                // Versioni sta qui (2026-12-15, tolta dalla fila di ⋯ per tenerlo basso): un tocco le apre.
                if (onVersions == null) row(Icons.Outlined.History, "Versioni", it)
                else BubbleAction(Icons.Outlined.History, "Versioni", "$it, tocca per vederle", group = BubbleGroup.VAI, onClick = onVersions)
            },
            BubbleAction(Icons.Outlined.Check, "Fatto", slot = BubbleSlot.MAIN),
        ).toTypedArray(),
    )
}

/**
 * Rifalla da sola (idea 3): il giorno della settimana, ogni giorno o ogni mese. Accendendola la nota modello va
 * nell'archivio; nel giorno scelto arriva in Appunti una copia nuova con le spunte vuote.
 */
internal fun showNoteRemake(context: android.content.Context, n: Note, today: LocalDate = LocalDate.now()) {
    val now = n.remake
    fun set(r: NoteRemake?) {
        if (r != null && n.archivedAt == null) NotesStore.toggleNoteArchive(n.id)
        NotesStore.setNoteRemake(n.id, r, today)
        CaptureFeedback.tell(context, r?.let { "Si rifà " + it.label } ?: "Non si rifà più", Icons.Outlined.Autorenew)
    }
    val dom = today.dayOfMonth.coerceAtMost(28)
    ActionBubble.show(
        BubbleHead("Rifalla da sola", n.title.ifBlank { "Nota" }),
        *listOfNotNull(
            choice("Ogni settimana, di", *(1..7).map { d ->
                BubbleChip(NoteLife.shortDay(d), selected = now?.every == NoteRemake.Every.WEEK && now.day == d) { set(NoteRemake(NoteRemake.Every.WEEK, d)) }
            }.toTypedArray()),
            choice("Oppure",
                BubbleChip("Ogni giorno", selected = now?.every == NoteRemake.Every.DAY) { set(NoteRemake(NoteRemake.Every.DAY)) },
                BubbleChip("Ogni mese", selected = now?.every == NoteRemake.Every.MONTH) { set(NoteRemake(NoteRemake.Every.MONTH, now?.takeIf { it.every == NoteRemake.Every.MONTH }?.day ?: dom)) },
            ),
            now?.let { Slot.remove { set(null) } },
        ).toTypedArray(),
    )
}

/** A che punto sei (idea 19): una linea sottile sotto il titolo che si riempie con le spunte. */
@Composable
internal fun NoteProgressLine(done: Int, total: Int, modifier: Modifier = Modifier) {
    val target = if (total <= 0) 0f else done.toFloat() / total
    val fill by animateFloatAsState(target, Motion.settle(), label = "avanzamento")
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(CircleShape)
            .background(colors.onSurface.copy(alpha = 0.08f)),
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fill).clip(CircleShape).background(colors.primary))
    }
}

/**
 * Parti da un modello (idea 5): sotto il cursore di una nota nuova e vuota, i modelli pronti e i tuoi (#modello).
 * Un tocco riempie titolo e testo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NoteTemplateStrip(notes: List<Note>, modifier: Modifier = Modifier, onPick: (NoteTemplates.Template) -> Unit) {
    val all = NoteTemplates.own(notes).take(4) + NoteTemplates.ready()
    Column(modifier) {
        Text(
            "Parti da un modello",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            all.forEach { t -> CanvasChip(selected = false, onClick = { onPick(t) }, label = t.name) }
        }
    }
}
