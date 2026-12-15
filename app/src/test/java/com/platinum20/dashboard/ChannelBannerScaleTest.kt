package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.BannerScale
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelBannerScaleTest {
    @Test
    fun laStrisciaCentraleCopreTuttoIlRiquadro() {
        for ((w, h) in listOf(411f to 190f, 360f to 190f, 480f to 190f, 411f to 80f)) {
            val s = BannerScale.bannerScale(2560f, 1440f, w, h)
            assertTrue("larghezza $w", 1546f * s >= w - 0.5f)
            assertTrue("altezza $h", 423f * s >= h - 0.5f)
        }
    }
}
