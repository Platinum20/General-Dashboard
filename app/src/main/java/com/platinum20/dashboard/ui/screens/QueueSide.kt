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

/**
 * La coda di lato sul video a tutto schermo (Antonio 16 dic): niente tasto per aprirla, entra da destra quando
 * compaiono i tasti del video e se ne va con loro. Nessun velo: il video a sinistra resta tutto da toccare.
 */
internal object QueueSide {
    /** Distanza dal bordo destro, come le impostazioni del video. */
    val EDGE = 16.dp

    /** Quanto spazio prende a destra: i tasti del video si stringono nel resto. */
    val ROOM = VideoSettings.SIDE_WIDTH + EDGE

    /**
     * Si vede solo a tutto schermo, coi tasti a vista e nessun altro pannello aperto (rotella, fumetto, coda grande),
     * mai in picture-in-picture o con un errore sul video.
     */
    fun shown(fullscreen: Boolean, inPip: Boolean, controls: Boolean, otherPanel: Boolean, error: Boolean): Boolean =
        fullscreen && !inPip && controls && !otherPanel && !error
}

@Composable
internal fun QueueSidePanel(visible: Boolean) {
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(Motion.settle()) { it + it / 8 },
            exit = slideOutHorizontally(Motion.settle()) { it + it / 8 },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical))
                .padding(end = QueueSide.EDGE, top = 12.dp, bottom = 12.dp),
        ) {
            val queue by CanvasPlayer.queue.collectAsState()
            val upcoming = queue.upcoming
            Column(
                Modifier
                    .width(VideoSettings.SIDE_WIDTH)
                    .fillMaxHeight()
                    .glass(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.BUBBLE), overScrim = true)
                    // Ogni tocco sulla coda tiene a vista i tasti (e quindi lei); il tocco va comunque alle righe.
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
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                    // In cima "Coda · N dopo", e il tasto ∞ in alto a destra, come nel foglio in verticale.
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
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
                        PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
                    )
                }
            }
        }
    }
}
