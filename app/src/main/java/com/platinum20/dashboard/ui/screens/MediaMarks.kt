package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platinum20.dashboard.media.ResumeKind
import com.platinum20.dashboard.media.spotify.SpItem
import com.platinum20.dashboard.media.spotify.SpKind

/** Il blu di "adesso" sulle immagini (diretta in corso): fisso, perché nel tema Puro il primario è nero. */
internal val LiveBlue = Color(0xFF4A64FF)

/** Che cosa è una copertina (1.485, Antonio): musica, video, podcast o radio. */
enum class MediaType { MUSIC, VIDEO, PODCAST, RADIO, READING }

/** I segni sopra una copertina: il simbolo del tipo in alto a sinistra, la durata in basso a destra (vuota = niente). */
data class MediaMark(
    val type: MediaType,
    val duration: String? = null,
    /** Una diretta in corso: il segno è blu, il colore di "adesso" (1.541). */
    val live: Boolean = false,
    /** Quanto ne hai visto o sentito (0..1): una barra sottile in fondo alla copertina (versione 4, R3-15). */
    val progress: Float = 0f,
    /** Visto fino alla fine: «✓ visto» al posto della durata (idea 97). */
    val seen: Boolean = false,
    /** Scaricato sul telefono: «⤓» in alto a destra (R3-16). */
    val saved: Boolean = false,
    /** In basso a sinistra: lo stato della diretta o quando è uscito (Antonio 15 dic, come la durata a destra). */
    val corner: String? = null,
)

/**
 * Simbolo e durata su ogni copertina (1.485, Antonio: "ovunque appaia un media"): così in un feed che mescola Spotify,
 * YouTube, podcast e radio si capisce a colpo d'occhio cosa parte. La radio non ha durata: dice LIVE.
 */
object MediaMarks {
    const val LIVE = "LIVE"
    /** «✓ visto» sui video, «✓ sentito» sul resto. */
    fun seenLabel(type: MediaType): String = if (type == MediaType.VIDEO) "✓ visto" else "✓ sentito"

    /** Il segno di una puntata: durata, quanto ne hai sentito, sentita (idea 33). */
    fun episode(e: com.platinum20.dashboard.media.podcast.Episode): MediaMark {
        val pos = com.platinum20.dashboard.media.podcast.PodcastStore.positions.value[e.id] ?: 0L
        val dur = e.durationSec * 1000
        return MediaMark(
            MediaType.PODCAST, clock(dur),
            progress = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f,
            seen = seen(pos, dur),
        )
    }
    /** La barra di quanto hai visto: da un poco a quasi tutto (oltre = visto). */
    const val BAR_FROM = 0.02f
    const val BAR_TO = 0.95f

    /** Visto se sei arrivato oltre [BAR_TO], o agli ultimi 30 secondi. */
    fun seen(positionMs: Long, durationMs: Long): Boolean =
        durationMs > 0 && (positionMs >= durationMs * BAR_TO || positionMs >= durationMs - 30_000)

    fun of(item: SpItem): MediaMark? = when (item.kind) {
        SpKind.ARTIST -> null
        SpKind.SHOW -> MediaMark(MediaType.PODCAST)
        SpKind.EPISODE -> MediaMark(MediaType.PODCAST, clock(item.durationMs))
        SpKind.TRACK -> MediaMark(MediaType.MUSIC, clock(item.durationMs))
        SpKind.ALBUM, SpKind.PLAYLIST -> MediaMark(MediaType.MUSIC)
    }

    fun type(kind: ResumeKind): MediaType = when (kind) {
        ResumeKind.VIDEO, ResumeKind.YOUTUBE -> MediaType.VIDEO
        ResumeKind.MUSIC, ResumeKind.SPOTIFY -> MediaType.MUSIC
        ResumeKind.PODCAST -> MediaType.PODCAST
        ResumeKind.RADIO -> MediaType.RADIO
        ResumeKind.READING -> MediaType.READING
    }

    fun of(kind: ResumeKind, durationMs: Long): MediaMark = when (val t = type(kind)) {
        MediaType.RADIO -> MediaMark(t, LIVE)
        MediaType.PODCAST -> MediaMark(t, clock(durationMs))
        else -> MediaMark(t, clock(durationMs))
    }

    /** 252000 → "4:12", 3723000 → "1:02:03"; null se non si sa. */
    fun clock(ms: Long): String? {
        if (ms <= 0) return null
        val s = ms / 1000
        val h = s / 3600
        return if (h > 0) "%d:%02d:%02d".format(h, (s % 3600) / 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    }

    /** Durate lunghe in parole (totale di coda o playlist): "38 min", "1 h 12 min"; le copertine usano [clock] (giro 2, 13). */
    fun minutes(ms: Long): String? {
        if (ms < 60_000) return null
        val m = ms / 60_000
        return if (m >= 60) "${m / 60} h ${m % 60} min".replace(" 0 min", "") else "$m min"
    }

    internal fun icon(type: MediaType): ImageVector = when (type) {
        MediaType.MUSIC -> Icons.Outlined.MusicNote
        MediaType.VIDEO -> Icons.Filled.PlayArrow
        MediaType.PODCAST -> Icons.Outlined.Mic
        MediaType.RADIO -> Icons.Outlined.Radio
        MediaType.READING -> Icons.Outlined.Headphones
    }

    internal fun label(type: MediaType): String = when (type) {
        MediaType.MUSIC -> "Musica"
        MediaType.VIDEO -> "Video"
        MediaType.PODCAST -> "Podcast"
        MediaType.RADIO -> "Radio"
        MediaType.READING -> "Lettura"
    }
}

/**
 * Disegna [mark] dentro la copertina (il Box che la contiene). [compact] per le copertine piccole delle righe;
 * [inset] più grande sulle copertine tonde, che taglierebbero gli angoli.
 */
@Composable
fun BoxScope.MediaMarkOverlay(mark: MediaMark?, compact: Boolean = false, inset: Dp = if (compact) 3.dp else 6.dp, showType: Boolean = false) {
    mark ?: return
    val badge = Color.Black.copy(alpha = 0.66f)
    // Il simbolo del tipo (▶ sui video, ♪ sulle canzoni) in alto a sinistra è tolto ovunque (Antonio, 1.789).
    if (showType) Box(
        Modifier
            .align(Alignment.TopStart)
            .padding(inset)
            .size(if (compact) 16.dp else 22.dp)
            .background(badge, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            MediaMarks.icon(mark.type),
            contentDescription = MediaMarks.label(mark.type),
            tint = Color.White,
            modifier = Modifier.size(if (compact) 11.dp else 14.dp),
        )
    }
    if (mark.saved) Text(
        "⤓",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = if (compact) 10.sp else 12.sp),
        color = Color.White,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(inset)
            .background(badge, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = if (compact) 3.dp else 5.dp, vertical = 1.dp),
    )
    if (!mark.seen && mark.progress in MediaMarks.BAR_FROM..MediaMarks.BAR_TO) Box(
        Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.35f)),
    ) {
        Box(Modifier.fillMaxWidth(mark.progress).height(3.dp).background(MaterialTheme.colorScheme.primary))
    }
    @Composable
    fun chip(text: String, align: Alignment, blue: Boolean) = Text(
        text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = if (compact) 9.sp else 11.sp),
        color = Color.White,
        maxLines = 1,
        modifier = Modifier
            .align(align)
            .padding(inset)
            .background(if (blue) LiveBlue else badge, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = if (compact) 3.dp else 5.dp, vertical = 1.dp),
    )
    (if (mark.seen) MediaMarks.seenLabel(mark.type) else mark.duration)?.let { chip(it, Alignment.BottomEnd, blue = false) }
    mark.corner?.takeIf { it.isNotBlank() }?.let { chip(it, Alignment.BottomStart, blue = mark.live) }
}

/**
 * La tessera unica di Media (1.486, Antonio: "la musica quadrata, i video rettangolari, per il resto uguali"): stessa
 * altezza di copertina [height], simbolo e durata sopra, poi titolo su due righe e autore con la data tutta a destra.
 * [wide] = video (16:9), se no quadrata; [round] per artisti e radio.
 */
@Composable
internal fun MediaTile(
    height: Dp,
    wide: Boolean,
    image: String,
    title: String,
    author: String?,
    date: String?,
    mark: MediaMark?,
    /** Il tocco: `Modifier.clickable { }` o `tapOrSave(...)` (tenendo premuto si salva). */
    click: Modifier,
    round: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val width = if (wide) height * 16f / 9f else height
    val shape = if (round) CircleShape else MaterialTheme.shapes.medium
    androidx.compose.foundation.layout.Column(
        Modifier
            .width(width)
            .bouncyPress(0.96f)
            .then(click),
        horizontalAlignment = if (round) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        CaptionedCover(title, author, centered = round) {
            Box(
                Modifier.width(width).height(height).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                mark?.let {
                    Icon(MediaMarks.icon(it.type), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (image.isNotBlank()) {
                    coil3.compose.AsyncImage(
                        model = image,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                if (round) MediaMarkOverlay(mark, inset = height * 0.1f) else MediaMarkOverlay(mark)
                // Quando è uscito: una schedina in basso a sinistra sulla copertina, non più sotto (Antonio 15 dic).
                if (mark?.corner.isNullOrBlank()) CoverChip(date, Modifier.align(Alignment.BottomStart).padding(6.dp))
                overlay()
            }
        }
    }
}

/** Altezza di [MediaLine]: la copertina di un video 16:9 larga [MEDIA_LINE_SLOT] e quella quadrata della musica. */
internal val MEDIA_LINE_HEIGHT = 72.dp
internal val MEDIA_LINE_SLOT = 128.dp

/**
 * La riga unica delle liste di Media dove musica e video stanno insieme (1.488, Antonio: "che abbiano tutti lo stesso
 * aspetto", e "nelle cose verticali basta che siano uguali"): stessa altezza, nessun bordo, la stessa copertina 16:9 per
 * musica e video (quadrata/rettangolare solo nelle file orizzontali), così il testo parte sempre dallo stesso punto.
 * [wide] resta per chi la chiama: dice solo se è un video.
 */
@Composable
internal fun MediaLine(
    wide: Boolean,
    image: String,
    title: String,
    author: String?,
    mark: MediaMark?,
    click: Modifier,
    round: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val shape = if (round) CircleShape else MaterialTheme.shapes.medium
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().height(MEDIA_LINE_HEIGHT).bouncyPress(0.97f).clip(MaterialTheme.shapes.medium).then(click),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(MEDIA_LINE_SLOT).height(MEDIA_LINE_HEIGHT), contentAlignment = Alignment.Center) {
            Box(
                Modifier.width(if (round) MEDIA_LINE_HEIGHT else MEDIA_LINE_SLOT).height(MEDIA_LINE_HEIGHT)
                    .clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                mark?.let { Icon(MediaMarks.icon(it.type), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (image.isNotBlank()) {
                    coil3.compose.AsyncImage(
                        model = image,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                if (round) MediaMarkOverlay(mark, compact = true, inset = MEDIA_LINE_HEIGHT * 0.1f) else MediaMarkOverlay(mark, compact = true, inset = 4.dp)
                overlay()
            }
        }
        androidx.compose.foundation.layout.Spacer(Modifier.width(12.dp))
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            author?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
    }
}

