package com.platinum20.dashboard.calendar

import android.provider.CalendarContract
import com.platinum20.dashboard.notes.Repeat
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Cosa si cambia dentro la pagina di un evento (scelta D, Antonio 2026-12-03: niente pagina Modifica).
 * Logica pura: il quando che si sposta, gli avvisi da scegliere, la ripetizione da scrivere, chi può cambiare cosa.
 */
object EventEdits {
    /** Il quando che si sta scegliendo nel fumetto: per tutto il giorno contano solo le date (fine = ultimo giorno). */
    data class When(val start: LocalDateTime, val end: LocalDateTime, val allDay: Boolean)

    /** Spostando l'inizio la durata resta la stessa (come prima nella pagina Modifica). */
    fun moveStart(w: When, start: LocalDateTime): When {
        val length = Duration.between(w.start, w.end).let { if (it.isNegative) Duration.ZERO else it }
        return w.copy(start = start, end = start.plus(length))
    }

    /** La fine prima dell'inizio non c'è: si sposta l'inizio indietro tenendo un'ora (o lo stesso giorno). */
    fun moveEnd(w: When, end: LocalDateTime): When = when {
        w.allDay && end.toLocalDate().isBefore(w.start.toLocalDate()) -> w.copy(start = end, end = end)
        !w.allDay && !end.isAfter(w.start) -> w.copy(start = end.minusHours(1), end = end)
        else -> w.copy(end = end)
    }

    /** Tutto il giorno acceso: restano le date. Spento: dalle 9 per un'ora, l'ultimo giorno resta quello. */
    fun allDay(w: When, on: Boolean): When = when {
        on == w.allDay -> w
        on -> When(w.start.toLocalDate().atStartOfDay(), w.end.toLocalDate().atStartOfDay(), true)
        else -> w.start.toLocalDate().atTime(9, 0).let { s ->
            val last = w.end.toLocalDate()
            When(s, if (last.isAfter(s.toLocalDate())) last.atTime(10, 0) else s.plusHours(1), false)
        }
    }

    /** Un avviso nel fumetto: minuti prima dell'inizio e il nome corto del chip. */
    data class Alarm(val minutes: Int, val label: String)

    /**
     * Gli avvisi che si scelgono. Per tutto il giorno l'inizio è mezzanotte: "il giorno prima alle 9" = 15 ore prima,
     * "due giorni prima alle 9" = 39 ore prima.
     */
    fun alarms(allDay: Boolean): List<Alarm> = if (allDay) {
        listOf(Alarm(15 * 60, "Il giorno prima"), Alarm(39 * 60, "Due giorni prima"))
    } else {
        listOf(Alarm(0, "All'inizio"), Alarm(10, "10 min"), Alarm(30, "30 min"), Alarm(60, "1 ora"), Alarm(24 * 60, "Il giorno prima"))
    }

    /** La riga dell'avviso di un evento di tutto il giorno: "il giorno prima alle 9", non "15 ore prima". */
    fun alarmLine(minutes: List<Int>, allDay: Boolean): String {
        val list = minutes.filter { it >= 0 }.distinct().sorted()
        if (!allDay || list.isEmpty()) return com.platinum20.dashboard.notes.WhenText.alert(minutes)
        return "Avviso " + list.joinToString(" e ") { m ->
            if (m == 0) return@joinToString "il giorno stesso"
            val days = (m + 24 * 60 - 1) / (24 * 60)
            val hour = (days * 24 * 60 - m) / 60
            val day = when (days) { 0 -> "il giorno stesso"; 1 -> "il giorno prima"; 2 -> "due giorni prima"; else -> "$days giorni prima" }
            if ((days * 24 * 60 - m) % 60 == 0) "$day alle $hour" else day
        }
    }

    /**
     * Un invito di un'altra persona: l'organizzatore non è il padrone del calendario. Titolo, ora e luogo
     * li decide chi invita (Google rimette i suoi); restano nostri avviso e appunti.
     */
    fun invited(organizer: String, owner: String): Boolean =
        organizer.isNotBlank() && owner.isNotBlank() && !organizer.trim().equals(owner.trim(), ignoreCase = true)

    /** La ripetizione di adesso letta dalla regola; null se non si ripete o se è una regola che non sappiamo dire. */
    fun repeatOf(rrule: String): Repeat? {
        if (rrule.isBlank()) return null
        val parts = rrule.split(';')
        if (parts.any { it.startsWith("INTERVAL=") && it != "INTERVAL=1" }) return null
        return when (parts.firstOrNull { it.startsWith("FREQ=") }?.substringAfter('=')) {
            "DAILY" -> Repeat.DAILY
            "WEEKLY" -> Repeat.WEEKLY
            "MONTHLY" -> Repeat.MONTHLY
            "YEARLY" -> Repeat.YEARLY
            else -> null
        }
    }

    /** La regola da scrivere: il giorno della settimana e del mese li prende il calendario dall'inizio. */
    fun ruleOf(repeat: Repeat): String = "FREQ=" + repeat.name

    /**
     * I campi per cambiare la ripetizione. Con la regola il provider vuole DURATION e niente DTEND; senza, il contrario.
     * [begin]/[end] = la serie (o l'evento) come è adesso.
     */
    fun repeatValues(repeat: Repeat?, begin: Long, end: Long, allDay: Boolean): Map<String, Any?> {
        val length = (end - begin).coerceAtLeast(if (allDay) DAY_MS else 0L)
        return if (repeat == null) linkedMapOf(
            CalendarContract.Events.RRULE to null,
            CalendarContract.Events.DURATION to null,
            CalendarContract.Events.DTEND to begin + length,
        ) else linkedMapOf(
            CalendarContract.Events.RRULE to ruleOf(repeat),
            CalendarContract.Events.DTEND to null,
            CalendarContract.Events.DURATION to if (allDay) "P${length / DAY_MS}D" else "P${length / 1000}S",
        )
    }

    /**
     * I campi dell'orario come li vuole il provider: tutto il giorno in UTC a mezzanotte, la fine a mezzanotte
     * del giorno dopo l'ultimo; gli altri nel fuso del telefono.
     */
    fun whenValues(w: When, zone: ZoneId): Map<String, Any?> {
        val (begin, end) = millis(w, zone)
        return linkedMapOf(
            CalendarContract.Events.DTSTART to begin,
            CalendarContract.Events.DTEND to end,
            CalendarContract.Events.ALL_DAY to if (w.allDay) 1 else 0,
            CalendarContract.Events.EVENT_TIMEZONE to if (w.allDay) "UTC" else zone.id,
        )
    }

    /** Inizio e fine in millisecondi, come li scrive il calendario. */
    fun millis(w: When, zone: ZoneId): Pair<Long, Long> = if (w.allDay) {
        val first = w.start.toLocalDate()
        val last = w.end.toLocalDate().let { if (it.isBefore(first)) first else it }
        first.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() to last.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    } else {
        w.start.atZone(zone).toInstant().toEpochMilli() to w.end.atZone(zone).toInstant().toEpochMilli()
    }

    /**
     * "Solo questa volta": l'eccezione agganciata alla volta di [instance] (l'inizio originale di quella volta).
     * Il resto (titolo, luogo…) il provider lo copia dalla serie.
     */
    fun exceptionValues(instance: Long, w: When, zone: ZoneId): Map<String, Any?> {
        // Il provider non accetta la fine né ORIGINAL_ALL_DAY in un'eccezione (li prende dalla serie): vuole la durata.
        val (begin, end) = millis(w, zone)
        return linkedMapOf(
            CalendarContract.Events.ORIGINAL_INSTANCE_TIME to instance,
            CalendarContract.Events.DTSTART to begin,
            CalendarContract.Events.DURATION to durationOf(end - begin, w.allDay),
            CalendarContract.Events.ALL_DAY to if (w.allDay) 1 else 0,
            CalendarContract.Events.EVENT_TIMEZONE to if (w.allDay) "UTC" else zone.id,
        )
    }

    /**
     * "Tutte le volte": la serie si sposta come si è spostata questa volta. Si ragiona in giorni e ore
     * (non in millisecondi) così l'ora legale non fa slittare niente: stessi giorni in più o in meno,
     * la nuova ora del giorno, la nuova durata. La regola resta quella.
     * [seriesBegin] = l'inizio della serie, [instanceBegin] = l'inizio originale della volta toccata.
     */
    fun seriesValues(seriesBegin: Long, instanceBegin: Long, wasAllDay: Boolean, w: When, zone: ZoneId): Map<String, Any?> {
        val frame = if (wasAllDay) ZoneOffset.UTC else zone
        val series = Instant.ofEpochMilli(seriesBegin).atZone(frame).toLocalDate()
        val instance = Instant.ofEpochMilli(instanceBegin).atZone(frame).toLocalDate()
        val shift = java.time.temporal.ChronoUnit.DAYS.between(instance, w.start.toLocalDate())
        val day = series.plusDays(shift)
        val (begin, end) = millis(w, zone)
        val start = if (w.allDay) day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        else day.atTime(w.start.toLocalTime()).atZone(zone).toInstant().toEpochMilli()
        return linkedMapOf(
            CalendarContract.Events.DTSTART to start,
            CalendarContract.Events.DTEND to null,
            CalendarContract.Events.DURATION to durationOf(end - begin, w.allDay),
            CalendarContract.Events.ALL_DAY to if (w.allDay) 1 else 0,
            CalendarContract.Events.EVENT_TIMEZONE to if (w.allDay) "UTC" else zone.id,
        )
    }

    /** La durata scritta come la vuole il provider per una serie: giorni interi o secondi. */
    /**
     * I campi per spostare l'inizio di una serie (l'anno vero di un compleanno). Il provider ricalcola fin quando
     * si ripete solo dai campi scritti: senza regola e durata la serie finiva al primo anno e spariva
     * (Antonio, 1.744: "ho messo 1999 e l'evento è sparito").
     */
    fun seriesStartValues(start: Long, rrule: String, length: Long, allDay: Boolean, zone: ZoneId): Map<String, Any?> = linkedMapOf(
        CalendarContract.Events.DTSTART to start,
        CalendarContract.Events.RRULE to rrule,
        CalendarContract.Events.DURATION to durationOf(length, allDay),
        CalendarContract.Events.DTEND to null,
        CalendarContract.Events.ALL_DAY to if (allDay) 1 else 0,
        CalendarContract.Events.EVENT_TIMEZONE to if (allDay) "UTC" else zone.id,
    )

    fun durationOf(length: Long, allDay: Boolean): String =
        if (allDay) "P${(length / DAY_MS).coerceAtLeast(1)}D" else "P${length.coerceAtLeast(0) / 1000}S"

    /** Una serie ogni anno senza fine nella regola ma con un ultimo giorno: tagliata per sbaglio, da riscrivere. */
    fun yearlyCut(rrule: String, start: Long, lastDate: Long): Boolean {
        val r = rrule.uppercase()
        return r.contains("FREQ=YEARLY") && !r.contains("UNTIL=") && !r.contains("COUNT=") && lastDate in 1 until start + 400L * DAY_MS
    }

    /** La durata scritta nel calendario ("P1D", "P3600S", "PT1H", "P1W") in millisecondi; null se non si legge. */
    fun durationMs(text: String): Long? {
        val t = text.trim().uppercase()
        Regex("P(\\d+)S").matchEntire(t)?.let { return it.groupValues[1].toLong() * 1000 }
        Regex("P(\\d+)W").matchEntire(t)?.let { return it.groupValues[1].toLong() * 7 * DAY_MS }
        return runCatching { Duration.parse(t).toMillis() }.getOrNull()?.takeIf { it > 0 }
    }

    private const val DAY_MS = 24 * 60 * 60_000L
}
