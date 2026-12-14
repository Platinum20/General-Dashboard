package com.platinum20.dashboard.shell

import android.graphics.Color
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.capture.CaptureComposer
import com.platinum20.dashboard.capture.CaptureTargets
import com.platinum20.dashboard.capture.VoiceSlide
import com.platinum20.dashboard.capture.captureTarget
import com.platinum20.dashboard.ui.screens.COMPOSER_KEY_DP
import com.platinum20.dashboard.ui.screens.CaptureComposerInput
import com.platinum20.dashboard.ui.screens.Haptic
import com.platinum20.dashboard.ui.screens.Motion
import com.platinum20.dashboard.ui.screens.Springs
import com.platinum20.dashboard.ui.screens.glass
import com.platinum20.dashboard.ui.screens.rememberHaptic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * La barra in basso: solo il + (tocco = riquadro per scrivere, tenuto = vocale, su = bloccato, sinistra = butta).
 * I gesti li legge tutta la barra; chi fa cosa sta in PlusVoice.kt, il riquadro del vocale in VoiceBox.kt.
 */

/**
 * In basso solo il + (1.634, Antonio: "lasciamo solo la Home"): niente più pillola delle sezioni. Toccandolo il + si
 * allunga verso sinistra e diventa il riquadro per scrivere, come nell'app Claude; tenendolo premuto diventa il vocale
 * a mani libere (le parole compaiono scritte, poi ✕ butta, ■ ferma e lascia correggere, Invia salva). Finito, il
 * riquadro rientra nel +.
 */
@Composable
internal fun CanvasNavBar(
    onPlus: () -> Unit,
    listening: Boolean,
    level: Float,
    partial: String,
    /** Dito tenuto sul +: true se la dettatura è partita (resta accesa senza dito). */
    onHoldStart: () -> Boolean,
    /** Il vocale finito (dito sollevato o freccia toccata): le parole vanno nel riquadro, mai inviate da sole. */
    onVoiceStop: () -> Unit,
    onCancelDictation: () -> Unit,
    heardSound: Boolean,
    notice: String?,
    /** Sta ascoltando la musica per riconoscerla, non la voce. */
    music: Boolean,
    /** Il + toccato: il riquadro per scrivere è aperto. */
    composing: Boolean,
    onSend: () -> Unit,
    /** La freccia toccata col riquadro vuoto: detta a mani libere. */
    onMic: () -> Unit,
    /** Il riquadro non ha ancora testo (la freccia allora detta invece di inviare). */
    composeEmpty: Boolean,
) {
    val haptic = rememberHaptic()
    // Mentre si scrive il riquadro sale con la tastiera.
    val insets = if (composing) WindowInsets.navigationBars.union(WindowInsets.ime) else WindowInsets.navigationBars
    val barMode = when {
        listening || notice != null -> BAR_VOICE
        composing -> BAR_WRITE
        else -> BAR_PLUS
    }
    // Un tasto solo (1.636, Antonio): il + toccato apre il riquadro e diventa la freccia (aperto: invia), tenuto = vocale
    // (diventa il microfono), su = bloccato a mani libere, a sinistra = la graffetta diventa una ✕ rossiccia e butta l'audio.
    var voiceDrag by remember { mutableFloatStateOf(0f) }
    var voiceHeld by remember { mutableStateOf(false) }
    var voiceLift by remember { mutableFloatStateOf(0f) }
    val barOrigin = remember { FloatArray(2) }
    val plusMorph = remember { androidx.compose.animation.core.Animatable(0f) }
    val plusPop = remember { androidx.compose.animation.core.Animatable(1f) }
    val morphScope = androidx.compose.runtime.rememberCoroutineScope()
    // Chiudendo si fa il contrario (1.641, Antonio): la bolla rientra nella freccia e la freccia torna +. Dopo un invio
    // il + fa un piccolo salto con un colpetto: "salvato".
    val lastMode = remember { intArrayOf(barMode) }
    val justSent = remember { booleanArrayOf(false) }
    LaunchedEffect(barMode) {
        val was = lastMode[0]
        lastMode[0] = barMode
        if (barMode == BAR_PLUS && was == BAR_WRITE) {
            plusMorph.snapTo(1f)
            delay(140)
            plusMorph.animateTo(0f, tween(PLUS_MORPH_MS + 60))
            if (justSent[0]) {
                justSent[0] = false
                haptic(Haptic.TICK)
                plusPop.animateTo(1.18f, tween(110))
                plusPop.animateTo(1f, Motion.lively())
            }
        }
    }
    val density = LocalDensity.current
    val cancelAt = with(density) { VOICE_CANCEL_DP.dp.toPx() }
    val lockAt = with(density) { VOICE_LOCK_DP.dp.toPx() }
    val keyPx = with(density) { 64.dp.toPx() }
    val mode by rememberUpdatedState(barMode)
    val isListening by rememberUpdatedState(listening)
    val isMusic by rememberUpdatedState(music)
    val tap by rememberUpdatedState(onPlus)
    val holdStart by rememberUpdatedState(onHoldStart)
    val cancelVoice by rememberUpdatedState(onCancelDictation)
    val stopVoice by rememberUpdatedState(onVoiceStop)
    val send by rememberUpdatedState(onSend)
    val mic by rememberUpdatedState(onMic)
    val empty by rememberUpdatedState(composeEmpty)
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(insets)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp)
            // Dove sta il riquadro sullo schermo: partito il vocale la tastiera si chiude e il riquadro scende sotto il
            // dito; i gesti si misurano sullo schermo, se no quel salto sembrava un "su" e lo bloccava subito (1.637).
            .onGloballyPositioned { val p = it.positionInWindow(); barOrigin[0] = p.x; barOrigin[1] = p.y }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startX = down.position.x + barOrigin[0]
                    val startY = down.position.y + barOrigin[1]
                    // La freccia sta sempre nell'angolo in basso a destra, chiusa o dentro il riquadro.
                    val inCorner = down.position.x > size.width - keyPx && down.position.y > size.height - keyPx
                    val onArrow = (mode == BAR_PLUS || mode == BAR_WRITE) && inCorner
                    val onVoice = mode == BAR_VOICE && isListening && !isMusic
                    if (!onArrow && !onVoice) return@awaitEachGesture
                    var holding = false
                    if (onArrow) {
                        // Fino al tempo del tocco lungo: un tocco, oppure tenuta/trascinata = il vocale.
                        var outcome = PRESS_HOLD
                        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            while (outcome == PRESS_HOLD) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                outcome = when {
                                    change == null -> PRESS_CANCEL
                                    !change.pressed -> if (change.isConsumed) PRESS_CANCEL else PRESS_TAP
                                    (change.position - down.position).getDistance() > viewConfiguration.touchSlop * 2.5f -> PRESS_DRAG
                                    else -> PRESS_HOLD
                                }
                            }
                        }
                        when {
                            isMusic || outcome == PRESS_CANCEL -> return@awaitEachGesture
                            outcome == PRESS_TAP -> {
                                haptic(Haptic.TICK)
                                when {
                                    // Prima il + ruota e diventa la freccia, poi la bolla le cresce attorno (1.639, Antonio).
                                    mode == BAR_PLUS -> morphScope.launch {
                                        plusMorph.animateTo(1f, tween(PLUS_MORPH_MS))
                                        tap()
                                        delay(400)
                                        plusMorph.snapTo(0f)
                                    }
                                    empty -> mic()
                                    else -> { justSent[0] = true; send() }
                                }
                                return@awaitEachGesture
                            }
                            !holdStart() -> return@awaitEachGesture
                            else -> { haptic(Haptic.CONFIRM); holding = true; voiceHeld = true }
                        }
                    }
                    // Il dito segue: su oltre la soglia si blocca, a sinistra oltre la soglia lasciando si butta.
                    var cancel = false
                    var locked = !holding
                    var moved = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val dx = change.position.x + barOrigin[0] - startX
                        val dy = change.position.y + barOrigin[1] - startY
                        if (!moved && kotlin.math.hypot(dx, dy) > viewConfiguration.touchSlop) moved = true
                        if (!moved) continue
                        if (!locked) {
                            voiceLift = (-dy / lockAt).coerceIn(0f, 1f)
                            if (VoiceSlide.locks(dy, lockAt)) {
                                locked = true
                                voiceHeld = false
                                voiceLift = 0f
                                haptic(Haptic.CONFIRM)
                            }
                        }
                        voiceDrag = dx.coerceAtMost(0f)
                        val now = VoiceSlide.cancels(dx, cancelAt)
                        if (now != cancel) {
                            cancel = now
                            haptic(if (now) Haptic.THRESHOLD else Haptic.TICK)
                        }
                        change.consume()
                    }
                    voiceDrag = 0f
                    voiceLift = 0f
                    voiceHeld = false
                    when {
                        cancel -> { haptic(Haptic.CONFIRM); cancelVoice() }
                        // Dito sollevato senza bloccare: il vocale finisce e le parole vanno nel riquadro.
                        holding && !locked -> { haptic(Haptic.TICK); stopVoice() }
                    }
                }
            },
        contentAlignment = Alignment.BottomEnd,
    ) {
        // La pillola della pagina (Agenda: «Oggi ↑») al centro della riga del +, solo col + chiuso. Sta dentro la barra
        // perché la barra è larga tutto lo schermo: disegnata dalla pagina il tocco finiva alla barra (Antonio, 2 dic).
        val pill = com.platinum20.dashboard.ui.screens.BarPill.shown
        androidx.compose.animation.AnimatedVisibility(
            visible = pill != null && barMode == BAR_PLUS && !listening,
            enter = fadeIn(Motion.settle()) + androidx.compose.animation.scaleIn(Motion.lively(), initialScale = 0.9f),
            exit = fadeOut(Motion.settle()),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            var last by remember { mutableStateOf(pill) }
            if (pill != null) last = pill
            Box(Modifier.height(COMPOSER_KEY_DP.dp), contentAlignment = Alignment.Center) {
                last?.let { p -> com.platinum20.dashboard.ui.screens.AgendaPill(p.text) { p.onClick() } }
            }
        }
        AnimatedContent(
            targetState = barMode,
            transitionSpec = {
                // Il riquadro nasce dal + e ci rientra: cresce verso sinistra e verso l'alto dall'angolo in basso a destra.
                // Dal + al riquadro la freccia resta dov'è: niente dissolvenza, la bolla le cresce attorno (il resto compare
                // da solo dentro il riquadro).
                val fromPlus = initialState == BAR_PLUS && targetState == BAR_WRITE
                val toPlus = initialState == BAR_WRITE && targetState == BAR_PLUS
                (if (fromPlus) EnterTransition.None togetherWith fadeOut(tween(60))
                else if (toPlus) EnterTransition.None togetherWith fadeOut(tween(140))
                else fadeIn(tween(160, delayMillis = 50)) togetherWith fadeOut(tween(90)))
                    .using(SizeTransform(clip = true) { _, _ -> Springs.snappy() })
            },
            contentAlignment = Alignment.BottomEnd,
            label = "plusMorph",
        ) { mode ->
            when (mode) {
                BAR_PLUS -> PlusButton(onPlus = onPlus, onHoldStart = onHoldStart, morph = plusMorph.value, pop = plusPop.value)
                else -> {
                    val shape = RoundedCornerShape(28.dp)
                    // Tirata giù la bolla si chiude e il testo resta come bozza (1.641, Antonio).
                    val pullDown = remember { androidx.compose.animation.core.Animatable(0f) }
                    val closeAt = with(density) { COMPOSER_PULL_DP.dp.toPx() }
                    val dragScope = androidx.compose.runtime.rememberCoroutineScope()
                    val dragState = androidx.compose.foundation.gestures.rememberDraggableState { d ->
                        dragScope.launch { pullDown.snapTo((pullDown.value + d).coerceAtLeast(0f)) }
                    }
                    // Scrivendo, sopra il riquadro le cose che hai già (idea 11, 2026-11-26).
                    // Il riquadro prende prima il suo posto, la lista quello che avanza fino alla barra di stato (2026-12-02,
                    // Antonio: "è tutto schiacciato", la lista lunga stringeva i tasti e finiva sotto l'ora).
                    androidx.compose.foundation.layout.Column(Modifier.statusBarsPadding().padding(top = 8.dp)) {
                    if (mode == BAR_WRITE) com.platinum20.dashboard.ui.screens.CaptureMatches(Modifier.fillMaxWidth().weight(1f, fill = false))
                    Surface(
                        shape = shape,
                        color = androidx.compose.ui.graphics.Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationY = pullDown.value
                                alpha = 1f - (pullDown.value / (closeAt * 2.5f)).coerceIn(0f, 0.5f)
                            }
                            .then(
                                if (mode == BAR_WRITE) Modifier.draggable(
                                    dragState,
                                    androidx.compose.foundation.gestures.Orientation.Vertical,
                                    onDragStopped = {
                                        if (pullDown.value >= closeAt) { haptic(Haptic.TICK); CaptureComposer.close() }
                                        pullDown.animateTo(0f, Motion.lively())
                                    },
                                ) else Modifier,
                            )
                            .glass(shape),
                    ) {
                        if (mode == BAR_WRITE) CaptureComposerInput(Modifier.fillMaxWidth(), onSend = onSend)
                        else VoiceBox(
                            listening = listening,
                            partial = partial,
                            level = level,
                            heardSound = heardSound || music,
                            notice = notice,
                            music = music,
                            onCancel = { haptic(Haptic.TICK); onCancelDictation() },
                            onStop = { haptic(Haptic.TICK); onVoiceStop() },
                            slide = (-voiceDrag / cancelAt).coerceIn(0f, 1f),
                            slidePx = voiceDrag,
                            held = voiceHeld,
                            lift = voiceLift,
                        )
                    }
                    }
                }
            }
        }
    }
}

/** Il + tondo, l'unico dell'app (1.636). I gesti li legge il riquadro sopra, che resta anche quando diventa il vocale. */
@Composable
private fun PlusButton(onPlus: () -> Unit, onHoldStart: () -> Boolean, morph: Float = 0f, pop: Float = 1f) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(COMPOSER_KEY_DP.dp)
            .graphicsLayer { scaleX = pop; scaleY = pop }
            // Il pallino delle cose salvate atterra sul + (le schede non ci sono più).
            .captureTarget(CaptureTargets.HOME_TAB)
            .captureTarget(CaptureTargets.MEDIA_TAB)
            .captureTarget(CaptureTargets.NEWS_TAB),
    ) {
        Surface(
            shape = CircleShape,
            color = androidx.compose.ui.graphics.Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.fillMaxSize().glass(CircleShape, MaterialTheme.colorScheme.primary)
                .semantics {
                    contentDescription = "Aggiungi"
                    onClick(label = "Aggiungi") { onPlus(); true }
                    onLongClick(label = "Detta a voce") { onHoldStart() }
                },
        ) {
            // Toccato: il + gira e sfuma nella freccia, che resta lì quando la bolla le cresce attorno.
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(24.dp).graphicsLayer {
                    rotationZ = 90f * morph
                    alpha = 1f - morph
                })
                Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(24.dp).graphicsLayer {
                    rotationZ = -90f * (1f - morph)
                    alpha = morph
                })
            }
        }
    }
}

/** Quanto ci mette il + a diventare la freccia prima che si apra il riquadro. */
private const val PLUS_MORPH_MS = 170

/** Quanto tirare giù la bolla per chiuderla. */
private const val COMPOSER_PULL_DP = 70f

/** Quanto trascinare il dito sul vocale: a sinistra per buttarlo, in su per bloccarlo a mani libere. */
private const val VOICE_CANCEL_DP = 110f
private const val VOICE_LOCK_DP = 70f

// Cosa mostra il fondo dello schermo.
private const val BAR_PLUS = 0
private const val BAR_VOICE = 1
private const val BAR_WRITE = 2

// Come finisce la prima parte del gesto sul +.
private const val PRESS_HOLD = 0
private const val PRESS_TAP = 1
private const val PRESS_CANCEL = 2
private const val PRESS_DRAG = 3
