package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * La tabella dentro la nota, come su Notion (1.590): niente finestra a parte, si scrive nelle caselle. La prima riga è in
 * grassetto. Mentre si scrive nella tabella ([active]) compaiono il + a destra (colonna nuova) e quello sotto (riga
 * nuova); tieni premuta una casella = le scelte della sua riga e colonna. [heights] = l'altezza di ogni riga, presa
 * dalle righe di testo nascoste sotto; [total] = tutto lo spazio, compreso quello del + sotto.
 */
@Composable
internal fun NoteTableBlock(
    grid: List<List<String>>,
    heights: List<Dp>,
    /** La larghezza di ogni colonna ([com.platinum20.dashboard.notes.NoteTable.widths]): le caselle non vanno a capo. */
    widths: List<Dp>?,
    total: Dp,
    active: Boolean,
    readOnly: Boolean,
    want: Pair<Int, Int>?,
    modifier: Modifier,
    onWanted: () -> Unit,
    onFocus: (Boolean) -> Unit,
    onCell: (Int, Int, String) -> Unit,
    onNext: (Int, Int) -> Unit,
    onAddRow: () -> Unit,
    onAddColumn: () -> Unit,
    onLongPress: (Int, Int) -> Unit,
    /** Idee Notion, gruppo B: il tipo di ogni colonna, la riga che conta (l'ultima) e i tocchi sulle caselle con un tipo. */
    types: List<com.platinum20.dashboard.notes.NoteTable.ColType> = emptyList(),
    footer: List<String>? = null,
    onToggle: (Int, Int) -> Unit = { _, _ -> },
    onStars: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onDate: (Int, Int) -> Unit = { _, _ -> },
    onFooter: (Int) -> Unit = {},
    /** La casella scelta per la casella in basso (come Sheets, 2026-12-15): bordo blu, la tastiera non si apre. */
    picked: Pair<Int, Int>? = null,
    /** Il tocco su una casella di testo: la sceglie invece di aprire la tastiera. Null = si scrive dentro, come prima. */
    onPick: ((Int, Int) -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val tableH = heights.fold(0.dp) { a, b -> a + b }
    val line = colors.outlineVariant.copy(alpha = 0.6f)
    // Senza larghezze (le note di eventi e promemoria): colonne uguali, larghe quanto la pagina.
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
    val widths = widths ?: grid.firstOrNull().orEmpty().let { cols -> List(cols.size) { (maxWidth - (if (active && !readOnly) 28.dp else 0.dp)) / cols.size.coerceAtLeast(1) } }
    val tableW = widths.fold(0.dp) { a, b -> a + b }
    // Più larga della pagina: si scorre di lato (2026-12-15), il + della colonna nuova sta in fondo a destra.
    val side = androidx.compose.foundation.rememberScrollState()
    Box(Modifier.fillMaxWidth().height(total)) {
        Row(Modifier.fillMaxWidth().height(tableH).sideFade(side).horizontalScroll(side), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(
                Modifier
                    .width(tableW)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
                    .background(colors.glassCard)
                    .border(glassRim(), RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE)),
            ) {
                grid.forEachIndexed { r, row ->
                    Row(
                        Modifier
                            .width(tableW)
                            .height(heights.getOrElse(r) { heights.last() })
                            // Sotto l'intestazione un filo più marcato (idea 39): la prima riga si legge come i nomi delle colonne.
                            .drawBehind { if (r > 0) drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), (if (r == 1) 2.dp else 1.dp).toPx()) },
                    ) {
                        val isFoot = footer != null && r == grid.lastIndex
                        row.forEachIndexed { c, cell ->
                            val type = types.getOrElse(c) { com.platinum20.dashboard.notes.NoteTable.ColType.TEXT }
                            val w = widths.getOrElse(c) { 72.dp }
                            when {
                                isFoot -> FooterCell(w, footer!!.getOrElse(c) { "" }, c > 0, line, readOnly) { onFooter(c) }
                                r > 0 && type != com.platinum20.dashboard.notes.NoteTable.ColType.TEXT -> TypedCell(
                                    w, cell, type, r, c, readOnly, want, line, onWanted, onToggle, onStars, onDate, onLongPress,
                                )
                                else -> TableCell(
                                    w = w, text = cell, r = r, c = c, readOnly = readOnly, want = want, line = line, picked = picked == (r to c),
                                    onWanted = onWanted, onFocus = onFocus, onCell = onCell, onNext = onNext, onLongPress = onLongPress, onPick = onPick,
                                )
                            }
                        }
                    }
                }
            }
            if (active && !readOnly) PlusStrip(Modifier.width(22.dp).fillMaxHeight(), "Aggiungi una colonna", onAddColumn)
        }
        if (active && !readOnly) {
            PlusStrip(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(end = 28.dp, bottom = 3.dp)
                    .fillMaxWidth()
                    .height((total - tableH - 8.dp).coerceIn(14.dp, 24.dp)),
                "Aggiungi una riga",
                onAddRow,
            )
        }
    }
    }
}

/** Una casella: si scrive dentro; da chiusa un tocco la apre, tieni premuto = le scelte. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TableCell(
    w: Dp,
    text: String,
    r: Int,
    c: Int,
    readOnly: Boolean,
    want: Pair<Int, Int>?,
    line: androidx.compose.ui.graphics.Color,
    onWanted: () -> Unit,
    onFocus: (Boolean) -> Unit,
    onCell: (Int, Int, String) -> Unit,
    onNext: (Int, Int) -> Unit,
    onLongPress: (Int, Int) -> Unit,
    picked: Boolean = false,
    onPick: ((Int, Int) -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val focus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    // Il testo della casella si tiene qui mentre si scrive: nella riga "| a | b |" gli spazi in fondo spariscono, e
    // senza questo non si potrebbe scrivere lo spazio fra due parole.
    var local by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    if (local.text.trim() != text) local = TextFieldValue(text, TextRange(text.length))
    LaunchedEffect(want) {
        if (want == (r to c)) {
            if (onPick != null) onPick(r, c) else runCatching { focus.requestFocus() }
            onWanted()
        }
    }
    var cellLayout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    val style = MaterialTheme.typography.bodyMedium.copy(
        color = colors.onSurface,
        fontWeight = if (r == 0) FontWeight.Bold else FontWeight.Normal,
    )
    Box(
        Modifier
            .width(w)
            .fillMaxHeight()
            .drawBehind { if (c > 0) drawLine(line, Offset(0f, 0f), Offset(0f, size.height), 1.dp.toPx()) }
            .then(if (focused || picked) Modifier.border(2.dp, colors.primary, RoundedCornerShape(6.dp)) else Modifier),
    ) {
        BasicTextField(
            value = local,
            onValueChange = { v ->
                // La casella va a capo da sola (2026-11-26) ma resta una riga: Invio passa alla casella dopo.
                if ('\n' in v.text) {
                    onNext(r, c)
                    return@BasicTextField
                }
                local = v
                if (v.text != text) onCell(r, c, v.text)
            },
            readOnly = readOnly || onPick != null,
            singleLine = true,
            visualTransformation = InlineMarks(colors.primary, noteMarker()),
            textStyle = style,
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { onNext(r, c) }),
            onTextLayout = { cellLayout = it },
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focus)
                .onFocusChanged {
                    if (it.isFocused != focused) {
                        focused = it.isFocused
                        onFocus(it.isFocused)
                    }
                },
            decorationBox = { field ->
                Box(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.CenterStart) {
                    Box(Modifier.textBands { cellLayout }) { field() }
                }
            },
        )
        if (!focused) {
            Box(
                Modifier
                    .matchParentSize()
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { if (!readOnly) { if (onPick != null) onPick(r, c) else runCatching { focus.requestFocus() } } },
                        onLongClick = if (readOnly) null else ({ onLongPress(r, c) }),
                    ),
            )
        }
    }
}

/** La striscia sottile con il + accanto alla tabella. */
@Composable
private fun PlusStrip(modifier: Modifier, label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .clip(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
            .background(colors.glassCard)
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Add, contentDescription = label, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
    }
}

/** La riga che conta (idea 5): «5 righe», «media 8»; un tocco sceglie cosa contare in quella colonna. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FooterCell(w: Dp, label: String, divider: Boolean, line: androidx.compose.ui.graphics.Color, readOnly: Boolean, onTap: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .width(w)
            .fillMaxHeight()
            .drawBehind { if (divider) drawLine(line, Offset(0f, 0f), Offset(0f, size.height), 1.dp.toPx()) }
            .clickable(enabled = !readOnly, onClick = onTap)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        androidx.compose.material3.Text(
            label.ifEmpty { if (readOnly) "" else "+" },
            style = MaterialTheme.typography.labelMedium,
            color = if (label.isEmpty()) colors.onSurfaceVariant.copy(alpha = 0.5f) else colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/**
 * Una casella di una colonna con un tipo (idea 13): la spunta si tocca, le stelle si toccano (la stessa toglie), la data
 * apre il giorno e va in Agenda. Tieni premuto = le scelte della riga, come le altre caselle.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TypedCell(
    w: Dp,
    text: String,
    type: com.platinum20.dashboard.notes.NoteTable.ColType,
    r: Int,
    c: Int,
    readOnly: Boolean,
    want: Pair<Int, Int>?,
    line: androidx.compose.ui.graphics.Color,
    onWanted: () -> Unit,
    onToggle: (Int, Int) -> Unit,
    onStars: (Int, Int, Int) -> Unit,
    onDate: (Int, Int) -> Unit,
    onLongPress: (Int, Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    // Invio dalla casella prima arriva qui: niente da scrivere, si passa oltre.
    LaunchedEffect(want) { if (want == (r to c)) onWanted() }
    Box(
        Modifier
            .width(w)
            .fillMaxHeight()
            .drawBehind { if (c > 0) drawLine(line, Offset(0f, 0f), Offset(0f, size.height), 1.dp.toPx()) }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !readOnly,
                onClick = {
                    when (type) {
                        com.platinum20.dashboard.notes.NoteTable.ColType.CHECK -> onToggle(r, c)
                        com.platinum20.dashboard.notes.NoteTable.ColType.DATE -> onDate(r, c)
                        else -> {}
                    }
                },
                onLongClick = { onLongPress(r, c) },
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        when (type) {
            com.platinum20.dashboard.notes.NoteTable.ColType.CHECK -> CanvasCheck(com.platinum20.dashboard.notes.NoteTable.isDone(text), size = 18.dp, description = "Spunta", onToggle = if (readOnly) null else ({ onToggle(r, c) }))
            com.platinum20.dashboard.notes.NoteTable.ColType.STARS -> Row {
                val n = com.platinum20.dashboard.notes.NoteTable.stars(text)
                (1..5).forEach { i ->
                    androidx.compose.material3.Text(
                        "★",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (i <= n) colors.primary else colors.outlineVariant,
                        modifier = Modifier
                            .clickable(enabled = !readOnly, interactionSource = remember { MutableInteractionSource() }, indication = null) { onStars(r, c, if (i == n) 0 else i) }
                            .padding(horizontal = 1.dp),
                    )
                }
            }
            com.platinum20.dashboard.notes.NoteTable.ColType.DATE -> {
                val day = com.platinum20.dashboard.notes.NoteTable.cellDate(text)
                val plain = com.platinum20.dashboard.notes.NoteFormat.plain(text).trim()
                androidx.compose.material3.Text(
                    when {
                        day != null -> tableDayLabel(day)
                        plain.isNotEmpty() -> plain
                        else -> if (readOnly) "" else "Scegli"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (day != null) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.6f),
                    maxLines = 1,
                )
            }
            com.platinum20.dashboard.notes.NoteTable.ColType.TEXT -> {}
        }
    }
}

/** "15 gen", con l'anno se non è quest'anno. */
internal fun tableDayLabel(day: java.time.LocalDate, today: java.time.LocalDate = java.time.LocalDate.now()): String =
    day.format(java.time.format.DateTimeFormatter.ofPattern(if (day.year == today.year) "d MMM" else "d MMM yyyy", java.util.Locale.ITALIAN))

/**
 * Una tabella più larga della pagina sfuma sul bordo dove continua (Antonio 2026-12-15): a destra finché c'è altro da
 * vedere, a sinistra quando l'hai già scorsa.
 */
internal fun Modifier.sideFade(state: androidx.compose.foundation.ScrollState, width: Dp = 36.dp): Modifier = this
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val w = width.toPx().coerceAtMost(size.width / 3f)
        if (state.canScrollForward) drawRect(
            androidx.compose.ui.graphics.Brush.horizontalGradient(
                listOf(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.Transparent),
                startX = size.width - w, endX = size.width,
            ),
            topLeft = androidx.compose.ui.geometry.Offset(size.width - w, 0f),
            size = androidx.compose.ui.geometry.Size(w, size.height),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
        )
        if (state.canScrollBackward) drawRect(
            androidx.compose.ui.graphics.Brush.horizontalGradient(
                listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Black),
                startX = 0f, endX = w,
            ),
            size = androidx.compose.ui.geometry.Size(w, size.height),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
        )
    }
