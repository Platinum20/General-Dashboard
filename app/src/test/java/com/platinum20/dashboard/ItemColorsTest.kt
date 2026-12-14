package com.platinum20.dashboard

import com.platinum20.dashboard.agenda.AgendaKind
import com.platinum20.dashboard.agenda.AgendaItem
import com.platinum20.dashboard.notes.ItemColors
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.ui.screens.itemColorKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ItemColorsTest {
    @Test
    fun iColoriSiScrivonoESiRileggono() {
        val colors = mapOf("task:1" to 0xFFD50000.toInt(), "ev:-12" to 0xFF039BE5.toInt())
        assertEquals(colors, ItemColors.parse(ItemColors.format(colors)))
    }

    @Test
    fun leRigheRotteSiSaltano() {
        assertEquals(mapOf("task:2" to 5), ItemColors.parse("task:2=5;rotto;x=abc;"))
        assertEquals(emptyMap<String, Int>(), ItemColors.parse(null))
    }

    @Test
    fun unDaFareHaLaSuaChiave() {
        val row = AgendaItem("k", AgendaKind.REMINDER, java.time.LocalDate.EPOCH, 0L, task = TaskItem(7, "Pane"))
        assertEquals("task:7", itemColorKey(row))
        assertNull(itemColorKey(AgendaItem("k", AgendaKind.EVENT, java.time.LocalDate.EPOCH, 0L)))
        assertEquals("note:3", itemColorKey(AgendaItem("k", AgendaKind.NOTE, java.time.LocalDate.EPOCH, 0L, note = com.platinum20.dashboard.notes.Note(3, "Foto"))))
    }
}
