package com.platinum20.dashboard

import com.platinum20.dashboard.notes.AppBlocks
import com.platinum20.dashboard.notes.Habit
import com.platinum20.dashboard.notes.NoteLines
import com.platinum20.dashboard.notes.NotesData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Pezzi dell'app dentro la nota (2026-12-08): abitudine, quanto manca. */
class AppBlocksTest {
    private val today = LocalDate.of(2026, 12, 8)

    @Test
    fun righeSiScrivonoESiRileggono() {
        val h = AppBlocks.habitLine(3)
        val c = AppBlocks.countLine(LocalDate.of(2026, 12, 20))
        val ct = AppBlocks.countLine(LocalDateTime.of(2026, 12, 20, 9, 0))
        listOf(h, c, ct, AppBlocks.habitLine()).forEach {
            assertEquals(it, NoteLines.Kind.APP, NoteLines.kindOf(it).first)
            assertTrue(NoteLines.parse(it).first().isBlock)
        }
        assertEquals(0L, AppBlocks.id(AppBlocks.habitLine()))
        assertEquals(AppBlocks.Type.HABIT, AppBlocks.type(h))
        assertEquals(3L, AppBlocks.id(h))
        assertEquals("[Quanto manca](manca:2026-12-20)", c)
        assertEquals(LocalDate.of(2026, 12, 20).atStartOfDay(), AppBlocks.target(c))
        assertEquals(LocalDateTime.of(2026, 12, 20, 9, 0), AppBlocks.target(ct))
        assertNull(AppBlocks.target(h))
        assertEquals(NoteLines.Kind.TEXT, NoteLines.kindOf("[Abitudine](https://x.it)").first)
    }

    @Test
    fun quantoManca() {
        val in12 = AppBlocks.count(LocalDate.of(2026, 12, 20).atTime(9, 0), today)
        assertEquals("12", in12.number)
        assertEquals("giorni", in12.word)
        assertFalse(in12.urgent)
        assertTrue(AppBlocks.count(today.plusDays(3).atStartOfDay(), today).urgent)
        assertEquals("giorno", AppBlocks.count(today.plusDays(1).atStartOfDay(), today).word)
        val oggi = AppBlocks.count(today.atTime(23, 0), today)
        assertEquals("Oggi", oggi.number)
        assertTrue(oggi.urgent)
        val fa = AppBlocks.count(today.minusDays(4).atStartOfDay(), today)
        assertEquals("4", fa.number)
        assertEquals("giorni fa", fa.word)
        assertTrue(fa.past)
        assertEquals("domenica 20 dicembre, 9:00", AppBlocks.countDetail(LocalDateTime.of(2026, 12, 20, 9, 0), today))
        assertEquals("domenica 20 dicembre", AppBlocks.countDetail(LocalDate.of(2026, 12, 20).atStartOfDay(), today))
        assertEquals("martedì 5 gennaio 2027", AppBlocks.countDetail(LocalDate.of(2027, 1, 5).atStartOfDay(), today))
    }

    @Test
    fun abitudineTrentaGiorni() {
        val done = (0L..3L).map { today.minusDays(it) }.toSet() + today.minusDays(10)
        val h = Habit(1, "Corsa", done)
        assertEquals("4 giorni di fila · 5 su 30 giorni", AppBlocks.habitLine(h, today))
        assertEquals(30, h.lastDays(today, AppBlocks.HABIT_DAYS).size)
        assertEquals("Niente serie · 0 su 30 giorni", AppBlocks.habitLine(Habit(2, "Acqua"), today))
        val weekly = Habit(3, "Palestra", setOf(today), perWeek = 3)
        assertEquals("1 su 3 questa settimana · 1 su 30 giorni", AppBlocks.habitLine(weekly, today))
    }

    @Test
    fun leggibileFuoriDallEditor() {
        val data = NotesData(habits = listOf(Habit(3, "Corsa")))
        assertEquals("Abitudine: Corsa", AppBlocks.readable(AppBlocks.habitLine(3), data, today))
        assertEquals("Quanto manca: 12 giorni (domenica 20 dicembre)", AppBlocks.readable(AppBlocks.countLine(LocalDate.of(2026, 12, 20)), data, today))
        assertNull(AppBlocks.readable("testo", data, today))
    }

    @Test
    fun iVecchiPacchiSpariscono() {
        // Il pacco è stato tolto dall'app (2026-12-14): le righe vecchie dei blocchi escono dalle note, il resto resta.
        assertEquals("Regali\n[ ] Cuffie\nfine", AppBlocks.withoutOldParcels("Regali\n[ ] Cuffie\n[Pacco](pacco:5)\nfine"))
        assertEquals("Regali\n", AppBlocks.withoutOldParcels("Regali\n[Pacco](pacco:0)"))
        assertEquals("[Abitudine](abitudine:3)", AppBlocks.withoutOldParcels("[Abitudine](abitudine:3)"))
        assertEquals("vedi [pacco](https://x.it)", AppBlocks.withoutOldParcels("vedi [pacco](https://x.it)"))
        assertNull(AppBlocks.type("[Pacco](pacco:5)"))
    }
}
