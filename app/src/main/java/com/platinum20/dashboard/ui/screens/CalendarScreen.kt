package com.platinum20.dashboard.ui.screens

import android.Manifest
import android.content.Context
import androidx.core.app.ActivityCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsBoat
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.calendar.CalendarDays
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.CalendarInfo
import com.platinum20.dashboard.calendar.CalendarPermission
import com.platinum20.dashboard.calendar.EditPage
import com.platinum20.dashboard.calendar.CalendarRepository
import com.platinum20.dashboard.calendar.EventDetail
import com.platinum20.dashboard.calendar.EventDraft
import com.platinum20.dashboard.calendar.PermissionStatus
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val agendaDayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)
private val shortDayFormat = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ITALIAN)
private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")

/** "Oggi · giovedì 22 ottobre", "Domani · …", poi solo il giorno. */
internal fun agendaDayTitle(day: LocalDate, today: LocalDate): String {
    val text = day.format(agendaDayFormat)
    return when (day) {
        today -> "Oggi · $text"
        today.plusDays(1) -> "Domani · $text"
        today.minusDays(1) -> "Ieri · $text"
        else -> text
    }
}

/**
 * Il fumetto dei colori di un evento: tutti i pallini su una fila sola (Antonio 2026-12-07), quello di adesso acceso.
 * Ritoccarlo lo spegne e l'evento torna del colore del suo calendario. Se un colore c'è, in basso «Togli» rosso come
 * per Avviso e Ripeti (giro 5, 6 A); [removable] false quando il fumetto ha già il suo tasto rosso.
 */
internal fun eventColorActions(
    palette: List<com.platinum20.dashboard.calendar.EventColors.Choice>,
    now: com.platinum20.dashboard.calendar.EventColors.Choice?,
    title: String = "Colore dell'evento",
    removable: Boolean = true,
    apply: (com.platinum20.dashboard.calendar.EventColors.Choice?) -> Unit,
): List<BubbleAction> = listOfNotNull(
    dots(
        title,
        *palette.map { c ->
            BubbleChip(c.name, selected = c == now, color = Color(c.argb)) { apply(com.platinum20.dashboard.calendar.EventColors.pick(now, c)) }
        }.toTypedArray(),
    ),
    if (removable && now != null) Slot.remove { apply(null) } else null,
)

@Composable
private fun ColorDot(color: Int, alpha: Float = 1f) {
    Box(
        Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(if (color != 0) Color(color).copy(alpha = alpha) else MaterialTheme.colorScheme.primary)
    )
}

/** Lo stato del permesso dopo una risposta, chiedendo ad Android se mostrerebbe ancora il dialog. */
private fun statusAfter(context: Context, granted: Boolean, permission: String): PermissionStatus {
    val activity = context.findActivity()
    val rationale = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    return CalendarPermission.afterRequest(granted, rationale)
}

@Composable
private fun CalendarMessage(text: String, action: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        GlassButton(onClick = onAction) { Text(action) }
    }
}

/** Orario di una scheda evento: "Giovedì 22 ottobre · 10:00 – 11:30" o i due giorni se cambia data. */
internal fun eventWhen(begin: Long, end: Long, allDay: Boolean, zone: ZoneId): String {
    if (allDay) {
        val first = Instant.ofEpochMilli(begin).atZone(java.time.ZoneOffset.UTC).toLocalDate()
        val last = Instant.ofEpochMilli(end).atZone(java.time.ZoneOffset.UTC).toLocalDate().minusDays(1)
        val day = first.format(agendaDayFormat).replaceFirstChar { it.uppercase() }
        return if (last <= first) "$day · tutto il giorno" else "$day – ${last.format(agendaDayFormat)}"
    }
    val from = Instant.ofEpochMilli(begin).atZone(zone)
    val to = Instant.ofEpochMilli(end).atZone(zone)
    val day = from.toLocalDate().format(agendaDayFormat).replaceFirstChar { it.uppercase() }
    return if (from.toLocalDate() == to.toLocalDate() || to.toLocalDateTime() == from.toLocalDate().plusDays(1).atStartOfDay()) {
        "$day · ${from.format(clockFormat)} – ${to.format(clockFormat)}"
    } else {
        "$day ${from.format(clockFormat)} – ${to.toLocalDate().format(shortDayFormat)} ${to.format(clockFormat)}"
    }
}

/** La scheda di un evento, con modifica ed eliminazione quando il calendario lo permette. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(
    eventId: Long,
    /** Inizio e fine di questa volta (per gli eventi che si ripetono); 0 per usare quelli dell'evento. */
    begin: Long,
    end: Long,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    // Dopo "Solo questa volta" la pagina passa all'eccezione; dopo ogni cambio d'orario mostra la volta spostata.
    var pageId by remember { mutableStateOf(eventId) }
    var pageBegin by remember { mutableStateOf(begin) }
    var pageEnd by remember { mutableStateOf(end) }
    var event by remember { mutableStateOf<EventDetail?>(null) }
    var missing by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var askWrite by remember { mutableStateOf<(() -> Unit)?>(null) }
    // Mai fallire in silenzio: un messaggio, e con il permesso negato per sempre la strada per Info app.
    fun tell(text: String, status: PermissionStatus = PermissionStatus.GRANTED) {
        val blocked = status == PermissionStatus.BLOCKED
        CaptureFeedback.tell(
            context, text, Icons.Outlined.EventBusy,
            actionLabel = if (blocked) CalendarPermission.actionLabel(status) else null,
            action = if (blocked) ({ openAppInfo(context) }) else null,
        )
    }
    val writeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) askWrite?.invoke() else {
            val status = statusAfter(context, false, Manifest.permission.WRITE_CALENDAR)
            CalendarPermission.writeDeniedMessage(status)?.let { tell(it, status) }
        }
        askWrite = null
    }
    fun withWrite(action: () -> Unit) {
        if (CalendarRepository.canWrite(context)) action() else {
            askWrite = action
            writeLauncher.launch(Manifest.permission.WRITE_CALENDAR)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { reload++ }
    LaunchedEffect(pageId, reload) {
        val found = CalendarRepository.event(context, pageId)
        event = found
        missing = found == null
    }

    val current = event
    val writable = current?.writable == true
    // Scelta D (Antonio 2026-12-03): niente pagina Modifica, si cambia qui. Cosa si tocca dipende da chi decide l'evento.
    val isTrip = current != null && com.platinum20.dashboard.calendar.Trips.destination(current.title, current.description + "\n" + current.location) != null
    val invited = current != null && com.platinum20.dashboard.calendar.EventEdits.invited(current.organizer, current.owner)
    val ownEvent = writable && pageId > 0 && !isTrip && !invited
    // L'avviso è nostro anche sugli inviti; turni e viaggi hanno già la loro notifica.
    val alarmOwn = writable && pageId > 0 && !isTrip
    var editWhen by remember { mutableStateOf(false) }
    /** Scrive nel calendario; con [message] il solito fumetto in basso con Annulla, che rimette com'era. */
    fun change(message: String?, undo: (suspend () -> Boolean)? = null, action: suspend () -> Boolean) {
        withWrite {
            scope.launch {
                if (action()) {
                    haptic(Haptic.CONFIRM)
                    reload++
                    runCatching { com.platinum20.dashboard.widget.Widgets.refresh(context) }
                    val back: (suspend () -> Unit)? = undo?.let { u ->
                        {
                            if (u()) {
                                reload++
                                runCatching { com.platinum20.dashboard.widget.Widgets.refresh(context) }
                            }
                        }
                    }
                    if (message != null) com.platinum20.dashboard.capture.CaptureFeedback.show(
                        com.platinum20.dashboard.capture.CaptureNotice(
                            com.platinum20.dashboard.capture.CaptureMode.EVENT, message,
                            undo = back,
                            icon = Icons.Outlined.EventBusy, fly = false,
                        ),
                    )
                } else tell("Il calendario non ha preso la modifica · riprova")
            }
        }
    }
    // Il QR del biglietto, dalla mail: dietro il tasto in basso a sinistra, si apre solo quando serve (Antonio).
    val codes = rememberTicketCodes(current)
    var showTicket by remember { mutableStateOf(false) }
    if (showTicket && codes.isNotEmpty()) TicketSheet(codes) { showTicket = false }
    // I turni di Creators Pro: scheda tutta loro (con chi, guadagno, mese), niente righe da calendario (Antonio).
    val shift = if (eventId < -1) rememberShift(eventId) else null
    // Il pallino davanti al titolo cambia il colore (Antonio 2026-12-06/07). Gli eventi lo scrivono nel calendario;
    // turni e viaggi, che nell'Agenda hanno il pallino del tipo, lo tengono in Canvas (ItemColors).
    val itemColors by com.platinum20.dashboard.notes.ItemColors.colors.collectAsState()
    val ownKey = current?.takeIf { shift != null || pageId < -1 || isTrip }?.let { com.platinum20.dashboard.notes.ItemColors.event(it.id) }
    val ownColor = ownKey?.let { itemColors[it] }
    val pickColor: (() -> Unit)? = current?.let { ev ->
        when {
            ownKey != null -> ({
                haptic(Haptic.TICK)
                val kind = if (shift != null) "Turno" else com.platinum20.dashboard.calendar.Trips.mode(ev.title, ev.description + "\n" + ev.location)?.noun ?: "Viaggio"
                showItemColorBubble(context, ownKey, kind, ev.title, ownColor ?: ev.color)
            })
            writable && pageId > 0 -> ({
                haptic(Haptic.TICK)
                scope.launch {
                    val palette = CalendarRepository.eventColors(context, ev.accountName, ev.accountType)
                    val now = com.platinum20.dashboard.calendar.EventColors.current(palette, ev.colorKey, ev.eventColor)
                    ActionBubble.show(
                        BubbleHead("Colore", ev.title, ev.color),
                        *eventColorActions(palette, now) { choice -> change(null) { CalendarRepository.setColor(context, ev.id, choice) } }.toTypedArray(),
                    )
                }
            })
            else -> null
        }
    }
    DetailPage(
        onBack = onBack,
        // Il tipo e da dove viene (idea R1-5): "Treno · Google", "Evento · Sul telefono"; il turno da Creators Pro.
        meta = if (shift != null) "Turno · Creators Pro" else current?.let { ev ->
            DetailMarks.eventMeta(
                com.platinum20.dashboard.calendar.Trips.mode(ev.title, ev.description + "\n" + ev.location)?.noun ?: "Evento",
                ev.accountType, ev.calendarName,
            )
        } ?: "Evento",
        primary = if (codes.isNotEmpty()) DetailAction(Icons.Outlined.QrCode2, "Biglietto") {
            haptic(Haptic.CONFIRM)
            showTicket = true
        } else null,
        // "Altro" = il fumetto del tieni premuto, senza Apri. Eliminare dal calendario non si annulla: due tocchi.
        head = current?.let { ev -> BubbleHead(if (shift != null) "Turno" else com.platinum20.dashboard.calendar.Trips.mode(ev.title, ev.description + "\n" + ev.location)?.noun ?: "Evento", ev.title + (if (ev.allDay) "" else " · " + clock(ev.begin)), ev.color) },
        deleteConfirm = if (current?.recurring == true) "Tocca ancora: tutte le volte, anche dal telefono" else "Tocca ancora: sparisce anche dal telefono",
        // Condividi col testo giusto per turno, treno o evento (Antonio 2026-11-26).
        more = listOfNotNull(current?.let { ev ->
            val trip = com.platinum20.dashboard.calendar.Trips.tripOf(ev.title, ev.location, ev.description)
            val from = if (pageBegin > 0 && trip == null) pageBegin else ev.begin
            val to = if (pageBegin > 0 && pageEnd > 0 && trip == null) pageEnd else ev.end
            when {
                shift != null -> shiftShare(context, shift.start, shift.end, shift.mates)
                trip != null -> trainShare(context, trip, ev.begin, ev.end)
                else -> eventShare(context, ev.id, ev.title, from, to, ev.allDay, ev.location)
            }
        }),
        onEdit = null,
        onDelete = if (writable) ({
            current?.let { ev ->
                withWrite {
                    scope.launch {
                        if (CalendarRepository.delete(context, ev.id)) {
                            haptic(Haptic.CONFIRM)
                            onBack()
                        } else {
                            tell(CalendarPermission.DELETE_FAILED)
                        }
                    }
                }
            }
        }) else null,
    ) {
        if (current == null) {
            if (missing) DetailMissing(Icons.Outlined.EventBusy, "Questo evento non c'è più")
        } else {
            val zone = ZoneId.systemDefault()
            // Un treno si apre dalla partenza o dall'arrivo: si mostra sempre tutto il viaggio.
            val train = com.platinum20.dashboard.calendar.Trips.destination(current.title, current.description + "\n" + current.location) != null
            val from = if (pageBegin > 0 && !train) pageBegin else current.begin
            val to = if (pageBegin > 0 && pageEnd > 0 && !train) pageEnd else current.end
            val trip = if (train) com.platinum20.dashboard.calendar.Trips.tripOf(current.title, current.location, current.description) else null
            // Treno, carrozza e posto sono già sotto la durata del viaggio: qui non si ripetono (resta il PNR).
            val ticketAll = if (train) com.platinum20.dashboard.calendar.Trips.details(current.title, current.description) else emptyList()
            val ticket = ticketAll.filter { it.first == "PNR" }
            val notes = com.platinum20.dashboard.calendar.Trips.cleanDescription(current.description)
            val tint = when {
                ownColor != null -> Color(ownColor)
                current.color != 0 -> Color(current.color)
                else -> MaterialTheme.colorScheme.primary
            }
            if (ownEvent) {
                // Il titolo si scrive qui, come nei Da fare; si salva da solo quando smetti di scrivere.
                EditableDetailTitle("ev-${current.id}", current.title, tint, onDot = pickColor) { t ->
                    change(null) { CalendarRepository.update(context, current.id, mapOf(android.provider.CalendarContract.Events.TITLE to t)) }
                }
            } else {
                DetailTitle(if (shift != null) RowText.shift(shift.title) ?: "Turno" else com.platinum20.dashboard.calendar.Trips.title(current.title, current.description + "\n" + current.location), tint, onDot = pickColor)
            }
            // Il quando nel blocco colorato (1.528, Antonio scelta B): "Tra 2 ore", l'ora grande, il giorno e la durata.
            val nowMs by androidx.compose.runtime.produceState(System.currentTimeMillis()) {
                while (true) {
                    kotlinx.coroutines.delay(30_000L)
                    value = System.currentTimeMillis()
                }
            }
            // Il treno adesso: con la pagina aperta il ritardo si rilegge ogni 2 minuti, finché non è arrivato
            // (2026-11-20). Solo un dato fresco sposta gli orari; quello vecchio dice solo quando l'abbiamo letto.
            val statuses by com.platinum20.dashboard.trips.TrainLive.statuses.collectAsState()
            var liveTried by remember(current.id) { mutableStateOf(false) }
            var liveAsk by remember(current.id) { mutableStateOf(0) }
            // Il viaggio col suo quando "Parte tra / Arriva tra"; il ritardo dal vivo solo per i treni (ViaggiaTreno).
            val tripOn = trip != null && !current.allDay && to > from
            val liveOn = tripOn && trip?.mode?.live == true
            if (liveOn) LaunchedEffect(current.id, liveAsk) {
                while (true) {
                    val now = System.currentTimeMillis()
                    val shift = com.platinum20.dashboard.trips.TrainLive.shiftMs(com.platinum20.dashboard.trips.TrainLive.known(current.id, now))
                    // Da 12 ore prima fino all'arrivo: prima ViaggiaTreno non conosce ancora il treno del giorno.
                    if (now > to + shift) {
                        // A viaggio finito una lettura sola se non sappiamo com'è andata (2026-11-20), poi resta quella.
                        com.platinum20.dashboard.trips.TrainLive.close(current.id, to, now)
                        if (com.platinum20.dashboard.trips.TrainLive.needsLastRead(com.platinum20.dashboard.trips.TrainLive.known(current.id, now), to, now)) {
                            com.platinum20.dashboard.trips.TrainLive.refresh(current.id, trip!!, from, to, zone)
                            liveTried = true
                        }
                        break
                    }
                    if (from - now > LIVE_FROM_MS) break
                    if (liveAsk > 0 || com.platinum20.dashboard.trips.TrainLive.known(current.id, now)?.let { now - it.readAt >= LIVE_EVERY_MS } != false) {
                        com.platinum20.dashboard.trips.TrainLive.refresh(current.id, trip!!, from, to, zone)
                        liveTried = true
                    }
                    kotlinx.coroutines.delay(LIVE_EVERY_MS)
                }
            }
            val live = statuses[current.id]?.takeIf { com.platinum20.dashboard.trips.TrainLive.kept(it, nowMs) }
            // Il blocco colorato si tocca e apre il Quando; per una serie si sceglie se solo questa volta o tutte.
            WhenHeroCard(
                if (tripOn) WhenHero.train(from, to, live, nowMs, zone) else WhenHero.of(from, to, current.allDay, nowMs, zone),
                onClick = if (ownEvent) ({ editWhen = true }) else null,
            )
            if (editWhen) {
                val E = com.platinum20.dashboard.calendar.EventEdits
                // Il quando di questa volta (per una serie non è l'inizio della serie).
                val before = remember(current, from, to) { com.platinum20.dashboard.calendar.EventDraft.from(if (current.recurring) current.copy(begin = from, end = to) else current, zone) }
                val was = com.platinum20.dashboard.calendar.EventEdits.When(before.start, before.end, before.allDay)
                fun show(w: com.platinum20.dashboard.calendar.EventEdits.When) {
                    val (b, e) = E.millis(w, zone)
                    pageBegin = b
                    pageEnd = e
                }
                EventWhenDialog(
                    was,
                    series = current.recurring,
                    onDismiss = { editWhen = false },
                ) { w, all ->
                    editWhen = false
                    if (w == was) return@EventWhenDialog
                    when {
                        !current.recurring -> change("Orario cambiato", undo = {
                            (CalendarRepository.save(context, before.copy(id = current.id), zone) != null).also { if (it) show(was) }
                        }) {
                            (CalendarRepository.save(context, before.copy(id = current.id, start = w.start, end = w.end, allDay = w.allDay), zone) != null).also { if (it) show(w) }
                        }
                        all -> {
                            val series = current.id
                            val back = linkedMapOf<String, Any?>(
                                android.provider.CalendarContract.Events.DTSTART to current.begin,
                                android.provider.CalendarContract.Events.DTEND to null,
                                android.provider.CalendarContract.Events.DURATION to E.durationOf(current.end - current.begin, current.allDay),
                                android.provider.CalendarContract.Events.ALL_DAY to if (current.allDay) 1 else 0,
                                android.provider.CalendarContract.Events.EVENT_TIMEZONE to if (current.allDay) "UTC" else zone.id,
                            )
                            change("Orario cambiato tutte le volte", undo = {
                                CalendarRepository.update(context, series, back).also { if (it) show(was) }
                            }) {
                                CalendarRepository.update(context, series, E.seriesValues(current.begin, from, current.allDay, w, zone)).also { if (it) show(w) }
                            }
                        }
                        else -> {
                            // L'eccezione diventa un evento suo: la pagina passa a lei e gli appunti di questa volta la seguono.
                            var made: Long? = null
                            change("Orario cambiato solo questa volta", undo = {
                                made?.let { id -> CalendarRepository.update(context, id, E.whenValues(was, zone)).also { if (it) show(was) } } ?: false
                            }) {
                                val id = CalendarRepository.addException(context, current.id, E.exceptionValues(from, w, zone))
                                if (id != null) {
                                    made = id
                                    com.platinum20.dashboard.notes.NotesStore.moveAttached(
                                        com.platinum20.dashboard.notes.AttachedNotes.event(current.id, from, true, zone),
                                        com.platinum20.dashboard.notes.AttachedNotes.event(id),
                                    )
                                    show(w)
                                    pageId = id
                                }
                                id != null
                            }
                        }
                    }
                }
            }
            CanvasCard(Modifier.fillMaxWidth()) {
                // Il treno senza la linea partenza/arrivo (Antonio, A, 2026-12-01): le ore sono già nel blocco colorato.
                // Restano due righe come le altre: da dove a dove, e il biglietto.
                val tripRows = if (current.allDay || trip == null) emptyList() else tripStops(
                    CalendarEvent(current.id, current.title, from, to, false, current.location, current.color, trip),
                    LocalDate.now(), zone, labels = true, live = live,
                )?.let { trainPageRows(it, trip, live?.takeIf { s -> !s.cancelled }?.platform) }.orEmpty()
                var first = true
                tripRows.forEach {
                    if (!first) RowDivider()
                    first = false
                    DetailRow(tripIcon(trip?.mode), it)
                }
                @Composable
                fun Sep() {
                    if (!first) RowDivider()
                    first = false
                }
                // Il biglietto cercato nella posta e non trovato, prima di partire (idea 93): in arancio, si vede subito.
                val noTicket = remember(current.id, codes.size) {
                    trip != null && codes.isEmpty() && com.platinum20.dashboard.tickets.TicketQrStore.missed(context, current.id)
                }
                if (noTicket && nowMs < from) {
                    Sep()
                    Row(DetailRowPad, verticalAlignment = Alignment.Top) {
                        DetailLead(Icons.Outlined.QrCode2, tint = Urgent.current)
                        Text("Biglietto non trovato nella posta", style = MaterialTheme.typography.bodyMedium, color = Urgent.current)
                    }
                }
                if (shift != null) {
                    Sep()
                    DetailRow(peopleIcon(shift.mates.size + 1), com.platinum20.dashboard.shifts.ShiftParse.company(shift.mates), maxLines = Int.MAX_VALUE)
                } else {
                    ticket.forEach { (label, value) ->
                        Sep()
                        DetailRow(tripIcon(trip?.mode), "$label $value")
                    }
                    // Quando abbiamo letto il ritardo (regola 4); un tocco lo rilegge subito.
                    val readLine = if (liveOn && nowMs < to + com.platinum20.dashboard.trips.TrainLive.shiftMs(live)) {
                        com.platinum20.dashboard.trips.TrainLive.readLine(statuses[current.id], liveTried, nowMs, zone)
                    } else null
                    // Il ritardo, che stava nella linea del viaggio, davanti a quando l'abbiamo letto: "+12 min · Ultimo rilevamento 13:40".
                    val delayNow = statuses[current.id]?.let(com.platinum20.dashboard.trips.TrainLive::delayText)
                    readLine?.let { r -> if (delayNow != null && r != "Ritardo non disponibile") "$delayNow · $r" else r }?.let {
                        Sep()
                        DetailTapRow(Icons.Outlined.Sync, it, onClick = { liveAsk++ })
                    }
                    // Le stesse righe, nello stesso ordine, di promemoria e date (1.361): si ripete, avviso, luogo, note.
                    // Per un treno "Non si ripete" non dice niente: si mostra solo se si ripete davvero.
                    val repeat = com.platinum20.dashboard.notes.WhenText.repeatOfRule(current.rrule)
                    if (!train || repeat != null) {
                        Sep()
                        val repeatText = repeat ?: com.platinum20.dashboard.notes.WhenText.repeat(null)
                        if (ownEvent) DetailTapRow(Icons.Outlined.Repeat, repeatText, onClick = {
                            val now = com.platinum20.dashboard.calendar.EventEdits.repeatOf(current.rrule)
                            fun set(r: com.platinum20.dashboard.notes.Repeat?) {
                                val old = current.rrule.takeIf { it.isNotBlank() }?.let { com.platinum20.dashboard.calendar.EventEdits.repeatOf(it) }
                                change(if (r == null) "Non si ripete più" else "Si ripete " + r.label, undo = {
                                    CalendarRepository.update(context, current.id, com.platinum20.dashboard.calendar.EventEdits.repeatValues(old, current.begin, current.end, current.allDay))
                                }) {
                                    CalendarRepository.update(context, current.id, com.platinum20.dashboard.calendar.EventEdits.repeatValues(r, current.begin, current.end, current.allDay))
                                }
                            }
                            ActionBubble.show(
                                BubbleHead("Si ripete", current.title),
                                *listOfNotNull(
                                    choice("Ogni", *com.platinum20.dashboard.notes.Repeat.entries.map { r ->
                                        BubbleChip(repeatChip(r), selected = now == r) { set(r) }
                                    }.toTypedArray()),
                                    // "Non si ripete" è Togli, il tasto rosso, come nei Da fare.
                                    if (current.rrule.isNotBlank()) Slot.remove { set(null) } else null,
                                ).toTypedArray(),
                            )
                        }) else DetailRow(Icons.Outlined.Repeat, repeatText)
                    }
                    // Compleanni e anniversari: l'anno vero si scrive qui, e la riga dice quanti anni (Antonio, 2026-12-07).
                    if (ownEvent && com.platinum20.dashboard.calendar.EventFacts.isYearly(current.rrule, current.allDay)) {
                        Sep()
                        val facts = com.platinum20.dashboard.calendar.EventFacts
                        val known = facts.knownYear(current.begin, from)
                        val age = facts.anniversary(current.title, current.rrule, current.begin, from, true, zone)
                        DetailFieldRow(
                            "ev-${current.id}-year-${current.begin}", Icons.Outlined.Cake, known?.toString().orEmpty(),
                            if (facts.isMine(current.title)) "In che anno sei nato" else if (facts.isBirthday(current.title)) "In che anno è nato" else "Da che anno", number = true,
                            onCommit = { t ->
                                val year = facts.parseYear(t, LocalDate.now()) ?: return@DetailFieldRow
                                val before = current.begin
                                change("Anno $year", undo = {
                                    CalendarRepository.update(context, current.id, com.platinum20.dashboard.calendar.EventEdits.seriesStartValues(before, current.rrule, current.end - current.begin, true, zone))
                                }) {
                                    CalendarRepository.update(context, current.id, com.platinum20.dashboard.calendar.EventEdits.seriesStartValues(facts.startInYear(before, year), current.rrule, current.end - current.begin, true, zone))
                                }
                            },
                            trailing = age?.let { a -> { Text(a, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
                        )
                    }
                    Sep()
                    val alarmText = com.platinum20.dashboard.calendar.EventEdits.alarmLine(current.reminders, current.allDay)
                    if (alarmOwn) DetailTapRow(Icons.Outlined.Notifications, alarmText, onClick = {
                        val old = current.reminders.minOrNull()
                        fun set(m: Int?) = change(
                            if (m == null) "Niente avviso" else com.platinum20.dashboard.calendar.EventEdits.alarmLine(listOf(m), current.allDay),
                            undo = { CalendarRepository.setAlarm(context, current.id, old) },
                        ) { CalendarRepository.setAlarm(context, current.id, m) }
                        ActionBubble.show(
                            BubbleHead("Avviso", current.title),
                            *listOfNotNull(
                                choice("Avviso", *com.platinum20.dashboard.calendar.EventEdits.alarms(current.allDay).map { a ->
                                    BubbleChip(a.label, selected = a.minutes in current.reminders) { set(a.minutes) }
                                }.toTypedArray()),
                                // Togliere una scelta = «Togli» rosso, come Ripeti e Colore (giro 5, 6 A).
                                if (current.reminders.isNotEmpty()) Slot.remove { set(null) } else null,
                            ).toTypedArray(),
                        )
                    }) else DetailRow(Icons.Outlined.Notifications, alarmText)
                    // La stazione di partenza è già nel viaggio.
                    if (ownEvent) {
                        Sep()
                        // Il luogo si scrive nella riga; "Mappa ↗" porta alle indicazioni (l'eccezione al tutto in app).
                        DetailFieldRow(
                            "ev-${current.id}-place", Icons.Outlined.Place, current.location, "Aggiungi un luogo", prose = true,
                            onCommit = { t -> change(null) { CalendarRepository.update(context, current.id, mapOf(android.provider.CalendarContract.Events.EVENT_LOCATION to t)) } },
                            trailing = if (DetailMarks.isPlace(current.location)) ({ DirectionsButton { openDirections(context, current.location) } }) else null,
                        )
                    } else if (current.location.isNotBlank() && !current.location.trim().equals(trip?.from, ignoreCase = true)) {
                        Sep()
                        // Un tocco: il percorso in Google Maps (l'eccezione al tutto in app, 2026-12-01).
                        if (DetailMarks.isPlace(current.location)) {
                            DetailLinkRow(Icons.Outlined.Place, current.location) { openDirections(context, current.location) }
                        } else {
                            DetailRow(Icons.Outlined.Place, current.location)
                        }
                    }
                    // Il calendario da cui viene ora sta nella riga piccola in alto (idea R1-5).
                }
            }
            if (shift != null) {
                ShiftPayCards(shift)
            } else if (!current.writable) {
                DetailNote("Questo calendario è di sola lettura: l'evento si può guardare ma non modificare")
            } else if (invited) {
                // Google rimette ora e luogo di chi invita: qui si cambiano solo avviso e appunti.
                DetailNote("Invito: ora, titolo e luogo li decide chi ti ha invitato")
            }
            // Gli appunti di questa cosa (idea 1, 2026-11-23): "portare badge" sta sul turno, non altrove.
            // Ordine di ogni scheda (revisione congrua 34): Quando › Dettagli › Appunti › Citato in.
            val shownTitle = if (shift != null) RowText.shift(shift.title) ?: "Turno" else com.platinum20.dashboard.calendar.Trips.title(current.title, current.description + "\n" + current.location)
            AttachedNotesBlock(
                key = com.platinum20.dashboard.notes.AttachedNotes.event(current.id, from, current.recurring, zone),
                title = shownTitle + " · " + java.time.Instant.ofEpochMilli(from).atZone(zone)
                    .format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.ITALIAN)),
                begin = from,
                end = to,
                // Il testo dell'evento nel calendario finisce qui, negli Appunti (Antonio, 2026-11-24). Non per turni e treni:
                // guadagnato, venduto, ore, partenza, arrivo e biglietto stanno già sopra, i loro appunti partono vuoti.
                seed = appuntiSeed(notes, shift = shift != null, train = train),
            )
            // Le note che citano questo evento, turno o treno con "@" (2026-11-23).
            CitedIn(listOf(com.platinum20.dashboard.notes.NoteFormat.APP_LINK + com.platinum20.dashboard.Routes.calendarEvent(eventId)), Modifier.padding(top = 12.dp))
        }
    }
}

/** L'icona del turno di lavoro (Creators Pro): la valigetta, la stessa delle menzioni "@" nelle note. */
internal val ShiftIcon: androidx.compose.ui.graphics.vector.ImageVector get() = Icons.Outlined.Work

/** L'icona di un evento dove serve il tipo: il mezzo per i viaggi, la valigetta per i turni, il calendario per il resto. */
internal fun eventIcon(e: com.platinum20.dashboard.calendar.CalendarEvent): androidx.compose.ui.graphics.vector.ImageVector =
    e.trip?.let { tripIcon(it.mode) } ?: when {
        e.eventId < -1 -> ShiftIcon
        // Compleanni e date che tornano ogni anno (anche gli ex promemoria) tengono la torta.
        e.allDay && e.rrule.uppercase().contains("FREQ=YEARLY") -> Icons.Outlined.Cake
        else -> Icons.Outlined.Event
    }

/** L'icona del mezzo: treno, aereo, bus o nave. */
internal fun tripIcon(mode: com.platinum20.dashboard.calendar.TripMode?): androidx.compose.ui.graphics.vector.ImageVector = when (mode) {
    com.platinum20.dashboard.calendar.TripMode.FLIGHT -> Icons.Outlined.Flight
    com.platinum20.dashboard.calendar.TripMode.BUS -> Icons.Outlined.DirectionsBus
    com.platinum20.dashboard.calendar.TripMode.FERRY -> Icons.Outlined.DirectionsBoat
    else -> Icons.Outlined.Train
}

/** Il ritardo si rilegge ogni 2 minuti con la pagina del treno aperta, come fa la notifica viva. */
private const val LIVE_EVERY_MS = 2 * 60_000L

/** Da quanto prima della partenza chiedere: ViaggiaTreno conosce i treni solo del giorno. */
private const val LIVE_FROM_MS = 12 * 60 * 60_000L
