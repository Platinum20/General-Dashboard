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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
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
 * La pagina di un video di YouTube (riscritta da capo, 1.771): in alto lo spazio del video ([VideoSlot]), dove
 * lo strato unico disegna il video e i comandi ([VideoChrome]); sotto titolo, canale, capitoli, commenti e i
 * prossimi video. Il motore è il player unico, quindi uscendo da qui il video continua e vola nel mini player.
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
    LaunchedEffect(now?.notice) {
        now?.notice?.let {
            CaptureFeedback.tell(context, it)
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
    // Trascinando giù il video la pagina sbiadisce; il video lo stringe lo strato, verso il mini player.
    fun pageFade() = 1f - MiniDock.shrink(VideoStage.pull, VideoStage.screenHeight)
    val background = if (immersive) Color.Black else MaterialTheme.colorScheme.background
    Surface(
        color = Color.Transparent,
        contentColor = if (immersive) Color.White else MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .fillMaxSize()
            .drawBehind { drawRect(background, alpha = if (immersive) 1f else pageFade()) },
    ) {
        // In verticale il posto del video ha la sua forma (21:9 più basso): niente barre nere sopra e sotto.
        val videoRatio by com.platinum20.dashboard.media.CanvasPlayer.videoRatio.collectAsState()
        val pageRatio by androidx.compose.animation.core.animateFloatAsState(
            com.platinum20.dashboard.media.VideoShape.page(videoRatio), Motion.settle(), label = "videoRatio",
        )
        Column(if (immersive) Modifier.fillMaxSize() else Modifier.fillMaxSize().statusBarsPadding()) {
            VideoSlot(
                modifier = if (immersive) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(pageRatio),
            ) {
                VideoChrome(
                    now = now,
                    fullscreen = fullscreen,
                    inPip = inPip,
                    onBack = onBack,
                    onToggleFullscreen = { fullscreen = !fullscreen },
                    onRetry = { (now?.link ?: url)?.let { YtPlayer.play(context, it) } },
                    onDock = onBack,
                    onOpenQueue = onOpenQueue,
                )
            }
            // In verticale la coda spunta dal bordo in basso, come nel player della musica (Antonio 16 dic).
            androidx.compose.runtime.DisposableEffect(immersive) {
                QueueOpen.peek = !immersive
                onDispose { QueueOpen.peek = false }
            }
            if (immersive) return@Column

            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            val stream0 = now?.stream
            // Toccato "Commenti": la lista scorre fino a loro.
            LaunchedEffect(panel) {
                if (panel != null && stream0 != null) listState.animateScrollToItem(1)
            }
            LazyColumn(
                state = listState,
                // Sotto resta il posto per la coda che spunta (QueueDrawer.PEEK) sopra la barra di sistema.
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, top = 12.dp,
                    bottom = 20.dp + QueueDrawer.PEEK + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = pageFade() },
            ) {
                val stream = now?.stream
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
                // I prossimi video in una fila che scorre di lato (Antonio 16 dic), schede grandi come la card Video della Home.
                if (stream != null && panel != WatchPanel.COMMENTS) {
                    if (upNext.isEmpty()) {
                        item(key = "next-e") { Text("Niente video correlati", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        item(key = "next-h") { CardTitle(if (related.isEmpty()) "Dai canali che segui" else "Prossimi", modifier = Modifier.padding(top = 4.dp)) }
                        item(key = "next-row") {
                            LazyRow(
                                state = rememberRowAtStart(),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.bleed(16.dp),
                            ) {
                                items(upNext, key = { it.id }) { video ->
                                    Box(Modifier.width(bigVideoWidth())) {
                                        VideoCard(video, onClick = { YtPlayer.play(context, video.watchUrl) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Allarga di [edge] per lato oltre il margine della lista: la fila arriva ai bordi dello schermo. */
private fun Modifier.bleed(edge: androidx.compose.ui.unit.Dp): Modifier = layout { measurable, constraints ->
    val extra = (edge * 2).roundToPx()
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-edge.roundToPx(), 0) }
}
