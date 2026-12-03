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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Train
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
import androidx.compose.material3.Switch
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
    onEdit: (Long) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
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
    LaunchedEffect(eventId, reload) {
        val found = CalendarRepository.event(context, eventId)
        event = found
        missing = found == null
    }

    val current = event
    val writable = current?.writable == true
    // Il QR del biglietto, dalla mail: dietro il tasto in basso a sinistra, si apre solo quando serve (Antonio).
    val codes = rememberTicketCodes(current)
    var showTicket by remember { mutableStateOf(false) }
    if (showTicket && codes.isNotEmpty()) TicketSheet(codes) { showTicket = false }
    // I turni di Creators Pro: scheda tutta loro (con chi, guadagno, mese), niente righe da calendario (Antonio).
    val shift = if (eventId < -1) rememberShift(eventId) else null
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
        editDetail = "titolo, orario, luogo, avviso",
        deleteConfirm = if (current?.recurring == true) "Tocca ancora: tutte le volte, anche dal telefono" else "Tocca ancora: sparisce anche dal telefono",
        // Condividi col testo giusto per turno, treno o evento (Antonio 2026-11-26).
        more = listOfNotNull(current?.let { ev ->
            val trip = com.platinum20.dashboard.calendar.Trips.tripOf(ev.title, ev.location, ev.description)
            val from = if (begin > 0 && trip == null) begin else ev.begin
            val to = if (begin > 0 && end > 0 && trip == null) end else ev.end
            when {
                shift != null -> shiftShare(context, shift.start, shift.end, shift.mates)
                trip != null -> trainShare(context, trip, ev.begin, ev.end)
                else -> eventShare(context, ev.id, ev.title, from, to, ev.allDay, ev.location)
            }
        }),
        onEdit = if (writable) ({ withWrite { current?.let { onEdit(it.id) } } }) else null,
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
            if (missing) DetailMissing(Icons.Outlined.EventBusy, "Questo evento non c'è più.")
        } else {
            val zone = ZoneId.systemDefault()
            // Un treno si apre dalla partenza o dall'arrivo: si mostra sempre tutto il viaggio.
            val train = com.platinum20.dashboard.calendar.Trips.destination(current.title, current.description + "\n" + current.location) != null
            val from = if (begin > 0 && !train) begin else current.begin
            val to = if (begin > 0 && end > 0 && !train) end else current.end
            val trip = if (train) com.platinum20.dashboard.calendar.Trips.tripOf(current.title, current.location, current.description) else null
            // Treno, carrozza e posto sono già sotto la durata del viaggio: qui non si ripetono (resta il PNR).
            val ticketAll = if (train) com.platinum20.dashboard.calendar.Trips.details(current.title, current.description) else emptyList()
            val ticket = ticketAll.filter { it.first == "PNR" }
            val notes = com.platinum20.dashboard.calendar.Trips.cleanDescription(current.description)
            val tint = if (current.color != 0) Color(current.color) else MaterialTheme.colorScheme.primary
            DetailTitle(if (shift != null) RowText.shift(shift.title) ?: "Turno" else com.platinum20.dashboard.calendar.Trips.title(current.title, current.description + "\n" + current.location), tint)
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
            WhenHeroCard(if (tripOn) WhenHero.train(from, to, live, nowMs, zone) else WhenHero.of(from, to, current.allDay, nowMs, zone))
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
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = Urgent.current, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(14.dp))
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
                        DetailRow(Icons.Outlined.Repeat, repeat ?: com.platinum20.dashboard.notes.WhenText.repeat(null))
                    }
                    Sep()
                    DetailRow(Icons.Outlined.Notifications, com.platinum20.dashboard.notes.WhenText.alert(current.reminders))
                    // La stazione di partenza è già nel viaggio.
                    if (current.location.isNotBlank() && !current.location.trim().equals(trip?.from, ignoreCase = true)) {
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
                DetailNote("Questo calendario è di sola lettura: l'evento si può guardare ma non modificare.")
            }
            // Le note che citano questo evento, turno o treno con "@" (2026-11-23).
            CitedIn(listOf(com.platinum20.dashboard.notes.NoteFormat.APP_LINK + com.platinum20.dashboard.Routes.calendarEvent(eventId)), Modifier.padding(top = 12.dp))
            // Gli appunti di questa cosa (idea 1, 2026-11-23): "portare badge" sta sul turno, non altrove.
            // Sempre l'ultima card della pagina, anche dopo "Citato in" (Antonio, 2026-11-23).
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
        }
    }
}

/** Nuovo evento ([eventId] null) o modifica, salvato nel calendario del telefono. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditScreen(
    eventId: Long?,
    day: LocalDate,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    val zone = ZoneId.systemDefault()
    var calendars by remember { mutableStateOf<List<CalendarInfo>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<EventDraft?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var granted by remember { mutableStateOf(CalendarRepository.hasPermission(context) && CalendarRepository.canWrite(context)) }
    var status by remember { mutableStateOf(PermissionStatus.DENIED) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        granted = result.values.all { it } || (CalendarRepository.hasPermission(context) && CalendarRepository.canWrite(context))
        status = statusAfter(context, granted, Manifest.permission.WRITE_CALENDAR)
    }
    // Tornando da Info app con il permesso acceso, il modulo si apre da solo.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!granted && CalendarRepository.hasPermission(context) && CalendarRepository.canWrite(context)) granted = true
    }
    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
    }
    LaunchedEffect(granted) {
        if (!granted) return@LaunchedEffect
        calendars = CalendarRepository.writableCalendars(context)
        if (draft == null) {
            draft = if (eventId != null) {
                CalendarRepository.event(context, eventId)?.let { EventDraft.from(it, zone) }
            } else {
                calendars.firstOrNull()?.let { EventDraft.new(it.id, day) }
            }
        }
        loaded = true
    }

    fun save() {
        val current = draft ?: return
        val problem = current.problem()
        if (problem != null) {
            error = problem
            return
        }
        saving = true
        scope.launch {
            val id = CalendarRepository.save(context, current, zone)
            saving = false
            if (id != null) {
                haptic(Haptic.CONFIRM)
                onDone()
            } else {
                error = "Il calendario non ha accettato l'evento. Riprova."
            }
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.imePadding().pageFloor(),
        bottomBar = { KeyboardBarSwap(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), richBarShown()) {} },
        topBar = {
            TopAppBar(
                title = { Text(if (eventId == null) "Nuovo evento" else "Modifica evento") },
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.Outlined.Close, contentDescription = "Chiudi") }
                },
                actions = {
                    if (draft != null) TextButton(onClick = ::save, enabled = !saving) { Text("Salva") }
                },
            )
        },
    ) { inner ->
        val current = draft
        when (CalendarPermission.editPage(granted, loaded, current != null)) {
            EditPage.ASK -> CalendarMessage(
                modifier = Modifier.padding(inner),
                text = "Per salvare gli eventi Canvas deve poter scrivere nel calendario del telefono.",
                action = CalendarPermission.actionLabel(status),
                onAction = {
                    if (status == PermissionStatus.BLOCKED) openAppInfo(context)
                    else launcher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                },
            )
            EditPage.LOADING -> Box(Modifier.padding(inner).fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { LoadingPulse() }
            EditPage.MISSING -> Text(
                if (eventId != null) "Questo evento non c'è più."
                else "Sul telefono non c'è un calendario in cui scrivere: aggiungi un account (per esempio Google) nelle impostazioni.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(inner).padding(24.dp),
            )
            EditPage.FORM -> EventForm(
                draft = current!!,
                calendars = calendars,
                error = error,
                isNew = eventId == null,
                onChange = { draft = it; error = null },
                onSave = ::save,
                modifier = Modifier.padding(inner),
            )
        }
    }
}

@Composable
private fun EventForm(
    draft: EventDraft,
    calendars: List<CalendarInfo>,
    error: String?,
    isNew: Boolean,
    onChange: (EventDraft) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = ZoneId.systemDefault()
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }
    val toggle = hapticToggle { onChange(draft.copy(allDay = it)) }

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = draft.title,
            onValueChange = { onChange(draft.copy(title = it)) },
            label = { Text("Titolo") },
            singleLine = true,
            isError = error != null && draft.title.isBlank(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            colors = canvasFieldColors(),
            modifier = Modifier.fillMaxWidth().autoFocus(isNew),
        )
        CanvasCard(Modifier.fillMaxWidth()) {
            if (draft.recurring) {
                DetailRow(Icons.Outlined.Repeat, "Si ripete: qui cambi titolo, luogo e note di tutta la serie; gli orari restano quelli del calendario.")
            } else {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { toggle(!draft.allDay) }
                        .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Tutto il giorno", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = draft.allDay, onCheckedChange = toggle)
                }
                RowDivider()
                TimeRow("Inizio", draft.start, draft.allDay) { pickStart = true }
                RowDivider()
                TimeRow("Fine", draft.end, draft.allDay) { pickEnd = true }
            }
            if (calendars.size > 1 && isNew) {
                RowDivider()
                val chosen = calendars.firstOrNull { it.id == draft.calendarId }
                // La scelta del calendario sale nel solito fumetto in basso, come ogni menu di Canvas.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            ActionBubble.show(
                                BubbleHead("Calendario", "dove salvarlo"),
                                choice("Calendario", *calendars.map { cal ->
                                    BubbleChip(cal.name, selected = cal.id == draft.calendarId) { onChange(draft.copy(calendarId = cal.id)) }
                                }.toTypedArray()),
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ColorDot(chosen?.color ?: 0)
                    Spacer(Modifier.width(14.dp))
                    Text(chosen?.name.orEmpty(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text("Calendario", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        OutlinedTextField(
            value = draft.location,
            onValueChange = { onChange(draft.copy(location = it)) },
            label = { Text("Luogo") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Place, contentDescription = null) },
            colors = canvasFieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        // Le note con punti e voci da spuntare, la barra delle righe sopra la tastiera (1.555).
        var notesField by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(draft.description)) }
        if (notesField.text != draft.description) notesField = androidx.compose.ui.text.input.TextFieldValue(draft.description)
        Column(
            Modifier
                .fillMaxWidth()
                .border(glassRim(), RoundedCornerShape(4.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text("Note", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            RichNoteField(
                value = notesField,
                onValueChange = { v ->
                    notesField = v
                    if (v.text != draft.description) onChange(draft.copy(description = v.text))
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                placeholder = "Scrivi qui…",
                minHeight = 72.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        GlassButton(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Salva nel calendario") }
        Spacer(Modifier.height(16.dp))
    }

    fun LocalDateTime.millis() = atZone(zone).toInstant().toEpochMilli()
    fun Long.local() = Instant.ofEpochMilli(this).atZone(zone).toLocalDateTime()
    if (pickStart) {
        val close = { pickStart = false }
        if (draft.allDay) {
            DatePickDialog(draft.start.toLocalDate(), onDismiss = close) { date ->
                // Spostando l'inizio la durata resta la stessa.
                val days = java.time.temporal.ChronoUnit.DAYS.between(draft.start.toLocalDate(), draft.end.toLocalDate())
                onChange(draft.copy(start = date.atStartOfDay(), end = date.plusDays(days).atStartOfDay()))
                close()
            }
        } else {
            DateTimePickDialog(draft.start.millis(), onDismiss = close) { picked ->
                val length = java.time.Duration.between(draft.start, draft.end)
                val start = picked.local()
                onChange(draft.copy(start = start, end = start.plus(length)))
                close()
            }
        }
    }
    if (pickEnd) {
        val close = { pickEnd = false }
        if (draft.allDay) {
            DatePickDialog(draft.end.toLocalDate(), onDismiss = close) { date ->
                onChange(draft.copy(end = date.atStartOfDay()))
                close()
            }
        } else {
            DateTimePickDialog(draft.end.millis(), onDismiss = close) { picked ->
                onChange(draft.copy(end = picked.local()))
                close()
            }
        }
    }
}

@Composable
private fun TimeRow(label: String, value: LocalDateTime, allDay: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .bouncyPress(0.98f)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            value.toLocalDate().format(shortDayFormat) + if (allDay) "" else "  ${value.format(clockFormat)}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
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
