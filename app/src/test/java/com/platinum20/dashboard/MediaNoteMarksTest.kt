package com.platinum20.dashboard

import com.platinum20.dashboard.mail.MailMarks
import com.platinum20.dashboard.mail.MailMessage
import com.platinum20.dashboard.media.spotify.SpMarks
import com.platinum20.dashboard.news.NewsItem
import com.platinum20.dashboard.news.NewsMarks
import com.platinum20.dashboard.news.NewsSource
import com.platinum20.dashboard.notes.NoteOrigin
import com.platinum20.dashboard.search.SearchRecents
import com.platinum20.dashboard.ui.screens.MediaMarks
import com.platinum20.dashboard.ui.screens.MediaType
import com.platinum20.dashboard.ui.screens.QueueLook
import com.platinum20.dashboard.ui.screens.exactTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** Versione unica di Media, News, Note, posta e Cerca (scelte del 1 dicembre): i segni puri. */
class MediaNoteMarksTest {
    private val today = LocalDate.of(2026, 12, 2)
    private val zone = ZoneId.of("Europe/Rome")
    private fun ms(d: LocalDate, h: Int = 9) = d.atTime(h, 0).atZone(zone).toInstant().toEpochMilli()
    private val ansa = NewsSource("ansa", "ANSA", "")
    private fun news(title: String, link: String) = NewsItem(title, link, "", null, null, ansa)

    @Test fun notizie() {
        val sport = news("Inter, tre punti a Bari", "https://www.ansa.it/sito/notizie/sport/calcio/2026/12/02/inter_123.html")
        assertEquals(listOf("Sport", "⌖ Bari"), NewsMarks.words(sport))
        assertTrue(NewsMarks.live(news("Manovra, la diretta dal Senato", "https://x.it/a/b-1")))
        assertFalse(NewsMarks.live(sport))
        assertEquals(listOf("Opinione", "salvata"), NewsMarks.words(news("Il punto", "https://www.open.online/opinioni/2026/12/il-punto"), saved = true))
        assertTrue(NewsMarks.video(news("VIDEO Il crollo", "https://www.fanpage.it/attualita/il-crollo/")))
    }

    @Test fun spotify() {
        assertEquals("Salmo · E", SpMarks.track("Salmo", true))
        assertEquals("Salmo", SpMarks.track("Salmo", false))
        assertEquals("tua", SpMarks.owner("Antonio", "abc", "Antonio", "abc"))
        assertEquals("Spotify", SpMarks.owner("Spotify", "spotify", "Antonio", "abc"))
        assertEquals("uscito venerdì", SpMarks.released("2026-11-27", today))
        assertEquals("uscito ieri", SpMarks.released("2026-12-01", today))
        assertEquals("uscito il 10 nov", SpMarks.released("2026-11-10", today))
        assertEquals("2019", SpMarks.released("2019-05-01", today))
    }

    @Test fun visto() {
        assertTrue(MediaMarks.seen(590_000, 600_000))
        assertFalse(MediaMarks.seen(100_000, 600_000))
        assertEquals("✓ visto", MediaMarks.seenLabel(MediaType.VIDEO))
        assertEquals("✓ sentito", MediaMarks.seenLabel(MediaType.PODCAST))
        assertEquals("5 dopo · 1 h 12 min", QueueLook.count(5, 72 * 60_000L))
        assertEquals("1 dopo", QueueLook.count(1, 30_000))
        assertNull(QueueLook.count(0, 1000))
    }

    private fun mail(subject: String, snippet: String = "", at: Long = 0) = MailMessage("i$at", "Enel", "a@b.it", subject, snippet, at, emptySet(), "")

    @Test fun posta() {
        assertEquals("scade il 15", MailMarks.due("Bolletta: da pagare entro il 15", today))
        assertEquals("scade il 10 gen", MailMarks.due("Scadenza 10/01", today))
        assertNull(MailMarks.due("scade il 1", today))
        assertNull(MailMarks.due("Ciao, come va", today))
        val t = MailMarks.threads(listOf(mail("Prenotazione", at = 1), mail("Re: Prenotazione", at = 3), mail("Altro", at = 2)))
        assertEquals(2, t.size)
        assertEquals(2, t[0].second)
        assertEquals("Re: Prenotazione", t[0].first.subject)
        assertEquals("Il ritiro è domani", MailMarks.firstLine(mail("Ordine", "Il ritiro è domani")))
        assertTrue(MailMarks.parcel(mail("Spedito", "codice NL123456789"), listOf("NL123456789")))
    }

    @Test fun note() {
        assertEquals("da ANSA", NoteOrigin.from("Titolo\nhttps://www.ansa.it/sito/a.html"))
        assertEquals("dal video", NoteOrigin.from("[▶ 6:52](https://youtu.be/abc)"))
        assertNull(NoteOrigin.from("niente link"))
        assertEquals("appunti dell'evento", NoteOrigin.about("ev:12@2026-12-02"))
        assertEquals("3 versioni", NoteOrigin.versions(3))
        assertNull(NoteOrigin.versions(0))
    }

    @Test fun cerca() {
        assertEquals("oggi", SearchRecents.dayLabel(ms(today), today, zone))
        assertEquals("ieri", SearchRecents.dayLabel(ms(today.minusDays(1)), today, zone))
        assertEquals("domani", SearchRecents.dayLabel(ms(today.plusDays(1)), today, zone))
        assertEquals("sabato", SearchRecents.dayLabel(ms(LocalDate.of(2026, 12, 5)), today, zone))
        assertEquals("venerdì", SearchRecents.dayLabel(ms(LocalDate.of(2026, 11, 27)), today, zone))
        assertEquals("3 nov", SearchRecents.dayLabel(ms(LocalDate.of(2026, 11, 3)), today, zone))
        assertEquals("aperto ieri", SearchRecents.openedLabel(ms(today.minusDays(1)), today, zone))
        assertNull(SearchRecents.openedLabel(ms(today.minusDays(20)), today, zone))
        assertEquals("oggi alle 20:58", exactTime(today.atTime(20, 58).atZone(zone).toInstant().toEpochMilli(), today, zone))
    }
}
