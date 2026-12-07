package com.platinum20.dashboard.ui.screens

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.calendar.CalendarAsk
import com.platinum20.dashboard.settings.AppSettings
import com.platinum20.dashboard.settings.HomeCard
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.CalendarRepository
import com.platinum20.dashboard.notes.NotesData
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.Repeat
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.today.Briefing
import com.platinum20.dashboard.today.Upcoming
import com.platinum20.dashboard.today.UpcomingItem
import com.platinum20.dashboard.today.BriefKind
import com.platinum20.dashboard.capture.CaptureMode
import com.platinum20.dashboard.capture.captureTarget
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.platinum20.dashboard.autofill.AutoFill
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.layout.PaddingValues

/** Gli impegni di oggi e di domani, condivisi tra "Adesso" e l'agenda. */
class AgendaState(
    val granted: Boolean,
    /** null finché non sono stati letti (o manca il permesso). */
    val today: List<CalendarEvent>?,
    val tomorrow: List<CalendarEvent>?,
    val requestPermission: () -> Unit,
) {
    /**
     * Gli impegni di oggi; vuoto se non c'è niente da dire. La sera, finiti tutti, l'agenda sparisce:
     * domani e i giorni dopo li elenca "Prossimi giorni".
     */
    fun shown(now: LocalDateTime = LocalDateTime.now()): List<CalendarEvent> {
        val list = today.orEmpty()
        if (now.hour < Briefing.EVENING_HOUR) return list
        val nowMs = now.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return if (list.none { it.allDay || it.end > nowMs }) emptyList() else list
    }

    /** Con il permesso e nessun impegno la card sparisce: non serve leggere "nessun impegno". */
    val hasContent: Boolean get() = !granted || shown().isNotEmpty()
}

@Composable
fun rememberAgenda(refreshKey: Int = 0): AgendaState {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(CalendarRepository.hasPermission(context)) }
    var today by remember { mutableStateOf<List<CalendarEvent>?>(null) }
    var tomorrow by remember { mutableStateOf<List<CalendarEvent>?>(null) }
    var reload by remember { mutableStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        reload++
        if (!it && CalendarAsk.shouldHide(CalendarAsk.recordDenial(context))) hideAgenda(context)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = CalendarRepository.hasPermission(context)
        reload++
    }
    LaunchedEffect(granted, reload, refreshKey) {
        if (granted) {
            val day = LocalDate.now()
            today = CalendarRepository.eventsOn(context, day)
            tomorrow = CalendarRepository.eventsOn(context, day.plusDays(1))
        }
    }
    return AgendaState(granted, today, tomorrow) { launcher.launch(Manifest.permission.READ_CALENDAR) }
}

/** Niente più inviti per il calendario: si può sempre consentire da Info app. */
internal fun hideAgenda(context: Context) {
    CalendarAsk.setOff(context)
    CaptureFeedback.tell(context, "Ok, niente calendario: lo puoi consentire da Info app", actionLabel = "Info app", action = { openAppInfo(context) })
}

/** Scadenza di un promemoria, in rosso se già passata. */
@Composable
fun DueText(dueAt: Long, repeat: Repeat? = null) {
    val overdue = dueAt < System.currentTimeMillis()
    Text(
        (if (overdue) "Scaduto · " else "") + dueLabel(dueAt) + (repeat?.let { " · ${it.label}" } ?: ""),
        style = MaterialTheme.typography.labelMedium,
        color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * Il calendario in Home (Antonio): un'unica card con il mese, poi Oggi sempre in cima
 * (gli impegni, le cose in ritardo, i promemoria e le note senza data), poi le
 * cose di domani e comunque le prossime 3. Oggi si mostra tutto, anche se è tanto. Toccando la card si apre il calendario intero.
 */
@Composable
internal fun CalendarCard(
    groups: List<DueDay>,
    today: LocalDate,
    onOpenAll: () -> Unit,
    habits: List<com.platinum20.dashboard.notes.Habit> = emptyList(),
) {
    val open = rememberDueOpen()
    val inApp = LocalInAppNav.current
    // Tenendo premuta una riga: il fumetto con le sue azioni, uguale alla pagina intera (Antonio, 2026-11-12).
    val rowActions = rememberRowActions { e -> inApp?.openEvent?.invoke(e) }
    val openItem = rememberOpenItem()
    // Oggi come nella pagina, niente nascosto: anche le cose spuntate oggi (Antonio, 1.400 e 2026-11-10).
    val pending = groups.filter { it.rows.isNotEmpty() }
    // Niente segno del mese in cima: il mese è già scritto in alto nella Home (Antonio, 2026-11-10). Il mese dopo sì.
    // Le cose senza scadenza non stanno nei giorni: hanno la card "Per dopo" (LaterCard, Antonio 2026-11-12).
    // Un nuovo ritardo letto ridisegna le righe dei treni con gli orari spostati.
    val trains by com.platinum20.dashboard.trips.TrainLive.statuses.collectAsState()
    val allNotes by com.platinum20.dashboard.notes.NotesStore.data.collectAsState()
    val itemColors by com.platinum20.dashboard.notes.ItemColors.colors.collectAsState()
    val all = remember(pending, today, trains, allNotes.notes, itemColors) { timelineEntries(pending.withoutLoose().let { if (habits.isEmpty()) it.withoutEmptyToday(today) else it }, today, notes = allNotes.notes, colors = itemColors) }
    val todayCount = all.count { it.second.day == today && !it.first.past }
    // Dopo oggi tutto domani e sempre le prossime 3 cose, anche più avanti (Antonio, 2026-11-22).
    val (later, _) = calendarCardCut(all.drop(todayCount).map { it.second.day }, today)
    val shown = all.take(todayCount + later)
    // In fondo a OGGI, come nella pagina: le abitudini in una riga (punto 19, il tocco apre il fumetto per segnarle).
    val extraAt = todayCount
    val extras = buildList<Triple<TimelineEntry, (() -> Unit)?, () -> Unit>> {
        if (habits.isNotEmpty()) add(Triple(
            TimelineEntry(key = "habits", kind = BriefKind.HABIT, text = habitsLine(habits, today), dayLabel = null),
            null, { showHabits(habits, today) { openItem(ItemKind.HABIT, it.id) } },
        ))
    }
    fun <T> withExtras(list: List<T>, items: List<T>): List<T> =
        if (extraAt < 0) list else list.toMutableList().apply { addAll(extraAt.coerceAtMost(size), items) }
    TimelineCard(
        // Il nome in cima come le altre card (Antonio, 2026-11-12: prima era senza titolo), poi OGGI.
        "Agenda",
        withExtras(shown.map { it.first }, extras.map { it.first }).keepJoinsWhole(),
        onOpenAll,
        empty = "Niente in programma · aggiungilo col +",
        // La card si allarga fino a diventare la pagina Calendario (e ci torna chiudendola).
        modifier = Modifier.sharedItem(SharedKeys.CALENDAR, rounded = true).captureTarget(CaptureMode.TASK).captureTarget(CaptureMode.DATE).captureTarget(CaptureMode.PARCEL)
            .captureTarget(CaptureMode.EVENT).captureTarget(CaptureMode.NOTE),
        // Anche le cose fatte: toccando di nuovo la spunta tornano da fare.
        // Si spuntano solo le cose senza data: promemoria e date passano da soli, come gli eventi (1.376).
        ticks = withExtras(shown.map { (_, row) -> row.task?.takeIf { it.tickable }?.let { tickTask(it.id) } }, extras.map { it.second }),
        // Toccando una riga si apre proprio quella cosa (le sue azioni sono nel suo "Altro"); il resto della card apre il calendario intero.
        rows = withExtras(shown.map { (_, row) -> { if (row.today) onOpenAll() else open(row) } }, extras.map { it.third }),
        // Tenendo premuto fuori dalle righe (o su OGGI): il calendario intero (lo scorrimento dei giorni non è piaciuto, 1.482).
        onLongOpen = onOpenAll,
        // Tenendo premuta una cosa: il fumetto delle sue azioni (Antonio, 2026-11-12); le abitudini aprono il loro.
        rowLongs = withExtras(shown.map { (_, row) -> if (row.today) null else ({ rowActions(row) }) }, extras.map { it.third }),
        // Niente più "Altre N a novembre" in fondo (Antonio, 2026-11-12): quante cose ci sono da oggi a fine mese,
        // a destra del titolo come in Per dopo.
        count = calendarMonthCount(all.map { it.second }, today).takeIf { it > 0 }?.let { calendarCountLabel(it, today) },
    )
}

/**
 * Che cosa apre il tocco su una riga del calendario, uguale in Home e nella pagina intera: la scheda della cosa,
 * la nota (o il video salvato, che parte).
 */
@Composable
internal fun rememberDueOpen(): (DueRow) -> Unit {
    val context = LocalContext.current
    val inApp = LocalInAppNav.current
    val openItem = rememberOpenItem()
    return { row ->
        when {
            row.event != null -> inApp?.openEvent?.invoke(row.event)
            row.task != null -> openItem(ItemKind.TASK, row.task.id)
            row.parcel != null -> openItem(ItemKind.PARCEL, row.parcel.id)
            row.note != null -> {
                val saved = com.platinum20.dashboard.capture.SavedLinks.find(row.note.text)
                if (saved != null) com.platinum20.dashboard.capture.SavedLinks.open(context, saved) { inApp?.openRoute?.invoke(it) }
                else inApp?.openRoute?.invoke(Routes.noteEdit(row.note.id))
            }
            row.simRenewal -> inApp?.openRoute?.invoke(Routes.SIM)
        }
    }
}

/**
 * La card con la linea del tempo, uguale in Oggi e nella pagina Note (Antonio): il titolo sopra, a destra
 * quanto c'è, dentro le prime righe. Si tocca ovunque per aprire la sezione, senza link in fondo.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TimelineCard(
    /** null = niente riga del titolo: la card comincia dalle righe (il Calendario in Home). */
    title: String?,
    entries: List<TimelineEntry>,
    onOpen: () -> Unit,
    empty: String,
    modifier: Modifier = Modifier,
    count: String? = null,
    /** Per ogni riga, la spunta: le cose da fare si fanno dalla card, senza entrare (Antonio). */
    ticks: List<(() -> Unit)?> = emptyList(),
    /** Per ogni riga, che cosa apre toccarla (la sua scheda); null = come il resto della card, la pagina intera. */
    rows: List<(() -> Unit)?> = emptyList(),
    /** Tenendo premuta la card fuori dalle righe: la pagina intera. */
    onLongOpen: (() -> Unit)? = null,
    /** Per ogni riga, tenendola premuta: il fumetto delle sue azioni (uguale alla pagina intera). */
    rowLongs: List<(() -> Unit)?> = emptyList(),
    /** L'ultima riga, "Altre 8 a novembre": quello che non sta nella card; toccandola si apre la pagina. */
    footer: String? = null,
    /** Accanto al titolo, a destra; se c'è vince su [count]. */
    titleTrailing: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
    /** In fondo alla card, sotto le righe: la sezione Senza scadenza del Calendario. */
    bottom: (@Composable () -> Unit)? = null,
) {
    val haptic = rememberHaptic()
    // Il titolo dentro la card, non più un'etichetta fuori (1.404, punto 7 B).
    // Toccando la card ovunque, anche sul titolo, si apre la sezione (come Per dopo, Antonio 2026-11-12).
    val longOpen = onLongOpen?.let { open -> { haptic(Haptic.LONG_PRESS); open() } }
    CanvasCard(modifier.fillMaxWidth(), onClick = onOpen, onLongClick = longOpen) {
        if (title != null) CardTitle(title, opens = true, trailing = titleTrailing ?: {
            if (count != null) Text(count, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 4.dp))
        })
        // Sotto la linea del tempo il triplo di spazio vuoto di prima (Antonio 2026-11-20): la card respira.
        Column(Modifier.padding(top = if (title == null) 4.dp else 0.dp, bottom = 18.dp)) {
            if (entries.isEmpty()) {
                Text(
                    empty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
            FlashNewRows(entries.map { it.key })
            entries.forEachIndexed { index, entry ->
                val row = rows.getOrNull(index)
                // La linea del tempo esce un po' sopra la prima riga e sotto l'ultima (1.539, Antonio): continua oltre la card.
                TimelineRow(entry, top = true, bottom = true, onClick = row?.let { open -> { haptic(Haptic.TICK); open() } } ?: onOpen, onIcon = ticks.getOrNull(index), monthTick = false, onLongClick = rowLongs.getOrNull(index) ?: onLongOpen, sharedScope = SharedRows.HOME)
            }
            footer?.let { text ->
                Text(
                    "$text ›",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { haptic(Haptic.TICK); onOpen() }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
        bottom?.invoke()
    }
}

/** La spunta di una cosa da fare dentro una card: la segna fatta (la vibrazione la dà la riga, subito). */
@Composable
internal fun tickTask(id: Long): () -> Unit = { com.platinum20.dashboard.notes.NotesStore.toggleTask(id) }
