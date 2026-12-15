package com.platinum20.dashboard

import com.platinum20.dashboard.media.MediaStories
import com.platinum20.dashboard.media.podcast.Episode
import com.platinum20.dashboard.media.youtube.YouTubeStore
import com.platinum20.dashboard.media.youtube.YtVideo
import com.platinum20.dashboard.ui.screens.videoBadgeText
import com.platinum20.dashboard.ui.screens.videoStateText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

/** 1.486 (Antonio): durata su tutti i video, data a destra sulla riga dell'autore. */
class MediaRowsTest {
    private val now = Instant.parse("2026-11-12T10:00:00Z")

    @Test fun durataEFotoDallaPaginaIscrizioni() {
        val rss = listOf(
            YtVideo("a", "A", "Geopop", "geo", now),
            YtVideo("b", "B", "Geopop", "geo", now, durationSec = 90),
            YtVideo("c", "C", "Altro", "alt", now),
        )
        val feed = listOf(
            YtVideo("a", "A", "Geopop", "geo", null, durationSec = 600, channelAvatar = "https://a/geo", uploadedText = "3 ore fa"),
            YtVideo("b", "B", "Geopop", "geo", null, durationSec = 120),
        )
        val out = YouTubeStore.withFeedDetails(rss, feed)
        assertEquals(listOf(600, 90, 0), out.map { it.durationSec })
        // La foto del canale vale per tutti i suoi video, anche quelli non nella pagina.
        assertEquals("https://a/geo", out[1].channelAvatar)
        assertEquals("", out[2].channelAvatar)
        assertEquals("3 ore fa", out[0].uploadedText)
        assertEquals(rss, YouTubeStore.withFeedDetails(rss, emptyList()))
    }

    @Test fun direttaFinitaDallaPaginaIscrizioni() {
        val rss = listOf(YtVideo("l", "Live del venerdì", "Breaking Italy", "bi", now), YtVideo("v", "V", "Breaking Italy", "bi", now))
        val feed = listOf(YtVideo("l", "Live del venerdì", "Breaking Italy", "bi", null, durationSec = 5301, uploadedText = "Trasmesso in live streaming 57 minuti fa"))
        val out = YouTubeStore.withFeedDetails(rss, feed)
        assertEquals(listOf(true, false), out.map { it.liveEnded })
        // La diretta finita in basso a sinistra, la durata a destra: non più unite (Antonio 15 dic).
        assertEquals("Diretta terminata", videoStateText(out[0]))
        assertEquals("1:28:21", videoBadgeText(out[0]))
    }

    @Test fun quandoEUscitoUnEpisodio() {
        fun ep(at: Instant?) = Episode("e", "E", "u", at?.toEpochMilli() ?: 0, 0, "", "", "Il Post", "f")
        assertEquals("3 h fa", MediaStories.episodeAgo(ep(now.minusSeconds(3 * 3600)), now.toEpochMilli()))
        assertEquals("ieri", MediaStories.episodeAgo(ep(now.minusSeconds(30 * 3600)), now.toEpochMilli()))
        assertNull(MediaStories.episodeAgo(ep(null), now.toEpochMilli()))
    }
}
