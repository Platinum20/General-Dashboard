package com.platinum20.dashboard.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.media.Accounts
import com.platinum20.dashboard.media.MediaService
import com.platinum20.dashboard.media.podcast.PodcastStore
import com.platinum20.dashboard.media.spotify.SpotifyAuth
import com.platinum20.dashboard.media.spotify.SpotifyStore
import com.platinum20.dashboard.media.youtube.YouTubeAuth
import com.platinum20.dashboard.media.youtube.YouTubeStore
import com.platinum20.dashboard.settings.AppSettings

/**
 * Musica e Video nella Home (1.634, Antonio: "lasciamo solo la Home"): le stesse file che stavano in Media, dentro due
 * card che scorrono di lato come Documenti, con le copertine grandi. Il titolo apre la pagina intera, il tasto a
 * destra la cronologia.
 */
@Composable
internal fun HomeMusicCard(open: (String) -> Unit) {
    val on = rememberSpotifyOn()
    CardSection(
        title = "Musica",
        modifier = Modifier.sharedItem(SharedKeys.MUSIC.takeIf { on }, rounded = true),
        onClick = { open(if (on) Routes.MUSIC_DISCOVER else Routes.login(MediaService.SPOTIFY)) },
        // Tenendo premuta la card: le strade che ha dentro (regola della pressione lunga, 2026-11-25).
        onLongClick = if (!on) null else ({ ActionBubble.show(BubbleHead("Musica"), *musicCardActions(open)) }),
    ) { MusicShelf(open) }
}

/** Spotify collegato (o entrato), e il riproduttore che si prepara già dalla Home. */
@Composable
private fun rememberSpotifyOn(): Boolean {
    val context = LocalContext.current
    SpotifyAuth.init(context)
    PodcastStore.init(context)
    val spotifyLinked by SpotifyAuth.connected.collectAsState()
    val loggedIn by Accounts.loggedIn.collectAsState()
    val spotifyOn = spotifyLinked || MediaService.SPOTIFY in loggedIn
    // Il riproduttore di Spotify si prepara già da qui: al primo tocco la musica parte subito.
    LaunchedEffect(spotifyLinked) { if (spotifyLinked) com.platinum20.dashboard.media.spotify.SpotifyPlayer.start(context) }
    LaunchedEffect(spotifyOn) {
        if (spotifyOn) {
            SpotifyStore.refreshHome()
            SpotifyStore.refreshLibrary()
            SpotifyStore.refreshListened()
        }
    }
    return spotifyOn
}

/** La fila della musica: mix, playlist, radio e podcast (dentro la card Media o la card Musica). */
@Composable
private fun MusicShelf(open: (String) -> Unit) {
        PerTeRow(
            onOpen = { open(Routes.spotifyItem(it)) },
            onOpenMix = { open(Routes.mix(it.id)) },
            onOpenPodcast = {
                PodcastOpen.set(it)
                open(Routes.PODCAST)
            },
            onOpenRadio = { open(Routes.RADIO) },
            onOpenLiked = { open(Routes.LIKED_TRACKS) },
            onDiscover = { open(Routes.MUSIC_DISCOVER) },
            onOpenSaved = { open(Routes.savedMedia(video = false)) },
            onOpenAll = { open(Routes.MUSIC_ALL) },
            inCard = true,
        )
}

/** I video dei canali a cui sei iscritto, dal più nuovo, grandi; in testa i salvati. Senza YouTube un invito a collegarlo. */
@Composable
internal fun HomeVideoCard(open: (String) -> Unit) {
    val context = LocalContext.current
    YouTubeAuth.init(context)
    val youTubeLinked by YouTubeAuth.connected.collectAsState()
    val loggedIn by Accounts.loggedIn.collectAsState()
    val on = youTubeLinked || MediaService.YOUTUBE in loggedIn
    CardSection(
        title = "Video",
        modifier = Modifier.sharedItem(SharedKeys.VIDEO.takeIf { on }, rounded = true),
        onClick = { open(if (on) Routes.MEDIA_NEWS else Routes.login(MediaService.YOUTUBE)) },
        onLongClick = if (!on) null else ({ ActionBubble.show(BubbleHead("Video"), *videoCardActions(open)) }),
    ) { VideoShelf(open) }
}

/** La fila dei video dei canali che segui; senza YouTube l'invito a collegarlo. */
@Composable
private fun VideoShelf(open: (String) -> Unit) {
    val context = LocalContext.current
    YouTubeAuth.init(context)
    val youTubeLinked by YouTubeAuth.connected.collectAsState()
    val loggedIn by Accounts.loggedIn.collectAsState()
    val youTubeOn = youTubeLinked || MediaService.YOUTUBE in loggedIn
    val hideLive by AppSettings.hideLive.collectAsState()
    val hideMembers by AppSettings.hideMembers.collectAsState()
    val subs by YouTubeStore.subscriptions.collectAsState()
    val subsMore by YouTubeStore.subscriptionsMore.collectAsState()
    val subsEnded by YouTubeStore.subscriptionsEnded.collectAsState()
    LaunchedEffect(youTubeOn) { if (youTubeOn) YouTubeStore.refreshSubscriptions(context) }
    val subVideos = if (youTubeOn) pickFeed(subs.data.orEmpty(), hideShorts = true, hideLive = hideLive, hideMembers = hideMembers).videos else emptyList()
    val subsRow = remember(subVideos, subsMore) {
        (MediaShelves.newestFirst(subVideos) + pickFeed(subsMore, hideShorts = true, hideLive = hideLive, hideMembers = hideMembers).videos)
            .distinctBy { it.id }
    }
    run {
        // Dentro la card i video sono larghi quanto la card meno il margine: il prossimo spunta a destra.
        val big = bigVideoWidth() - 32.dp
        val bigHeight = big * 9f / 16f
        Column(Modifier.padding(bottom = 14.dp)) {
            // Niente più tessera Salvati qui (Antonio 3 dic): sta già fra Mi piace e Cronologia in cima alla Home di YouTube.
            if (!youTubeOn) {
                // Un invito di una riga, non una card dentro la card.
                androidx.compose.material3.Text(
                    "Collega YouTube: i video dei canali che segui qui",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier
                        .clickable { open(Routes.login(MediaService.YOUTUBE)) }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
                return@Column
            }
            // Il margine fuori dallo scorrimento: i video spariscono al margine della card, come in Documenti.
            LazyRow(state = rememberRowAtStart(), modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(subsRow, key = { "sub-" + it.id }) { v ->
                    Box(Modifier.width(big)) { VideoCard(v, onClick = { open(Routes.youtubeWatch(v.watchUrl)) }) }
                }
                if (youTubeOn && subsRow.isEmpty() && subs.error == null && (subs.data == null || subs.loading)) items(2, key = { "subs-wait-$it" }) {
                    Placeholder(big, bigHeight, shape = MaterialTheme.shapes.large)
                }
                if (youTubeOn && subsRow.isNotEmpty() && !subsEnded) item(key = "subs-more") {
                    LaunchedEffect(subsRow.size) { YouTubeStore.loadMoreSubscriptions(context) }
                    Placeholder(big, bigHeight, shape = MaterialTheme.shapes.large)
                }
            }
            val subsError = subs.error
            if (youTubeOn && subsRow.isEmpty() && subsError != null && !subs.loading) {
                val signIn = videoFeedNeedsSignIn(subsError)
                StatusLine(
                    LinkStatus(if (signIn) LinkStatus.Kind.EXPIRED else LinkStatus.Kind.STALE, if (signIn) "Accesso a YouTube scaduto" else "I video non sono arrivati"),
                    action = if (signIn) "Rientra" else "Riprova",
                    onAction = {
                        if (signIn) open(Routes.login(MediaService.YOUTUBE))
                        else YouTubeStore.refreshSubscriptions(context, force = true)
                    },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

/**
 * Una card sola per la musica e i video (revisione congrua 36 A): in cima quello che suona o da dove riprendere,
 * sotto la fila Musica e la fila Video, ognuna col suo nome che apre la pagina intera.
 */
@Composable
internal fun HomeMediaCard(now: com.platinum20.dashboard.media.Playing?, resume: com.platinum20.dashboard.media.ResumeItem?, onNow: () -> Unit, onResume: (com.platinum20.dashboard.media.ResumeItem) -> Unit, open: (String) -> Unit) {
    val spotifyOn = rememberSpotifyOn()
    CardSection(
        title = "Media",
        onClick = { open(Routes.MEDIA) },
        onLongClick = { ActionBubble.show(BubbleHead("Media"), *(musicCardActions(open).filter { it.slot == null } + videoCardActions(open)).toTypedArray()) },
    ) {
        Column(Modifier.padding(bottom = 4.dp)) {
            when {
                now != null -> MediaNowCard(now, hero = false, bare = true, onOpen = onNow)
                resume != null -> MediaResumeCard(resume, hero = false, bare = true, onClick = { onResume(resume) })
            }
            ShelfLabel("Musica") { open(if (spotifyOn) Routes.MUSIC_DISCOVER else Routes.login(MediaService.SPOTIFY)) }
            MusicShelf(open)
            ShelfLabel("Video") { open(Routes.MEDIA_NEWS) }
            VideoShelf(open)
        }
    }
}

/** Il nome di una fila dentro la card Media: tocca e apre la pagina intera. */
@Composable
private fun ShelfLabel(text: String, onClick: () -> Unit) {
    androidx.compose.material3.Text(
        sectionCase(text) + " ›",
        style = SectionTitleStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.clickable(onClick = onClick).padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
    )
}

/** Pura: il fumetto della card Musica tenuta premuta. */
internal fun musicCardActions(open: (String) -> Unit): Array<BubbleAction> = arrayOf(
    act(BubbleGroup.VAI, Icons.Outlined.FavoriteBorder, "Brani che ti piacciono", "quelli col cuore su Spotify") { open(Routes.LIKED_TRACKS) },
    act(BubbleGroup.VAI, Icons.Outlined.Radio, "Radio", "le stazioni preferite e le ultime sentite") { open(Routes.RADIO) },
    act(BubbleGroup.VAI, Icons.Outlined.Podcasts, "Podcast", "quelli che segui") { open(Routes.PODCAST) },
    Slot.open { open(Routes.MUSIC_DISCOVER) },
)

/** Pura: il fumetto della card Video tenuta premuta. */
internal fun videoCardActions(open: (String) -> Unit): Array<BubbleAction> = arrayOf(
    act(BubbleGroup.VAI, Icons.Outlined.WatchLater, "Da vedere dopo", "i video che hai salvato") { open(Routes.savedMedia(video = true)) },
    Slot.open { open(Routes.MEDIA_NEWS) },
)
