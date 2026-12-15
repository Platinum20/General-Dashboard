package com.platinum20.dashboard.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.platinum20.dashboard.media.Playback

/**
 * Dove sta il mini player e quanto spazio prende (riscritto con la superficie unica, 1.771): l'angolo, la
 * linguetta, lo spazio da lasciare in fondo alle pagine. Il video lo disegna [VideoStage]; qui la geometria
 * pura (provata nei test) e il poco stato condiviso con le pagine.
 */
object MiniDock {
    /** Lo spazio del mini player sullo schermo (coordinate della finestra), misurato anche quando è nascosto. */
    var frame: Rect? = null

    /** Le pagine del player: lì il mini player non c'è (il video sta nella pagina). */
    fun isPlayerRoute(route: String?): Boolean =
        route == com.platinum20.dashboard.Routes.PLAYER || route?.startsWith("media/watch") == true

    /** La pagina di un video di YouTube: il video vi sta in alto ([VideoSlot]). */
    fun isWatchRoute(route: String?): Boolean = route?.startsWith("media/watch") == true

    /** Altezza della barra del mini player, appena la si è vista; prima una stima. */
    var barHeight: Float = 0f

    /** In alto o in basso: resta dove l'hai lasciato anche dopo aver aperto il player grande. */
    var atTop by mutableStateOf(false)

    /** A destra o a sinistra (i quattro angoli del riquadro, 1.546): a destra all'inizio. */
    var atRight by mutableStateOf(true)

    /** Ritirato nella linguetta sul bordo ([MiniTuck]): allora non copre la pagina e non serve spazio in fondo. */
    var tucked by mutableStateOf(false)

    /** Da che lato sta la linguetta: a destra all'inizio, poi dove l'hai lanciato. */
    var tuckRight by mutableStateOf(true)

    /** La linguetta è appena stata riaperta: il riquadro esce da quel bordo (true = destra); lo legge una volta sola. */
    var reopening: Boolean? = null

    /** Dove sta la linguetta lungo il bordo: 0 = in alto, 1 = in basso (la si trascina su e giù, 1.521). */
    var tabFrac by androidx.compose.runtime.mutableFloatStateOf(1f)

    /** Il riquadro in dp ([MiniTuck.BOX_W] × [MiniTuck.BOX_H]): il video lo riempie tutto. */
    private const val BAR_GUESS = MiniTuck.BOX_H

    /**
     * Quanto spazio lasciare in fondo, in dp, a una pagina senza barra delle sezioni (editor delle note)
     * perché il mini player in basso non copra i suoi tasti: niente se non suona nulla o se sta in alto.
     */
    fun bottomRoom(playing: Boolean, atTop: Boolean, barHeight: Float, density: Float, tucked: Boolean = false): Float =
        if (!playing || atTop || tucked) 0f else (if (barHeight > 0f) barHeight / density else BAR_GUESS) + 6f

    /**
     * Le barre di tasti fisse in fondo alle pagine (editor delle note, pagine di dettaglio): quanto stanno
     * in alto dal fondo dello schermo, in px. I tasti restano fermi e il mini player si aggancia sopra di
     * loro (1.549, Antonio), non il contrario.
     */
    val floors = androidx.compose.runtime.mutableStateMapOf<Any, Float>()

    /** Il pavimento del mini player: la barra di tasti più alta tra quelle sullo schermo, 0 se non ce n'è. */
    fun floor(values: Collection<Float>): Float = values.maxOrNull()?.coerceAtLeast(0f) ?: 0f

    /** Quanto alzare il mini player sopra lo spazio che già lascia lo Scaffold (barra delle sezioni), in px. */
    fun lift(floor: Float, scaffoldBottom: Float): Float = (floor - scaffoldBottom).coerceAtLeast(0f)

    /** Dove sta il video nel mini player, in px: tutto il riquadro, nell'angolo dove sta davvero. */
    fun thumb(frame: Rect, atTop: Boolean, atRight: Boolean, density: Float): Rect {
        // Il riquadro ha la forma del video che suona (come lo disegna MiniPlayerLayer).
        val (wDp, hDp) = com.platinum20.dashboard.media.VideoShape.mini(
            com.platinum20.dashboard.media.CanvasPlayer.videoRatio.value, MiniTuck.BOX_W, MiniTuck.BOX_TALL,
        )
        val w = wDp * density
        val h = hDp * density
        val gap = MiniTuck.TOP_GAP * density
        val top = if (atTop) frame.top + minOf(gap, (frame.height - h).coerceAtLeast(0f)) else frame.bottom - h
        val left = if (atRight) frame.right - w else frame.left
        return Rect(left, top, left + w, top + h)
    }

    /**
     * Quanto lasciare libero in fondo a una barra fissa (es. "Controlla e aggiorna") perché il mini
     * player in basso non la copra: la barra stimata più il suo margine, in dp.
     */
    fun bottomReserveDp(playing: Boolean, atTop: Boolean, tucked: Boolean = false): Float = if (playing && !atTop && !tucked) BAR_GUESS + 6f else 0f

    /** La miniatura adesso, o null se il mini player non è mai stato misurato. */
    fun target(density: Float): Rect? = frame?.let { thumb(it, atTop, atRight, density) }

    /**
     * Il video mentre lo trascini giù: segue il dito in verticale e intanto si stringe verso la misura
     * (e il lato) della miniatura, tutto rimpicciolito a metà schermo di corsa.
     */
    fun dragged(start: Rect, target: Rect, dragged: Float, screenHeight: Float): Rect {
        val p = shrink(dragged, screenHeight)
        val width = start.width + (target.width - start.width) * p
        val height = start.height + (target.height - start.height) * p
        val left = start.left + (target.left - start.left) * p
        val top = start.top + dragged.coerceAtLeast(0f)
        return Rect(left, top, left + width, top + height)
    }

    /** Quanto è già rimpicciolito (0..1) dopo [dragged] px di trascinamento. */
    fun shrink(dragged: Float, screenHeight: Float): Float =
        (dragged / (screenHeight * 0.5f).coerceAtLeast(1f)).coerceIn(0f, 1f)

}

/**
 * Lo spazio in fondo per il mini player nelle pagine senza barra delle sezioni (Impostazioni, Meteo…):
 * senza, l'ultima riga resta sotto il mini player anche a fine lista.
 */
/**
 * Segna una barra di tasti fissa in fondo alla pagina: il mini player in basso si appoggia sopra di lei.
 * Va messa dopo i padding di sistema (barra di navigazione, tastiera) e prima del margine della barra.
 */
fun Modifier.miniPlayerFloor(): Modifier = composed {
    val key = remember { Any() }
    DisposableEffect(key) { onDispose { MiniDock.floors.remove(key) } }
    onGloballyPositioned { c ->
        val root = c.findRootCoordinates()
        MiniDock.floors[key] = (root.size.height - c.boundsInRoot().top).coerceAtLeast(0f)
    }
}

@Composable
fun miniPlayerRoom(): Dp {
    val playing by Playback.now.collectAsStateWithLifecycle()
    return MiniDock.bottomRoom(playing != null, MiniDock.atTop, MiniDock.barHeight, LocalDensity.current.density, MiniDock.tucked).dp
}
