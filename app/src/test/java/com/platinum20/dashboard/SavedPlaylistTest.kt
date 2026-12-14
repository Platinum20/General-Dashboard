package com.platinum20.dashboard

import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.ResumeKind
import com.platinum20.dashboard.ui.screens.savedCountLine
import org.junit.Assert.assertEquals
import org.junit.Test
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** La playlist "Salvati" in Media: la riga sotto il nome e cosa parte con Riproduci. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class SavedPlaylistTest {
    @Test
    fun rigaDelConteggio() {
        assertEquals("5 video", savedCountLine(5, video = true))
        assertEquals("1 salvato", savedCountLine(1, video = false))
        assertEquals("8 salvati", savedCountLine(8, video = false))
    }

}
