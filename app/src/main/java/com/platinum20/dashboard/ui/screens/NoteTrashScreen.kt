package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.NoteLife
import com.platinum20.dashboard.notes.NotesStore

/**
 * Il Cestino delle note (idea Notion 1, Antonio 2026-12-08): le note eliminate restano 30 giorni, poi spariscono da
 * sole. Tocco = la nota si apre bloccata, da leggere, con «Rimetti» in basso (giro 4, 11); tieni premuto = Rimetti o
 * Elimina per sempre; a destra «Rimetti» con un tocco.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NoteTrashScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    NotesStore.init(context)
    val data by NotesStore.data.collectAsState()
    val now = System.currentTimeMillis()
    val trash = data.trash.sortedByDescending { it.deletedAt ?: 0L }
    val haptic = rememberHaptic()
    val bar = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    fun restore(n: Note) {
        haptic(Haptic.CONFIRM)
        NotesStore.untrashNote(n.id)
        CaptureFeedback.tell(context, "Rimessa fra le note", Icons.Outlined.RestoreFromTrash, "Annulla") { NotesStore.trashNote(n.id) }
    }

    fun actions(n: Note) {
        haptic(Haptic.LONG_PRESS)
        ActionBubble.show(
            BubbleHead("Nel Cestino", n.title.ifBlank { "Nota senza titolo" }),
            act(BubbleGroup.METTI, Icons.Outlined.RestoreFromTrash, "Rimetti", "torna fra le note, com'era") { restore(n) },
            Slot.delete(confirm = "Per sempre: non si può annullare") { NotesStore.purgeNote(n.id) },
        )
    }

    var reading by remember { mutableStateOf<Long?>(null) }
    val open = reading?.let { id -> trash.firstOrNull { it.id == id } }
    if (open != null) {
        androidx.activity.compose.BackHandler { reading = null }
        DetailPage(
            onBack = { reading = null },
            onEdit = null,
            onDelete = { NotesStore.purgeNote(open.id); reading = null },
            meta = "NEL CESTINO · " + NoteLife.trashLine(open.deletedAt ?: now, now),
            primary = DetailAction(Icons.Outlined.RestoreFromTrash, "Rimetti") { restore(open); reading = null },
            head = BubbleHead("Nel Cestino", open.title.ifBlank { "Nota senza titolo" }),
            deleteConfirm = "Per sempre: non si può annullare",
        ) {
            Text(
                com.platinum20.dashboard.notes.NoteFormat.plain(open.text),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        return
    }

    Scaffold(
        containerColor = Color.Transparent,
        modifier = Modifier.nestedScroll(bar.nestedScrollConnection).pageFloor(),
        topBar = { TopLevelBar(title = "Cestino", subtitle = trashSubtitle(trash.size), scrollBehavior = bar, onBack = onBack) },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = listBottom(120.dp)),
        ) {
            if (trash.isEmpty()) item(key = "empty") {
                Text(
                    "Vuoto. Le note che elimini restano qui 30 giorni.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            items(trash, key = { it.id }) { n -> TrashRow(n, NoteLife.trashLine(n.deletedAt ?: now, now), onRestore = { restore(n) }, onOpen = { haptic(Haptic.TICK); reading = n.id }, onMenu = { actions(n) }) }
            if (trash.size > 1) item(key = "empty-all") {
                Text(
                    "Svuota il Cestino",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(16.dp)
                        .bouncyPress()
                        .combinedClickable(onClick = {
                            haptic(Haptic.LONG_PRESS)
                            ActionBubble.show(
                                BubbleHead("Cestino", trashSubtitle(trash.size)),
                                Slot.clear(confirm = "Tutte per sempre: non si può annullare") { NotesStore.emptyTrash() },
                            )
                        }),
                )
            }
        }
    }
}

/** "3 note · si svuota da solo dopo 30 giorni". */
internal fun trashSubtitle(count: Int): String =
    (if (count == 1) "1 nota" else "$count note") + " · si svuota da solo dopo 30 giorni"

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrashRow(n: Note, line: String, onRestore: () -> Unit, onOpen: () -> Unit, onMenu: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .bouncyPress()
            .combinedClickable(onClick = onOpen, onLongClick = onMenu)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Icons.AutoMirrored.Outlined.StickyNote2, TileAccent.NEUTRAL, size = 32.dp, iconSize = 18.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(n.title.ifBlank { "Nota senza titolo" }, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            "Rimetti",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.combinedClickable(onClick = onRestore).padding(8.dp),
        )
    }
}

/**
 * La riga «Cestino» in fondo alla pagina Appunti: c'è solo se dentro c'è qualcosa (idea Notion 1).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TrashLink(count: Int, onOpen: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .bouncyPress()
            .combinedClickable(onClick = onOpen, onLongClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Icons.Outlined.Delete, TileAccent.NEUTRAL, size = 32.dp, iconSize = 18.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Cestino", style = MaterialTheme.typography.bodyMedium)
            Text(trashSubtitle(count), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
