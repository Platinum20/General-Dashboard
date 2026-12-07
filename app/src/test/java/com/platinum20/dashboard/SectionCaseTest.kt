package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.sectionCase
import org.junit.Assert.assertEquals
import org.junit.Test

/** Revisione congrua 9 A: un titolo di gruppo solo, in frase, anche se arriva scritto tutto maiuscolo. */
class SectionCaseTest {
    @Test
    fun maiuscoloDiventaFrase() {
        assertEquals("Da fare · 3", sectionCase("DA FARE · 3"))
        assertEquals("Media", sectionCase("MEDIA"))
    }

    @Test
    fun giaInFraseResta() {
        assertEquals("Da fare ›", sectionCase("Da fare ›"))
        assertEquals("YouTube", sectionCase("YouTube"))
        assertEquals("12", sectionCase("12"))
    }
}
