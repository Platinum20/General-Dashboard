package com.platinum20.dashboard.capture

import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.QuickEventDraft
import com.platinum20.dashboard.notes.NotesSearch
import com.platinum20.dashboard.notes.QuickParse
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * «Come l'ultima volta» nel + (idea 11 dagli altri calendari, Samsung; Antonio 2026-12-08): scrivi «Barb» e sopra il
 * riquadro compaiono gli eventi passati con quel nome. Toccandone uno il nuovo evento prende titolo, luogo, durata e
 * avviso di quella volta; resta solo da dire il giorno. Funzioni pure, provate nei test.
 */
internal object LastTime {
    /** Al più quante proposte: il riquadro per scrivere resta il protagonista. */
    const val MAX = 2

    /** Quello che si copia da un evento passato. [time] = l'ora d'inizio di quella volta (null = tutto il giorno). */
    data class Template(
        val title: String,
        val location: String,
        val minutes: Long,
        val allDay: Boolean,
        val alert: Int?,
        val time: LocalTime?,
        val lastDay: LocalDate,
    )

    /** La parte del testo che è il nome (senza giorno e ora): «barbiere venerdì alle 15» → «barbiere». */
    fun core(text: String, now: LocalDateTime = LocalDateTime.now()): String =
        QuickParse.parse(text.trim(), now).text.trim()

    /**
     * Gli eventi passati che cominciano come quello che si scrive, uno per nome (il più recente), dal più recente.
     * Niente turni (arrivano da Creators Pro), viaggi e cose che si ripetono già da sole.
     */
    fun matches(
        events: Map<LocalDate, List<CalendarEvent>>,
        text: String,
        now: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Template> = lastEvents(events, text, now, zone).map { it.second }

    /** Come [matches], con l'evento di quella volta: nel + è la sua riga in «Già in Canvas» (una sola lista). */
    fun lastEvents(
        events: Map<LocalDate, List<CalendarEvent>>,
        text: String,
        now: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Pair<CalendarEvent, Template>> {
        val q = NotesSearch.normalize(core(text, now))
        if (q.length < 3) return emptyList()
        val nowMs = now.atZone(zone).toInstant().toEpochMilli()
        return events.values.asSequence().flatten()
            .filter { it.begin < nowMs && it.people == null && it.trip == null && it.rrule.isEmpty() && !it.cancelled }
            .filter { e -> NotesSearch.normalize(e.title).startsWith(q) }
            .sortedByDescending { it.begin }
            .distinctBy { NotesSearch.normalize(it.title) }
            .take(MAX)
            .map { it to template(it, zone) }
            .toList()
    }

    fun template(e: CalendarEvent, zone: ZoneId = ZoneId.systemDefault()): Template {
        val start = Instant.ofEpochMilli(e.begin).atZone(zone)
        val minutes = ((e.end - e.begin) / 60_000L).coerceAtLeast(0)
        return Template(
            title = e.title.trim(),
            location = e.location.trim(),
            minutes = if (e.allDay) 0 else minutes,
            allDay = e.allDay,
            alert = e.alertMinutes.minOrNull(),
            time = if (e.allDay) null else start.toLocalTime(),
            lastDay = start.toLocalDate(),
        )
    }

    /** Toccata la proposta: nel riquadro il nome intero, più giorno e ora se erano già scritti. */
    fun written(text: String, t: Template, now: LocalDateTime = LocalDateTime.now()): String {
        val typed = text.trim()
        // Le parole che non sono il nome (giorno e ora già scritti) restano, nel loro ordine.
        val name = NotesSearch.normalize(core(typed, now)).split(' ').filter { it.isNotEmpty() }.toMutableList()
        val rest = typed.split(' ').filter { it.isNotEmpty() }.filter { w -> !name.remove(NotesSearch.normalize(w)) }
        return (t.title + " " + rest.joinToString(" ")).trimEnd() + " "
    }

    /** La proposta vale ancora finché il riquadro comincia con il suo nome. */
    fun active(t: Template?, text: String): Template? =
        t?.takeIf { NotesSearch.normalize(text).startsWith(NotesSearch.normalize(t.title)) }

    /** Durata scritta a parole: allora vince su quella dell'ultima volta. */
    private val saidLength = Regex("(?<![\\p{L}\\d])(?:per |dalle|dall'|fino alle|tutto il giorno|tutta la giornata)", RegexOption.IGNORE_CASE)

    /**
     * L'evento da salvare: se nel testo non c'è l'ora vale quella dell'ultima volta; la durata è quella dell'ultima
     * volta, se non si è scritta. Il giorno resta quello scritto.
     */
    fun shape(draft: QuickEventDraft, text: String, t: Template, now: LocalDateTime = LocalDateTime.now()): QuickEventDraft {
        if (saidLength.containsMatchIn(text)) return draft
        if (t.allDay) {
            val day = draft.start.toLocalDate().atStartOfDay()
            return draft.copy(start = day, end = day, allDay = true)
        }
        val timed = QuickParse.parse(text.trim(), now).timed
        val start = if (timed && !draft.allDay) draft.start else draft.start.toLocalDate().atTime(t.time ?: LocalTime.of(9, 0))
        return draft.copy(start = start, end = start.plusMinutes(t.minutes.coerceAtLeast(15)), allDay = false)
    }

    /** La riga sotto il nome: «30 min · Via Roma 12 · avviso 1 h prima · l'ultima il 10 dic». */
    fun line(t: Template, today: LocalDate): String = listOfNotNull(
        if (t.allDay) "Tutto il giorno" else length(t.minutes),
        t.location.takeIf { it.isNotEmpty() },
        t.alert?.let { "avviso " + before(it) },
        "l'ultima " + whenLabel(t.lastDay, today),
    ).joinToString(" · ")

    fun length(minutes: Long): String = when {
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0L -> "${minutes / 60} h"
        else -> "${minutes / 60} h ${minutes % 60}"
    }

    fun before(minutes: Int): String = when {
        minutes == 0 -> "all'ora"
        minutes % 1440 == 0 -> if (minutes == 1440) "1 giorno prima" else "${minutes / 1440} giorni prima"
        minutes % 60 == 0 -> "${minutes / 60} h prima"
        else -> "$minutes min prima"
    }

    private val dayMonth = java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.ITALIAN)
    private val dayMonthYear = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ITALIAN)

    fun whenLabel(day: LocalDate, today: LocalDate): String = when (day) {
        today -> "oggi"
        today.minusDays(1) -> "ieri"
        else -> "il " + day.format(if (day.year == today.year) dayMonth else dayMonthYear)
    }
}
