package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.notes.NoteLines
import com.platinum20.dashboard.notes.NotePieces

/**
 * La casella in basso dell'editor delle note, come Google Sheets (Antonio 2026-12-15, «Come Sheets, ogni riga»): un tocco su
 * una riga o su una casella di una tabella la sceglie SENZA aprire la tastiera; la casella in basso mostra solo quella riga
 * o quella casella. Toccando la casella si apre la tastiera e si scrive lì dentro; la nota si aggiorna mentre scrivi e
 * Invio passa alla riga (o alla casella) sotto.
 */
@Stable
class NoteSheet {
    /** Scelta una riga di testo: quella in cui sta il cursore della nota. */
    var line by mutableStateOf(false)

    /** Scelta una casella di una tabella. */
    var cell by mutableStateOf<Cell?>(null)

    /** La casella in basso ha la tastiera. */
    var writing by mutableStateOf(false)

    /** Cresce quando qualcuno chiede di scrivere nella casella (tasto della tastiera, Invio da una casella all'altra). */
    var wantKeyboard by mutableIntStateOf(0)

    val boxFocus = FocusRequester()

    /** Una casella di una tabella: [table] = la prima riga della tabella nel testo, [r] e [c] = riga e colonna. */
    class Cell(
        val table: Int,
        val r: Int,
        val c: Int,
        val read: () -> String,
        val write: (String) -> Unit,
        /** Invio: la casella sotto, o la riga sotto la tabella. */
        val next: () -> Unit,
        /** Il nome da mostrare al posto di «B3» (le colonne: «Sinistra», «Destra»). */
        val label: String? = null,
        /** Invio va a capo dentro la casella (una colonna ha più righe) invece di passare alla casella sotto. */
        val multiline: Boolean = false,
    ) {
        /** «B3»: la colonna in lettere e la riga in numero, come in un foglio. */
        val name: String get() = label ?: "${'A' + c}${r + 1}"
    }

    val picked: Boolean get() = line || cell != null

    /**
     * Casella e barra scese via insieme mentre si scorre in avanti (Antonio 15 dic): mai una senza l'altra. Tornano
     * su scorrendo un po' indietro, fermandosi un attimo o toccando una riga.
     */
    var away by mutableStateOf(false)

    fun pickLine() { cell = null; line = true; away = false }
    fun pickCell(c: Cell) { line = false; cell = c; away = false }
    fun clear() { line = false; cell = null }

    /** Scrivere nella casella: se c'è già la tastiera (si scriveva) resta, la casella prende il fuoco. */
    fun write() { away = false; wantKeyboard++ }

    // Quello che solo la nota a pezzi sa fare ([NoteBody] lo mette qui): il legame di un pezzo con la nota intera e la
    // barra che lavora sulla nota anche senza un campo con il fuoco.
    internal var linkFor: ((() -> NotePieces.Piece) -> PieceLink)? = null
    internal var editPiece: ((NotePieces.Piece, TextFieldValue) -> Unit)? = null
    internal var target: RichBar.Target? = null
}

/** La casella in basso dell'editor delle note in cui si sta lavorando; null altrove (note di eventi, Appunti). */
internal val LocalNoteSheet = compositionLocalOf<NoteSheet?> { null }

/** La riga scelta: dove sta nel testo; il pezzo che la contiene. Pura. */
internal fun sheetLinePiece(text: String, cursor: Int): NotePieces.Piece {
    val l = NoteLines.lineAt(text, cursor.coerceIn(0, text.length))
    return NotePieces.Piece(l.start, l.end, block = false)
}

/**
 * La casella: una riga di testo con i suoi segni (punto, spunta, numero) come nella nota, o il testo di una casella della
 * tabella. Vuota, dice cosa fare.
 */
@Composable
internal fun NoteSheetBox(
    sheet: NoteSheet,
    body: TextFieldValue,
    textStyle: TextStyle,
    slashExtras: List<SlashItem>,
    lineMore: ((text: String, cursor: Int) -> List<BubbleAction>)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    androidx.compose.runtime.LaunchedEffect(sheet.wantKeyboard) {
        if (sheet.wantKeyboard == 0) return@LaunchedEffect
        // La casella giusta può nascere al disegno dopo (riga nuova, casella sotto): si riprova qualche fotogramma.
        repeat(4) {
            androidx.compose.runtime.withFrameNanos { }
            if (runCatching { sheet.boxFocus.requestFocus() }.isSuccess) { keyboard?.show(); return@LaunchedEffect }
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainerHigh.copy(alpha = 0.97f))
            .border(if (sheet.writing) androidx.compose.foundation.BorderStroke(1.5.dp, colors.primary) else glassRim(), shape)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("noteSheetBox"),
    ) {
        val cell = sheet.cell
        if (cell != null) {
            Text(cell.name, style = MaterialTheme.typography.labelMedium, color = colors.primary)
            Spacer(Modifier.width(12.dp))
            key(cell.table, cell.r, cell.c) {
                var local by remember { mutableStateOf(cell.read().let { TextFieldValue(it, TextRange(it.length)) }) }
                val now by rememberUpdatedState(cell)
                BasicTextField(
                    value = local,
                    onValueChange = { v ->
                        // Una casella è una riga sola: Invio passa alla casella sotto, come in un foglio.
                        if ('\n' in v.text && !now.multiline) { now.next(); return@BasicTextField }
                        local = v
                        if (v.text != now.read()) now.write(v.text)
                    },
                    textStyle = textStyle.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    visualTransformation = InlineMarks(colors.primary, noteMarker()),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = if (cell.multiline) ImeAction.Default else ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { now.next() }),
                    decorationBox = { field ->
                        Box {
                            if (local.text.isEmpty()) Text(if (sheet.writing) "Scrivi nella casella" else "Tocca qui per scrivere", style = textStyle, color = colors.onSurfaceVariant.copy(alpha = 0.6f))
                            field()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(max = 140.dp)
                        .focusRequester(sheet.boxFocus)
                        .onFocusChanged { sheet.writing = it.isFocused },
                )
            }
        } else SheetLine(sheet, body, textStyle, slashExtras, lineMore)
    }
}

/** La casella con una riga di testo: lo stesso campo delle note, legato alla nota intera. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.SheetLine(
    sheet: NoteSheet,
    body: TextFieldValue,
    textStyle: TextStyle,
    slashExtras: List<SlashItem>,
    lineMore: ((text: String, cursor: Int) -> List<BubbleAction>)?,
) {
        val piece = sheetLinePiece(body.text, body.selection.end)
        val pieceNow by rememberUpdatedState(piece)
        val makeLink = sheet.linkFor
        val localText = NotePieces.textOf(body.text, piece)
        val sel = body.selection
        val ls = NotePieces.toLocal(piece, sel.start)
        val le = NotePieces.toLocal(piece, sel.end)
        val localSel = if (ls != null && le != null) TextRange(ls, le) else TextRange(localText.length)
        val comp = body.composition?.let { c -> val a = NotePieces.toLocal(piece, c.start); val b = NotePieces.toLocal(piece, c.end); if (a != null && b != null) TextRange(a, b) else null }
        if (makeLink != null) Box(Modifier.weight(1f).heightIn(max = 160.dp).verticalScroll(rememberScrollState())) {
            RichNoteField(
                value = TextFieldValue(localText, localSel, comp),
                onValueChange = { lv -> sheet.editPiece?.invoke(pieceNow, lv) },
                textStyle = textStyle,
                placeholder = if (sheet.writing) "Scrivi qui" else "Tocca qui per scrivere",
                focusRequester = sheet.boxFocus,
                // Si scrive nella casella senza aver scelto una riga: vale la riga del cursore.
                onFocusChange = { sheet.writing = it; if (it && !sheet.picked) sheet.pickLine() },
                firstAir = false,
                lineMore = lineMore,
                slashExtras = slashExtras,
                piece = makeLink { pieceNow },
                // Una riga alla volta (Antonio 2026-12-15): arrivati in fondo alla casella, si continua sulla riga sotto.
                onWrap = { at ->
                    val link = makeLink { pieceNow }
                    val now = link.globalValue()
                    NoteLines.wrapAt(now.text, pieceNow.start + at, now.selection.end)?.let { e ->
                        link.globalSet(TextFieldValue(e.text, TextRange(e.start)))
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("noteSheetLine"),
            )
        }
    }

/**
 * Scorrere la nota col dito (Antonio 15 dic, regole approvate): in avanti chiude la tastiera e fa scendere via
 * casella e barra insieme ([NoteSheet.away]); un po' indietro, o fermandosi un attimo, tornano su. Conta solo un dito
 * che si è mosso davvero; lo scorrimento che la pagina fa da sola per portare la riga in vista non tocca niente.
 * Va messo prima di `verticalScroll`, così riceve lo scorrimento della pagina.
 */
@androidx.compose.runtime.Composable
internal fun Modifier.hideSheetOnDrag(sheet: NoteSheet, hide: () -> Unit): Modifier {
    val onHide by androidx.compose.runtime.rememberUpdatedState(hide)
    val state = androidx.compose.runtime.remember { booleanArrayOf(false) }
    // Quanto si è risaliti (px) e quando si è scorso l'ultima volta: per farle tornare.
    val back = androidx.compose.runtime.remember { floatArrayOf(0f) }
    var lastScroll by androidx.compose.runtime.remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val returnPx = with(density) { SHEET_RETURN.toPx() }
    androidx.compose.runtime.LaunchedEffect(lastScroll) {
        if (lastScroll == 0L) return@LaunchedEffect
        kotlinx.coroutines.delay(SHEET_REST_MS)
        sheet.away = false
    }
    val connection = androidx.compose.runtime.remember(sheet) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                if (state[0] && source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput && kotlin.math.abs(available.y) > 0.5f) {
                    lastScroll = System.nanoTime()
                    if (available.y < 0f) {
                        // In avanti: si legge a tutto schermo.
                        back[0] = 0f
                        if (!sheet.away) {
                            sheet.away = true
                            if (sheet.writing) onHide()
                        }
                    } else {
                        back[0] += available.y
                        if (back[0] > returnPx) sheet.away = false
                    }
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    return this
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                state[0] = false
                try {
                    while (true) {
                        val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed) break
                        if (!state[0] && (c.position - down.position).getDistance() > viewConfiguration.touchSlop) state[0] = true
                    }
                } finally {
                    state[0] = false
                }
            }
        }
        .nestedScroll(connection)
}

/** Quanto risalire perché casella e barra tornino su. */
private val SHEET_RETURN = 48.dp

/** Fermi così a lungo dopo lo scorrimento, casella e barra tornano su. */
private const val SHEET_REST_MS = 1000L
