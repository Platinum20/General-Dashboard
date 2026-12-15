package com.platinum20.dashboard.ui.screens

import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.material3.AlertDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import java.util.function.Consumer

/**
 * La finestra di Canvas: il fumetto di vetro in basso al centro, come ogni menu. Stessi parametri di AlertDialog,
 * così ogni chiamata resta com'è: il titolo diventa la testata, [text] il corpo, i due tasti la barra in fondo
 * (prima la conferma, poi l'altro), larghi a riempire la fila. Tocco fuori o indietro chiudono.
 *
 * Si disegna nello strato dei fumetti dell'app ([DialogHostLayer], fuori dal NavHost), non in una finestra sua:
 * nella 1.671 la finestra di sistema sui telefoni Samsung finiva sotto la barra dei gesti e il fumetto si tagliava.
 * Senza strato (un'attività che non lo mette) resta la finestra centrata di prima.
 */
@Composable
fun CanvasDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    if (DialogHost.layers > 0) {
        val entry = remember { DialogEntry() }
        val body: @Composable ColumnScope.() -> Unit = { DialogBubbleBody(icon, title, text, confirmButton, dismissButton) }
        SideEffect {
            entry.content = body
            entry.onDismiss = onDismissRequest
            entry.outside = properties.dismissOnClickOutside
            entry.back = properties.dismissOnBackPress
        }
        DisposableEffect(entry) {
            entry.content = body
            entry.onDismiss = onDismissRequest
            DialogHost.stack.add(entry)
            onDispose { DialogHost.stack.remove(entry) }
        }
        return
    }
    val shape = MaterialTheme.shapes.extraLarge
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier.glassDialog(shape),
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        properties = properties,
    )
}

/** Una finestra aperta: cosa disegna e come si chiude. Lo strato mostra l'ultima aperta. */
internal class DialogEntry {
    var content by mutableStateOf<(@Composable ColumnScope.() -> Unit)?>(null)
    var onDismiss: () -> Unit = {}
    var outside = true
    var back = true
}

internal object DialogHost {
    val stack = mutableStateListOf<DialogEntry>()

    /** Quanti strati sono disegnati adesso (MainActivity, la cattura al volo): zero = finestra di sistema. */
    var layers by mutableStateOf(0)
}

/** Lo strato delle finestre: va con gli altri fumetti, fuori dal NavHost, così il vetro vede la pagina. */
@Composable
internal fun BoxScope.DialogHostLayer() {
    DisposableEffect(Unit) {
        DialogHost.layers++
        onDispose { DialogHost.layers-- }
    }
    val top = DialogHost.stack.lastOrNull()
    // Il contenuto resta disegnato mentre il fumetto scende.
    var shown by remember { mutableStateOf<DialogEntry?>(null) }
    if (top != null && shown !== top) shown = top
    BubbleBack(top != null) { top?.let { if (it.back) it.onDismiss() } }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    AnimatedVisibility(top != null, enter = fadeIn(Motion.settle()), exit = fadeOut(tween(Motion.EXIT_MS)), modifier = Modifier.matchParentSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = Glass.scrim(dark)))
                .pointerInput(Unit) { detectTapGestures { DialogHost.stack.lastOrNull()?.let { if (it.outside) it.onDismiss() } } },
        )
    }
    AnimatedVisibility(
        top != null,
        enter = fadeIn(Motion.settle()) + scaleIn(Motion.lively(), initialScale = 0.92f) + slideInVertically(Motion.lively()) { it / 3 },
        exit = fadeOut(tween(Motion.EXIT_MS - 20)) + slideOutVertically(tween(Motion.EXIT_MS, easing = Motion.Accelerate)) { it / 3 },
        modifier = Modifier
            .align(Alignment.BottomCenter)
            // Sopra la barra dei gesti e sopra la tastiera quando si scrive in un campo.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
            .padding(top = 16.dp, bottom = 16.dp, start = 16.dp, end = 16.dp),
    ) {
        val shape = RoundedCornerShape(28.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                // Il mini player in basso sale sopra la finestra e torna giù quando si chiude (1.785).
                .miniPlayerFloor()
                .glass(shape, overScrim = true)
                // I tocchi dentro il fumetto non lo chiudono.
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(top = 6.dp, bottom = 4.dp),
        ) {
            shown?.content?.invoke(this)
        }
    }
}

/** Testata, corpo e barra dei tasti del fumetto di una finestra. */
@Composable
private fun ColumnScope.DialogBubbleBody(
    icon: @Composable (() -> Unit)?,
    title: @Composable (() -> Unit)?,
    text: @Composable (() -> Unit)?,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)?,
) {
    // I campi con gli angoli tondi del fumetto (OutlinedTextField usa la forma più piccola del tema).
    MaterialTheme(shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))) {
        CompositionLocalProvider(LocalInBubble provides true) {
            icon?.let {
                Box(Modifier.padding(start = 16.dp, top = 10.dp)) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) { it() }
                }
            }
            title?.let {
                Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp)) {
                    ProvideTextStyle(MaterialTheme.typography.titleMedium) {
                        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { it() }
                    }
                }
            }
            text?.let {
                // Il corpo si stringe e scorre lui se il fumetto è più alto dello spazio (tastiera aperta): la barra resta.
                Box(Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) { it() }
                    }
                }
            }
            BubbleButtons(listOfNotNull(confirmButton, dismissButton))
        }
    }
}

/** Dentro il fumetto di [CanvasDialog]: i campi senza riquadro e i tasti a tutta fila. */
internal val LocalInBubble = staticCompositionLocalOf { false }

/**
 * La barra dei tasti del fumetto: uno o due, larghi uguali. Un posto che non disegna niente
 * (un tasto mostrato solo a volte) non lascia il buco: gli altri si allargano.
 */
@Composable
private fun BubbleButtons(slots: List<@Composable () -> Unit>) {
    Layout(
        content = { slots.forEach { slot -> Box { slot() } } },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
    ) { measurables, constraints ->
        val gap = 6.dp.roundToPx()
        val shown = measurables.filter { it.maxIntrinsicWidth(constraints.maxHeight.coerceAtMost(1000)) > 0 }
        if (shown.isEmpty()) return@Layout layout(constraints.maxWidth, 0) {}
        val each = ((constraints.maxWidth - gap * (shown.size - 1)) / shown.size).coerceAtLeast(0)
        val placed = shown.map { it.measure(androidx.compose.ui.unit.Constraints.fixedWidth(each)) }
        val hidden = measurables.filter { it !in shown }.map { it.measure(androidx.compose.ui.unit.Constraints.fixed(0, 0)) }
        val height = placed.maxOf { it.height }
        layout(constraints.maxWidth, height) {
            var x = 0
            placed.forEach { it.placeRelative(x, (height - it.height) / 2); x += each + gap }
            hidden.forEach { it.placeRelative(0, 0) }
        }
    }
}

/**
 * Il fondo di vetro di una finestra di dialogo, da mettere sul suo contenitore (con fondo trasparente).
 * Non può usare il vetro liquido della barra: la finestra è un'altra e non vede le pagine,
 * quindi chiede al sistema di sfocare quello che c'è dietro. Niente ombra, come per il resto del vetro.
 */
fun Modifier.glassDialog(shape: Shape): Modifier = composed {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val radius = with(LocalDensity.current) { Glass.BLUR.roundToPx() }
    var blurred by remember { mutableStateOf(false) }
    // Il velo scuro di partenza, da rimettere se la sfocatura si spegne.
    val baseDim = remember(window) { window?.attributes?.dimAmount ?: 0.6f }
    if (window != null && Build.VERSION.SDK_INT >= 31) {
        DisposableEffect(window, dark) {
            val listener = Consumer<Boolean> { on ->
                blurred = on
                window.blurBehind(on, radius, if (on) Glass.scrim(dark) else baseDim)
            }
            val manager = window.windowManager
            // Nei test e su qualche telefono il servizio non risponde: resta la finestra piena.
            val registered = runCatching {
                listener.accept(manager.isCrossWindowBlurEnabled)
                manager.addCrossWindowBlurEnabledListener(listener)
            }.isSuccess
            onDispose { if (registered) runCatching { manager.removeCrossWindowBlurEnabledListener(listener) } }
        }
    }
    val card = MaterialTheme.colorScheme.card
    // Stesso velo e stesso bordo del vetro della barra e dei fumetti ([Glass]).
    val rim = Glass.rim(dark, MaterialTheme.colorScheme.outlineVariant)
    this
        .clip(shape)
        .background(card.copy(alpha = if (blurred) Glass.tint(dark) else 1f))
        .border(1.dp, rim, shape)
}

private fun Window.blurBehind(on: Boolean, radius: Int, dim: Float) {
    if (Build.VERSION.SDK_INT < 31) return
    if (on) addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND) else clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
    attributes = attributes.apply {
        blurBehindRadius = if (on) radius else 0
        dimAmount = dim
    }
}
