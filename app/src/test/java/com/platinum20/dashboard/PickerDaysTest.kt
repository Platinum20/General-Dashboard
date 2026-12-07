package com.platinum20.dashboard

import com.platinum20.dashboard.ui.screens.PickerDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** Il fumetto di giorno e ora: chip dei sette giorni, «Altro…» per quelli lontani, tasto che dice la scelta. */
class PickerDaysTest {
    private val today = LocalDate.of(2026, 12, 1) // martedì

    @Test fun dueMesiDaOggi() {
        val days = PickerDays.days(today)
        assertEquals(60, days.size)
        assertEquals(today, days.first())
        assertEquals(LocalDate.of(2027, 1, 29), days.last())
    }

    @Test fun nomiDelleChip() {
        assertEquals("Oggi", PickerDays.chipLabel(today, today))
        assertEquals("Domani", PickerDays.chipLabel(today.plusDays(1), today))
        assertEquals("Gio 3", PickerDays.chipLabel(LocalDate.of(2026, 12, 3), today))
        assertEquals("Mar 15", PickerDays.chipLabel(LocalDate.of(2026, 12, 15), today))
        assertEquals("Ven 1 gen", PickerDays.chipLabel(LocalDate.of(2027, 1, 1), today))
    }

    @Test fun giornoLontanoSullaChipAltro() {
        assertTrue(PickerDays.onChips(LocalDate.of(2027, 1, 29), today))
        assertFalse(PickerDays.onChips(LocalDate.of(2027, 1, 30), today))
        assertFalse(PickerDays.onChips(today.minusDays(1), today))
        assertEquals("Altro…", PickerDays.otherLabel(today, today))
        assertEquals("12 feb 2027", PickerDays.otherLabel(LocalDate.of(2027, 2, 12), today))
    }

    @Test fun tastoDiConferma() {
        assertEquals("Ven 4 · 18:30", PickerDays.confirmLabel(LocalDate.of(2026, 12, 4), LocalTime.of(18, 30), today))
        assertEquals("Domani · 09:05", PickerDays.confirmLabel(today.plusDays(1), LocalTime.of(9, 5), today))
        assertEquals("Mar 15", PickerDays.confirmLabel(LocalDate.of(2026, 12, 15), null, today))
        assertEquals("12 feb 2027", PickerDays.confirmLabel(LocalDate.of(2027, 2, 12), null, today))
    }
}
