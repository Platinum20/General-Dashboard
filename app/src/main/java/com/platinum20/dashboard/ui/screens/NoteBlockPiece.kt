package com.platinum20.dashboard.ui.screens

import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.East
import androidx.compose.material.icons.outlined.West
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.RemoveDone
import com.platinum20.dashboard.notes.NoteLists
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material.icons.outlined.KeyboardHide
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Share
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.FormatColorText
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.composed
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlinx.coroutines.launch
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import com.platinum20.dashboard.notes.QuickParse
import com.platinum20.dashboard.notes.NoteTable
import com.platinum20.dashboard.notes.NoteAudio
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.foundation.layout.Column
import com.platinum20.dashboard.docs.DocumentsStore
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platinum20.dashboard.capture.CaptureFeedback
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.automirrored.outlined.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.outlined.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.StrikethroughS
import androidx.compose.material.icons.outlined.TextFormat
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import com.platinum20.dashboard.notes.NoteHistory
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Link
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.notes.NoteFormat
import com.platinum20.dashboard.notes.NoteLines
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.NoteText
import com.platinum20.dashboard.notes.SyncBlocks
import com.platinum20.dashboard.notes.NoteMargins
import com.platinum20.dashboard.notes.NoteOutline
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Description
import com.platinum20.dashboard.notes.NotePieces

/**
 * Un blocco della nota a pezzi (2026-12-09, editor rifatto): disegnato per davvero, alto quanto serve, non più sopra
 * una riga di testo nascosta da misurare. Tocchi e fumetti sono quelli di prima; ogni modifica passa da [BlockHost] e
 * cambia il testo intero della nota.
 */
internal class BlockHost(
    val value: () -> TextFieldValue,
    val set: (TextFieldValue) -> Unit,
    val emit: (TextFieldValue) -> Unit,
    /** Torna a scrivere nel testo, dove sta il cursore. */
    val focusText: () -> Unit,
    val readOnly: Boolean,
    val noteId: Long?,
    val onPhotoToTop: ((String) -> Unit)?,
    /** Una riga vuota sopra o sotto un blocco, con il cursore lì ([NotePieces.newLine]). */
    val newLine: (NotePieces.Piece, Boolean) -> Unit = { _, _ -> },
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun NoteBlockPiece(text: String, start: Int, host: BlockHost, modifier: Modifier = Modifier) {
    val line = NoteLines.lineAt(text, start.coerceIn(0, text.length))
    val raw = text.substring(line.start, line.end)
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val inApp = LocalInAppNav.current
    val density = LocalDensity.current
    val readOnly = host.readOnly
    val noteId = host.noteId
    val onPhotoToTop = host.onPhotoToTop
    val notesData by NotesStore.data.collectAsStateWithLifecycle()
    val previews by com.platinum20.dashboard.notes.LinkPreview.cards.collectAsStateWithLifecycle()
    var wantCell by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    var activeTable by remember { mutableStateOf<Int?>(null) }
    var boardDialog by remember { mutableStateOf<Triple<Int, Int, String>?>(null) }
    var tableDate by remember { mutableStateOf<Triple<IntRange, Int, Int>?>(null) }
    val tableDateDone = remember { mutableMapOf<Int, (Int, Int, java.time.LocalDate) -> Unit>() }
    var buttonDialog by remember { mutableStateOf<Int?>(null) }
    var countDialog by remember { mutableStateOf<Int?>(null) }
    var wantCode by remember { mutableStateOf<Int?>(null) }
    var openFile by remember { mutableStateOf<Pair<String, String>?>(null) }
    fun replaceLine(index: Int, with: String?) {
        val now = host.value().text
        val ln = NoteLines.parse(now).getOrNull(index) ?: return
        val t = if (with == null) NoteLines.remove(now, index) else now.substring(0, ln.start) + with + now.substring(ln.end)
        val at = if (with == null) ln.start else ln.start + with.length
        host.set(TextFieldValue(t, TextRange(at.coerceIn(0, t.length))))
    }
    fun undoable(said: String, run: () -> Unit) {
        val before = host.value()
        run()
        CaptureFeedback.tell(context, said, Icons.Outlined.Delete, "Annulla") { host.emit(before) }
    }
    val place = modifier.fillMaxWidth()
    // Su e Giù nel fumetto di ogni blocco (2026-12-09): il blocco intero scambia il posto con la riga accanto.
    fun moves(): Array<BubbleAction> {
        val now = host.value().text
        val me = NotePieces.split(now).firstOrNull { it.block && line.start in it.start..it.end } ?: return emptyArray()
        fun go(up: Boolean) {
            val e = NotePieces.moveBlock(host.value().text, me, up) ?: return
            haptic(Haptic.TICK)
            host.set(TextFieldValue(e.text, host.value().selection))
            ActionBubble.dismiss()
        }
        val chips = listOfNotNull(
            if (me.start > 0) BubbleChip("Su", icon = Icons.Outlined.ArrowUpward) { go(true) } else null,
            if (me.end < now.length) BubbleChip("Giù", icon = Icons.Outlined.ArrowDownward) { go(false) } else null,
        )
        // Una riga vuota sopra o sotto (2026-12-14): per scrivere fra due blocchi attaccati.
        fun line(below: Boolean) {
            ActionBubble.dismiss()
            host.newLine(me, below)
        }
        val lines = choice(
            "Riga vuota",
            BubbleChip("Sopra", icon = Icons.Outlined.VerticalAlignTop) { line(false) },
            BubbleChip("Sotto", icon = Icons.Outlined.VerticalAlignBottom) { line(true) },
        )
        return if (chips.isEmpty()) arrayOf(lines) else arrayOf(choice("Sposta", *chips.toTypedArray()), lines)
    }
    when (line.kind) {
        NoteLines.Kind.COLUMNS -> {
            val (a, b) = NoteLines.columns(raw)
            // La casella in basso (Antonio 2026-12-15): un tocco sceglie la colonna, si scrive giù; la scelta la segue.
            val colSheet = if (readOnly) null else LocalNoteSheet.current
            val colStart = line.start
            fun colLine(t: String) = NoteLines.parse(t).firstOrNull { it.start == colStart && it.kind == NoteLines.Kind.COLUMNS }
            fun colCell(side: Int): NoteSheet.Cell = NoteSheet.Cell(
                table = colStart, r = 0, c = side,
                read = {
                    val t = host.value().text
                    colLine(t)?.let { l -> NoteLines.columns(t.substring(l.start, l.end)).let { if (side == 0) it.first else it.second } }.orEmpty()
                },
                write = { v ->
                    val t = host.value().text
                    colLine(t)?.let { l ->
                        val (x, y) = NoteLines.columns(t.substring(l.start, l.end))
                        val piece = if (side == 0) NoteLines.columnsLine(v, y) else NoteLines.columnsLine(x, v)
                        val next = t.substring(0, l.start) + piece + t.substring(l.end)
                        host.set(TextFieldValue(next, TextRange(l.start + piece.length)))
                    }
                },
                next = {},
                label = if (side == 0) "Sinistra" else "Destra",
                multiline = true,
            )
            NoteColumnsBlock(
                left = a, right = b, readOnly = readOnly,
                picked = colSheet?.cell?.takeIf { it.table == colStart && it.r == 0 }?.c,
                onPick = colSheet?.let { s -> { side: Int -> haptic(Haptic.TICK); s.pickCell(colCell(side)); s.write() } },
                want = wantCell?.takeIf { it.first == line.index }?.third,
                modifier = place,
                onWanted = { wantCell = null },
                onChange = { x, y -> replaceLine(line.index, NoteLines.columnsLine(x, y)) },
                onLongPress = {
                    haptic(Haptic.LONG_PRESS)
                    ActionBubble.show(
                        BubbleHead("Due colonne"), *moves(),
                        act(BubbleGroup.CAMBIA, Icons.AutoMirrored.Outlined.Notes, "Diventa testo normale", "prima la sinistra, poi la destra") {
                            host.set(TextFieldValue(NoteLines.uncolumn(host.value().text, line.index), TextRange(line.start)))
                        },
                        act(BubbleGroup.CAMBIA, Icons.Outlined.SwapHoriz, "Scambia le colonne", "la destra va a sinistra") { replaceLine(line.index, NoteLines.columnsLine(b, a)) },
                        Slot.remove { undoable("Colonne tolte dalla nota") { replaceLine(line.index, null) } },
                    )
                },
            )
        }
        NoteLines.Kind.PAGE -> {
            val id = NoteLines.pageId(raw)
            val note = notesData.notes.firstOrNull { it.id == id }
            val label = NoteFormat.linkAt(raw, 1)?.second?.removePrefix("📄 ") ?: "Pagina"
            val name = note?.plainTitle?.ifEmpty { null } ?: label
            NotePageRow(
                emoji = note?.emoji ?: com.platinum20.dashboard.notes.NoteSymbols.NOTE,
                title = name,
                modifier = place,
                onOpen = { haptic(Haptic.TICK); openNoteLink(inApp, "${NoteFormat.NOTE_LINK}$id", name) },
                onLongPress = if (readOnly) null else ({
                    haptic(Haptic.LONG_PRESS)
                    ActionBubble.show(
                        BubbleHead("Sotto-nota", name), *moves(),
                        Slot.open { openNoteLink(inApp, "${NoteFormat.NOTE_LINK}$id", name) },
                        Slot.remove { undoable("Tolta dalla nota, resta fra le note") { replaceLine(line.index, null) } },
                    )
                }),
            )
        }
        NoteLines.Kind.BOOKMARK -> {
            val url = NoteLines.bookmarkUrl(raw).orEmpty()
            LaunchedEffect(url) { if (url.isNotEmpty()) com.platinum20.dashboard.notes.LinkPreview.fetch(context, url) }
            val card = previews[url]
            NoteBookmarkCard(
                url = url, card = card, fallback = NoteLines.host(url), modifier = place,
                onOpen = { haptic(Haptic.TICK); openBookmark(inApp, url, card) },
                onLongPress = if (readOnly) null else ({
                    haptic(Haptic.LONG_PRESS)
                    ActionBubble.show(
                        BubbleHead("Anteprima", card?.title ?: NoteLines.host(url)), *moves(),
                        Slot.open { openBookmark(inApp, url, card) },
                        act(BubbleGroup.CAMBIA, Icons.Outlined.Link, "Diventa un link nel testo", "solo il titolo, sottolineato") {
                            val title = (card?.title ?: NoteLines.host(url)).replace('[', '(').replace(']', ')')
                            replaceLine(line.index, "[$title]($url)")
                        },
                        Slot.shareText(context, com.platinum20.dashboard.share.ShareTexts.lines(card?.title, url)),
                        Slot.remove { undoable("Anteprima tolta dalla nota") { replaceLine(line.index, null) } },
                    )
                }),
            )
        }
        NoteLines.Kind.BOARD -> {
            val cards = NoteLines.boardItems(text, line.index).map {
                BoardCard(it.index, NoteLines.plainLine(text.substring(it.start, it.end)), NoteLines.stateOf(it))
            }
            // La casella in basso (Antonio 2026-12-15): una scheda è una riga della nota, un tocco la sceglie e si scrive giù.
            val boardSheet = if (readOnly) null else LocalNoteSheet.current
            // Le schede sono righe nascoste: la casella le scrive come una casella (Invio = una scheda nuova sotto).
            fun pickCardLine(index: Int) {
                val s0 = boardSheet ?: return
                val start0 = NoteLines.parse(host.value().text).getOrNull(index)?.start ?: return
                fun cardLine(t: String) = NoteLines.parse(t).firstOrNull { it.start == start0 && it.kind == NoteLines.Kind.CHECK }
                s0.pickCell(NoteSheet.Cell(
                    table = start0, r = 0, c = 0,
                    read = { val t = host.value().text; cardLine(t)?.let { NoteLines.content(t, it) }.orEmpty() },
                    write = { v ->
                        val t = host.value().text
                        cardLine(t)?.let { l -> host.set(TextFieldValue(NoteLines.setContent(t, l.index, v), host.value().selection)) }
                    },
                    next = {
                        val t = host.value().text
                        val next = NoteLines.boardAdd(t, line.index, "")
                        host.set(TextFieldValue(next, host.value().selection))
                        NoteLines.boardItems(next, line.index).lastOrNull()?.let { pickCardLine(it.index) }
                    },
                    label = "Scheda",
                ))
                s0.write()
            }
            val pickedCard = boardSheet?.cell?.takeIf { it.label == "Scheda" }?.table
            NoteBoard(
                cards = cards, readOnly = readOnly, modifier = place,
                picked = pickedCard?.let { st -> NoteLines.parse(text).firstOrNull { it.start == st }?.index },
                onPick = boardSheet?.let { { c: BoardCard -> haptic(Haptic.TICK); pickCardLine(c.line) } },
                onCard = { c ->
                    haptic(Haptic.LONG_PRESS)
                    ActionBubble.show(
                        BubbleHead("Scheda", c.title),
                        choice(
                            "Sposta in",
                            *listOf("Da iniziare", "In corso", "Fatto").mapIndexed { i, n ->
                                BubbleChip(n, selected = c.state == i) { host.set(TextFieldValue(NoteLines.setState(host.value().text, c.line, i), host.value().selection)) }
                            }.toTypedArray(),
                        ),
                        act(BubbleGroup.CAMBIA, Icons.Outlined.Edit, "Cambia il testo", "della scheda") {
                            if (boardSheet != null) pickCardLine(c.line) else boardDialog = Triple(line.index, c.line, c.title)
                        },
                        Slot.remove {
                            undoable("Scheda tolta dalla nota") { host.set(TextFieldValue(NoteLines.remove(host.value().text, c.line), host.value().selection)) }
                        },
                    )
                },
                onAdd = {
                    haptic(Haptic.TICK)
                    if (boardSheet == null) boardDialog = Triple(line.index, -1, "")
                    else {
                        // Una scheda vuota in Da iniziare, scelta: si scrive subito nella casella in basso.
                        val now = host.value().text
                        val next = NoteLines.boardAdd(now, line.index, "")
                        host.set(TextFieldValue(next, host.value().selection))
                        NoteLines.boardItems(next, line.index).lastOrNull()?.let { pickCardLine(it.index) }
                    }
                },
                onLongPress = if (readOnly) null else ({
                    haptic(Haptic.LONG_PRESS)
                    ActionBubble.show(
                        BubbleHead("Bacheca"), *moves(),
                        act(BubbleGroup.CAMBIA, Icons.AutoMirrored.Outlined.FormatListBulleted, "Diventa una lista", "le schede tornano voci da spuntare") { replaceLine(line.index, null) },
                        act(BubbleGroup.CREA, Icons.Outlined.Add, "Aggiungi una scheda", "in Da fare") { boardDialog = Triple(line.index, -1, "") },
                        Slot.remove {
                            undoable("Bacheca tolta dalla nota") {
                                val now = host.value().text
                                val bl = NoteLines.parse(now).getOrNull(line.index) ?: return@undoable
                                val r = NoteLines.blockOf(now, bl)
                                val to = if (r.last < now.length) r.last + 1 else r.last
                                val from = if (to == r.last && r.first > 0) r.first - 1 else r.first
                                host.set(TextFieldValue(now.removeRange(from, to), TextRange(from)))
                            }
                        },
                    )
                }),
            )
        }
        NoteLines.Kind.IMAGE -> {
            val path = NoteLines.imagePath(raw).orEmpty()
            fun photoActions() {
                haptic(Haptic.LONG_PRESS)
                ActionBubble.show(
                    BubbleHead("Foto"), *moves(),
                    *listOfNotNull(
                        onPhotoToTop?.let { top ->
                            act(BubbleGroup.CAMBIA, Icons.Outlined.VerticalAlignTop, "Metti in cima", "va fra le foto sopra il testo") {
                                replaceLine(line.index, null)
                                top(path)
                            }
                        },
                    ).toTypedArray(),
                    Slot.share { com.platinum20.dashboard.notes.NotePhotoFiles.share(context, "", listOf(path)) },
                    Slot.remove { undoable("Foto tolta dalla nota") { replaceLine(line.index, null) } },
                )
            }
            NoteImageBlock(path, place, onTap = { if (!readOnly) photoActions() }, onLongPress = if (readOnly) null else ({ photoActions() }))
        }
        // Il blocco sincronizzato (2026-12-08): la riga piccola in cima dice in quante note sta.
        NoteLines.Kind.SYNC -> {
            val bid = SyncBlocks.idOf(raw) ?: 0L
            val shared = remember(notesData, bid) { SyncBlocks.count(notesData.notes.map { it.text }, bid) }
            SyncMark(
                start = SyncBlocks.isStart(raw), shared = shared, modifier = place,
                onLongPress = if (readOnly) null else ({
                    haptic(Haptic.LONG_PRESS)
                    val title = SyncBlocks.title(SyncBlocks.contents(host.value().text)[bid].orEmpty())
                    ActionBubble.show(
                        BubbleHead("Blocco sincronizzato", title), *moves(),
                        act(BubbleGroup.CAMBIA, Icons.Outlined.LinkOff, "Scollega da questa nota", "le righe restano, non cambiano più con le altre") {
                            host.set(TextFieldValue(SyncBlocks.unwrap(host.value().text, bid), host.value().selection))
                        },
                        Slot.remove {
                            undoable("Blocco tolto da questa nota") {
                                host.set(TextFieldValue(SyncBlocks.remove(host.value().text, bid), TextRange(line.start.coerceAtMost(host.value().text.length))))
                            }
                        },
                    )
                }),
            )
        }
        // Idee Notion, gruppo B (2026-12-08).
        NoteLines.Kind.BUTTON -> {
            val b = com.platinum20.dashboard.notes.NoteBlocks.button(raw) ?: com.platinum20.dashboard.notes.NoteBlocks.NEW_BUTTON
            NoteButtonBlock(
                label = b.label, readOnly = readOnly, modifier = place,
                onPress = {
                    haptic(Haptic.CONFIRM)
                    val e = com.platinum20.dashboard.notes.NoteBlocks.press(host.value().text, line.index, java.time.LocalDate.now())
                    host.set(TextFieldValue(e.text, TextRange(e.start)))
                    host.focusText()
                },
                onLongPress = if (readOnly) null else ({
                    haptic(Haptic.LONG_PRESS)
                    fun set(nb: com.platinum20.dashboard.notes.NoteBlocks.Button) = replaceLine(line.index, com.platinum20.dashboard.notes.NoteBlocks.buttonLine(nb))
                    ActionBubble.show(
                        BubbleHead("Pulsante", b.label), *moves(),
                        act(BubbleGroup.CAMBIA, Icons.Outlined.Edit, "Cosa scrive", com.platinum20.dashboard.notes.NoteBlocks.summary(b)) { buttonDialog = line.index },
                        choice(
                            "Dove",
                            BubbleChip("Sotto il tasto", selected = !b.atEnd, icon = Icons.Outlined.VerticalAlignTop) { set(b.copy(atEnd = false)) },
                            BubbleChip("In fondo", selected = b.atEnd, icon = Icons.Outlined.VerticalAlignBottom) { set(b.copy(atEnd = true)) },
                        ),
                        choice(
                            "La data di oggi",
                            BubbleChip("Sì", selected = b.withDate) { set(b.copy(withDate = true)) },
                            BubbleChip("No", selected = !b.withDate) { set(b.copy(withDate = false)) },
                        ),
                        Slot.remove { undoable("Pulsante tolto dalla nota") { replaceLine(line.index, null) } },
                    )
                }),
            )
        }
        NoteLines.Kind.CODE -> {
            val code = com.platinum20.dashboard.notes.NoteBlocks.code(raw)
            fun copy(t: String, all: Boolean) {
                haptic(Haptic.TICK)
                Clip.copy(context, "Codice", t, if (all) "Codice copiato" else "Copiato: ${t.take(40)}")
            }
            NoteCodeBlock(
                code = code, editing = wantCode == line.index, readOnly = readOnly, modifier = place,
                onEditing = { on -> wantCode = if (on) line.index else null },
                onChange = { t -> replaceLine(line.index, com.platinum20.dashboard.notes.NoteBlocks.codeLine(t)) },
                onCopy = { t, all -> copy(t, all) },
                onLongPress = if (readOnly) null else ({
                    haptic(Haptic.LONG_PRESS)
                    ActionBubble.show(
                        BubbleHead("Codice", code.lines().size.let { if (it == 1) "1 riga" else "$it righe" }), *moves(),
                        act(BubbleGroup.CAMBIA, Icons.Outlined.Edit, "Cambia il codice", "si scrive senza correttore") { wantCode = line.index },
                        act(BubbleGroup.CAMBIA, Icons.AutoMirrored.Outlined.Notes, "Diventa testo normale", "una riga di testo per ogni riga") {
                            val now = host.value().text
                            val ln = NoteLines.parse(now).getOrNull(line.index) ?: return@act
                            val t = now.substring(0, ln.start) + code + now.substring(ln.end)
                            host.set(TextFieldValue(t, TextRange(ln.start + code.length)))
                        },
                        Slot.share(copy = { copy(code, true) }, copyTitle = "Copia il codice", copyDetail = "tutto il blocco") { shareText(context, code) },
                        Slot.remove { undoable("Codice tolto dalla nota") { replaceLine(line.index, null) } },
                    )
                }),
            )
        }
        NoteLines.Kind.FILE -> {
            val name = com.platinum20.dashboard.notes.NoteBlocks.fileName(raw)
            val path = com.platinum20.dashboard.notes.NoteBlocks.filePath(raw).orEmpty()
            NoteFileCard(
                name = name, path = path, modifier = place,
                onOpen = { haptic(Haptic.TICK); openFile = path to name },
                onLongPress = if (readOnly) null else ({
                    haptic(Haptic.LONG_PRESS)
                    ActionBubble.show(
                        BubbleHead("File", name), *moves(),
                        Slot.open { openFile = path to name },
                        Slot.share { com.platinum20.dashboard.notes.NoteFiles.share(context, path, name) },
                        Slot.remove { undoable("File tolto dalla nota") { replaceLine(line.index, null) } },
                    )
                }),
            )
        }
        NoteLines.Kind.DAY -> {
            val day = com.platinum20.dashboard.notes.NoteBlocks.day(raw) ?: java.time.LocalDate.now()
            val rows by androidx.compose.runtime.produceState<List<com.platinum20.dashboard.today.DayAgenda.Item>?>(null, day, notesData) {
                this.value = dayAgenda(context, day, notesData)
            }
            var pickDay by remember { mutableStateOf(false) }
            if (pickDay) DatePickDialog(day, onDismiss = { pickDay = false }) { d ->
                pickDay = false
                replaceLine(line.index, com.platinum20.dashboard.notes.NoteBlocks.dayLine(d))
            }
            NoteDayBlock(
                head = com.platinum20.dashboard.notes.NoteBlocks.dayHead(day, java.time.LocalDate.now()),
                rows = rows, modifier = place,
                onOpen = { item -> haptic(Haptic.TICK); openAgendaItem(inApp, item) },
                onLongPress = if (readOnly) null else ({
                    haptic(Haptic.LONG_PRESS)
                    // Giro 4, proposta 2: nome e giorno in cima, Apri primo (l'Agenda su quel giorno), Togli ultimo.
                    ActionBubble.show(
                        BubbleHead("Agenda del giorno", com.platinum20.dashboard.notes.NoteBlocks.dayHead(day, java.time.LocalDate.now()).removePrefix("Agenda di ")), *moves(),
                        act(BubbleGroup.CAMBIA, Icons.Outlined.Event, "Cambia il giorno", "il blocco mostra un altro giorno") { pickDay = true },
                        Slot.open { AgendaStart.day = day; inApp?.openRoute?.invoke(Routes.NOTES) },
                        Slot.remove { undoable("Agenda tolta dalla nota") { replaceLine(line.index, null) } },
                    )
                }),
                onOpenDay = { haptic(Haptic.TICK); AgendaStart.day = day; inApp?.openRoute?.invoke(Routes.NOTES) },
            )
        }
        NoteLines.Kind.APP -> AppBlockOnLine(
            raw = raw, index = line.index, data = notesData, readOnly = readOnly, modifier = place,
            inApp = inApp, replace = { replaceLine(line.index, it) },
            pickDay = { countDialog = line.index },
            remove = { said -> undoable(said) { replaceLine(line.index, null) } },
        )
        NoteLines.Kind.RACCOLTA -> {
            val (tag, filter) = com.platinum20.dashboard.notes.Collections.parseBlock(raw) ?: ("" to null)
            NoteCollectionBlock(
                tag = tag, filter = filter, self = noteId, readOnly = readOnly, modifier = place,
                onFilter = { f -> replaceLine(line.index, com.platinum20.dashboard.notes.Collections.blockLine(tag, f)) },
                onRemove = { undoable("Raccolta tolta dalla nota") { replaceLine(line.index, null) } },
            )
        }
        NoteLines.Kind.AUDIO -> {
            val link = NoteFormat.linkAt(text, text.indexOf('[', line.start).coerceAtLeast(line.start))
            if (link != null) {
                val path = link.first.removePrefix(NoteAudio.SCHEME)
                AudioPill(
                    path = path,
                    label = link.second,
                    modifier = place.height(44.dp),
                    onLongPress = if (readOnly) null else ({
                        haptic(Haptic.LONG_PRESS)
                        ActionBubble.show(
                            BubbleHead("Vocale", link.second), *moves(),
                            Slot.remove {
                                NoteAudio.stopPlaying()
                                undoable("Vocale tolto dalla nota") { replaceLine(line.index, null) }
                            },
                        )
                    }),
                )
            }
        }
        NoteLines.Kind.DIVIDER -> {
            // La linea (2026-12-09): una riga sottile, alta quanto basta per toccarla.
            Box(
                place
                    .height(28.dp)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = !readOnly,
                        onLongClick = {
                            haptic(Haptic.LONG_PRESS)
                            ActionBubble.show(BubbleHead("Linea"), *moves(), Slot.remove { undoable("Linea tolta dalla nota") { replaceLine(line.index, null) } })
                        },
                        onClick = {},
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
            }
        }
        NoteLines.Kind.TABLE -> {
            val block = NoteTable.blockAt(text, line.index) ?: (line.index..line.index)
            val grid = NoteTable.grid(text, block)
            val active = activeTable == block.first
            val cellMeasurer = rememberTextMeasurer()
            val cellStyle = MaterialTheme.typography.bodyMedium
            var tableW by remember { mutableStateOf(0) }
            val plusW = if (active && !readOnly) with(density) { 28.dp.toPx() } else 0f
            val cellPad = with(density) { 20.dp.toPx() }
            // Le caselle non vanno a capo (Antonio 2026-12-15): ogni riga è alta una riga di testo, ogni colonna larga quanto
            // il suo testo più lungo; se la tabella è più larga della pagina scorre di lato.
            val types0 = NoteTable.types(grid)
            val rowH = with(density) {
                (cellMeasurer.measure("Ag", cellStyle.copy(fontWeight = FontWeight.SemiBold)).size.height + 16.dp.toPx()).toDp()
            }.coerceAtLeast(40.dp)
            val heights = grid.indices.map { rowH }
            val labelStyle = MaterialTheme.typography.labelMedium
            val hasFoot = NoteTable.hasFooter(grid)
            val natural = grid.firstOrNull().orEmpty().indices.map { c ->
                val type = types0.getOrElse(c) { NoteTable.ColType.TEXT }
                grid.indices.maxOf { r ->
                    val cell = grid[r].getOrElse(c) { "" }
                    val shown = when {
                        hasFoot && r == grid.lastIndex -> NoteTable.footerLabel(grid, c).ifEmpty { "+" }
                        r == 0 || type == NoteTable.ColType.TEXT -> NoteFormat.plain(cell)
                        type == NoteTable.ColType.STARS -> "★★★★★"
                        type == NoteTable.ColType.CHECK -> "✓✓"
                        else -> NoteTable.cellDate(cell)?.let { tableDayLabel(it) } ?: NoteFormat.plain(cell).trim().ifEmpty { "Scegli" }
                    }
                    val style = if (hasFoot && r == grid.lastIndex) labelStyle else cellStyle.copy(fontWeight = if (r == 0) FontWeight.Bold else FontWeight.Normal)
                    cellMeasurer.measure(shown.ifEmpty { " " }, style, softWrap = false, maxLines = 1).size.width + cellPad + with(density) { 6.dp.toPx() }
                }.toFloat()
            }
            val widths = with(density) {
                NoteTable.widths(natural, (tableW - plusW).coerceAtLeast(0f), 72.dp.toPx()).map { it.toDp() }
            }
            val total = heights.fold(0.dp) { a, b -> a + b } + if (active && !readOnly) 30.dp else 0.dp
            Box(Modifier.fillMaxWidth().onSizeChanged { tableW = it.width }) {
        fun put(g: List<List<String>>, cell: Pair<Int, Int>? = null) {
            val t = NoteTable.replace(host.value().text, block, g)
            val lines = NoteLines.parse(t)
            val at = if (g.isEmpty()) lines.getOrNull(block.first)?.start ?: t.length else lines[block.first + g.size - 1].end
            host.set(TextFieldValue(t, TextRange(at.coerceIn(0, t.length))))
            if (cell != null) wantCell = Triple(block.first, cell.first, cell.second)
        }
        // Idee Notion, gruppo B (2026-12-08): colonne con un tipo, ordine e riga che conta.
        val types = NoteTable.types(grid)
        val foot = if (NoteTable.hasFooter(grid)) grid.first().indices.map { NoteTable.footerLabel(grid, it) } else null
        fun rowTitle(g: List<List<String>>, r: Int): String {
            val first = g.first().indices.firstOrNull { types.getOrNull(it) == NoteTable.ColType.TEXT }
            val name = first?.let { NoteFormat.plain(g[r].getOrElse(it) { "" }).trim() }.orEmpty()
            val noteTitle = noteId?.let { NotesStore.note(it)?.plainTitle }?.takeIf { it.isNotBlank() }
            return listOfNotNull(name.ifEmpty { null }, noteTitle).joinToString(" · ").ifEmpty { "Data della tabella" }
        }
        fun dropTasks(ids: List<Long>) = ids.forEach(NotesStore::deleteTask)
        fun columnBubble(c: Int) {
            haptic(Haptic.LONG_PRESS)
            val g = NoteTable.grid(host.value().text, block)
            val type = NoteTable.typeOf(g.first().getOrElse(c) { "" })
            val kind = NoteTable.sortKind(g, c)
            val fn = NoteTable.footFn(g, c)
            val name = NoteTable.headerName(g.first().getOrElse(c) { "" }).ifEmpty { "colonna ${('A' + c)}" }
            ActionBubble.show(
                BubbleHead("Colonna", name),
                *listOfNotNull(
                    if (g.size > 2) choice(
                        "Ordina",
                        BubbleChip(kind.up, icon = Icons.Outlined.VerticalAlignTop) { put(NoteTable.sort(NoteTable.grid(host.value().text, block), c, false)) },
                        BubbleChip(kind.down, icon = Icons.Outlined.VerticalAlignBottom) { put(NoteTable.sort(NoteTable.grid(host.value().text, block), c, true)) },
                    ) else null,
                    choice(
                        "Tipo",
                        *NoteTable.ColType.entries.map { t ->
                            BubbleChip(t.label, selected = t == type) {
                                val now = NoteTable.grid(host.value().text, block)
                                if (type == NoteTable.ColType.DATE && t != type) dropTasks(NoteTable.tasksIn(now, NoteTable.bodyRange(now)).filter { id -> NoteTable.bodyRange(now).any { r -> NoteTable.cellTask(now[r].getOrElse(c) { "" }) == id } })
                                var next = NoteTable.retype(now, c, t)
                                if (t == NoteTable.ColType.DATE) {
                                    // Le date già scritte vanno in Agenda, ognuna col nome della sua riga.
                                    NoteTable.bodyRange(next).forEach { r ->
                                        val cell = next[r].getOrElse(c) { "" }
                                        val day = NoteTable.cellDate(cell) ?: return@forEach
                                        val tid = NotesStore.saveDate(NoteTable.cellTask(cell)?.takeIf { NotesStore.task(it) != null }, rowTitle(next, r), day, false) ?: return@forEach
                                        next = NoteTable.setCell(next, r, c, NoteTable.dateCell(day, tid))
                                    }
                                }
                                put(next)
                            }
                        }.toTypedArray(),
                    ),
                    choice(
                        "In fondo",
                        BubbleChip("Niente", selected = fn == null) { put(NoteTable.setFooter(NoteTable.grid(host.value().text, block), c, null)) },
                        *NoteTable.fnsFor(type).map { f ->
                            BubbleChip(f.label, selected = f == fn) { put(NoteTable.setFooter(NoteTable.grid(host.value().text, block), c, f)) }
                        }.toTypedArray(),
                    ),
                    choice(
                        "Aggiungi una colonna",
                        BubbleChip("A sinistra", icon = Icons.Outlined.West) { put(NoteTable.addColumn(NoteTable.grid(host.value().text, block), c), 0 to c) },
                        BubbleChip("A destra", icon = Icons.Outlined.East) { put(NoteTable.addColumn(NoteTable.grid(host.value().text, block), c + 1), 0 to c + 1) },
                    ),
                    if (g.first().size > 1) act(BubbleGroup.CAMBIA, Icons.Outlined.Delete, "Togli la colonna", name) {
                        val before = host.value()
                        val now = NoteTable.grid(host.value().text, block)
                        dropTasks(NoteTable.bodyRange(now).mapNotNull { r -> NoteTable.cellTask(now[r].getOrElse(c) { "" }) })
                        put(NoteTable.dropColumn(now, c))
                        CaptureFeedback.tell(context, "Colonna tolta", Icons.Outlined.Delete, "Annulla") { host.emit(before) }
                    } else null,
                ).toTypedArray(),
            )
        }
        fun footerBubble(c: Int) {
            haptic(Haptic.LONG_PRESS)
            val g = NoteTable.grid(host.value().text, block)
            val type = NoteTable.typeOf(g.first().getOrElse(c) { "" })
            val fn = NoteTable.footFn(g, c)
            ActionBubble.show(
                BubbleHead("In fondo", NoteTable.headerName(g.first().getOrElse(c) { "" }).ifEmpty { "colonna ${('A' + c)}" }),
                choice(
                    "Cosa conta",
                    BubbleChip("Niente", selected = fn == null) { put(NoteTable.setFooter(NoteTable.grid(host.value().text, block), c, null)) },
                    *NoteTable.fnsFor(type).map { f ->
                        BubbleChip(f.label, selected = f == fn) { put(NoteTable.setFooter(NoteTable.grid(host.value().text, block), c, f)) }
                    }.toTypedArray(),
                ),
            )
        }
        fun pickDate(r: Int, c: Int) {
            val cell = grid.getOrNull(r)?.getOrNull(c).orEmpty()
            val day = NoteTable.cellDate(cell)
            if (day == null) { tableDate = Triple(block, r, c); return }
            haptic(Haptic.LONG_PRESS)
            ActionBubble.show(
                BubbleHead("Data", tableDayLabel(day)),
                act(BubbleGroup.CAMBIA, Icons.Outlined.Event, "Cambia il giorno", "anche in Agenda") { tableDate = Triple(block, r, c) },
                act(BubbleGroup.VAI, Icons.Outlined.CalendarMonth, "Vedi in Agenda", "la data sta lì, col nome della riga") {
                    val tid = NoteTable.cellTask(cell)
                    if (tid != null && NotesStore.task(tid) != null) inApp?.openRoute?.invoke(Routes.noteItem(ItemKind.TASK, tid)) else inApp?.openRoute?.invoke(Routes.NOTES)
                },
                Slot.remove {
                    NoteTable.cellTask(cell)?.let(NotesStore::deleteTask)
                    put(NoteTable.setCell(NoteTable.grid(host.value().text, block), r, c, ""))
                },
            )
        }
        // La casella in basso, come Sheets (2026-12-15): un tocco sceglie la casella, si scrive nella casella in basso.
        val sheet = if (readOnly) null else LocalNoteSheet.current
        fun cellFor(r: Int, c: Int): NoteSheet.Cell = NoteSheet.Cell(
            table = block.first, r = r, c = c,
            read = {
                val t = host.value().text
                val b = NoteTable.blockAt(t, block.first)
                if (b == null) "" else NoteTable.grid(t, b).getOrNull(r)?.getOrNull(c).orEmpty()
            },
            write = { v ->
                val t = host.value().text
                val b = NoteTable.blockAt(t, block.first)
                if (b != null) {
                    val next = NoteTable.replace(t, b, NoteTable.setCell(NoteTable.grid(t, b), r, c, v))
                    host.set(TextFieldValue(next, TextRange(NoteLines.parse(next)[b.last].end.coerceIn(0, next.length))))
                }
            },
            next = {
                val t = host.value().text
                val b = NoteTable.blockAt(t, block.first)
                val g = if (b == null) emptyList() else NoteTable.grid(t, b)
                val rows = if (NoteTable.hasFooter(g)) g.size - 1 else g.size
                if (b != null && r + 1 < rows) {
                    sheet?.pickCell(cellFor(r + 1, c))
                } else if (b != null) {
                    // Invio nell'ultima riga: si esce dalla tabella, nella riga sotto.
                    val end = NoteLines.parse(t)[b.last].end
                    val nt = if (end >= t.length) t + "\n" else t
                    host.set(TextFieldValue(nt, TextRange(end + 1)))
                    sheet?.pickLine()
                }
                sheet?.write()
            },
        )
        tableDateDone[block.first] = { r, c, day ->
            val g = NoteTable.grid(host.value().text, block)
            val cell = g.getOrNull(r)?.getOrNull(c).orEmpty()
            val tid = NotesStore.saveDate(NoteTable.cellTask(cell)?.takeIf { NotesStore.task(it) != null }, rowTitle(g, r), day, false)
            if (tid != null && NoteTable.cellTask(cell) == null) noteId?.let { nid ->
                NotesStore.note(nid)?.let { n -> NotesStore.setTaskNotes(tid, "[${n.plainTitle.ifEmpty { "Nota" }.replace('[', '(').replace(']', ')')}](${NoteFormat.NOTE_LINK}$nid)") }
            }
            put(NoteTable.setCell(g, r, c, NoteTable.dateCell(day, tid)))
        }
        androidx.compose.runtime.key("t${block.first}") {
            NoteTableBlock(
                types = types,
                footer = foot,
                onToggle = { r, c ->
                    haptic(Haptic.TICK)
                    val g = NoteTable.grid(host.value().text, block)
                    put(NoteTable.setCell(g, r, c, NoteTable.checkCell(!NoteTable.isDone(g[r].getOrElse(c) { "" }))))
                },
                onStars = { r, c, n -> haptic(Haptic.TICK); put(NoteTable.setCell(NoteTable.grid(host.value().text, block), r, c, NoteTable.starsCell(n))) },
                onDate = { r, c -> pickDate(r, c) },
                onFooter = { c -> footerBubble(c) },
                grid = grid,
                heights = heights,
                widths = widths,
                picked = sheet?.cell?.takeIf { it.table == block.first }?.let { it.r to it.c },
                onPick = sheet?.let { s -> { r: Int, c: Int -> haptic(Haptic.TICK); s.pickCell(cellFor(r, c)); s.write() } },
                total = total,
                active = active,
                readOnly = readOnly,
                want = wantCell?.takeIf { it.first == block.first }?.let { it.second to it.third },
                modifier = place,
                onWanted = { wantCell = null },
                onFocus = { focusedNow -> if (focusedNow) activeTable = block.first else if (activeTable == block.first) activeTable = null },
                onCell = { r, c, v -> put(NoteTable.setCell(NoteTable.grid(host.value().text, block), r, c, v)) },
                onNext = { r, c ->
                    if (r + 1 < grid.size) wantCell = Triple(block.first, r + 1, c)
                    else {
                        // Invio nell'ultima riga: si torna a scrivere nella nota, nella riga sotto la tabella.
                        val now = host.value().text
                        val end = NoteLines.parse(now)[block.last].end
                        val t = if (end >= now.length) now + "\n" else now
                        activeTable = null
                        host.set(TextFieldValue(t, TextRange(end + 1)))
                        host.focusText()
                    }
                },
                onAddRow = {
                    // La riga nuova va sopra la riga che conta.
                    val at = NoteTable.bodyRange(grid).last + 1
                    put(NoteTable.addRow(NoteTable.grid(host.value().text, block), at), at to 0)
                },
                onAddColumn = { put(NoteTable.addColumn(NoteTable.grid(host.value().text, block), grid.first().size), 0 to grid.first().size) },
                onLongPress = { r, c ->
                    if (r == 0) { columnBubble(c); return@NoteTableBlock }
                    if (foot != null && r == grid.lastIndex) { footerBubble(c); return@NoteTableBlock }
                    haptic(Haptic.LONG_PRESS)
                    val g = NoteTable.grid(host.value().text, block)
                    fun undoable(next: List<List<String>>, said: String) {
                        val before = host.value()
                        put(next)
                        CaptureFeedback.tell(context, said, Icons.Outlined.Delete, "Annulla") { host.emit(before) }
                    }
                    ActionBubble.show(
                        BubbleHead("Tabella", "riga ${r + 1} · colonna ${('A' + c)}"),
                        *listOfNotNull(
                            choice(
                                "Aggiungi una riga",
                                BubbleChip("Sopra", icon = Icons.Outlined.VerticalAlignTop) { put(NoteTable.addRow(g, r), r to c) },
                                BubbleChip("Sotto", icon = Icons.Outlined.VerticalAlignBottom) { put(NoteTable.addRow(g, r + 1), r + 1 to c) },
                            ),
                            choice(
                                "Aggiungi una colonna",
                                BubbleChip("A sinistra", icon = Icons.Outlined.West) { put(NoteTable.addColumn(g, c), r to c) },
                                BubbleChip("A destra", icon = Icons.Outlined.East) { put(NoteTable.addColumn(g, c + 1), r to c + 1) },
                            ),
                            listOfNotNull(
                                if (g.size > 1) BubbleChip("la riga ${r + 1}") { dropTasks(NoteTable.tasksIn(g, listOf(r))); undoable(NoteTable.dropRow(g, r), "Riga tolta") } else null,
                                if (g.first().size > 1) BubbleChip("la colonna ${('A' + c)}") { undoable(NoteTable.dropColumn(g, c), "Colonna tolta") } else null,
                            ).takeIf { it.isNotEmpty() }?.let { choice("Togli", *it.toTypedArray()) },
                            Slot.remove { dropTasks(NoteTable.tasksIn(g)); undoable(emptyList(), "Tabella tolta dalla nota") },
                        ).toTypedArray(),
                    )
                },
            )
        }
            }
        }
        else -> {}
    }
    tableDate?.let { (blk, r, c) ->
        val cell = runCatching { NoteTable.grid(host.value().text, blk).getOrNull(r)?.getOrNull(c) }.getOrNull().orEmpty()
        DatePickDialog(NoteTable.cellDate(cell) ?: java.time.LocalDate.now(), onDismiss = { tableDate = null }) { d ->
            tableDate = null
            tableDateDone[blk.first]?.invoke(r, c, d)
        }
    }
    buttonDialog?.let { index ->
        val now = host.value().text
        val raw0 = NoteLines.parse(now).getOrNull(index)?.let { now.substring(it.start, it.end) }.orEmpty()
        val b = com.platinum20.dashboard.notes.NoteBlocks.button(raw0)
        if (b == null) buttonDialog = null else NoteButtonDialog(
            start = b,
            onDone = { nb ->
                buttonDialog = null
                replaceLine(index, com.platinum20.dashboard.notes.NoteBlocks.buttonLine(nb))
            },
            onDismiss = { buttonDialog = null },
        )
    }
    countDialog?.let { index ->
        val now = host.value().text
        val raw0 = NoteLines.parse(now).getOrNull(index)?.let { now.substring(it.start, it.end) }.orEmpty()
        val at = com.platinum20.dashboard.notes.AppBlocks.target(raw0)
        val zone = java.time.ZoneId.systemDefault()
        fun put(l: String) {
            countDialog = null
            if (NoteLines.parse(host.value().text).getOrNull(index)?.kind == NoteLines.Kind.APP) replaceLine(index, l)
        }
        DateTimePickDialog(
            initial = (at ?: java.time.LocalDate.now().plusDays(7).atTime(9, 0)).atZone(zone).toInstant().toEpochMilli(),
            onDismiss = { countDialog = null },
            onAllDay = { d -> put(com.platinum20.dashboard.notes.AppBlocks.countLine(d)) },
        ) { ms -> put(com.platinum20.dashboard.notes.AppBlocks.countLine(java.time.Instant.ofEpochMilli(ms).atZone(zone).toLocalDateTime())) }
    }
    openFile?.let { (path, name) -> NoteFileViewer(path, name) { openFile = null } }
    boardDialog?.let { (board, item, start0) ->
        BoardTextDialog(
            title = if (item < 0) "Nuova scheda" else "Cambia la scheda",
            start = start0,
            onDone = { t ->
                boardDialog = null
                val now = host.value().text
                val next = if (item < 0) NoteLines.boardAdd(now, board, t) else NoteLines.setContent(now, item, t)
                host.set(TextFieldValue(next, host.value().selection))
            },
            onDismiss = { boardDialog = null },
        )
    }
    // Un pulsante appena messo dal +: si dice subito cosa scrive; un codice si scrive subito; il giorno del conto.
    LaunchedEffect(RichBar.editBlock, line.index) {
        if (RichBar.editBlock != line.index) return@LaunchedEffect
        RichBar.editBlock = null
        when (line.kind) {
            NoteLines.Kind.BUTTON -> buttonDialog = line.index
            NoteLines.Kind.CODE -> wantCode = line.index
            NoteLines.Kind.APP -> if (com.platinum20.dashboard.notes.AppBlocks.type(raw) == com.platinum20.dashboard.notes.AppBlocks.Type.COUNT) countDialog = line.index
            else -> {}
        }
    }
    // Una tabella o due colonne appena messe: si scrive subito nella prima casella.
    LaunchedEffect(RichBar.openTable, line.index) {
        if (RichBar.openTable != line.index) return@LaunchedEffect
        RichBar.openTable = null
        wantCell = Triple(line.index, 0, 0)
    }
}
