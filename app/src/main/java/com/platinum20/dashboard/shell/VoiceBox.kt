package com.platinum20.dashboard.shell

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platinum20.dashboard.capture.Dictation
import com.platinum20.dashboard.capture.VoiceSlide
import com.platinum20.dashboard.ui.screens.COMPOSER_KEY_DP
import com.platinum20.dashboard.ui.screens.ComposerKey
import com.platinum20.dashboard.ui.screens.Springs
import kotlinx.coroutines.delay

/**
 * Il riquadro del vocale, come nell'app Claude: sopra le parole capite finora (a capo, fino a cinque righe), sotto
 * a sinistra la graffetta che trascinando diventa una ✕ rossiccia (butta), l'onda, a destra la freccia: toccata ferma il vocale
 * e mette le parole nel riquadro, da inviare a mano (Antonio, 1.636: il vocale non parte mai da solo).
 */
@Composable
internal fun VoiceBox(
    listening: Boolean,
    partial: String,
    level: Float,
    heardSound: Boolean,
    notice: String?,
    music: Boolean,
    onCancel: () -> Unit,
    onStop: () -> Unit,
    /** Da 0 a 1: quanto il dito è andato a sinistra (1 = lasciando si butta). */
    slide: Float = 0f,
    slidePx: Float = 0f,
    /** Il dito è ancora sulla freccia (non bloccato). */
    held: Boolean = false,
    /** Da 0 a 1: quanto il dito è salito verso il blocco. */
    lift: Float = 0f,
) {
    // Dopo due secondi di solo silenzio: "Nessun suono rilevato" invece di "Ti ascolto…".
    var silent by remember { mutableStateOf(false) }
    // Da quanto stai registrando, accanto all'onda (1.641, Antonio).
    var seconds by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    LaunchedEffect(listening) {
        seconds = 0
        while (listening) {
            delay(1_000)
            seconds += 1
        }
    }
    // Bloccato e zitto da qualche secondo (1.641, Antonio): si ferma da solo e il testo va nel riquadro.
    val stopNow by rememberUpdatedState(onStop)
    var quietSince by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    LaunchedEffect(partial, held, listening, music) {
        quietSince = System.currentTimeMillis()
        if (!held && listening && !music && partial.isNotBlank()) {
            delay(com.platinum20.dashboard.capture.CaptureMarks.SILENCE_MS)
            if (com.platinum20.dashboard.capture.CaptureMarks.autoStop(true, partial, System.currentTimeMillis() - quietSince)) stopNow()
        }
    }
    LaunchedEffect(listening, heardSound) {
        silent = false
        if (listening && !heardSound) {
            delay(2_000)
            silent = true
        }
    }
    // Le misure del volume, la più nuova a destra: l'onda entra da destra e cresce verso sinistra (1.637).
    val bars = remember { mutableStateListOf<Float>() }
    val currentLevel by rememberUpdatedState(level)
    LaunchedEffect(listening) {
        bars.clear()
        while (listening) {
            bars.add(currentLevel)
            if (bars.size > BAR_MAX) bars.removeAt(0)
            delay(70)
        }
        bars.clear()
    }
    val shown = when {
        !listening && notice != null -> notice
        partial.isNotBlank() -> partial
        silent -> Dictation.NO_SOUND
        else -> "Ti ascolto…"
    }
    Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 18.dp, bottom = 10.dp)) {
        val quiet = shown == Dictation.NO_SOUND || shown == "Ti ascolto…" 
        // Gli aiuti dei gesti si muovono invece di scrivere (Antonio, 1.637, B): un'onda lenta che ripete la strada.
        val hintMove = androidx.compose.animation.core.rememberInfiniteTransition(label = "aiuti")
        val hintPhase by hintMove.animateFloat(
            0f, 1f,
            androidx.compose.animation.core.infiniteRepeatable(tween<Float>(1_100), androidx.compose.animation.core.RepeatMode.Restart),
            label = "fase",
        )
        val showHints = held && listening && !music
        // Bloccato (1.639, Antonio: "mostrami che l'ho fatto"): il lucchetto si chiude, diventa blu pieno e resta lì.
        val locked = !held && listening && !music
        val lockPop by androidx.compose.animation.core.animateFloatAsState(
            if (locked) 1f else 0f,
            androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 500f),
            label = "lucchetto",
        )
        val showLock = showHints || locked
        Box(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
            Text(
                shown,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 26.sp),
                color = if (quiet) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 5,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = if (showLock) 52.dp else 12.dp, bottom = 12.dp)
                    .heightIn(min = if (showLock) 52.dp else 0.dp).animateContentSize(Springs.snappy()),
            )
            if (locked) Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 6.dp)
                    .width(COMPOSER_KEY_DP.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .graphicsLayer { scaleX = 0.6f + 0.4f * lockPop; scaleY = 0.6f + 0.4f * lockPop; alpha = lockPop.coerceIn(0f, 1f) }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Bloccato: puoi togliere il dito", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(17.dp))
                }
            }
            // Il lucchetto dentro il riquadro, subito sopra il microfono: la freccia sale piano e dice "tira su".
            if (showHints) Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .width(COMPOSER_KEY_DP.dp)
                    .graphicsLayer { translationY = -lift * 10.dp.toPx() },
            ) {
                val tint = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.primary, lift)
                Icon(Icons.Rounded.LockOpen, contentDescription = "Tira su per bloccare", tint = tint, modifier = Modifier.size(18.dp))
                Icon(
                    Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp).graphicsLayer {
                        translationY = -4.dp.toPx() * hintPhase
                        alpha = 1f - 0.6f * hintPhase
                    },
                )
            }
        }
        if (listening) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            // Mentre registri la graffetta è una ✕ (Antonio, 1.637): trascinando a sinistra cresce e si fa rossiccia, lasciando
            // butta l'audio; un tocco butta.
            Box(Modifier.graphicsLayer { val sc = 1f + 0.2f * slide; scaleX = sc; scaleY = sc }) {
                ComposerKey(Icons.Rounded.Close, "Butta il vocale", danger = slide * 0.65f, onClick = onCancel)
            }
            if (!music) Text(
                VoiceSlide.clock(seconds),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 10.dp),
            )
            val barColor = MaterialTheme.colorScheme.primary
            // Accanto alla ✕ tre ‹ che si accendono una dopo l'altra verso sinistra: "scorri per annullare". L'onda, che
            // entra da destra, quando si è parlato abbastanza ci arriva sopra e le copre.
            Box(Modifier.weight(1f).height(26.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                if (showHints) Row(
                    modifier = Modifier.fillMaxWidth().drawWithContent {
                        val cover = VoiceSlide.waveStart(size.width, bars.size, BAR_W_DP.dp.toPx(), BAR_GAP_DP.dp.toPx()) - BAR_GAP_DP.dp.toPx() * 2
                        if (cover > 0f) clipRect(right = cover) { this@drawWithContent.drawContent() }
                    },
                ) {
                    repeat(3) { i ->
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = if (i == 0) "Scorri a sinistra per annullare" else null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp).graphicsLayer { alpha = VoiceSlide.chevronAlpha(i, hintPhase) },
                        )
                    }
                }
                Canvas(Modifier.fillMaxSize()) {
                    val w = BAR_W_DP.dp.toPx()
                    val gap = BAR_GAP_DP.dp.toPx()
                    val n = bars.size
                    bars.forEachIndexed { i, v ->
                        val x = size.width - (n - i) * (w + gap) + gap
                        if (x < 0f) return@forEachIndexed
                        val h = (size.height * (0.14f + 0.86f * v)).coerceAtMost(size.height)
                        drawRoundRect(
                            color = barColor.copy(alpha = 0.35f + 0.65f * v),
                            topLeft = Offset(x, (size.height - h) / 2),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(w / 2, w / 2),
                        )
                    }
                }
            }
            // La canzone si riconosce da sola: niente freccia.
            if (!music) Box(
                Modifier.graphicsLayer {
                    // Sotto il dito: segue un poco a sinistra e sale verso il blocco.
                    translationX = slidePx * 0.25f
                    translationY = -lift * 14.dp.toPx()
                },
            ) {
                // Col dito sopra è il microfono (il + diventato vocale); bloccato è la freccia: toccata mette le parole nel testo.
                ComposerKey(if (held) Icons.Rounded.Mic else Icons.Rounded.ArrowUpward, "Metti nel testo", main = true, onClick = onStop)
            }
        }
    }
}

/** L'onda: barrette sottili, fino a riempire la riga. */
private const val BAR_MAX = 90
private const val BAR_W_DP = 3f
private const val BAR_GAP_DP = 3f
