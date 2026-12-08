package com.platinum20.dashboard

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import com.platinum20.dashboard.ui.screens.EmptyText
import com.platinum20.dashboard.ui.screens.NOTE_PLUS
import com.platinum20.dashboard.ui.screens.notePlusIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Revisione congrua giro 5: pagine vuote con titolo e riga sotto, ogni cosa del + col suo segno. */
class CongruaGiro5Test {
    @Test
    fun paginaVuotaDivisa() {
        assertEquals("Niente brani col cuore" to "tocca ♡ su un brano", EmptyText.split("Niente brani col cuore · tocca ♡ su un brano"))
        assertEquals("Niente episodi da ascoltare" to "", EmptyText.split("Niente episodi da ascoltare"))
    }

    @Test
    fun ogniCosaDelPiuHaLaSuaIcona() {
        NOTE_PLUS.forEach { assertNotEquals(it, Icons.Outlined.Add, notePlusIcon(it)) }
        assertEquals(NOTE_PLUS.size, NOTE_PLUS.map(::notePlusIcon).toSet().size)
    }
}
