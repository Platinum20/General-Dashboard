package com.platinum20.dashboard.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.ime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material.icons.outlined.Check
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.outlined.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.FormatColorText
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.KeyboardHide
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.StrikethroughS
import androidx.compose.material.icons.outlined.TextFormat
import androidx.compose.material.icons.outlined.Title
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platinum20.dashboard.notes.NoteFormat
import com.platinum20.dashboard.notes.NoteLines

/**
 * La barra unica dell'editor delle note (Antonio 2026-12-15, dalle schermate di Notion): un solo pezzo di vetro in basso,
 * con dentro la casella della riga scelta, la fila dei tasti e, al posto della tastiera, i pannelli di + e Trasforma (⋯ della nota sta in alto).
 * Fila: Annulla · Ripeti · Dentro · Fuori · Aa · Trasforma · + | a destra, sempre ferma, la tastiera (Antonio 2026-12-15).
 * Aa cambia la fila (grassetto, corsivo, barrato, sottolineato, colore del testo, sfondo) e a sinistra resta ferma la freccia.
 */
internal enum class BarPanel(val title: String) { ADD("Aggiungi"), TRASFORMA("Trasforma in") }

/** Un tasto della barra o una voce di un pannello. Rosso solo per Elimina. */
internal class BarKey(
    val icon: ImageVector,
    val label: String,
    val on: Boolean = false,
    val enabled: Boolean = true,
    val danger: Boolean = false,
    /** Nelle righe di un pannello: la riga di spiegazione sotto il nome. */
    val sub: String = "",
    /** Al posto dell'icona, una lettera («t» Testo, «T» Titolo). */
    val glyph: String? = null,
    val onClick: () -> Unit = {},
)

/**
 * Quello che la barra chiede al posto di un pop-up (Antonio 2026-12-15: «deve essere la casella che si trasforma»): la
 * bolla si alza e lo mostra dentro di sé, sopra la fila dei tasti. [Colors] = gli 11 pallini (testo o sfondo),
 * [Words] = una riga da scrivere (Link, Sito) col tasto per confermare.
 */
internal sealed interface BarAsk {
    data class Colors(val text: Boolean) : BarAsk
    class Words(val title: String, val hint: String, val onDone: (String) -> Unit) : BarAsk
}

/** La domanda della barra di adesso: la apre anche l'editor (Sito dal +). */
internal object NoteBarAsk {
    var now by androidx.compose.runtime.mutableStateOf<BarAsk?>(null)
}

/** Come si disegnano le voci di un gruppo: tasti quadrati, righe con la spiegazione, pillole in una fila che scorre. */
internal enum class PanelLook { TILES, ROWS, PILLS }

/**
 * Un gruppo di un pannello (come le bolle delle opzioni, 2026-12-15): il titoletto (vuoto = niente) e le sue voci.
 * [split] = quante voci nella prima fila di tasti; senza, al massimo 4 per fila.
 */
internal class PanelSection(val title: String, val keys: List<BarKey>, val look: PanelLook = PanelLook.TILES, val split: Int? = null, val rows: List<Int>? = null)

/** Le file di tasti con quante voci per fila ([sizes]); quelle che avanzano vanno a quattro. Pura. */
internal fun <T> tileRowsBy(items: List<T>, sizes: List<Int>): List<List<T>> {
    val out = mutableListOf<List<T>>()
    var i = 0
    sizes.forEach { n -> if (i < items.size && n > 0) { out += items.subList(i, minOf(items.size, i + n)); i += n } }
    if (i < items.size) out += items.drop(i).chunked(4)
    return out
}

/** Le file di tasti di un gruppo (pura): [split] se c'è, 6 = 3+3, 7 = 4+3, se no a quattro. */
internal fun <T> tileRows(items: List<T>, split: Int? = null): List<List<T>> = when {
    items.isEmpty() -> emptyList()
    split != null && split in 1 until items.size -> listOf(items.take(split), items.drop(split))
    items.size == 6 -> listOf(items.take(3), items.drop(3))
    items.size == 7 -> listOf(items.take(4), items.drop(4))
    else -> items.chunked(4)
}

/** L'ordine della fila (pura, per i test): annulla e ripeti, i livelli, formati e trasforma, poi aggiungi. */
internal val BAR_ORDER = listOf("Annulla", "Ripeti", "Dentro", "Fuori", "Formati", "Trasforma in", "Aggiungi")

/**
 * [fallback] = la nota intera quando nessun campo ha il fuoco (riga scelta senza tastiera). [panelFor] = le voci di un
 * pannello ([close] lo chiude). [onKeyboard] = true apre la tastiera (si scrive nella casella), false la chiude.
 * [box] = la casella, dentro lo stesso vetro, sopra la fila.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NoteBar(
    fallback: RichBar.Target?,
    panelFor: (BarPanel, () -> Unit) -> List<PanelSection>,
    onKeyboard: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    box: @Composable () -> Unit = {},
) {
    val haptic = rememberHaptic()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var formats by remember { mutableStateOf(false) }
    // Il testo scelto quando si apre Trasforma: il Link lo usa anche dopo che il campo ha lasciato il fuoco.
    var panelSel by remember { mutableStateOf<TextRange?>(null) }
    var panel by remember { mutableStateOf<BarPanel?>(null) }
    var backToKeys by remember { mutableStateOf(false) }
    val imeOpen = WindowInsets.isImeVisible
    // Il pannello prende il posto della tastiera, alto uguale: la pagina non salta.
    val imeNow = WindowInsets.ime.getBottom(density) - WindowInsets.navigationBars.getBottom(density)
    var keyboardH by remember { mutableStateOf(0) }
    LaunchedEffect(imeNow) { if (imeNow > keyboardH) keyboardH = imeNow }
    // La tastiera che torna chiude il pannello.
    LaunchedEffect(imeOpen) { if (imeOpen) panel = null }
    val ask = NoteBarAsk.now
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { NoteBarAsk.now = null } }
    androidx.activity.compose.BackHandler(enabled = panel != null || formats || ask != null) {
        when {
            ask != null -> NoteBarAsk.now = null
            panel != null -> panel = null
            else -> formats = false
        }
    }
    val target = RichBar.target ?: fallback
    val v = target?.value()
    val selecting = v != null && !v.selection.collapsed
    // Testo scelto: la fila passa da sola ai formati; tolta la scelta torna com'era.
    var auto by remember { mutableStateOf(false) }
    LaunchedEffect(selecting) {
        if (selecting && !formats) { formats = true; auto = true }
        else if (!selecting && auto) { formats = false; auto = false }
    }
    fun open(p: BarPanel) {
        haptic(Haptic.TICK)
        formats = false
        NoteBarAsk.now = null
        if (panel == p) { panel = null; return }
        // Si stava scrivendo: dopo Trasforma si torna a scrivere nella casella, con la tastiera.
        backToKeys = imeOpen && p == BarPanel.TRASFORMA
        panelSel = v?.selection
        panel = p
        // Il campo lascia il fuoco: le lineette della scelta (le disegna Android sopra a tutto) non coprono il pannello.
        focusManager.clearFocus()
        keyboard?.hide()
    }
    fun indent(by: Int) {
        val t = RichBar.target ?: fallback ?: return
        haptic(Haptic.TICK)
        val now = t.value()
        val e = NoteLines.indent(now.text, now.selection.min, now.selection.max, by)
        t.set(TextFieldValue(e.text, TextRange(e.start, e.end)))
    }
    fun mark(m: String) {
        val t = RichBar.target ?: fallback ?: return
        haptic(Haptic.TICK)
        val now = t.value()
        val e = NoteFormat.toggle(now.text, now.selection.min, now.selection.max, m)
        t.set(TextFieldValue(e.text, TextRange(e.start, e.end)))
    }
    val line = v?.let { NoteLines.lineAt(it.text, it.selection.min.coerceIn(0, it.text.length)) }

    // Il colore di adesso: sul testo scelto, o quello che vale scrivendo dove sta il cursore.
    val colorNow = v?.let { cv ->
        if (!cv.selection.collapsed) NoteFormat.colorHere(cv.text, cv.selection.min, cv.selection.max)
        else NoteFormat.colorAtCursor(cv.text, cv.selection.start)
    }
    /** Colore del testo o dello sfondo: la bolla si alza coi pallini (niente pop-up). Toccato di nuovo, si richiude. */
    fun pickColor(text: Boolean) {
        haptic(Haptic.TICK)
        panel = null
        NoteBarAsk.now = if ((ask as? BarAsk.Colors)?.text == text) null else BarAsk.Colors(text)
    }
    /**
     * Un pallino toccato (Antonio 2026-12-15): col testo scelto lo colora; senza, vale per quello che scrivi dopo.
     * Mai all'indietro sul testo che c'è senza averlo scelto.
     */
    fun applyColor(code: Char) {
        val t = RichBar.target ?: fallback ?: return
        haptic(Haptic.TICK)
        val now = t.value()
        val pick = colorPick(colorNow, code)
        val e = if (!now.selection.collapsed) NoteFormat.color(now.text, now.selection.min, now.selection.max, pick)
        else NoteFormat.colorMode(now.text, now.selection.start, pick)
        t.set(TextFieldValue(e.text, TextRange(e.start, e.end)))
        NoteBarAsk.now = null
    }

    val keys: List<BarKey> = if (formats) {
        val active = v?.let { NoteFormat.active(it.text, it.selection.min, it.selection.max) }.orEmpty()
        listOf(
            BarKey(Icons.Outlined.FormatBold, "Grassetto", on = NoteFormat.Kind.BOLD in active) { mark(NoteFormat.BOLD) },
            BarKey(Icons.Outlined.FormatItalic, "Corsivo", on = NoteFormat.Kind.ITALIC in active) { mark(NoteFormat.ITALIC) },
            BarKey(Icons.Outlined.StrikethroughS, "Barrato", on = NoteFormat.Kind.STRIKE in active) { mark(NoteFormat.STRIKE) },
            // Sottolineato vero (Antonio 2026-12-15): prima questo posto evidenziava, come lo sfondo.
            BarKey(Icons.Outlined.FormatUnderlined, "Sottolineato", on = NoteFormat.Kind.UNDERLINE in active) { mark(NoteFormat.UNDERLINE) },
            BarKey(Icons.Outlined.FormatColorText, "Colore del testo", on = colorNow?.isLowerCase() == true) { pickColor(text = true) },
            BarKey(Icons.Outlined.FormatColorFill, "Sfondo", on = colorNow?.isUpperCase() == true || NoteFormat.Kind.HIGHLIGHT in active) { pickColor(text = false) },
        )
    } else listOf(
        BarKey(Icons.AutoMirrored.Outlined.Undo, "Annulla", enabled = target?.canUndo?.invoke() == true) { haptic(Haptic.TICK); target?.undo?.invoke() },
        BarKey(Icons.AutoMirrored.Outlined.Redo, "Ripeti", enabled = target?.canRedo?.invoke() == true) { haptic(Haptic.TICK); target?.redo?.invoke() },
        BarKey(Icons.AutoMirrored.Outlined.FormatIndentIncrease, "Dentro", enabled = line?.isList == true && (line.level < NoteLines.MAX_LEVEL)) { indent(1) },
        BarKey(Icons.AutoMirrored.Outlined.FormatIndentDecrease, "Fuori", enabled = line?.isList == true && line.level > 0) { indent(-1) },
        BarKey(Icons.Outlined.TextFormat, "Formati") { haptic(Haptic.TICK); panel = null; formats = true },
        BarKey(Icons.Outlined.Autorenew, "Trasforma in", on = panel == BarPanel.TRASFORMA) { open(BarPanel.TRASFORMA) },
        // Il + a destra, accanto alla tastiera (Antonio 2026-12-15): come il + dell'app, che sta in basso a destra.
        BarKey(Icons.Outlined.Add, "Aggiungi", on = panel == BarPanel.ADD) { open(BarPanel.ADD) },
    )

    RichToolbar(modifier, fallback = fallback) {
        // Un vetro solo (Antonio 2026-12-15): casella, fila e pannello insieme. La casella dentro resta piena, non vetro.
        Column(
            Modifier
                .fillMaxWidth()
                .glass(androidx.compose.foundation.shape.RoundedCornerShape(26.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            // La casella arriva sopra la fila: la barra si alza per farle posto, senza saltare (Antonio 2026-12-15). Solo
            // la casella anima la sua altezza: il pannello ha la sua animazione, e due insieme facevano scendere la bolla dopo.
            Box(Modifier.fillMaxWidth().animateContentSize(androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow))) { box() }
            // La domanda della barra (colori, Link, Sito): la bolla si alza e la mostra qui, sopra i tasti.
            androidx.compose.animation.AnimatedVisibility(
                visible = ask != null,
                enter = androidx.compose.animation.expandVertically(Motion.settle(), expandFrom = Alignment.Bottom) + fadeIn(Motion.settle()),
                exit = androidx.compose.animation.shrinkVertically(Motion.settle(), shrinkTowards = Alignment.Bottom) + fadeOut(Motion.settle()),
            ) {
                var last by remember { mutableStateOf(ask) }
                if (ask != null) last = ask
                when (val a = last) {
                    is BarAsk.Colors -> BarColors(a.text, colorNow) { applyColor(it) }
                    is BarAsk.Words -> BarWords(a)
                    null -> {}
                }
            }
            Row(Modifier.fillMaxWidth().height(KEY_H).testTag("noteBar"), verticalAlignment = Alignment.CenterVertically) {
                // Nei formati, ferma a sinistra: la freccia per tornare alla fila di prima.
                if (formats) {
                    KeyView(BarKey(Icons.AutoMirrored.Outlined.ArrowBack, "Indietro") { haptic(Haptic.TICK); formats = false; auto = false }, KEY_W)
                    KeySeparator()
                }
                AnimatedContent(
                    targetState = formats,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (fadeIn(Motion.settle()) + slideInHorizontally(Motion.settle()) { if (targetState) it / 4 else -it / 4 }) togetherWith fadeOut(Motion.settle())
                    },
                    label = "barra",
                ) { shownFormats ->
                    val list = if (shownFormats == formats) keys else emptyList()
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val w = if (list.isEmpty()) KEY_W else maxOf(maxWidth / list.size, 34.dp)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            list.forEach { k -> KeyView(k, w) }
                        }
                    }
                }
                KeySeparator()
                // A destra, sempre ferma: la tastiera. Chiusa (o col pannello) la apre e scrivi nella casella; aperta la chiude.
                KeyView(
                    if (imeOpen) BarKey(Icons.Outlined.KeyboardHide, "Chiudi la tastiera") { haptic(Haptic.TICK); onKeyboard(false) }
                    else BarKey(Icons.Outlined.Keyboard, "Apri la tastiera") { haptic(Haptic.TICK); panel = null; onKeyboard(true) },
                    KEY_W,
                )
            }
            val shown = panel
            androidx.compose.animation.AnimatedVisibility(
                visible = shown != null && !imeOpen,
                // Chiudendo, la bolla scende e il pannello sparisce sotto il bordo dello schermo (Antonio 2026-12-15): il
                // pannello resta attaccato in alto mentre si accorcia, come la tastiera che si chiude. Prima saliva lui.
                enter = androidx.compose.animation.expandVertically(Motion.settle(), expandFrom = Alignment.Top),
                exit = androidx.compose.animation.shrinkVertically(Motion.settle(), shrinkTowards = Alignment.Top),
            ) {
                val p = shown ?: BarPanel.ADD
                val h = if (keyboardH > 0) with(density) { keyboardH.toDp() } else 290.dp
                val close = { panel = null; if (backToKeys) { backToKeys = false; onKeyboard(true) } }
                var sections = panelFor(p, close)
                // Il Link sta in Trasforma (Antonio 2026-12-15): serve il testo scelto, quello che c'era aprendo il pannello.
                if (p == BarPanel.TRASFORMA && sections.isNotEmpty()) {
                    val sel = panelSel
                    val link = BarKey(
                        Icons.Outlined.Link, "Link", enabled = sel != null && !sel.collapsed,
                        sub = if (sel != null && !sel.collapsed) "Collega il testo scelto a un sito" else "Prima scegli del testo tenendolo premuto",
                    ) {
                        haptic(Haptic.TICK)
                        panel = null
                        NoteBarAsk.now = BarAsk.Words("Link", "L'indirizzo, per esempio canvas.it") { t ->
                            val tg = RichBar.target ?: fallback
                            NoteFormat.webUrl(t)?.let { url ->
                                val now = tg?.value()?.text ?: return@let
                                if (sel != null && sel.max <= now.length) {
                                    val e = NoteFormat.link(now, sel.min, sel.max, url)
                                    tg.set(TextFieldValue(e.text, TextRange(e.end)))
                                }
                            }
                        }
                    }
                    val rows = sections.indexOfLast { it.look == PanelLook.ROWS }
                    sections = if (rows >= 0) sections.mapIndexed { i, sec -> if (i == rows) PanelSection(sec.title, sec.keys + link, PanelLook.ROWS) else sec }
                    else sections + PanelSection("", listOf(link), PanelLook.ROWS)
                }
                val subject = when (p) {
                    BarPanel.ADD -> "nella riga scelta"
                    BarPanel.TRASFORMA -> line?.let { l -> v?.text?.let { NoteLines.plainLine(it.substring(l.start, l.end)).trim() } }.orEmpty().ifEmpty { "la riga scelta" }
                }
                BarPanelView(p, subject, sections, h.coerceIn(220.dp, 420.dp))
            }
        }
    }
}

/** Gli 11 colori dell'app (gli stessi ovunque, in ordine d'arcobaleno) in una fila sola dentro la barra. */
@Composable
private fun BarColors(text: Boolean, now: Char?, onPick: (Char) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 6.dp)) {
        Text(
            if (text) "COLORE DEL TESTO" else "SFONDO",
            style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val codes = NOTE_COLORS.map { (c, _) -> if (text) c else c.uppercaseChar() }
            val gap = 6.dp
            val size = ((maxWidth - gap * (codes.size - 1)) / codes.size).coerceAtMost(36.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                codes.forEachIndexed { i, code ->
                    val on = now == code
                    Box(
                        Modifier
                            .size(size)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            // Lo sfondo si mostra pieno come il testo: si riconosce il colore, non la sua velatura.
                            .background(noteColor(code.lowercaseChar()))
                            .then(if (on) Modifier.border(2.dp, colors.onSurface, androidx.compose.foundation.shape.CircleShape) else Modifier)
                            .bouncyPress(0.92f)
                            .clickable(onClickLabel = NOTE_COLORS[i].second) { onPick(code) }
                            .semantics { contentDescription = NOTE_COLORS[i].second; selected = on },
                    )
                }
            }
        }
    }
}

/** Una riga da scrivere dentro la barra (Link, Sito): si scrive subito, Invio o la spunta confermano. */
@Composable
private fun BarWords(a: BarAsk.Words) {
    val colors = MaterialTheme.colorScheme
    var t by remember(a) { mutableStateOf("") }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(a) { runCatching { focus.requestFocus() } }
    fun done() {
        NoteBarAsk.now = null
        if (t.isNotBlank()) a.onDone(t.trim())
    }
    Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)) {
        Text(a.title.uppercase(), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 2.dp, bottom = 6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.text.BasicTextField(
                value = t,
                onValueChange = { t = it.replace("\n", "") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.primary),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { done() }),
                decorationBox = { field ->
                    Box {
                        if (t.isEmpty()) Text(a.hint, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant.copy(alpha = 0.6f))
                        field()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                    .background(colors.surfaceContainerHigh.copy(alpha = 0.97f))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .focusRequester(focus),
            )
            KeyView(BarKey(Icons.Outlined.Check, "Fatto", enabled = t.isNotBlank()) { done() }, KEY_W)
        }
    }
}

/**
 * Il pannello al posto della tastiera, come le bolle delle opzioni (Antonio 2026-12-15): in cima chi è («TRASFORMA · la
 * riga»), poi i gruppi: tasti quadrati con icona e nome sotto (al massimo 4 per fila), righe con la spiegazione, pillole.
 */
@Composable
private fun BarPanelView(p: BarPanel, subject: String, sections: List<PanelSection>, height: Dp) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .height(height)
            .verticalScroll(rememberScrollState())
            .padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 10.dp)
            .testTag("notePanel"),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                (if (p == BarPanel.TRASFORMA) "Trasforma" else "Aggiungi").uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
            Text(" · ", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Text(subject, style = MaterialTheme.typography.labelLarge, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp).height(1.dp).background(colors.outlineVariant.copy(alpha = 0.5f)))
        Spacer(Modifier.height(10.dp))
        sections.filter { it.keys.isNotEmpty() }.forEach { sec ->
            if (sec.title.isNotEmpty()) Text(
                sec.title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp, top = 10.dp, bottom = 7.dp),
            )
            when (sec.look) {
                PanelLook.TILES -> (sec.rows?.let { tileRowsBy(sec.keys, it) } ?: tileRows(sec.keys, sec.split)).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { k -> PanelTile(k, Modifier.weight(1f)) }
                    }
                }
                PanelLook.ROWS -> Column(
                    Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                        .background(colors.onSurface.copy(alpha = 0.04f)),
                ) {
                    sec.keys.forEachIndexed { i, k ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant.copy(alpha = 0.35f)))
                        PanelRow(k)
                    }
                }
                // Le Raccolte: una fila sola che scorre di lato (Antonio 2026-12-15).
                PanelLook.PILLS -> Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    sec.keys.forEach { k -> PanelPill(k) }
                }
            }
        }
        if (sections.all { it.keys.isEmpty() }) Text(
            if (p == BarPanel.TRASFORMA) "Tocca una riga della nota" else "Niente qui",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun panelInk(k: BarKey): androidx.compose.ui.graphics.Color {
    val colors = MaterialTheme.colorScheme
    return when {
        k.on -> colors.onPrimary
        k.danger -> colors.error
        k.enabled -> colors.onSurface
        else -> colors.onSurfaceVariant.copy(alpha = 0.4f)
    }
}

/** Un tasto quadrato: icona (o lettera) e il nome intero sotto. Acceso = pieno, come nei selettori delle bolle. */
@Composable
private fun PanelTile(k: BarKey, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val ink = panelInk(k)
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(60.dp)
            .then(if (k.enabled) Modifier.bouncyPress(0.94f) else Modifier)
            .clip(shape)
            .background(if (k.on) colors.primary else colors.onSurface.copy(alpha = 0.06f))
            .clickable(enabled = k.enabled, onClickLabel = k.label, onClick = k.onClick)
            .padding(horizontal = 2.dp),
    ) {
        val g = k.glyph
        if (g != null) Text(
            g,
            style = MaterialTheme.typography.titleLarge.copy(lineHeight = 22.sp),
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            color = ink,
            modifier = Modifier.height(22.dp),
        ) else Icon(k.icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(5.dp))
        Text(
            k.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (k.on) androidx.compose.ui.text.font.FontWeight.Bold else null,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Una riga: icona, nome e la sua spiegazione in una riga sola. */
@Composable
private fun PanelRow(k: BarKey) {
    val colors = MaterialTheme.colorScheme
    val ink = panelInk(k)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = k.enabled, onClickLabel = k.label, onClick = k.onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Icon(k.icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(k.label, style = MaterialTheme.typography.bodyLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (k.sub.isNotEmpty()) Text(k.sub, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Una pillola (le Raccolte): solo il nome. */
@Composable
private fun PanelPill(k: BarKey) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .bouncyPress(0.94f)
            .clip(CircleShape)
            .background(colors.onSurface.copy(alpha = 0.06f))
            .clickable(enabled = k.enabled, onClickLabel = k.label, onClick = k.onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(k.label, style = MaterialTheme.typography.bodyMedium, color = panelInk(k), maxLines = 1)
    }
}

/** Un tasto della fila: solo l'icona in un tondo (il nome lo legge TalkBack). Acceso = blu. */
@Composable
private fun KeyView(k: BarKey, w: Dp) {
    val colors = MaterialTheme.colorScheme
    val tint = when {
        k.on -> colors.onPrimary
        k.danger -> colors.error
        k.enabled -> colors.onSurface
        else -> colors.onSurfaceVariant.copy(alpha = 0.35f)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(w)
            .height(KEY_H)
            .clickable(
                enabled = k.enabled,
                onClickLabel = k.label,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = k.onClick,
            )
            .semantics { contentDescription = k.label },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .then(if (k.enabled) Modifier.bouncyPress(0.9f) else Modifier)
                .clip(CircleShape)
                .background(if (k.on) colors.primary else androidx.compose.ui.graphics.Color.Transparent),
        ) {
            Icon(k.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun KeySeparator() {
    Box(Modifier.padding(horizontal = 2.dp).width(1.dp).height(26.dp).background(MaterialTheme.colorScheme.outlineVariant))
}

private val KEY_H = 48.dp
private val KEY_W = 42.dp

/**
 * Le voci di «Trasforma in», sempre in quest'ordine (Antonio 2026-12-15): sopra Testo, Titolo, Citazione, Riquadro; sotto
 * Punti, Numeri, Spunta. Testo e Titolo sono una «t» e una «T», Spunta tre righe con le spunte come gli altri elenchi.
 */
internal fun transformKeys(make: (NoteLines.Kind, ImageVector, String) -> BarKey): List<BarKey> = listOf(
    make(NoteLines.Kind.TEXT, Icons.AutoMirrored.Outlined.Notes, "Testo").withGlyph("t"),
    make(NoteLines.Kind.HEADING, Icons.Outlined.Title, "Titolo").withGlyph("T"),
    make(NoteLines.Kind.QUOTE, Icons.Outlined.FormatQuote, "Citazione"),
    make(NoteLines.Kind.CALLOUT, Icons.Outlined.Lightbulb, "Riquadro"),
    make(NoteLines.Kind.BULLET, Icons.AutoMirrored.Outlined.FormatListBulleted, "Punti"),
    make(NoteLines.Kind.NUMBER, Icons.Outlined.FormatListNumbered, "Numeri"),
    make(NoteLines.Kind.CHECK, NotePanelIcons.Checklist, "Spunta"),
)

/** Trasforma (Antonio 2026-12-15): Testo · Titolo, poi Citazione · Riquadro, poi Punti · Numeri · Spunta. */
internal val TRANSFORM_ROWS = listOf(2, 2, 3)

private fun BarKey.withGlyph(g: String) = BarKey(icon, label, on, enabled, danger, sub, g, onClick)
