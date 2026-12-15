package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.notes.NoteFormat
import com.platinum20.dashboard.notes.NoteHistory
import com.platinum20.dashboard.notes.NoteLines
import com.platinum20.dashboard.notes.NotePieces

/**
 * Chi fa scrivere nella nota a pezzi da fuori (titolo con Invio, tocco sotto l'ultima riga, modello): il campo giusto
 * è quello in cui sta il cursore, e lo si sa solo dopo che il testo nuovo è arrivato.
 */
class NoteBodyFocus {
    internal var asked by mutableIntStateOf(0)
    fun request() { asked++ }
}

/**
 * La nota a pezzi (2026-12-09, editor rifatto da capo, [NotePieces]): un campo di testo per ogni tratto di righe e un
 * blocco vero ([NoteBlockPiece]) per tabelle, colonne, bacheche, foto e blocchi dell'app. Il testo intero resta uno
 * solo ([value]): annulla, barra e + lavorano su quello. Indietro in cima al testo sotto un blocco lo accende (bordo
 * blu), il secondo lo toglie; tieni premuto un blocco = le sue scelte, con Su, Giù e Togli.
 */
@Composable
internal fun NoteBody(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    focus: NoteBodyFocus,
    modifier: Modifier = Modifier,
    textStyle: TextStyle,
    placeholder: String = "",
    readOnly: Boolean = false,
    tapParts: Boolean = false,
    onFocusChange: (Boolean) -> Unit = {},
    keepInView: ((top: Float, bottom: Float, mode: LineFollow) -> Unit)? = null,
    tappedBelow: Int = 0,
    sendToTodo: Boolean = false,
    noteId: Long? = null,
    lineMore: ((text: String, cursor: Int) -> List<BubbleAction>)? = null,
    onAdd: (() -> Unit)? = null,
    onPhotoToTop: ((String) -> Unit)? = null,
    lineHandle: Boolean = false,
    onAllDone: (() -> Unit)? = null,
    find: String? = null,
    findAt: Int = 0,
    revealAt: Pair<Int, Int>? = null,
    foldedStart: Set<String> = emptySet(),
    onFolded: ((Set<String>) -> Unit)? = null,
    foldAll: Pair<Boolean, Int>? = null,
    slashExtras: List<SlashItem> = emptyList(),
) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val haptic = rememberHaptic()
    val current by rememberUpdatedState(value)
    val emit by rememberUpdatedState(onValueChange)
    val pieces = remember(value.text) { NotePieces.split(value.text) }
    val history = remember { NoteHistory() }
    var tick by remember { mutableIntStateOf(0) }
    var armed by remember { mutableStateOf<Int?>(null) }
    var folded by remember { mutableStateOf(foldedStart) }
    val foldedSaver by rememberUpdatedState(onFolded)
    LaunchedEffect(folded) { foldedSaver?.invoke(folded) }
    LaunchedEffect(foldAll) {
        val (close, _) = foldAll ?: return@LaunchedEffect
        folded = if (close) NoteLines.foldKeys(current.text) else emptySet()
    }
    val globalFolds = remember(value.text, folded) { NoteLines.foldRanges(value.text, folded) }
    // Il numero di ogni pezzo fra quelli dello stesso tipo: la chiave che resta mentre si scrive sopra.
    val ords = remember(pieces) {
        var t = 0
        var b = 0
        pieces.map { if (it.block) b++ else t++ }
    }
    val requesters = remember { HashMap<Int, FocusRequester>() }
    var focusedOrd by remember { mutableStateOf<Int?>(null) }

    fun snap(v: TextFieldValue) = NoteHistory.Snap(v.text, v.selection.start, v.selection.end)

    /** Una modifica che non viene dalla tastiera (barra, +, blocchi): le regole di sempre, e Annulla la conosce. */
    fun setGlobal(v: TextFieldValue) {
        val old = current
        var next = TextFieldValue(v.text, v.selection)
        NoteFormat.tidy(next.text, next.selection.start, next.selection.end)?.let { next = TextFieldValue(it.text, TextRange(it.start, it.end)) }
        if (next.text != old.text) {
            val r = NoteLines.renumber(NoteLines.Edit(next.text, next.selection.start, next.selection.end))
            if (r.text != next.text) next = TextFieldValue(r.text, TextRange(r.start, r.end))
            history.record(snap(old), snap(next), System.currentTimeMillis())
            tick++
        }
        if (next.selection.collapsed) {
            val at = NoteLines.outOfPrefix(next.text, next.selection.start)
            if (at != next.selection.start) next = next.copy(selection = TextRange(at))
        }
        armed = null
        emit(next)
    }

    fun textOrdAt(global: Int): Int? {
        val ps = NotePieces.split(current.text)
        val i = NotePieces.textAt(ps, global)
        if (i < 0) return null
        return ps.take(i).count { !it.block }
    }

    // Il cursore finito in un altro pezzo (un blocco messo a metà del testo, un blocco tolto, Annulla): la tastiera lo segue.
    LaunchedEffect(value.text) {
        val f = focusedOrd ?: return@LaunchedEffect
        val want = textOrdAt(current.selection.end) ?: return@LaunchedEffect
        if (want == f) return@LaunchedEffect
        withFrameNanos { }
        runCatching { requesters[want]?.requestFocus() }
    }
    LaunchedEffect(focus.asked) {
        if (focus.asked == 0) return@LaunchedEffect
        // Il pezzo giusto può nascere solo al disegno dopo (una riga nuova fra i blocchi): si riprova qualche fotogramma.
        repeat(6) {
            withFrameNanos { }
            val want = textOrdAt(current.selection.end) ?: return@LaunchedEffect
            if (focusedOrd == want) return@LaunchedEffect
            runCatching { requesters[want]?.requestFocus() }
        }
    }
    // Fra un pezzo e l'altro il fuoco passa in un attimo: fuori si dice solo quando resta davvero fuori.
    val focusOut by rememberUpdatedState(onFocusChange)
    LaunchedEffect(focusedOrd) {
        if (focusedOrd == null) kotlinx.coroutines.delay(FOCUS_GAP_MS)
        focusOut(focusedOrd != null)
    }

    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    /**
     * Una riga vuota fra i blocchi (2026-12-14). Prima il fuoco esce dal campo che scrive: la riga nuova sposta i pezzi
     * sotto, e il campo che scriveva diventerebbe un altro pezzo con la tastiera ancora sul testo vecchio.
     */
    fun newLineAt(b: NotePieces.Piece, below: Boolean) {
        val first = NotePieces.split(current.text).firstOrNull { it.block && it.start == b.start } ?: return
        haptic(Haptic.TICK)
        // Il numero che avrà la riga nuova fra i pezzi di testo: i pezzi da lì in giù cambiano numero.
        val newOrd = NotePieces.newLine(current.text, first, below).let { e ->
            NotePieces.split(e.text).let { ps -> ps.take(NotePieces.textAt(ps, e.start)).count { !it.block } }
        }
        val f = focusedOrd
        scope.launch {
            var closed = false
            if (f != null && f >= newOrd) {
                // Il campo che scrive sta sotto: prima il fuoco sale a un pezzo che non cambia, così la tastiera resta aperta.
                val up = requesters[newOrd - 1]
                if (up != null && runCatching { up.requestFocus() }.isSuccess) withFrameNanos { }
                else { focusManager.clearFocus(); closed = true }
            }
            val now = NotePieces.split(current.text).firstOrNull { it.block && it.start == b.start } ?: return@launch
            val e = NotePieces.newLine(current.text, now, below)
            setGlobal(TextFieldValue(e.text, TextRange(e.start)))
            focus.request()
            if (f == null || closed) {
                // Tastiera chiusa: quando la riga nuova ha il fuoco, si apre.
                repeat(4) { withFrameNanos { } }
                keyboard?.show()
            }
        }
    }
    val host = BlockHost(
        value = { current },
        set = { setGlobal(it) },
        emit = { armed = null; emit(it) },
        focusText = { focus.request() },
        readOnly = readOnly,
        noteId = noteId,
        onPhotoToTop = onPhotoToTop,
        newLine = { b, below -> newLineAt(b, below) },
    )
    val lastText = pieces.indexOfLast { !it.block }

    // La casella in basso, come Sheets (2026-12-15): un tocco su una riga la sceglie senza tastiera e si scrive nella casella.
    val sheet = if (readOnly) null else LocalNoteSheet.current
    fun restoreSnap(s: NoteHistory.Snap) {
        armed = null
        emit(TextFieldValue(s.text, TextRange(s.start.coerceIn(0, s.text.length), s.end.coerceIn(0, s.text.length))))
    }
    if (sheet != null) {
        sheet.editPiece = { pp, lv ->
            val g = NotePieces.replace(current.text, pp, lv.text)
            fun G(x: Int) = NotePieces.toGlobal(pp, x).coerceIn(0, g.length)
            armed = null
            emit(TextFieldValue(g, TextRange(G(lv.selection.start), G(lv.selection.end)), lv.composition?.let { TextRange(G(it.start), G(it.end)) }))
        }
        sheet.linkFor = { pieceOf ->
            PieceLink(
                history = history,
                tick = { tick },
                bump = { tick++ },
                global = { lv ->
                    val pp = pieceOf()
                    NoteHistory.Snap(NotePieces.replace(current.text, pp, lv.text), NotePieces.toGlobal(pp, lv.selection.start), NotePieces.toGlobal(pp, lv.selection.end))
                },
                globalValue = { current },
                globalSet = { setGlobal(it) },
                restore = { s -> restoreSnap(s) },
                // Indietro all'inizio della casella: la riga si unisce a quella sopra, come nella nota. Sopra un blocco no:
                // il blocco si toglie tenendolo premuto (Togli).
                backAtStart = {
                    val pp = pieceOf()
                    val t = current.text
                    if (pp.start > 0 && !NoteLines.lineAt(t, pp.start - 1).isBlock) {
                        setGlobal(TextFieldValue(t.removeRange(pp.start - 1, pp.start), TextRange(pp.start - 1)))
                    } else haptic(Haptic.TICK)
                },
                hidden = emptyList(),
            )
        }
        sheet.target = RichBar.Target(
            sheet, { current }, { setGlobal(it) },
            canUndo = { tick; history.canUndo },
            canRedo = { tick; history.canRedo },
            undo = { history.undo(snap(current))?.let(::restoreSnap); tick++ },
            redo = { history.redo(snap(current))?.let(::restoreSnap); tick++ },
            extras = slashExtras,
            add = onAdd,
            photoToTop = onPhotoToTop,
        )
        // Si scrive nella nota (testo scelto tenendo premuto): la casella sparisce, una cosa sola alla volta.
        LaunchedEffect(focusedOrd) { if (focusedOrd != null) sheet.clear() }
    }
    /** Il tocco su un pezzo di testo: la riga toccata diventa quella della casella; la tastiera, se c'era, passa lì. */
    fun pickIn(p: NotePieces.Piece, local: Int) {
        val s = sheet ?: return
        haptic(Haptic.TICK)
        var t = current.text
        val at = if (p.virtual) { t = t + "\n"; t.length } else NotePieces.toGlobal(p, local).coerceIn(0, t.length)
        val wasWriting = focusedOrd != null || s.writing
        if (t != current.text) setGlobal(TextFieldValue(t, TextRange(at))) else { armed = null; emit(TextFieldValue(t, TextRange(at))) }
        s.pickLine()
        if (wasWriting) s.write()
    }

    val colors = MaterialTheme.colorScheme

    // Il testo scelto (2026-12-09): «Sotto-nota» e «In più note» stanno nel menu del testo, non più in chip sopra la barra.
    // «Link» (2026-12-14): il testo scelto diventa un link; prima solo scrivendo [testo](indirizzo) a mano.
    var linkAsk by remember { mutableStateOf<TextRange?>(null) }
    val extras = if (readOnly || onAdd == null) emptyList() else listOf(
        TextToolbarExtra("Link", needsSelection = true) { linkAsk = current.selection },
        TextToolbarExtra("Sotto-nota", needsSelection = true) { RichBar.target?.let { t -> selectionToSubNote(context, t) } },
        TextToolbarExtra("In più note", needsSelection = true) { RichBar.target?.let { t -> selectionToSync(context, t) } },
    )
    linkAsk?.let { sel ->
        BoardTextDialog(
            title = "Link",
            start = "",
            hint = "L'indirizzo, per esempio canvas.it",
            onDone = { t ->
                linkAsk = null
                NoteFormat.webUrl(t)?.let { url ->
                    val now = current.text
                    if (sel.max <= now.length) {
                        val e = NoteFormat.link(now, sel.min, sel.max, url)
                        setGlobal(TextFieldValue(e.text, TextRange(e.end)))
                    }
                }
            },
            onDismiss = { linkAsk = null },
        )
    }
    WithTextExtras(extras) { Column(modifier) {
        // Ogni pezzo nel suo gruppo con chiave, senza uscite a metà giro (2026-12-14): con i "return" dentro il giro
        // i ricordi dei pezzi si scambiavano quando un blocco entrava o usciva, e l'editor si ridisegnava all'infinito.
        pieces.forEachIndexed { i, p ->
            val ord = ords[i]
            if (p.block) {
                val kind = NoteLines.lineAt(value.text, p.start).kind
                key("b$ord:$kind") {
                    if (globalFolds.none { p.start in it }) {
                        // Lo spazio fra due blocchi attaccati (e sopra un blocco in cima): un tocco = una riga vuota lì.
                        if (i == 0 && !readOnly) LineGap { newLineAt(p, below = false) }
                        val on = armed == p.start
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = BLOCK_GAP)
                                .then(
                                    if (on) Modifier
                                        .border(2.dp, colors.primary, RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
                                        .padding(4.dp)
                                        .semantics { contentDescription = "Blocco scelto: Indietro lo toglie" }
                                    else Modifier,
                                ),
                        ) {
                            NoteBlockPiece(value.text, p.start, host)
                        }
                        if (pieces.getOrNull(i + 1)?.block == true && !readOnly) LineGap { newLineAt(p, below = true) }
                    }
                }
            } else key("t$ord") {
                // Tutto il pezzo dentro un titolo chiuso: non si vede.
                if (!(p.length > 0 && globalFolds.any { p.start >= it.first && p.end <= it.last + 1 })) {
                    val localText = NotePieces.textOf(value.text, p)
                    fun loc(g: Int) = NotePieces.toLocal(p, g)
                    val sel = value.selection
                    val ls = loc(sel.start)
                    val le = loc(sel.end)
                    val localSel = if (ls != null && le != null) TextRange(ls, le) else TextRange(if (le != null) le else 0)
                    val comp = value.composition?.let { c -> val a = loc(c.start); val b = loc(c.end); if (a != null && b != null) TextRange(a, b) else null }
                    val local = TextFieldValue(localText, localSel, comp)
                    val hidden = globalFolds.mapNotNull { r ->
                        val a = maxOf(r.first, p.start)
                        val b = minOf(r.last, p.end - 1)
                        if (a <= b && !p.virtual) (a - p.start)..(b - p.start) else null
                    }
                    val before = if (find.isNullOrBlank()) 0 else NoteLines.matches(value.text, find).count { it.first < p.start }
                    val reveal = revealAt?.let { (at, n) -> loc(at)?.let { it to n } }
                    val pieceNow by rememberUpdatedState(p)
                    val above = NotePieces.blockAbove(pieces, i)
                    val link = PieceLink(
                        history = history,
                        tick = { tick },
                        bump = { tick++ },
                        global = { lv ->
                            val pp = pieceNow
                            NoteHistory.Snap(NotePieces.replace(current.text, pp, lv.text), NotePieces.toGlobal(pp, lv.selection.start), NotePieces.toGlobal(pp, lv.selection.end))
                        },
                        globalValue = { current },
                        globalSet = { setGlobal(it) },
                        restore = { s ->
                            armed = null
                            emit(TextFieldValue(s.text, TextRange(s.start.coerceIn(0, s.text.length), s.end.coerceIn(0, s.text.length))))
                        },
                        backAtStart = above?.let { b ->
                            {
                                if (armed == b.start) {
                                    // Prima il fuoco passa al pezzo sopra, poi (al disegno dopo) il blocco va via: il campo
                                    // che ha ricevuto il tasto non sparisce mentre lo sta ancora usando (2026-12-14).
                                    val keep = if (i >= 2 && !pieces[i - 2].block) ords[i - 2] else null
                                    armed = null
                                    scope.launch {
                                        keep?.let { k -> runCatching { requesters[k]?.requestFocus() } }
                                        withFrameNanos { }
                                        val now = NotePieces.split(current.text).firstOrNull { it.block && it.start == b.start } ?: return@launch
                                        val e = NotePieces.removeBlock(current.text, now)
                                        setGlobal(TextFieldValue(e.text, TextRange(e.start)))
                                        CaptureFeedback.tell(context, "Blocco tolto dalla nota", Icons.Outlined.Delete, "Annulla") { emit(snapBack(history, current)) }
                                    }
                                } else armed = b.start
                            }
                        },
                        hidden = hidden,
                    )
                    val req = remember { FocusRequester() }
                    requesters[ord] = req
                    RichNoteField(
                        value = local,
                        onValueChange = { lv ->
                            val pp = pieceNow
                            val g = NotePieces.replace(current.text, pp, lv.text)
                            fun G(x: Int) = NotePieces.toGlobal(pp, x).coerceIn(0, g.length)
                            val gv = TextFieldValue(g, TextRange(G(lv.selection.start), G(lv.selection.end)), lv.composition?.let { TextRange(G(it.start), G(it.end)) })
                            if (gv.text != current.text || gv.selection != current.selection) armed = null
                            emit(gv)
                        },
                        readOnly = readOnly,
                        tapParts = tapParts,
                        textStyle = textStyle,
                        placeholder = if (pieces.size == 1) placeholder else "",
                        focusRequester = req,
                        onFocusChange = { f -> if (f) focusedOrd = ord else if (focusedOrd == ord) focusedOrd = null },
                        keepInView = keepInView,
                        tappedBelow = if (i == lastText) tappedBelow else 0,
                        sendToTodo = sendToTodo,
                        noteId = noteId,
                        lineMore = lineMore,
                        onAdd = onAdd,
                        onPhotoToTop = onPhotoToTop,
                        lineHandle = lineHandle,
                        onAllDone = onAllDone,
                        find = find,
                        findAt = findAt - before,
                        revealAt = reveal,
                        foldedStart = folded,
                        onFolded = { f -> folded = f },
                        slashExtras = slashExtras,
                        piece = link,
                        onPick = sheet?.let { { local: Int -> pickIn(pieceNow, local) } },
                        pickedAt = if (sheet?.line == true && focusedOrd == null) loc(sel.end) else null,
                        modifier = Modifier.fillMaxWidth().testTag("notePiece$ord"),
                    )
                }
            }
        }
    } }
}

/** Annulla dopo un blocco tolto con Indietro: il passo prima, se c'è. */
private fun snapBack(history: NoteHistory, now: TextFieldValue): TextFieldValue {
    val s = history.undo(NoteHistory.Snap(now.text, now.selection.start, now.selection.end)) ?: return now
    return TextFieldValue(s.text, TextRange(s.start.coerceIn(0, s.text.length), s.end.coerceIn(0, s.text.length)))
}

/** Lo spazio toccabile fra due blocchi: il tocco fa una riga vuota per scriverci. */
@Composable
private fun LineGap(onTap: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(18.dp)
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = onTap)
            .semantics { contentDescription = "Scrivi qui" },
    )
}

/** Lo spazio sopra e sotto ogni blocco. */
private val BLOCK_GAP = 8.dp

/** Quanto aspetta prima di dire che nessun pezzo scrive più (il fuoco che passa da un pezzo all'altro). */
private const val FOCUS_GAP_MS = 120L
