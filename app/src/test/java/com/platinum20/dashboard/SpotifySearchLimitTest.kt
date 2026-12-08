package com.platinum20.dashboard

import com.platinum20.dashboard.media.spotify.SpotifyApi
import org.junit.Assert.assertEquals
import org.junit.Test

/** La ricerca di Spotify accetta al massimo 10 risultati (febbraio 2026): oltre, risponde errore. */
class SpotifySearchLimitTest {
    @Test fun tooManyIsCappedAtTen() {
        assertEquals(10, SpotifyApi.searchLimit(12))
        assertEquals(10, SpotifyApi.searchLimit(20))
        assertEquals(10, SpotifyApi.searchLimit(30))
    }

    @Test fun smallLimitsStay() {
        assertEquals(3, SpotifyApi.searchLimit(3))
        assertEquals(1, SpotifyApi.searchLimit(0))
    }
}
