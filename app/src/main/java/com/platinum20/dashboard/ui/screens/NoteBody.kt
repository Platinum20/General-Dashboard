package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import com.platinum20.dashboard.notes.NoteMove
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
    /** Mentre si sposta una riga col dito: il dito (y sullo schermo) vicino al bordo fa scorrere la pagina. */
    edgeScroll: ((Float) -> Unit)? = null,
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
    val sheetFocus = if (readOnly) null else LocalNoteSheet.current
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    val imeNow = WindowInsets.isImeVisible
    LaunchedEffect(focus.asked) {
        if (focus.asked == 0) return@LaunchedEffect
        // Con la casella (come Sheets): la riga del cursore va nella casella e si scrive lì, non nel pezzo.
        if (sheetFocus != null) {
            sheetFocus.pickLine()
            sheetFocus.write()
            return@LaunchedEffect
        }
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
            val comp = lv.composition?.let { TextRange(G(it.start), G(it.end)) }
            // I numeri della lista si rifanno sulla nota intera: la casella vede una riga sola.
            val r = NoteLines.renumber(NoteLines.Edit(g, G(lv.selection.start), G(lv.selection.end)))
            if (r.text != g && (comp == null || r.text.length == g.length)) emit(TextFieldValue(r.text, TextRange(r.start, r.end), comp))
            else emit(TextFieldValue(g, TextRange(G(lv.selection.start), G(lv.selection.end)), comp))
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
                // Indietro all'inizio della casella: la riga si unisce a quella sopra, come nella nota. Sopra un blocco vale
                // la regola di sempre: il primo Indietro lo accende (bordo blu), il secondo lo toglie.
                backAtStart = {
                    val pp = pieceOf()
                    val t = current.text
                    val b = if (pp.start > 0) NotePieces.split(t).lastOrNull { it.block && it.start < pp.start && pp.start - it.end <= 1 } else null
                    when {
                        pp.start == 0 -> haptic(Haptic.TICK)
                        b == null -> setGlobal(TextFieldValue(t.removeRange(pp.start - 1, pp.start), TextRange(pp.start - 1)))
                        armed == b.start -> {
                            armed = null
                            val e = NotePieces.removeBlock(t, b)
                            setGlobal(TextFieldValue(e.text, TextRange(e.start)))
                            CaptureFeedback.tell(context, "Blocco tolto dalla nota", Icons.Outlined.Delete, "Annulla") { emit(snapBack(history, current)) }
                        }
                        else -> { haptic(Haptic.TICK); armed = b.start }
                    }
                },
                hidden = emptyList(),
                renumber = false,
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
        // Con la tastiera aperta (anche su una casella di un blocco) si continua a scrivere, nella casella.
        val wasWriting = focusedOrd != null || s.writing || imeNow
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
    // Spostare righe e blocchi col dito (Antonio 2026-12-15): tieni premuto e trascina, una lineetta blu dice dove va;
    // di lato cambia il livello delle voci. Un gestore solo per tutta la nota: righe, voci con sotto-voci e blocchi.
    val rowsByOrd = remember { HashMap<Int, () -> List<RowAt>>() }
    val blockAt = remember { HashMap<Int, androidx.compose.ui.layout.LayoutCoordinates>() }
    var bodyAt by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var drag by remember { mutableStateOf<BodyDrag?>(null) }
    var finger by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var gap by remember { mutableStateOf<BodyGap?>(null) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val indentPx = with(density) { 30.sp.toPx() }

    /** Ogni riga e ogni blocco visibile, dall'alto in basso: (prima riga, ultima riga, alto, basso) sullo schermo. */
    fun units(): List<BodyUnit> {
        val text = current.text
        val lines = NoteLines.parse(text)
        val out = mutableListOf<BodyUnit>()
        var t = 0
        NotePieces.split(text).forEach { p ->
            if (p.block) {
                val c = blockAt[p.start]
                if (c != null && c.isAttached) {
                    val r = c.boundsInRoot()
                    val first = lines.indexOfFirst { it.start >= p.start }
                    val last = lines.indexOfLast { it.start <= p.end }
                    if (first >= 0 && last >= first) out += BodyUnit(first, last, r.top, r.bottom)
                }
            } else {
                val ord = t++
                if (!p.virtual) rowsByOrd[ord]?.invoke()?.forEach { row ->
                    val idx = NoteLines.lineAt(text, (p.start + row.start).coerceIn(0, text.length)).index
                    out += BodyUnit(idx, idx, row.top, row.bottom)
                }
            }
        }
        return out.sortedBy { it.top }
    }

    fun aim() {
        val d = drag ?: return
        val text = current.text
        val us = units().filter { it.first !in d.span && it.last !in d.span }
        if (us.isEmpty()) return
        val i = NoteMove.nearest(us.map { it.top }, us.last().bottom, finger.y)
        val before = if (i < us.size) us[i].first else NoteLines.parse(text).size
        val y = if (i < us.size) us[i].top else us.last().bottom
        val level = if (d.list) {
            val r = NoteMove.levels(text, d.span, before)
            (d.level0 + kotlin.math.round((finger.x - d.x0) / indentPx).toInt()).coerceIn(r.first, r.last)
        } else null
        val next = BodyGap(before, y, level)
        if (gap?.before != next.before || gap?.level != next.level) haptic(Haptic.TICK)
        gap = next
    }

    fun startDrag(at: androidx.compose.ui.geometry.Offset): Boolean {
        if (readOnly) return false
        val us = units()
        val hit = us.firstOrNull { at.y >= it.top && at.y <= it.bottom } ?: us.minByOrNull { minOf(kotlin.math.abs(it.top - at.y), kotlin.math.abs(it.bottom - at.y)) }?.takeIf {
            minOf(kotlin.math.abs(it.top - at.y), kotlin.math.abs(it.bottom - at.y)) < with(density) { 24.dp.toPx() }
        } ?: return false
        val text = current.text
        val span = NoteMove.span(text, hit.first)
        val lines = NoteLines.parse(text)
        val first = lines.getOrNull(span.first) ?: return false
        val inSpan = us.filter { it.first in span }
        ActionBubble.dismiss()
        haptic(Haptic.LONG_PRESS)
        drag = BodyDrag(
            span = span,
            x0 = at.x,
            level0 = first.level,
            list = first.isList,
            label = if (first.isBlock) "Blocco" else NoteLines.plainLine(text.substring(first.start, first.end)).ifBlank { "Riga vuota" },
            top = inSpan.minOfOrNull { it.top } ?: hit.top,
            bottom = inSpan.maxOfOrNull { it.bottom } ?: hit.bottom,
        )
        finger = at
        gap = null
        aim()
        return true
    }

    fun endDrag(drop: Boolean) {
        val d = drag
        val g = gap
        drag = null
        gap = null
        if (!drop || d == null || g == null) return
        val text = current.text
        if (NoteMove.same(text, d.span, g.before, g.level)) return
        val e = NoteMove.move(text, d.span, g.before, g.level)
        haptic(Haptic.CONFIRM)
        setGlobal(TextFieldValue(e.text, TextRange(e.start)))
    }

    // Vicino ai bordi la pagina scorre da sola, e la lineetta si rifà su quello che si vede adesso.
    val edge by rememberUpdatedState(edgeScroll)
    LaunchedEffect(drag != null) {
        while (drag != null) {
            withFrameNanos { }
            edge?.invoke(finger.y)
            aim()
        }
    }

    val dragColor = MaterialTheme.colorScheme.primary
    WithTextExtras(extras) { Box(
        modifier
            .onGloballyPositioned { bodyAt = it }
            .holdToMove(
                enabled = !readOnly,
                toRoot = { p -> bodyAt?.localToRoot(p) ?: p },
                onStart = { p -> startDrag(p) },
                onMove = { p -> finger = p; aim() },
                onEnd = { drop -> endDrag(drop) },
            )
            .drawWithContent {
                drawContent()
                val d = drag ?: return@drawWithContent
                val origin = bodyAt?.takeIf { it.isAttached }?.positionInRoot() ?: return@drawWithContent
                // Quello che si sposta, velato; e la lineetta blu dove andrà.
                drawRoundRect(
                    dragColor.copy(alpha = 0.10f),
                    androidx.compose.ui.geometry.Offset(-6.dp.toPx(), d.top - origin.y),
                    androidx.compose.ui.geometry.Size(size.width + 12.dp.toPx(), d.bottom - d.top),
                    androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                )
                val g = gap ?: return@drawWithContent
                val y = g.y - origin.y
                val x = (g.level ?: 0) * indentPx
                drawLine(dragColor, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Offset(size.width, y), 2.5.dp.toPx())
                drawCircle(dragColor, 4.5.dp.toPx(), androidx.compose.ui.geometry.Offset(x, y))
            },
    ) { Column(Modifier.fillMaxWidth()) {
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
                                .onGloballyPositioned { blockAt[p.start] = it }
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
                        onRows = { f -> rowsByOrd[ord] = f },
                        modifier = Modifier.fillMaxWidth().testTag("notePiece$ord"),
                    )
                }
            }
        }
    }
        // Il nome di quello che si sposta segue il dito, un filo sopra.
        drag?.let { d ->
            val origin = bodyAt?.takeIf { it.isAttached }?.positionInRoot()
            if (origin != null) androidx.compose.material3.Text(
                d.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier
                    .offset { androidx.compose.ui.unit.IntOffset(0, (finger.y - origin.y - 56.dp.toPx()).toInt()) }
                    .fillMaxWidth(0.75f)
                    .shadow(8.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(glassRim(), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            )
        }
    } }
}

/** Una riga o un blocco della nota sullo schermo (per spostarli col dito). */
internal class BodyUnit(val first: Int, val last: Int, val top: Float, val bottom: Float)

/** Quello che si sta spostando: le righe, da dove è partito il dito, il livello di prima, il nome da mostrare. */
internal class BodyDrag(val span: IntRange, val x0: Float, val level0: Int, val list: Boolean, val label: String, val top: Float, val bottom: Float)

/** Dove andrà: prima della riga [before], la lineetta all'altezza [y], al livello [level] (null = non è una voce). */
internal class BodyGap(val before: Int, val y: Float, val level: Int?)

/**
 * Tieni premuto e trascina (2026-12-15): guarda il dito senza toccare niente finché non passa il tempo del tieni premuto e
 * poi il dito si muove; da lì il trascinamento è suo (la pagina non scorre, il fumetto aperto si chiude). Un dito che si
 * muove prima scorre la pagina come sempre; tieni premuto e lasci = il fumetto, di chi sta sotto.
 */
private fun Modifier.holdToMove(
    enabled: Boolean,
    toRoot: (androidx.compose.ui.geometry.Offset) -> androidx.compose.ui.geometry.Offset,
    onStart: (androidx.compose.ui.geometry.Offset) -> Boolean,
    onMove: (androidx.compose.ui.geometry.Offset) -> Unit,
    onEnd: (Boolean) -> Unit,
): Modifier = if (!enabled) this else pointerInput(Unit) {
    val pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
        val slop = viewConfiguration.touchSlop
        // Il fumetto del tieni premuto aspetta di sapere se la riga parte (Antonio 2026-12-15): tenere e muovere = sposta,
        // senza fumetto davanti. Si apre se il dito resta fermo un altro poco o si alza.
        ActionBubble.hold()
        var moving = false
        try {
            // Prima il tempo del tieni premuto, senza muoversi.
            val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val ev = awaitPointerEvent(pass)
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                    if (!ch.pressed || (ch.position - down.position).getDistance() > slop) return@withTimeoutOrNull true
                }
                @Suppress("UNREACHABLE_CODE") true
            }
            if (early != null) return@awaitEachGesture
            // Poi il dito deve muoversi: fermo e lasciato = era solo il tieni premuto.
            var start: androidx.compose.ui.input.pointer.PointerInputChange? = null
            val gone = withTimeoutOrNull(HOLD_BUBBLE_WAIT_MS) {
                while (true) {
                    val ev = awaitPointerEvent(pass)
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                    if (!ch.pressed) return@withTimeoutOrNull true
                    if ((ch.position - down.position).getDistance() > slop) { start = ch; return@withTimeoutOrNull false }
                }
                @Suppress("UNREACHABLE_CODE") true
            }
            if (gone == true) return@awaitEachGesture
            if (start == null) {
                // Fermo abbastanza: il fumetto. Se poi il dito si muove, la riga parte e il fumetto si chiude.
                ActionBubble.release(open = true)
                while (true) {
                    val ev = awaitPointerEvent(pass)
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                    if (!ch.pressed) return@awaitEachGesture
                    if ((ch.position - down.position).getDistance() > slop) { start = ch; break }
                }
            }
            val first = start ?: return@awaitEachGesture
            moving = true
            ActionBubble.release(open = false)
            ActionBubble.dismiss()
            if (!onStart(toRoot(down.position))) return@awaitEachGesture
            first.consume()
            onMove(toRoot(first.position))
            while (true) {
                val ev = awaitPointerEvent(pass)
                val ch = ev.changes.firstOrNull { it.id == down.id }
                if (ch == null) { onEnd(false); return@awaitEachGesture }
                ch.consume()
                if (!ch.pressed) { onEnd(true); return@awaitEachGesture }
                onMove(toRoot(ch.position))
            }
        } finally {
            ActionBubble.release(open = !moving)
        }
    }
}

/** Dopo il tieni premuto, quanto il dito può restare fermo prima che si apra il fumetto: muovendosi prima, la riga parte. */
private const val HOLD_BUBBLE_WAIT_MS = 350L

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
