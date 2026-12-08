package com.platinum20.dashboard.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.platinum20.dashboard.notes.NoteBlocks
import com.platinum20.dashboard.notes.NoteFiles
import com.platinum20.dashboard.notes.NoteLines
import java.io.File

/**
 * Idee Notion, gruppo B (Antonio 2026-12-08, /mnt/project-files/idee-notion/): il pulsante che scrive righe pronte, il
 * blocco codice con Copia, un file dentro la nota e l'Agenda di un giorno. Stanno sopra la loro riga nascosta come gli
 * altri pezzi ([NoteBlocksUi.kt]); l'altezza la misura RichNote.
 */

/** Il pulsante (idea 4): un tasto col bordo blu, «+ Allenamento di oggi». Tocco = scrive; tieni premuto = le scelte. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NoteButtonBlock(label: String, readOnly: Boolean, modifier: Modifier, onPress: () -> Unit, onLongPress: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.padding(vertical = 4.dp)) {
        Row(
            Modifier
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(50))
                .border(1.5.dp, colors.primary.copy(alpha = 0.8f), RoundedCornerShape(50))
                .combinedClickable(enabled = !readOnly, onClick = onPress, onLongClick = onLongPress)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            Text(label.ifBlank { "Pulsante" }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = colors.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Cosa scrive il pulsante: il nome e le righe (una per riga). Come e dove li decide il fumetto del pulsante. */
@Composable
internal fun NoteButtonDialog(start: NoteBlocks.Button, onDone: (NoteBlocks.Button) -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(TextFieldValue(start.label, TextRange(start.label.length))) }
    val startLines = NoteBlocks.plainLines(start).joinToString("\n")
    var lines by remember { mutableStateOf(TextFieldValue(startLines, TextRange(startLines.length))) }
    var kind by remember { mutableStateOf(NoteBlocks.linesKind(start)) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val style = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface)
    @Composable
    fun field(value: TextFieldValue, hint: String, single: Boolean, mod: Modifier, onChange: (TextFieldValue) -> Unit) = BasicTextField(
        value = value,
        onValueChange = { v -> onChange(if (single) v.copy(text = v.text.replace('\n', ' ')) else v) },
        textStyle = style,
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = mod.fillMaxWidth(),
        decorationBox = { f ->
            Box(Modifier.fillMaxWidth().border(glassRim(), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
                if (value.text.isEmpty()) Text(hint, style = style, color = colors.onSurfaceVariant.copy(alpha = 0.6f))
                f()
            }
        },
    )
    CanvasDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pulsante") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                field(name, "Il nome sul tasto", true, Modifier.focusRequester(focus)) { name = it }
                field(lines, "Le righe che scrive, una per riga", false, Modifier.heightIn(min = 96.dp)) { lines = it }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(NoteLines.Kind.CHECK to "Spunte", NoteLines.Kind.BULLET to "Punti", NoteLines.Kind.TEXT to "Testo").forEach { (k, label) ->
                        CanvasChip(selected = kind == k, onClick = { kind = k }, label = label)
                    }
                }
            }
        },
        confirmButton = {
            ConfirmButton(onClick = {
                onDone(start.copy(label = name.text.trim().ifEmpty { "Pulsante" }, lines = NoteBlocks.withKind(lines.text.split('\n'), kind)))
            }) { Text("Fatto") }
        },
        dismissButton = { DismissButton(onClick = onDismiss) { Text("Annulla") } },
    )
}

/**
 * Il blocco codice (idea 8): lettere tutte larghe uguali, niente correttore né maiuscole, tasto Copia. Un tocco su una
 * riga copia solo quella; per scriverci, «Cambia» nel suo fumetto (o appena messo dal +).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NoteCodeBlock(
    code: String,
    editing: Boolean,
    readOnly: Boolean,
    modifier: Modifier,
    onEditing: (Boolean) -> Unit,
    onChange: (String) -> Unit,
    onCopy: (String, Boolean) -> Unit,
    onLongPress: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val mono = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = colors.onSurface)
    Column(
        modifier
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.onSurface.copy(alpha = 0.07f))
            .border(glassRim(), RoundedCornerShape(12.dp)),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Codice", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onCopy(code, true) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = colors.primary, modifier = Modifier.size(15.dp))
                Text("Copia", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = colors.primary)
            }
        }
        if (editing && !readOnly) {
            val focus = remember { FocusRequester() }
            var local by remember { mutableStateOf(TextFieldValue(code, TextRange(code.length))) }
            var had by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
            BasicTextField(
                value = local,
                onValueChange = { v -> local = v; if (v.text != code) onChange(v.text) },
                textStyle = mono,
                cursorBrush = SolidColor(colors.primary),
                // Il correttore e le maiuscole non toccano il codice.
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = KeyboardType.Ascii),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 32.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                    .focusRequester(focus)
                    .onFocusChanged { if (it.isFocused) had = true else if (had) onEditing(false) },
            )
        } else {
            val rows = code.split('\n')
            Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 8.dp)) {
                rows.forEach { row ->
                    Text(
                        row.ifEmpty { " " },
                        style = mono,
                        softWrap = false,
                        modifier = Modifier
                            .combinedClickable(
                                onClick = { if (row.isNotBlank()) onCopy(row, false) else if (!readOnly) onEditing(true) },
                                onLongClick = onLongPress,
                            )
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                    )
                }
                if (code.isEmpty() && !readOnly) Text(
                    "Tocca per scrivere il codice",
                    style = mono.copy(color = colors.onSurfaceVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.clickable { onEditing(true) }.padding(horizontal = 12.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/** Un file dentro la nota (idea 9): il tipo in un riquadro, il nome, pagine e peso. Tocco = si apre in Canvas. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NoteFileCard(name: String, path: String, modifier: Modifier, onOpen: () -> Unit, onLongPress: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    val pages by produceState<Int?>(null, path) { value = if (NoteBlocks.isPdf(name)) NoteFiles.pageCount(path) else null }
    val bytes = remember(path) { runCatching { File(path).length() }.getOrDefault(0L) }
    val missing = remember(path) { !File(path).exists() }
    Row(
        modifier
            .padding(vertical = 4.dp)
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.glassCard)
            .border(glassRim(), RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onOpen, onLongClick = onLongPress)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(width = 40.dp, height = 44.dp).clip(RoundedCornerShape(8.dp)).background(colors.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(NoteBlocks.ext(name), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.primary, maxLines = 1)
        }
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                if (missing) "Il file non c'è più" else NoteBlocks.fileDetail(pages, bytes),
                style = MaterialTheme.typography.labelMedium,
                color = if (missing) Urgent.current else colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** Il file aperto dentro Canvas: il PDF pagina per pagina, un testo o una foto; gli altri si mandano a un'app. */
@Composable
internal fun NoteFileViewer(path: String, name: String, onClose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BackHandler(onBack = onClose)
        Column(Modifier.fillMaxSize().background(colors.background).windowInsetsPadding(WindowInsets.statusBars)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClose).padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                    Text("Nota", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                }
                Text(
                    name, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 12.dp, end = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
            when {
                NoteBlocks.isPdf(name) -> {
                    val count by produceState<Int?>(null, path) { value = NoteFiles.pageCount(path) ?: 0 }
                    val widthPx = with(LocalDensity.current) { (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp - 24.dp).roundToPx() }
                    LazyColumn(
                        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                    ) {
                        items((count ?: 0)) { i ->
                            val bmp by produceState<android.graphics.Bitmap?>(null, path, i) { value = NoteFiles.page(path, i, widthPx) }
                            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(androidx.compose.ui.graphics.Color.White)) {
                                bmp?.let { Image(it.asImageBitmap(), contentDescription = "Pagina ${i + 1}", contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth()) }
                                    ?: Box(Modifier.fillMaxWidth().aspectRatio(0.707f))
                            }
                        }
                        if (count == 0) item { Text("Questo PDF non si apre", color = colors.onSurfaceVariant) }
                    }
                }
                NoteBlocks.isImage(name) -> AsyncImage(model = File(path), contentDescription = name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(12.dp))
                NoteBlocks.isText(name) -> {
                    val text by produceState("", path) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { File(path).readText().take(200_000) }.getOrDefault("") } }
                    Text(
                        text,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = colors.onSurface,
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    )
                }
                else -> Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(40.dp))
                    Text("Canvas non sa aprire questo tipo di file", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    CanvasButton("Manda a…", { NoteFiles.share(context, path, name) })
                }
            }
        }
    }
}

/**
 * L'Agenda di un giorno dentro la nota (idea 20): le cose di quel giorno con l'ora, come nell'Agenda. Un tocco apre la
 * cosa; tieni premuto = cambia il giorno o togli il blocco.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NoteDayBlock(
    head: String,
    rows: List<com.platinum20.dashboard.widget.AgendaRow.Item>?,
    modifier: Modifier,
    onOpen: (com.platinum20.dashboard.widget.AgendaRow.Item) -> Unit,
    onLongPress: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.glassCard)
            .border(glassRim(), RoundedCornerShape(12.dp))
            .combinedClickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}, onLongClick = onLongPress)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(head.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = colors.primary, maxLines = 1)
        when {
            rows == null -> Text("…", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            rows.isEmpty() -> Text("Niente in Agenda quel giorno", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            else -> rows.forEach { item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .combinedClickable(onClick = { onOpen(item) }, onLongClick = onLongPress)
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        item.time ?: "—",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        modifier = Modifier.padding(end = 12.dp).size(width = 52.dp, height = 22.dp),
                        maxLines = 1,
                    )
                    Text(
                        item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (item.done) colors.onSurfaceVariant else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
