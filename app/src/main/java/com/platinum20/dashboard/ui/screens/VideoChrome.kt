package com.platinum20.dashboard.ui.screens

import com.platinum20.dashboard.capture.SavedLink
import com.platinum20.dashboard.capture.SavedLinks
import com.platinum20.dashboard.notes.NotesStore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.platinum20.dashboard.media.youtube.YtCommentActions
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.ui.graphics.vector.ImageVector
import com.platinum20.dashboard.media.youtube.YtFavorites
import com.platinum20.dashboard.media.youtube.YtVideo
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import org.json.JSONObject
import org.schabi.newpipe.extractor.Page
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.platinum20.dashboard.media.youtube.YtLive
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.platinum20.dashboard.media.youtube.YouTubeStore
import com.platinum20.dashboard.media.youtube.player.YtChapter
import com.platinum20.dashboard.media.youtube.player.YtComment
import com.platinum20.dashboard.media.youtube.player.YtNow
import com.platinum20.dashboard.media.youtube.player.YtPlayer
import com.platinum20.dashboard.media.youtube.player.YtResolver
import com.platinum20.dashboard.media.youtube.YtChannel
import com.platinum20.dashboard.media.youtube.player.YtStream
import com.platinum20.dashboard.media.youtube.player.YtText
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.withLink
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.media.youtube.SbSegment
import com.platinum20.dashboard.media.youtube.SbType
import com.platinum20.dashboard.media.youtube.SponsorBlock
import com.platinum20.dashboard.media.youtube.YtRatings
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.PersonAdd
import com.platinum20.dashboard.settings.AppSettings

import androidx.compose.foundation.layout.BoxScope

/**
 * I comandi sopra il video della pagina (riscritti da capo, 1.771): il video vero lo disegna [VideoStageLayer],
 * qui solo quello che gli sta sopra. Tocco = mostra/nasconde i tasti, doppio tocco a sinistra/destra = ∓10 s,
 * e UN solo gesto di trascinamento ([VideoSlide]): giù lo porta nel mini player (di lato non salta più nel video),
 * su apre lo schermo intero, a schermo intero su/giù è il volume e due dita riempiono lo schermo.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun BoxScope.VideoChrome(
    now: YtNow?,
    fullscreen: Boolean,
    inPip: Boolean,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onRetry: () -> Unit,
    /** Lasciato giù abbastanza: si torna indietro e il video vola nel mini player. */
    onDock: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var controls by remember { mutableStateOf(true) }
    var seekFlash by remember { mutableIntStateOf(0) }
    var flashKey by remember { mutableIntStateOf(0) }
    val playing = now?.playing == true
    val audio = remember { context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager }
    val maxLevel = remember { audio.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC) }
    var volume by remember { mutableStateOf(0f) }
    var volumeShown by remember { mutableStateOf(false) }
    var volumeDragging by remember { mutableStateOf(false) }
    var volumeKeys by remember { mutableIntStateOf(0) }
    val haptic = rememberHaptic()
    val density = LocalDensity.current
    val gestureTop by rememberUpdatedState(WindowInsets.systemGestures.getTop(density))
    val gestureBottom by rememberUpdatedState(WindowInsets.systemGestures.getBottom(density))
    val gestureLeft by rememberUpdatedState(WindowInsets.systemGestures.getLeft(density, androidx.compose.ui.unit.LayoutDirection.Ltr))
    val gestureRight by rememberUpdatedState(WindowInsets.systemGestures.getRight(density, androidx.compose.ui.unit.LayoutDirection.Ltr))
    // Scorrimento di lato sul video: dove si era quando è partito e dove si lascerà (null = nessuno).
    var swipeFrom by remember { mutableLongStateOf(0L) }
    var swipeAt by remember { mutableStateOf<Long?>(null) }
    var swipeDuration by remember { mutableLongStateOf(0L) }
    val isLive by rememberUpdatedState(now?.stream?.hlsUrl != null)
    val dock by rememberUpdatedState(onDock)
    val toggleFullscreen by rememberUpdatedState(onToggleFullscreen)
    // Pinch a schermo intero: true = il video riempie lo schermo (niente bande), con un avviso breve.
    var fill by rememberSaveable { mutableStateOf(false) }
    var fillHint by remember { mutableIntStateOf(0) }
    val zoomed = fill && fullscreen && !inPip
    androidx.compose.runtime.SideEffect { VideoStage.fill = zoomed }
    // A schermo intero i tasti del volume passano da qui: si vede la nostra barra, non quella di sistema.
    val keysActive = fullscreen && !inPip
    androidx.compose.runtime.DisposableEffect(keysActive) {
        FullscreenVolume.active = keysActive
        onDispose { FullscreenVolume.active = false }
    }
    LaunchedEffect(Unit) {
        FullscreenVolume.changes.collect {
            val stream = android.media.AudioManager.STREAM_MUSIC
            volume = if (maxLevel > 0) audio.getStreamVolume(stream) / maxLevel.toFloat() else 0f
            volumeShown = true
            volumeKeys++
        }
    }
    LaunchedEffect(volumeShown, volumeDragging, volumeKeys) {
        if (volumeShown && !volumeDragging) {
            delay(800)
            volumeShown = false
        }
    }
    // I comandi spariscono da soli dopo 3 secondi mentre il video va (non con un menu aperto).
    val menuOpen = ActionBubble.actions != null || VideoSettings.open || QueueOpen.open || QueueOpen.sideOpen
    // Un tocco sulla coda di lato conta come un tocco sui tasti: restano a vista, e lei con loro.
    val queuePoke = QueueOpen.poke
    LaunchedEffect(controls, playing, flashKey, menuOpen, queuePoke) {
        if (controls && playing && !menuOpen) {
            delay(3_000)
            controls = false
        }
    }
    LaunchedEffect(fillHint) {
        if (fillHint > 0) {
            delay(1_200)
            fillHint = 0
        }
    }
    LaunchedEffect(flashKey) {
        if (seekFlash != 0) {
            delay(900)
            seekFlash = 0
        }
    }

    // Dove sta il riquadro sulla finestra: il trascinamento giù si misura sullo schermo, perché il video scende col dito.
    val coords = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    fun root(p: Offset): Offset = coords[0]?.takeIf { it.isAttached }?.localToRoot(p) ?: p

    Box(
        Modifier
            .matchParentSize()
            .onGloballyPositioned { coords[0] = it }
            .pointerInput(inPip) {
                if (inPip) return@pointerInput
                detectTapGestures(
                    onTap = { offset ->
                        // Subito dopo un doppio tocco, ogni tocco dallo stesso lato aggiunge altri 10 s.
                        val forward = offset.x > size.width / 2
                        if (seekFlash != 0 && (seekFlash > 0) == forward) {
                            YtPlayer.seekBy(context, if (forward) 10_000 else -10_000)
                            seekFlash = SeekStack.next(seekFlash, forward)
                            flashKey++
                        } else if (QueueOpen.sideOpen) {
                            // Con la coda di lato aperta il primo tocco sul video la rimette via.
                            QueueOpen.sideOpen = false
                        } else controls = !controls
                    },
                    onDoubleTap = { offset ->
                        val forward = offset.x > size.width / 2
                        YtPlayer.seekBy(context, if (forward) 10_000 else -10_000)
                        seekFlash = SeekStack.next(seekFlash, forward)
                        flashKey++
                    },
                )
            }
            .pointerInput(fullscreen, inPip) {
                if (inPip) return@pointerInput
                val slop = viewConfiguration.touchSlop
                val deadZone = 40.dp.toPx()
                // Bordi: i gesti di sistema più un margine, così tendina, chiusura e Indietro non toccano il video.
                val edgeY = 32.dp.toPx()
                val edgeX = 24.dp.toPx()
                val stream = android.media.AudioManager.STREAM_MUSIC
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val start = root(down.position)
                    val upright = VideoSwipe.volumeCanStart(down.position.y, h, gestureTop + edgeY, gestureBottom + edgeY)
                    // Niente più trascinare di lato per andare avanti e indietro (Antonio 2026-12-15): solo doppio tocco e barra.
                    val seekOk = false
                    val volumeOk = fullscreen && upright
                    var kind = VideoSlide.Kind.WAIT
                    var zoom = 1f
                    var pinched = false
                    var anchor = Offset.Zero
                    var level = 0
                    val tracker = VelocityTracker()
                    var travelled = 0f
                    var lifted = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val fingers = event.changes.count { it.pressed }
                            // Due dita a schermo intero: pinch per riempire o adattare; niente altro intanto.
                            if (fingers >= 2) {
                                if (!fullscreen || (kind != VideoSlide.Kind.WAIT && !pinched)) break
                                pinched = true
                                zoom *= event.calculateZoom()
                                VideoSwipe.pinchFill(zoom, fill)?.let {
                                    if (it != fill) {
                                        fill = it
                                        fillHint++
                                    }
                                }
                                event.changes.forEach { it.consume() }
                                continue
                            }
                            if (pinched) {
                                if (fingers == 0) break
                                continue
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                lifted = true
                                break
                            }
                            val at = root(change.position)
                            if (kind == VideoSlide.Kind.WAIT) {
                                if (change.isConsumed) break
                                val d = at - start
                                kind = VideoSlide.decide(d.x, d.y, fullscreen, seekOk, volumeOk, slop, deadZone)
                                when (kind) {
                                    VideoSlide.Kind.WAIT -> continue
                                    VideoSlide.Kind.IGNORE -> break
                                    VideoSlide.Kind.SEEK -> {
                                        val p = YtPlayer.current() ?: break
                                        val duration = p.duration.takeIf { it > 0 } ?: break
                                        swipeFrom = p.currentPosition.coerceAtLeast(0)
                                        swipeDuration = duration
                                        swipeAt = swipeFrom
                                        // Si vede la barra del tempo: il pallino e l'anteprima si muovono lì.
                                        controls = true
                                    }
                                    VideoSlide.Kind.VOLUME -> {
                                        level = audio.getStreamVolume(stream)
                                        volume = if (maxLevel > 0) level / maxLevel.toFloat() else 0f
                                        volumeShown = true
                                        volumeDragging = true
                                    }
                                    VideoSlide.Kind.PULL -> tracker.resetTracking()
                                }
                                // Si conta da qui: niente salto iniziale.
                                anchor = at
                            }
                            change.consume()
                            when (kind) {
                                VideoSlide.Kind.SEEK -> {
                                    val before = swipeAt ?: swipeFrom
                                    val target = SeekSwipe.target(swipeFrom, at.x - anchor.x, w, swipeDuration)
                                    if (SeekSwipe.ticks(before, target, swipeDuration)) haptic(Haptic.TICK)
                                    swipeAt = target
                                }
                                VideoSlide.Kind.VOLUME -> {
                                    val start0 = (volume * maxLevel).roundToInt()
                                    val next = VideoSwipe.volumeAfter(level, maxLevel, anchor.y - at.y, h)
                                    if (next != start0) {
                                        audio.setStreamVolume(stream, next, 0)
                                        // Una piccola vibrazione a ogni tacca.
                                        haptic(Haptic.TICK)
                                    }
                                    volume = if (maxLevel > 0) next / maxLevel.toFloat() else 0f
                                }
                                VideoSlide.Kind.PULL -> {
                                    travelled = at.y - anchor.y
                                    tracker.addPosition(change.uptimeMillis, Offset(0f, travelled))
                                    VideoStage.pull = travelled.coerceAtLeast(0f)
                                }
                                else -> Unit
                            }
                        }
                    } finally {
                        when (kind) {
                            VideoSlide.Kind.SEEK -> {
                                val target = swipeAt
                                if (lifted && target != null && target != swipeFrom) YtPlayer.seekTo(context, target)
                                swipeAt = null
                                // I comandi restano ancora 3 secondi dopo il salto, poi spariscono da soli.
                                flashKey++
                            }
                            VideoSlide.Kind.VOLUME -> volumeDragging = false
                            VideoSlide.Kind.PULL -> {
                                val velocity = if (lifted) tracker.calculateVelocity().y else 0f
                                when {
                                    // Swipe su: il video si apre a schermo intero, la pagina resta dov'è.
                                    lifted && VideoSwipe.opensFullscreen(travelled, velocity, 48.dp.toPx()) -> {
                                        VideoStage.pull = 0f
                                        toggleFullscreen()
                                    }
                                    lifted && VideoSlide.docks(VideoStage.pull, VideoStage.screenHeight, velocity) -> dock()
                                    else -> scope.launch {
                                        androidx.compose.animation.core.animate(VideoStage.pull, 0f, animationSpec = Motion.gesture()) { v, _ -> VideoStage.pull = v }
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            },
    ) {
        val error = now?.error
        val upcoming = now?.upcoming
        when {
            upcoming != null -> PremiereWait(
                upcoming,
                videoId = YtResolver.videoId(now.link).orEmpty(),
                title = com.platinum20.dashboard.media.CanvasPlayer.now.value?.item?.title.orEmpty(),
                onRetry = onRetry,
            )
            // La stessa riga di stato di ogni errore, nel riquadro del video.
            error != null -> StatusRow(error, warn = true, action = "Riprova", onAction = onRetry, modifier = Modifier.align(Alignment.Center).padding(horizontal = 8.dp))
        }

        // Salto lento a caricare: solo il punto che pulsa sopra il fotogramma fermo (dopo un attimo, così
        // i salti veloci non fanno lampeggiare nulla). Al primo caricamento c'è la miniatura dello strato.
        val seeking = now != null && now.loading && now.stream != null && error == null && upcoming == null
        var slowSeek by remember { mutableStateOf(false) }
        LaunchedEffect(seeking) {
            slowSeek = false
            if (seeking) {
                delay(400)
                slowSeek = true
            }
        }
        if (slowSeek && seeking && swipeAt == null) LoadingPulse(Modifier.align(Alignment.Center), color = Color.White)

        // Il segno del doppio tocco sul lato toccato: i secondi sommati (+10, +20, …), solo il testo con un'ombra.
        if (seekFlash != 0) {
            Box(
                Modifier
                    .align(if (seekFlash > 0) Alignment.CenterEnd else Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(0.35f),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (seekFlash > 0) "+$seekFlash s" else "−${-seekFlash} s", color = Color.White, style = MaterialTheme.typography.titleMedium.copy(shadow = SeekSwipe.textShadow))
            }
        }

        // SponsorBlock: il tasto per saltare il segmento (o andare al momento clou), anche a comandi nascosti.
        // A tutto schermo coi tasti a vista spunta a destra la linguetta della coda (QueueSidePanel) e se ne va con loro.
        val sideQueue = QueueSide.shown(
            fullscreen = fullscreen,
            inPip = inPip,
            controls = controls || swipeAt != null,
            otherPanel = ActionBubble.actions != null || VideoSettings.open || QueueOpen.open,
            error = error != null,
        )
        androidx.compose.runtime.SideEffect { QueueOpen.side = sideQueue }
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { QueueOpen.side = false; QueueOpen.sideOpen = false } }
        // I tasti si stringono nel posto che resta a sinistra: poco con la sola linguetta, di più con la coda fuori.
        val sideRoom by androidx.compose.animation.core.animateDpAsState(
            when {
                QueueOpen.sideOpen && fullscreen -> QueueSide.ROOM
                sideQueue -> QueueSide.TAB_ROOM
                else -> 0.dp
            },
            Motion.settle(), label = "sideQueue",
        )
        val endInset = if (fullscreen) WindowInsets.safeDrawing.asPaddingValues().calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) else 0.dp
        val buttonsEnd = if (sideRoom > 0.dp) sideRoom + endInset else 0.dp

        if (!inPip && error == null) SponsorSkipButton(Modifier.align(Alignment.BottomEnd).padding(end = 12.dp + buttonsEnd, bottom = 64.dp))

        // L'avviso del pinch, in alto al centro: per un attimo dice cosa è cambiato.
        AnimatedVisibility(
            visible = fillHint > 0 && fullscreen && !inPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 28.dp),
        ) {
            Text(
                if (fill) "Riempi lo schermo" else "Adatta",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }

        // L'indicatore del volume: una barra verticale tutta a sinistra, col dito o coi tasti.
        AnimatedVisibility(
            visible = volumeShown && fullscreen && !inPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp),
        ) {
            VolumeMeter(volume, maxLevel)
        }

        AnimatedVisibility(visible = (controls || swipeAt != null) && !inPip && error == null, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.matchParentSize()) {
            VideoButtons(
                now = now,
                playing = playing,
                fullscreen = fullscreen,
                swipeAt = swipeAt,
                endRoom = buttonsEnd,
                onBack = onBack,
                onToggleFullscreen = onToggleFullscreen,
                onInteract = { flashKey++ },
            )
        }
    }
}

/** La barra del volume a schermo intero: in cima la tacca, sotto l'icona. */
@Composable
private fun VolumeMeter(volume: Float, maxLevel: Int) {
    Column(
        Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            Text(VideoSwipe.volumeStep(volume, maxLevel).toString(), color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.width(4.dp).height(140.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f))) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(volume.coerceIn(0f, 1f)).background(Color.White))
        }
        Spacer(Modifier.height(10.dp))
        Icon(
            if (volume <= 0f) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
            contentDescription = "Volume",
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** I tasti sopra il video (comparsi col tocco): indietro, rotella e coda, indietro · play · avanti, la barra del tempo. */
@Composable
private fun VideoButtons(
    now: YtNow?,
    playing: Boolean,
    fullscreen: Boolean,
    swipeAt: Long?,
    /** Il posto a destra preso dalla coda di lato: i tasti stanno nel resto. */
    endRoom: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onInteract: () -> Unit,
) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f))) {
      Box(Modifier.fillMaxSize().padding(end = endRoom)) {
        Row(Modifier.align(Alignment.TopStart).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            // A tutto schermo la freccia esce dal tutto schermo; altrimenti dice dove si torna.
            if (fullscreen) IconButton(onClick = onToggleFullscreen) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = Says.FULLSCREEN_EXIT, tint = Color.White)
            } else BackArrow(onBack, tint = Color.White)
            if (fullscreen) {
                Text(
                    now?.stream?.title.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
        // In alto a destra la rotella (qualità, velocità, sottotitoli, ripeti). Niente tasto coda: in verticale spunta
        // in fondo alla pagina, a tutto schermo la linguetta a destra si trascina fuori (Antonio 16 e 21 dic).
        Row(Modifier.align(Alignment.TopEnd).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (now?.stream != null) {
                IconButton(onClick = { onInteract(); VideoSettings.open = true }) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Impostazioni del video", tint = Color.White)
                }
            }
        }
        // Indietro · play · avanti nello stesso ordine del player della musica; il doppio tocco sui lati resta il salto di 10 s.
        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            IconButton(onClick = { com.platinum20.dashboard.media.Playback.previous(); onInteract() }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = Says.PREVIOUS, tint = Color.White, modifier = Modifier.size(34.dp))
            }
            IconButton(onClick = { YtPlayer.toggle(context); onInteract() }, modifier = Modifier.size(72.dp)) {
                Icon(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (playing) "Pausa" else "Riproduci",
                    tint = Color.White,
                    modifier = Modifier.size(52.dp),
                )
            }
            IconButton(onClick = { com.platinum20.dashboard.media.Playback.next(); onInteract() }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Filled.SkipNext, contentDescription = Says.NEXT, tint = Color.White, modifier = Modifier.size(34.dp))
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 12.dp)) {
            TimeBar(
                live = now?.stream?.hlsUrl != null,
                knownSec = now?.stream?.durationSec ?: 0,
                storyboard = now?.stream?.storyboard,
                chapters = now?.stream?.chapters.orEmpty(),
                swipeMs = swipeAt,
                onFullscreen = onToggleFullscreen,
                fullscreen = fullscreen,
                onInteract = onInteract,
            )
        }
      }
    }
}


/**
 * "1:05 / 3:33": finché il player non conosce la durata usa quella già nota del video,
 * e se non si sa nemmeno quella scrive "--:--" invece di un "0:00" che sembra un video rotto.
 */
internal fun timeLabel(positionMs: Long, playerDurationMs: Long, knownSec: Long): String {
    val total = when {
        playerDurationMs > 0 -> formatDuration(playerDurationMs)
        knownSec > 0 -> formatDuration(knownSec * 1000)
        else -> return "--:-- / --:--"
    }
    return "${formatDuration(positionMs.coerceAtLeast(0))} / $total"
}

/** Minutaggio sul video: tempo trascorso, durata, barra da trascinare e schermo intero. */
@OptIn(UnstableApi::class)
@kotlin.OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun TimeBar(
    live: Boolean,
    knownSec: Long,
    fullscreen: Boolean,
    onFullscreen: () -> Unit,
    onInteract: () -> Unit,
    storyboard: com.platinum20.dashboard.media.youtube.player.YtStoryboard? = null,
    /** I capitoli: tacche sulla barra e il nome sotto l'anteprima mentre si trascina. */
    chapters: List<YtChapter> = emptyList(),
    /** Punto dello scorrimento di lato sul video: muove il pallino e l'anteprima come trascinare la barra. */
    swipeMs: Long? = null,
) {
    val context = LocalContext.current
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    // Diretta: quanto si è indietro rispetto al live (negativo = non si sa).
    var liveOffset by remember { mutableLongStateOf(-1L) }
    var barDrag by remember { mutableStateOf<Float?>(null) }
    // Il punto mostrato mentre ci si sposta: dal dito sulla barra o dallo scorrimento sul video.
    val moving = barDrag ?: swipeMs?.let { if (duration > 0) (it.toFloat() / duration).coerceIn(0f, 1f) else null }
    LaunchedEffect(Unit) {
        while (true) {
            // Riletto ogni volta: se il player è stato chiuso e ricreato la barra segue quello nuovo.
            val player = YtPlayer.current()
            if (player == null) {
                delay(250)
                continue
            }
            position = player.currentPosition
            buffered = player.bufferedPosition
            duration = player.duration.takeIf { it > 0 } ?: 0L
            liveOffset = if (player.isCurrentMediaItemLive) player.currentLiveOffset.takeIf { it != androidx.media3.common.C.TIME_UNSET } ?: -1L else -1L
            delay(250)
        }
    }
    // 1.541 (Antonio): prima la barra, sotto il tempo e lo schermo intero. Le dirette hanno la barra sulla finestra
    // che YouTube tiene (se ce n'è una) e "In diretta" che riporta al bordo live.
    if (!live || duration > 0) {
        val sponsor by SponsorBlock.state.collectAsState()
        val sponsorOn by AppSettings.sponsorBlock.collectAsState()
        val actions by AppSettings.sponsorActions.collectAsState()
        val marks = if (sponsorOn && !live) SponsorBlock.marks(sponsor?.segments.orEmpty(), actions) else emptyList()
        // Tocco semplice = niente salto: si sposta solo trascinando di lato (SeekBar).
        // Mentre si trascina, sopra al pallino il fotogramma dove si lascerà il video (storyboard di YouTube).
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val barWidth = constraints.maxWidth
        SeekBar(
            value = moving ?: if (duration > 0) position.toFloat() / duration else 0f,
            onSeeking = {
                barDrag = it
                onInteract()
            },
            onSeekEnd = { commit ->
                if (commit) barDrag?.let { YtPlayer.seekTo(context, (it * duration).toLong()) }
                barDrag = null
            },
            enabled = duration > 0,
            // Pallino piccolo come su YouTube, più grande mentre si trascina.
            thumb = { SeekDot(Color(0xFFFF2D2D), if (moving != null) 16.dp else 12.dp) },
            track = {
                // Barra sottile quanto i segmenti di SponsorBlock, che ci stanno sopra allineati.
                val buffer = if (duration > 0) buffered.toFloat() / duration else 0f
                val played = moving ?: if (duration > 0) position.toFloat() / duration else 0f
                VideoTrack(played, buffer, if (duration > 0) marks else emptyList(), duration, ChapterTicks.fractions(chapters, duration))
            },
            modifier = Modifier.height(SEEK_HEIGHT),
        )
        moving?.let { at ->
            val previewW = if (fullscreen) 200.dp else 150.dp
            SeekPreview(
                storyboard = storyboard,
                positionMs = (at * duration).toLong(),
                // In diretta conta quanto si resta indietro rispetto al live, non il tempo dall'inizio della finestra.
                label = if (live) YtLive.behind(((1f - at) * duration).toLong())
                else ChapterTicks.label(formatDuration((at * duration).toLong()), chapters, (at * duration).toLong()),
                width = previewW,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    // Sopra la barra, centrato sul dito ma sempre dentro lo schermo; non occupa posto
                    // (misura zero), così la barra non si sposta.
                    .layout { measurable, c ->
                        val p = measurable.measure(c.copy(minWidth = 0, minHeight = 0))
                        layout(0, 0) {
                            p.place(
                                (at * barWidth - p.width / 2f).roundToInt().coerceIn(0, (barWidth - p.width).coerceAtLeast(0)),
                                -p.height - SEEK_HEIGHT.roundToPx() - 8.dp.roundToPx(),
                            )
                        }
                    },
            )
        }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (live) {
            val edge = moving == null && YtLive.atEdge(liveOffset)
            val behindMs = moving?.let { ((1f - it) * duration).toLong() } ?: liveOffset
            Row(
                Modifier
                    .clip(CircleShape)
                    .clickable {
                        YtPlayer.goLive(context)
                        onInteract()
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).background(if (edge) LiveBlue else Color.White.copy(alpha = 0.55f), CircleShape))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (edge) "In diretta" else "${YtLive.behind(behindMs)} · Torna in diretta",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        } else {
            val shown = moving?.let { (it * duration).toLong() } ?: position
            Text(
                timeLabel(shown, duration, knownSec),
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onFullscreen) {
            Icon(
                if (fullscreen) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                contentDescription = if (fullscreen) Says.FULLSCREEN_EXIT else Says.FULLSCREEN,
                tint = Color.White,
            )
        }
    }
}

/** Il tasto di SponsorBlock sul video: «Salta sponsor», «Vai al momento clou», con la X per non saltare. */
@Composable
private fun SponsorSkipButton(modifier: Modifier) {
    val state by SponsorBlock.state.collectAsState()
    val offer = state?.offer
    AnimatedVisibility(visible = offer != null, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        // Tenuto durante l'uscita: senza, il testo sparirebbe prima della dissolvenza.
        val shown = remember { mutableStateOf(offer) }
        if (offer != null) shown.value = offer
        val segment = shown.value ?: return@AnimatedVisibility
        Row(
            Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.7f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .bouncyPress()
                    .clickable(onClickLabel = "Salta") { SponsorBlock.takeOffer() }
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(segment.category.color)))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (segment.type == SbType.POI) "Vai al momento clou" else "Salta: ${segment.category.label}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            // X: l'etichetta sparisce e quel pezzo non si salta (Antonio).
            Box(Modifier.width(1.dp).height(18.dp).background(Color.White.copy(alpha = 0.3f)))
            Box(
                Modifier
                    .bouncyPress()
                    .clickable(onClickLabel = "Non saltare") { SponsorBlock.dismissOffer() }
                    .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Non saltare", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Altezza dello Slider delle barre del tempo: pallino e barra stanno al centro di questa fascia. */
internal val SEEK_HEIGHT = 28.dp

/**
 * Il pallino delle barre del tempo, al centro di una fascia alta [SEEK_HEIGHT] come la barra
 * ([SeekTrack]): con pezzi di altezze diverse lo Slider non li allinea al centro.
 */
@Composable
internal fun SeekDot(color: Color, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.height(SEEK_HEIGHT), contentAlignment = Alignment.Center) {
        Box(Modifier.size(size).clip(CircleShape).background(color))
    }
}

/** La barra sottile (4dp) al centro della fascia alta [SEEK_HEIGHT], come il pallino. */
@Composable
internal fun SeekTrack(draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().height(SEEK_HEIGHT), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(4.dp), onDraw = draw)
    }
}

/**
 * La barra del tempo del video: fondo, parte già scaricata, parte vista e sopra i segmenti di
 * SponsorBlock, tutti alti uguali (4dp) e larghi quanto la barra; le tacche dei capitoli la dividono.
 */
@Composable
private fun VideoTrack(played: Float, buffered: Float, marks: List<SbSegment>, durationMs: Long, chapterTicks: List<Float> = emptyList()) {
    SeekTrack {
        val h = size.height
        drawRect(Color.White.copy(alpha = 0.3f), size = Size(size.width, h))
        drawRect(Color.White.copy(alpha = 0.45f), size = Size(buffered.coerceIn(0f, 1f) * size.width, h))
        drawRect(Color(0xFFFF2D2D), size = Size(played.coerceIn(0f, 1f) * size.width, h))
        if (durationMs <= 0) return@SeekTrack
        for (m in marks) {
            val start = (m.startMs.toFloat() / durationMs).coerceIn(0f, 1f) * size.width
            // Il momento clou è un punto: una tacca larga 3dp.
            val end = if (m.type == SbType.POI) start + 3.dp.toPx()
            else (m.endMs.toFloat() / durationMs).coerceIn(0f, 1f) * size.width
            drawRect(Color(m.category.color), topLeft = Offset(start, 0f), size = Size((end - start).coerceAtLeast(2f), h))
        }
        // I capitoli come su YouTube: uno stacco scuro dove ne comincia uno, la barra resta divisa a pezzi.
        val gap = 2.dp.toPx()
        for (f in chapterTicks) {
            drawRect(Color.Black.copy(alpha = 0.7f), topLeft = Offset(f * size.width - gap / 2, 0f), size = Size(gap, h))
        }
    }
}
