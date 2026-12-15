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
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.NotificationsActive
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


// Sotto il video: titolo, canale, descrizione, capitoli, commenti (la pagina del video, non il player).

/** Cosa si apre sotto al video: i commenti o i correlati (mai tutti e due in automatico). */
internal enum class WatchPanel { COMMENTS, RELATED }

@Composable
internal fun TitleBlock(
    now: YtNow?,
    stream: YtStream?,
    descriptionOpen: Boolean,
    onDescription: () -> Unit,
    onOpenChannel: (YtChannel) -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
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
                    haptic(Haptic.LONG_PRESS)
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
        val inApp = LocalInAppNav.current
        // Fuori solo Mi piace e Salva (Antonio 2026-12-15); a destra ⋯ con tutto il resto: Condividi, Non mi piace,
        // Iscriviti, coda, Annota. Mi piace = il cuore, come nel resto dell'app.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            PillButton(
                icon = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                // Se YouTube nasconde i Mi piace si usa la stima di Return YouTube Dislike.
                label = (stream.likes.takeIf { it > 0 } ?: votes?.likes?.takeIf { it > 0 })?.let { compactCount(it) } ?: "Mi piace",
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
            Spacer(Modifier.weight(1f))
            val channelId = YtResolver.channelId(stream.channelUrl)
            val changedSubs by YtRatings.subscribed.collectAsState()
            val channels by YouTubeStore.channels.collectAsState()
            LaunchedEffect(Unit) { YouTubeStore.refreshChannels(context) }
            val subscribed = channelId != null && YtRatings.isSubscribed(channelId, changedSubs, channels.data)
            IconButton(onClick = {
                haptic(Haptic.CONFIRM)
                showMediaBubble(
                    context, link.item, inApp?.openRoute,
                    extra = listOfNotNull(
                        channelId?.let { id ->
                            act(
                                BubbleGroup.SEGNA,
                                if (subscribed) Icons.Outlined.NotificationsOff else Icons.Outlined.NotificationsActive,
                                if (subscribed) "Iscritto a ${stream.channel}" else "Iscriviti a ${stream.channel}",
                                if (subscribed) "toccalo per non essere più iscritto" else "i suoi video nuovi in Video",
                            ) {
                                val ok = YtRatings.toggleSubscribe(context, id, subscribed) {
                                    CaptureFeedback.tell(context, "YouTube non ha preso l'iscrizione, riprova")
                                }
                                if (!ok) CaptureFeedback.tell(context, "Collega YouTube in Impostazioni › Account")
                            }
                        },
                        act(
                            BubbleGroup.SEGNA,
                            if (disliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                            if (disliked) "Non ti piace" else "Non mi piace",
                            votes?.dislikes?.takeIf { it >= 0 }?.let { "${compactCount(it)} non piace, stima di Return YouTube Dislike" }
                                ?: if (disliked) "toccalo per toglierlo" else "lo dici a YouTube",
                        ) { YtRatings.toggleDislike(context, stream.id) },
                    ),
                )
            }) {
                Icon(Icons.Outlined.MoreHoriz, contentDescription = Says.MORE)
            }
        }
    }
}

/** La riga del canale sotto il titolo (giro 2, senza card): foto, nome (apre il canale), iscritti. Iscriviti sta in ⋯. */
@Composable
private fun ChannelRow(stream: YtStream, onOpenChannel: (YtChannel) -> Unit) {
    val context = LocalContext.current
    val channelId = YtResolver.channelId(stream.channelUrl)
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
        }
    }
}

/** L'anteprima dei commenti sotto il video (giro 2, come YouTube): quanti e il primo; toccandola si aprono tutti. */
@Composable
internal fun CommentsPeek(thread: CommentThread?, onOpen: () -> Unit) {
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
internal fun Description(stream: YtStream) {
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
internal fun Chapters(chapters: List<YtChapter>) {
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
internal class CommentThread {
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
internal fun myComment(text: String) = YtComment(author = "Tu", text = text.trim(), likes = 0, date = "adesso", avatar = "", replies = 0)

/**
 * Campo per scrivere un commento o una risposta: invia col tasto a destra, si svuota se YouTube
 * lo accetta, altrimenti il testo resta e arriva l'errore.
 */
@Composable
internal fun CommentField(placeholder: String, initial: String, focus: Boolean = false, onSend: suspend (String) -> Unit) {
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
internal fun commentsFor(id: String): CommentThread {
    val context = LocalContext.current
    val thread = remember(id) {
        YtCommentActions.load(context)
        commentThreads.getOrPut(id) { CommentThread() }
    }
    LaunchedEffect(id) { if (!thread.loaded) thread.load(id, null) }
    return thread
}

@Composable
internal fun MoreButton(loading: Boolean, label: String, onClick: () -> Unit) {
    if (loading) LoadingPulse(Modifier.padding(12.dp)) else TextButton(onClick = onClick) { Text(label) }
}

@Composable
internal fun CommentRow(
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
