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

    @Test fun setteGiorniDaOggi() {
        val days = PickerDays.days(today)
        assertEquals(7, days.size)
        assertEquals(today, days.first())
        assertEquals(LocalDate.of(2026, 12, 7), days.last())
    }

    @Test fun nomiDelleChip() {
        assertEquals("Oggi", PickerDays.chipLabel(today, today))
        assertEquals("Domani", PickerDays.chipLabel(today.plusDays(1), today))
        assertEquals("Gio 3", PickerDays.chipLabel(LocalDate.of(2026, 12, 3), today))
    }

    @Test fun giornoLontanoSullaChipAltro() {
        assertTrue(PickerDays.onChips(LocalDate.of(2026, 12, 7), today))
        assertFalse(PickerDays.onChips(LocalDate.of(2026, 12, 8), today))
        assertEquals("Altro…", PickerDays.otherLabel(today, today))
        assertEquals("Mar 15 dic", PickerDays.otherLabel(LocalDate.of(2026, 12, 15), today))
        assertEquals("4 gen 2027", PickerDays.otherLabel(LocalDate.of(2027, 1, 4), today))
    }

    @Test fun tastoDiConferma() {
        assertEquals("Ven 4 · 18:30", PickerDays.confirmLabel(LocalDate.of(2026, 12, 4), LocalTime.of(18, 30), today))
        assertEquals("Domani · 9:05", PickerDays.confirmLabel(today.plusDays(1), LocalTime.of(9, 5), today))
        assertEquals("Mar 15 dic", PickerDays.confirmLabel(LocalDate.of(2026, 12, 15), null, today))
    }
}
