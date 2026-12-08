package com.platinum20.dashboard

import com.platinum20.dashboard.usage.FeatureUse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureUseTest {
    @Test fun leTueSonoLePiuUsate() {
        val keys = listOf("Foto", "Tabella", "Colonne", "Codice", "Pacco", "Detta")
        val counts = mapOf("Tabella" to 3, "Foto" to 9, "Pacco" to 3, "Detta" to 1, "Codice" to 2)
        assertEquals(listOf("Foto", "Tabella", "Pacco", "Codice"), FeatureUse.top(keys, counts))
    }

    @Test fun maiUsateNonEntranoInLeTue() {
        assertEquals(emptyList<String>(), FeatureUse.top(listOf("Foto"), emptyMap()))
    }

    @Test fun trentaGiorni() {
        val day = 24L * 60 * 60 * 1000
        assertFalse(FeatureUse.ready(1000L, 1000L + 29 * day))
        assertTrue(FeatureUse.ready(1000L, 1000L + 30 * day))
        assertFalse(FeatureUse.ready(0L, 99 * day))
    }

    @Test fun righe() {
        assertEquals("usata 12 volte", FeatureUse.line(12, hidden = false, ready = true))
        assertEquals("usata 1 volta", FeatureUse.line(1, hidden = false, ready = true))
        assertEquals("mai usata in 30 giorni", FeatureUse.line(0, hidden = false, ready = true))
        assertEquals("mai usata finora", FeatureUse.line(0, hidden = false, ready = false))
        assertEquals("tolta dal +", FeatureUse.line(5, hidden = true, ready = true))
    }
}
