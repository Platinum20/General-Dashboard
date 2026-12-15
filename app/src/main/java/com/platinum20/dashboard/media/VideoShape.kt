package com.platinum20.dashboard.media

/**
 * La forma del video che suona, per il mini player e la pagina del video (Antonio 2026-12-15: «la dimensione deve
 * essere variabile», niente barre nere sopra e sotto). Tutto puro, provato nei test.
 */
object VideoShape {
    /** Il 16:9 di sempre, finché il video non dice la sua forma. */
    const val DEFAULT = 16f / 9f
    /** La pagina del video in verticale non diventa più alta di 4:5: un video verticale avrebbe riempito lo schermo. */
    const val PAGE_MIN = 4f / 5f

    /** Larghezza / altezza vera (pixel non quadrati compresi); null se il video non ha ancora una misura. */
    fun ratio(width: Int, height: Int, pixelRatio: Float = 1f): Float? =
        if (width <= 0 || height <= 0) null else width * (pixelRatio.takeIf { it > 0f } ?: 1f) / height

    /** La forma del posto del video nella pagina (non a schermo intero). */
    fun page(ratio: Float?): Float = (ratio ?: DEFAULT).coerceAtLeast(PAGE_MIN)

    /**
     * Il riquadro del mini player in dp (larghezza, altezza): largo [wide] per i video orizzontali, alto [tall] per
     * quelli verticali, sempre con la forma del video; senza video (audio) il 16:9 di sempre.
     */
    fun mini(ratio: Float?, wide: Float, tall: Float): Pair<Float, Float> {
        // Senza video: il riquadro di sempre, 200 × 113 dp.
        val r = ratio ?: return wide to (wide / DEFAULT + 0.5f).toInt().toFloat()
        return if (r >= 1f) wide to wide / r else tall * r to tall
    }

    /**
     * La parte del fotogramma con l'immagine, in frazioni (0..1): tanti video "21:9" di YouTube sono file 16:9 con le
     * barre nere già dentro, e la forma del file non basta (Antonio 2026-12-15, dopo 1.776).
     */
    data class Crop(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top
    }

    /** Sotto questa luminosità (0..255) un punto è nero; la compressione lascia un po' di rumore. */
    private const val DARK = 36
    /** Una riga/colonna è nera se meno del 2% dei suoi punti è più chiaro di [DARK]. */
    private const val LIT_SHARE = 0.02f
    /** Barre più sottili del 4% non contano (bordi, sfumature). */
    private const val MIN_BAR = 0.04f

    /**
     * Le barre nere di un fotogramma rimpicciolito ([luma] = luminosità 0..255 riga per riga, [w] × [h]).
     * null = niente barre, o fotogramma troppo scuro per dirlo (scena notturna, dissolvenza).
     */
    fun bars(luma: IntArray, w: Int, h: Int): Crop? {
        if (w < 8 || h < 8 || luma.size < w * h) return null
        fun rowDark(y: Int): Boolean {
            var lit = 0
            for (x in 0 until w) if (luma[y * w + x] > DARK) lit++
            return lit <= w * LIT_SHARE
        }
        fun colDark(x: Int, y0: Int, y1: Int): Boolean {
            var lit = 0
            for (y in y0 until y1) if (luma[y * w + x] > DARK) lit++
            return lit <= (y1 - y0) * LIT_SHARE
        }
        var top = 0
        while (top < h && rowDark(top)) top++
        if (top >= h) return null
        var bottom = h
        while (bottom > top && rowDark(bottom - 1)) bottom--
        var left = 0
        while (left < w && colDark(left, top, bottom)) left++
        var right = w
        while (right > left && colDark(right - 1, top, bottom)) right--
        // Il contenuto deve essere quasi tutto acceso: altrimenti la scena è scura e non si capisce dove finisce.
        if (right - left < w / 4 || bottom - top < h / 4) return null
        // Le barre vere sono uguali dai due lati (entro 2 punti); se no, è la scena.
        val vBars = top >= h * MIN_BAR && kotlin.math.abs(top - (h - bottom)) <= 2
        val hBars = left >= w * MIN_BAR && kotlin.math.abs(left - (w - right)) <= 2
        if (!vBars && !hBars) return null
        val t = if (vBars) top else 0
        val b = if (vBars) bottom else h
        val l = if (hBars) left else 0
        val r = if (hBars) right else w
        return Crop(l / w.toFloat(), t / h.toFloat(), r / w.toFloat(), b / h.toFloat())
    }

    /**
     * Più fotogrammi insieme: le barre sono quelle che ci sono in TUTTI (la più sottile per lato), così una scena
     * scura non taglia l'immagine. Servono almeno [need] fotogrammi; un fotogramma senza barre le annulla.
     */
    fun merge(samples: List<Crop?>, need: Int = 2): Crop? {
        if (samples.size < need || samples.any { it == null }) return null
        val all = samples.filterNotNull()
        val c = Crop(all.minOf { it.left }, all.minOf { it.top }, all.maxOf { it.right }, all.maxOf { it.bottom })
        return c.takeIf { it.top >= MIN_BAR || it.left >= MIN_BAR }
    }

    /** La forma che si vede: quella del file, ristretta alla parte con l'immagine se ha barre nere. */
    fun shown(fileRatio: Float?, crop: Crop?): Float? {
        val r = fileRatio ?: return null
        if (crop == null || crop.width <= 0f || crop.height <= 0f) return r
        return r * crop.width / crop.height
    }

    /**
     * Il riquadro (in px, relativo al posto del video) in cui disegnare TUTTO il fotogramma perché la parte con
     * l'immagine riempia esattamente il posto [w] × [h]: le barre finiscono fuori e il bordo le taglia.
     * Ritorna (x, y, larghezza, altezza).
     */
    fun cropFrame(w: Float, h: Float, crop: Crop): FloatArray {
        val fw = w / crop.width
        val fh = h / crop.height
        return floatArrayOf(-crop.left * fw, -crop.top * fh, fw, fh)
    }

    /** Il ritaglio vale solo se il posto ha già la forma dell'immagine (pagina, mini player), non a schermo intero. */
    fun cropFits(slotRatio: Float, shownRatio: Float): Boolean =
        shownRatio > 0f && kotlin.math.abs(slotRatio / shownRatio - 1f) < 0.04f
}
