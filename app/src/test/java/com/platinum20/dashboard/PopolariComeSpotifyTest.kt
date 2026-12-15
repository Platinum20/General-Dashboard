package com.platinum20.dashboard

import com.platinum20.dashboard.media.spotify.SpItem
import com.platinum20.dashboard.media.spotify.SpKind
import com.platinum20.dashboard.ui.screens.popularLine
import com.platinum20.dashboard.ui.screens.viewsFull
import org.junit.Assert.assertEquals
import org.junit.Test

/** Popolari come Spotify (15 dic): riga sotto il brano e visualizzazioni per intero. */
class PopolariComeSpotifyTest {
    private fun track(sub: String, ms: Long) = SpItem("1", "spotify:track:1", SpKind.TRACK, "X", sub, "", ms)

    @Test fun rigaSottoIlBrano() {
        assertEquals("5:45", popularLine(track("Daft Punk", 345_000), "Daft Punk"))
        assertEquals("con Julian Casablancas · 5:37", popularLine(track("Daft Punk, Julian Casablancas", 337_000), "Daft Punk"))
        assertEquals("E · 3:00", popularLine(track("Daft Punk · E", 180_000), "daft punk"))
        assertEquals("", popularLine(track("Daft Punk", 0), "Daft Punk"))
    }

    @Test fun visualizzazioniColPunto() {
        assertEquals("1.021.526.663 visualizzazioni", viewsFull(1_021_526_663))
        assertEquals("", viewsFull(-1))
    }
}
