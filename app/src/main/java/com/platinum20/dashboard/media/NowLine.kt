package com.platinum20.dashboard.media

/**
 * La riga sotto il titolo di quello che suona, uguale ovunque (giro 3, 12): mini player, card Media e notifica
 * dicono «Artista · Spotify». "In pausa" lo dice solo la card, e solo quando è in pausa.
 */
object NowLine {
    fun detail(subtitle: String, source: String): String =
        listOf(subtitle.trim(), source.trim()).filter { it.isNotBlank() }.distinct().joinToString(" · ")

    /** La fonte di una voce della coda, con le stesse parole di [PlaySource.label]. */
    fun source(kind: ResumeKind): String = when (kind) {
        ResumeKind.VIDEO -> "Video"
        ResumeKind.YOUTUBE, ResumeKind.MUSIC -> "YouTube"
        ResumeKind.SPOTIFY -> "Spotify"
        ResumeKind.RADIO -> "Radio"
        ResumeKind.PODCAST -> "Podcast"
        ResumeKind.READING -> "Lettura"
    }

    /** Sopra il titolo nella card: niente mentre suona (si vede dal tasto), "In pausa" quando è fermo. */
    fun label(playing: Boolean): String = if (playing) "" else "In pausa"
}
