package com.platinum20.dashboard.ui.screens

import androidx.compose.material.icons.outlined.QueueMusic
import com.platinum20.dashboard.capture.SavedLink
import com.platinum20.dashboard.capture.SavedLinks
import com.platinum20.dashboard.notes.NotesStore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.filled.ThumbUp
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
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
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
import com.platinum20.dashboard.media.youtube.YtVotes
import com.platinum20.dashboard.media.youtube.YtRatings
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.PersonAdd
import com.platinum20.dashboard.settings.AppSettings


/**
 * Player di YouTube dell'app: il video arriva direttamente nel player di Android (niente sito,
 * niente pubblicità). Comandi nostri sul video (tocco, doppio tocco ±10 s, trascina giù per
 * rimpicciolire), sotto titolo, canale, qualità, velocità, capitoli, descrizione, commenti e i prossimi video.
 * Il player è condiviso con la bolla e la notifica, quindi il video continua uscendo da qui.
 */
@OptIn(UnstableApi::class)
@Composable
fun YouTubeWatchScreen(
    url: String?,
    onBack: () -> Unit,
    onOpenQueue: () -> Unit = {},
    /** Tocco sul canale (foto o nome): la pagina con tutti i suoi video. */
    onOpenChannel: (YtChannel) -> Unit = {},
) {
    val context = LocalContext.current
    val now by YtPlayer.now.collectAsState()
    // Avvisi brevi del player (es. sottotitoli che YouTube non dà): il video intanto continua.
    androidx.compose.runtime.LaunchedEffect(now?.notice) {
        now?.notice?.let {
            com.platinum20.dashboard.capture.CaptureFeedback.tell(context, it)
            YtPlayer.consumeNotice()
        }
    }
    val feed by YouTubeStore.subscriptions.collectAsState()
    var fullscreen by rememberSaveable { mutableStateOf(false) }
    var panel by rememberSaveable { mutableStateOf<WatchPanel?>(null) }
    var showDescription by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(url) { url?.let { YtPlayer.play(context, it) } }

    val currentId = now?.stream?.id ?: url?.let { YtResolver.videoId(it) }
    val related = now?.stream?.related.orEmpty().filter { !it.isShort && it.id != currentId }
    val fromSubs = feed.data.orEmpty().filter { !it.isShort && it.id != currentId }.take(30)
    // Come nell'app di YouTube: prima i correlati, se non ci sono i nuovi dai canali che segui.
    val upNext = related.ifEmpty { fromSubs }
    // Finito un video parte il successivo della lista.
    LaunchedEffect(upNext.map { it.id }, currentId) {
        YtPlayer.queue = listOfNotNull(currentId?.let { "https://www.youtube.com/watch?v=$it" }) + upNext.map { it.watchUrl }
    }
    // Si caricano subito (giro 2, 1.566): sotto il video c'è l'anteprima del primo commento.
    val thread = now?.stream?.id?.let { commentsFor(it) }
    val scope = rememberCoroutineScope()

    val inPip = rememberPictureInPicture(enabled = now?.playing == true)
    FullscreenEffect(enabled = fullscreen && !inPip)
    // Mentre un video va lo schermo non si spegne (soprattutto a schermo intero, dove nessuno lo tocca).
    val rootView = androidx.compose.ui.platform.LocalView.current
    val keepOn = now?.playing == true
    androidx.compose.runtime.DisposableEffect(rootView, keepOn) {
        rootView.keepScreenOn = keepOn
        onDispose { rootView.keepScreenOn = false }
    }
    BackHandler(enabled = fullscreen) { fullscreen = false }

    val immersive = fullscreen || inPip
    // Trascinando giù il video lui segue il dito e rimpicciolisce, la pagina sotto sbiadisce; lasciato
    // abbastanza in basso (o col tasto giù) vola sulla miniatura del mini player, dove sta davvero.
    val dismiss = remember { Animatable(0f) }
    val dock = remember { Animatable(0f) }
    var screenHeight by remember { mutableIntStateOf(1) }
    var flyFrom by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val videoAt = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    val density = LocalDensity.current.density
    fun videoStart() = videoAt[0]?.takeIf { it.isAttached }?.boundsInRoot()
    fun videoNow(start: androidx.compose.ui.geometry.Rect): androidx.compose.ui.geometry.Rect {
        // Il mini player non ancora misurato: si punta comunque in basso a sinistra.
        val target = MiniDock.target(density)
            ?: MiniDock.thumb(androidx.compose.ui.geometry.Rect(0f, 0f, start.right, screenHeight.toFloat()), false, true, density)
        return flyFrom?.let { MiniDock.fly(it, target, dock.value) }
            ?: MiniDock.dragged(start, target, dismiss.value, screenHeight.toFloat())
    }
    fun pageFade() = (1f - MiniDock.shrink(dismiss.value, screenHeight.toFloat())) * (1f - dock.value)
    fun dockAway() {
        if (flyFrom != null) return
        val from = videoStart()?.let { videoNow(it) } ?: return onBack()
        flyFrom = from
        MiniDock.docking = true
        // Si torna subito alla pagina di prima (che entra sotto), intanto il video vola.
        onBack()
        scope.launch {
            try {
                dock.animateTo(1f, tween(MiniDock.FLY_MS, easing = Motion.Standard))
            } finally {
                MiniDock.docking = false
            }
        }
    }
    val background = if (immersive) Color.Black else MaterialTheme.colorScheme.background
    Surface(
        color = Color.Transparent,
        contentColor = if (immersive) Color.White else MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { screenHeight = it.height.coerceAtLeast(1) }
            .drawBehind { drawRect(background, alpha = if (immersive) 1f else pageFade()) },
    ) {
        Column(if (immersive) Modifier.fillMaxSize() else Modifier.fillMaxSize().statusBarsPadding()) {
            VideoArea(
                now = now,
                fullscreen = fullscreen,
                inPip = inPip,
                onBack = { if (immersive) onBack() else dockAway() },
                onToggleFullscreen = { fullscreen = !fullscreen },
                onRetry = { (now?.link ?: url)?.let { YtPlayer.play(context, it) } },
                onDragBy = { amount ->
                    if (flyFrom == null) scope.launch { dismiss.snapTo((dismiss.value + amount).coerceAtLeast(0f)) }
                },
                onDragEnd = { velocity ->
                    if (dismiss.value > screenHeight * 0.15f || velocity > 1_200f) {
                        dockAway()
                    } else {
                        scope.launch { dismiss.animateTo(0f, Motion.gesture()) }
                    }
                },
                modifier = if (immersive) Modifier.fillMaxSize() else Modifier
                    // Sopra la lista: scendendo il video le passa davanti.
                    .zIndex(1f)
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .onGloballyPositioned { videoAt[0] = it }
                    // Il video cambia davvero misura e posto (non solo il disegno): la superficie del
                    // video sul telefono segue il layout, mentre ignorava scala e spostamento del layer.
                    .layout { measurable, constraints ->
                        val start = videoStart()
                        val layer = start?.let { MiniDock.layer(it, videoNow(it)) }
                        val w = constraints.maxWidth
                        val h = constraints.maxHeight
                        val placeable = if (layer == null) measurable.measure(constraints) else measurable.measure(
                            androidx.compose.ui.unit.Constraints.fixed(
                                (w * layer.scaleX).roundToInt().coerceAtLeast(1),
                                (h * layer.scaleY).roundToInt().coerceAtLeast(1),
                            )
                        )
                        layout(w, h) {
                            placeable.place((layer?.dx ?: 0f).roundToInt(), (layer?.dy ?: 0f).roundToInt())
                        }
                    },
                onOpenQueue = onOpenQueue,
            )
            if (immersive) return@Column

            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            val stream0 = now?.stream
            // Toccato "Commenti" o "Correlati": la lista scorre fino a loro.
            LaunchedEffect(panel) {
                if (panel != null && stream0 != null) {
                    // Con i commenti aperti capitoli e descrizione spariscono: i commenti sono subito dopo il titolo.
                    listState.animateScrollToItem(1)
                }
            }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = pageFade() },
            ) {
                val stream = now?.stream
                // Giro 2 (1.566): niente card, si legge come YouTube. Titolo, riga con "altro", canale, tasti; poi
                // capitoli in fila, l'anteprima dei commenti e subito i prossimi video in grande.
                item(key = "title") { TitleBlock(now, stream, showDescription, onDescription = { showDescription = !showDescription }, onOpenChannel = onOpenChannel) }
                if (stream != null) {
                    if (showDescription && panel == null && stream.description.isNotBlank()) item(key = "desc") { Description(stream) }
                    if (panel == null && stream.chapters.size > 1) item(key = "chapters") { Chapters(stream.chapters) }
                    if (panel == null) item(key = "comments-peek") {
                        CommentsPeek(thread) { panel = WatchPanel.COMMENTS }
                    }
                    if (panel == WatchPanel.COMMENTS) {
                        item(key = "comments-h") {
                            CardTitle("Commenti", trailing = {
                                Text(
                                    "Chiudi",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.clip(MaterialTheme.shapes.small).clickable { panel = null }.padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                            })
                        }
                        if (thread != null && thread.loaded && !thread.disabled && !(thread.failed && thread.comments.isEmpty())) {
                            item(key = "comments-new") {
                                CommentField("Aggiungi un commento…", "") { text ->
                                    YtCommentActions.post(context, stream.id, text)
                                    thread.comments.add(0, myComment(text))
                                }
                            }
                        }
                        when {
                            thread == null || !thread.loaded -> item(key = "comments-l") { PlaceholderList(rows = 3, thumb = false, label = "Carico i commenti") }
                            thread.failed && thread.comments.isEmpty() -> item(key = "comments-f") {
                                // La riga di stato di ogni errore (giro 2, 5).
                                StatusRow("Commenti non caricati", warn = true, action = "Riprova", onAction = { scope.launch { thread.load(stream.id, null) } }, start = 0.dp)
                            }
                            thread.comments.isEmpty() -> item(key = "comments-e") {
                                Text(
                                    if (thread.disabled) "Commenti disattivati" else "Niente commenti",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            else -> {
                                items(thread.comments.size, key = { "c$it" }) { CommentRow(stream.id, thread.comments[it]) }
                                if (thread.next != null) item(key = "comments-more") {
                                    MoreButton(thread.loading, "Altri commenti") { scope.launch { thread.loadMore(stream.id) } }
                                }
                            }
                        }
                    }
                }
                // I prossimi video stanno sempre sotto, in grande come nella Home di YouTube (giro 2).
                if (stream != null && panel != WatchPanel.COMMENTS) {
                    if (upNext.isEmpty()) {
                        item(key = "next-e") { Text("Niente video correlati", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        item(key = "next-h") { CardTitle(if (related.isEmpty()) "Dai canali che segui" else "Prossimi", modifier = Modifier.padding(top = 4.dp)) }
                        items(upNext, key = { it.id }) { video -> VideoCard(video, onClick = { YtPlayer.play(context, video.watchUrl) }) }
                    }
                }
            }
        }
    }
}

/**
 * Il video con i nostri comandi: tocco = mostra/nasconde, doppio tocco a sinistra/destra = ∓10 s,
 * trascinare giù = torna indietro lasciando il video nella bolla, swipe su = schermo intero;
 * a schermo intero su/giù regola il volume.
 */
@OptIn(UnstableApi::class)
@Composable
private fun VideoArea(
    now: YtNow?,
    fullscreen: Boolean,
    inPip: Boolean,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onRetry: () -> Unit,
    onDragBy: (Float) -> Unit,
    onDragEnd: (velocity: Float) -> Unit,
    modifier: Modifier,
    onOpenQueue: () -> Unit = {},
) {
    val context = LocalContext.current
    val player = remember { YtPlayer.player(context) }
    var controls by remember { mutableStateOf(true) }
    var seekFlash by remember { mutableIntStateOf(0) }
    var flashKey by remember { mutableIntStateOf(0) }
    val playing = now?.playing == true
    // Volume regolato col dito a schermo intero: il valore (0..1) e se l'indicatore è visibile.
    val audio = remember { context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager }
    var volume by remember { mutableStateOf(0f) }
    var volumeShown by remember { mutableStateOf(false) }
    var volumeDragging by remember { mutableStateOf(false) }
    var volumeKeys by remember { mutableIntStateOf(0) }
    val haptic = rememberHaptic()
    val gestureTop by rememberUpdatedState(WindowInsets.systemGestures.getTop(LocalDensity.current))
    val gestureBottom by rememberUpdatedState(WindowInsets.systemGestures.getBottom(LocalDensity.current))
    val gestureLeft by rememberUpdatedState(WindowInsets.systemGestures.getLeft(LocalDensity.current, androidx.compose.ui.unit.LayoutDirection.Ltr))
    val gestureRight by rememberUpdatedState(WindowInsets.systemGestures.getRight(LocalDensity.current, androidx.compose.ui.unit.LayoutDirection.Ltr))
    // Scorrimento di lato sul video: dove si era quando è partito e dove si lascerà (null = nessuno).
    var swipeFrom by remember { mutableLongStateOf(0L) }
    var swipeAt by remember { mutableStateOf<Long?>(null) }
    var swipeDuration by remember { mutableLongStateOf(0L) }
    val isLive by rememberUpdatedState(now?.stream?.hlsUrl != null)
    // Il video di cui si è già visto un fotogramma: da lì in poi un salto non rimette la miniatura.
    var seenLink by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(now?.link, now?.loading, now?.stream) {
        if (now != null && now.stream != null && !now.loading) seenLink = now.link
        // Video riaperto da capo (flussi ancora da trovare): torna la miniatura.
        if (now?.stream == null) seenLink = null
    }
    // Pinch a schermo intero: true = il video riempie lo schermo (niente bande), con un avviso breve.
    var fill by rememberSaveable { mutableStateOf(false) }
    var fillHint by remember { mutableIntStateOf(0) }
    val zoomed = fill && fullscreen && !inPip
    // A schermo intero i tasti del volume passano da qui: si vede la nostra barra, non quella di sistema.
    val keysActive = fullscreen && !inPip
    androidx.compose.runtime.DisposableEffect(keysActive) {
        FullscreenVolume.active = keysActive
        onDispose { FullscreenVolume.active = false }
    }
    LaunchedEffect(Unit) {
        FullscreenVolume.changes.collect {
            val stream = android.media.AudioManager.STREAM_MUSIC
            val max = audio.getStreamMaxVolume(stream)
            volume = if (max > 0) audio.getStreamVolume(stream) / max.toFloat() else 0f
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
    // Con il fumetto del menu aperto i comandi restano.
    val menuOpen = ActionBubble.actions != null || VideoSettings.open || QueueOpen.open
    LaunchedEffect(controls, playing, flashKey, menuOpen) {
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

    Box(
        modifier
            .background(Color.Black)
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
                if (!fullscreen || inPip) return@pointerInput
                // Due dita a schermo intero: pinch per riempire o adattare. Visto per primo e consumato,
                // così il trascinamento del volume si ferma e non cambia nulla mentre si pizzica.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var zoom = 1f
                    var decided = false
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val fingers = event.changes.count { it.pressed }
                        if (fingers >= 2) {
                            zoom *= event.calculateZoom()
                            if (!decided) {
                                VideoSwipe.pinchFill(zoom, fill)?.let {
                                    fill = it
                                    fillHint++
                                    decided = true
                                }
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(fullscreen, inPip) {
                if (!fullscreen || inPip) return@pointerInput
                // A schermo intero (telefono in orizzontale) su/giù è il volume del telefono.
                val stream = android.media.AudioManager.STREAM_MUSIC
                val max = audio.getStreamMaxVolume(stream)
                val deadZone = 40.dp.toPx()
                // Bordi alto e basso: i gesti di sistema più un margine, così tendina e chiusura non toccano il volume.
                val margin = 32.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val h = size.height.toFloat()
                    if (!VideoSwipe.volumeCanStart(down.position.y, h, gestureTop + margin, gestureBottom + margin)) return@awaitEachGesture
                    var armed = false
                    var anchorY = 0f
                    var start = 0
                    var last = 0
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed || event.changes.count { it.pressed } > 1) break
                            if (!armed) {
                                if (change.isConsumed) break
                                val d = change.position - down.position
                                if (!VideoSwipe.volumeArmed(d.x, d.y, deadZone)) continue
                                armed = true
                                // Si conta dal punto in cui finisce la zona morta: niente salto iniziale.
                                anchorY = change.position.y
                                start = audio.getStreamVolume(stream)
                                last = start
                                volume = if (max > 0) start / max.toFloat() else 0f
                                volumeShown = true
                                volumeDragging = true
                            }
                            change.consume()
                            val level = VideoSwipe.volumeAfter(start, max, anchorY - change.position.y, h)
                            if (level != last) {
                                audio.setStreamVolume(stream, level, 0)
                                last = level
                                // Una piccola vibrazione a ogni tacca.
                                haptic(Haptic.TICK)
                            }
                            volume = if (max > 0) level / max.toFloat() else 0f
                        }
                    } finally {
                        volumeDragging = false
                    }
                }
            }
            .pointerInput(fullscreen, inPip) {
                if (fullscreen || inPip) return@pointerInput
                val tracker = VelocityTracker()
                // Misurato sullo schermo: la pagina scende con il dito, quindi la posizione sul video resta ferma.
                var travelled = 0f
                detectVerticalDragGestures(
                    onDragStart = {
                        tracker.resetTracking()
                        travelled = 0f
                    },
                    onDragEnd = {
                        val velocity = tracker.calculateVelocity().y
                        // Swipe su: il video si apre a schermo intero, la pagina resta dov'è.
                        if (VideoSwipe.opensFullscreen(travelled, velocity, 48.dp.toPx())) {
                            onDragEnd(0f)
                            onToggleFullscreen()
                        } else {
                            onDragEnd(velocity)
                        }
                    },
                    onDragCancel = { onDragEnd(0f) },
                    onVerticalDrag = { change, amount ->
                        travelled += amount
                        tracker.addPosition(change.uptimeMillis, androidx.compose.ui.geometry.Offset(0f, travelled))
                        onDragBy(amount)
                    },
                )
            }
            .pointerInput(fullscreen, inPip) {
                if (inPip) return@pointerInput
                // Di lato dal centro del video: avanti e indietro piano, come il volume ma orizzontale.
                // Ultimo della catena, così vede il dito prima del trascinamento verticale della pagina.
                val margin = 24.dp.toPx()
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    if (isLive || !SeekSwipe.canStart(down.position.x, w, gestureLeft + margin, gestureRight + margin)) return@awaitEachGesture
                    if (fullscreen && !VideoSwipe.volumeCanStart(down.position.y, h, gestureTop + margin, gestureBottom + margin)) return@awaitEachGesture
                    var armed = false
                    var anchorX = 0f
                    var commit = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (event.changes.count { it.pressed } > 1) break
                            if (!change.pressed) {
                                commit = armed
                                break
                            }
                            if (!armed) {
                                if (change.isConsumed) break
                                val d = change.position - down.position
                                if (!SeekSwipe.armed(d.x, d.y, slop)) continue
                                val p = YtPlayer.current() ?: break
                                val duration = p.duration.takeIf { it > 0 } ?: break
                                armed = true
                                // Si conta dal punto in cui parte il gesto: niente salto iniziale.
                                anchorX = change.position.x
                                swipeFrom = p.currentPosition.coerceAtLeast(0)
                                swipeDuration = duration
                                swipeAt = swipeFrom
                                // Si vede la barra del tempo: il pallino e l'anteprima si muovono lì.
                                controls = true
                            }
                            change.consume()
                            val before = swipeAt ?: swipeFrom
                            val target = SeekSwipe.target(swipeFrom, change.position.x - anchorX, w, swipeDuration)
                            if (SeekSwipe.ticks(before, target, swipeDuration)) haptic(Haptic.TICK)
                            swipeAt = target
                        }
                    } finally {
                        val target = swipeAt
                        if (commit && target != null && target != swipeFrom) YtPlayer.seekTo(context, target)
                        swipeAt = null
                        // I comandi restano ancora 3 secondi dopo il salto, poi spariscono da soli.
                        flashKey++
                    }
                }
            },
    ) {
        AndroidView(
            factory = { ctx ->
                // Su TextureView: così il video si rimpicciolisce davvero mentre vola nel mini player.
                (android.view.LayoutInflater.from(ctx).inflate(com.platinum20.dashboard.R.layout.video_texture_player, null) as PlayerView).apply {
                    this.player = player
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            // Se il player è stato ricreato (dopo una chiusura) lo schermo passa a quello nuovo.
            update = { view ->
                YtPlayer.current()?.let { if (view.player !== it) view.player = it }
                view.resizeMode = if (zoomed) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
            },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize(),
        )

        val error = now?.error
        val upcoming = now?.upcoming
        when {
            upcoming != null -> PremiereWait(
                upcoming,
                videoId = YtResolver.videoId(now?.link.orEmpty()).orEmpty(),
                title = com.platinum20.dashboard.media.CanvasPlayer.now.value?.item?.title.orEmpty(),
                onRetry = onRetry,
            )
            // La stessa riga di stato di ogni errore, nel riquadro del video (giro 2, 5).
            error != null -> StatusRow(error, warn = true, action = "Riprova", onAction = onRetry, modifier = Modifier.align(Alignment.Center).padding(horizontal = 8.dp))
        }
        // Mentre il video arriva (1.357): la sua miniatura al posto del nero con la rotella, con un punto che
        // pulsa piano; al primo fotogramma si dissolve nel video.
        // Dopo un salto (doppio tocco, barra) invece resta fermo l'ultimo fotogramma finché arriva il punto nuovo.
        val poster = YtResolver.videoId(now?.link.orEmpty())
        val loadingNow = now?.loading != false && error == null && upcoming == null
        val firstLoad = VideoSwipe.showsPoster(now?.link, seenLink)
        androidx.compose.animation.AnimatedVisibility(
            visible = loadingNow && firstLoad,
            enter = androidx.compose.animation.fadeIn(tween(0)),
            exit = androidx.compose.animation.fadeOut(tween(Motion.ENTER_MS)),
            modifier = Modifier.matchParentSize(),
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                if (poster != null) {
                    coil3.compose.AsyncImage(
                        model = "https://i.ytimg.com/vi/$poster/hqdefault.jpg",
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                LoadingPulse(Modifier.align(Alignment.Center), color = Color.White)
            }
        }

        // Salto lento a caricare: solo il punto che pulsa sopra il fotogramma fermo (dopo un attimo, così
        // i salti veloci non fanno lampeggiare nulla).
        var slowSeek by remember { mutableStateOf(false) }
        LaunchedEffect(loadingNow && !firstLoad) {
            slowSeek = false
            if (loadingNow && !firstLoad) {
                delay(400)
                slowSeek = true
            }
        }
        if (slowSeek && loadingNow && !firstLoad && swipeAt == null) LoadingPulse(Modifier.align(Alignment.Center), color = Color.White)

        // Il segno del doppio tocco sul lato toccato: i secondi sommati (+10, +20, …). Solo il testo, senza bolla
        // (Antonio, 1.527): un'ombra lo tiene leggibile anche sulle scene chiare.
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
        if (!inPip && error == null) SponsorSkipButton(Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 64.dp))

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
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }

        // L'indicatore del volume: una barra verticale tutta a sinistra, col dito o coi tasti.
        AnimatedVisibility(
            visible = volumeShown && fullscreen && !inPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp),
        ) {
            Column(
                Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // In cima la tacca attuale, sotto l'icona: barra al centro, con lo stesso spazio sopra e sotto.
                val maxLevel = remember { audio.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC) }
                Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                    Text(
                        VideoSwipe.volumeStep(volume, maxLevel).toString(),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                    )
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

        AnimatedVisibility(visible = (controls || swipeAt != null) && !inPip && error == null, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f))) {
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
                // In alto a destra: la rotella (qualità, velocità, sottotitoli, ripeti) e la coda.
                Row(Modifier.align(Alignment.TopEnd).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    val stream = now?.stream
                    if (stream != null) {
                        IconButton(onClick = { flashKey++; VideoSettings.open = true }) {
                            Icon(Icons.Outlined.Settings, contentDescription = "Impostazioni del video", tint = Color.White)
                        }
                    }
                    IconButton(onClick = onOpenQueue) {
                        Icon(Icons.Outlined.QueueMusic, contentDescription = Says.QUEUE, tint = Color.White)
                    }
                }
                // Indietro · play · avanti nello stesso ordine del player della musica (revisione congrua 46); il doppio
                // tocco sui lati resta il salto di 10 secondi.
                Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    IconButton(onClick = { com.platinum20.dashboard.media.Playback.previous(); flashKey++ }, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = Says.PREVIOUS, tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                    IconButton(
                        onClick = { YtPlayer.toggle(context); flashKey++ },
                        modifier = Modifier.size(72.dp),
                    ) {
                        Icon(
                            if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playing) "Pausa" else "Riproduci",
                            tint = Color.White,
                            modifier = Modifier.size(52.dp),
                        )
                    }
                    IconButton(onClick = { com.platinum20.dashboard.media.Playback.next(); flashKey++ }, modifier = Modifier.size(56.dp)) {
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
                        onInteract = { flashKey++ },
                    )
                }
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

/** Cosa si apre sotto al video: i commenti o i correlati (mai tutti e due in automatico). */
private enum class WatchPanel { COMMENTS, RELATED }

@Composable
private fun TitleBlock(
    now: YtNow?,
    stream: YtStream?,
    descriptionOpen: Boolean,
    onDescription: () -> Unit,
    onOpenChannel: (YtChannel) -> Unit = {},
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stream?.title ?: when {
                now?.upcoming != null -> com.platinum20.dashboard.media.CanvasPlayer.now.value?.item?.title?.ifBlank { null } ?: "Anteprima in arrivo"
                now?.error != null -> "Video non disponibile"
                else -> "Caricamento…"
            },
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            // Tenendo premuto il titolo si salva il video nelle note.
            modifier = Modifier.pointerInput(stream?.id) {
                detectTapGestures(onLongPress = {
                    stream?.let { SavedLinks.offer(SavedLink.Media(YtPlayer.resumeEntry(it, 0, 0, System.currentTimeMillis()))) }
                })
            },
        )
        if (stream == null) return@Column
        val showDislikes by AppSettings.dislikes.collectAsState()
        val votes = if (showDislikes) votesFor(stream.id) else null
        val sponsor by SponsorBlock.state.collectAsState()
        val sponsorOn by AppSettings.sponsorBlock.collectAsState()
        val actions by AppSettings.sponsorActions.collectAsState()
        val label = sponsor?.takeIf { sponsorOn && it.videoId == stream.id }?.let { SponsorBlock.label(it.segments, actions) }
        // Visualizzazioni · quando · "altro": toccandola si apre la descrizione (giro 2: non occupa spazio se non la leggi).
        val meta = listOfNotNull(
            stream.views.takeIf { it >= 0 }?.let { "${compactCount(it)} visualizzazioni" },
            stream.uploaded.takeIf { it.isNotBlank() }?.let { YtText.age(it, System.currentTimeMillis()) },
        ).joinToString(" · ")
        val hasDescription = stream.description.isNotBlank()
        Text(
            androidx.compose.ui.text.buildAnnotatedString {
                append(meta)
                if (hasDescription) {
                    if (meta.isNotEmpty()) append(" · ")
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)) { append(if (descriptionOpen) "meno" else "altro") }
                }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (hasDescription) Modifier.clip(MaterialTheme.shapes.small).clickable(onClickLabel = "Descrizione", onClick = onDescription) else Modifier,
        )
        ChannelRow(stream, onOpenChannel)
        // SponsorBlock: tutto il video è promozione (es. prodotto avuto dal marchio).
        if (label != null) {
            Row(
                Modifier.clip(CircleShape).background(Color(label.color).copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(label.color)))
                Spacer(Modifier.width(6.dp))
                Text(label.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        YtFavorites.init(context)
        val favorites by YtFavorites.items.collectAsState()
        val liked = favorites.any { it.id == stream.id }
        val haptic = rememberHaptic()
        YtRatings.init(context)
        val dislikes by YtRatings.dislikes.collectAsState()
        val disliked = stream.id in dislikes
        // Una fila di tasti sotto il titolo (1.563, mockup spotify-redesign 03): il canale ha la sua card sotto.
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            PillButton(
                icon = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                // Se YouTube nasconde i Mi piace si usa la stima di Return YouTube Dislike.
                label = (stream.likes.takeIf { it > 0 } ?: votes?.likes?.takeIf { it > 0 })?.let { compactCount(it) },
                selected = liked,
                description = if (liked) "Togli Mi piace" else "Mi piace",
            ) {
                haptic(if (liked) Haptic.TICK else Haptic.CONFIRM)
                YtFavorites.toggle(
                    context,
                    YtVideo(stream.id, stream.title, stream.channel, "", null, durationSec = stream.durationSec.toInt(), channelAvatar = stream.channelAvatar),
                )
            }
            // Salva = un tocco salva per dopo (con "Annulla"), un altro tocco lo toglie: niente fumetto che ripete "Salva".
            NotesStore.init(context)
            val notes by NotesStore.data.collectAsState()
            val link = remember(stream.id) { SavedLink.Media(YtPlayer.resumeEntry(stream, 0, 0, System.currentTimeMillis())) }
            val saved = remember(notes.notes, link) { SavedLinks.notesWith(notes.notes, link).isNotEmpty() }
            PillButton(
                icon = if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                label = if (saved) "Salvato" else "Salva",
                selected = saved,
                description = if (saved) "Togli dai salvati" else "Salva",
            ) {
                haptic(if (saved) Haptic.TICK else Haptic.CONFIRM)
                if (saved) SavedLinks.remove(context, link) else SavedLinks.save(context, link)
            }
            // Come in ogni fumetto (Antonio 2026-11-26): Copia › Manda a…, con titolo, canale e link.
            PillButton(icon = Icons.Outlined.Share, label = "Condividi", selected = false, description = Says.SHARE) {
                val text = com.platinum20.dashboard.share.ShareTexts.media(stream.title, stream.channel, "https://youtu.be/${stream.id}")
                ActionBubble.show(
                    BubbleHead("Condividi", stream.title),
                    *shareRows(
                        copy = { Clip.copy(context, "Testo", text, "Copiato") },
                        copyTitle = "Copia",
                        copyDetail = com.platinum20.dashboard.share.ShareTexts.preview(text),
                        pdf = null,
                        send = { runCatching { shareText(context, text) } },
                ).toTypedArray(),
                )
            }
            // In fondo, dopo Mi piace · Salva · Condividi come nella musica (giro 2, 11): tasto vero come il Mi piace; accanto il numero stimato da Return YouTube Dislike, se acceso.
            PillButton(
                icon = if (disliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                label = votes?.dislikes?.takeIf { it >= 0 }?.let { compactCount(it) },
                selected = disliked,
                description = if (disliked) "Togli Non mi piace" else "Non mi piace",
            ) {
                haptic(if (disliked) Haptic.TICK else Haptic.CONFIRM)
                YtRatings.toggleDislike(context, stream.id)
            }
        }
    }
}

/** La riga del canale sotto il titolo (giro 2, senza card): foto, nome (apre il canale), iscritti e Iscriviti. */
@Composable
private fun ChannelRow(stream: YtStream, onOpenChannel: (YtChannel) -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val channelId = YtResolver.channelId(stream.channelUrl)
    YtRatings.init(context)
    val changedSubs by YtRatings.subscribed.collectAsState()
    val channels by YouTubeStore.channels.collectAsState()
    // Per sapere se sei già iscritto serve la lista dei canali (presa dalla cache se recente).
    LaunchedEffect(Unit) { YouTubeStore.refreshChannels(context) }
    val subscribed = channelId != null && YtRatings.isSubscribed(channelId, changedSubs, channels.data)
    run {
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                .then(if (channelId != null) Modifier.clickable { onOpenChannel(YtChannel(channelId, stream.channel, stream.channelAvatar)) } else Modifier)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (stream.channel.isNotBlank()) {
                ChannelAvatar(stream.channelAvatar, stream.channel, 40)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(stream.channel, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                stream.subscribers.takeIf { it >= 0 }?.let {
                    Text("${compactCount(it)} iscritti", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            if (channelId != null) CanvasButton(
                if (subscribed) "Iscritto" else "Iscriviti",
                onClick = {
                    haptic(if (subscribed) Haptic.TICK else Haptic.CONFIRM)
                    val ok = YtRatings.toggleSubscribe(context, channelId, subscribed) {
                        CaptureFeedback.tell(context, "YouTube non ha preso l'iscrizione, riprova")
                    }
                    if (!ok) CaptureFeedback.tell(context, "Collega YouTube in Impostazioni › Account")
                },
                primary = !subscribed,
            )
        }
    }
}

/** L'anteprima dei commenti sotto il video (giro 2, come YouTube): quanti e il primo; toccandola si aprono tutti. */
@Composable
private fun CommentsPeek(thread: CommentThread?, onOpen: () -> Unit) {
    val first = thread?.comments?.firstOrNull()
    if (thread != null && thread.loaded && thread.disabled) return
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.glassCard)
            .bouncyPress(0.98f).clickable(onClickLabel = "Apri i commenti", onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text("Commenti", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (first != null) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            ChannelAvatar(first.avatar, first.author, 24)
            Spacer(Modifier.width(10.dp))
            Text(first.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        } else Text(
            if (thread == null || !thread.loaded) "Carico…" else "Niente commenti · scrivi il primo",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Tastino tondo: sempre su una riga sola; senza [label] resta solo l'icona. */
@Composable
internal fun PillButton(
    icon: ImageVector,
    label: String?,
    selected: Boolean,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .clip(CircleShape)
            // Sul colore del player audio prende il colore del testo intorno (giro 2, 11): stessa pillola in video e musica.
            .background(if (selected) androidx.compose.material3.LocalContentColor.current else androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.12f))
            .bouncyPress()
            .clickable(onClickLabel = description, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ink = androidx.compose.material3.LocalContentColor.current
        val color = if (selected) (if (ink.luminance() > 0.5f) Color.Black else Color.White) else ink
        Icon(icon, contentDescription = if (label == null) description else null, tint = color, modifier = Modifier.size(18.dp))
        if (label != null) {
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Descrizione in una card grande (sotto non c'è altro): molte righe, tocca per leggerla tutta. I link sono veri: un video di
 * YouTube parte qui, gli altri si copiano (niente browser esterno).
 */
@Composable
private fun Description(stream: YtStream) {
    val context = LocalContext.current
    var expanded by rememberSaveable(stream.id) { mutableStateOf(false) }
    val linkColor = MaterialTheme.colorScheme.primary
    val text = remember(stream.description, linkColor) {
        val raw = stream.description
        androidx.compose.ui.text.buildAnnotatedString {
            var at = 0
            for (range in YtText.links(raw)) {
                append(raw.substring(at, range.first))
                val link = raw.substring(range)
                val url = if (link.startsWith("http")) link else "https://$link"
                withLink(
                    LinkAnnotation.Clickable(
                        tag = url,
                        styles = TextLinkStyles(SpanStyle(color = linkColor)),
                        linkInteractionListener = {
                            if (YtResolver.videoId(url) != null) {
                                YtPlayer.play(context, url)
                            } else {
                                Clip.copy(context, "Link", url, "Link copiato")
                            }
                        },
                    )
                ) { append(link) }
                at = range.last + 1
            }
            append(raw.substring(at))
        }
    }
    var overflows by remember(stream.id) { mutableStateOf(false) }
    run {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClickLabel = if (expanded) "Riduci la descrizione" else "Leggi tutta la descrizione",
                ) { expanded = !expanded }
                .clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.glassCard)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (expanded) Int.MAX_VALUE else DESCRIPTION_LINES,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
            )
            if (!expanded && overflows) {
                Text(
                    "altro",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

/** Righe della descrizione chiusa: dal 1.563 è una card fra le altre, si apre toccandola. */
private const val DESCRIPTION_LINES = 12

/** I capitoli in una fila che scorre (giro 2): ora e nome, quello di adesso col bordo colorato; un tocco salta lì. */
@Composable
private fun Chapters(chapters: List<YtChapter>) {
    val context = LocalContext.current
    val engine by com.platinum20.dashboard.media.CanvasPlayer.now.collectAsState()
    val position = engine?.positionMs ?: 0L
    val current = chapters.indexOfLast { it.startSec * 1000L <= position }
    val rowState = androidx.compose.foundation.lazy.rememberLazyListState()
    // La fila segue il video: il capitolo di adesso resta in vista.
    LaunchedEffect(current) { if (current >= 0) rowState.animateScrollToItem((current - 1).coerceAtLeast(0)) }
    val accent = MaterialTheme.colorScheme.primary
    LazyRow(state = rowState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(chapters.size, key = { "ch$it" }) { i ->
            val chapter = chapters[i]
            val now = i == current
            Column(
                Modifier.widthIn(max = 200.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.glassTile)
                    .then(if (now) Modifier.border(1.dp, accent, MaterialTheme.shapes.medium) else Modifier)
                    .bouncyPress(0.96f).clickable { YtPlayer.seekTo(context, chapter.startSec * 1000L) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    formatDuration(chapter.startSec * 1000L) + if (now) " · adesso" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (now) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(chapter.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Commenti (o risposte a un commento) caricati a pagine, come nell'app di YouTube. */
private class CommentThread {
    val comments = mutableStateListOf<YtComment>()
    var next by mutableStateOf<Page?>(null)
    var loading by mutableStateOf(false)
    var loaded by mutableStateOf(false)
    /** L'ultima richiesta non è andata (rete): un errore non deve sembrare "nessun commento". */
    var failed by mutableStateOf(false)
    /** I commenti li ha spenti l'autore. */
    var disabled by mutableStateOf(false)

    suspend fun load(videoId: String, page: Page?) {
        if (loading) return
        loading = true
        runCatching { YtResolver.comments(videoId, page) }
            .onSuccess {
                comments.addAll(it.comments)
                next = it.next
                disabled = it.disabled
                failed = false
            }
            .onFailure { failed = true }
        loading = false
        loaded = true
    }

    suspend fun loadMore(videoId: String) {
        next?.let { load(videoId, it) }
    }
}

private val commentThreads = mutableMapOf<String, CommentThread>()

/** Se il commento aveva già il tuo Mi piace quando è stato letto (il numero di YouTube lo conta già). */
private val likedAtRead = mutableMapOf<String, Boolean>()

/** Risposte scritte da Canvas, per commento: restano finché l'app è aperta. */
private val sentReplies = mutableMapOf<String, androidx.compose.runtime.snapshots.SnapshotStateList<YtComment>>()

/** Un tuo commento appena pubblicato, da mostrare subito nella lista. */
private fun myComment(text: String) = YtComment(author = "Tu", text = text.trim(), likes = 0, date = "adesso", avatar = "", replies = 0)

/**
 * Campo per scrivere un commento o una risposta: invia col tasto a destra, si svuota se YouTube
 * lo accetta, altrimenti il testo resta e arriva l'errore.
 */
@Composable
private fun CommentField(placeholder: String, initial: String, focus: Boolean = false, onSend: suspend (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = rememberHaptic()
    var text by rememberSaveable { mutableStateOf(initial) }
    var sending by remember { mutableStateOf(false) }
    fun send() {
        if (text.isBlank() || sending) return
        sending = true
        scope.launch {
            runCatching { onSend(text) }
                .onSuccess { haptic(Haptic.CONFIRM); text = "" }
                .onFailure { CaptureFeedback.tell(context, it.message ?: "Non pubblicato, riprova") }
            sending = false
        }
    }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = canvasFieldColors(),
        shape = RoundedCornerShape(20.dp),
        maxLines = 5,
        enabled = !sending,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
        keyboardActions = KeyboardActions(onSend = { send() }),
        trailingIcon = {
            if (sending) {
                LoadingPulse()
            } else {
                IconButton(onClick = ::send, enabled = text.isNotBlank()) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Pubblica")
                }
            }
        },
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).autoFocus(focus),
    )
}

/** Commenti del video, caricati la prima volta che si aprono. */
@Composable
private fun commentsFor(id: String): CommentThread {
    val context = LocalContext.current
    val thread = remember(id) {
        YtCommentActions.load(context)
        commentThreads.getOrPut(id) { CommentThread() }
    }
    LaunchedEffect(id) { if (!thread.loaded) thread.load(id, null) }
    return thread
}

@Composable
private fun MoreButton(loading: Boolean, label: String, onClick: () -> Unit) {
    if (loading) LoadingPulse(Modifier.padding(12.dp)) else TextButton(onClick = onClick) { Text(label) }
}

@Composable
private fun CommentRow(
    videoId: String,
    comment: YtComment,
    reply: Boolean = false,
    /** Dove finiscono le risposte scritte da qui a una risposta: sotto il commento principale. */
    parentSent: MutableList<YtComment>? = null,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = rememberHaptic()
    var open by rememberSaveable(comment.id) { mutableStateOf(false) }
    var writing by rememberSaveable(comment.id) { mutableStateOf(false) }
    // Le tue risposte appena scritte, mostrate subito (YouTube le fa vedere con un po' di ritardo).
    val sent = if (reply || comment.id.isBlank()) null else remember(comment.id) { sentReplies.getOrPut(comment.id) { mutableStateListOf() } }
    Row {
        ChannelAvatar(comment.avatar, comment.author.removePrefix("@"), if (reply) 24 else 32)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            if (comment.pinned) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PushPin, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text("Fissato", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                listOf(comment.author, comment.date).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(comment.text, style = MaterialTheme.typography.bodyMedium)
            val likedIds by YtCommentActions.liked.collectAsState()
            val liked = comment.id in likedIds
            // Il numero letto da YouTube include già il tuo Mi piace se c'era quando i commenti sono arrivati.
            val likedWhenRead = likedAtRead.getOrPut(comment.id) { comment.id in YtCommentActions.liked.value }
            val canAct = comment.id.isNotBlank()
            val likes = YtCommentActions.shownLikes(comment.likes, liked, likedWhenRead)
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .clickable(enabled = canAct) {
                            haptic(if (liked) Haptic.TOGGLE_OFF else Haptic.TOGGLE_ON)
                            scope.launch {
                                runCatching { YtCommentActions.like(context, videoId, comment, !liked) }
                                    .onFailure { CaptureFeedback.tell(context, it.message ?: "Mi piace non riuscito") }
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = if (liked) "Togli Mi piace" else "Mi piace",
                        modifier = Modifier.size(16.dp),
                        tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (likes > 0) {
                        Spacer(Modifier.width(4.dp))
                        Text(compactCount(likes.toLong()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (comment.hearted) {
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Filled.Favorite, contentDescription = "Piace all'autore", modifier = Modifier.size(14.dp), tint = Color(0xFFFF0033))
                }
                if (canAct) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Rispondi",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { writing = !writing }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                    )
                }
            }
            if (writing) {
                CommentField(
                    "Rispondi a ${comment.author.removePrefix("@").ifBlank { "questo commento" }}…",
                    YtCommentActions.replyPrefill(comment.author, reply),
                    focus = true,
                ) { text ->
                    YtCommentActions.reply(context, videoId, comment, text)
                    writing = false
                    // Le risposte stanno sotto al commento principale, come su YouTube.
                    (if (reply) parentSent else sent)?.add(myComment(text))
                }
            }
            if (!reply && sent != null && sent.isNotEmpty()) {
                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    sent.forEach { CommentRow(videoId, it, reply = true, parentSent = sent) }
                }
            }
            if (!reply && comment.replies > 0 && comment.repliesPage != null) {
                TextButton(onClick = { open = !open }, contentPadding = PaddingValues(horizontal = 0.dp)) {
                    Text(
                        if (open) "Nascondi risposte" else if (comment.replies == 1) "1 risposta" else "${comment.replies} risposte",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                if (open) {
                    val replies = remember(comment.id) { commentThreads.getOrPut("r:" + comment.id) { CommentThread() } }
                    LaunchedEffect(comment.id) { if (!replies.loaded) replies.load(videoId, comment.repliesPage) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        replies.comments.forEach { CommentRow(videoId, it, reply = true, parentSent = sent) }
                        if (!replies.loaded || replies.next != null) {
                            MoreButton(replies.loading, "Altre risposte") { scope.launch { replies.loadMore(videoId) } }
                        }
                    }
                }
            }
        }
    }
}

private val voteCache = mutableStateMapOf<String, YtVotes>()

/** I "Non mi piace" non li mostra più YouTube: stima pubblica di Return YouTube Dislike. */
@Composable
private fun votesFor(id: String): YtVotes? {
    LaunchedEffect(id) {
        if (id in voteCache) return@LaunchedEffect
        runCatching {
            withContext(Dispatchers.IO) {
                val connection = java.net.URL("https://returnyoutubedislikeapi.com/votes?videoId=$id").openConnection() as java.net.HttpURLConnection
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.inputStream.bufferedReader().use { YtVotes.parse(it.readText()) }
            }
        }.onSuccess { voteCache[id] = it }
    }
    return voteCache[id]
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
