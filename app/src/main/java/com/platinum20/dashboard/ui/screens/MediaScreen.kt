package com.platinum20.dashboard.ui.screens

import com.platinum20.dashboard.media.coverImage
import com.platinum20.dashboard.capture.SavedLink
import com.platinum20.dashboard.capture.SavedLinks
import com.platinum20.dashboard.Routes
import androidx.compose.runtime.DisposableEffect
import com.platinum20.dashboard.media.youtube.YouTubeStore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.foundation.border
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.platinum20.dashboard.media.Accounts
import com.platinum20.dashboard.media.spotify.SpotifyAuth
import com.platinum20.dashboard.media.youtube.YouTubeAuth
import androidx.compose.ui.platform.LocalContext
import com.platinum20.dashboard.adblock.AdBlocker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.platinum20.dashboard.media.MediaService
import androidx.compose.runtime.LaunchedEffect
import com.platinum20.dashboard.media.podcast.PodcastStore
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import coil3.compose.AsyncImage
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material3.FilterChip
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.platinum20.dashboard.settings.AppSettings
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.outlined.Close
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.outlined.History
import androidx.compose.runtime.remember
import com.platinum20.dashboard.media.MediaHistory
import com.platinum20.dashboard.media.Resume
import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.ResumeKind
import com.platinum20.dashboard.media.VideoLibrary
import com.platinum20.dashboard.media.youtube.player.YtPlayer

import com.platinum20.dashboard.media.PlaySource
import com.platinum20.dashboard.media.Playback
import com.platinum20.dashboard.media.Playing
import com.platinum20.dashboard.media.podcast.EpisodeDate
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor

/** L'ultima tessera di una fila: apre la pagina con tutto (stessa altezza delle copertine). */
@Composable
internal fun AllTile(
    height: androidx.compose.ui.unit.Dp,
    title: String,
    line: String,
    /** Le copertine di quello che c'è dentro (1.493, Antonio: "sono senza art"): una sola riempie, da 4 in su un mosaico. */
    images: List<String> = emptyList(),
    type: MediaType? = null,
    onClick: () -> Unit,
) {
    val art = images.filter { it.isNotBlank() }.distinct()
    MediaTile(
        height, wide = false, image = if (art.size in 1..3) art.first() else "", title = title, author = line, date = null,
        mark = type?.let { MediaMark(it) }, click = Modifier.clickable(onClick = onClick),
    ) {
        when {
            art.size >= 4 -> CoverMosaic(art.take(4), Modifier.matchParentSize())
            art.isEmpty() && type == null -> Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(32.dp),
            )
        }
        if (art.size >= 4) MediaMarkOverlay(type?.let { MediaMark(it) })
    }
}

/** Quattro copertine in un quadrato 2×2, come le playlist di Spotify. */
@Composable
internal fun CoverMosaic(images: List<String>, modifier: Modifier) {
    Column(modifier) {
        images.chunked(2).forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth()) {
                row.forEach { url ->
                    AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

/**
 * La card media, una sola in tutta l'app (Media e Oggi): stretta, una riga. Mostra quello che suona
 * adesso oppure, se nulla suona, l'ultima cosa lasciata a metà da far ripartire.
 */
@Composable
internal fun MediaNowCard(
    now: Playing,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    hero: Boolean = true,
    /** Senza card intorno: una riga dentro la card Media della Home (revisione congrua 36 A). */
    bare: Boolean = false,
    /** La coda dentro il blocco (1.475, Antonio): "Dopo: titolo · altri N", un tocco la apre. */
    next: String? = null,
    more: Int = 0,
    onQueue: (() -> Unit)? = null,
) {
    MediaRowCard(
        footer = if (next != null && onQueue != null) ({ QueueLine(next, more, onQueue) }) else null,
        hero = hero,
        bare = bare,
        label = com.platinum20.dashboard.media.NowLine.label(now.playing),
        title = now.title,
        detail = com.platinum20.dashboard.media.NowLine.detail(if (now.live) "● In diretta" else now.subtitle, now.source.label),
        progress = if (!now.live && now.durationMs > 0) now.progress else null,
        onClick = onOpen,
        onLongClick = { Playback.currentAsItem()?.let { SavedLinks.offer(SavedLink.Media(it)) } },
        modifier = modifier,
        thumb = {
            Box(Modifier.size(THUMB.dp).clip(MaterialTheme.shapes.medium), contentAlignment = Alignment.Center) {
                IconTile(sourceIcon(now.source), sourceAccent(now.source), size = THUMB.dp, iconSize = (THUMB / 2).dp)
                if (now.source == PlaySource.SPEECH && now.artwork.isBlank()) SpeechCover(Modifier.matchParentSize(), now.title, now.coverLabel)
                else if (now.artwork.isNotBlank()) {
                    AsyncImage(model = now.artwork, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                }
            }
        },
        action = {
            FilledIconButton(onClick = { Playback.toggle() }) {
                Icon(if (now.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (now.playing) "Pausa" else "Riproduci")
            }
        },
    )
}

/** La copertina della card media: quadrata e piccola, perché la card resta stretta. */
private const val THUMB = 64

/** Il corpo della card media: copertina, tre righe di testo e un tasto; identico nei due stati. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun MediaRowCard(
    /** Il blocco colorato della pagina (in Media); in Home il blocco colorato è già Adesso, qui la card è normale. */
    hero: Boolean,
    bare: Boolean,
    label: String,
    title: String,
    detail: String,
    progress: Float?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier,
    thumb: @Composable () -> Unit,
    action: @Composable () -> Unit,
    footer: (@Composable () -> Unit)? = null,
) {
    val body: @Composable () -> Unit = {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            thumb()
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                if (label.isNotBlank()) Text(label, style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current.copy(alpha = 0.7f), maxLines = 1)
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (detail.isNotBlank()) {
                    Text(detail, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                progress?.let {
                    Spacer(Modifier.height(6.dp))
                    ProgressLine(progress = { it })
                }
            }
            Spacer(Modifier.size(8.dp))
            action()
        }
        footer?.invoke()
    }
    if (bare) {
        Column(modifier.fillMaxWidth().bouncyPress(0.98f).then(Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick))) { body() }
        return
    }
    CanvasCard(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier.fillMaxWidth().bouncyPress(0.98f),
        shape = MaterialTheme.shapes.extraLarge,
        // Come "Adesso": il blocco colorato è quello che sta succedendo (o che riprende) ora. In Home no:
        // un solo blocco colorato per pagina, e lì è Adesso.
        colors = if (hero) CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) else null,
    ) {
        body()
    }
}

/** L'ultima riga del blocco colorato: cosa viene dopo. Prende il colore del blocco, niente card a parte. */
@Composable
private fun QueueLine(next: String, more: Int, onClick: () -> Unit) {
    val ink = LocalContentColor.current
    androidx.compose.material3.HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = ink.copy(alpha = 0.18f))
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            androidx.compose.ui.text.buildAnnotatedString {
                append("Dopo: ")
                withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)) { append(next) }
                if (more > 0) append(" · altri $more")
            },
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = Says.QUEUE, modifier = Modifier.size(18.dp))
    }
}

/** Apre la cosa da riprendere dal punto lasciato: i video nel loro player, tutto il resto nel player unico. */
internal fun openResumeItem(
    context: android.content.Context,
    item: ResumeItem,
    /** Falso: si carica fermo e aspetta il play (aperto da una nota). */
    autoplay: Boolean = true,
    openRoute: (String) -> Unit,
) {
    openRoute(com.platinum20.dashboard.media.MediaLauncher.start(context, item, autoplay))
}

internal fun ResumeItem.icon(): ImageVector = when (kind) {
    ResumeKind.VIDEO -> Icons.Outlined.PlayCircle
    ResumeKind.YOUTUBE -> Icons.Outlined.OndemandVideo
    ResumeKind.MUSIC -> Icons.Outlined.MusicNote
    ResumeKind.SPOTIFY -> Icons.Outlined.GraphicEq
    ResumeKind.RADIO -> Icons.Outlined.Radio
    ResumeKind.PODCAST -> Icons.Outlined.Mic
    ResumeKind.READING -> Icons.Outlined.Headphones
}

internal fun ResumeItem.accent(): TileAccent = when (kind) {
    ResumeKind.VIDEO -> TileAccent.BLUE
    ResumeKind.YOUTUBE -> TileAccent.ORANGE
    ResumeKind.MUSIC, ResumeKind.SPOTIFY -> TileAccent.GREEN
    ResumeKind.RADIO, ResumeKind.PODCAST -> TileAccent.PURPLE
    ResumeKind.READING -> TileAccent.BLUE
}

/** Si ascolta (musica, radio, podcast) o si guarda (video)? Decide "Ascolta di nuovo" o "Guarda di nuovo". */
private val ResumeItem.listened: Boolean
    get() = kind == ResumeKind.MUSIC || kind == ResumeKind.SPOTIFY || kind == ResumeKind.RADIO || kind == ResumeKind.PODCAST || kind == ResumeKind.READING


/** Un errore del feed Video che si risolve solo rientrando (cookie persi, accesso scaduto), non riprovando. */
internal fun videoFeedNeedsSignIn(error: String): Boolean {
    val e = error.lowercase()
    return listOf("accesso", "accedi", "login", "sign in", "401", "403", "scadut").any { it in e }
}
