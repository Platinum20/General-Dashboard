package com.platinum20.dashboard

import com.platinum20.dashboard.autofill.AutoFillRules
import com.platinum20.dashboard.autofill.Found
import com.platinum20.dashboard.autofill.Suggestion
import com.platinum20.dashboard.autofill.SuggestionState
import com.platinum20.dashboard.notes.NotesData
import com.platinum20.dashboard.notes.TaskItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class AutoFillRulesTest {
    private val now = LocalDateTime.of(2026, 10, 22, 10, 30)
    private val nowMs = 1_800_000_000_000L
    private val day = 24 * 3600_000L
    private val visita = Found.Deadline("Visita dal dentista", now.plusDays(3))
    private val bolletta = Found.Deadline("Bolletta luce", now.plusDays(10))

    @Test fun giaVistaNonTorna() {
        val seen = listOf(Suggestion(1, visita, "Gmail", nowMs, SuggestionState.DISMISSED))
        assertFalse(AutoFillRules.isNew(visita, seen, NotesData()))
        assertTrue(AutoFillRules.isNew(visita.copy(due = now.plusDays(4)), seen, NotesData()))
    }

    @Test fun promemoriaGiaPresente() {
        val d = Found.Deadline("Scadenza: bolletta luce", now.plusDays(5))
        val notes = NotesData(tasks = listOf(TaskItem(1, "scadenza: Bolletta luce")))
        assertFalse(AutoFillRules.isNew(d, emptyList(), notes))
    }

    @Test fun cosePassateNo() {
        assertFalse(AutoFillRules.isFresh(Found.Deadline("Visita", now.minusDays(1)), now.minusDays(20), now))
        assertTrue(AutoFillRules.isFresh(Found.Deadline("Visita", now.plusDays(1)), now.minusDays(20), now))
    }

    @Test fun inOggi() {
        val list = listOf(
            Suggestion(1, visita, "Gmail", nowMs - 2 * day, SuggestionState.PENDING),
            Suggestion(2, bolletta, "Enel", nowMs - 1000, SuggestionState.ADDED, ref = 9, auto = true),
            Suggestion(3, bolletta.copy(title = "X1"), "Enel", nowMs - 2 * day, SuggestionState.ADDED, ref = 9, auto = true),
            Suggestion(4, bolletta.copy(title = "X2"), "Enel", nowMs, SuggestionState.DISMISSED),
        )
        assertEquals(listOf(2L, 1L), AutoFillRules.visible(list, nowMs).map { it.id })
    }

    @Test fun pulizia() {
        val list = listOf(
            Suggestion(1, visita, "Gmail", nowMs - 90 * day, SuggestionState.DISMISSED),
            Suggestion(2, bolletta, "Enel", nowMs - 90 * day, SuggestionState.PENDING),
        )
        assertEquals(listOf(2L), AutoFillRules.prune(list, nowMs).map { it.id })
    }

    @Test fun pubblicitaDaTogliere() {
        assertTrue(AutoFillRules.isAd(Suggestion(1, Found.Deadline("Il Black Friday è quasi arrivato", now.plusDays(3)), "Gmail", nowMs)))
        assertTrue(AutoFillRules.isAd(Suggestion(2, Found.Deadline("Antonio", now.plusDays(3)), "Revolut", nowMs)))
        assertFalse(AutoFillRules.isAd(Suggestion(3, visita, "Gmail", nowMs)))
    }

    @Test fun aspettanoConferma() {
        val list = listOf(
            Suggestion(1, visita, "Gmail", nowMs - 1000, SuggestionState.PENDING),
            Suggestion(2, Found.Deadline("Passata", now.minusDays(1)), "Gmail", nowMs, SuggestionState.PENDING),
            Suggestion(3, visita, "Gmail", nowMs, SuggestionState.ADDED),
            Suggestion(4, Found.Deadline("Nuova", now.plusDays(1)), "Gmail", nowMs, SuggestionState.PENDING),
        )
        assertEquals(listOf(4L, 1L), AutoFillRules.waiting(list, now).map { it.id })
    }
}
