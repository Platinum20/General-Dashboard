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
}
