package com.platinum20.dashboard.ui.screens



import androidx.compose.material.icons.outlined.History
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.platinum20.dashboard.media.youtube.YtRatings
import com.platinum20.dashboard.capture.CaptureFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import com.platinum20.dashboard.settings.AppSettings
import com.platinum20.dashboard.capture.SavedLinks
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import coil3.compose.AsyncImage
import com.platinum20.dashboard.media.Accounts
import com.platinum20.dashboard.media.Loadable
import com.platinum20.dashboard.media.youtube.YtHistory
import com.platinum20.dashboard.media.youtube.YtWatched
import com.platinum20.dashboard.media.MediaHistory
import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.ResumeKind
import com.platinum20.dashboard.media.MediaService
import com.platinum20.dashboard.media.youtube.YouTubeAuth
import com.platinum20.dashboard.media.youtube.YouTubeStore
import com.platinum20.dashboard.media.youtube.YtPlaylist
import com.platinum20.dashboard.media.youtube.YtChannel
import com.platinum20.dashboard.media.youtube.YtVideo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

/**
 * La Cronologia di YouTube (1.481, Antonio: Video non è più una pagina con le schede; questa è una riga in fondo a
 * Media): i video guardati qui, poi quelli della tua cronologia di YouTube.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouTubeHistoryScreen(onBack: () -> Unit, onPlay: (String) -> Unit) {
    val barScroll = androidx.compose.material3.TopAppBarDefaults.exitUntilCollapsedScrollBehavior(androidx.compose.material3.rememberTopAppBarState())
    Scaffold(
        modifier = Modifier.nestedScroll(barScroll.nestedScrollConnection).pageFloor(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            val context = LocalContext.current
            TopLevelBar(title = "Cronologia", scrollBehavior = barScroll, onBack = onBack, onTitleLongClick = { showClearYtHistory(context) })
        },
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) { HistoryTab(onPlay) }
    }
}

/** Quello che resta del feed con i filtri: gli Short (fila a parte) e gli altri video. */
internal data class FeedPick(val shorts: List<YtVideo>, val videos: List<YtVideo>)

/**
 * Escludi Shorts toglie la fila degli Short; Escludi live toglie le dirette in corso e in arrivo;
 * Escludi video per membri toglie quelli che senza abbonamento al canale non si possono guardare.
 */
internal fun pickFeed(all: List<YtVideo>, hideShorts: Boolean, hideLive: Boolean, hideMembers: Boolean = false): FeedPick {
    // Senza titolo né canale è una pubblicità sfuggita al filtro della pagina: un video vero li ha sempre.
    val kept = all.filter { it.title.isNotBlank() || it.channel.isNotBlank() }
        .let { list -> if (hideLive) list.filter { !it.live && !it.upcoming } else list }
        .let { list -> if (hideMembers) list.filter { !it.membersOnly } else list }
    return FeedPick(
        shorts = if (hideShorts) emptyList() else kept.filter { it.isShort },
        videos = kept.filter { !it.isShort },
    )
}

/**
 * Feed di video con i filtri (Shorts, live): gli Short in una fila orizzontale (se non sono esclusi)
 * e i video con le anteprime grandi. Cosa stai guardando lo mostra già il mini player.
 */
@Composable
fun VideoFeed(
    state: Loadable<List<YtVideo>>, empty: String, hideShorts: Boolean, hideLive: Boolean, onPlay: (String) -> Unit,
    onNearEnd: (() -> Unit)? = null,
    /** L'ultima visita (Iscrizioni): sotto i video usciti dopo va il segno ULTIMA VISITA, come in News. 0 = niente segno. */
    since: Long = 0L,
) {
    val hideMembers by AppSettings.hideMembers.collectAsState()
    val pick = pickFeed(state.data.orEmpty(), hideShorts, hideLive, hideMembers)
    val marker = com.platinum20.dashboard.media.MediaFresh.markerIndex(pick.videos, since)
    val count = state.data.orEmpty().size
    FeedList(state, empty = empty) {
        if (pick.shorts.isNotEmpty()) {
            item(key = "shorts") { ShortsShelf(pick.shorts, onPlay) }
        }
        itemsIndexed(pick.videos, key = { _, v -> v.id }) { i, video ->
            // Qualche video prima del fondo parte già la pagina dopo: scorrendo non ci si ferma ad aspettare.
            if (onNearEnd != null && i >= pick.videos.size - NEAR_END) LaunchedEffect(count) { onNearEnd() }
            if (i == marker) NewsVisitMarker("Ultima visita", Modifier.padding(bottom = 8.dp))
            VideoCard(video, onClick = { onPlay(video.watchUrl) }, first = i == 0)
        }
        if (onNearEnd != null && count > 0) {
            item(key = "more") {
                LaunchedEffect(count) { onNearEnd() }
                PlaceholderList(Modifier.padding(vertical = 8.dp), rows = 2)
            }
        }
    }
}

/** Quanti video prima del fondo si chiedono i consigliati dopo. */
private const val NEAR_END = 6

@Composable
private fun SimpleVideos(state: Loadable<List<YtVideo>>, empty: String, onPlay: (String) -> Unit, list: String? = null, load: () -> Unit) {
    LaunchedEffect(Unit) { load() }
    FeedList(state, empty = empty) {
        itemsIndexed(state.data.orEmpty(), key = { _, v -> v.id }) { i, video ->
            VideoCard(video, onClick = { onPlay(video.watchUrl + (list?.let { "&list=$it" } ?: "")) }, first = i == 0)
        }
    }
}

@Composable
private fun ShortsShelf(shorts: List<YtVideo>, onPlay: (String) -> Unit) {
    Column {
        SectionHeader("Shorts · ${shorts.size}")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(shorts.take(20), key = { _, v -> v.id }) { i, short ->
                Column(
                    Modifier
                        .width(120.dp)
                        .bouncyPress(0.96f)
                        .tapOrSave({ com.platinum20.dashboard.capture.SavedLinks.youtube(short) }) { onPlay(short.watchUrl) }
                ) {
                    CaptionedCover(short.title, null) {
                        AsyncImage(
                            model = "https://i.ytimg.com/vi/${short.id}/hqdefault.jpg",
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(9f / 16f)
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                    }
                }
            }
        }
    }
}

/** Una riga fissa in cima a Cronologia (Mi piace). */
@Composable
internal fun ListRow(icon: ImageVector, accent: TileAccent, title: String, subtitle: String, onClick: () -> Unit) {
    CanvasCard(Modifier.fillMaxWidth().bouncyPress(0.97f), onClick = onClick) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, accent, size = 40.dp, iconSize = 22.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

/** Un canale nella scheda Canali, con il suo ultimo video (se è tra le Iscrizioni scaricate). */
internal data class ChannelLine(val channel: YtChannel, val latest: Instant?, val avatar: String)

/** Prima i canali che hanno pubblicato da poco, poi gli altri in ordine alfabetico. */
internal fun channelLines(channels: List<YtChannel>, recent: List<YtVideo>): List<ChannelLine> {
    val newest = recent.filter { it.channelId.isNotBlank() }.groupBy { it.channelId }
    return channels.distinctBy { it.id }.map { c ->
        val videos = newest[c.id].orEmpty()
        ChannelLine(
            channel = c,
            latest = videos.mapNotNull { it.published }.maxOrNull(),
            avatar = c.thumbnail.ifBlank { videos.firstOrNull { it.channelAvatar.isNotBlank() }?.channelAvatar.orEmpty() },
        )
    }.sortedWith(compareByDescending<ChannelLine> { it.latest ?: Instant.MIN }.thenBy { it.channel.title.lowercase() })
}

/**
 * La pagina di un canale (1.481 com'era su YouTube; dal 1.563 come il resto di Canvas, strada A): titolo grande,
 * la prima card con foto, iscritti, descrizione e Iscritto, poi una card per ogni cosa che il canale ha (Video, Shorts,
 * Live, Playlist) al posto delle schede. Ci si arriva dalle storie di Media, dal canale sotto ogni video e dalla pagina del video.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouTubeChannelScreen(
    channel: YtChannel,
    onBack: () -> Unit,
    onPlay: (String) -> Unit,
    onOpenPlaylist: (YtPlaylist) -> Unit = {},
) {
    val context = LocalContext.current
    val hideLive by AppSettings.hideLive.collectAsState()
    val hideMembers by AppSettings.hideMembers.collectAsState()
    val infos by YouTubeStore.channelInfo.collectAsState()
    val tabsState by YouTubeStore.channelTabs.collectAsState()
    val videosAll by YouTubeStore.channelVideos.collectAsState()
    val more by YouTubeStore.channelHasMore.collectAsState()
    LaunchedEffect(channel.id) {
        YouTubeStore.loadChannelInfo(channel)
        YouTubeStore.loadChannel(channel)
    }
    YtRatings.init(context)
    val changedSubs by YtRatings.subscribed.collectAsState()
    val channels by YouTubeStore.channels.collectAsState()
    val subscribed = YtRatings.isSubscribed(channel.id, changedSubs, channels.data)
    val info = infos[channel.id]?.data
    val tabs = remember(info) { channelTabs(info?.tabs?.keys) }
    val shortsTab = org.schabi.newpipe.extractor.channel.tabs.ChannelTabs.SHORTS
    val liveTab = org.schabi.newpipe.extractor.channel.tabs.ChannelTabs.LIVESTREAMS
    val listsTab = org.schabi.newpipe.extractor.channel.tabs.ChannelTabs.PLAYLISTS
    // Niente schede (1.563, strada A): ogni scheda che il canale ha diventa una card, caricate insieme.
    LaunchedEffect(tabs) {
        tabs.map { it.first }.filter { it != org.schabi.newpipe.extractor.channel.tabs.ChannelTabs.VIDEOS }.forEach { YouTubeStore.loadChannelTab(channel, it) }
    }
    var allVideos by rememberSaveable { mutableStateOf(false) }
    val videos = videosAll[channel.id] ?: Loadable(loading = true)
    val pick = pickFeed(videos.data.orEmpty(), hideShorts = true, hideLive = hideLive, hideMembers = hideMembers)
    val name = info?.name?.ifBlank { null } ?: channel.title
    val avatar = info?.avatar?.ifBlank { null } ?: channel.thumbnail
    // Giro 2 (1.566): il canale come una persona, foto grande al centro, nome, iscritti e un solo tasto; poi i
    // video sullo sfondo (il più nuovo in grande), Shorts e Playlist in file che scorrono di lato.
    Column(Modifier.fillMaxSize().pageFloor()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = listBottom(120.dp)),
        ) {
            item(key = "head") {
                MediaHero(
                    title = name,
                    image = avatar,
                    onBack = onBack,
                    style = HeroStyle.ROUND,
                    over = "Canale",
                    detail = listOf(
                        channelLine(info?.subscribers ?: -1, info?.verified == true),
                        videos.data?.size?.takeIf { it > 0 }?.let { if (channel.id in more) "più di $it video" else "$it video" }.orEmpty(),
                    ).filter { it.isNotBlank() }.joinToString(" · "),
                    description = info?.description.orEmpty(),
                    picture = { ChannelAvatar(avatar, name, MediaPage.HERO_ROUND.value.toInt()) },
                    buttons = {
                        CanvasButton(
                            if (subscribed) "Iscritto" else "Iscriviti",
                            onClick = {
                                val ok = YtRatings.toggleSubscribe(context, channel.id, subscribed) {
                                    CaptureFeedback.tell(context, "YouTube non ha preso l'iscrizione, riprova")
                                }
                                if (!ok) CaptureFeedback.tell(context, "Collega YouTube in Impostazioni › Account")
                            },
                            primary = !subscribed,
                        )
                    },
                )
            }
            if (videos.data == null && videos.loading) item(key = "v-loading") { PlaceholderList(Modifier.padding(horizontal = 16.dp), rows = 3, label = "Carico i video") }
            videos.error?.takeIf { videos.data == null }?.let { e -> item(key = "v-error") { ChannelNote(e) } }
            // VIDEO: tutti in grande, uguali (1.630, Antonio); "Altri" li apre tutti e arrivando in fondo carica i successivi.
            val shownVideos = if (allVideos) pick.videos else pick.videos.take(CHANNEL_CARD_ROWS)
            if (shownVideos.isNotEmpty()) mediaGroup(
                key = "videos",
                title = "Ultimi video",
                items = shownVideos,
                itemKey = { it.id },
                trailing = { if (pick.videos.size > CHANNEL_CARD_ROWS || channel.id in more) MoreToggle(allVideos) { allVideos = !allVideos } },
                footer = if (allVideos && channel.id in more) ({
                    LaunchedEffect(pick.videos.size) { YouTubeStore.loadMoreChannel(channel) }
                    PlaceholderList(Modifier.padding(vertical = 8.dp), rows = 2)
                }) else null,
            ) { _, v ->
                Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { VideoCard(v, onClick = { onPlay(v.watchUrl) }) }
            }
            // SHORTS: una fila di copertine verticali.
            val shorts = tabsState[channel.id + "/" + shortsTab]?.data?.videos.orEmpty()
            if (shorts.isNotEmpty()) {
                mediaShelf("shorts", "Shorts") {
                    LazyRow(
                        state = rememberRowAtStart(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(shorts, key = { "s-" + it.id }) { short ->
                            Column(Modifier.width(108.dp).bouncyPress(0.96f).tapOrSave({ com.platinum20.dashboard.capture.SavedLinks.youtube(short) }) { onPlay(short.watchUrl) }) {
                                AsyncImage(
                                    model = "https://i.ytimg.com/vi/${short.id}/hqdefault.jpg",
                                    contentDescription = short.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(9f / 16f).clip(MaterialTheme.shapes.medium)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                )
                                Text(short.title, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }
            // LIVE in grande come i video, PLAYLIST in fila.
            val lives = tabsState[channel.id + "/" + liveTab]?.data?.videos.orEmpty()
            if (lives.isNotEmpty()) mediaGroup(key = "lives", title = "Live", items = lives.take(CHANNEL_CARD_ROWS), itemKey = { it.id }) { _, v ->
                Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { VideoCard(v, onClick = { onPlay(v.watchUrl) }) }
            }
            val lists = tabsState[channel.id + "/" + listsTab]?.data?.playlists.orEmpty()
            if (lists.isNotEmpty()) mediaShelf("lists", "Playlist") {
                val tile = bigVideoWidth() * 0.62f
                LazyRow(state = rememberRowAtStart(), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(lists, key = { "l-" + it.id }) { p ->
                        Column(Modifier.width(tile).bouncyPress(0.96f).clickable { onOpenPlaylist(p) }) {
                            CaptionedCover(p.title, if (p.count > 0) "${p.count} video" else "Playlist") {
                                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant)) {
                                    AsyncImage(model = p.thumbnail, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Quante voci mostrano le card del canale prima di "Altri" (1.563). */
private const val CHANNEL_CARD_ROWS = 5

/** "3 giorni fa · 412.000 visualizzazioni": la riga sotto un video del canale (il canale lo dice già il titolo). */
internal fun channelVideoLine(v: YtVideo): String = listOf(
    v.published?.let(::relativeTime) ?: v.uploadedText,
    if (v.views >= 0) "${compactCount(v.views)} visualizzazioni" else "",
).filter { it.isNotBlank() }.joinToString(" · ")

/** Le schede del canale, nell'ordine di YouTube; Video c'è sempre. */
internal fun channelTabs(available: Set<String>?): List<Pair<String, String>> {
    val tabs = org.schabi.newpipe.extractor.channel.tabs.ChannelTabs.VIDEOS
    return listOf(
        tabs to "Video",
        org.schabi.newpipe.extractor.channel.tabs.ChannelTabs.SHORTS to "Shorts",
        org.schabi.newpipe.extractor.channel.tabs.ChannelTabs.LIVESTREAMS to "Live",
        org.schabi.newpipe.extractor.channel.tabs.ChannelTabs.PLAYLISTS to "Playlist",
    ).filter { (filter, _) -> filter == tabs || available.orEmpty().contains(filter) }
}

/** "1,2 Mln di iscritti · Verificato"; vuoto se il canale nasconde gli iscritti e non è verificato. */
internal fun channelLine(subscribers: Long, verified: Boolean): String =
    listOfNotNull(
        subscribers.takeIf { it >= 0 }?.let { "${compactCount(it)} iscritti" },
        "Verificato".takeIf { verified },
    ).joinToString(" · ")

@Composable
private fun ChannelNote(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp))
}

/** Una playlist di YouTube nelle liste miste (1.488): la stessa riga [MediaLine] di album e playlist di Spotify. */
@Composable
internal fun PlaylistMediaLine(p: YtPlaylist, onClick: () -> Unit) = MediaLine(
    wide = true, image = p.thumbnail, title = p.title, author = if (p.count > 0) "YouTube · ${p.count} video" else "YouTube",
    mark = MediaMark(MediaType.VIDEO), click = Modifier.clickable(onClick = onClick),
)

/** Una playlist del canale: miniatura, titolo, quanti video. */
@Composable
internal fun PlaylistLine(p: YtPlaylist, onClick: () -> Unit, padded: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = if (padded) 16.dp else 0.dp).bouncyPress(0.97f).clip(MaterialTheme.shapes.medium).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(140.dp)) {
            Thumbnail(p.thumbnail, Modifier.fillMaxWidth(), large = false)
            MediaMarkOverlay(MediaMark(MediaType.VIDEO, if (p.count > 0) "${p.count}" else null), compact = true, inset = 4.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(p.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (p.count > 0) Text("${p.count} video", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Tutti i video di un canale in ordine cronologico, dal più recente: arrivando in fondo si carica la
 * pagina dopo, finché il canale non ne ha più. Stessi filtri (Shorts, live) delle altre schede.
 */
@Composable
private fun ChannelVideos(channel: YtChannel, hideShorts: Boolean, hideLive: Boolean, onPlay: (String) -> Unit) {
    val all by YouTubeStore.channelVideos.collectAsState()
    val more by YouTubeStore.channelHasMore.collectAsState()
    val state = all[channel.id] ?: Loadable(loading = true)
    LaunchedEffect(channel.id) { YouTubeStore.loadChannel(channel) }
    val hideMembers by AppSettings.hideMembers.collectAsState()
    val pick = pickFeed(state.data.orEmpty(), hideShorts, hideLive, hideMembers)
    val count = state.data.orEmpty().size
    FeedList(state, empty = "Niente video in questo canale", emptyIcon = Icons.Outlined.VideoLibrary) {
        if (pick.shorts.isNotEmpty()) {
            item(key = "shorts") { ShortsShelf(pick.shorts, onPlay) }
        }
        itemsIndexed(pick.videos, key = { _, v -> v.id }) { i, v -> VideoCard(v, onClick = { onPlay(v.watchUrl) }, first = i == 0) }
        if (channel.id in more) {
            // Composto solo quando si arriva vicino al fondo della lista: lì parte la pagina dopo.
            item(key = "more") {
                LaunchedEffect(count) { YouTubeStore.loadMoreChannel(channel) }
                PlaceholderList(Modifier.padding(vertical = 8.dp), rows = 2)
            }
        }
    }
}

@Composable
private fun PlaylistVideos(playlist: YtPlaylist, onPlay: (String) -> Unit) {
    val context = LocalContext.current
    val all by YouTubeStore.playlistItems.collectAsState()
    val state = all[playlist.id] ?: Loadable(loading = true)
    LaunchedEffect(playlist.id) { YouTubeStore.loadPlaylist(context, playlist.id) }
    FeedList(state, empty = "Niente video · aggiungili tenendoli premuti › Playlist", emptyIcon = Icons.AutoMirrored.Outlined.PlaylistPlay) {
        items(state.data.orEmpty(), key = { it.id }) { video ->
            VideoRow(video, onClick = { onPlay(video.watchUrl + "&list=" + playlist.id) })
        }
    }
}

@Composable
fun <T> FeedList(
    state: Loadable<T>,
    empty: String,
    listState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    /** Le pagine a card (1.563) mettono le righe attaccate e lo spazio solo fra una card e l'altra. */
    spacing: androidx.compose.ui.unit.Dp = 16.dp,
    /** Il giro 2 (1.566): le pagine col blocco in cima a tutta larghezza mettono 0 e le righe portano il loro margine. */
    edge: androidx.compose.ui.unit.Dp = 16.dp,
    top: androidx.compose.ui.unit.Dp = 8.dp,
    /** Il blocco in cima (immagine grande, nome, ▶): c'è anche mentre l'elenco si carica, col tasto indietro. */
    header: (@Composable () -> Unit)? = null,
    /** Con un'icona la pagina vuota mette icona e scritta al centro (Mi piace, Salvati, Cronologia: Antonio 8 dic). */
    emptyIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: LazyListScope.() -> Unit,
) {
    val isEmpty = (state.data as? List<*>)?.isEmpty() ?: (state.data == null)
    when {
        state.data == null && (state.loading || state.error != null) && header != null -> Column(Modifier.fillMaxSize().padding(horizontal = edge).padding(top = top)) {
            header()
            if (state.loading) PlaceholderList(Modifier.padding(16.dp), label = "Carico")
            else Text(state.error.orEmpty(), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
        }
        state.data == null && state.loading -> PlaceholderList(Modifier.padding(top = 12.dp), label = "Carico i video")
        state.data == null && state.error != null -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(state.error, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
        }
        else -> LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = edge, end = edge, top = top, bottom = listBottom(96.dp)),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            if (header != null) item(key = "media-hero") { header() }
            if (state.loading) item { PlaceholderList(rows = 3, label = "Carico i video") }
            state.error?.let { error -> item { Text(error, color = MaterialTheme.colorScheme.error) } }
            content()
            if (isEmpty && !state.loading) item {
                // Pagina intera vuota: icona e scritta al centro (giro 5, 2 A). Sotto un blocco in cima resta una riga.
                if (emptyIcon != null && header == null) PageEmpty(emptyIcon, empty)
                else Text(empty, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 24.dp))
            }
        }
    }
}

/**
 * Pagina vuota, una forma sola in tutta l'app (giro 5, 2 A): l'icona della cosa grande, sotto «Niente …» e, più
 * piccola, come riempirla. Il testo è «Niente brani col cuore · tocca ♡ su un brano»: la parte dopo « · » va sotto.
 */
@Composable
internal fun CenteredEmpty(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, modifier: Modifier = Modifier) {
    val (title, hint) = EmptyText.split(text)
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (hint.isNotEmpty()) Text(
            hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** La pagina vuota dentro un elenco: occupa tre quarti dello schermo, così sta al centro. */
@Composable
internal fun androidx.compose.foundation.lazy.LazyItemScope.PageEmpty(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) =
    CenteredEmpty(icon, text, Modifier.fillParentMaxHeight(0.75f))

/** Le parole delle pagine vuote: «Niente X · come riempirla» diviso in titolo e riga sotto. */
internal object EmptyText {
    fun split(text: String): Pair<String, String> {
        val i = text.indexOf(" · ")
        return if (i < 0) text to "" else text.substring(0, i) to text.substring(i + 3)
    }
}

/**
 * Video in grande (1.461, Antonio: titolo di nuovo sotto): l'anteprima, poi il titolo su due righe al massimo,
 * poi foto del canale, canale e dettagli su una riga. Altezze fisse (1.442), niente divisori.
 */
@Composable
fun VideoCard(video: YtVideo, onClick: () -> Unit, first: Boolean = true) {
    Column(
        Modifier
            .fillMaxWidth()
            .bouncyPress(0.97f)
            .clip(MaterialTheme.shapes.large)
            .tapOrSave({ SavedLinks.youtube(video) }, onClick)
    ) {
        Box(Modifier.clip(MaterialTheme.shapes.large)) {
            Thumbnail(video.thumbnail, Modifier.fillMaxWidth(), large = true)
            VideoBadge(video.withKnownDuration(), Modifier.align(Alignment.BottomEnd).padding(8.dp))
            MediaMarkOverlay(MediaMark(MediaType.VIDEO), inset = 8.dp)
            WatchedBar(video, Modifier.align(Alignment.BottomCenter))
        }
        // Altezza fissa (1.442): sempre lo spazio di due righe di titolo + canale, la lista non salta da un video
        // all'altro; ma il canale sta subito sotto il titolo, anche quando il titolo è su una riga (Antonio, 2026-11-11).
        Box {
            Box(Modifier.alpha(0f).clearAndSetSemantics { }) { VideoCardText(" ", " ", null, null, fixed = true) }
            // Un tocco sulla riga del canale apre la sua pagina (1.481), ovunque ci sia un video.
            val inApp = LocalInAppNav.current
            val onChannel = inApp?.openRoute?.takeIf { video.channelId.isNotBlank() }?.let { open ->
                { open(com.platinum20.dashboard.Routes.youtubeChannel(YtChannel(video.channelId, video.channel, video.channelAvatar))) }
            }
            VideoCardText(video.title, videoMeta(video, withDate = false), video.channelAvatar, video.channel, fixed = false, onChannel = onChannel, date = videoDate(video))
        }
    }
}

/**
 * Un video in una fila orizzontale (1.485, Antonio: le liste lunghe scorrono di lato): l'anteprima con simbolo e durata,
 * sotto il titolo su due righe e il canale con quando è uscito.
 */
@Composable
internal fun VideoTile(video: YtVideo, height: Dp, onClick: () -> Unit) {
    val v = video.withKnownDuration()
    MediaTile(
        height = height, wide = true, image = v.thumbnail.replace("/mqdefault.jpg", "/hqdefault.jpg"),
        title = v.title, author = v.channel, date = videoDate(v),
        mark = videoMark(v),
        click = Modifier.tapOrSave({ SavedLinks.youtube(v) }, onClick),
    )
}

/** Un video in una lista che mescola musica e video (1.488): la stessa riga [MediaLine] dei brani. */
@Composable
internal fun VideoLine(video: YtVideo, onClick: () -> Unit, author: String? = null) {
    val v = video.withKnownDuration()
    MediaLine(
        wide = true, image = v.thumbnail, title = v.title, author = author ?: listOfNotNull(v.channel.takeIf { it.isNotBlank() }, videoDate(v)).joinToString(" · "),
        mark = videoMark(v),
        click = Modifier.tapOrSave({ SavedLinks.youtube(v) }, onClick),
    )
}

/** Quando è uscito: "3 ore fa", o il testo di YouTube se la data precisa manca; null se non si sa. */
internal fun videoDate(video: YtVideo): String? =
    video.published?.let { relativeTime(it) } ?: video.uploadedText.takeIf { it.isNotBlank() }

/**
 * La durata di un video; se il feed non la dice, quella salvata quando l'hai guardato (1.486, Antonio: "i video già
 * iniziati non hanno la durata").
 */
internal fun YtVideo.withKnownDuration(): YtVideo {
    if (durationSec > 0) return this
    val ms = YtHistory.items.value[id]?.durationMs ?: 0L
    return if (ms > 0) copy(durationSec = (ms / 1000).toInt()) else this
}

/** Il testo nell'angolo in basso a destra: in diretta, anteprima, Short o la durata; null se niente. */
internal fun videoBadgeText(video: YtVideo): String? = when {
    video.live -> com.platinum20.dashboard.media.youtube.YtLive.LIVE_BADGE
    video.upcoming -> com.platinum20.dashboard.media.youtube.YtPremiere.badge(video.startsAt)
    video.isShort -> "SHORT"
    video.liveEnded -> com.platinum20.dashboard.media.youtube.YtLive.endedBadge(video.durationSec.takeIf { it > 0 }?.let { formatDuration(it * 1000L) })
    video.durationSec > 0 -> formatDuration(video.durationSec * 1000L)
    else -> null
}

/** Il segno sulla copertina di un video: tipo, durata o diretta (blu se in corso). */
internal fun videoMark(video: YtVideo): MediaMark {
    // Quanto ne hai visto, «✓ visto» e «⤓» scaricato (versione 4): dalla cronologia dell'app e dai download.
    val h = YtHistory.items.value[video.id]
    val progress = h?.progress ?: (video.watchedPercent / 100f)
    val seen = h?.let { MediaMarks.seen(it.positionMs, it.durationMs) } ?: (video.watchedPercent >= 95)
    val saved = com.platinum20.dashboard.media.SavedDownloads.localVideo(video.id) != null
    return MediaMark(MediaType.VIDEO, videoBadgeText(video), live = video.live, progress = progress, seen = seen && !video.live, saved = saved)
}

/** Titolo e riga del canale di [VideoCard]; [fixed] = occupa sempre due righe di titolo. */
@Composable
private fun VideoCardText(title: String, meta: String, avatar: String?, channel: String?, fixed: Boolean, onChannel: (() -> Unit)? = null, date: String? = null) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            minLines = if (fixed) 2 else 1,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 8.dp),
        )
        Row(
            Modifier.then(if (onChannel != null) Modifier.clickable(onClick = onChannel) else Modifier).padding(start = 2.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (channel != null) ChannelAvatar(avatar.orEmpty(), channel, 24) else Spacer(Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(top = 3.dp),
            )
            // La data tutta a destra sulla riga del canale (1.486, Antonio).
            if (!date.isNullOrBlank()) Text(
                date,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp, top = 3.dp),
            )
        }
    }
}

/** Versione compatta in riga: playlist e "prossimi" nel player. */
@Composable
fun VideoRow(video: YtVideo, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .bouncyPress(0.97f)
            .clip(MaterialTheme.shapes.medium)
            .tapOrSave({ SavedLinks.youtube(video) }, onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(150.dp).clip(MaterialTheme.shapes.medium)) {
            Thumbnail(video.thumbnail, Modifier.fillMaxWidth())
            VideoBadge(video.withKnownDuration(), Modifier.align(Alignment.BottomEnd).padding(4.dp))
            MediaMarkOverlay(MediaMark(MediaType.VIDEO), compact = true, inset = 4.dp)
            WatchedBar(video, Modifier.align(Alignment.BottomCenter))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(video.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                videoMeta(video),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Canale, visualizzazioni e quando è uscito. */
private fun videoMeta(video: YtVideo, withDate: Boolean = true): String = listOfNotNull(
    video.channel.takeIf { it.isNotBlank() },
    video.views.takeIf { it >= 0 }?.let { "${compactCount(it)} visualizzazioni" },
    if (withDate) videoDate(video) else null,
).joinToString(" · ")

/** Barra rossa sotto l'anteprima: quanto hai già visto (nell'app o su YouTube). */
@Composable
private fun WatchedBar(video: YtVideo, modifier: Modifier) {
    val history by YtHistory.items.collectAsState()
    val progress = history[video.id]?.progress ?: (video.watchedPercent / 100f)
    if (progress < 0.02f) return
    // Blu Canvas (1.475): è "in corso", non il rosso di YouTube. La barra è quella di tutta l'app.
    ProgressLine(progress = { progress }, modifier = modifier, track = Color.White.copy(alpha = 0.35f))
}

/**
 * Svuotare la Cronologia dei video (giro 5, 7): tieni premuto il titolo (o un giorno) › «Svuota» rosso nel fumetto,
 * poi «Annulla» per qualche secondo. Niente finestra di conferma. Va via anche il punto dove eri (e da Riprendi).
 */
internal fun showClearYtHistory(context: android.content.Context) {
    val count = YtHistory.items.value.size
    if (count == 0) return
    ActionBubble.show(
        BubbleHead("Cronologia", (if (count == 1) "1 video" else "$count video") + " · anche il punto dove eri"),
        Slot.clear {
            MediaHistory.init(context)
            val videos = YtHistory.clear()
            val resume = MediaHistory.removeKind(ResumeKind.YOUTUBE)
            CaptureFeedback.tell(context, "Cronologia svuotata", actionLabel = "Annulla") {
                YtHistory.restore(videos)
                MediaHistory.restore(resume)
            }
        },
    )
}

/** I video guardati nell'app (con il punto in cui eri) e la cronologia del tuo account YouTube. */
@Composable
private fun HistoryTab(onPlay: (String) -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        YtHistory.init(context)
        YouTubeStore.refreshHistory(context)
    }
    val local by YtHistory.items.collectAsState()
    val web by YouTubeStore.history.collectAsState()
    val watched = local.values.sortedByDescending { it.watchedAt }
    val ids = watched.map { it.id }.toSet()
    val fromYouTube = web.data.orEmpty().filter { it.id !in ids }
    // Solo video (1.493, Antonio): la Cronologia si apre da Video; la musica ascoltata è già nella fila Musica.
    val recent: List<Pair<Any, Long>> = watched.map { it to it.watchedAt }
    val state = Loadable(data = recent.map { it.second } + fromYouTube.map { it.id }, loading = web.loading && recent.isEmpty())
    Column(Modifier.fillMaxSize()) {
        val playingKey = rememberPlayingKey()
        val today = rememberToday()
        FeedList(state, empty = "Niente video guardati · qui ritrovi il punto dove eri", spacing = 0.dp, edge = 0.dp, emptyIcon = Icons.Outlined.History) {
            // La linea del tempo del Calendario (giro 2, 1.566): "Oggi ——— ●", poi le righe sullo sfondo.
            HistoryDays.group(watched, { it.watchedAt }, java.time.ZoneId.systemDefault(), today).forEach { (day, list) ->
                item(key = "dh$day") { DayLineHeader(day, now = day == "Oggi", onLongClick = { showClearYtHistory(context) }) }
                list.forEach { w -> item(key = "l" + w.id) {
                    val video = YtVideo(
                        id = w.id, title = w.title, channel = w.channel, channelId = w.channelId, published = null,
                        durationSec = (w.durationMs / 1000).toInt(), channelAvatar = w.channelAvatar,
                    )
                    val time = java.time.Instant.ofEpochMilli(w.watchedAt).atZone(java.time.ZoneId.systemDefault()).toLocalTime()
                    MediaRow(
                        title = w.title,
                        line = listOf(w.channel, "%02d:%02d".format(time.hour, time.minute)).filter { it.isNotBlank() }.joinToString(" · "),
                        image = video.thumbnail, wide = true, mark = videoMark(video), now = w.id == playingKey,
                        click = Modifier.tapOrSave({ SavedLinks.youtube(video) }) { onPlay(video.watchUrl) },
                    )
                } }
            }
            if (fromYouTube.isNotEmpty()) mediaGroup(
                key = "web", title = "Dalla tua cronologia di YouTube", items = fromYouTube, itemKey = { "w" + it.id },
            ) { _, v ->
                MediaRow(
                    title = v.title, line = v.channel, image = v.thumbnail, wide = true, mark = videoMark(v),
                    click = Modifier.tapOrSave({ SavedLinks.youtube(v) }) { onPlay(v.watchUrl) },
                )
            }
            // Svuotare non è più un tasto rosso in vista (giro 2): si tiene premuto il nome di un giorno.
            if (watched.isNotEmpty()) item(key = "clear") {
                Text(
                    "Tieni premuto il nome di un giorno per svuotare la cronologia",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    }
}

/** 1234 → "1234", 15300 → "15,3K", 2100000 → "2,1 Mln", 1700000000 → "1,7 Mld". */
internal fun compactCount(n: Long): String {
    // Come si dicono in italiano (giro 2, 12): «1.234», «12,3 mila», «1,2 mln», «3 mld»; un decimale solo sotto 100.
    fun short(v: Double, unit: String): String =
        (if (v >= 100) "%.0f" else "%.1f").format(java.util.Locale.ITALY, v).removeSuffix(",0") + " " + unit
    return when {
        n >= 1_000_000_000 -> short(n / 1_000_000_000.0, "mld")
        n >= 1_000_000 -> short(n / 1_000_000.0, "mln")
        n >= 10_000 -> short(n / 1000.0, "mila")
        else -> java.text.NumberFormat.getIntegerInstance(java.util.Locale.ITALY).format(n)
    }
}

/** Durata, IN DIRETTA o ANTEPRIMA (con l'orario d'inizio) sulla copertina. */
@Composable
private fun VideoBadge(video: YtVideo, modifier: Modifier) {
    val text = videoBadgeText(video) ?: return
    Text(
        text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = Color.White,
        modifier = modifier
            // Blu = adesso (regola dei colori): la diretta in corso; il resto inchiostro su nero.
            .background(if (video.live) LiveBlue else Color.Black.copy(alpha = 0.78f), MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** Foto del canale; senza foto, l'iniziale in un cerchio colorato. */
@Composable
fun ChannelAvatar(url: String, name: String, sizeDp: Int) {
    Box(
        Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(avatarColor(name)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name.trim().firstOrNull()?.uppercase() ?: "",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
        )
        if (url.isNotBlank()) {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(sizeDp.dp))
        }
    }
}

private val avatarPalette = listOf(0xFF3550E8, 0xFFD9572B, 0xFF1E8A57, 0xFF7A44C2, 0xFFB8336A, 0xFF0E7C86)

private fun avatarColor(name: String): Color = Color(avatarPalette[(name.hashCode() and 0x7fffffff) % avatarPalette.size])

@Composable
private fun Thumbnail(url: String, modifier: Modifier, large: Boolean = false) {
    AsyncImage(
        model = if (large) url.replace("/mqdefault.jpg", "/hqdefault.jpg") else url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .aspectRatio(16f / 9f)
            .clip(if (large) MaterialTheme.shapes.large else MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}


/** Una playlist di YouTube come pagina sua (1.357): prima si apriva dentro la pagina Video. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouTubePlaylistScreen(playlist: YtPlaylist, onBack: () -> Unit, onPlay: (String) -> Unit) {
    Scaffold(
        modifier = Modifier.pageFloor(), containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { TopLevelBar(title = playlist.title, subtitle = if (playlist.count > 0) "${playlist.count} video" else null, onBack = onBack) },
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) { PlaylistVideos(playlist, onPlay) }
    }
}

