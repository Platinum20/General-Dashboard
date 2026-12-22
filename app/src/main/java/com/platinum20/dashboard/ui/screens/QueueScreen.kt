package com.platinum20.dashboard.ui.screens

import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.AllInclusive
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.media.CanvasPlayer
import com.platinum20.dashboard.media.QueueEntry
import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.ResumeKind

/** Come si mostra una voce della coda (1.455). Pura per i test. */
internal object QueueLook {
    /** Video e YouTube hanno la miniatura larga (16:9), il resto la copertina quadrata. */
    fun wide(kind: ResumeKind): Boolean = kind == ResumeKind.VIDEO || kind == ResumeKind.YOUTUBE

    /** La riga sotto il titolo: autore, poi durata (se c'è); la fonte solo se manca l'autore. */
    fun line(subtitle: String, source: String, durationMs: Long): String {
        val who = subtitle.ifBlank { source }
        val length = if (durationMs > 0) duration(durationMs) else ""
        return listOf(who, length).filter { it.isNotBlank() }.joinToString(" · ")
    }

    /** "3:07", "1:02:45". */
    fun duration(ms: Long): String {
        val s = ms / 1000
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
    }

    /** Il numero accanto al titolo "Coda", con quanto dura tutto (idea 75): "5 dopo · 1 h 12 min". */
    /** Sotto quella che suona, se non c'è altro: con ∞ acceso arriva altro da solo, se no come accenderlo. */
    fun nothingNext(continues: Boolean): String =
        if (continues) "Dopo questo la coda si riempie da sola."
        else "Dopo questo non c'è altro. Tocca ∞ in alto per continuare da solo."

    fun count(upcoming: Int, totalMs: Long = 0): String? = when (upcoming) {
        0 -> null
        else -> listOfNotNull(
            if (upcoming == 1) "1 dopo" else "$upcoming dopo",
            MediaMarks.minutes(totalMs),
        ).joinToString(" · ")
    }
}

private fun ResumeItem.queueIcon(): ImageVector = when (kind) {
    ResumeKind.VIDEO -> Icons.Outlined.PlayCircle
    ResumeKind.YOUTUBE -> Icons.Outlined.OndemandVideo
    ResumeKind.MUSIC -> Icons.Outlined.MusicNote
    ResumeKind.SPOTIFY -> Icons.Outlined.GraphicEq
    ResumeKind.RADIO -> Icons.Outlined.Radio
    ResumeKind.PODCAST -> Icons.Outlined.Mic
    ResumeKind.READING -> Icons.Outlined.Headphones
}

private fun ResumeItem.sourceLabel(): String = when (kind) {
    ResumeKind.VIDEO -> "Video"
    ResumeKind.YOUTUBE -> "YouTube"
    ResumeKind.MUSIC -> "Musica"
    ResumeKind.SPOTIFY -> "Spotify"
    ResumeKind.RADIO -> "Radio"
    ResumeKind.PODCAST -> "Podcast"
    ResumeKind.READING -> "Lettura"
}

private fun ResumeItem.queueLine(): String = QueueLook.line(subtitle, sourceLabel(), durationMs)

/** Il simbolo delle voci messe in coda a mano: un tondino blu con la mano, bordato col colore dello sfondo. */
@Composable
private fun ManualMark(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(18.dp)
            .background(MaterialTheme.colorScheme.background, CircleShape)
            .padding(1.5.dp)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.PanTool, contentDescription = "Messa da te", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(10.dp))
    }
}

/** Miniatura della voce: larga per i video, quadrata per il resto; l'icona se non c'è immagine. */
@Composable
private fun QueueCover(item: ResumeItem, width: Dp, modifier: Modifier = Modifier) {
    val wide = QueueLook.wide(item.kind)
    Box(
        modifier
            .width(width)
            .aspectRatio(if (wide) 16f / 9f else 1f)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Icon(item.queueIcon(), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        // Una lettura senza immagine ha la sua copertina (nota, notizia, il punto del giorno).
        if (item.kind == ResumeKind.READING && item.image.isBlank()) SpeechCover(Modifier.fillMaxSize(), item.title, item.subtitle)
        if (item.image.isNotBlank()) {
            AsyncImage(model = item.image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        MediaMarkOverlay(MediaMarks.of(item.kind, item.durationMs), compact = width < 80.dp)
    }
}

/**
 * La voce che suona, in alto (l'unico blocco colorato del pannello). [stacked]: copertina grande sopra il titolo,
 * per la colonna sinistra della coda in orizzontale; se no copertina a sinistra e titolo accanto.
 */
@Composable
private fun NowPlayingHero(entry: QueueEntry, stacked: Boolean, modifier: Modifier = Modifier) {
    val item = entry.item
    val colors = MaterialTheme.colorScheme
    val texts: @Composable () -> Unit = {
        Text(
            "IN RIPRODUZIONE",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onPrimaryContainer.copy(alpha = 0.7f),
        )
        Text(
            item.title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onPrimaryContainer,
            maxLines = if (stacked) 3 else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            item.queueLine(),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onPrimaryContainer.copy(alpha = 0.75f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    val box = modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.extraLarge)
        .background(colors.primaryContainer)
        .padding(12.dp)
    if (stacked) {
        Column(box) {
            val wide = QueueLook.wide(item.kind)
            QueueCover(
                item,
                width = Dp.Unspecified,
                modifier = Modifier.fillMaxWidth(if (wide) 1f else 0.72f).align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.size(12.dp))
            texts()
        }
    } else {
        Row(box, verticalAlignment = Alignment.CenterVertically) {
            QueueCover(item, width = if (QueueLook.wide(item.kind)) 128.dp else 80.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { texts() }
        }
    }
}

@Composable
private fun EmptyQueue(modifier: Modifier) {
    Column(
        modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        IconTile(Icons.Outlined.QueueMusic, TileAccent.NEUTRAL, size = 64.dp, iconSize = 32.dp)
        Spacer(Modifier.size(12.dp))
        Text("La coda è vuota", style = MaterialTheme.typography.titleMedium)
        Text(
            "Tieni premuto un video, una canzone, una radio o un episodio e scegli \"Aggiungi alla coda\".",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Le voci dopo quella che suona: righe libere sul fondo (niente card né separatori, 1.455), trascinabili dalla maniglia.
 * [now]: la voce che suona come prima riga della lista (in verticale), null se sta in un'altra colonna.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun UpcomingList(now: QueueEntry?, upcoming: List<QueueEntry>, modifier: Modifier, contentPadding: PaddingValues) {
    val listState = rememberLazyListState()
    val view = LocalView.current
    val upcomingIds = upcoming.map { it.id }.toSet()
    val reorder = rememberReorderState(listState, canMove = { it in upcomingIds }) { from, to ->
        view.haptic(Haptic.TICK)
        CanvasPlayer.moveTo(from as Long, to as Long)
    }
    LazyColumn(modifier, state = listState, contentPadding = contentPadding) {
        if (now != null) {
            item(key = now.id) { NowPlayingHero(now, stacked = false, modifier = Modifier.animateItem().padding(bottom = 8.dp)) }
        }
        val firstAuto = upcoming.firstOrNull { it.auto }?.id
        if (upcoming.isNotEmpty() && !upcoming.first().auto) {
            // Tenendo premuto "Dopo" si svuota anche da qui; il tasto è in fondo alla lista.
            item(key = "h-next") {
                SectionHeader(
                    "Dopo",
                    Modifier.padding(top = 8.dp, start = 8.dp).combinedClickable(onClick = {}, onLongClick = {
                        view.haptic(Haptic.LONG_PRESS)
                        ActionBubble.show(
                            BubbleHead("Coda", if (upcoming.size == 1) "1 voce dopo questa" else "${upcoming.size} voci dopo questa"),
                            Slot.clear(confirm = "Tocca ancora: la coda si svuota") { CanvasPlayer.clearUpcoming() },
                        )
                    }),
                )
            }
        }
        if (upcoming.isNotEmpty()) {
            items(upcoming, key = { it.id }) { entry ->
                // Le voci messe da Canvas con ∞ stanno in fondo, sotto la loro scritta.
                if (entry.id == firstAuto) {
                    SectionHeader("Poi, da solo", Modifier.padding(top = 8.dp, start = 8.dp))
                }
                SwipeQueueRow(
                    entry,
                    modifier = (if (reorder.isDragging(entry.id)) Modifier else Modifier.animateItem()).reorderItem(reorder, entry.id),
                    handle = Modifier.reorderHandle(reorder, entry.id) { view.haptic(Haptic.GRAB) },
                )
            }
            // In fondo a ogni coda (pannello, foglio del player, di lato nel video): un tasto per svuotarla (Antonio 2026-12-22).
            item(key = "clear-all") { ClearQueueButton(Modifier.animateItem()) }
        }
    }
}

/** Svuota tutto quello che viene dopo; quella che suona resta. Subito l'"Annulla", come per una voce tolta. */
@Composable
private fun ClearQueueButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val view = LocalView.current
    Box(modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), contentAlignment = Alignment.Center) {
        CanvasButton(
            "Svuota la coda",
            onClick = {
                view.haptic(Haptic.TICK)
                val removed = CanvasPlayer.clearUpcoming()
                CaptureFeedback.tell(context, "Coda svuotata", Icons.Outlined.ClearAll, "Annulla") {
                    CanvasPlayer.restoreUpcoming(removed)
                }
            },
            icon = Icons.Outlined.ClearAll,
            level = ButtonLevel.DANGER,
        )
    }
}

/** Solo quella che suona: in alto la voce, sotto, al centro dello spazio che resta, che non c'è altro (Antonio 2026-12-15). */
@Composable
private fun NowAndNothing(now: QueueEntry, modifier: Modifier, contentPadding: PaddingValues) {
    Column(modifier.padding(contentPadding)) {
        NowPlayingHero(now, stacked = false, modifier = Modifier.padding(bottom = 8.dp))
        NothingNext(Modifier.fillMaxWidth().weight(1f))
    }
}

@Composable
private fun NothingNext(modifier: Modifier = Modifier) {
    val repeat by CanvasPlayer.repeat.collectAsState()
    Box(modifier.padding(horizontal = 24.dp, vertical = 16.dp), contentAlignment = Alignment.Center) {
        Text(
            QueueLook.nothingNext(repeat == com.platinum20.dashboard.media.Repeat.CONTINUE),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * La coda come pannello sopra il player (video o audio) e sopra Media, invece di un'altra pagina.
 * In verticale sale dal basso: in alto la voce che suona, sotto quelle dopo. In orizzontale entra da destra
 * a tutta altezza e, se c'è posto, si divide in due colonne: a sinistra cosa suona con la copertina grande,
 * a destra cosa viene dopo. Il video dietro resta a schermo intero.
 */
/** La coda aperta: disegnata fuori dal NavHost (MainActivity) perché il vetro sfochi davvero il video sotto. */
internal object QueueOpen {
    var open by mutableStateOf(false)
    /** Il player della musica è a schermo: la coda spunta dal bordo come un foglio solo ([QueueDrawerSheet]). */
    var peek by mutableStateOf(false)
    /** Video a tutto schermo con i tasti a vista: la coda sta a destra e se ne va con loro ([QueueSidePanel]). */
    var side by mutableStateOf(false)
    /** La coda di lato tirata fuori dalla linguetta: resta finché non la si chiude (linguetta, tocco sul video, Indietro). */
    var sideOpen by mutableStateOf(false)
    /** Cresce a ogni tocco sulla coda di lato: i tasti del video restano finché la si usa. */
    var poke by androidx.compose.runtime.mutableIntStateOf(0)
}

/**
 * Il livello della coda in MainActivity, sopra pagine, barra e mini player (vetro, 1.518). Sul player della musica
 * ([drawer], solo in verticale) è il foglio che spunta in fondo; altrove (video, Media) il pannello che sale.
 */
@Composable
internal fun QueueLayer(drawer: Boolean = false) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val portrait = !QueueSheet.sideways(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        androidx.compose.animation.AnimatedVisibility(
            visible = drawer && portrait,
            enter = androidx.compose.animation.slideInVertically(Motion.settle()) { it / 6 } + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.slideOutVertically(Motion.settle()) { it / 6 } + androidx.compose.animation.fadeOut(),
        ) {
            QueueDrawerSheet(open = QueueOpen.open, onOpen = { QueueOpen.open = true }, onClose = { QueueOpen.open = false })
        }
        if (!(drawer && portrait)) QueuePopup(open = QueueOpen.open, onClose = { QueueOpen.open = false })
        QueueSidePanel(visible = QueueOpen.side && !portrait && !QueueOpen.open)
        if (portrait && QueueOpen.sideOpen) androidx.compose.runtime.SideEffect { QueueOpen.sideOpen = false }
    }
}

/** La lista della coda (o "vuota"), la stessa nel pannello e nel foglio del player. */
@Composable
internal fun QueueList(now: QueueEntry?, upcoming: List<QueueEntry>, modifier: Modifier, contentPadding: PaddingValues) {
    when {
        now == null && upcoming.isEmpty() -> EmptyQueue(modifier)
        now != null && upcoming.isEmpty() -> NowAndNothing(now, modifier, contentPadding)
        else -> UpcomingList(now, upcoming, modifier, contentPadding)
    }
}

@Composable
internal fun QueuePopup(open: Boolean, onClose: () -> Unit, bottomExtra: Dp = 0.dp) {
    val queue by CanvasPlayer.queue.collectAsState()
    val now = queue.now
    val upcoming = queue.upcoming
    PlayerSheet(
        open = open,
        onClose = onClose,
        title = "Coda",
        // La radio non finisce: conta solo chi ha una durata.
        subtitle = QueueLook.count(upcoming.size, upcoming.sumOf { it.item.durationMs.coerceAtLeast(0) }),
        fixedHeight = 0.78f,
        sideShare = 0.62f,
        sideMax = 680.dp,
        // In orizzontale larga quanto le impostazioni del video (VideoSettingsLayer).
        sideWidth = VideoSettings.SIDE_WIDTH,
        action = { ContinueKey() },
    ) { sideways, width ->
        val listPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp + bottomExtra)
        when {
            now == null && upcoming.isEmpty() -> EmptyQueue(Modifier.fillMaxWidth().weight(1f))
            sideways && now != null && QueueSheet.twoColumns(width.value) -> Row(Modifier.fillMaxWidth().weight(1f)) {
                Column(
                    Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, top = 4.dp, bottom = 16.dp),
                ) {
                    NowPlayingHero(now, stacked = true)
                }
                Box(Modifier.weight(0.58f).fillMaxHeight()) {
                    if (upcoming.isEmpty()) {
                        NothingNext(Modifier.fillMaxSize())
                    } else {
                        UpcomingList(null, upcoming, Modifier.fillMaxSize(), listPadding)
                    }
                }
            }
            else -> QueueList(now, upcoming, Modifier.fillMaxWidth().weight(1f), listPadding)
        }
    }
}

/** Una voce che viene dopo: un tocco la fa partire, portata di lato esce dalla coda (con "Annulla"). */
@Composable
private fun SwipeQueueRow(entry: QueueEntry, modifier: Modifier = Modifier, handle: Modifier? = null) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val inApp = LocalInAppNav.current
    val swipe = rememberSwipeAwayState()
    fun removeWithUndo() {
        val index = CanvasPlayer.queue.value.entries.indexOfFirst { it.id == entry.id }
        CanvasPlayer.remove(entry.id)
        CaptureFeedback.tell(context, "Tolto dalla coda", Icons.Outlined.RemoveCircleOutline, "Annulla") {
            CanvasPlayer.restore(entry, index)
        }
    }
    Box(modifier) {
        SwipeAwayMark(swipe)
        QueueRow(
            entry,
            modifier = Modifier.swipeAway(swipe) { removeWithUndo() },
            handle = handle,
            onTap = { CanvasPlayer.jump(entry.id) },
            // Tenendo premuta una voce: quello che fanno tocco, maniglia e gesto di lato, in un fumetto (2026-11-13).
            onLongClick = {
                haptic(Haptic.LONG_PRESS)
                val upcoming = CanvasPlayer.queue.value.upcoming
                val first = upcoming.firstOrNull()
                val last = upcoming.lastOrNull()
                ActionBubble.show(BubbleHead(mediaKindLabel(entry.item), entry.item.title), *listOfNotNull(
                    listOfNotNull(
                        first?.takeIf { it.id != entry.id }?.let { top -> BubbleChip("Subito dopo", icon = Icons.Outlined.VerticalAlignTop) { CanvasPlayer.moveTo(entry.id, top.id) } },
                        last?.takeIf { it.id != entry.id }?.let { end -> BubbleChip("In fondo", icon = Icons.Outlined.VerticalAlignBottom) { CanvasPlayer.moveTo(entry.id, end.id) } },
                    ).takeIf { it.isNotEmpty() }?.let { choice("Sposta", *it.toTypedArray()) },
                    goToCreatorAction(context, entry.item, inApp?.openRoute),
                    Slot.play { CanvasPlayer.jump(entry.id) },
                    Slot.remove { removeWithUndo() },
                ).toTypedArray())
            },
        )
    }
}

/**
 * Riga Canvas della coda: a sinistra la miniatura (sempre larga uguale, così i titoli sono in colonna),
 * al centro titolo e una riga (autore · durata), a destra la maniglia per spostarla.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun QueueRow(
    entry: QueueEntry,
    modifier: Modifier = Modifier,
    /** La maniglia per trascinare la riga (nella coda intera). */
    handle: Modifier? = null,
    onTap: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val item = entry.item
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            // Niente fondo: la coda è di vetro e sotto si deve vedere.
            .combinedClickable(onClick = onTap, onLongClick = onLongClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(80.dp), contentAlignment = Alignment.Center) {
            Box {
                QueueCover(item, width = if (QueueLook.wide(item.kind)) 80.dp else 48.dp)
                // Messa a mano (Subito dopo, In fondo): una manina blu sull'angolo della copertina (Antonio 15 dic);
                // quelle arrivate da sole (il resto della lista, i proposti) non hanno niente.
                if (entry.manual) ManualMark(Modifier.align(Alignment.TopStart).offset(x = (-4).dp, y = (-4).dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                item.queueLine(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (handle != null) {
            Icon(
                Icons.Outlined.DragHandle,
                contentDescription = "Trascina per spostare",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = handle.padding(start = 4.dp).padding(8.dp).size(24.dp),
            )
        }
    }
}

/**
 * ∞ "Continua da solo", in alto a destra nella coda (Antonio 2026-12-16): acceso = pieno, finita la coda arrivano brani
 * simili o video proposti, sotto "Poi, da solo". È lo stesso stato del quarto passo di Ripeti nel player.
 */
@Composable
internal fun ContinueKey(modifier: Modifier = Modifier) {
    val repeat by CanvasPlayer.repeat.collectAsState()
    val on = repeat == com.platinum20.dashboard.media.Repeat.CONTINUE
    val context = LocalContext.current
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (on) colors.primary else colors.onSurface.copy(alpha = 0.08f))
            .clickable(onClickLabel = if (on) "Spegni Continua da solo" else "Continua da solo") {
                view.haptic(Haptic.TICK)
                CanvasPlayer.setContinue(!on)
                CaptureFeedback.tell(context, if (on) "Continua da solo spento" else "Continua da solo: finita la coda, la riempie da solo", Icons.Outlined.AllInclusive)
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Outlined.AllInclusive,
            contentDescription = if (on) "Continua da solo acceso" else "Continua da solo spento",
            tint = if (on) colors.onPrimary else colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
