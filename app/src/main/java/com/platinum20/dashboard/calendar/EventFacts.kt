package com.platinum20.dashboard.calendar

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

/**
 * Le cose che un evento del telefono sa di sé e che la riga in Agenda dice in poche parole (scelte del
 * 1 dicembre 2026): si ripete, con chi, l'avviso, online, l'anniversario. Logica pura, per i test.
 */
object EventFacts {

    /** Un invitato letto dal calendario: nome, mail, se è una sala e se ha detto di no. */
    data class Guest(val name: String, val email: String, val resource: Boolean = false, val declined: Boolean = false)

    /**
     * I nomi di chi c'è con me ("Marco", "Sara"): senza di me ([owner] = l'account del calendario), senza sale
     * e senza chi ha rifiutato. Il nome di battesimo, o la mail prima del punto se il nome manca.
     */
    fun guestNames(owner: String, guests: List<Guest>): List<String> = guests
        .filter { !it.resource && !it.declined && !it.email.equals(owner, ignoreCase = true) }
        .filterNot { it.email.endsWith("calendar.google.com", ignoreCase = true) }
        .mapNotNull { g ->
            val name = g.name.trim().takeIf { it.isNotEmpty() && '@' !in it }?.substringBefore(' ')
                ?: g.email.substringBefore('@').substringBefore('.').takeIf { it.isNotEmpty() }
            name?.replaceFirstChar { it.uppercase() }
        }
        .distinct()

    /** "con Marco", "con Marco e Sara", "con Marco, Sara e altri 2"; null senza nessuno. */
    fun withLine(names: List<String>): String? = when {
        names.isEmpty() -> null
        names.size == 1 -> "con ${names[0]}"
        names.size <= 3 -> "con " + names.dropLast(1).joinToString(", ") + " e " + names.last()
        else -> "con ${names[0]}, ${names[1]} e altri ${names.size - 2}"
    }

    /** "avviso 30 min prima": il primo avviso che arriva (quello più lontano dall'inizio); null senza avvisi. */
    fun alertLine(minutes: List<Int>): String? {
        val m = minutes.filter { it >= 0 }.maxOrNull() ?: return null
        val text = when {
            m == 0 -> "all'inizio"
            m % 1440 == 0 -> (m / 1440).let { if (it == 1) "1 giorno prima" else "$it giorni prima" }
            m % 60 == 0 -> "${m / 60} h prima"
            m > 60 -> "${m / 60} h ${m % 60} min prima"
            else -> "$m min prima"
        }
        return "avviso $text"
    }

    /**
     * "↻ ogni lunedì", "↻ ogni giorno", "↻ ogni 2 settimane": come torna un evento, dalla sua regola.
     * Ogni anno non si scrive qui: lo dice l'anniversario ([anniversary]). Null se non si ripete.
     */
    fun repeatLine(rrule: String, begin: Long, allDay: Boolean, zone: ZoneId): String? {
        if (rrule.isBlank()) return null
        val parts = rrule.uppercase().split(';').associate { it.substringBefore('=') to it.substringAfter('=', "") }
        val every = parts["INTERVAL"]?.toIntOrNull()?.takeIf { it > 1 }
        val text = when (parts["FREQ"]) {
            "DAILY" -> if (every == null) "ogni giorno" else "ogni $every giorni"
            "WEEKLY" -> {
                val days = parts["BYDAY"]?.split(',')?.mapNotNull { day(it.takeLast(2)) }.orEmpty()
                    .ifEmpty { listOf(Instant.ofEpochMilli(begin).atZone(if (allDay) ZoneOffset.UTC else zone).dayOfWeek) }
                when {
                    every != null -> "ogni $every settimane"
                    days.size == 7 -> "ogni giorno"
                    days.size == 5 && days.none { it == DayOfWeek.SATURDAY || it == DayOfWeek.SUNDAY } -> "dal lunedì al venerdì"
                    days.size == 1 -> "ogni " + days[0].getDisplayName(TextStyle.FULL, Locale.ITALIAN)
                    else -> "ogni " + days.sorted().joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.ITALIAN).trimEnd('.') }
                }
            }
            "MONTHLY" -> if (every == null) "ogni mese" else "ogni $every mesi"
            "YEARLY" -> return null
            else -> return null
        }
        return "↻ $text"
    }

    private fun day(code: String): DayOfWeek? = when (code) {
        "MO" -> DayOfWeek.MONDAY
        "TU" -> DayOfWeek.TUESDAY
        "WE" -> DayOfWeek.WEDNESDAY
        "TH" -> DayOfWeek.THURSDAY
        "FR" -> DayOfWeek.FRIDAY
        "SA" -> DayOfWeek.SATURDAY
        "SU" -> DayOfWeek.SUNDAY
        else -> null
    }

    /**
     * Un evento che torna ogni anno dice quanti anni sono: "5° anniversario", per un compleanno "compie 34 anni".
     * Si conta dal primo giorno della serie ([firstBegin]); null se è il primo anno o la data non è credibile.
     */
    fun anniversary(title: String, rrule: String, firstBegin: Long, begin: Long, allDay: Boolean, zone: ZoneId): String? {
        if (firstBegin == 0L || !rrule.uppercase().contains("FREQ=YEARLY")) return null
        if (rrule.uppercase().contains("INTERVAL=") && !rrule.uppercase().contains("INTERVAL=1")) return null
        val z = if (allDay) ZoneOffset.UTC else zone
        val years = Instant.ofEpochMilli(begin).atZone(z).year - Instant.ofEpochMilli(firstBegin).atZone(z).year
        // Da 2 in su, come per le vecchie date: una serie cominciata l'anno scorso di solito non sa l'anno vero
        // (un compleanno salvato senza anno «compieva 1 anni»). L'anno si scrive nella pagina dell'evento.
        if (years !in 2..120) return null
        return when {
            isMine(title) -> "compi $years anni"
            birthday.containsMatchIn(title) -> "compie $years anni"
            else -> "$years° anniversario"
        }
    }

    /** Un compleanno o un anniversario: tutto il giorno e ogni anno. Nella sua pagina si scrive l'anno vero. */
    fun isYearly(rrule: String, allDay: Boolean): Boolean = allDay && rrule.uppercase().contains("FREQ=YEARLY")

    /**
     * Il proprio compleanno: Google lo mette come «Buon compleanno!» (Antonio, 2026-12-07: "si riferisce a me,
     * quindi compi, non compie"); anche «il mio compleanno».
     */
    fun isMine(title: String): Boolean = mine.containsMatchIn(title.trim())

    private val mine = Regex("^(?:buon compleanno|happy birthday)\\b|\\b(?:mio compleanno|my birthday)\\b", RegexOption.IGNORE_CASE)

    /** Un compleanno (non un anniversario), dal titolo: cambia le parole della riga dell'anno. */
    fun isBirthday(title: String): Boolean = birthday.containsMatchIn(title)

    /** L'anno vero della serie, se si sa: almeno due anni prima di [begin] (vedi [anniversary]). */
    fun knownYear(firstBegin: Long, begin: Long): Int? {
        if (firstBegin == 0L) return null
        val first = Instant.ofEpochMilli(firstBegin).atZone(ZoneOffset.UTC).year
        return first.takeIf { it <= Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).year - 2 }
    }

    /** L'anno scritto nella pagina: 4 cifre, non nel futuro e non prima del 1900; null se non va. */
    fun parseYear(text: String, today: java.time.LocalDate): Int? =
        text.trim().takeIf { it.length == 4 }?.toIntOrNull()?.takeIf { it in 1900..today.year }

    /** La prossima volta (da [today] in poi) di una serie ogni anno di tutto il giorno, che parte da [firstBegin] (UTC). */
    fun nextYearly(firstBegin: Long, today: java.time.LocalDate): Long {
        val first = Instant.ofEpochMilli(firstBegin).atZone(ZoneOffset.UTC).toLocalDate()
        var day = first.withYear(today.year)
        if (day.isBefore(today)) day = first.withYear(today.year + 1)
        if (day.isBefore(first)) day = first
        return day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    /** Il nuovo inizio della serie (tutto il giorno, UTC): stesso giorno e mese, nell'anno [year]. */
    fun startInYear(firstBegin: Long, year: Int): Long =
        Instant.ofEpochMilli(firstBegin).atZone(ZoneOffset.UTC).toLocalDate().withYear(year)
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private val birthday = Regex("compleanno|birthday|\\bcompie\\b", RegexOption.IGNORE_CASE)

    /**
     * La riga di una festività: le feste di Google scrivono «Festività pubblica» o «Ricorrenza» nella descrizione, a
     * volte dopo una riga vuota (Antonio, 2026-12-07). Null per ogni altro evento.
     */
    fun holiday(description: String): String? =
        description.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }?.takeIf { holidayWords.containsMatchIn(it) }

    private val holidayWords = Regex("^(festività|ricorrenza|public holiday|observance)", RegexOption.IGNORE_CASE)

    /** Una videochiamata: il link di Meet, Zoom, Teams, Webex o Jitsi nel luogo o nelle note. */
    fun isOnline(location: String, description: String): Boolean =
        meeting.containsMatchIn(location) || meeting.containsMatchIn(description)

    /** Il luogo è solo il link della chiamata: al suo posto si scrive "online". */
    fun placeIsLink(location: String): Boolean {
        val l = location.trim()
        return l.isEmpty() || meeting.containsMatchIn(l) || l.startsWith("http", ignoreCase = true)
    }

    private val meeting = Regex(
        "meet\\.google\\.com|zoom\\.us/|teams\\.microsoft\\.com|teams\\.live\\.com|webex\\.com|meet\\.jit\\.si|whereby\\.com|skype\\.com",
        RegexOption.IGNORE_CASE,
    )
}
