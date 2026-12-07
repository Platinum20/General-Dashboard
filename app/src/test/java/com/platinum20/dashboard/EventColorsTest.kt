package com.platinum20.dashboard

import com.platinum20.dashboard.calendar.EventColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class EventColorsTest {
    @Test
    fun senzaColoriDelCalendarioSiUsanoINostri() {
        val p = EventColors.palette(emptyList(), google = false)
        assertEquals(11, p.size)
        assertEquals("Pomodoro", p.first().name)
        assertNull(p.first().key)
    }

    @Test
    fun leChiaviDiGoogleHannoIlLoroNomeENellOrdineDiSempre() {
        val p = EventColors.palette(listOf("1" to 0xA4BDFC, "11" to 0xDC2127, "5" to 0xFBD75B), google = true)
        // Sempre 11: i tre dichiarati con la loro chiave, gli altri scritti a mano.
        assertEquals(EventColors.DEFAULT.map { it.name }, p.map { it.name })
        assertEquals("11", p.first().key)
        assertEquals("5", p.first { it.name == "Banana" }.key)
        assertNull(p.first { it.name == "Salvia" }.key)
        // Il colore arriva sempre opaco, anche se il telefono lo scrive senza alfa.
        assertEquals(0xFFDC2127.toInt(), p.first().argb)
    }

    @Test
    fun altriCalendariPrendonoIlNomePiuVicino() {
        val p = EventColors.palette(listOf("x" to 0xFF0A8040.toInt()), google = false)
        assertEquals(11, p.size)
        assertEquals("x", p.first { it.name == "Basilico" }.key)
    }

    @Test
    fun ilColoreDiAdessoPerChiaveOPerColore() {
        val google = EventColors.palette(listOf("2" to 0x7AE7BF, "9" to 0x5484ED), google = true)
        assertEquals("Mirtillo", EventColors.current(google, "9", 0)?.name)
        val local = EventColors.DEFAULT
        assertEquals("Uva", EventColors.current(local, null, 0xFF8E24AA.toInt())?.name)
        assertNull(EventColors.current(local, null, 0))
    }

    @Test
    fun ritoccareIlColoreAccesoLoToglie() {
        val uva = EventColors.DEFAULT[9]
        assertNull(EventColors.pick(uva, uva))
        assertSame(EventColors.DEFAULT[0], EventColors.pick(uva, EventColors.DEFAULT[0]))
        assertSame(uva, EventColors.pick(null, uva))
    }
}
