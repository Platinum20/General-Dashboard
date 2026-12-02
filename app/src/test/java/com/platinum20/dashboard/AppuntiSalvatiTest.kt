package com.platinum20.dashboard

import com.platinum20.dashboard.capture.SavedLink
import com.platinum20.dashboard.capture.SavedLinks
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.ui.screens.LooseKind
import com.platinum20.dashboard.ui.screens.articleItem
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.robolectric.annotation.Config

/** Gli articoli salvati dalle News compaiono anche in Appunti (Antonio 2 dic): titolo, fonte, foto. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AppuntiSalvatiTest {
    @Test
    fun articoloSalvatoInAppunti() {
        val article = SavedLink.Article("https://www.ansa.it/a.html", "ANSA", "Il treno nuovo", "https://img/x.jpg")
        val note = Note(7, SavedLinks.noteText(article), updatedAt = 1)
        val entry = SavedLinks.toRead(listOf(note)).single()
        val item = articleItem(entry)
        assertEquals(LooseKind.SAVED, item.kind)
        assertEquals("Il treno nuovo", item.title)
        assertEquals("ANSA", item.line)
        assertEquals("https://img/x.jpg", item.image)
    }

    @Test
    fun laGuidaDiDaFareSiRiscriveComeAppunti() {
        val old = Note(5, "Da fare e abitudini\ntesto\n#guida", 1L)
        assertEquals(mapOf(com.platinum20.dashboard.notes.ExampleNotes.GuidePage.TODO to 5L), com.platinum20.dashboard.notes.ExampleNotes.guideOnPhone(listOf(old)))
    }
}
