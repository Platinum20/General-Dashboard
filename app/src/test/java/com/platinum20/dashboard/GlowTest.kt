package com.platinum20.dashboard

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.platinum20.dashboard.ui.screens.Glow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlowTest {
    private val brown = Color(0xFF73482C)
    private val wine = Color(0xFF93000A)

    @Test fun treMacchieColoriDelTema() {
        val b = Glow.blobs(brown, wine, dark = true, rainy = false)
        assertEquals(3, b.size)
        // In alto a sinistra il colore principale scurito, più forte delle altre; al buio niente di chiaro.
        assertTrue(b[0].y < 0.1f && b[0].x < 0.2f)
        b.forEach { assertTrue(it.color.luminance() < brown.luminance()) }
        // Mai verde: rosso sopra il verde in ogni macchia (il terzo colore oliva non entra).
        b.forEach { assertTrue(it.color.red > it.color.green) }
        assertTrue(b[0].color.alpha > b[1].color.alpha && b[1].color.alpha > b[2].color.alpha)
    }

    @Test fun conLaPioggiaSiRaffredda() {
        val sereno = Glow.blobs(brown, wine, dark = true, rainy = false)
        val pioggia = Glow.blobs(brown, wine, dark = true, rainy = true)
        assertNotEquals(sereno[0].color, pioggia[0].color)
        // Un filo più freddo, ma il colore del tema resta: rosso ancora sopra il blu.
        assertTrue(pioggia[0].color.blue > sereno[0].color.blue)
        assertTrue(pioggia[0].color.red > pioggia[0].color.blue)
    }

    @Test fun pioveSoloConPioggiaPioviggineTemporale() {
        assertTrue(Glow.rainy(61))
        assertTrue(Glow.rainy(53))
        assertTrue(Glow.rainy(95))
        assertFalse(Glow.rainy(0))
        assertFalse(Glow.rainy(3))
        assertFalse(Glow.rainy(null))
    }

    @Test fun diGiornoSiVedeIlColore() {
        val pastel = Color(0xFFE3E8FF); val blue = Color(0xFF3550E8); val paper = Color(0xFFF5F3EE)
        val b = Glow.blobs(pastel, Color(0xFFFDE2DC), dark = false, rainy = false, strong = blue)
        // Più colore del solo pastello: la macchia in alto è più blu della carta, così il vetro si legge.
        assertTrue(b[0].color.blue - b[0].color.red > pastel.blue - pastel.red)
        assertTrue(b[0].color.blue > paper.blue - 0.2f)
    }

    @Test fun alBuioIlBluNotteSiSchiarisceIlMarroneNo() {
        val navy = Color(0xFF26326E)
        val lifted = Glow.liftedBase(navy, Color(0xFF9AABFF), dark = true)
        assertTrue(lifted.luminance() > navy.luminance())
        val brown = Color(0xFF73482C)
        assertEquals(brown, Glow.liftedBase(brown, Color(0xFFFFB68A), dark = true))
        assertEquals(navy, Glow.liftedBase(navy, Color(0xFF9AABFF), dark = false))
    }

    private fun t(h: Int, m: Int = 0) = java.time.LocalTime.of(h, m)

    @Test fun quattroFasceDaAlbaETramonto() {
        val rise = t(7, 30); val set = t(16, 50)
        assertEquals(Glow.Phase.NIGHT, Glow.phase(t(6, 30), rise, set))
        assertEquals(Glow.Phase.MORNING, Glow.phase(t(7), rise, set))
        assertEquals(Glow.Phase.DAY, Glow.phase(t(12), rise, set))
        assertEquals(Glow.Phase.EVENING, Glow.phase(t(16), rise, set))
        assertEquals(Glow.Phase.NIGHT, Glow.phase(t(18), rise, set))
        assertEquals(Glow.Phase.NIGHT, Glow.phase(t(0, 10), rise, set))
        // Senza meteo valgono un'alba e un tramonto medi.
        assertEquals(Glow.Phase.DAY, Glow.phase(t(13), null, null))
    }

    @Test fun siSvegliaSoloAlCambioDiFascia() {
        val rise = t(7); val set = t(17)
        // Alle 12 la sera parte alle 15:30: tre ore e mezza (più un secondo di margine).
        assertEquals((3 * 3600 + 30 * 60 + 1) * 1000L, Glow.untilNextChange(t(12), rise, set))
        // Dopo la notte si passa al mattino dopo, oltre la mezzanotte.
        assertEquals((8 * 3600 + 30 * 60 + 1) * 1000L, Glow.untilNextChange(t(22), rise, set))
    }

    @Test fun ilCieloCambiaLAlone() {
        val sereno = Glow.blobs(brown, wine, dark = true, sky = Glow.Sky.CLEAR, phase = Glow.Phase.DAY)
        val nuvole = Glow.blobs(brown, wine, dark = true, sky = Glow.Sky.CLOUDY, phase = Glow.Phase.DAY)
        val neve = Glow.blobs(brown, wine, dark = true, sky = Glow.Sky.SNOW, phase = Glow.Phase.DAY)
        val nebbia = Glow.blobs(brown, wine, dark = true, sky = Glow.Sky.FOG, phase = Glow.Phase.DAY)
        assertTrue(sereno[0].color.alpha > nuvole[0].color.alpha)
        assertTrue(neve[0].color.blue > sereno[0].color.blue)
        // Con ogni cielo il tema si riconosce.
        listOf(nuvole, neve, nebbia).forEach { assertTrue(it[0].color.red > it[0].color.blue) }
        // La nebbia è un velo: le tre macchie quasi uguali.
        assertTrue(nebbia[0].color.alpha - nebbia[2].color.alpha < 0.1f)
        assertEquals(Glow.Sky.FOG, Glow.sky(45)); assertEquals(Glow.Sky.SNOW, Glow.sky(73))
        assertEquals(Glow.Sky.CLEAR, Glow.sky(2)); assertEquals(Glow.Sky.RAIN, Glow.sky(95))
    }

    @Test fun lOraCambiaLAloneMaIlTemaResta() {
        val giorno = Glow.blobs(brown, wine, dark = true, sky = null, phase = Glow.Phase.DAY)
        val notte = Glow.blobs(brown, wine, dark = true, sky = null, phase = Glow.Phase.NIGHT)
        val sera = Glow.blobs(brown, wine, dark = true, sky = null, phase = Glow.Phase.EVENING)
        assertTrue(notte[0].color.alpha < giorno[0].color.alpha)
        // Mai spenta: di sera il tema deve ancora vedersi.
        assertTrue(notte[0].color.alpha > giorno[0].color.alpha * 0.8f)
        assertTrue(sera[1].color.blue > giorno[1].color.blue)
        // Il vecchio Fisso col sereno resta identico a prima.
        assertEquals(Glow.blobs(brown, wine, dark = true, rainy = false), giorno)
    }

    @Test fun loScorrimentoSaleUnQuartoFinoAUnTerzo() {
        assertEquals(100f, Glow.parallax(400f, 2400f), 0.01f)
        assertEquals(2400f * Glow.PARALLAX_MAX, Glow.parallax(100_000f, 2400f), 0.01f)
        assertEquals(0f, Glow.parallax(-50f, 2400f), 0.01f)
    }
}
