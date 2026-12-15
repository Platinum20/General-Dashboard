package com.platinum20.dashboard

import com.platinum20.dashboard.media.deezer.DeezerParse
import com.platinum20.dashboard.media.spotify.ArtistExtras
import com.platinum20.dashboard.media.spotify.SpItem
import com.platinum20.dashboard.media.spotify.SpKind
import com.platinum20.dashboard.media.youtube.YtVideo
import com.platinum20.dashboard.ui.screens.audienceLine
import com.platinum20.dashboard.ui.screens.popularVideos
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Informazioni e Artisti simili da Deezer, Popolari del canale (15 dic). */
@RunWith(RobolectricTestRunner::class)
class ArtistChannelExtrasTest {
    @Test fun informazioniDaDeezer() {
        val info = DeezerParse.info(JSONObject("""{"id":892,"name":"Coldplay","nb_album":124,"nb_fan":18509046}"""))!!
        assertEquals(18_509_046L, info.fans)
        assertEquals(124, info.albums)
        assertNull(DeezerParse.info(JSONObject("""{"error":{"code":800}}""")))
        assertEquals("18.509.046 ascoltatori", audienceLine(info.fans, "ascoltatori"))
        assertEquals("", audienceLine(0, "iscritti"))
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
