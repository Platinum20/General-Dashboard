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
import com.platinum20.dashboard.notes.NoteFormat
import com.platinum20.dashboard.notes.NoteLines

/**
 * La barra unica dell'editor delle note (Antonio 2026-12-15, dalle schermate di Notion): un solo pezzo di vetro in basso,
 * con dentro la casella della riga scelta, la fila dei tasti e, al posto della tastiera, i pannelli di + e Trasforma (⋯ della nota sta in alto).
 * Fila: Annulla · Ripeti | Aa · Trasforma · Dentro · Fuori · + | a destra, sempre ferma, la tastiera.
 * Aa cambia la fila (i formati) e a sinistra resta ferma la freccia per tornare.
 */
internal enum class BarPanel(val title: String) { ADD("Aggiungi"), TRASFORMA("Trasforma in") }

/** Un tasto della barra o una voce di un pannello. Rosso solo per Elimina. */
internal class BarKey(
    val icon: ImageVector,
    val label: String,
    val on: Boolean = false,
    val enabled: Boolean = true,
    val danger: Boolean = false,
    val onClick: () -> Unit = {},
)

/** Un gruppo di un pannello: il titoletto e le sue voci, due per riga. */
internal class PanelSection(val title: String, val keys: List<BarKey>)

/** L'ordine della fila (pura, per i test): annulla e ripeti, poi aggiungi, formati, trasforma e livelli, poi la nota. */
internal val BAR_ORDER = listOf("Annulla", "Ripeti", "Formati", "Trasforma in", "Dentro", "Fuori", "Aggiungi")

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
    var formats by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf<BarPanel?>(null) }
    var linkAsk by remember { mutableStateOf<TextRange?>(null) }
    var backToKeys by remember { mutableStateOf(false) }
    val imeOpen = WindowInsets.isImeVisible
    // Il pannello prende il posto della tastiera, alto uguale: la pagina non salta.
    val imeNow = WindowInsets.ime.getBottom(density) - WindowInsets.navigationBars.getBottom(density)
    var keyboardH by remember { mutableStateOf(0) }
    LaunchedEffect(imeNow) { if (imeNow > keyboardH) keyboardH = imeNow }
    // La tastiera che torna chiude il pannello.
    LaunchedEffect(imeOpen) { if (imeOpen) panel = null }
    androidx.activity.compose.BackHandler(enabled = panel != null || formats) { if (panel != null) panel = null else formats = false }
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
        if (panel == p) { panel = null; return }
        // Si stava scrivendo: dopo Trasforma si torna a scrivere nella casella, con la tastiera.
        backToKeys = imeOpen && p == BarPanel.TRASFORMA
        panel = p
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

    val keys: List<BarKey> = if (formats) {
        val active = v?.let { NoteFormat.active(it.text, it.selection.min, it.selection.max) }.orEmpty()
        listOf(
            BarKey(Icons.Outlined.FormatBold, "Grassetto", on = NoteFormat.Kind.BOLD in active) { mark(NoteFormat.BOLD) },
            BarKey(Icons.Outlined.FormatItalic, "Corsivo", on = NoteFormat.Kind.ITALIC in active) { mark(NoteFormat.ITALIC) },
            BarKey(Icons.Outlined.StrikethroughS, "Barrato", on = NoteFormat.Kind.STRIKE in active) { mark(NoteFormat.STRIKE) },
            BarKey(Icons.Outlined.BorderColor, "Evidenzia", on = NoteFormat.Kind.HIGHLIGHT in active) { mark(NoteFormat.HIGHLIGHT) },
            BarKey(Icons.Outlined.Palette, "Colore", on = NoteFormat.Kind.COLOR in active) {
                (RichBar.target ?: fallback)?.let { t ->
                    haptic(Haptic.TICK)
                    // Senza testo scelto: tutta la riga (era «Colore» nel fumetto della riga, 2026-12-15).
                    fun span(v: TextFieldValue): Pair<Int, Int> = if (!v.selection.collapsed) v.selection.min to v.selection.max else
                        com.platinum20.dashboard.notes.NoteLines.lineAt(v.text, v.selection.start).let { l -> l.contentStart to l.end }
                    val was = t.value().let { v -> span(v).let { (a, b) -> NoteFormat.colorHere(v.text, a, b) } }
                    ActionBubble.show(BubbleHead("Colore"), *colorActions(was) { code ->
                        val now = t.value()
                        val (a, b) = span(now)
                        val e = NoteFormat.color(now.text, a, b, code)
                        t.set(TextFieldValue(e.text, TextRange(e.start, e.end)))
                    }.toTypedArray())
                }
            },
            // Il link si fa su un testo scelto: senza, il tasto è spento.
            BarKey(Icons.Outlined.Link, "Link", enabled = selecting) { haptic(Haptic.TICK); linkAsk = v?.selection },
        )
    } else listOf(
        BarKey(Icons.AutoMirrored.Outlined.Undo, "Annulla", enabled = target?.canUndo?.invoke() == true) { haptic(Haptic.TICK); target?.undo?.invoke() },
        BarKey(Icons.AutoMirrored.Outlined.Redo, "Ripeti", enabled = target?.canRedo?.invoke() == true) { haptic(Haptic.TICK); target?.redo?.invoke() },
        BarKey(Icons.Outlined.TextFormat, "Formati") { haptic(Haptic.TICK); panel = null; formats = true },
        BarKey(Icons.Outlined.Autorenew, "Trasforma in", on = panel == BarPanel.TRASFORMA) { open(BarPanel.TRASFORMA) },
        BarKey(Icons.AutoMirrored.Outlined.FormatIndentIncrease, "Dentro", enabled = line?.isList == true && (line.level < NoteLines.MAX_LEVEL)) { indent(1) },
        BarKey(Icons.AutoMirrored.Outlined.FormatIndentDecrease, "Fuori", enabled = line?.isList == true && line.level > 0) { indent(-1) },
        // Il + a destra, accanto alla tastiera (Antonio 2026-12-15): come il + dell'app, che sta in basso a destra.
        BarKey(Icons.Outlined.Add, "Aggiungi", on = panel == BarPanel.ADD) { open(BarPanel.ADD) },
    )

    linkAsk?.let { sel ->
        BoardTextDialog(
            title = "Link",
            start = "",
            hint = "L'indirizzo, per esempio canvas.it",
            onDone = { t ->
                linkAsk = null
                val tg = RichBar.target ?: fallback
                NoteFormat.webUrl(t)?.let { url ->
                    val now = tg?.value()?.text ?: return@let
                    if (sel.max <= now.length) {
                        val e = NoteFormat.link(now, sel.min, sel.max, url)
                        tg.set(TextFieldValue(e.text, TextRange(e.end)))
                    }
                }
            },
            onDismiss = { linkAsk = null },
        )
    }

    RichToolbar(modifier, fallback = fallback) {
        // Un vetro solo (Antonio 2026-12-15): casella, fila e pannello insieme. La casella dentro resta piena, non vetro.
        Column(
            Modifier
                .fillMaxWidth()
                // La casella arriva sopra la fila: la barra si alza per farle posto, senza saltare (Antonio 2026-12-15).
                .animateContentSize(androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow))
                .glass(androidx.compose.foundation.shape.RoundedCornerShape(26.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            box()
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
                enter = androidx.compose.animation.expandVertically(Motion.settle()) + fadeIn(Motion.settle()),
                exit = androidx.compose.animation.shrinkVertically(Motion.settle()) + fadeOut(Motion.settle()),
            ) {
                val p = shown ?: BarPanel.ADD
                val h = if (keyboardH > 0) with(density) { keyboardH.toDp() } else 290.dp
                BarPanelView(p, panelFor(p) { panel = null; if (backToKeys) { backToKeys = false; onKeyboard(true) } }, h.coerceIn(220.dp, 420.dp))
            }
        }
    }
}

/** Il pannello al posto della tastiera: titoletti e, sotto, le voci due per riga (icona e nome). */
@Composable
private fun BarPanelView(p: BarPanel, sections: List<PanelSection>, height: Dp) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .height(height)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("notePanel"),
    ) {
        sections.filter { it.keys.isNotEmpty() }.forEach { sec ->
            Text(
                sec.title,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 4.dp),
            )
            sec.keys.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth()) {
                    pair.forEach { k -> PanelItem(k, Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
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
private fun PanelItem(k: BarKey, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val ink = when {
        k.danger -> colors.error
        k.on -> colors.primary
        k.enabled -> colors.onSurface
        else -> colors.onSurfaceVariant.copy(alpha = 0.4f)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(50.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .clickable(enabled = k.enabled, onClickLabel = k.label, onClick = k.onClick)
            .padding(horizontal = 12.dp),
    ) {
        Icon(k.icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(k.label, style = MaterialTheme.typography.bodyLarge, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

/** Le voci di «Trasforma in», sempre in quest'ordine (anche nel fumetto Azioni di una riga). */
internal fun transformKeys(make: (NoteLines.Kind, ImageVector, String) -> BarKey): List<BarKey> = listOf(
    make(NoteLines.Kind.TEXT, Icons.AutoMirrored.Outlined.Notes, "Testo"),
    make(NoteLines.Kind.HEADING, Icons.Outlined.Title, "Titolo"),
    make(NoteLines.Kind.BULLET, Icons.AutoMirrored.Outlined.FormatListBulleted, "Elenco puntato"),
    make(NoteLines.Kind.NUMBER, Icons.Outlined.FormatListNumbered, "Elenco numerato"),
    make(NoteLines.Kind.CHECK, Icons.Outlined.CheckBoxOutlineBlank, "Spunta"),
    make(NoteLines.Kind.QUOTE, Icons.Outlined.FormatQuote, "Citazione"),
    make(NoteLines.Kind.CALLOUT, Icons.Outlined.Lightbulb, "Riquadro"),
)
