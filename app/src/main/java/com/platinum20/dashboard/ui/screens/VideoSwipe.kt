package com.platinum20.dashboard.ui.screens

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Logica pura dei gesti sul video, separata per poterla provare: su/giù a schermo intero
 * regola il volume, in verticale uno swipe su apre lo schermo intero.
 */
object VideoSwipe {
    /** Un dito che percorre tutta l'altezza dello schermo porta il volume da zero al massimo. */
    fun volumeAfter(startLevel: Int, maxLevel: Int, draggedUpPx: Float, heightPx: Float): Int {
        if (maxLevel <= 0 || heightPx <= 0f) return startLevel.coerceAtLeast(0)
        val delta = (draggedUpPx / heightPx * maxLevel).roundToInt()
        return (startLevel + delta).coerceIn(0, maxLevel)
    }

    /** La tacca da scrivere in cima alla barra del volume: 0 = muto, [maxLevel] = al massimo. */
    fun volumeStep(volume: Float, maxLevel: Int): Int =
        if (maxLevel <= 0) 0 else (volume.coerceIn(0f, 1f) * maxLevel).roundToInt()

    /**
     * Il volume parte solo se il dito si posa lontano dai bordi alto e basso: lì il sistema ha i
     * suoi gesti (tendina delle notifiche, chiudere l'app) e non devono cambiare il volume.
     */
    fun volumeCanStart(downY: Float, heightPx: Float, topEdgePx: Float, bottomEdgePx: Float): Boolean =
        downY > topEdgePx && downY < heightPx - bottomEdgePx

    /**
     * Zona morta: il volume si muove solo dopo [deadZonePx] di strada in verticale, e solo se il
     * gesto è più verticale che orizzontale. Un tocco o un movimento incerto non cambia nulla.
     */
    fun volumeArmed(dx: Float, dy: Float, deadZonePx: Float): Boolean =
        abs(dy) > deadZonePx && abs(dy) > abs(dx) * 1.5f

    /**
     * La miniatura del video si mostra solo finché non è arrivato il primo fotogramma di quel video:
     * dopo un salto resta l'immagine dov'era, non si torna alla copertina.
     */
    fun showsPoster(link: String?, seenLink: String?): Boolean = link == null || link != seenLink

    /** Swipe su sul video in verticale: basta un po' di strada verso l'alto, o uno scatto. */
    fun opensFullscreen(travelledPx: Float, velocityY: Float, thresholdPx: Float): Boolean =
        travelledPx < 0f && (-travelledPx > thresholdPx || velocityY < -1_000f)

    /**
     * Pinch a schermo intero, come su YouTube: allargando le dita il video riempie lo schermo
     * (taglia le bande nere), stringendo torna intero. [zoom] è lo zoom accumulato del gesto;
     * restituisce il nuovo stato, o null se il gesto non è ancora abbastanza deciso.
     */
    fun pinchFill(zoom: Float, filled: Boolean): Boolean? = when {
        !filled && zoom > 1.12f -> true
        filled && zoom < 0.89f -> false
        else -> null
    }
}

/**
 * Tasti del volume col video a schermo intero: li prende l'Activity, cambia il volume senza
 * la barra di sistema e avvisa il player, che mostra la sua barra a sinistra.
 */
object FullscreenVolume {
    /** Vero solo mentre un video di YouTube è a schermo intero. */
    @Volatile
    var active = false

    private val _changes = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val changes: kotlinx.coroutines.flow.SharedFlow<Unit> = _changes

    /** true = tasto consumato (volume su/giù a schermo intero), false = lo gestisce il sistema. */
    fun onKey(context: android.content.Context, keyCode: Int): Boolean {
        if (!active) return false
        val direction = when (keyCode) {
            android.view.KeyEvent.KEYCODE_VOLUME_UP -> android.media.AudioManager.ADJUST_RAISE
            android.view.KeyEvent.KEYCODE_VOLUME_DOWN -> android.media.AudioManager.ADJUST_LOWER
            else -> return false
        }
        val audio = context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
        audio.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, direction, 0)
        _changes.tryEmit(Unit)
        return true
    }

    fun isVolumeKey(keyCode: Int) =
        keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN
}

/**
 * Il gesto sul video, uno solo per tutto (1.771): dal primo movimento si decide cosa fa il dito. Di lato =
 * scorrere nel video; in verticale a schermo intero = volume; in verticale nella pagina = trascinarlo
 * (giù verso il mini player, su per lo schermo intero). Pure, provate nei test.
 */
object VideoSlide {
    enum class Kind { WAIT, SEEK, VOLUME, PULL, IGNORE }

    /**
     * [seekOk]/[volumeOk] = il dito si è posato dove quel gesto può partire (lontano dai gesti di sistema);
     * [slopPx] = la strada minima di un trascinamento, [deadZonePx] = la zona morta del volume.
     */
    fun decide(dx: Float, dy: Float, fullscreen: Boolean, seekOk: Boolean, volumeOk: Boolean, slopPx: Float, deadZonePx: Float): Kind = when {
        SeekSwipe.armed(dx, dy, slopPx) -> if (seekOk) Kind.SEEK else Kind.IGNORE
        fullscreen -> when {
            VideoSwipe.volumeArmed(dx, dy, deadZonePx) -> if (volumeOk) Kind.VOLUME else Kind.IGNORE
            else -> Kind.WAIT
        }
        abs(dy) > slopPx && abs(dy) >= abs(dx) -> Kind.PULL
        else -> Kind.WAIT
    }

    /**
     * Lasciato il video trascinato in pagina: true = va nel mini player (sceso oltre il 15% dello schermo
     * o lanciato giù), false = torna al suo posto.
     */
    fun docks(pulledPx: Float, screenHeightPx: Float, velocityY: Float): Boolean =
        pulledPx > screenHeightPx * 0.15f || velocityY > 1_200f
}
