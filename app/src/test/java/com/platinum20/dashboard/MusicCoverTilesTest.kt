package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.CoverTiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicCoverTilesTest {
    @Test
    fun dueCopertineEUnPezzoDellaTerza() {
        for (screen in listOf(360, 393, 411, 480)) {
            val w = CoverTiles.width(screen)
            val two = CoverTiles.EDGE + 2 * w + 2 * CoverTiles.GAP
            assertTrue("schermo $screen: $two", two < screen && screen - two < w)
        }
        assertEquals(177, CoverTiles.width(411))
    }
}
