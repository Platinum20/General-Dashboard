package com.platinum20.dashboard

import com.platinum20.dashboard.calendar.EventFacts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class AnnoDelCompleannoTest {
    private val zone = ZoneId.of("Europe/Rome")
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    @Test
    fun senzaLAnnoVeroNonDiceUnAnno() {
        // Il compleanno di Sara salvato senza anno: la serie parte dal 2027, nel 2028 non «compie 1 anni».
        assertNull(EventFacts.anniversary("Compleanno di Sara", "FREQ=YEARLY", day(2027, 3, 9), day(2028, 3, 9), true, zone))
        assertNull(EventFacts.anniversary("Anniversario con Sara", "FREQ=YEARLY", day(2027, 1, 1), day(2028, 1, 1), true, zone))
        assertNull(EventFacts.knownYear(day(2027, 3, 9), day(2028, 3, 9)))
    }

    @Test
    fun ilMioCompleannoDiceCompi() {
        assertEquals("compi 29 anni", EventFacts.anniversary("Buon compleanno!", "FREQ=YEARLY", day(1999, 1, 29), day(2028, 1, 29), true, zone))
        assertEquals("compie 31 anni", EventFacts.anniversary("Compleanno di Sara", "FREQ=YEARLY", day(1997, 3, 9), day(2028, 3, 9), true, zone))
        assertTrue(EventFacts.isMine("Il mio compleanno"))
        assertFalse(EventFacts.isMine("Compleanno di Sara"))
    }

    @Test
    fun lAnnoScrittoSpostaLInizioDellaSerie() {
        val today = LocalDate.of(2026, 12, 7)
        assertEquals(1997, EventFacts.parseYear(" 1997 ", today))
        assertNull(EventFacts.parseYear("97", today))
        assertNull(EventFacts.parseYear("2030", today))
        assertEquals(day(1997, 3, 9), EventFacts.startInYear(day(2027, 3, 9), 1997))
        // Il 29 febbraio in un anno non bisestile diventa il 28.
        assertEquals(day(1999, 2, 28), EventFacts.startInYear(day(2028, 2, 29), 1999))
        assertEquals(1997, EventFacts.knownYear(day(1997, 3, 9), day(2028, 3, 9)))
        assertTrue(EventFacts.isYearly("FREQ=YEARLY", true))
        assertFalse(EventFacts.isYearly("FREQ=YEARLY", false))
    }

    @Test
    fun apertoSenzaVoltaMostraLaProssima() {
        val today = java.time.LocalDate.of(2026, 12, 16)
        // Nato il 26 dicembre 1990: la prossima è quest'anno; nato il 9 marzo: l'anno prossimo; oggi resta oggi.
        assertEquals(day(2026, 12, 26), EventFacts.nextYearly(day(1990, 12, 26), today))
        assertEquals(day(2027, 3, 9), EventFacts.nextYearly(day(1997, 3, 9), today))
        assertEquals(day(2026, 12, 16), EventFacts.nextYearly(day(1980, 12, 16), today))
        // Una serie che parte più avanti non si mostra prima del suo inizio.
        assertEquals(day(2027, 1, 5), EventFacts.nextYearly(day(2027, 1, 5), today))
    }

    @Test
    fun lAnnoScrittoInCanvasContaGliAnni() {
        val zone = ZoneId.of("Europe/Rome")
        // Il calendario dice che la serie parte nel 2025 (Google rimette la sua data): conta l'anno scritto, 1965.
        val first = com.platinum20.dashboard.calendar.BirthYears.firstBegin(1965, day(2025, 12, 21))
        assertEquals(day(1965, 12, 21), first)
        assertEquals("compie 61 anni", EventFacts.anniversary("Compleanno di Papà", "FREQ=YEARLY", first, day(2026, 12, 21), true, zone))
        // Nati prima del 1970 (inizio con millisecondi negativi): l'anno si sa lo stesso.
        assertEquals(1965, EventFacts.knownYear(day(1965, 12, 21), day(2026, 12, 21)))
        // Senza anno scritto resta quello del calendario.
        assertEquals(day(2025, 12, 21), com.platinum20.dashboard.calendar.BirthYears.firstBegin(null, day(2025, 12, 21)))
    }

    @Test
    fun spostareLAnnoRiscriveTuttaLaSerie() {
        val v = com.platinum20.dashboard.calendar.EventEdits.seriesStartValues(day(1999, 3, 9), "FREQ=YEARLY", 24 * 3600_000L, true, zone)
        assertEquals(day(1999, 3, 9), v[android.provider.CalendarContract.Events.DTSTART])
        assertEquals("FREQ=YEARLY", v[android.provider.CalendarContract.Events.RRULE])
        assertEquals("P1D", v[android.provider.CalendarContract.Events.DURATION])
        assertTrue(v.containsKey(android.provider.CalendarContract.Events.DTEND))
        assertNull(v[android.provider.CalendarContract.Events.DTEND])
    }

    @Test
    fun laSerieTagliataSiRiconosce() {
        val e = com.platinum20.dashboard.calendar.EventEdits
        assertTrue(e.yearlyCut("FREQ=YEARLY", day(1999, 3, 9), day(1999, 3, 10)))
        assertFalse(e.yearlyCut("FREQ=YEARLY;COUNT=3", day(1999, 3, 9), day(2001, 3, 10)))
        assertFalse(e.yearlyCut("FREQ=WEEKLY", day(1999, 3, 9), day(1999, 3, 10)))
        assertFalse(e.yearlyCut("FREQ=YEARLY", day(1999, 3, 9), 0L))
        assertEquals(24 * 3600_000L, e.durationMs("P1D"))
        assertEquals(3600_000L, e.durationMs("P3600S"))
        assertEquals(3600_000L, e.durationMs("PT1H"))
        assertNull(e.durationMs(""))
    }
}
