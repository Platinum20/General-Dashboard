package com.platinum20.dashboard

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.platinum20.dashboard.media.MediaHistory
import com.platinum20.dashboard.media.Resume
import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.ResumeKind
import com.platinum20.dashboard.media.VideoEntry
import com.platinum20.dashboard.media.youtube.player.YtResolver
import com.platinum20.dashboard.today.BriefKind
import com.platinum20.dashboard.today.Briefing
import com.platinum20.dashboard.today.HomeResume
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ResumeTest {
    private val hour = 60 * 60 * 1000L
    private val now = 1_800_000_000_000L

    private fun yt(id: String, at: Long, pos: Long = 0, dur: Long = 0) =
        ResumeItem(ResumeKind.YOUTUBE, id, "Video $id", "Canale", positionMs = pos, durationMs = dur, at = at)

    private fun radio(at: Long) = ResumeItem(ResumeKind.RADIO, "r1", "Radio Deejay", "Radio", at = at)

    @Test
    fun ilPiuRecenteVince() {
        val video = ResumeItem.fromVideo(VideoEntry("content://v/1", "Vacanze", 60_000, 600_000, openedAt = now - 3 * hour))
        val list = Resume.pick(listOf(radio(now - hour), video, yt("aaaaaaaaaaa", now - 2 * hour, 30_000, 900_000)))
        assertEquals(listOf(ResumeKind.RADIO, ResumeKind.YOUTUBE, ResumeKind.VIDEO), list.map { it.kind })
    }

    @Test
    fun videoFinitoEDoppioniEsclusi() {
        val finished = yt("bbbbbbbbbbb", now, 870_000, 900_000)
        val list = Resume.pick(listOf(finished, yt("ccccccccccc", now - 1), yt("ccccccccccc", now - 5 * hour)))
        assertEquals(listOf("ccccccccccc"), list.map { it.key })
        assertEquals(now - 1, list.single().at)
    }

    @Test
    fun riprendiEIlUltimoRiprodottoDelleUltime24Ore() {
        // Fuori dalle 24 ore: niente.
        assertNull(Resume.forAdesso(listOf(yt("aaaaaaaaaaa", now - 25 * hour, 30_000, 900_000)), now))
        // La radio e la lettura contano come un video: vince la più recente, di qualunque tipo.
        val half = yt("aaaaaaaaaaa", now - 2 * hour, 750_000, 2_700_000)
        assertEquals(ResumeKind.RADIO, Resume.forAdesso(listOf(radio(now - hour), half), now)?.kind)
        val reading = ResumeItem(ResumeKind.READING, "lettura-1", "Una notizia", "Notizia", positionMs = 5_000, durationMs = 60_000, at = now - 10)
        assertEquals(reading, Resume.forAdesso(listOf(radio(now - hour), half, reading), now))
        // Finito: resta l'ultimo, ma riparte da capo.
        val finished = yt("bbbbbbbbbbb", now - 5, 890_000, 900_000)
        assertEquals(0L, Resume.forAdesso(listOf(half, finished), now)?.positionMs)
    }

    @Test
    fun etichetteELink() {
        assertEquals("12:30 di 45:00", Resume.progressLabel(yt("a", now, 750_000, 2_700_000)))
        assertEquals("1:02:03 di 2:00:00", Resume.progressLabel(yt("a", now, 3_723_000, 7_200_000)))
        assertEquals("", Resume.progressLabel(radio(now)))
        assertEquals("https://www.youtube.com/watch?v=aaaaaaaaaaa&t=750s", Resume.youtubeLink(yt("aaaaaaaaaaa", now, 750_000, 2_700_000)))
        assertEquals("https://www.youtube.com/watch?v=aaaaaaaaaaa", Resume.youtubeLink(yt("aaaaaaaaaaa", now)))
    }

    @Test
    fun secondoDiPartenzaDalLink() {
        assertEquals(750, YtResolver.startSeconds("https://www.youtube.com/watch?v=aaaaaaaaaaa&t=750s"))
        assertEquals(90, YtResolver.startSeconds("https://youtu.be/aaaaaaaaaaa?t=90"))
        assertEquals(90, YtResolver.startSeconds("https://www.youtube.com/watch?v=aaaaaaaaaaa&t=1m30s"))
        assertEquals(3723, YtResolver.startSeconds("https://www.youtube.com/watch?v=aaaaaaaaaaa&t=1h2m3s"))
        assertEquals(0, YtResolver.startSeconds("https://www.youtube.com/watch?v=aaaaaaaaaaa"))
    }

    @Test
    fun cardRiprendiFuoriDaAdesso() {
        val at = LocalDateTime.of(2026, 10, 22, 10, 0)
        val nowMs = at.toInstant(ZoneOffset.UTC).toEpochMilli()
        val item = yt("aaaaaaaaaaa", nowMs - hour, 750_000, 2_700_000)
        // "Adesso" non parla più di media: resta per orari e scadenze.
        val lines = Briefing.build(at, null, emptyList(), null, emptyList(), zone = ZoneOffset.UTC)
        assertTrue(lines.none { it.text.startsWith("Riprendi") })
        assertEquals(item, HomeResume.pick(listOf(item), nowMs, somethingPlaying = false))
        assertEquals(null, HomeResume.pick(listOf(item), nowMs, somethingPlaying = true))
        assertTrue(HomeResume.detail(item).startsWith("mancano 33 min"))
    }

    @Test
    fun tantiBraniSpotifyNonTolgonoIVideoYouTube() {
        val songs = List(40) { ResumeItem(ResumeKind.SPOTIFY, "spotify:track:$it", "Brano $it", at = now - it) }
        val video = yt("bbbbbbbbbbb", now - hour, 60_000, 900_000)
        val kept = MediaHistory.trim(songs + video)
        assertEquals(MediaHistory.PER_KIND, kept.count { it.kind == ResumeKind.SPOTIFY })
        assertTrue(video in kept)
        assertEquals(video, Resume.pick(kept).first { it.kind == ResumeKind.YOUTUBE })
    }
}
