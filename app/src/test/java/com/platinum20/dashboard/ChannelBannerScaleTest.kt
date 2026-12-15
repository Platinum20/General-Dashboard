package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.BannerScale
import org.junit.Assert.assertEquals
import org.junit.Test

class ChannelBannerScaleTest {
    @Test
    fun laStrisciaCentraleRiempieLaLarghezza() {
        // Banner da TV 2560×1440 in un riquadro 411×220: la striscia di 1546 px prende tutta la larghezza.
        val s = BannerScale.bannerScale(2560f, 1440f, 411f, 220f)
        assertEquals(411f, 1546f * s, 0.5f)
    }

    @Test
    fun unaFotoBassaCopreComunqueIlRiquadro() {
        val s = BannerScale.bannerScale(1000f, 100f, 400f, 300f)
        assertEquals(300f, 100f * s, 0.01f)
    }
}
