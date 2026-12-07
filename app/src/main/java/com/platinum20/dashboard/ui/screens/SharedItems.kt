package com.platinum20.dashboard.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Il passaggio con elementi condivisi fra le pagine: il titolo di una riga del calendario vola dove sta
 * nella sua scheda, la card Calendario si allarga fino a diventare la pagina intera. Fuori dalla
 * navigazione (anteprime, test) questi due valori sono null e non succede niente.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/** L'animazione della pagina in cui si trova chi chiede l'elemento condiviso. */
val LocalRouteScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Le chiavi che legano una riga alla sua scheda: le stesse delle righe del calendario ([DueRow.key]). */
object SharedKeys {
    const val CALENDAR = "calendar"
    /** Le card della Home che si allargano nella loro pagina (1.357). */
    const val WEATHER = "weather"
    const val SIM = "sim"
    /** 2026-11-25: anche News, Da fare, Musica e Video crescono dalla loro card. */
    const val NEWS = "news-card"
    const val LATER = "later-card"
    const val MUSIC = "music-card"
    const val VIDEO = "video-card"
    /** 2026-12-07: la card Documenti cresce nella sua pagina. */
    const val DOCS = "docs-card"
    fun document(id: Long) = "document-$id"

    fun item(kind: ItemKind, id: Long): String? = when (kind) {
        ItemKind.TASK -> "task-$id"
        ItemKind.PARCEL -> "parcel-$id"
        ItemKind.HABIT -> null
    }
}

/**
 * Il titolo di una riga vola solo fra la riga e la sua scheda, mai fra due liste (card Calendario ↔ pagina):
 * lì la riga si staccava dalla card che si allarga e "saltava" per conto suo.
 * Ogni lista ha il suo [scope]; la scheda usa quello della lista da cui è stata aperta ([origin]).
 */
object SharedRows {
    const val PAGE = "page"
    const val HOME = "home"

    /** L'ultima lista da cui si è aperta una riga: la scheda lo legge una volta, all'apertura. */
    var origin: String = PAGE

    /** La chiave condivisa di una riga nella lista [scope]; null per le righe senza scheda (eventi, note). */
    fun key(scope: String, rowKey: String): String? = rowKey.takeIf { it.isSharedRow() }?.let { "$scope/$it" }

    /**
     * Il titolo di una nota fra la sua riga in Da fare e l'editor (2026-11-24, proposta 5). Le note hanno la loro chiave:
     * nel Calendario restano senza volo (lì la riga sta in una lista che si allarga).
     */
    fun note(scope: String, id: Long): String = "$scope/note-$id"
}

/**
 * Questo elemento è lo stesso in due pagine (stessa [key]): passando dall'una all'altra si sposta e
 * cambia misura invece di sparire e ricomparire. [rounded] = gli angoli durante il volo (le card).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedItem(key: String?, rounded: Boolean = false): Modifier {
    val shared = LocalSharedScope.current
    val route = LocalRouteScope.current
    // 2026-12-07 Antonio: niente più titoli che volano dalla riga alla scheda (Appunti, News, Agenda…):
    // si muovono solo le card della Home che si allargano nella loro pagina.
    if (!rounded || key == null || shared == null || route == null) return this
    return with(shared) {
        val state = rememberSharedContentState("shared:$key")
        val resize = SharedTransitionScope.ResizeMode.ScaleToBounds()
        this@sharedItem.sharedBounds(state, route, resizeMode = resize, clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.CARD)))
    }
}
