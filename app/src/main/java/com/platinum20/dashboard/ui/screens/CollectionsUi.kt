package com.platinum20.dashboard.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.notes.CollectionSetup
import com.platinum20.dashboard.notes.CollectionSort
import com.platinum20.dashboard.notes.CollectionView
import com.platinum20.dashboard.notes.Collections
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.NoteFormat
import com.platinum20.dashboard.notes.NotesStore
import java.time.LocalDate

/*
 * Le Raccolte (idee Notion, 2026-12-08): la pagina di un'#etichetta vista come Lista, Bacheca, Galleria o Tabella,
 * con uno stato e una data per ogni nota; le stesse note in un blocco «Raccolta» dentro un'altra nota.
 * La logica (colonne, filtro, ordine) è in [Collections].
 */

internal fun CollectionView.icon(): ImageVector = when (this) {
    CollectionView.LISTA -> Icons.AutoMirrored.Outlined.ViewList
    CollectionView.BACHECA -> Icons.Outlined.ViewKanban
    CollectionView.GALLERIA -> Icons.Outlined.GridView
    CollectionView.TABELLA -> Icons.Outlined.TableChart
}

private val VIEW_SLOT = 38.dp

/**
 * Le quattro viste in alto a destra, come le viste dell'Agenda: quella accesa ha il fondo colorato che scivola.
 * Tieni premuto = il fumetto con filtro, ordine e stati.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CollectionViewSwitch(current: CollectionView, onPick: (CollectionView) -> Unit, onLongPress: () -> Unit) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    var last by remember { mutableStateOf(current) }
    val forward = current.ordinal >= last.ordinal
    LaunchedEffect(current) { last = current }
    val left by animateDpAsState(VIEW_SLOT * current.ordinal, if (forward) Motion.settle() else Motion.lively(), label = "sinistra")
    val right by animateDpAsState(VIEW_SLOT * (current.ordinal + 1), if (forward) Motion.lively() else Motion.settle(), label = "destra")
    // Non Modifier.glass: sta dentro la pagina che il vetro legge (vedi AgendaViewSwitch).
    val rim = glassRim()
    Box(Modifier.clip(CircleShape).background(colors.glassTile).border(rim, CircleShape).padding(3.dp)) {
        Box(Modifier.offset(x = left).width((right - left).coerceAtLeast(VIEW_SLOT * 0.6f)).height(VIEW_SLOT).clip(CircleShape).background(colors.primary))
        Row {
            CollectionView.entries.forEach { v ->
                val on = v == current
                val tint by animateColorAsState(if (on) colors.onPrimary else colors.onSurfaceVariant, Motion.settle(), label = "icona")
                Box(
                    Modifier.size(VIEW_SLOT).clip(CircleShape).bouncyPress(0.9f)
                        .combinedClickable(onClickLabel = v.label, onLongClick = { haptic(Haptic.LONG_PRESS); onLongPress() }) {
                            if (!on) { haptic(Haptic.TICK); onPick(v) }
                        },
                    contentAlignment = Alignment.Center,
                ) { Icon(v.icon(), contentDescription = v.label, tint = tint, modifier = Modifier.size(20.dp)) }
            }
        }
    }
}

/** Il fumetto della raccolta: cosa mostrare (tutte o uno stato), l'ordine, uno stato in più. */
internal fun showCollectionOptions(setup: CollectionSetup) {
    fun save(s: CollectionSetup) = NotesStore.setCollection(s)
    ActionBubble.show(
        BubbleHead("Raccolta", "#${setup.tag}"),
        act(BubbleGroup.CREA, Icons.Outlined.Add, "Aggiungi uno stato", "una colonna in più nella bacheca") {
            if (setup.states.size < Collections.MAX_STATES) save(setup.copy(states = setup.states + Collections.newStateName(setup)))
        },
        choice(
            "Ordine",
            *CollectionSort.entries.map { o -> BubbleChip(o.label, selected = setup.sort == o) { save(setup.copy(sort = o)) } }.toTypedArray(),
        ),
    )
}

/** Il fumetto di uno stato (titolo di una colonna): rinominalo, mostra solo lui, toglilo. */
internal fun showStateOptions(setup: CollectionSetup, state: String, rename: () -> Unit) {
    ActionBubble.show(
        BubbleHead("Stato", state),
        act(BubbleGroup.CAMBIA, Icons.Outlined.DriveFileRenameOutline, "Rinomina", "anche nelle note che lo hanno", onClick = rename),
        onlyAction(state),
        *listOfNotNull(
            Collections.removeState(setup, state)?.let { next ->
                Slot.remove { NotesStore.setCollection(next) }
            },
        ).toTypedArray(),
    )
}

/**
 * «Solo In corso»: il filtro della pagina di un #tag (giro 4, 10), come «Solo i turni» in Agenda. Nasce dal fumetto di
 * una nota o di uno stato, si vede nella pillola in basso «Solo In corso ✕» e si spegne uscendo dalla pagina.
 */
internal object CollectionOnly {
    var state by mutableStateOf<String?>(null)
}

private fun onlyAction(state: String) =
    if (CollectionOnly.state == state) act(BubbleGroup.VAI, Icons.Outlined.FilterAltOff, "Mostra tutte", "torna a tutta la raccolta") { CollectionOnly.state = null }
    else act(BubbleGroup.VAI, Icons.Outlined.FilterAlt, "Solo $state", "nasconde il resto della raccolta") { CollectionOnly.state = state }

/** Il fumetto di una nota della raccolta: in quale stato sta, la data, aprirla, solo il suo stato. */
internal fun showMemberOptions(note: Note, setup: CollectionSetup, open: () -> Unit, pickDay: () -> Unit) {
    val now = Collections.statusOf(note, setup)
    ActionBubble.show(
        BubbleHead("Nota", note.plainTitle.ifEmpty { "Nota" }),
        act(BubbleGroup.CAMBIA, Icons.Outlined.Event, if (note.due == null) "Metti una data" else "Cambia la data", "quel giorno la trovi in Agenda", onClick = pickDay),
        *listOfNotNull(
            note.due?.let { act(BubbleGroup.CAMBIA, Icons.Outlined.EventBusy, "Togli la data", "esce dall'Agenda") { NotesStore.setNoteDue(note.id, null) } },
            onlyAction(now),
        ).toTypedArray(),
        selector(
            "Sposta in",
            *setup.states.map { s -> BubbleChip(s, selected = s == now) { NotesStore.setNoteStatus(note.id, s) } }.toTypedArray(),
        ),
        Slot.open(open),
    )
}

/** Lo stato del dialogo «Rinomina» e della data: uno per pagina, mostrato da [CollectionDialogs]. */
internal class CollectionDialogState {
    var renaming by mutableStateOf<Pair<CollectionSetup, String>?>(null)
    var dating by mutableStateOf<Note?>(null)
}

@Composable
internal fun CollectionDialogs(state: CollectionDialogState) {
    state.renaming?.let { (setup, from) ->
        BoardTextDialog("Rinomina lo stato", from, onDone = { NotesStore.renameCollectionState(setup, from, it); state.renaming = null }, onDismiss = { state.renaming = null })
    }
    state.dating?.let { n ->
        DatePickDialog(n.due ?: LocalDate.now(), onDismiss = { state.dating = null }) { d -> NotesStore.setNoteDue(n.id, d); state.dating = null }
    }
}

/** La riga piccola sotto il nome di una nota nella raccolta: la data se c'è, se no la prima riga del testo. */
private fun Note.memberLine(today: LocalDate): String =
    due?.let { Collections.dueLabel(it, today) } ?: text.lines().drop(1).map { NoteFormat.plain(it).trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()

/** La bacheca: una colonna per stato. Fino a tre colonne riempiono la larghezza; di più scorrono di lato. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CollectionBoard(notes: List<Note>, setup: CollectionSetup, dialogs: CollectionDialogState, modifier: Modifier = Modifier) {
    val inApp = LocalInAppNav.current
    val haptic = rememberHaptic()
    val today = rememberToday()
    val columns = remember(notes, setup) { Collections.columns(notes, setup) }
    val wide = columns.size > 3
    Row(
        modifier.fillMaxWidth().let { if (wide) it.horizontalScroll(rememberScrollState()) else it }.padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        columns.forEach { (state, list) ->
            Column((if (wide) Modifier.width(150.dp) else Modifier.weight(1f))) {
                Text(
                    "${state.uppercase()} · ${list.size}",
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        .combinedClickable(onLongClick = { haptic(Haptic.LONG_PRESS); showStateOptions(setup, state) { dialogs.renaming = setup to state } }) {
                            haptic(Haptic.TICK); showStateOptions(setup, state) { dialogs.renaming = setup to state }
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                )
                list.forEach { n ->
                    val open = { inApp?.openRoute?.invoke(Routes.noteEdit(n.id)); Unit }
                    Column(
                        Modifier.padding(bottom = 6.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.glassCard).border(glassRim(), RoundedCornerShape(12.dp))
                            .combinedClickable(onLongClick = { haptic(Haptic.LONG_PRESS); showMemberOptions(n, setup, open) { dialogs.dating = n } }) { haptic(Haptic.TICK); open() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(n.title.ifEmpty { "Nota" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val line = n.memberLine(today)
                        if (line.isNotEmpty()) Text(
                            line, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (n.due != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (list.isEmpty()) Text(
                    "Niente qui", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** La galleria: due riquadri per riga, con la copertina (o la prima foto) della nota. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CollectionGallery(notes: List<Note>, setup: CollectionSetup, dialogs: CollectionDialogState, modifier: Modifier = Modifier) {
    val inApp = LocalInAppNav.current
    val haptic = rememberHaptic()
    val shown = remember(notes, setup) { Collections.shown(notes, setup) }
    Column(modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shown.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { n ->
                    val open = { inApp?.openRoute?.invoke(Routes.noteEdit(n.id)); Unit }
                    val pic = n.cover ?: n.photo.ifEmpty { null }
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.glassCard)
                            .border(glassRim(), RoundedCornerShape(14.dp))
                            .combinedClickable(onLongClick = { haptic(Haptic.LONG_PRESS); showMemberOptions(n, setup, open) { dialogs.dating = n } }) { haptic(Haptic.TICK); open() },
                    ) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1.5f).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                            if (pic != null) coil3.compose.AsyncImage(
                                model = java.io.File(pic), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize(),
                            ) else Text(
                                n.plainTitle.take(1).uppercase().ifEmpty { "·" }, style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(n.plainTitle.ifEmpty { "Nota" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(Collections.statusOf(n, setup), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** La tabella: Nome, Stato, Data. Tocchi il titolo di una colonna e la tabella si ordina per lei. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CollectionTable(notes: List<Note>, setup: CollectionSetup, dialogs: CollectionDialogState, modifier: Modifier = Modifier) {
    val inApp = LocalInAppNav.current
    val haptic = rememberHaptic()
    val today = rememberToday()
    val shown = remember(notes, setup) { Collections.shown(notes, setup) }
    val colors = MaterialTheme.colorScheme
    CanvasCard(modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        @Composable
        fun RowScope.Head(label: String, sort: CollectionSort, weight: Float) {
            val on = setup.sort == sort
            Text(
                if (on) "$label ↓" else label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                color = if (on) colors.primary else colors.onSurfaceVariant, maxLines = 1,
                modifier = Modifier.weight(weight).clip(RoundedCornerShape(6.dp))
                    .clickable(onClickLabel = "Ordina per $label") { haptic(Haptic.TICK); NotesStore.setCollection(setup.copy(sort = if (on) CollectionSort.RECENTI else sort)) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
            )
        }
        Row(Modifier.padding(horizontal = 12.dp)) {
            Head("Nome", CollectionSort.NOME, 0.5f)
            Head("Stato", CollectionSort.STATO, 0.27f)
            Head("Data", CollectionSort.DATA, 0.23f)
        }
        shown.forEach { n ->
            RowDivider()
            val open = { inApp?.openRoute?.invoke(Routes.noteEdit(n.id)); Unit }
            Row(
                Modifier.fillMaxWidth()
                    .combinedClickable(onLongClick = { haptic(Haptic.LONG_PRESS); showMemberOptions(n, setup, open) { dialogs.dating = n } }) { haptic(Haptic.TICK); open() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(n.title.ifEmpty { "Nota" }, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.5f).padding(horizontal = 4.dp))
                Text(Collections.statusOf(n, setup), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.27f).padding(horizontal = 4.dp))
                Text(n.due?.let { Collections.dueLabel(it, today) }.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.primary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.23f).padding(horizontal = 4.dp))
            }
        }
        if (shown.isEmpty()) Text("Niente qui", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.padding(16.dp))
    }
}

/**
 * Sotto il titolo di una nota che sta in una Raccolta (non Lista): «#film · Da vedere › · Data ›». Tocco sullo stato =
 * sposta; tocco sulla data = scegli il giorno (va in Agenda); tocco su #film = la raccolta.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CollectionProps(noteId: Long?, modifier: Modifier = Modifier) {
    if (noteId == null) return
    val data by NotesStore.data.collectAsStateWithLifecycle()
    val note = data.notes.firstOrNull { it.id == noteId } ?: return
    val setups = remember(data.collections, note.text) { Collections.of(data.collections, note) }
    if (setups.isEmpty()) return
    val inApp = LocalInAppNav.current
    val haptic = rememberHaptic()
    val today = rememberToday()
    var dating by remember { mutableStateOf(false) }
    val setup = setups.first()
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        PropChip("#${setup.tag}") { haptic(Haptic.TICK); inApp?.openRoute?.invoke(Routes.tag(setup.tag)) }
        PropChip("${Collections.statusOf(note, setup)} ›", strong = true) {
            haptic(Haptic.TICK)
            ActionBubble.show(
                BubbleHead("Stato", note.plainTitle.ifEmpty { "Nota" }),
                selector("Sposta in", *setup.states.map { s -> BubbleChip(s, selected = s == Collections.statusOf(note, setup)) { NotesStore.setNoteStatus(note.id, s) } }.toTypedArray()),
            )
        }
        PropChip(note.due?.let { Collections.dueLabel(it, today) + " ›" } ?: "Data ›", blue = note.due != null) {
            haptic(Haptic.TICK)
            if (note.due == null) dating = true
            else ActionBubble.show(
                BubbleHead("Data", note.plainTitle.ifEmpty { "Nota" }),
                act(BubbleGroup.CAMBIA, Icons.Outlined.Event, "Cambia la data", "quel giorno la trovi in Agenda") { dating = true },
                act(BubbleGroup.CAMBIA, Icons.Outlined.EventBusy, "Togli la data", "esce dall'Agenda") { NotesStore.setNoteDue(note.id, null) },
            )
        }
    }
    if (dating) DatePickDialog(note.due ?: today, onDismiss = { dating = false }) { d -> NotesStore.setNoteDue(note.id, d); dating = false }
}

@Composable
private fun PropChip(label: String, strong: Boolean = false, blue: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
        color = when { blue -> colors.primary; strong -> colors.onSurface; else -> colors.onSurfaceVariant },
        maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(colors.glassCard).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/**
 * Il blocco «Raccolta» dentro una nota (`[raccolta:film]`, idea 17): le note della raccolta, sempre aggiornate, col filtro
 * del blocco. Tocco su una riga = la apre; tieni premuto = Sposta in / data; tieni premuto il titolo = filtro o togli.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NoteCollectionBlock(
    tag: String,
    filter: String?,
    self: Long?,
    readOnly: Boolean,
    modifier: Modifier,
    onFilter: (String?) -> Unit,
    onRemove: () -> Unit,
) {
    val data by NotesStore.data.collectAsStateWithLifecycle()
    val setup = remember(data.collections, tag) { Collections.setup(data.collections, tag) }
    val notes = remember(data, tag, filter, self) { Collections.blockNotes(data.notes, data.collections, tag, filter, self) }
    val inApp = LocalInAppNav.current
    val haptic = rememberHaptic()
    val today = rememberToday()
    val dialogs = remember { CollectionDialogState() }
    val colors = MaterialTheme.colorScheme
    fun headMenu() {
        haptic(Haptic.LONG_PRESS)
        ActionBubble.show(
            BubbleHead("Raccolta", "#$tag"),
            Slot.open { inApp?.openRoute?.invoke(Routes.tag(tag)) },
            *listOfNotNull(
                if (readOnly) null else selector(
                    "Mostra",
                    BubbleChip("Tutte", selected = filter == null) { onFilter(null) },
                    *setup.states.map { s -> BubbleChip(s, selected = filter == s) { onFilter(s) } }.toTypedArray(),
                ),
                if (readOnly) null else Slot.remove { onRemove() },
            ).toTypedArray(),
        )
    }
    // Giro 4, proposta 1: la cornice e il titolo di tutti i blocchi della nota (angoli delle tessere, «#TAG · 4 ›»).
    val corner = RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE)
    Column(modifier.padding(vertical = 4.dp).clip(corner).background(colors.glassCard).border(glassRim(), corner)) {
        NoteBlockHead(
            listOfNotNull("#$tag", filter).joinToString(" · ") + " · ${notes.size}", opens = true,
            modifier = Modifier.fillMaxWidth().combinedClickable(onLongClick = { headMenu() }) { haptic(Haptic.TICK); inApp?.openRoute?.invoke(Routes.tag(tag)) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
        notes.take(BLOCK_ROWS).forEach { n ->
            val open = { inApp?.openRoute?.invoke(Routes.noteEdit(n.id)); Unit }
            Row(
                Modifier.fillMaxWidth()
                    .combinedClickable(onLongClick = { haptic(Haptic.LONG_PRESS); showMemberOptions(n, setup, open) { dialogs.dating = n } }) { haptic(Haptic.TICK); open() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(n.title.ifEmpty { "Nota" }, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(
                    n.due?.let { Collections.dueLabel(it, today) } ?: Collections.statusOf(n, setup),
                    style = MaterialTheme.typography.bodySmall, maxLines = 1,
                    color = if (n.due != null) colors.primary else colors.onSurfaceVariant,
                )
            }
        }
        if (notes.size > BLOCK_ROWS) Text(
            "Altre ${notes.size - BLOCK_ROWS} ›", style = MaterialTheme.typography.bodySmall, color = colors.primary,
            modifier = Modifier.fillMaxWidth().clickable { inApp?.openRoute?.invoke(Routes.tag(tag)) }.padding(horizontal = 12.dp, vertical = 8.dp),
        )
        if (notes.isEmpty()) Text(
            "Niente note con #$tag · scrivilo in una nota", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
    CollectionDialogs(dialogs)
}

private const val BLOCK_ROWS = 6

/** Lo spazio sotto la bacheca o la galleria prima delle altre sezioni della pagina. */
internal val COLLECTION_GAP: Dp = 10.dp
