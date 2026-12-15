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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.outlined.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Redo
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
import androidx.compose.material.icons.outlined.MoreHoriz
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
 * La barra unica dell'editor delle note (Antonio 2026-12-15, come Notion): sempre lì, sopra la tastiera o in fondo alla
 * pagina, con TUTTO quello che si fa nella nota (il vecchio + e i tre puntini). I gruppi aprono un sottomenu: la barra
 * cambia tasti e a sinistra resta ferma la freccia per tornare. A destra, sempre ferma, la tastiera (apri / chiudi).
 */
internal enum class BarMenu(val title: String) {
    MAIN(""), RIGHE("Righe"), TESTO("Testo"), FOTO("Foto e voce"), BLOCCHI("Blocchi"), APP("Dall'app"),
    RACCOLTA("Raccolta"), NOTA("Nota"), TITOLI("Titoli");

    /** Dove porta la freccia: un passo sopra. */
    val up: BarMenu get() = when (this) {
        RACCOLTA -> APP
        TITOLI -> NOTA
        else -> MAIN
    }
}

/** Un tasto della barra: icona e nome sotto. [opens] = apre quel sottomenu. Rosso solo per Elimina. */
internal class BarKey(
    val icon: ImageVector,
    val label: String,
    val on: Boolean = false,
    val enabled: Boolean = true,
    val danger: Boolean = false,
    val opens: BarMenu? = null,
    val onClick: () -> Unit = {},
)

/** I tasti della prima fila, in quest'ordine (pura, per i test): annulla e ripeti, poi come si scrive, poi cosa si aggiunge, poi la nota. */
internal fun mainBarKeys(canUndo: Boolean, canRedo: Boolean, undo: () -> Unit, redo: () -> Unit): List<BarKey> = listOf(
    BarKey(Icons.AutoMirrored.Outlined.Undo, "Annulla", enabled = canUndo, onClick = undo),
    BarKey(Icons.AutoMirrored.Outlined.Redo, "Ripeti", enabled = canRedo, onClick = redo),
    BarKey(Icons.AutoMirrored.Outlined.FormatListBulleted, "Righe", opens = BarMenu.RIGHE),
    BarKey(Icons.Outlined.TextFormat, "Testo", opens = BarMenu.TESTO),
    BarKey(Icons.Outlined.Image, "Foto", opens = BarMenu.FOTO),
    BarKey(Icons.Outlined.Dashboard, "Blocchi", opens = BarMenu.BLOCCHI),
    BarKey(Icons.Outlined.Apps, "App", opens = BarMenu.APP),
    BarKey(Icons.Outlined.MoreHoriz, "Nota", opens = BarMenu.NOTA),
)

/**
 * [fallback] = la nota intera quando nessun campo ha il fuoco (riga scelta senza tastiera). [keysFor] = i tasti dei
 * sottomenu che sa fare solo l'editor (foto, blocchi, app, nota). [onKeyboard] = true apre la tastiera, false la chiude.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NoteBar(
    fallback: RichBar.Target?,
    keysFor: (BarMenu, (BarMenu) -> Unit) -> List<BarKey>,
    onKeyboard: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = rememberHaptic()
    var menu by remember { mutableStateOf(BarMenu.MAIN) }
    var linkAsk by remember { mutableStateOf<TextRange?>(null) }
    val target = RichBar.target ?: fallback
    val v = target?.value()
    val selecting = v != null && !v.selection.collapsed
    // Testo scelto: la barra passa da sola ai formati; tolta la scelta torna dov'era.
    var auto by remember { mutableStateOf(false) }
    LaunchedEffect(selecting) {
        if (selecting && menu == BarMenu.MAIN) { menu = BarMenu.TESTO; auto = true }
        else if (!selecting && auto) { if (menu == BarMenu.TESTO) menu = BarMenu.MAIN; auto = false }
    }
    fun go(m: BarMenu) { haptic(Haptic.TICK); auto = false; menu = m }

    fun kind(k: NoteLines.Kind) {
        val t = RichBar.target ?: fallback ?: return
        haptic(Haptic.TICK)
        val now = t.value()
        val e = NoteLines.renumber(NoteLines.setKind(now.text, now.selection.min, now.selection.max, k))
        t.set(TextFieldValue(e.text, TextRange(e.start, e.end)))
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

    val keys: List<BarKey> = when (menu) {
        BarMenu.MAIN -> mainBarKeys(
            canUndo = target?.canUndo?.invoke() == true,
            canRedo = target?.canRedo?.invoke() == true,
            undo = { haptic(Haptic.TICK); target?.undo?.invoke() },
            redo = { haptic(Haptic.TICK); target?.redo?.invoke() },
        )
        BarMenu.RIGHE -> {
            val line = v?.let { NoteLines.lineAt(it.text, it.selection.min.coerceIn(0, it.text.length)) }
            listOf(
                BarKey(Icons.Outlined.CheckBoxOutlineBlank, "Spunta", on = line?.kind == NoteLines.Kind.CHECK) { kind(NoteLines.Kind.CHECK) },
                BarKey(Icons.AutoMirrored.Outlined.FormatListBulleted, "Punti", on = line?.kind == NoteLines.Kind.BULLET) { kind(NoteLines.Kind.BULLET) },
                BarKey(Icons.Outlined.FormatListNumbered, "Numeri", on = line?.kind == NoteLines.Kind.NUMBER) { kind(NoteLines.Kind.NUMBER) },
                BarKey(Icons.Outlined.Title, "Titolo", on = line?.kind == NoteLines.Kind.HEADING) { kind(NoteLines.Kind.HEADING) },
                BarKey(Icons.Outlined.FormatQuote, "Citazione", on = line?.kind == NoteLines.Kind.QUOTE) { kind(NoteLines.Kind.QUOTE) },
                BarKey(Icons.Outlined.Lightbulb, "Riquadro", on = line?.kind == NoteLines.Kind.CALLOUT) { kind(NoteLines.Kind.CALLOUT) },
                BarKey(Icons.AutoMirrored.Outlined.FormatIndentIncrease, "Dentro", enabled = line?.isList == true) { indent(1) },
                BarKey(Icons.AutoMirrored.Outlined.FormatIndentDecrease, "Fuori", enabled = (line?.level ?: 0) > 0) { indent(-1) },
            )
        }
        BarMenu.TESTO -> {
            val active = v?.let { NoteFormat.active(it.text, it.selection.min, it.selection.max) }.orEmpty()
            listOf(
                BarKey(Icons.Outlined.FormatBold, "Grassetto", on = NoteFormat.Kind.BOLD in active) { mark(NoteFormat.BOLD) },
                BarKey(Icons.Outlined.FormatItalic, "Corsivo", on = NoteFormat.Kind.ITALIC in active) { mark(NoteFormat.ITALIC) },
                BarKey(Icons.Outlined.StrikethroughS, "Barrato", on = NoteFormat.Kind.STRIKE in active) { mark(NoteFormat.STRIKE) },
                BarKey(Icons.Outlined.BorderColor, "Evidenzia", on = NoteFormat.Kind.HIGHLIGHT in active) { mark(NoteFormat.HIGHLIGHT) },
                BarKey(Icons.Outlined.Palette, "Colore", on = NoteFormat.Kind.COLOR in active) {
                    (RichBar.target ?: fallback)?.let { t ->
                        haptic(Haptic.TICK)
                        val was = t.value().let { NoteFormat.colorHere(it.text, it.selection.min, it.selection.max) }
                        ActionBubble.show(BubbleHead("Colore"), *colorActions(was) { code ->
                            val now = t.value()
                            val e = NoteFormat.color(now.text, now.selection.min, now.selection.max, code)
                            t.set(TextFieldValue(e.text, TextRange(e.start, e.end)))
                        }.toTypedArray())
                    }
                },
                // Il link si fa su un testo scelto: senza, il tasto è spento.
                BarKey(Icons.Outlined.Link, "Link", enabled = selecting) { haptic(Haptic.TICK); linkAsk = v?.selection },
            )
        }
        else -> keysFor(menu) { go(it) }
    }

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
        Row(Modifier.fillMaxWidth().height(KEY_H).testTag("noteBar"), verticalAlignment = Alignment.CenterVertically) {
            // A sinistra, ferma: la freccia per tornare, col nome del sottomenu in cui sei.
            if (menu != BarMenu.MAIN) {
                KeyView(BarKey(Icons.AutoMirrored.Outlined.ArrowBack, menu.title) { go(menu.up) }, KEY_W)
                KeySeparator()
            }
            AnimatedContent(
                targetState = menu,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val deeper = targetState.ordinal > initialState.ordinal
                    (fadeIn(Motion.settle()) + slideInHorizontally(Motion.settle()) { if (deeper) it / 4 else -it / 4 }) togetherWith
                        fadeOut(Motion.settle())
                },
                label = "barra",
            ) { shown ->
                val list = if (shown == menu) keys else emptyList()
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val w = if (list.isEmpty()) KEY_W else maxOf(maxWidth / list.size, KEY_W)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        list.forEach { k ->
                            KeyView(
                                if (k.opens != null) BarKey(k.icon, k.label, k.on, k.enabled, k.danger) { go(k.opens) } else k,
                                w,
                            )
                        }
                    }
                }
            }
            KeySeparator()
            // A destra, sempre ferma: la tastiera. Chiusa la apre (si scrive nella casella), aperta la chiude.
            val imeOpen = WindowInsets.isImeVisible
            KeyView(
                if (imeOpen) BarKey(Icons.Outlined.KeyboardHide, "Chiudi") { haptic(Haptic.TICK); onKeyboard(false) }
                else BarKey(Icons.Outlined.Keyboard, "Scrivi") { haptic(Haptic.TICK); onKeyboard(true) },
                KEY_W,
            )
        }
    }
}

/** Un tasto: il tondo con l'icona e il nome sotto, su una riga. */
@Composable
private fun KeyView(k: BarKey, w: Dp) {
    val colors = MaterialTheme.colorScheme
    val tint = when {
        k.on -> colors.onPrimary
        k.danger -> colors.error
        k.enabled -> colors.onSurface
        else -> colors.onSurfaceVariant.copy(alpha = 0.4f)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .width(w)
            .height(KEY_H)
            .then(if (k.enabled) Modifier.bouncyPress(0.9f) else Modifier)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .clickable(enabled = k.enabled, onClickLabel = k.label, onClick = k.onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (k.on) colors.primary else colors.glassTile)
                .border(glassRim(), CircleShape),
        ) {
            Icon(k.icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(
            k.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (k.danger) colors.error else if (k.enabled) colors.onSurfaceVariant else colors.onSurfaceVariant.copy(alpha = 0.4f),
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun KeySeparator() {
    Box(Modifier.padding(horizontal = 2.dp).width(1.dp).height(30.dp).background(MaterialTheme.colorScheme.outlineVariant))
}

private val KEY_H = 54.dp
private val KEY_W = 52.dp
