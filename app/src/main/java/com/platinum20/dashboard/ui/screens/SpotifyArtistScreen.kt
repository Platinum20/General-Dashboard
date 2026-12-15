package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.platinum20.dashboard.capture.SavedLinks
import com.platinum20.dashboard.media.Loadable
import com.platinum20.dashboard.media.spotify.SpArtistPage
import com.platinum20.dashboard.media.spotify.SpItem
import com.platinum20.dashboard.media.spotify.SpReleaseGroup
import com.platinum20.dashboard.media.spotify.SpotifyArtist
import com.platinum20.dashboard.media.spotify.SpotifyStore

/**
 * La pagina di un artista (1.481, Antonio: "se vado su Pink Floyd dev'essere come Spotify"): la foto grande col nome
 * sopra, follower e generi, i Popolari numerati (cinque, poi "Altri"), la Discografia divisa in Album e
 * Singoli e EP, Raccolte (tutte, 1.494), e dove appare; il titolo Discografia apre l'elenco intero. Niente Riproduci né
 * Casuale (Antonio 15 dic): si tocca un brano e il resto va in coda; Casuale sta nel player. Il canale YouTube è uguale. Ci si arriva dalle storie in cima a Media, dalla ricerca e dal nome nel player.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArtistScreen(artist: SpItem, onBack: () -> Unit, onOpenItem: (SpItem) -> Unit) {
    val context = LocalContext.current
    val pages by SpotifyStore.artistPages.collectAsState()
    LaunchedEffect(artist.id) { SpotifyStore.loadArtist(artist) }
    val extras by com.platinum20.dashboard.media.spotify.ArtistExtras.all.collectAsState()
    val loadedName = pages[artist.id]?.data?.artist?.title
    LaunchedEffect(artist.id, loadedName) {
        com.platinum20.dashboard.media.spotify.ArtistExtras.load(context, artist.copy(title = loadedName ?: artist.title))
    }
    val state = pages[artist.id] ?: Loadable(loading = true)
    val page = state.data
    var showAll by rememberSaveable { mutableStateOf(false) }
    var group by rememberSaveable { mutableIntStateOf(0) }
    var everything by rememberSaveable { mutableStateOf(false) }
    val popular = page?.popular.orEmpty()
    if (everything && page != null) {
        BackHandler { everything = false }
        DiscographyScreen(page, loading = state.loading, onBack = { everything = false }, onOpenItem = onOpenItem)
        return
    }
    val name = page?.artist?.title ?: artist.title
    val playingKey = rememberPlayingKey()
    // Giro 2 (1.566): la foto a tutta larghezza col nome sopra, poi tutto sullo sfondo.
    // ← e ⋯ fermi in alto mentre scorri (Antonio 15 dic, come nelle note).
    HeroPage(Modifier.pageFloor()) {
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = listBottom(120.dp)),
        ) {
            item(key = "head") {
                val photo = page?.photo?.ifBlank { null } ?: artist.image
                val fanart = extras[artist.id]?.data?.art?.fanart?.ifBlank { null }
                MediaHero(
                    title = name,
                    // In cima la foto larga da TheAudioDB, come il banner di un canale, e la sua foto di Spotify piccola a
                    // sinistra del nome (Antonio 15 dic); senza, la foto di Spotify grande come prima.
                    image = fanart ?: photo,
                    nameImage = if (fanart != null) photo else null,
                    onBack = onBack,
                    style = HeroStyle.PHOTO,
                    over = "Artista",
                    // Un numero solo, subito sotto la foto come gli ascoltatori mensili di Spotify (Antonio 15 dic). Spotify
                    // non dà gli ascoltatori alle app: il numero sono i fan di Deezer, chiamati ascoltatori come vuole Antonio.
                    detail = audienceLine(extras[artist.id]?.data?.info?.fans ?: 0, "ascoltatori"),
                    onMore = { SavedLinks.spotify(page?.artist ?: artist)?.let(SavedLinks::offer) },
                )
            }
            if (page == null && state.loading) item(key = "loading") { PlaceholderList(Modifier.padding(horizontal = 16.dp), rows = 5, label = "Carico l'artista") }
            state.error?.takeIf { page == null }?.let { error ->
                item(key = "error") { Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
            }
            if (popular.isNotEmpty()) {
                val shown = if (showAll) popular else popular.take(SpotifyArtist.POPULAR_SHORT)
                // Come i Popolari di Spotify (Antonio 15 dic): numero, copertina, titolo e una riga; niente ⋮ per brano
                // (le opzioni restano sul tieni premuto). Sotto, "Mostra altro" al centro.
                mediaGroup(
                    key = "popular",
                    title = "Popolari",
                    items = shown,
                    itemKey = { it.uri },
                    footer = if (popular.size > SpotifyArtist.POPULAR_SHORT) ({ ShowMoreButton(showAll) { showAll = !showAll } }) else null,
                ) { i, track ->
                    MediaRow(
                        title = track.title,
                        line = popularLine(track, name),
                        image = track.image,
                        rank = i + 1,
                        now = track.uri == playingKey,
                        click = Modifier.tapOrSave({ SavedLinks.spotify(track) }) { playTracks(context, popular, track) },
                    )
                }
            }
            // «Appare in» è un chip come gli altri (Antonio, 1.789), non più una fila a sé.
            val groups = page?.let { p -> SpReleaseGroup.entries.filter { it.of(p).isNotEmpty() } }.orEmpty()
            if (page != null && groups.isNotEmpty()) {
                // Il titolo apre l'elenco intero; la fila mostra tutto il gruppo scelto, dal più nuovo.
                mediaShelf("disc", "Discografia", onOpen = { everything = true }) {
                    Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        groups.forEach { g ->
                            CanvasChip(selected = g == groups.getOrElse(group) { groups[0] }, onClick = { group = groups.indexOf(g) }, label = g.label)
                        }
                    }
                    val chosen = groups.getOrElse(group) { groups[0] }
                    ReleaseCovers(chosen.of(page), onOpenItem, showArtist = chosen == SpReleaseGroup.APPEARS, onAll = { everything = true })
                }
            }
            // Artisti simili (15 dic, Antonio): da Deezer, perché Spotify non li dà più. I fan stanno sotto il nome.
            val extra = extras[artist.id]?.data
            // MIX (Antonio 15 dic): la radio dell'artista e lui insieme a un artista simile. Si fanno al tocco e poi
            // restano nella fila Musica; i suoi brani migliori sono già i Popolari, quindi niente "This is".
            val me = page?.artist ?: artist
            val partners = extra?.similar.orEmpty().take(MIX_PARTNERS)
            mediaShelf("mixes", "Mix") {
                LazyRow(state = rememberRowAtStart(), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(listOf<SpItem?>(null) + partners, key = { "mix-" + (it?.id ?: "radio") }) { with ->
                        Column(
                            Modifier.width(SIMILAR_PHOTO).bouncyPress(0.96f).clip(MaterialTheme.shapes.medium).clickable {
                                com.platinum20.dashboard.capture.CaptureFeedback.tell(context, "Preparo il mix…")
                                com.platinum20.dashboard.media.spotify.MadeStore.startArtistMix(context, me, with) {
                                    com.platinum20.dashboard.capture.CaptureFeedback.tell(context, it)
                                }
                            },
                        ) {
                            CaptionedCover(
                                com.platinum20.dashboard.media.spotify.MadeForYou.artistMixTitle(name, with?.title),
                                if (with == null) "Lui e gli artisti vicini" else "Uno e uno",
                                titleLines = 2,
                            ) {
                                Cover(
                                    (with?.image ?: page?.photo ?: artist.image).orEmpty(),
                                    MaterialTheme.shapes.medium, SIMILAR_PHOTO, MediaMark(MediaType.MUSIC),
                                )
                            }
                        }
                    }
                }
            }
            if (extra != null && extra.similar.isNotEmpty()) mediaShelf("similar", "Artisti simili") {
                LazyRow(state = rememberRowAtStart(), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(extra.similar, key = { "sim-" + it.id }) { other ->
                        Column(Modifier.width(SIMILAR_PHOTO).bouncyPress(0.96f).tapOrSave({ SavedLinks.spotify(other) }) { onOpenItem(other) }) {
                            CaptionedCover(other.title, null, titleLines = 1, centered = true) { Cover(other.image, CircleShape, SIMILAR_PHOTO) }
                        }
                    }
                }
            }
        }
    }
    }
}

/**
 * "Tutta la discografia" (1.494, Antonio: "tutto quello che hanno pubblicato, anche gli album, tutto quanto"):
 * ogni uscita dalla più nuova, una riga ciascuna (copertina, titolo, tipo · anno), i chip per restringere a un gruppo.
 * Toccata un'uscita si apre la sua pagina con i brani.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiscographyScreen(page: SpArtistPage, loading: Boolean, onBack: () -> Unit, onOpenItem: (SpItem) -> Unit) {
    // Le altre pagine si chiedono solo qui, una volta (1.525): aprire l'artista ne scarica solo la prima di ogni gruppo.
    LaunchedEffect(page.artist.id) { SpotifyStore.loadDiscography(page.artist.id) }
    var only by rememberSaveable { mutableStateOf<SpReleaseGroup?>(null) }
    val groups = SpReleaseGroup.entries.filter { it.of(page).isNotEmpty() }
    val rows = if (only == SpReleaseGroup.APPEARS) page.appearsOn.map { it to SpReleaseGroup.APPEARS } else SpotifyArtist.everything(page, only)
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Column(Modifier.fillMaxSize().pageFloor()) {
        TopLevelBar(
            title = "Discografia",
            subtitle = page.artist.title + " · " + releasesLine(maxOf(page.ownTotal, SpotifyArtist.everything(page).size)),
            onBack = onBack,
            scrollBehavior = scroll,
        )
        LazyColumn(
            Modifier.fillMaxSize().nestedScroll(scroll.nestedScrollConnection),
            contentPadding = PaddingValues(bottom = listBottom(120.dp)),
        ) {
            if (groups.isNotEmpty()) item(key = "chips") {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Niente «Tutto» (Antonio, 1.789): senza chip scelto si vede tutto; un tocco sul chip scelto lo toglie.
                    items(groups) { g -> CanvasChip(selected = only == g, onClick = { only = if (only == g) null else g }, label = g.label) }
                }
            }
            // Un gruppo per anno sullo sfondo, come i mesi del Calendario (1.563, giro 2 senza card): dentro le uscite di quell'anno, dalla più nuova.
            SpotifyArtist.byYear(rows) { (item, _) -> page.released[item.id]?.year }.forEach { (year, list) ->
                mediaGroup(
                    key = "y$year",
                    title = year,
                    items = list,
                    itemKey = { (item, g) -> g.name + item.uri },
                    trailing = { Text(releasesLine(list.size), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                ) { _, (item, g) ->
                    MediaRow(
                        title = item.title,
                        line = if (g == SpReleaseGroup.APPEARS) item.subtitle else g.one,
                        image = item.image,
                        mark = MediaMarks.of(item),
                        click = Modifier.tapOrSave({ SavedLinks.spotify(item) }) { onOpenItem(item) },
                    )
                }
            }
            if (loading && !page.complete) item(key = "more") { PlaceholderList(rows = 3, label = "Carico il resto della discografia") }
        }
    }
}

/** "1 uscita", "42 uscite". */
internal fun releasesLine(n: Int): String = if (n == 1) "1 uscita" else "$n uscite"

/** 252000 → "4:12". */
internal fun duration(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

/** Album o singoli in fila: copertina, titolo, sotto l'anno (o l'artista, per "Appare in"). */
@Composable
private fun ReleaseCovers(list: List<SpItem>, onOpen: (SpItem) -> Unit, showArtist: Boolean = false, onAll: (() -> Unit)? = null) {
    val tile = coverTileWidth()
    // Il gruppo cambia coi chip: la fila riparte dall'inizio, dalla più nuova.
    val state = rememberLazyListState()
    LaunchedEffect(list) { state.scrollToItem(0) }
    LazyRow(state = state, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(list, key = { "rel-" + it.uri }) { album ->
            // Tenendo premuta una copertina: Salva, come per i brani (15 dic).
            Column(Modifier.width(tile).bouncyPress(0.96f).tapOrSave({ SavedLinks.spotify(album) }) { onOpen(album) }) {
                val year = album.subtitle.substringAfterLast(" · ", "")
                CaptionedCover(album.title, if (showArtist) album.subtitle.substringBefore(" · ") else year) {
                    Cover(album.image, MaterialTheme.shapes.medium, tile, MediaMarks.of(album))
                }
            }
        }
        if (onAll != null && list.size > ALL_AFTER) item(key = "all") { AllTile(tile, "Tutta la discografia", releasesLine(list.size), images = list.take(4).map { it.image }, onClick = onAll) }
    }
}

/** La foto tonda di un artista simile. */
private val SIMILAR_PHOTO = 104.dp

/** Quanti artisti simili hanno un mix con lui nella fila Mix. */
private const val MIX_PARTNERS = 3

/**
 * Il numero sotto il nome di artista e canale, scritto per intero come fa Spotify ("18.509.046 ascoltatori",
 * "1.230.000 iscritti"): stessa riga per tutti e due (Antonio 15 dic). Vuota senza numero. Pura, nei test.
 */
internal fun audienceLine(count: Long, what: String): String =
    if (count <= 0) "" else java.text.NumberFormat.getIntegerInstance(java.util.Locale.ITALY).format(count) + " " + what

/** Con poche uscite la fila basta da sola; oltre, in fondo c'è la discografia intera. */
private const val ALL_AFTER = 6

/**
 * La riga sotto un brano dei Popolari: con chi è (se non è solo l'artista della pagina), poi la durata. Spotify mostra
 * gli ascolti, che alle app non dà: la durata è quello che c'è. Funzione pura, provata nei test.
 */
internal fun popularLine(track: com.platinum20.dashboard.media.spotify.SpItem, artist: String): String {
    val others = track.subtitle.substringBefore(" · ").split(", ")
        .filter { it.isNotBlank() && !it.equals(artist, ignoreCase = true) }
    val explicit = track.subtitle.endsWith(" · E")
    return listOfNotNull(
        "E".takeIf { explicit },
        others.takeIf { it.isNotEmpty() }?.let { "con " + it.joinToString(", ") },
        track.durationMs.takeIf { it > 0 }?.let(::duration),
    ).joinToString(" · ")
}
