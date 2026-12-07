package com.platinum20.dashboard

import com.platinum20.dashboard.today.DayWords
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class DayWordsTest {
    private val today = LocalDate.of(2026, 12, 7) // lunedì

    @Test fun paroleVicine() {
        assertEquals("oggi", DayWords.day(today, today))
        assertEquals("domani", DayWords.day(today.plusDays(1), today))
        assertEquals("ieri", DayWords.day(today.minusDays(1), today))
    }

    @Test fun entroLaSettimanaIlNome() {
        assertEquals("giovedì", DayWords.day(today.plusDays(3), today))
        assertEquals("venerdì", DayWords.day(today.minusDays(3), today))
    }

    @Test fun piuInLaGiornoEMese() {
        assertEquals("20 dic", DayWords.day(today.plusDays(13), today))
        assertEquals("3 gen 2027", DayWords.day(LocalDate.of(2027, 1, 3), today))
    }

    @Test fun oraSenzaZero() = assertEquals("domani alle 9:30", DayWords.at(LocalDateTime.of(2026, 12, 8, 9, 30), today))
}

class NoteMarksOutTest {
    @Test fun condivisioneSenzaEmoji() {
        val text = com.platinum20.dashboard.share.ShareTexts.note("Viaggio\n[📄 Weekend a Napoli](nota:3)\nfine")
        assertEquals(false, text.contains("📄"))
        assertEquals(true, text.contains("Weekend a Napoli"))
    }
}
