package com.platinum20.dashboard.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.media.CanvasPlayer
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * La coda sul video a tutto schermo (Antonio 21 dic): coi tasti a vista spunta a destra solo la linguetta, come la
 * cima del foglio in verticale; trascinata verso sinistra (o toccata) tira fuori la coda, che segue il dito.
 * Chiusa, la linguetta se ne va coi tasti. Nessun velo: il video resta tutto da toccare.
 */
internal object QueueSide {
    /** Distanza dal bordo destro, come le impostazioni del video. */
    val EDGE = 16.dp

    /** Larghezza della linguetta che spunta (la coda chiusa). */
    val TAB = 28.dp

    /** Quanto spazio prende a destra la coda aperta: i tasti del video si stringono nel resto. */
    val ROOM = VideoSettings.SIDE_WIDTH + EDGE

    /** Quanto ne prende la sola linguetta. */
    val TAB_ROOM = TAB + EDGE

    /**
     * La linguetta si vede solo a tutto schermo, coi tasti a vista e nessun altro pannello aperto (rotella,
     * fumetto, coda grande), mai in picture-in-picture o con un errore sul video.
     */
    fun shown(fullscreen: Boolean, inPip: Boolean, controls: Boolean, otherPanel: Boolean, error: Boolean): Boolean =
        fullscreen && !inPip && controls && !otherPanel && !error

    /**
     * Lasciata a [offset] px dalla posizione aperta (0 = aperta, [hidden] = solo la linguetta) con velocità
     * [velocity] (px/s, positiva = verso destra): true se resta aperta. Uno scatto decide, se no conta la metà.
     */
    fun staysOpen(offset: Float, velocity: Float, hidden: Float): Boolean = QueueDrawer.staysOpen(offset, velocity, hidden)
}

@Composable
internal fun QueueSidePanel(visible: Boolean) {
    androidx.activity.compose.BackHandler(enabled = QueueOpen.sideOpen) { QueueOpen.sideOpen = false }
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible || QueueOpen.sideOpen,
            enter = slideInHorizontally(Motion.settle()) { it + it / 8 },
            exit = slideOutHorizontally(Motion.settle()) { it + it / 8 },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical))
                .padding(end = QueueSide.EDGE, top = 12.dp, bottom = 12.dp),
        ) {
            val queue by CanvasPlayer.queue.collectAsState()
            val upcoming = queue.upcoming
            val density = LocalDensity.current
            val hidden = with(density) { (VideoSettings.SIDE_WIDTH - QueueSide.TAB).toPx() }
            val open = QueueOpen.sideOpen
            val isOpen by rememberUpdatedState(open)
            val x = remember { Animatable(if (open) 0f else hidden) }
            val scope = rememberCoroutineScope()
            val view = LocalView.current
            // Aperta o chiusa da fuori (tocco sul video, Indietro): va lì da sola, se non ci sta già andando.
            LaunchedEffect(open, hidden) {
                val target = if (open) 0f else hidden
                if (x.targetValue != target || (!x.isRunning && x.value != target)) x.animateTo(target, Motion.settle())
            }
            val tracker = remember { VelocityTracker() }
            Row(
                Modifier
                    .width(VideoSettings.SIDE_WIDTH)
                    .fillMaxHeight()
                    .offset { IntOffset(x.value.roundToInt(), 0) }
                    .glass(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.BUBBLE), overScrim = true)
                    // Ogni tocco sulla coda tiene a vista i tasti; il tocco va comunque alle righe.
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            QueueOpen.poke++
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.any { it.pressed }) QueueOpen.poke++
                            } while (event.changes.any { it.pressed })
                        }
                    },
            ) {
                // La linguetta: si trascina a destra e a sinistra; un tocco apre o chiude.
                Box(
                    Modifier
                        .width(QueueSide.TAB)
                        .fillMaxHeight()
                        .pointerInput(hidden) {
                            detectTapGestures {
                                view.haptic(Haptic.SNAP)
                                QueueOpen.sideOpen = !isOpen
                            }
                        }
                        .pointerInput(hidden) {
                            detectHorizontalDragGestures(
                                onDragStart = { tracker.resetTracking() },
                                onDragEnd = {
                                    val v = tracker.calculateVelocity().x
                                    val stay = QueueSide.staysOpen(x.value, v, hidden)
                                    view.haptic(Haptic.SNAP)
                                    scope.launch { x.animateTo(if (stay) 0f else hidden, Motion.gesture(), initialVelocity = v) }
                                    QueueOpen.sideOpen = stay
                                },
                                onDragCancel = { scope.launch { x.animateTo(if (isOpen) 0f else hidden, Motion.gesture()) } },
                            ) { change, amount ->
                                change.consume()
                                // Si misura sullo schermo, non sulla coda che si sposta col dito.
                                tracker.addPosition(change.uptimeMillis, Offset(change.position.x + x.value, change.position.y))
                                scope.launch { x.snapTo((x.value + amount).coerceIn(0f, hidden)) }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(width = 4.dp, height = 36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
                    )
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                        // In cima "Coda · N dopo", e il tasto ∞ in alto a destra, come nel foglio in verticale.
                        Row(
                            Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                                Text("Coda", style = MaterialTheme.typography.headlineSmall)
                                QueueLook.count(upcoming.size, upcoming.sumOf { it.item.durationMs.coerceAtLeast(0) })?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        modifier = Modifier.padding(start = 10.dp, bottom = 2.dp),
                                    )
                                }
                            }
                            ContinueKey()
                        }
                        QueueList(
                            queue.now,
                            upcoming,
                            Modifier.fillMaxWidth().weight(1f),
                            PaddingValues(start = 0.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
                        )
                    }
                }
            }
        }
    }
}
