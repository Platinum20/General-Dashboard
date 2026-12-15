package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.allowHardware
import coil3.toBitmap
import com.platinum20.dashboard.media.CanvasPlayer

/**
 * I pezzi delle pagine di Spotify e YouTube (giro 2, 1.566, Antonio: mockup /mnt/project-files/spotify-redesign/v2):
 * come le altre pagine intere dell'app (Calendario, News) le righe stanno SULLO SFONDO, non in card. In cima un solo
 * blocco: immagine grande, il nome una volta sola, un tasto ▶ grande; il colore lo dà la copertina e sfuma nello sfondo.
 */
internal object MediaPage {
    /** Lo spazio fra un gruppo e l'altro. */
    val GAP = 12.dp
    /** La copertina quadrata del blocco in cima (album, playlist, mix). */
    val HERO_COVER = 240.dp
    /** La foto tonda (canale). */
    val HERO_ROUND = 112.dp
    /** L'altezza della foto a tutta larghezza (artista). */
    val HERO_PHOTO = 300.dp
    /**
     * L'altezza del banner di un canale YouTube: parte dal bordo in alto dietro ← e ⋯ e si ritaglia sulla parte
     * centrale (Antonio 15 dic: niente spazio vuoto sopra e sotto), vedi [BannerScale].
     */
    val HERO_BANNER = 190.dp
}

/**
 * Il banner da TV di YouTube (2560×1440) ha il disegno vero solo nella striscia centrale (1546×423, quella che si vede
 * su ogni schermo); sopra e sotto molti canali hanno uno sfondo sfocato o vuoto. Ingrandisce finché quella striscia
 * copre tutto il riquadro (Antonio 15 dic, ChippyGaming: si vedevano ancora sopra e sotto): si perdono un po' i lati.
 */
internal object BannerScale : ContentScale {
    private const val SAFE_WIDTH = 1546f / 2560f
    private const val SAFE_HEIGHT = 423f / 1440f

    override fun computeScaleFactor(srcSize: androidx.compose.ui.geometry.Size, dstSize: androidx.compose.ui.geometry.Size): androidx.compose.ui.layout.ScaleFactor {
        val s = bannerScale(srcSize.width, srcSize.height, dstSize.width, dstSize.height)
        return androidx.compose.ui.layout.ScaleFactor(s, s)
    }

    /** Puro, per i test: la striscia centrale copre il riquadro in larghezza E in altezza. */
    fun bannerScale(srcW: Float, srcH: Float, dstW: Float, dstH: Float): Float =
        if (srcW <= 0f || srcH <= 0f) 1f else maxOf(dstW / (srcW * SAFE_WIDTH), dstH / (srcH * SAFE_HEIGHT))
}

/** Come si mostra l'immagine in cima: copertina quadrata, foto tonda (canale) o foto a tutta larghezza (artista). */
internal enum class HeroStyle { COVER, ROUND, PHOTO }

/** La riga in alto del blocco: indietro a sinistra, ⋯ a destra. */
private val HERO_TOP_ROW = 56.dp

/** La riga piccola del blocco in cima: il tipo («Album») e i dettagli, col punto in mezzo. Pura. */
internal fun heroMeta(kind: String, detail: String): String =
    listOf(kind, detail).filter { it.isNotBlank() }.joinToString(" · ")

/** Il velo di ← e ⋯ sopra una foto: scuro, così si leggono anche su una foto bianca. */

/** Dove una pagina di Media tiene ← e ⋯ fermi in alto: [MediaHero] ci scrive i suoi, [HeroPage] li disegna. */
internal class HeroKeys {
    var back by androidx.compose.runtime.mutableStateOf<(() -> Unit)?>(null)
    var more by androidx.compose.runtime.mutableStateOf<(() -> Unit)?>(null)
    var photo by androidx.compose.runtime.mutableStateOf(false)
}

internal val LocalHeroKeys = androidx.compose.runtime.staticCompositionLocalOf<HeroKeys?> { null }

/**
 * La pagina di Media con ← e ⋯ FERMI in alto mentre la lista scorre sotto, come nelle note (Antonio 15 dic).
 * Il [MediaHero] dentro lascia il loro posto vuoto e passa qui i tasti.
 */
@Composable
internal fun HeroPage(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val keys = androidx.compose.runtime.remember { HeroKeys() }
    Box(modifier.fillMaxSize()) {
        androidx.compose.runtime.CompositionLocalProvider(LocalHeroKeys provides keys) { content() }
        if (keys.back != null || keys.more != null) Box(Modifier.statusBarsPadding()) {
            HeroKeysRow(keys.back, keys.more, keys.photo)
        }
    }
}

/** Dove sfuma la foto in cima, misurato dal suo bordo di sotto: piena fino a [HERO_FADE_START], vuota a [HERO_FADE_END]. */
private val HERO_FADE_START = 120.dp
private val HERO_FADE_END = 20.dp

/** ← e ⋯ senza bolla (Antonio, 1.789); sopra una foto inchiostro bianco con un'ombra morbida. */
@Composable
private fun HeroKeysRow(onBack: (() -> Unit)?, onMore: (() -> Unit)?, photo: Boolean) {
    Row(
        // 16 dp dal bordo come il resto della pagina (i tasti hanno già 2-4 dp loro).
        Modifier.fillMaxWidth().height(HERO_TOP_ROW).padding(start = 12.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) BackArrow(onBack, tint = if (photo) Color.White else Color.Unspecified)
        Spacer(Modifier.weight(1f))
        if (onMore != null) MoreButton(tint = if (photo) Color.White else Color.Unspecified) { onMore() }
    }
}

/** Il segno di verificato: un cerchietto grigio con la spunta (grigio come su YouTube: il blu vuol dire "adesso"). */
@Composable
private fun VerifiedMark(size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Check, contentDescription = "Verificato", tint = MaterialTheme.colorScheme.background, modifier = Modifier.size(size * 0.7f))
    }
}

/** La fotina tonda (artista, canale) col segno di verificato in basso a destra. */
@Composable
private fun BadgedAvatar(image: String, verified: Boolean) {
    Box(Modifier.size(26.dp)) {
        AsyncImage(model = image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(24.dp).clip(CircleShape))
        if (verified) Box(
            Modifier.align(Alignment.BottomEnd).size(12.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.background).padding(1.dp).clip(CircleShape)
                // Grigio come il segno di YouTube: il blu in Canvas vuol dire "adesso" o un'azione.
                .background(MaterialTheme.colorScheme.onSurfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Check, contentDescription = "Verificato", tint = MaterialTheme.colorScheme.background, modifier = Modifier.size(8.dp))
        }
    }
}

/**
 * Il blocco in cima di ogni pagina di Media, con le stesse righe del blocco colorato ([HeroCard]): una riga piccola
 * sopra ([over], il tipo: "RADIO · POP"), il nome grande, UNA riga sotto (la riga che si tocca [onLine] "Madame ›",
 * con la sua foto [lineImage], e dopo il punto i [detail]), poi la descrizione. I tasti sempre negli stessi posti:
 * a sinistra il ▶ solo dove non c'è una lista da toccare (radio, podcast), a destra Segui/Iscriviti/Mi piace
 * ([buttons]) e Altro. Casuale sta solo nel player (Antonio 15 dic). Il nome c'è una volta sola.
 */
@Composable
internal fun MediaHero(
    title: String,
    image: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    style: HeroStyle = HeroStyle.COVER,
    /** Con [HeroStyle.PHOTO]: quanto è alta l'immagine (il banner di un canale è più basso della foto di un artista). */
    photoHeight: androidx.compose.ui.unit.Dp = MediaPage.HERO_PHOTO,
    /** Con [HeroStyle.PHOTO]: l'immagine è un banner YouTube da TV, ritagliato sulla sua striscia centrale. */
    banner: Boolean = false,
    mark: MediaMark? = null,
    /** La riga piccola sopra il nome: il tipo (Radio, Podcast, Playlist…), maiuscolo come i titoli delle card. */
    over: String = "",
    line: String = "",
    lineImage: String? = null,
    /** La fotina è di un canale verificato: un piccolo segno sopra, al posto della scritta (Antonio 15 dic). */
    lineBadge: Boolean = false,
    /** La fotina tonda a sinistra del nome (il canale sopra il suo banner, l'artista sopra la foto larga). */
    nameImage: String? = null,
    /** Verificato (canale): un piccolo segno accanto al nome, al posto della parola (Antonio 15 dic). */
    verified: Boolean = false,
    onLine: (() -> Unit)? = null,
    detail: String = "",
    description: String = "",
    descriptionLines: Int = 2,
    /** Un tocco sulla descrizione (la chiude, sul canale). */
    onDescription: (() -> Unit)? = null,
    onPlay: (() -> Unit)? = null,
    /** Sta suonando proprio questo (una radio, un podcast): il tasto grande diventa ❚❚. */
    playing: Boolean = false,
    onMore: (() -> Unit)? = null,
    picture: (@Composable () -> Unit)? = null,
    /** Tasti di un momento sotto il nome (Fine del riordino); le opzioni di sempre stanno in [onMore]. */
    showButtons: Boolean = false,
    buttons: @Composable RowScope.() -> Unit = {},
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    val haptic = rememberHaptic()
    val tint = rememberCoverTint(image)
    val bg = MaterialTheme.colorScheme.background
    val centered = style == HeroStyle.ROUND
    // La riga piccola sopra e il nome: nella foto (PHOTO) stanno DENTRO l'immagine, sopra al bordo, non a metà fra
    // foto e pagina (Antonio 15 dic, "più sopra").
    // Album, playlist, mix (COVER) come su Spotify: il tipo non sta sopra il nome ma nella riga piccola «Album · 2001».
    val cover = style == HeroStyle.COVER
    // Artista e canale (Antonio 2026-12-15): la fotina grande (doppia) a sinistra e, a destra, centrati con lei, il tipo
    // sopra, il nome e subito sotto ascoltatori o iscritti.
    val sideAvatar = style == HeroStyle.PHOTO && !nameImage.isNullOrBlank()
    val name: @Composable () -> Unit = if (sideAvatar) ({
        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(model = nameImage, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(88.dp).clip(CircleShape))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                if (over.isNotBlank()) Text(
                    over.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (verified) {
                        Spacer(Modifier.width(8.dp))
                        VerifiedMark(18.dp)
                    }
                }
                if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }) else ({
        if (over.isNotBlank() && !cover) Text(
            over.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!nameImage.isNullOrBlank()) {
                AsyncImage(model = nameImage, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(44.dp).clip(CircleShape))
                Spacer(Modifier.width(12.dp))
            }
            Text(
                title,
                style = when (style) {
                    HeroStyle.PHOTO -> MaterialTheme.typography.headlineLarge
                    HeroStyle.COVER -> MaterialTheme.typography.headlineMedium
                    HeroStyle.ROUND -> MaterialTheme.typography.headlineSmall
                },
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (verified) {
                Spacer(Modifier.width(8.dp))
                VerifiedMark(18.dp)
            }
        }
    })
    Box(modifier.fillMaxWidth()) {
        if (style == HeroStyle.PHOTO) {
            // La foto sfuma nella pagina (maschera alfa, non un colore pieno): sotto si vede lo sfondo vero, nessuno stacco.
            Box(
                Modifier.fillMaxWidth().height(photoHeight)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        // Piena fin sotto il nome, poi sfuma: il bordo cade fra il nome e gli iscritti/ascoltatori
                        // (Antonio 15 dic), che stanno già sulla pagina.
                        val h = size.height
                        val end = ((h - HERO_FADE_END.toPx()) / h).coerceIn(0.5f, 1f)
                        val start = ((h - HERO_FADE_START.toPx()) / h).coerceIn(0.3f, end)
                        drawRect(Brush.verticalGradient(0f to Color.Black, start to Color.Black, end to Color.Transparent), blendMode = BlendMode.DstIn)
                    },
            ) {
                // Allineata in alto: la foto parte dal suo bordo di sopra, non si taglia la testa (Antonio, casco dei Daft Punk).
                if (image.isNotBlank()) AsyncImage(
                    model = image,
                    contentDescription = null,
                    contentScale = if (banner) BannerScale else ContentScale.Crop,
                    alignment = if (banner) Alignment.Center else Alignment.TopCenter,
                    modifier = Modifier.matchParentSize(),
                )
            }
        } else {
            // Il colore della copertina dietro al blocco, che sfuma nello sfondo prima delle righe.
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf((tint ?: bg).copy(alpha = 0.55f), Color.Transparent))))
        }
        Column(Modifier.fillMaxWidth().statusBarsPadding()) {
            // Indietro a sinistra e ⋯ a destra sulla STESSA riga in alto (Antonio 15 dic): dentro ⋯ tutte le opzioni.
            val topRow = onBack != null || onMore != null
            // Dentro una [HeroPage] la riga la disegna la pagina, ferma in alto mentre si scorre (come nelle note,
            // Antonio 15 dic); qui resta solo il suo posto.
            val host = LocalHeroKeys.current
            if (host != null) SideEffect {
                host.back = onBack
                host.more = onMore
                host.photo = style == HeroStyle.PHOTO
            }
            val top: @Composable () -> Unit = {
                if (host != null) Spacer(Modifier.fillMaxWidth().height(HERO_TOP_ROW))
                else HeroKeysRow(onBack, onMore, photo = style == HeroStyle.PHOTO)
            }
            // Prima la riga dei tasti, poi un piccolo spazio e la pagina: niente sotto le bolle di ← e ⋯ (Antonio 15 dic,
            // la copertina ci finiva sotto). Solo la foto/il banner (PHOTO) resta dietro, come sfondo.
            if (topRow) top()
            if (topRow && style != HeroStyle.PHOTO) Spacer(Modifier.height(16.dp))
            when (style) {
                HeroStyle.PHOTO -> {
                    // Il nome in fondo alla foto, sul bordo che sfuma.
                    val status = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                    val room = (photoHeight - status - (if (topRow) HERO_TOP_ROW else 0.dp)).coerceAtLeast(0.dp)
                    Box(Modifier.fillMaxWidth().heightIn(min = room), contentAlignment = Alignment.BottomStart) {
                        // In fondo alla foto senza margine: il nome sul bordo che sfuma, il numero subito sotto
                        // (Antonio 15 dic); l'altezza del blocco non cambia, la pagina sotto non si sposta.
                        Column(Modifier.padding(start = 16.dp, end = 16.dp)) {
                            name()
                            // Subito sotto il nome, dentro la foto: ascoltatori o iscritti, come Spotify (Antonio 15 dic).
                            if (detail.isNotBlank() && !sideAvatar) Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!lineImage.isNullOrBlank()) {
                                    BadgedAvatar(lineImage, lineBadge)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                HeroStyle.ROUND -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (picture != null) picture() else Cover(image, CircleShape, MediaPage.HERO_ROUND, mark)
                }
                HeroStyle.COVER -> Box(Modifier.fillMaxWidth()) {
                    Box(Modifier.align(Alignment.TopCenter).shadow(18.dp, MaterialTheme.shapes.large)) {
                        if (picture != null) picture() else Cover(image, MaterialTheme.shapes.large, MediaPage.HERO_COVER, mark)
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = if (style == HeroStyle.PHOTO) 0.dp else 18.dp),
                horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            ) {
                if (style != HeroStyle.PHOTO) name()
                // Come Spotify: sotto il nome chi è (con la sua fotina tonda, si tocca), poi una riga piccola grigia
                // col tipo e i dettagli («Album · 12 mar 2001», «Playlist · 24 video»).
                if (line.isNotBlank()) Row(
                    Modifier.padding(top = 8.dp).clip(MaterialTheme.shapes.small)
                        .then(if (onLine != null) Modifier.clickable { haptic(Haptic.TICK); onLine() } else Modifier),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!lineImage.isNullOrBlank()) {
                        BadgedAvatar(lineImage, lineBadge)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        line,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val meta = if (style == HeroStyle.PHOTO) "" else heroMeta(if (cover) over else "", detail)
                if (meta.isNotBlank()) Text(
                    meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = if (line.isNotBlank()) 8.dp else 4.dp),
                )
                if (description.isNotBlank()) Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = descriptionLines,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                    modifier = Modifier.padding(top = 6.dp).then(if (onDescription != null) Modifier.clickable { onDescription() } else Modifier),
                )
            }
            // Sotto il nome solo ▶ (radio, podcast) o i tasti di un momento (Fine del riordino): niente spazio vuoto.
            if (onPlay != null || showButtons) Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 4.dp).heightIn(min = 56.dp),
                horizontalArrangement = if (centered && onPlay == null) Arrangement.Center else Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (centered && onPlay == null) {
                    buttons()
                } else {
                    // ▶ a sinistra, i tasti di un momento a destra; ⋯ sta accanto al nome.
                    if (onPlay != null) {
                        Spacer(Modifier.width(12.dp))
                        FilledIconButton(onClick = { haptic(Haptic.CONFIRM); onPlay() }, modifier = Modifier.size(56.dp).bouncyPress()) {
                            Icon(
                                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pausa" else "Riproduci",
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    buttons()
                }
            }
            if (onPlay == null && !showButtons) Spacer(Modifier.height(12.dp))
            extra()
        }
    }
}

/**
 * Il colore di una copertina, per tingere il blocco in cima (Spotify fa lo stesso). Si legge da un'immagine piccola
 * in un secondo momento: finché non c'è, il blocco ha il colore dello sfondo.
 */
@Composable
internal fun rememberCoverTint(url: String): Color? {
    val context = androidx.compose.ui.platform.LocalContext.current
    val tint by androidx.compose.runtime.produceState<Color?>(null, url) {
        if (url.isBlank()) return@produceState
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val request = coil3.request.ImageRequest.Builder(context).data(url).allowHardware(false).build()
                val result = coil3.SingletonImageLoader.get(context).execute(request) as? coil3.request.SuccessResult ?: return@runCatching null
                val small = android.graphics.Bitmap.createScaledBitmap(result.image.toBitmap(), 16, 16, true)
                val pixels = IntArray(16 * 16).also { small.getPixels(it, 0, 16, 0, 0, 16, 16) }
                Color(CoverTint.of(pixels))
            }.getOrNull()
        }
    }
    return tint
}

/** Il colore che rappresenta una copertina: la media dei pixel pesata sui più vivi, scurita per stare sotto al testo chiaro. */
internal object CoverTint {
    fun of(pixels: IntArray): Int {
        if (pixels.isEmpty()) return 0xFF000000.toInt()
        var r = 0.0; var g = 0.0; var b = 0.0; var w = 0.0
        for (p in pixels) {
            val pr = (p shr 16 and 0xFF) / 255.0; val pg = (p shr 8 and 0xFF) / 255.0; val pb = (p and 0xFF) / 255.0
            val max = maxOf(pr, pg, pb); val min = minOf(pr, pg, pb)
            val weight = 0.15 + (max - min) // i pixel grigi contano poco: il colore lo fanno quelli vivi
            r += pr * weight; g += pg * weight; b += pb * weight; w += weight
        }
        r /= w; g /= w; b /= w
        // Mai più chiaro del 55%: sotto c'è il testo chiaro del tema scuro.
        val max = maxOf(r, g, b)
        if (max > 0.55) { val k = 0.55 / max; r *= k; g *= k; b *= k }
        fun c(v: Double) = (v * 255).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (c(r) shl 16) or (c(g) shl 8) or c(b)
    }
}

/**
 * Un gruppo di righe in un elenco lungo, sullo sfondo come le pagine di News e del Calendario: il titolo in maiuscolo
 * ([CardTitle], con › se [onOpen] apre la pagina intera) e una voce per riga. Dopo lascia lo spazio [MediaPage.GAP].
 */
internal fun <T> LazyListScope.mediaGroup(
    key: String,
    title: String,
    items: List<T>,
    itemKey: (T) -> Any,
    onOpen: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
    footer: (@Composable () -> Unit)? = null,
    row: @Composable (index: Int, item: T) -> Unit,
) {
    // Senza titolo (i brani di un album, subito sotto il blocco in cima) si parte dalle righe.
    if (title.isNotBlank()) item(key = "$key-h") {
        val haptic = rememberHaptic()
        Box(
            Modifier.fillMaxWidth().padding(top = 8.dp)
                .then(if (onOpen != null) Modifier.clickable { haptic(Haptic.TICK); onOpen() } else Modifier),
        ) { CardTitle(title, opens = onOpen != null, trailing = trailing) }
    }
    items.forEachIndexed { i, entry ->
        item(key = "$key-" + itemKey(entry)) { row(i, entry) }
    }
    if (footer != null) item(key = "$key-f") { footer() }
    item(key = "$key-gap") { Spacer(Modifier.height(MediaPage.GAP)) }
}

/** Un gruppo che non è fatto di righe (file che scorrono di lato): solo il titolo, poi il contenuto. */
internal fun LazyListScope.mediaShelf(key: String, title: String, onOpen: (() -> Unit)? = null, trailing: @Composable RowScope.() -> Unit = {}, content: @Composable () -> Unit) {
    item(key = key) {
        val haptic = rememberHaptic()
        Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = MediaPage.GAP)) {
            Box(Modifier.fillMaxWidth().then(if (onOpen != null) Modifier.clickable { haptic(Haptic.TICK); onOpen() } else Modifier)) {
                CardTitle(title, opens = onOpen != null, trailing = trailing)
            }
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

/**
 * Il nome di un giorno sulla linea del tempo, come nel Calendario: "Oggi ———— ●" (il puntino di oggi ha il colore
 * di "adesso"). Tenendolo premuto, [onLongClick] (la Cronologia lo usa per svuotarsi).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun DayLineHeader(label: String, now: Boolean, onLongClick: (() -> Unit)? = null) {
    val haptic = rememberHaptic()
    Row(
        Modifier.fillMaxWidth()
            .then(if (onLongClick != null) Modifier.combinedClickable(onClick = {}, onLongClick = { haptic(Haptic.CONFIRM); onLongClick() }) else Modifier)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (now) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface))
    }
}

/**
 * La riga Canvas dei brani e dei video (regola 1 del 1.402): a sinistra il numero o la copertina, in mezzo nome e una
 * riga, a destra la durata. Quella che suona adesso ([now]) ha il colore "adesso" e l'onda al posto del numero.
 */
@Composable
internal fun MediaRow(
    title: String,
    line: String,
    click: Modifier,
    number: Int? = null,
    image: String? = null,
    round: Boolean = false,
    wide: Boolean = false,
    mark: MediaMark? = null,
    trailing: String? = null,
    now: Boolean = false,
    /** La posizione in classifica davanti alla copertina, come i Popolari di Spotify (1, 2, 3…). */
    rank: Int? = null,
) {
    val accent = MaterialTheme.colorScheme.primary
    // Misure della riga Canvas (revisione congrua 8): stessi margini, stessa colonna a sinistra, stesse altezze.
    // I Popolari (con [rank]) hanno tutti la stessa altezza, brani e video (Antonio 15 dic).
    val size = if (rank != null) RowSize.NORMAL else if (wide) RowSize.LARGE else if (number != null) RowSize.COMPACT else RowSize.NORMAL
    Row(
        Modifier.entrance().fillMaxWidth().heightIn(min = size.min).bouncyPress(0.98f).clip(MaterialTheme.shapes.medium).then(click)
            .padding(horizontal = RowSpec.H_PAD, vertical = size.vertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (rank != null) {
            Box(Modifier.width(RANK_WIDTH), contentAlignment = Alignment.CenterStart) {
                if (now) Icon(Icons.Outlined.GraphicEq, contentDescription = "Suona adesso", tint = accent, modifier = Modifier.size(16.dp))
                else Text("$rank", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        when {
            number != null -> Box(Modifier.width(RowSpec.LEAD), contentAlignment = Alignment.Center) {
                if (now) Icon(Icons.Outlined.GraphicEq, contentDescription = "Suona adesso", tint = accent, modifier = Modifier.size(18.dp))
                else Text("$number", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            wide -> Box(
                Modifier.width(72.dp).height(41.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (!image.isNullOrBlank()) AsyncImage(model = image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                MediaMarkOverlay(mark, compact = true, inset = 3.dp)
            }
            image != null -> Cover(image, if (round) CircleShape else MaterialTheme.shapes.small, RowSpec.COVER, mark)
        }
        Spacer(Modifier.width(RowSpec.GAP))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (now) accent else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (now) FontWeight.SemiBold else null,
                maxLines = if (wide && rank == null) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (line.isNotBlank()) Text(
                line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!trailing.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * La riga di un brano o di un video dentro una raccolta (album, playlist, mix, playlist di YouTube): UNA sola riga per
 * tutte, come Spotify (Antonio 15 dic). Su due righe: il titolo e sotto chi è; un video lo dice («Video · canale»).
 * Niente durata a destra e niente ⋮: le opzioni stanno sul tieni premuto.
 */
@Composable
internal fun CollectionRow(
    title: String,
    by: String,
    click: Modifier,
    image: String? = null,
    video: Boolean = false,
    round: Boolean = false,
    mark: MediaMark? = null,
    now: Boolean = false,
) = MediaRow(
    title = title,
    line = collectionLine(by, video),
    click = click,
    image = image,
    wide = video,
    round = round,
    mark = mark,
    now = now,
    rank = null,
)

/** «Video · Daft Punk» per un video, l'artista per un brano. Pura, nei test. */
internal fun collectionLine(by: String, video: Boolean): String =
    if (video) listOf("Video", by).filter { it.isNotBlank() }.joinToString(" · ") else by

/** La colonna del numero in classifica (fino a 10). */
private val RANK_WIDTH = 28.dp

/**
 * "Mostra altro" / "Mostra meno" sotto una lista corta, al centro, come sotto i Popolari di Spotify (Antonio 15 dic).
 */
@Composable
internal fun ShowMoreButton(open: Boolean, onToggle: () -> Unit) {
    val haptic = rememberHaptic()
    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
        androidx.compose.material3.OutlinedButton(
            onClick = { haptic(Haptic.TICK); onToggle() },
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.bouncyPress(0.96f),
        ) {
            Text(if (open) "Mostra meno" else "Mostra altro", color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** La chiave di quello che suona adesso (per Spotify l'uri del brano): la riga uguale si colora. */
@Composable
internal fun rememberPlayingKey(): String? {
    val now by CanvasPlayer.now.collectAsState()
    return now?.item?.key
}

/**
 * La cronologia per giorno (1.563, come il Calendario): una card per giorno, dal più recente; il nome del giorno è
 * "Oggi", "Ieri", poi "Mar 18 nov" (con l'anno se non è quest'anno). Funzione pura, provata nei test.
 */
internal object HistoryDays {
    private val days = listOf("Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom")
    private val months = listOf("gen", "feb", "mar", "apr", "mag", "giu", "lug", "ago", "set", "ott", "nov", "dic")

    fun label(day: java.time.LocalDate, today: java.time.LocalDate): String = when (day) {
        today -> "Oggi"
        today.minusDays(1) -> "Ieri"
        else -> days[day.dayOfWeek.value - 1] + " ${day.dayOfMonth} " + months[day.monthValue - 1] +
            if (day.year != today.year) " ${day.year}" else ""
    }

    fun <T> group(items: List<T>, at: (T) -> Long, zone: java.time.ZoneId, today: java.time.LocalDate): List<Pair<String, List<T>>> =
        items.sortedByDescending(at)
            .groupBy { java.time.Instant.ofEpochMilli(at(it)).atZone(zone).toLocalDate() }
            .map { (day, list) -> label(day, today) to list }
}
