package com.platinum20.dashboard.media.youtube

/**
 * Le immagini dei canali YouTube nitide (Antonio 15 dic: "sgranato"). Le URL di yt3.googleusercontent.com dicono
 * la misura dopo l'ultimo "=": per il banner si chiede quello intero da TV (2560×1440, 16:9, senza il taglio
 * stretto del sito) così la testata alta non ingrandisce una striscia; per la foto una misura grande.
 */
object YtImages {
    private const val BANNER = "=w2560-fcrop64=1,00000000ffffffff-k-c0xffffffff-no-nd-rj"

    /** Il banner intero e grande, se l'URL è di Google; se no com'è. */
    fun banner(url: String): String = base(url)?.let { it + BANNER } ?: url

    /** La foto del canale a [size] px. */
    fun avatar(url: String, size: Int = 240): String = base(url)?.let { "$it=s$size-c-k-c0x00ffffff-no-rj" } ?: url

    private fun base(url: String): String? {
        if (!url.contains("googleusercontent.com/") && !url.contains("ggpht.com/")) return null
        val cut = url.lastIndexOf('=')
        // L'"=" della misura sta dopo l'ultima "/": se no l'URL non ha misura e si tiene così.
        if (cut <= url.lastIndexOf('/')) return url
        return url.substring(0, cut)
    }
}
