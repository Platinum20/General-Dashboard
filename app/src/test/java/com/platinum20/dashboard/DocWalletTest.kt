package com.platinum20.dashboard

import com.platinum20.dashboard.docs.DocKind
import com.platinum20.dashboard.docs.DocWallet
import com.platinum20.dashboard.docs.Document
import com.platinum20.dashboard.docs.DocumentsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DocWalletTest {
    private val today = LocalDate.of(2026, 12, 7)

    private fun doc(id: Long, title: String, expiry: LocalDate?) =
        Document(id, DocKind.OTHER, title, "/f.jpg", expiry = expiry, createdAt = 0L)

    @Test fun primaQuelloCheScadePrimaGliScadutiInFondo() {
        val docs = listOf(
            doc(1, "Assicurazione", today.minusDays(35)),
            doc(2, "Libretto", null),
            doc(3, "Passaporto", LocalDate.of(2031, 1, 1)),
            doc(4, "Carta d'identità", today.plusDays(40)),
        )
        assertEquals(listOf(4L, 3L, 2L, 1L), DocWallet.order(docs, today).map { it.id })
    }

    @Test fun cosaStaSulBordo() {
        assertNull(DocWallet.badge(doc(1, "A", null), today))
        assertEquals(DocWallet.Badge("scaduto", true), DocWallet.badge(doc(1, "A", today.minusDays(1)), today))
        assertEquals(DocWallet.Badge("scade oggi", true), DocWallet.badge(doc(1, "A", today), today))
        assertEquals(DocWallet.Badge("tra 40 giorni", true), DocWallet.badge(doc(1, "A", today.plusDays(40)), today))
        assertEquals(DocWallet.Badge("tra 2 mesi", true), DocWallet.badge(doc(1, "A", today.plusDays(80)), today))
        assertEquals(DocWallet.Badge("2029", false), DocWallet.badge(doc(1, "A", LocalDate.of(2029, 6, 1)), today))
    }

    @Test fun rigaInAlto() {
        val docs = listOf(doc(1, "A", today.minusDays(3)), doc(2, "B", today.plusDays(10)), doc(3, "C", null))
        assertEquals("3 documenti · 1 in scadenza · 1 scaduto", DocWallet.line(docs, today))
        assertEquals("1 documento", DocWallet.line(listOf(doc(3, "C", null)), today))
    }

    @Test fun avvisoUnMesePrimaMaiNelPassato() {
        assertEquals(LocalDate.of(2027, 2, 16), DocumentsStore.remindDay(LocalDate.of(2027, 3, 16), today))
        assertEquals(today, DocumentsStore.remindDay(today.plusDays(10), today))
        assertEquals(today.minusDays(2), DocumentsStore.remindDay(today.minusDays(2), today))
    }

    @Test fun avvisoSalvatoERiletto() {
        val docs = listOf(doc(1, "Patente", today.plusDays(90)).copy(countdownId = 7L, remindId = 8L))
        assertEquals(docs, DocumentsStore.parse(DocumentsStore.serialize(docs)))
        // Diventate eventi (2026-12-08): gli id degli eventi restano, l'avviso resta acceso senza la data.
        val moved = listOf(docs[0].copy(countdownId = null, remindId = null, countdownEvent = 41L, remindEvent = 42L))
        assertEquals(moved, DocumentsStore.parse(DocumentsStore.serialize(moved)))
        assertTrue(moved[0].reminds)
    }
}
