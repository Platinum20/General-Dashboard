package com.platinum20.dashboard

import com.platinum20.dashboard.media.audiodb.AudioDbParse
import com.platinum20.dashboard.media.youtube.YtImages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TestataNitidaTest {
    @Test fun bannerInteroDaTv() {
        val site = "https://yt3.googleusercontent.com/abcDEF=w1060-fcrop64=1,00005a57ffffa5a8-k-c0xffffffff-no-nd-rj"
        assertEquals("https://yt3.googleusercontent.com/abcDEF=w2560-fcrop64=1,00000000ffffffff-k-c0xffffffff-no-nd-rj", YtImages.banner(site))
    }

    @Test fun fotoGrande() {
        assertEquals("https://yt3.ggpht.com/xyz=s240-c-k-c0x00ffffff-no-rj", YtImages.avatar("https://yt3.ggpht.com/xyz=s88-c-k-c0x00ffffff-no-rj"))
        assertEquals("https://yt3.ggpht.com/xyz=s240-c-k-c0x00ffffff-no-rj", YtImages.avatar("https://yt3.ggpht.com/xyz"))
    }

    @Test fun altreUrlRestanoCosì() {
        assertEquals("https://example.com/a.jpg", YtImages.banner("https://example.com/a.jpg"))
        assertEquals("", YtImages.avatar(""))
    }

    @Test fun fanartDellArtistaGiusto() {
        val json = """{"artists":[{"strArtist":"Daft Punk","strArtistFanart":"https://r2.theaudiodb.com/f.jpg","strArtistThumb":"https://r2.theaudiodb.com/t.jpg"}]}"""
        val art = AudioDbParse.art(json, "daft punk")!!
        assertEquals("https://r2.theaudiodb.com/f.jpg", art.fanart)
        assertEquals("https://r2.theaudiodb.com/t.jpg", art.thumb)
    }

    @Test fun senzaFanartONomeDiversoNiente() {
        assertNull(AudioDbParse.art("""{"artists":[{"strArtist":"Daft Punk","strArtistFanart":null}]}""", "Daft Punk"))
        assertNull(AudioDbParse.art("""{"artists":[{"strArtist":"Daft","strArtistFanart":"https://x/f.jpg"}]}""", "Daft Punk"))
        assertNull(AudioDbParse.art("""{"artists":null}""", "Daft Punk"))
    }
}
