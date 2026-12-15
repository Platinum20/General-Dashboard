package com.platinum20.dashboard

import com.platinum20.dashboard.media.lastfm.LastFmParse
import com.platinum20.dashboard.media.spotify.ArtistExtras
import com.platinum20.dashboard.media.spotify.SpItem
import com.platinum20.dashboard.media.spotify.SpKind
import com.platinum20.dashboard.media.youtube.YtVideo
import com.platinum20.dashboard.ui.screens.artistNumbers
import com.platinum20.dashboard.ui.screens.popularVideos
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Informazioni e Artisti simili da Last.fm, Popolari del canale (15 dic). */
@RunWith(RobolectricTestRunner::class)
class ArtistChannelExtrasTest {
    @Test fun biografiaSenzaLinkNeTag() {
        val raw = "I <b>Daft Punk</b> sono un duo francese &amp; altro. <a href=\"https://www.last.fm/music/Daft+Punk\">Read more on Last.fm</a>"
        assertEquals("I Daft Punk sono un duo francese & altro.", LastFmParse.bio(raw))
    }

    @Test fun informazioniDaLastFm() {
        val json = JSONObject("""{"artist":{"stats":{"listeners":"2100000","playcount":"95000000"},"bio":{"summary":"Duo. <a href=\"x\">Read more on Last.fm</a>"}}}""")
        val info = LastFmParse.info(json)!!
        assertEquals(2_100_000L, info.listeners)
        assertEquals("Duo.", info.bio)
        assertNull(LastFmParse.info(JSONObject("{}")))
        assertTrue(artistNumbers(info.listeners, info.plays).endsWith("ascolti su Last.fm"))
        assertEquals("", artistNumbers(0, 0))
    }

    @Test fun simileSoloColNomeUguale() {
        fun a(id: String, name: String, kind: SpKind = SpKind.ARTIST) = SpItem(id, "spotify:artist:$id", kind, name, "", "")
        assertEquals("2", ArtistExtras.pickSame("Justice", listOf(a("1", "Justice League"), a("2", "JUSTICE")))?.id)
        assertNull(ArtistExtras.pickSame("Air", listOf(a("1", "Airbag"))))
    }

    @Test fun popolariPerVisualizzazioni() {
        fun v(id: String, views: Long) = YtVideo(id = id, title = id, channel = "c", channelId = "c", published = null, views = views)
        val list = (1..8).map { v("v$it", it * 100L) } + v("nessuno", -1)
        val top = popularVideos(list, max = 3)
        assertEquals(listOf("v8", "v7", "v6"), top.map { it.id })
        assertEquals(emptyList<YtVideo>(), popularVideos(list.take(3)))
    }
}
