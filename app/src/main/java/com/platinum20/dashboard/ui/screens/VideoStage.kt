package com.platinum20.dashboard.ui.screens

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.platinum20.dashboard.media.CanvasPlayer
import com.platinum20.dashboard.media.Playback
import com.platinum20.dashboard.media.VideoShape
import com.platinum20.dashboard.media.youtube.player.YtPlayer
import com.platinum20.dashboard.media.youtube.player.YtResolver
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * La superficie unica del video (riscritta da capo, 1.771). UN solo schermo per tutta l'app, una
 * PlayerView su SurfaceView (il telefono la compone da sé, senza ridisegnare l'app a ogni fotogramma come
 * faceva la TextureView), disegnata sopra le pagine nel posto di chi la ospita adesso: lo spazio del video
 * nella pagina ([VideoSlot]) o il riquadro del mini player. Cambiando ospite il video vola dall'uno
 * all'altro, in tutte e due le direzioni. Prima c'erano due schermi che si passavano il motore e uno
 * stato "in volo" condiviso tra pagina, mini player e navigazione.
 */
object VideoStage {
    /** Chi ospita il video: la pagina, il mini player, nessuno, o la pagina appena aperta ancora da misurare. */
    enum class Host { NONE, PAGE, MINI, WAIT }

    /** Quanto dura il volo da un ospite all'altro. */
    const val FLY_MS = Motion.ENTER_MS

    /** Lo spazio del video nella pagina, in coordinate della finestra; [slotOwner] = la pagina che l'ha misurato. */
    internal var slot by mutableStateOf<Rect?>(null)
    private var slotOwner: Any? = null

    /** I comandi della pagina sopra il video: stanno qui perché la SurfaceView copre quello che c'è sotto di lei. */
    internal var chrome by mutableStateOf<(@Composable BoxScope.() -> Unit)?>(null)
    private var chromeOwner: Any? = null

    /**
     * Dove sta il riquadro del mini player adesso, calcolato dagli stessi valori animati con cui il riquadro si
     * disegna: così video e riquadro si muovono nello stesso fotogramma (una misura dopo il disegno restava
     * indietro di un fotogramma o più). Null se il mini player non mostra un video.
     */
    internal var miniAt by mutableStateOf<(() -> Rect?)?>(null)

    /** Il riquadro del mini player adesso (per le prove e per chi lo cerca sullo schermo). */
    val mini: Rect? get() = miniAt?.invoke()

    /** Quanto è trascinato giù il video nella pagina, in px: si stringe verso il mini player e la pagina sbiadisce. */
    var pull by mutableFloatStateOf(0f)

    /** A schermo intero col pinch: il video riempie lo schermo (niente bande nere). */
    var fill by mutableStateOf(false)

    /** Il video sta volando da un ospite all'altro: il mini player mostra i suoi tasti solo all'arrivo. */
    var flying by mutableStateOf(false)
        internal set

    /** Il video si è appena visto davvero in pagina o nel mini player: lo strato è nell'app (le prove lo saltano). */
    internal var layers by mutableIntStateOf(0)

    /** Altezza della finestra in px (per il trascinamento giù). */
    internal var screenHeight = 1f

    internal fun setSlot(owner: Any, rect: Rect) {
        slotOwner = owner
        if (slot != rect) slot = rect
    }

    internal fun clearSlot(owner: Any) {
        if (slotOwner === owner) {
            slotOwner = null
            slot = null
        }
    }

    internal fun setChrome(owner: Any, content: @Composable BoxScope.() -> Unit) {
        chromeOwner = owner
        chrome = content
    }

    internal fun clearChrome(owner: Any) {
        if (chromeOwner === owner) {
            chromeOwner = null
            chrome = null
        }
    }

    /**
     * Pura: chi ospita il video. Sulla pagina del player la pagina (finché non l'ha misurato si aspetta, se è la
     * pagina di un video; i video del telefono nel player della musica hanno il loro schermo); altrove il mini
     * player, se c'è un video e non è ritirato nella linguetta.
     */
    fun host(onPlayerPage: Boolean, hasSlot: Boolean, hasVideo: Boolean, tucked: Boolean, slotExpected: Boolean = true): Host = when {
        !hasVideo -> Host.NONE
        hasSlot && onPlayerPage -> Host.PAGE
        onPlayerPage -> if (slotExpected) Host.WAIT else Host.NONE
        tucked -> Host.NONE
        else -> Host.MINI
    }

    /** Pura: si vola solo da un ospite vero a un altro, non comparendo dal nulla. */
    fun flies(from: Host, to: Host): Boolean =
        from != to && (from == Host.PAGE || from == Host.MINI) && (to == Host.PAGE || to == Host.MINI)

    /** Pura: gli angoli tondi del video, da 0 (pagina) al riquadro del mini player; [miniShare] 0..1. */
    fun corner(miniShare: Float): Float = com.platinum20.dashboard.ui.theme.Corner.CARD.value * miniShare.coerceIn(0f, 1f)

    /** Il video in pagina mentre lo si trascina giù: segue il dito e si stringe verso il mini player. */
    internal fun pageRect(slot: Rect, density: Float): Rect {
        if (pull <= 0f) return slot
        val target = MiniDock.target(density)
            ?: MiniDock.thumb(Rect(0f, 0f, slot.right, screenHeight), atTop = false, atRight = true, density = density)
        return MiniDock.dragged(slot, target, pull, screenHeight)
    }
}

/**
 * Lo spazio del video in una pagina: il video lo disegna [VideoStageLayer] sopra di lui, con [chrome]
 * (i comandi della pagina) sopra il video. Senza lo strato (le prove delle schermate) disegna qui il nero e i comandi.
 */
@Composable
fun VideoSlot(modifier: Modifier, chrome: (@Composable BoxScope.() -> Unit)? = null) {
    val owner = remember { Any() }
    val latest by rememberUpdatedState(chrome)
    val stable: @Composable BoxScope.() -> Unit = remember { { latest?.invoke(this) } }
    DisposableEffect(owner) {
        if (chrome != null) VideoStage.setChrome(owner, stable)
        onDispose {
            VideoStage.clearSlot(owner)
            VideoStage.clearChrome(owner)
        }
    }
    Box(modifier.onGloballyPositioned { VideoStage.setSlot(owner, it.boundsInRoot()) }) {
        if (VideoStage.layers == 0) {
            Box(Modifier.fillMaxSize().background(Color.Black)) { latest?.invoke(this) }
        }
    }
}

/**
 * Lo strato del video, sopra le pagine e sotto il mini player (che ci disegna sopra i suoi tasti).
 * [onPlayerPage] = la pagina aperta è quella del player: decide se il video sta in pagina o nel mini player.
 */
@OptIn(UnstableApi::class)
@Composable
fun VideoStageLayer(onPlayerPage: Boolean, slotExpected: Boolean = onPlayerPage) {
    DisposableEffect(Unit) {
        VideoStage.layers++
        onDispose { VideoStage.layers-- }
    }
    val now by Playback.now.collectAsState()
    val density = LocalDensity.current.density
    val hasVideo = now?.isVideo == true
    val host = VideoStage.host(onPlayerPage, VideoStage.slot != null, hasVideo, MiniDock.tucked, slotExpected)

    // L'ospite di adesso (l'attesa tiene quello di prima), da dove parte il volo e l'ultimo posto disegnato.
    var current by remember { mutableStateOf(VideoStage.Host.NONE) }
    var from by remember { mutableStateOf<Rect?>(null) }
    val last = remember { arrayOfNulls<Rect>(1) }
    val t = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val flight = remember { arrayOfNulls<Job>(1) }

    fun target(h: VideoStage.Host): Rect? = when (h) {
        VideoStage.Host.PAGE -> VideoStage.slot?.let { VideoStage.pageRect(it, density) }
        VideoStage.Host.MINI -> VideoStage.mini
        else -> null
    }

    // L'attesa della pagina non dura per sempre: se lo spazio non arriva il video sparisce.
    var waitedOut by remember { mutableStateOf(false) }
    LaunchedEffect(host == VideoStage.Host.WAIT) {
        waitedOut = false
        if (host == VideoStage.Host.WAIT) {
            delay(500)
            waitedOut = true
        }
    }

    val hostState by rememberUpdatedState(host)
    LaunchedEffect(Unit) {
        snapshotFlow { hostState to (target(hostState) != null) }.distinctUntilChanged().collect { (h, ready) ->
            when {
                h == VideoStage.Host.NONE -> {
                    flight[0]?.cancel()
                    current = h
                    from = null
                    last[0] = null
                    VideoStage.flying = false
                }
                h == VideoStage.Host.WAIT || !ready -> Unit
                h != current -> {
                    val start = last[0]
                    val fly = VideoStage.flies(current, h) && start != null
                    current = h
                    flight[0]?.cancel()
                    if (fly) {
                        from = start
                        VideoStage.flying = true
                        flight[0] = scope.launch {
                            try {
                                t.snapTo(0f)
                                t.animateTo(1f, tween(VideoStage.FLY_MS, easing = Motion.Standard))
                            } finally {
                                from = null
                                VideoStage.flying = false
                            }
                        }
                    } else {
                        from = null
                        VideoStage.flying = false
                    }
                }
            }
        }
    }
    // Finito il trascinamento in pagina (si è tornati indietro), il prossimo video riparte dritto.
    LaunchedEffect(current) { if (current != VideoStage.Host.PAGE) VideoStage.pull = 0f }

    val goal = if (host == current) target(current) else null
    val rect: Rect? = when {
        current == VideoStage.Host.NONE -> null
        host == VideoStage.Host.WAIT && waitedOut -> null
        goal == null -> last[0]
        else -> from?.let { lerp(it, goal, t.value) } ?: goal
    }
    last[0] = rect
    val miniShare = when {
        from != null -> if (current == VideoStage.Host.MINI) t.value else 1f - t.value
        current == VideoStage.Host.MINI -> 1f
        else -> VideoStage.slot?.let { MiniDock.shrink(VideoStage.pull, VideoStage.screenHeight) } ?: 0f
    }

    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                origin = it.positionInRoot()
                VideoStage.screenHeight = it.size.height.toFloat().coerceAtLeast(1f)
            },
    ) {
        if (rect == null || rect.width < 1f || rect.height < 1f) return@Box
        val shape = RoundedCornerShape(VideoStage.corner(miniShare).dp)
        Box(
            Modifier
                .offset { IntOffset((rect.left - origin.x).roundToInt(), (rect.top - origin.y).roundToInt()) }
                .layout { measurable, _ ->
                    val w = rect.width.roundToInt().coerceAtLeast(1)
                    val h = rect.height.roundToInt().coerceAtLeast(1)
                    val placeable = measurable.measure(Constraints.fixed(w, h))
                    layout(w, h) { placeable.place(0, 0) }
                }
                .clip(shape)
                .background(Color.Black),
        ) {
            val fill = VideoStage.fill && current == VideoStage.Host.PAGE
            // Barre nere dentro il file (tanti "21:9" di YouTube): il fotogramma intero si disegna più grande e il bordo
            // del posto taglia le barre. Solo se il posto ha già la forma dell'immagine (non a schermo intero).
            val crop by CanvasPlayer.videoCrop.collectAsState()
            val shown by CanvasPlayer.videoRatio.collectAsState()
            val cropNow = crop?.takeIf { !fill && VideoShape.cropFits(rect.width / rect.height, shown ?: 0f) }
            val viewRef = remember { arrayOfNulls<PlayerView>(1) }
            LetterboxWatch(viewRef, now?.title)
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).also { viewRef[0] = it }.apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                        player = CanvasPlayer.current()
                    }
                },
                // Se il motore è stato ricreato (dopo una chiusura) lo schermo passa a quello nuovo.
                update = { view ->
                    val p = if (now != null) CanvasPlayer.current() else null
                    if (p != null && view.player !== p) view.player = p
                    view.resizeMode = if (fill) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                },
                onRelease = {
                    it.player = null
                    if (viewRef[0] === it) viewRef[0] = null
                },
                modifier = if (cropNow == null) Modifier.fillMaxSize() else Modifier.layout { measurable, _ ->
                    val (x, y, fw, fh) = VideoShape.cropFrame(rect.width, rect.height, cropNow).let { listOf(it[0], it[1], it[2], it[3]) }
                    val placeable = measurable.measure(Constraints.fixed(fw.roundToInt().coerceAtLeast(1), fh.roundToInt().coerceAtLeast(1)))
                    layout(rect.width.roundToInt().coerceAtLeast(1), rect.height.roundToInt().coerceAtLeast(1)) {
                        placeable.place(x.roundToInt(), y.roundToInt())
                    }
                },
            )
            VideoPoster()
            // I comandi della pagina, solo quando il video è fermo al suo posto (non mentre vola).
            if (current == VideoStage.Host.PAGE && from == null) VideoStage.chrome?.invoke(this)
        }
    }
}

/** Pura: la miniatura si mostra finché non è arrivato il primo fotogramma di quel video (dopo un salto no). */
internal fun posterShown(loading: Boolean, link: String?, seenLink: String?): Boolean =
    loading && VideoSwipe.showsPoster(link, seenLink)

/**
 * Mentre il video arriva: la sua miniatura al posto del nero, con un punto che pulsa; al primo fotogramma si
 * dissolve nel video. Uguale in pagina e nel mini player (prima il mini player restava nero).
 */
@Composable
private fun BoxScope.VideoPoster() {
    val yt by YtPlayer.now.collectAsState()
    val n = yt
    var seenLink by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(n?.link, n?.loading, n?.stream) {
        if (n != null && n.stream != null && !n.loading) seenLink = n.link
        if (n?.stream == null) seenLink = null
    }
    val loading = n != null && n.loading && n.error == null && n.upcoming == null
    val poster = YtResolver.videoId(n?.link.orEmpty())
    AnimatedVisibility(
        visible = posterShown(loading, n?.link, seenLink),
        enter = fadeIn(tween(0)),
        exit = fadeOut(tween(Motion.ENTER_MS)),
        modifier = Modifier.matchParentSize(),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (poster != null) {
                coil3.compose.AsyncImage(
                    model = "https://i.ytimg.com/vi/$poster/hqdefault.jpg",
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            LoadingPulse(Modifier.align(Alignment.Center), color = Color.White)
        }
    }
}

/**
 * Guarda alcuni fotogrammi del video che suona (piccolissimi, con PixelCopy) per trovare barre nere già dentro il file:
 * dopo 1,5, 4, 8, 15 e 30 secondi di riproduzione. Le barre valgono se ci sono in almeno due fotogrammi e in tutti
 * quelli letti; [key] cambia col video e ricomincia.
 */
@Composable
private fun LetterboxWatch(viewRef: Array<PlayerView?>, key: Any?) {
    val fileRatio by CanvasPlayer.fileRatio.collectAsState()
    LaunchedEffect(key, fileRatio) {
        val ratio = fileRatio ?: return@LaunchedEffect
        val samples = mutableListOf<VideoShape.Crop?>()
        var played = 0L
        for (at in longArrayOf(1_500, 4_000, 8_000, 15_000, 30_000)) {
            // Conta solo il tempo in cui il video va davvero.
            while (played < at) {
                delay(250)
                if (CanvasPlayer.current()?.isPlaying == true) played += 250
            }
            val surface = viewRef[0]?.videoSurfaceView as? android.view.SurfaceView ?: continue
            val luma = grabLuma(surface, ratio) ?: continue
            val bars = VideoShape.bars(luma.first, luma.second, luma.third)
            // Un fotogramma scuro (bars null ma con poca luce) non dice nulla: lo si salta.
            if (bars == null && luma.first.count { it > 36 } < luma.first.size / 10) continue
            samples += bars
            val merged = VideoShape.merge(samples)
            if (merged != CanvasPlayer.videoCrop.value && (samples.size >= 2 || merged == null)) {
                com.platinum20.dashboard.diag.DiagLog.event("video", "barre ${merged ?: "nessuna"}")
                CanvasPlayer.reportCrop(merged)
            }
            if (bars == null) break
        }
    }
}

/** Un fotogramma 96 punti di larghezza, in luminosità 0..255; null se lo schermo non è pronto. */
private suspend fun grabLuma(surface: android.view.SurfaceView, ratio: Float): Triple<IntArray, Int, Int>? {
    if (!surface.holder.surface.isValid || surface.width <= 0 || surface.height <= 0) return null
    val w = 96
    val h = (w / ratio).roundToInt().coerceIn(16, 256)
    val bitmap = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val ok = kotlinx.coroutines.suspendCancellableCoroutine { cont ->
        runCatching {
            android.view.PixelCopy.request(surface, bitmap, { result ->
                if (cont.isActive) cont.resumeWith(Result.success(result == android.view.PixelCopy.SUCCESS))
            }, android.os.Handler(android.os.Looper.getMainLooper()))
        }.onFailure { if (cont.isActive) cont.resumeWith(Result.success(false)) }
    }
    if (!ok) {
        bitmap.recycle()
        return null
    }
    val px = IntArray(w * h)
    bitmap.getPixels(px, 0, w, 0, 0, w, h)
    bitmap.recycle()
    val luma = IntArray(px.size) { i ->
        val c = px[i]
        (((c shr 16) and 0xFF) * 299 + ((c shr 8) and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
    }
    return Triple(luma, w, h)
}
