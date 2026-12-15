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
        assertEquals(112.5f, VideoShape.mini(null, 200f, 170f).second, 0.1f)
    }

    @Test
    fun laPaginaSenzaBarreNere() {
        assertEquals(21f / 9f, VideoShape.page(21f / 9f), 0.001f)
        assertEquals(16f / 9f, VideoShape.page(null), 0.001f)
        assertEquals(VideoShape.PAGE_MIN, VideoShape.page(9f / 16f), 0.001f)
    }
}
