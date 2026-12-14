package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.calendar.CalendarEvent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Come si legge un evento, un turno o un viaggio nell'Agenda e nella sua pagina: l'orario di partenza e arrivo
 * ([tripStops]), lo stato, il luogo, si ripete, la riga di tutto il giorno.
 */

/** In cima a Prossimi giorni finché il calendario non è consentito: gli impegni stanno qui insieme al resto. */
@Composable
internal fun CalendarInvite(onAllow: () -> Unit, onLater: () -> Unit) {
    CanvasCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp)) {
            Text("Anche gli impegni del calendario", style = MaterialTheme.typography.titleMedium)
            Text(
                "Li metto qui, nel loro giorno",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                CanvasButton("Non ora", onLater)
                CanvasButton("Consenti", onAllow, primary = true)
            }
        }
    }
}

/** "A", "A e B", "A, B e C". */
internal fun andList(names: List<String>): String =
    if (names.size <= 1) names.joinToString() else names.dropLast(1).joinToString(", ") + " e " + names.last()

/**
 * Le righe del viaggio nella pagina del treno, senza la linea partenza/arrivo (Antonio, A, 2026-12-01):
 * da dove a dove (col giorno se arriva un altro giorno e il cambio), poi il biglietto. Ore, durata e
 * orari programmati stanno nel blocco colorato; il ritardo nella riga dell'ultimo rilevamento.
 */
internal fun trainPageRows(stops: TripStops, trip: com.platinum20.dashboard.calendar.Trip, platform: String? = null): List<String> = listOfNotNull(
    (if (trip.from == null) "Per ${stops.to}" else "${stops.from} → ${stops.to}") + trip.via.takeIf { it.isNotEmpty() }?.let { " · cambio a " + andList(it) }.orEmpty(),
    // Il biglietto su una riga ("Intercity 605 · Carrozza 7 · Posto 16A"), il binario o terminal e gate su una sua:
    // tutto insieme andava a capo (Antonio, 1.670).
    // Un regionale senza carrozza e posto: lo dice, così non si cerca un posto che non c'è (idea 62).
    com.platinum20.dashboard.calendar.Trips.ticketLine(trip.copy(terminal = null, gate = null))
        ?.let { if (DetailMarks.unreserved(trip)) "$it · senza posto" else it },
    listOfNotNull(platform?.let { "Binario $it" }, trip.terminal?.let { "Terminal $it" }, trip.gate?.let { "Gate $it" })
        .joinToString(" · ").ifEmpty { null },
)

/**
 * Un evento con inizio e fine sulla linea del tempo, come i treni (Antonio): in alto l'ora d'inizio e il nome
 * (per un treno la stazione di partenza), in basso l'ora di fine (per un treno l'arrivo), in mezzo quanto dura
 * con il treno o il luogo. Se finisce un altro giorno (notte), accanto alla fine c'è quel giorno.
 * [labels] = sulla pagina dell'evento, dove il nome c'è già: "Inizio" e "Fine" al posto del nome.
 * Null per gli eventi di tutto il giorno o senza durata: quelli restano una riga semplice.
 */
internal fun tripStops(
    event: CalendarEvent,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
    labels: Boolean = false,
    /** Il treno adesso (viaggio vivo, 1.467): ritardo e binario accanto alla durata; l'ultima lettura resta anche senza rete. */
    live: com.platinum20.dashboard.trips.TrainStatus? = event.trip?.let { com.platinum20.dashboard.trips.TrainLive.known(event.eventId) },
    /** Adesso, per dire quanto è vecchia la lettura del ritardo. */
    now: Long = System.currentTimeMillis(),
    /** Il treno del ritorno, sull'andata: "↩ ritorno dom 7" (idea 9, [returnTrips]). */
    back: String? = null,
): TripStops? {
    if (event.allDay || event.end <= event.begin) return null
    val trip = event.trip
    val hour = DateTimeFormatter.ofPattern("HH:mm")
    val from = Instant.ofEpochMilli(event.begin).atZone(zone)
    val to = Instant.ofEpochMilli(event.end).atZone(zone)
    val endDay = to.toLocalDate().takeIf { it != from.toLocalDate() }
        ?.let { com.platinum20.dashboard.today.Upcoming.dayLabel(it, today) }
    val duration = com.platinum20.dashboard.calendar.Trips.duration(event.begin, event.end)
    if (trip != null) {
        // Il ritardo sposta partenza e arrivo (2026-11-20): gli orari veri in arancio, i programmati barrati accanto.
        // Solo con un dato fresco; la durata resta quella del biglietto. Il giorno accanto segue l'orario spostato.
        val shift = com.platinum20.dashboard.trips.TrainLive.shiftMs(live)
        val leave = Instant.ofEpochMilli(event.begin + shift).atZone(zone)
        val arrive = Instant.ofEpochMilli(event.end + shift).atZone(zone)
        val leaveDay = leave.toLocalDate().takeIf { it != from.toLocalDate() }
            ?.let { com.platinum20.dashboard.today.Upcoming.dayLabel(it, today) }
        val arriveDay = arrive.toLocalDate().takeIf { it != from.toLocalDate() }
            ?.let { com.platinum20.dashboard.today.Upcoming.dayLabel(it, today) }
        val delayText = live?.takeIf { shift > 0 }?.let(com.platinum20.dashboard.trips.TrainLive::delayText)
        return TripStops(
        departAt = leave.format(hour),
        // Nel calendario da dove parte in alto e dove arriva in fondo: "Treno da Taranto" … "Arrivo a Pescara"
        // (Antonio, 1.475; il titolo resta "Treno per …" altrove). Sulla pagina del viaggio le due stazioni.
        from = (if (labels) trip.from ?: "Partenza" else trip.from?.let { "${trip.mode.noun} da $it" } ?: RowText.event(event)) +
            leaveDay?.let { " · $it" }.orEmpty(),
        arriveAt = arrive.format(hour),
        to = (if (labels) trip.to else "Arrivo a ${trip.to}") + arriveDay?.let { " · $it" }.orEmpty(),
        // In mezzo la durata, sotto treno, carrozza e posto (Antonio, 1.438).
        // Il binario sta sotto, a sinistra del treno (Antonio, 2026-11-21): qui solo il ritardo.
        // Il cambio, se il viaggio ha delle tratte (Antonio, 2026-11-30): "9 h 44 min · cambio a Bari Centrale".
        // Il ritardo subito dopo la durata, così non si taglia mai (arancio = attenzione); poi diretto o cambio e il
        // ritorno (idee 8, 9, 61). «in orario» solo prima di arrivare: a viaggio finito non dice più niente.
        middle = listOfNotNull(duration,
            live?.takeIf { !(it.delay == 0 && !it.cancelled && now >= event.end) }?.let(com.platinum20.dashboard.trips.TrainLive::delayText)
                ?.let { if (it == "In orario") "in orario" else it },
            // Una lettura vecchia lo dice (regola 4): gli orari restano quelli col ritardo, ma sai da quando.
            live?.takeIf { !com.platinum20.dashboard.trips.TrainLive.isFresh(it, now) }
                ?.let { "letto " + com.platinum20.dashboard.trips.TrainLive.ago(now - it.readAt) },
            changesLine(trip),
            back,
        ).joinToString(" · "),
        plannedDepart = from.format(hour).takeIf { shift > 0 },
        plannedArrive = to.format(hour).takeIf { shift > 0 },
        late = delayText,
        // Sotto treno, carrozza e posto.
        // La sigla del treno al posto del nome lungo: "IC 605 · Carrozza 7" (idea 60).
        below = com.platinum20.dashboard.calendar.Trips.ticketLine(
            if (trip.mode == com.platinum20.dashboard.calendar.TripMode.TRAIN) trip.copy(train = trip.train?.let(com.platinum20.dashboard.calendar.Trips::sigla)) else trip,
            live?.takeIf { !it.cancelled }?.platform,
        )?.ifEmpty { null },
        // Il pallino "sei qui" segue il treno vero.
        begin = event.begin + shift,
        end = event.end + shift,
        )
    }
    return run {
    // Il nome accanto all'ora d'inizio, come "Treno per …" e "Turno su A, B e C": niente riga in più (Antonio, 1.401).
    val creators = if (event.eventId < -1 && !labels) com.platinum20.dashboard.shifts.ShiftParse.creators(event.title) else emptyList()
    TripStops(
        departAt = from.format(hour),
        from = if (labels) "Inizio" else RowText.event(event),
        arriveAt = to.format(hour),
        to = listOfNotNull("Fine".takeIf { labels }, endDay).joinToString(" · "),
        // Il luogo sta già nella sua riga sulla pagina dell'evento.
        // Per un turno: durata, icona e "Da solo"/"In doppio con …"; sotto, su una riga sua, il venduto (Antonio).
        // Gli altri eventi su due righe (Antonio, 2026-12-02): sopra il tempo, stato › durata › si ripete › avviso;
        // sotto le informazioni, luogo o online › con chi › anniversario. Annullato in arancio ([TripStops.late]).
        middle = if (creators.isNotEmpty()) duration
        else if (labels) duration
        else listOfNotNull(eventState(event), duration,
            event.facts(zone).repeat, com.platinum20.dashboard.calendar.EventFacts.alertLine(event.alertMinutes).takeIf { !event.cancelled },
        ).joinToString(" · "),
        late = "Annullato".takeIf { event.cancelled && !labels },
        struck = event.cancelled && !labels,
        people = event.people.takeIf { creators.isNotEmpty() },
        extra = if (creators.isNotEmpty()) com.platinum20.dashboard.shifts.ShiftParse.company(event.mates.map(com.platinum20.dashboard.shifts.ShiftParse::firstName)) else "",
        below = if (creators.isNotEmpty()) event.location.trim().takeIf { it.isNotEmpty() }
        else if (labels) null
        else listOfNotNull(placeLine(event), com.platinum20.dashboard.calendar.EventFacts.withLine(event.guests), event.facts(zone).anniversary)
            .joinToString(" · ").ifEmpty { null },
        begin = event.begin,
        end = event.end,
    )
    }
}

/** "diretto" (un treno solo, che conosciamo) o "1 cambio a Foggia" (idea 8); null se non si sa. */
internal fun changesLine(trip: com.platinum20.dashboard.calendar.Trip): String? = when {
    trip.via.size == 1 -> "1 cambio a ${trip.via[0]}"
    trip.via.size > 1 -> "${trip.via.size} cambi a " + andList(trip.via)
    trip.mode == com.platinum20.dashboard.calendar.TripMode.TRAIN && trip.train != null -> "diretto"
    else -> null
}

/** Lo stato di un evento, prima di tutto il resto: «Annullato» o «da confermare» (idee 1 e 2). */
internal fun eventState(e: CalendarEvent): String? = when {
    e.cancelled -> "Annullato"
    e.tentative -> "da confermare"
    else -> null
}

/** Il luogo, o «online» se è una videochiamata e il luogo è solo il link (idea 3). */
internal fun placeLine(e: CalendarEvent): String? {
    val place = e.location.trim()
    if (com.platinum20.dashboard.calendar.EventFacts.isOnline(place, e.description) &&
        com.platinum20.dashboard.calendar.EventFacts.placeIsLink(place)) return "online"
    return place.takeIf { it.isNotEmpty() && !it.startsWith("http", ignoreCase = true) }
}

/** Si ripete e anniversario di un evento: l'anniversario prende il posto di «ogni anno». */
internal data class EventRepeat(val repeat: String?, val anniversary: String?)

internal fun CalendarEvent.facts(zone: ZoneId): EventRepeat = EventRepeat(
    repeat = com.platinum20.dashboard.calendar.EventFacts.repeatLine(rrule, begin, allDay, zone),
    anniversary = com.platinum20.dashboard.calendar.EventFacts.anniversary(title, rrule, firstBegin, begin, allDay, zone),
)

/** La riga sotto un evento di tutto il giorno: stato, anniversario, con chi, si ripete; null se non c'è niente. */
internal fun allDayLine(e: CalendarEvent, zone: ZoneId): String? = listOfNotNull(
    eventState(e), e.facts(zone).anniversary, placeLine(e), com.platinum20.dashboard.calendar.EventFacts.withLine(e.guests), e.facts(zone).repeat,
).joinToString(" · ").ifEmpty { null }


/** La riga sotto l'inizio di un evento lungo: "Inizio · 7 d 1 h" (la fine ha la sua voce, con "Fine"). */
internal fun longEventLine(e: CalendarEvent): String = "Inizio · " +
    if (e.allDay) ((e.end - e.begin + 12 * 3_600_000L) / 86_400_000L).let { "$it giorni" }
    else com.platinum20.dashboard.calendar.Trips.duration(e.begin, e.end)
