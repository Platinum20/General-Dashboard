package com.platinum20.dashboard

import com.platinum20.dashboard.notes.NoteFormat
import com.platinum20.dashboard.ui.screens.NOTE_COLORS
import com.platinum20.dashboard.ui.screens.colorPick
import org.junit.Assert.assertEquals
import org.junit.Test

/** Il fumetto Colore (2026-11-24): undici colori in ordine, niente tasto per togliere. */
class NoteColorPickTest {
    @Test
    fun elevenColorsLikeTheRestOfTheApp() {
        // Gli stessi 11 colori di eventi e note, in ordine d'arcobaleno (2026-12-15).
        assertEquals(com.platinum20.dashboard.calendar.EventColors.DEFAULT.map { it.name }, NOTE_COLORS.map { it.second })
        assertEquals(listOf("Pomodoro", "Mandarino", "Banana", "Salvia", "Basilico", "Pavone", "Mirtillo", "Lavanda", "Uva", "Fenicottero", "Grafite"), NOTE_COLORS.map { it.second })
        assertEquals(NoteFormat.COLORS, NOTE_COLORS.map { it.first }.joinToString(""))
    }

    @Test
    fun tappingTheLitColorRemovesIt() {
        assertEquals(null, colorPick('r', 'r'))
        assertEquals('g', colorPick('r', 'g'))
        assertEquals('G', colorPick(null, 'G'))
        assertEquals(null, colorPick('F', 'F'))
    }

    @Test
    fun newColorsAreRealMarks() {
        val e = NoteFormat.color("ciao mondo", 0, 4, 'g')
        assertEquals("{g:ciao} mondo", e.text)
        assertEquals('g', NoteFormat.colorHere(e.text, e.start, e.end))
        assertEquals("ciao mondo", NoteFormat.color(e.text, e.start, e.end, null).text)
    }
}
