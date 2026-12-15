package com.platinum20.dashboard

import com.platinum20.dashboard.media.VideoShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Mini player e pagina del video con la forma del video (2026-12-15). */
class VideoShapeTest {
    @Test
    fun laFormaDelVideo() {
        assertEquals(2.37f, VideoShape.ratio(2560, 1080)!!, 0.01f)
        assertEquals(16f / 9f, VideoShape.ratio(1440, 1080, 4f / 3f)!!, 0.01f)
        assertNull(VideoShape.ratio(0, 0))
    }

    @Test
    fun ilMiniPlayerSiAdatta() {
        val (w, h) = VideoShape.mini(21f / 9f, 200f, 170f)
        assertEquals(200f, w, 0.01f)
        assertEquals(85.7f, h, 0.1f)
        val (vw, vh) = VideoShape.mini(9f / 16f, 200f, 170f)
        assertEquals(170f, vh, 0.01f)
        assertEquals(95.6f, vw, 0.1f)
        assertEquals(113f, VideoShape.mini(null, 200f, 170f).second, 0.01f)
    }

    @Test
    fun laPaginaSenzaBarreNere() {
        assertEquals(21f / 9f, VideoShape.page(21f / 9f), 0.001f)
        assertEquals(16f / 9f, VideoShape.page(null), 0.001f)
        assertEquals(VideoShape.PAGE_MIN, VideoShape.page(9f / 16f), 0.001f)
    }

    /** Un fotogramma finto [w] × [h]: nero fuori da [x0,x1) × [y0,y1), acceso dentro (con un po' di rumore nel nero). */
    private fun frame(w: Int, h: Int, x0: Int, y0: Int, x1: Int, y1: Int, lit: Int = 140): IntArray =
        IntArray(w * h) { i ->
            val x = i % w
            val y = i / w
            if (x in x0 until x1 && y in y0 until y1) lit else if ((x + y) % 7 == 0) 20 else 4
        }

    @Test
    fun barreNereDentroIlFile() {
        // 16:9 (96 × 54) con un 2.39:1 dentro: barre di 7 punti sopra e sotto.
        val c = VideoShape.bars(frame(96, 54, 0, 7, 96, 47), 96, 54)!!
        assertEquals(7f / 54f, c.top, 0.001f)
        assertEquals(47f / 54f, c.bottom, 0.001f)
        assertEquals(0f, c.left, 0.001f)
        assertEquals(2.4f, VideoShape.shown(16f / 9f, c)!!, 0.05f)
        // Verticale dentro un 16:9: barre ai lati.
        val v = VideoShape.bars(frame(96, 54, 33, 0, 63, 54), 96, 54)!!
        assertEquals(33f / 96f, v.left, 0.001f)
        assertEquals(0.556f, VideoShape.shown(16f / 9f, v)!!, 0.01f)
    }

    @Test
    fun senzaBarreONelBuioNienteTaglio() {
        assertNull(VideoShape.bars(frame(96, 54, 0, 0, 96, 54), 96, 54))
        // Tutto nero: non si sa.
        assertNull(VideoShape.bars(IntArray(96 * 54), 96, 54))
        // Nero solo sopra (scena), non sotto: non sono barre.
        assertNull(VideoShape.bars(frame(96, 54, 0, 12, 96, 54), 96, 54))
    }

    @Test
    fun piuFotogrammiInsieme() {
        val a = VideoShape.Crop(0f, 0.13f, 1f, 0.87f)
        val b = VideoShape.Crop(0f, 0.15f, 1f, 0.85f)
        assertNull(VideoShape.merge(listOf(a)))
        assertEquals(a, VideoShape.merge(listOf(a, b)))
        assertNull(VideoShape.merge(listOf(a, null)))
    }

    @Test
    fun ilFotogrammaPiuGrandeTagliaLeBarre() {
        val c = VideoShape.Crop(0f, 0.125f, 1f, 0.875f)
        val (x, y, w, h) = VideoShape.cropFrame(400f, 150f, c).toList()
        assertEquals(0f, x, 0.01f)
        assertEquals(-25f, y, 0.01f)
        assertEquals(400f, w, 0.01f)
        assertEquals(200f, h, 0.01f)
        assertEquals(true, VideoShape.cropFits(400f / 150f, 2.6667f))
        assertEquals(false, VideoShape.cropFits(20f / 9f, 2.6667f))
    }
}
