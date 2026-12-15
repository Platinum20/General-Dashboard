package com.platinum20.dashboard.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.platinum20.dashboard.media.PlaySource
import com.platinum20.dashboard.media.Playback
import com.platinum20.dashboard.media.Playing
import com.platinum20.dashboard.media.radio.RadioStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Tutto quello che suona sopra le pagine, in ordine: lo schermo unico del video ([VideoStageLayer]) e sopra
 * il mini player, che sul video disegna solo i suoi tasti. Una chiamata sola per la shell dell'app.
 */
@Composable
fun PlayerLayers(currentRoute: String?, onExpand: (Playing) -> Unit, modifier: Modifier = Modifier) {
    val now by Playback.now.collectAsState()
    val onPlayer = MiniDock.isPlayerRoute(currentRoute)
    // Il player della musica mostra i video del telefono nel suo riquadro: lì la pagina del video non c'è.
    val slotExpected = MiniDock.isWatchRoute(currentRoute) || (onPlayer && now?.source == PlaySource.VIDEO)
    VideoStageLayer(onPlayerPage = onPlayer, slotExpected = slotExpected)
    MiniPlayerLayer(currentRoute = currentRoute, onExpand = onExpand, modifier = modifier)
}

/** Le misure del posto del mini player, in px: calcolate una volta per disposizione. */
private class MiniSpace(
    val maxW: Float,
    val maxH: Float,
    val boxW: Float,
    val boxH: Float,
    val edgePad: Float,
    /** In alto il riquadro sta sotto il titolo grande delle pagine. */
    val topGap: Float,
    /** La corsa verticale del riquadro: 0 = in alto, 1 = in basso. */
    val range: Float,
    /** Lo spazio dello schermo sotto il posto del mini player (barra delle sezioni compresa). */
    val below: Float,
    /** Oltre quanto sotto il suo posto la calamita della linguetta la prende. */
    val magnetAt: Float,
    /** Il centro del + in basso a destra: lì si porta il riquadro per chiuderlo. */
    val plusX: Float,
    val plusY: Float,
    val density: Float,
    /** Dove sta lo spazio del mini player nella finestra (per lo schermo del video). */
    val origin: Offset?,
) {
    fun base(right: Boolean): Float = if (right) maxW - boxW else 0f
}

/**
 * Il mini player unico (riscritto da capo, 1.771), per tutto quello che suona: un riquadro 16:9 agganciato a
 * uno dei quattro angoli, con il video (disegnato dallo strato sotto) o la copertina, e i tasti. Un tocco apre
 * il player grande; lanciato verso il suo bordo si ritira nella linguetta; si chiude portandolo sul + in basso a
 * destra, dove una calamita lo prende. Le regole sono pure in [MiniTuck], lo stato condiviso in [MiniDock].
 */
@Composable
fun MiniPlayerLayer(
    currentRoute: String?,
    onExpand: (Playing) -> Unit,
    modifier: Modifier = Modifier,
    /** Solo per le prove: cosa mostrare e cosa fare chiudendo, al posto del player unico. */
    shown: Playing? = null,
    onClose: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    remember { RadioStore.init(context) }
    // Dove starebbe il riquadro, misurato sempre (anche sul player grande): lì si stringe il video trascinato giù.
    Box(
        modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .onGloballyPositioned { MiniDock.frame = it.boundsInRoot() },
    )
    val playing by Playback.now.collectAsState()
    val now = shown ?: playing
    if (now == null || MiniDock.isPlayerRoute(currentRoute)) {
        SideEffect { MiniDock.tucked = false }
        return
    }
    val close = onClose ?: { Playback.stop() }

    var screenBelow by remember { mutableFloatStateOf(0f) }
    var origin by remember { mutableStateOf<Offset?>(null) }
    // La forma del riquadro è quella del video (21:9, 16:9, verticale); senza video il 16:9 di sempre.
    val videoRatio by com.platinum20.dashboard.media.CanvasPlayer.videoRatio.collectAsState()
    val (wantW, wantH) = com.platinum20.dashboard.media.VideoShape.mini(videoRatio.takeIf { now.isVideo }, MiniTuck.BOX_W, MiniTuck.BOX_TALL)
    val boxWdp by androidx.compose.animation.core.animateFloatAsState(wantW, Motion.settle(), label = "miniW")
    val boxHdp by androidx.compose.animation.core.animateFloatAsState(wantH, Motion.settle(), label = "miniH")
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .onGloballyPositioned { c ->
                c.positionInRoot().let { if (it != origin) origin = it }
                screenBelow = (c.findRootCoordinates().size.height - c.boundsInRoot().bottom).coerceAtLeast(0f)
            },
    ) {
        val density = LocalDensity.current
        val d = density.density
        val maxH = constraints.maxHeight.toFloat()
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val boxH = boxHdp * d
        val topGap = (MiniTuck.TOP_GAP * d).coerceAtMost((maxH - boxH).coerceAtLeast(0f))
        val navInset = WindowInsets.navigationBars.getBottom(density).toFloat()
        val space = MiniSpace(
            maxW = maxW,
            maxH = maxH,
            boxW = boxWdp * d,
            boxH = boxH,
            edgePad = 16f * d,
            topGap = topGap,
            range = (maxH - boxH - topGap).coerceAtLeast(1f),
            below = screenBelow,
            magnetAt = MiniTuck.threshold(boxH / 2f + screenBelow, d),
            plusX = maxW - MiniTuck.PLUS_FROM_RIGHT_DP * d,
            plusY = maxH + screenBelow - navInset - MiniTuck.PLUS_FROM_BOTTOM_DP * d,
            density = d,
            origin = origin,
        )
        SideEffect { MiniDock.barHeight = boxH }
        if (MiniDock.tucked) MiniTabLayer(now, space, close) else MiniBox(now, space, onExpand = { onExpand(now) }, close = close)
    }
}

/**
 * Il riquadro nel suo angolo. Si trascina in due dimensioni; lasciandolo [MiniTuck.drop] decide: angolo,
 * linguetta o chiuso (calamita sul +). Riaperto dalla linguetta esce dal suo bordo; arrivato dalla pagina del
 * video c'è già (il video ci vola dentro).
 */
@Composable
private fun BoxScope.MiniBox(now: Playing, space: MiniSpace, onExpand: () -> Unit, close: () -> Unit) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val atTop = MiniDock.atTop
    val atRight = MiniDock.atRight
    // Da dove entra: dal bordo della linguetta appena tirata fuori, o "salta fuori" nel suo angolo.
    val fromEdge = remember { MiniDock.reopening.also { MiniDock.reopening = null } }
    val arriving = remember { VideoStage.flying }
    val x = remember { Animatable(fromEdge?.let { right -> if (right) space.boxW + space.edgePad else -space.boxW - space.edgePad } ?: 0f) }
    val y = remember { Animatable(if (atTop) 0f else 1f) }
    val appear = remember { Animatable(if (arriving) 1f else if (fromEdge != null) 0.85f else 0f) }
    LaunchedEffect(Unit) {
        launch { appear.animateTo(1f, Motion.lively()) }
        if (fromEdge != null) x.animateTo(0f, Motion.lively())
    }
    LaunchedEffect(atTop) { y.animateTo(if (atTop) 0f else 1f, Motion.gesture()) }
    // La calamita del +: quanto è vicino il dito (0..1), se l'ha preso, e lo scatto verso il + quando lo prende.
    var dragging by remember { mutableStateOf(false) }
    var magnet by remember { mutableStateOf(false) }
    var plusNear by remember { mutableFloatStateOf(0f) }
    var tuckArmed by remember { mutableStateOf(false) }
    val pull = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(if (dragging) 0.97f else 1f, Motion.lively(), label = "drag")
    // Se dopo la chiusura qualcosa suona ancora (es. Spotify non risponde) il riquadro rientra.
    LaunchedEffect(closing) {
        if (!closing) return@LaunchedEffect
        delay(1_500)
        closing = false
        magnet = false
        pull.snapTo(0f)
        x.snapTo(0f)
        y.snapTo(if (atTop) 0f else 1f)
        appear.snapTo(0f)
        appear.animateTo(1f, Motion.lively())
    }

    val shape = RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.CARD)
    val video = now.isVideo
    // Il riquadro dice allo schermo del video dove sta, con gli stessi valori con cui si disegna (scala compresa).
    val spaceNow by rememberUpdatedState(space)
    DisposableEffect(video) {
        val at: () -> Rect? = {
            val space = spaceNow
            space.origin?.let { o ->
                val sc = boxScale(appear.value, pressScale, pull.value, space.density)
                val left = o.x + space.base(MiniDock.atRight) + x.value
                val top = o.y + space.topGap + y.value * space.range + pull.value
                val cx = left + space.boxW / 2f
                val cy = top + space.boxH / 2f
                Rect(cx - space.boxW * sc / 2f, cy - space.boxH * sc / 2f, cx + space.boxW * sc / 2f, cy + space.boxH * sc / 2f)
            }
        }
        if (video) VideoStage.miniAt = at
        onDispose { if (VideoStage.miniAt === at) VideoStage.miniAt = null }
    }
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = cardBorder(),
        modifier = Modifier
            .size((space.boxW / space.density).dp, (space.boxH / space.density).dp)
            .offset {
                IntOffset(
                    (space.base(atRight) + x.value).roundToInt(),
                    (space.topGap + y.value * space.range + pull.value).roundToInt(),
                )
            }
            .graphicsLayer {
                val sc = boxScale(appear.value, pressScale, pull.value, space.density)
                scaleX = sc
                scaleY = sc
                alpha = appear.value.coerceIn(0f, 1f) * (1f - 0.6f * MiniTuck.offscreen(space.base(atRight) + x.value, space.boxW, space.maxW))
            }
            .clip(shape)
            .pointerInput(space.range, space.maxW, atRight) {
                val tracker = VelocityTracker()
                var curY = 0f
                var start = 0f
                var dx = 0f
                // Il dito si misura sullo schermo, non sul riquadro (che si muove con lui).
                var travelled = Offset.Zero
                // Fin dove si può portare giù: oltre il fondo, sotto lo schermo.
                val bottom = 1f + (space.below + space.boxH) / space.range
                fun settle() {
                    dragging = false
                    magnet = false
                    tuckArmed = false
                    scope.launch { pull.animateTo(0f, Motion.lively()) }
                    scope.launch { x.animateTo(0f, Motion.gesture()) }
                    scope.launch { y.animateTo(if (MiniDock.atTop) 0f else 1f, Motion.gesture()) }
                }
                detectDragGestures(
                    onDragStart = {
                        view.haptic(Haptic.GRAB)
                        dragging = true
                        tracker.resetTracking()
                        curY = y.value
                        start = curY
                        dx = x.value
                        travelled = Offset.Zero
                    },
                    onDragCancel = { settle() },
                    onDragEnd = {
                        dragging = false
                        tuckArmed = false
                        val velocity = tracker.calculateVelocity()
                        val oldBase = space.base(atRight)
                        when (val drop = MiniTuck.drop(magnet, oldBase + dx, space.boxW, space.maxW, velocity.x, fromRight = atRight)) {
                            MiniTuck.Drop.CLOSE -> {
                                closing = true
                                view.haptic(Haptic.CONFIRM)
                                // Si rimpicciolisce dentro la ✕ e sparisce.
                                scope.launch {
                                    appear.animateTo(0f, tween(200))
                                    magnet = false
                                    close()
                                }
                            }
                            MiniTuck.Drop.TUCK_LEFT, MiniTuck.Drop.TUCK_RIGHT -> {
                                view.haptic(Haptic.CONFIRM)
                                val right = drop == MiniTuck.Drop.TUCK_RIGHT
                                scope.launch { y.animateTo(if (atTop) 0f else 1f, Motion.gesture()) }
                                scope.launch {
                                    // Fuori dal bordo, alla velocità del dito: lì salta fuori la linguetta.
                                    val target = (if (right) space.maxW + space.edgePad else -space.boxW - space.edgePad) - oldBase
                                    x.animateTo(target, Motion.fling(kotlin.math.abs(target - x.value), velocity.x))
                                    MiniDock.tuckRight = right
                                    MiniDock.tabFrac = if (atTop) 0f else 1f
                                    MiniDock.tucked = true
                                }
                            }
                            MiniTuck.Drop.LEFT, MiniTuck.Drop.RIGHT -> {
                                val right = drop == MiniTuck.Drop.RIGHT
                                val newBase = space.base(right)
                                scope.launch {
                                    // Stesso punto sullo schermo, misurato dal nuovo angolo: poi ci scivola.
                                    x.snapTo(oldBase + x.value - newBase)
                                    MiniDock.atRight = right
                                    x.animateTo(0f, Motion.gesture(), initialVelocity = velocity.x)
                                }
                                val top = MiniTuck.corner(curY, start, velocity.y / space.range)
                                view.haptic(Haptic.SNAP)
                                if (top == atTop) scope.launch { y.animateTo(if (top) 0f else 1f, Motion.gesture(), initialVelocity = velocity.y / space.range) }
                                MiniDock.atTop = top
                            }
                        }
                    },
                ) { change, amount ->
                    change.consume()
                    travelled += amount
                    tracker.addPosition(change.uptimeMillis, travelled)
                    // Di lato e su e giù insieme: si decide solo lasciandolo.
                    dx += amount.x
                    curY = (curY + amount.y / space.range).coerceIn(-0.03f, bottom)
                    val side = MiniTuck.offEdge(space.base(atRight) + dx, space.boxW, space.maxW) != 0
                    if (side != tuckArmed && !magnet) {
                        tuckArmed = side
                        view.haptic(if (side) Haptic.THRESHOLD else Haptic.TICK)
                    }
                    // Il dito sullo schermo: vicino al + la calamita lo prende.
                    val fingerX = space.base(atRight) + x.value + change.position.x
                    val fingerY = space.topGap + y.value * space.range + pull.value + change.position.y
                    val held = MiniTuck.overPlus(fingerX, fingerY, space.plusX, space.plusY, space.density)
                    plusNear = MiniTuck.plusNear(fingerX, fingerY, space.plusX, space.plusY, space.density)
                    if (held != magnet) {
                        magnet = held
                        // La calamita: vibra e lo tira verso il +; allontanandosi lo lascia andare.
                        view.haptic(if (held) Haptic.THRESHOLD else Haptic.TICK)
                        scope.launch { pull.animateTo(if (held) MiniTuck.PULL_DP * space.density else 0f, Motion.lively()) }
                    }
                    val nx = dx
                    val ny = curY
                    scope.launch { x.snapTo(nx) }
                    scope.launch { y.snapTo(ny) }
                }
            },
    ) {
        MiniContent(now, onExpand)
    }
    PlusMark(dragging || closing, magnet, space.plusX, space.plusY, near = if (dragging || closing) plusNear else 0f)
}

/**
 * La linguetta sul bordo: trascinabile su e giù lungo il bordo (si aggancia in alto o in basso), da un bordo
 * all'altro, giù sul + per chiudere; tirata verso il centro (o toccata) fa uscire il riquadro.
 */
@Composable
private fun BoxScope.MiniTabLayer(now: Playing, space: MiniSpace, close: () -> Unit) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val tabDx = remember { Animatable(0f) }
    val tabDy = remember { Animatable(0f) }
    val pull = remember { Animatable(0f) }
    var magnet by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf(false) }
    val tabPx = MiniTuck.TAB_W * space.density
    val below = (MiniDock.tabFrac * space.range + tabDy.value - space.range).coerceAtLeast(0f)
    val near = (below / space.magnetAt).coerceIn(0f, 1f)
    fun reopen(right: Boolean) {
        view.haptic(Haptic.CONFIRM)
        MiniDock.reopening = right
        MiniDock.tucked = false
    }
    MiniTab(
        now = now,
        right = MiniDock.tuckRight,
        yPx = { space.topGap + MiniDock.tabFrac * space.range + space.boxH / 2f + tabDy.value + pull.value },
        xPx = { tabDx.value },
        maxW = space.maxW,
        height = (space.boxH / space.density).dp,
        gestures = Modifier.pointerInput(space.maxW, space.range, space.magnetAt) {
            val tracker = VelocityTracker()
            var travelled = Offset.Zero
            val inward = { if (MiniDock.tuckRight) -tabDx.value else tabDx.value }
            detectDragGestures(
                onDragStart = {
                    view.haptic(Haptic.GRAB)
                    tracker.resetTracking()
                    travelled = Offset.Zero
                },
                onDragCancel = {
                    magnet = false
                    armed = false
                    scope.launch { pull.animateTo(0f, Motion.lively()) }
                    scope.launch { tabDx.animateTo(0f, Motion.gesture()) }
                    scope.launch { tabDy.animateTo(0f, Motion.gesture()) }
                },
                onDragEnd = {
                    val v = tracker.calculateVelocity()
                    armed = false
                    val baseY = MiniDock.tabFrac * space.range
                    val frac = MiniTuck.tabCorner((baseY + tabDy.value) / space.range, v.y / space.range)
                    when {
                        magnet -> {
                            view.haptic(Haptic.CONFIRM)
                            scope.launch {
                                tabDy.animateTo(tabDy.value + space.maxH, Motion.fling(space.maxH, v.y.coerceAtLeast(0f)))
                                close()
                                // Se qualcosa suona ancora la linguetta torna al suo posto.
                                delay(1_500)
                                magnet = false
                                pull.snapTo(0f)
                                tabDy.snapTo(0f)
                            }
                        }
                        // Tirata fuori: il riquadro esce dal suo lato, nell'angolo più vicino in verticale.
                        MiniTuck.pulledOut(inward(), space.density) -> {
                            MiniDock.tabFrac = frac
                            MiniDock.atTop = frac < 0.5f
                            MiniDock.atRight = MiniDock.tuckRight
                            reopen(MiniDock.tuckRight)
                        }
                        else -> {
                            val oldLeft = if (MiniDock.tuckRight) space.maxW - tabPx else 0f
                            val toRight = MiniTuck.tabSide(oldLeft + tabPx / 2f + tabDx.value, v.x, space.maxW)
                            val newLeft = if (toRight) space.maxW - tabPx else 0f
                            // Stesso punto sullo schermo, misurato dal nuovo posto: poi scivola lì.
                            val nx = oldLeft + tabDx.value - newLeft
                            val ny = baseY + tabDy.value - frac * space.range
                            scope.launch {
                                tabDx.snapTo(nx)
                                tabDy.snapTo(ny)
                                MiniDock.tuckRight = toRight
                                MiniDock.tabFrac = frac
                                // Riaprendola, il riquadro torna dalla stessa metà dello schermo.
                                MiniDock.atTop = frac < 0.5f
                                view.haptic(Haptic.SNAP)
                                launch { tabDx.animateTo(0f, Motion.gesture(), initialVelocity = v.x) }
                                tabDy.animateTo(0f, Motion.gesture(), initialVelocity = v.y)
                            }
                        }
                    }
                },
            ) { change, amount ->
                change.consume()
                travelled += amount
                tracker.addPosition(change.uptimeMillis, travelled)
                val baseY = MiniDock.tabFrac * space.range
                val ny = (tabDy.value + amount.y).coerceIn(-baseY, space.range - baseY + 2f * space.magnetAt)
                val nx = tabDx.value + amount.x
                val held = MiniTuck.magnet((baseY + ny - space.range).coerceAtLeast(0f), space.magnetAt)
                if (held != magnet) {
                    magnet = held
                    view.haptic(if (held) Haptic.THRESHOLD else Haptic.TICK)
                    scope.launch { pull.animateTo(if (held) MiniTuck.PULL_DP * space.density else 0f, Motion.lively()) }
                }
                // Tirata abbastanza verso il centro: la piccola vibrazione dice che lasciandola esce.
                val out = !held && MiniTuck.pulledOut(if (MiniDock.tuckRight) -nx else nx, space.density)
                if (out != armed) {
                    armed = out
                    view.haptic(if (out) Haptic.THRESHOLD else Haptic.TICK)
                }
                scope.launch { tabDx.snapTo(nx) }
                scope.launch { tabDy.snapTo(ny) }
            }
        },
        onOpen = {
            MiniDock.atRight = MiniDock.tuckRight
            reopen(MiniDock.tuckRight)
        },
    )
    PlusMark(near > 0f, magnet, space.plusX, space.plusY, near = near)
}

/**
 * Il + che chiude (1.634, Antonio): appena prendi il riquadro il + si gonfia un poco ("portalo qui"); quando la
 * calamita lo prende ruota di 45° e diventa una ✕ rossa. Disegnato sopra il + vero, nello stesso punto: dove il + non
 * c'è (dentro una nota, un evento) compare lì da solo.
 */
@Composable
private fun BoxScope.PlusMark(show: Boolean, hot: Boolean, plusX: Float, plusY: Float, near: Float = 0f) {
    val shown by animateFloatAsState(if (show) 1f else 0f, Motion.lively(), label = "plusShow")
    val heat by animateFloatAsState(if (hot) 1f else 0f, Motion.lively(), label = "plusHot")
    if (shown <= 0.01f) return
    // Si arrossa man mano che ti avvicini, tutto rosso quando la calamita lo prende.
    val red by animateFloatAsState(maxOf(near * 0.8f, if (hot) 1f else 0f), tween(90), label = "plusRed")
    val color = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primary, DangerRed, red)
    Box(
        Modifier
            .align(Alignment.TopStart)
            .offset { IntOffset((plusX - (COMPOSER_KEY_DP / 2).dp.toPx()).roundToInt(), (plusY - (COMPOSER_KEY_DP / 2).dp.toPx()).roundToInt()) }
            .size(COMPOSER_KEY_DP.dp)
            .graphicsLayer {
                val sc = (0.7f + 0.38f * shown) + 0.1f * heat
                scaleX = sc
                scaleY = sc
                alpha = shown.coerceIn(0f, 1f)
            }
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Outlined.Add,
            contentDescription = if (hot) "Lascia per chiudere" else "Portalo sul + per chiudere",
            tint = if (red > 0.5f) Color.White else MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = 45f * heat },
        )
    }
}

/**
 * La linguetta sul bordo (1.546): sottile, alta quanto il riquadro, sul filo del bordo, con uno spicchio della
 * copertina. Entra scivolando dal bordo e, riaprendo, ci rientra prima che il riquadro ne esca.
 */
@Composable
private fun BoxScope.MiniTab(
    now: Playing,
    right: Boolean,
    yPx: () -> Float,
    xPx: () -> Float,
    maxW: Float,
    height: Dp,
    gestures: Modifier,
    onOpen: () -> Unit,
) {
    val density = LocalDensity.current
    val open by rememberUpdatedState(onOpen)
    val show = remember { Animatable(0f) }
    LaunchedEffect(Unit) { show.animateTo(1f, Motion.lively()) }
    val tabScope = rememberCoroutineScope()
    var leaving by remember { mutableStateOf(false) }
    val leave: () -> Unit = {
        if (!leaving) {
            leaving = true
            tabScope.launch {
                show.animateTo(0f, Motion.settle())
                open()
            }
        }
    }
    val tabW = MiniTuck.TAB_W.dp
    val shape = RoundedCornerShape(12.dp)
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.92f else 1f, Motion.lively(), label = "tab")
    // Tutta dentro lo schermo (Antonio, 1.513: mai mezza fuori): fuori dal suo contenitore non riceverebbe i tocchi.
    Box(
        Modifier
            .size(tabW, height)
            .offset {
                val w = with(density) { tabW.toPx() }
                val h = with(density) { height.toPx() }
                val left = if (right) maxW - w else 0f
                IntOffset((left + xPx()).roundToInt(), (yPx() - h / 2f).roundToInt())
            }
            .semantics(mergeDescendants = true) { contentDescription = "Mini player: ${now.title}. Tocca per riaprirlo" }
            .then(gestures)
            // Un vero clic (non solo un tocco a mano): così lo apre anche TalkBack.
            .clickable(interactionSource = press, indication = null, onClickLabel = "Riapri") { leave() },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = (1f - show.value) * size.width * 1.2f * (if (right) 1f else -1f)
                    scaleY = (0.85f + 0.15f * show.value) * pressScale
                    alpha = show.value.coerceIn(0f, 1f)
                }
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Cover(now, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
            // La maniglia: dice che si tira. Blu mentre suona (blu = adesso).
            Box(
                Modifier
                    .size(width = 3.dp, height = 26.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (now.playing) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f)),
            )
        }
    }
}

/** La copertina di quello che suona (la lettura ha la sua). */
@Composable
private fun Cover(now: Playing, modifier: Modifier) {
    if (now.source == PlaySource.SPEECH && now.artwork.isBlank()) SpeechCover(modifier, now.title, now.coverLabel)
    else if (now.artwork.isNotBlank()) AsyncImage(model = now.artwork, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
}

/**
 * Il contenuto del riquadro, lo stesso per tutto. Col video è trasparente: il video lo disegna lo strato sotto
 * e qui ci sono solo i tasti. Con musica, radio e podcast la copertina nitida su sé stessa sfocata, col titolo.
 * I tre tasti stanno in basso al centro: sul video compaiono al tocco e spariscono dopo [MiniTuck.CONTROLS_MS].
 */
@Composable
private fun MiniContent(now: Playing, onExpand: () -> Unit) {
    val expand by rememberUpdatedState(onExpand)
    val always = MiniTuck.controlsAlways(now.isVideo, now.playing)
    var asked by remember { mutableStateOf(false) }
    // Ogni tocco su un tasto fa ripartire il conto alla rovescia.
    var poke by remember { mutableIntStateOf(0) }
    val controls = (always || asked) && !(now.isVideo && VideoStage.flying)
    LaunchedEffect(asked, poke, always) {
        if (asked && !always) {
            delay(MiniTuck.CONTROLS_MS)
            asked = false
        }
    }
    val shownState = rememberUpdatedState(controls)
    val videoState = rememberUpdatedState(now.isVideo)
    val nowState = rememberUpdatedState(now)
    val haptic = rememberHaptic()
    Box(
        Modifier
            .fillMaxSize()
            .then(if (now.isVideo) Modifier else Modifier.background(MaterialTheme.colorScheme.surfaceVariant))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        when (MiniTuck.tap(videoState.value, shownState.value)) {
                            MiniTuck.Tap.SHOW_CONTROLS -> { asked = true; poke++ }
                            MiniTuck.Tap.EXPAND -> expand()
                        }
                    },
                    // Tenendolo premuto: il fumetto con quello che si fa col player (regola della pressione lunga).
                    onLongPress = { haptic(Haptic.LONG_PRESS); ActionBubble.show(miniHead(nowState.value), *miniActions(nowState.value, expand)) },
                )
            },
    ) {
        if (!now.isVideo) {
            // Sfondo: la copertina sfocata (la sfocatura c'è da Android 12; prima la copertina scurita).
            if (now.source == PlaySource.SPEECH && now.artwork.isBlank()) SpeechCover(Modifier.fillMaxSize(), now.title, now.coverLabel, artOnly = true)
            else if (now.artwork.isNotBlank()) {
                AsyncImage(model = now.artwork, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur(24.dp))
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
            // La copertina nitida in alto a sinistra, il titolo accanto.
            Box(
                Modifier
                    .padding(start = 10.dp, top = 10.dp)
                    .size(50.dp)
                    .clip(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(sourceIcon(now.source), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Cover(now, Modifier.fillMaxSize())
            }
            Column(Modifier.padding(start = 70.dp, top = 12.dp, end = 10.dp)) {
                Text(now.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    MiniTuck.line(now.source.label, now.subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (now.error != null) MaterialTheme.colorScheme.errorContainer else Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val fade by animateFloatAsState(if (controls) 1f else 0f, Motion.settle(), label = "tasti")
        if (fade > 0.01f) MiniButtons(now, fade, onPoke = { poke++ })
        // Il tempo che scorre, sottile sul bordo basso, sempre; in diretta niente barra. Resta (a zero) anche
        // mentre il brano dopo si carica, così dopo uno skip non sparisce.
        if (!now.live && !(now.isVideo && VideoStage.flying)) {
            val position = livePosition(now)
            ProgressLine(
                progress = { if (now.durationMs > 0) (position.toFloat() / now.durationMs).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.align(Alignment.BottomCenter),
                track = Color.White.copy(alpha = 0.3f),
                height = 3.dp,
            )
        }
    }
}

/** Indietro, play/pausa, avanti (nella coda, per tutte le fonti); niente X: si chiude trascinandolo. */
@Composable
private fun BoxScope.MiniButtons(now: Playing, fade: Float, onPoke: () -> Unit) {
    // Il velo scuro in basso, perché i tasti bianchi si vedano su qualunque immagine.
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .fillMaxHeight(0.62f)
            .graphicsLayer { alpha = fade }
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)))),
    )
    if (now.isVideo) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.45f)
                .graphicsLayer { alpha = fade }
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent))),
        )
        Text(
            now.title,
            style = MaterialTheme.typography.labelLarge,
            color = if (now.error != null) MaterialTheme.colorScheme.errorContainer else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.TopStart).padding(horizontal = 10.dp, vertical = 8.dp).graphicsLayer { alpha = fade },
        )
    }
    // In diretta (radio) avanti e indietro servono solo per muoversi nella coda.
    val queue by com.platinum20.dashboard.media.CanvasPlayer.queue.collectAsState()
    val skips = !now.live || queue.hasNext || queue.hasPrevious
    Row(
        Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).graphicsLayer { alpha = fade },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (skips) {
            IconButton(onClick = { onPoke(); Playback.previous() }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = Says.PREVIOUS, tint = Color.White)
            }
        }
        IconButton(
            onClick = { onPoke(); Playback.toggle() },
            modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
        ) {
            Icon(
                if (now.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (now.playing) "Pausa" else "Riproduci",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
        if (skips) {
            IconButton(onClick = { onPoke(); Playback.next() }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.SkipNext, contentDescription = Says.NEXT, tint = Color.White)
            }
        }
    }
}

/** Pura: la scala del riquadro (comparsa, dito che lo tiene, calamita del +). */
internal fun boxScale(appear: Float, press: Float, pull: Float, density: Float): Float =
    (0.8f + 0.2f * appear) * press * (1f - 0.12f * (pull / (MiniTuck.PULL_DP * density)).coerceIn(0f, 1f))

/** La testata del fumetto del mini player: il video o il brano che suona. */
internal fun miniHead(now: Playing) = BubbleHead(if (now.isVideo) "Video" else "In ascolto", now.title)

/** Pura: le scelte del mini player tenuto premuto. Apri resta il tasto grande, come il tocco. */
internal fun miniActions(now: Playing, open: () -> Unit): Array<BubbleAction> = arrayOf(
    act(
        BubbleGroup.CAMBIA,
        if (now.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
        if (now.playing) "Pausa" else "Riprendi",
        if (now.playing) "ferma qui, riparte da dove eri" else "riparte da dove eri",
    ) { Playback.toggle() },
    act(BubbleGroup.CAMBIA, Icons.Filled.SkipNext, "Il prossimo", "salta a quello dopo nella coda") { Playback.next() },
    act(BubbleGroup.CAMBIA, Icons.Filled.SkipPrevious, "Da capo", "torna all'inizio o a quello prima") { Playback.previous() },
    Slot.open(open),
)
