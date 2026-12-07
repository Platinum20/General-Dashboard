package com.platinum20.dashboard

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Work
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.ui.screens.eventIcon
import org.junit.Assert.assertEquals
import org.junit.Test

/** I turni (id negativi, da Creators Pro) hanno la valigetta; gli altri eventi il calendario. */
class ShiftIconTest {
    @Test
    fun turnoHaLaValigetta() {
        val turno = CalendarEvent(-5, "Turno su Chiara e Debora", 0, 1, allDay = false, location = "", color = 0)
        val evento = CalendarEvent(5, "Dentista", 0, 1, allDay = false, location = "", color = 0)
        assertEquals(Icons.Outlined.Work, eventIcon(turno))
        assertEquals(Icons.Outlined.Event, eventIcon(evento))
    }
}
