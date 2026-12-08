package com.platinum20.dashboard.ui.screens

import com.platinum20.dashboard.notes.NoteText
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.BasicTextField
import com.platinum20.dashboard.Routes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist as ChecklistIcon
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.OutlinedIconToggleButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import java.time.LocalDateTime
import java.util.Locale
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.gestures.scrollBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Event
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.filled.PushPin as PushPinFilled
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.platinum20.dashboard.notes.DateIdeas
import com.platinum20.dashboard.notes.ReceiptReader
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import com.platinum20.dashboard.notes.HabitIdea
import com.platinum20.dashboard.notes.HabitIdeas
import com.platinum20.dashboard.notes.DateIdea
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.platinum20.dashboard.notes.Checklist
import com.platinum20.dashboard.notes.Habit
import com.platinum20.dashboard.notes.HabitReminder
import com.platinum20.dashboard.notes.Note
import com.platinum20.dashboard.notes.Parcel
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.TaskItem
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.launch
import androidx.compose.material3.Tab
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.key
import androidx.compose.ui.unit.sp
import com.platinum20.dashboard.capture.captureTarget
import com.platinum20.dashboard.capture.SavedLink
import com.platinum20.dashboard.capture.SavedLinks
import com.platinum20.dashboard.media.ResumeKind
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Podcasts
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.CalendarRepository
import com.platinum20.dashboard.calendar.CalendarAsk
import androidx.lifecycle.repeatOnLifecycle
import com.platinum20.dashboard.capture.CaptureDialog
import com.platinum20.dashboard.capture.CaptureMode
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.capture.CaptureNotice
import com.platinum20.dashboard.capture.CaptureGuess
import com.platinum20.dashboard.capture.CaptureSave
import com.platinum20.dashboard.capture.CaptureResult
import com.platinum20.dashboard.notes.QuickParse
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import kotlin.math.roundToInt
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.foundation.border

/**
 * Il calendario unico (1.314, Antonio): tutto in una pagina sola. Sopra il passato (cose fatte, eventi
 * finiti), poi OGGI con le cose in ritardo, i promemoria e le note senza data, sotto i giorni
 * che arrivano. Ogni mese ha il suo segno con quanto hai speso; toccandolo si apre il riepilogo del mese.
 * Si apre dalla card Calendario della Home. Si scrive con il + della barra e il tipo lo sceglie Canvas da solo.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NotesScreen(
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenNote: (Long?) -> Unit,
    onOpenEvent: (CalendarEvent) -> Unit = {},
) {
    val context = LocalContext.current
    NotesStore.init(context)
    val data by NotesStore.data.collectAsStateWithLifecycle()
    val inApp = LocalInAppNav.current
    val scope = rememberCoroutineScope()

    // Eliminare è immediato, ma per qualche secondo si può tornare indietro: lo stesso fumetto di vetro
    // in fondo delle conferme del +, chiudibile di lato, senza il pallino che vola.
    fun offerUndo(message: String, restore: () -> Unit) {
        CaptureFeedback.show(
            CaptureNotice(CaptureMode.NOTE, message, undo = { restore() }, icon = Icons.Outlined.Delete, fly = false),
        )
    }

    fun offerUndo(removed: List<TaskItem>, message: String) {
        if (removed.isNotEmpty()) offerUndo(message) { NotesStore.restoreTasks(removed) }
    }

    // Una nota eliminata dal suo editor: l'"Annulla" compare qui, appena si torna alla lista.
    LaunchedEffect(Unit) {
        DeletedNote.take()?.let { note -> offerUndo("Nota nel Cestino") { NotesStore.restoreNote(note) } }
    }

    val endOfDay = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val overdue = data.openTasks.count { (it.dueAt ?: Long.MAX_VALUE) < System.currentTimeMillis() }
    val dueToday = data.openTasks.count { (it.dueAt ?: Long.MAX_VALUE) < endOfDay } - overdue

    val habitRows = habitItems(data.habits, onDeleted = { h -> offerUndo("Abitudine eliminata") { NotesStore.restoreHabit(h) } })
    // Ogni cosa si apre a schermo intero, come gli eventi del calendario.
    val openItem = rememberOpenItem()
    val haptic = rememberHaptic()
    // Tenendo premuta una riga della linea del tempo: il fumetto di vetro in basso con le azioni (Antonio).
    val rowActions = rememberRowActions(onOpenEvent)
    // Gli eventi del calendario sono cose con scadenza come le altre: si rileggono ogni volta che si torna qui,
    // ma la pagina parte da quelli già letti, così le card sono subito alla loro grandezza e non si allargano.
    var events by remember { mutableStateOf(NotesEvents.cached(context)) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            events = NotesEvents.load(context)
            // Un evento appena messo col "+" (che non lascia la pagina) o arrivato dal telefono: si vede subito.
            com.platinum20.dashboard.calendar.CalendarChanges.watch(context)
            com.platinum20.dashboard.calendar.CalendarChanges.version.drop(1).collect { events = NotesEvents.load(context) }
        }
    }
    // Un turno messo o tolto su Creators Pro: il calendario si ridisegna subito, e con la pagina aperta si rilegge.
    remember { com.platinum20.dashboard.shifts.ShiftStore.init(context) }
    val workShifts by com.platinum20.dashboard.shifts.ShiftStore.shifts.collectAsStateWithLifecycle()
    val workPay by com.platinum20.dashboard.shifts.ShiftStore.pay.collectAsStateWithLifecycle()
    LaunchedEffect(workShifts, workPay) { events = NotesEvents.load(context) }
    AutoRefresh(everyMs = com.platinum20.dashboard.shifts.ShiftStore.STALE_MS) {
        val work = com.platinum20.dashboard.shifts.ShiftStore
        if (work.linked.value && !work.expired.value && work.isStale()) com.platinum20.dashboard.shifts.CreatorsLink.refresh(context)
    }
    val openRow = rememberDueOpen()
    remember { com.platinum20.dashboard.sim.SimStore.init(context) }
    val sim by com.platinum20.dashboard.sim.SimStore.status.collectAsStateWithLifecycle()
    val simLinked by com.platinum20.dashboard.sim.SimStore.linked.collectAsStateWithLifecycle()
    // Calcolati una volta per dati e giorno, non a ogni ricomposizione (toccare un filtro rifaceva tutto).
    val day = LocalDate.now()
    val timeline = remember(data, events, sim, simLinked, day) {
        dueDays(
            data.tasks, data.parcels, events, simRenewal = sim?.renewal?.takeIf { simLinked },
            withToday = true, notes = data.notes, endRows = true,
        )
    }
    // Sopra, scorrendo in su, il passato: cose fatte, pacchi arrivati, eventi finiti.
    val past = remember(data, events, day) { pastDays(data.tasks, data.parcels, events, withToday = true) }
    // Dove comincia "adesso" dentro la card della linea del tempo: la pagina si apre lì, non dal passato.
    val shiftsExpired by com.platinum20.dashboard.shifts.ShiftStore.expired.collectAsStateWithLifecycle()
    // La riga Abitudini dentro OGGI: chiusa dice quante ne hai fatte, aperta mostra le abitudini una per una.
    var habitsOpen by rememberSaveable { mutableStateOf(false) }
    // Quanto c'è sotto "OGGI" nella linea del tempo: sotto serve spazio perché oggi stia in cima allo schermo.
    var below by remember { mutableStateOf<Int?>(null) }
    var startedAtNow by remember { mutableStateOf(false) }
    // Senza il permesso del calendario qui c'è l'invito (prima stava nella pagina Calendario).
    var calendarGranted by remember { mutableStateOf(CalendarRepository.hasPermission(context)) }
    val calendarAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        calendarGranted = it
        if (it) scope.launch { events = NotesEvents.load(context) }
        else if (CalendarAsk.shouldHide(CalendarAsk.recordDenial(context))) hideAgenda(context)
    }
    val calendarOff by CalendarAsk.off.collectAsStateWithLifecycle()
    // Lista, mese, settimana o anno (le quattro icone in alto a destra, 2026-12-08): si riapre nell'ultima scelta.
    val view by com.platinum20.dashboard.settings.AppSettings.agendaView.collectAsStateWithLifecycle()
    val monthView = view == AgendaView.MONTH
    // «Solo i turni» dal fumetto di una riga (bozza B, Antonio 2026-12-07): vale finché resti nella pagina.
    var only by remember { mutableStateOf<AgendaOnly?>(null) }
    LaunchedEffect(only) { BarPill.filter = only?.let { k -> BarPill.Pill(filterPill("Solo ${k.short}")) { only = null } } }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { BarPill.filter = null } }
    val onlyRow: (DueRow) -> BubbleAction? = { r ->
        agendaOnlyOf(r)?.let { k ->
            if (only == k) act(BubbleGroup.VAI, Icons.Outlined.FilterListOff, "Mostra tutto", "torna a tutta l'Agenda") { only = null }
            else act(BubbleGroup.VAI, Icons.Outlined.FilterList, "Solo ${k.many}", "nasconde il resto dell'Agenda") { only = k }
        }
    }
    // «Apri» nella bolla di un giorno del mese: torna alla lista, su quel giorno.
    var jumpTo by remember { mutableStateOf<LocalDate?>(null) }
    // Il mese che si sta guardando nella vista a mese: col tasto si torna alla lista dal suo primo giorno.
    var shownMonth by remember { mutableStateOf<java.time.YearMonth?>(null) }
    // Il contrario: il mese del giorno in cima alla lista; col tasto il mese si apre lì, non su oggi (Antonio, 2026-12-03).
    var listMonth by remember { mutableStateOf<java.time.YearMonth?>(null) }
    // Il giorno che si sta guardando, in qualunque vista: cambiando vista si resta lì (Antonio, 2026-12-08).
    var anchor by remember { mutableStateOf<LocalDate?>(null) }
    var listDay by remember { mutableStateOf<LocalDate?>(null) }
    fun switchTo(next: AgendaView) {
        val today = LocalDate.now()
        val from = when (view) {
            AgendaView.LIST -> listDay?.takeIf { YearMonth.from(it) != YearMonth.from(today) || it.isAfter(today) } ?: today
            else -> anchor ?: today
        }
        anchor = from
        if (next == AgendaView.LIST) jumpTo = from.takeIf { it != today }
        com.platinum20.dashboard.settings.AppSettings.setAgendaView(next)
    }

    val barScroll = androidx.compose.material3.TopAppBarDefaults.exitUntilCollapsedScrollBehavior(androidx.compose.material3.rememberTopAppBarState())
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        // La stessa card Calendario della Home, allargata: si apre da lì e lì si richiude.
        modifier = Modifier.sharedItem(SharedKeys.CALENDAR, rounded = true).nestedScroll(barScroll.nestedScrollConnection).pageFloor(),
        contentWindowInsets = topLevelInsets,
        // Come le altre sezioni: solo il titolo in alto, tutto il resto scorre. Dentro un tipo, il titolo
        // è il tipo con la freccia per tornare ai tre.
        topBar = {
            TopLevelBar(
                title = "Agenda",
                scrollBehavior = barScroll,
                subtitle = only?.let { k -> "Solo ${k.short}" } ?: listOfNotNull(
                    dueToday.takeIf { it > 0 }?.let { "$it oggi" },
                ).joinToString(" · ").ifEmpty { null }.takeIf { view == AgendaView.LIST },
                onBack = onBack,
                actions = {
                    AgendaViewSwitch(view, onLongPress = {
                        ActionBubble.show(
                            BubbleHead("Mostra", only?.let { "solo ${it.short}" } ?: "tutta l'Agenda"),
                            choice(
                                "Mostra",
                                BubbleChip("Tutto", selected = only == null) { only = null },
                                *AgendaOnly.entries.map { k -> BubbleChip(k.short.replaceFirstChar { it.uppercase() }, selected = only == k) { only = k } }.toTypedArray(),
                            ),
                        )
                    }) { switchTo(it) }
                },
            )
        },
    ) { inner ->
        val padding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = inner.calculateTopPadding() + 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp,
        )
        val onTaskDeleted: (TaskItem) -> Unit = { offerUndo(listOf(it), "Eliminata") }
        val done = data.tasks.filter { it.done }
        val today = LocalDate.now()
        // Le cose senza scadenza (da fare, note, foto, cose salvate) non stanno qui: sono in fondo alla card
        // Calendario della Home (Antonio, 2026-11-12). Qui solo le cose con un giorno.
        val all = remember(past, timeline) { (past + timeline).withoutLoose() }
        val groups = remember(all, only) { all.onlyOf(only) }
        // Oggi c'è sempre (almeno la sua riga): vuoto = solo quella riga e niente altro.
        val empty = all.sumOf { it.rows.size } <= 1 && data.habits.isEmpty()
        // Ogni riga è un item della lista, così si disegna solo quello che si vede: prima tutta la linea
        // (mesi di eventi) era un'unica colonna e togliere un filtro la ridisegnava intera, a scatti.
        // Un nuovo ritardo letto ridisegna le righe dei treni con gli orari spostati.
        val trains by com.platinum20.dashboard.trips.TrainLive.statuses.collectAsState()
        // Ogni minuto: le cose finite diventano tenui, le ore libere e i pallini rossi seguono l'ora (idee R2-2, 7, R2-10).
        val minute by androidx.compose.runtime.produceState(System.currentTimeMillis() / 60_000L) {
            while (true) {
                kotlinx.coroutines.delay(60_000L - System.currentTimeMillis() % 60_000L)
                value = System.currentTimeMillis() / 60_000L
            }
        }
        val itemColors by com.platinum20.dashboard.notes.ItemColors.colors.collectAsState()
        val entries = remember(groups, today, trains, data.notes, minute, itemColors) {
            timelineEntries(groups, today, months = true, notes = data.notes, colors = itemColors, marks = true)
        }
        val entryKeys = remember(entries) { timelineKeys(entries.map { it.first.key }) }
        // Tenendo premuto il nome di un giorno: aggiungere qualcosa proprio lì, o mandare la giornata a qualcuno.
        val showDay: (LocalDate, String) -> Unit = { day, label ->
            val nice = day.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM", java.util.Locale.ITALIAN))
            // "Domani · mercoledì 2 dicembre"; un giorno già scritto per intero ("Gio 3") resta solo col nome lungo.
            val name = if (label == "Domani" || label == "Ieri" || label == "Oggi") "$label · $nice" else nice.replaceFirstChar { it.uppercase() }
            val title = name
            val text = dayShareText(title, entries.filter { (e, r) -> r.day == day && !r.today && !e.todayHeader }.map { (e, _) -> e.time to e.text })
            val add = dayAddPrefix(day, today)
            ActionBubble.source = "day:${day.toEpochDay()}"
            ActionBubble.show(
                BubbleHead("Giorno", name),
                *listOfNotNull(
                    add?.let {
                        act(BubbleGroup.CREA, Icons.Outlined.Add, "Aggiungi in questo giorno", "Il + con la data già scritta") {
                            com.platinum20.dashboard.capture.CaptureComposer.open(it)
                        }
                    },
                    Slot.shareText(context, text),
                ).toTypedArray(),
            )
        }
        // Quando la pagina si è aperta o ha caricato un altro pezzo di calendario: le righe arrivate così non sono «nuove».
        val grewAt = remember { longArrayOf(android.os.SystemClock.uptimeMillis()) }
        // Quello che compare di nuovo (salvato col +, arrivato dalla banca) si accende un attimo.
        FlashNewRows(entries.map { it.first.key })
        // Arrivato da solo mentre guardi (il calendario del telefono, un pacco): la lista resta ferma e in cima
        // «↑ 2 nuove» porta lì (idea 86). Quello salvato col + si accende già al suo posto.
        val seenKeys = remember { arrayOfNulls<Set<String>>(1) }
        var arrived by remember { mutableStateOf(emptySet<String>()) }
        LaunchedEffect(entryKeys) {
            // Non all'apertura (il calendario si sta leggendo) né quando si carica un altro pezzo scorrendo.
            val quiet = android.os.SystemClock.uptimeMillis() - grewAt[0] > 3_000L
            val fresh = if (RowFlash.armed() || !quiet) emptyList() else RowFlash.newKeys(seenKeys[0], entryKeys)
            if (fresh.isNotEmpty()) arrived = arrived + fresh
            seenKeys[0] = entryKeys.toSet()
            arrived = arrived intersect seenKeys[0]!!
        }
        val nowAt = entries.indexOfFirst { !it.first.past }
        val invite = !calendarGranted && !(calendarOff ?: CalendarAsk.isOff(context))
        val listPadding = padding

        // Si apre sempre da adesso: il passato sta sopra, scorrendo in su.
        // Prima della linea: il suggerimento se è vuota, l'avviso dei turni scaduti e l'invito al calendario.
        val timelineIndex = (if (empty) 1 else 0) + (if (shiftsExpired) 1 else 0) + (if (invite) 1 else 0)
        // L'item con "OGGI" (null se la linea non ha un adesso dopo il passato) e l'ultima riga della linea.
        val nowItem = if (nowAt > 0) timelineIndex + nowAt else null
        // Le abitudini si fanno oggi (1.357): una riga dentro OGGI, prima dei giorni dopo. In fondo alla linea non ci si
        // arrivava mai, perché scorrendo il calendario carica un anno dopo l'altro.
        // Dalla 1.535 le abitudini stanno in "Da fare" in Home, in un posto solo (Antonio): qui non c'è più la riga.
        val showHabits = false
        val habitsAt = if (showHabits) habitsIndex(entries.map { it.second.day to it.first.past }, nowAt, today) else entries.size
        val habitCount = if (showHabits) 1 else 0
        val lastItem = timelineIndex + entries.lastIndex + habitCount
        // La lista nasce già su OGGI (1.357): niente salto né dissolvenza dopo. Sotto c'è spazio quanto lo schermo
        // finché non si misura quanto c'è davvero dopo OGGI, così il primo fotogramma è già quello giusto.
        val listState = rememberReselectListState(Routes.NOTES, initialIndex = nowItem ?: 0, topTap = false)
        LaunchedEffect(Unit) {
            androidx.compose.runtime.withFrameNanos { }
            startedAtNow = true
        }
        LaunchedEffect(nowItem, lastItem) {
            if (nowItem == null) return@LaunchedEffect
            androidx.compose.runtime.snapshotFlow {
                val info = listState.layoutInfo
                val now = info.visibleItemsInfo.firstOrNull { it.index == nowItem } ?: return@snapshotFlow null
                val last = info.visibleItemsInfo.firstOrNull { it.index == lastItem }
                if (last == null) info.viewportSize.height else last.offset + last.size - now.offset
            }.collect { if (it != null) below = it }
        }
        // Fra adesso e passato una piccola resistenza, con una vibrazione.
        // In fondo alla linea si legge un altro anno di calendario: Prossimi giorni non finisce mai.
        val nearEnd by remember(lastItem, entries.isEmpty()) {
            derivedStateOf {
                val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                entries.isNotEmpty() && last >= lastItem - NEAR_ROWS
            }
        }
        var grown by remember { mutableStateOf(0) }
        LaunchedEffect(nearEnd, grown, calendarGranted) {
            if (nearEnd && calendarGranted && NotesEvents.grow()) {
                grewAt[0] = android.os.SystemClock.uptimeMillis() + 60_000L
                val before = events.size
                events = NotesEvents.load(context)
                // Un anno intero senza niente di nuovo: il calendario è finito, ci si ferma qui.
                if (events.size == before) NotesEvents.stop()
                grewAt[0] = android.os.SystemClock.uptimeMillis()
                kotlinx.coroutines.delay(300)
                grown++
            }
        }
        // Lo stesso in cima, verso il passato (Antonio): un altro pezzo di calendario alla volta. Le righe nuove
        // entrano sopra, quindi la lista scorre di quanto è cresciuta e quello che stai guardando resta fermo.
        val nearStart by remember(timelineIndex, entries.isEmpty()) {
            derivedStateOf { startedAtNow && entries.isNotEmpty() && listState.firstVisibleItemIndex <= timelineIndex + NEAR_ROWS }
        }
        var grownPast by remember { mutableStateOf(0) }
        LaunchedEffect(nearStart, grownPast, calendarGranted) {
            if (nearStart && calendarGranted && NotesEvents.growPast()) {
                grewAt[0] = android.os.SystemClock.uptimeMillis() + 60_000L
                val before = events.size
                // Le righe hanno chiavi stabili: la lista tiene ferma quella che stai guardando da sola.
                events = NotesEvents.load(context)
                if (events.size == before) NotesEvents.stopPast()
                grewAt[0] = android.os.SystemClock.uptimeMillis()
                kotlinx.coroutines.delay(300)
                grownPast++
            }
        }
        val barrier = rememberPastBarrier(listState, nowItem ?: -1, nowItem?.let { 0 })
        // Il mese legge altro calendario come la lista: verso il passato o il futuro, un pezzo alla volta e uno solo per volta.
        var monthLoadedFrom by remember { mutableStateOf(LocalDate.now().minusDays(NotesEvents.past.toLong())) }
        val growing = remember { booleanArrayOf(false) }
        suspend fun growMonths(past: Boolean) {
            if (growing[0]) return
            if (!(if (past) NotesEvents.growPast() else NotesEvents.grow())) return
            growing[0] = true
            try {
                val before = events.size
                events = NotesEvents.load(context)
                monthLoadedFrom = LocalDate.now().minusDays(NotesEvents.past.toLong())
                // Verso il futuro: un anno intero senza niente di nuovo vuol dire che il calendario è finito.
                if (!past && events.size == before) NotesEvents.stop()
            } finally { growing[0] = false }
        }
        val grow = { past: Boolean -> if (calendarGranted) scope.launch { growMonths(past = past) } }
        // «Apri» nella bolla di un giorno: la lista, su quel giorno.
        val openInList: (LocalDate) -> Unit = { d ->
            jumpTo = d
            anchor = d
            com.platinum20.dashboard.settings.AppSettings.setAgendaView(AgendaView.LIST)
        }
        LaunchedEffect(Unit) { AgendaStart.day?.let { d -> AgendaStart.day = null; openInList(d) } }
        // Cambiando vista con un'animazione: la nuova entra appena ingrandita e si posa (Antonio: «animala carina»).
        if (view != AgendaView.LIST) androidx.compose.animation.AnimatedContent(
            view,
            transitionSpec = {
                (androidx.compose.animation.fadeIn(Motion.settle()) + androidx.compose.animation.scaleIn(Motion.settle(), initialScale = 0.96f))
                    .togetherWith(androidx.compose.animation.fadeOut(Motion.settle()))
            },
            label = "vista",
        ) { shownView ->
            when (shownView) {
                AgendaView.MONTH -> AgendaMonthView(
                    entries, today, listPadding,
                    onMonth = { shownMonth = it; anchor = anchorOfMonth(it, LocalDate.now()) },
                    startMonth = anchor?.let { YearMonth.from(it) } ?: listMonth,
                    loadedFrom = monthLoadedFrom,
                    onNearStart = { grow(true) },
                    onNearEnd = { grow(false) },
                ) { day, page ->
                    haptic(Haptic.LONG_PRESS)
                    showMonthDay(context, day, today, page, openRow, openInList)
                }
                AgendaView.WEEK -> AgendaWeekView(
                    entries, today, listPadding,
                    startDay = anchor,
                    loadedFrom = monthLoadedFrom,
                    onWeek = { anchor = anchorOfWeek(it, LocalDate.now()) },
                    onNearStart = { grow(true) },
                    onNearEnd = { grow(false) },
                    openRow = openRow,
                ) { day, page ->
                    haptic(Haptic.LONG_PRESS)
                    showDayBubble(context, day, today, page.dayRows(day), openRow, openInList)
                }
                AgendaView.YEAR -> AgendaYearView(
                    entries, today, listPadding,
                    startYear = anchor?.year,
                    loadedFrom = monthLoadedFrom,
                    onYear = { y -> anchor = if (y == LocalDate.now().year) LocalDate.now() else anchor?.takeIf { it.year == y } ?: LocalDate.of(y, 1, 1) },
                ) { month ->
                    anchor = anchorOfMonth(month, LocalDate.now())
                    com.platinum20.dashboard.settings.AppSettings.setAgendaView(AgendaView.MONTH)
                }
                AgendaView.LIST -> Box(Modifier.fillMaxSize())
            }
        }
        else Box(Modifier.fillMaxSize()) {
        // Arrivati dal mese («Apri» su un giorno): la lista parte da quel giorno, o dal primo dopo se è vuoto.
        LaunchedEffect(jumpTo, entries) {
            val day = jumpTo ?: return@LaunchedEffect
            val at = entries.indexOfFirst { (_, r) -> r.day != null && !r.day.isBefore(day) }
            if (at >= 0) listState.scrollToItem(timelineIndex + at)
            jumpTo = null
        }
        // Il margine in alto sta fuori dalla lista: così le righe del passato non si vedono sotto il titolo.
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = listPadding.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                end = listPadding.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                bottom = listPadding.calculateBottomPadding(),
            ),
            // Niente spazio fisso fra gli item: le righe della linea devono toccarsi. Gli altri item hanno il loro margine.
            modifier = Modifier.padding(top = listPadding.calculateTopPadding()).nestedScroll(barrier),
        ) {
            if (empty) {
                item(key = "empty") {
                    Box(Modifier.padding(bottom = 4.dp)) { EmptyHint(
                        "Tocca + e scrivi come parli: Canvas capisce da solo se c'è una data. \"venerdì alle 18 palestra\", " +
                            "\"compleanno di Marta 12 marzo\" o un pacco Amazon finiscono nel loro giorno; " +
                            "un'idea senza data va in fondo alla card Agenda della Home."
                    ) }
                }
            }
            // I turni vengono da Creators Pro: se l'accesso è scaduto lo dice qui, dove si guardano (1.402).
            if (shiftsExpired) {
                item(key = "shifts-status") {
                    StatusLine(
                        LinkStatus(LinkStatus.Kind.EXPIRED, "Turni: accesso a Creators Pro scaduto"),
                        action = "Rientra",
                        onAction = { inApp?.openRoute?.invoke(Routes.SHIFTS) },
                        start = 4.dp,
                    )
                }
            }
            if (invite) {
                item(key = "calendar-invite") {
                    Box(Modifier.padding(bottom = 4.dp)) {
                        CalendarInvite(
                            onAllow = { calendarAsk.launch(android.Manifest.permission.READ_CALENDAR) },
                            onLater = { hideAgenda(context) },
                        )
                    }
                }
            }
            // Prossimi giorni: la stessa linea del tempo della card di Oggi, ma con tutto.
            if (entries.isNotEmpty()) {
                // Sullo sfondo, senza card: la linea è la pagina.
                val drawEntry: @Composable androidx.compose.foundation.lazy.LazyItemScope.(Int) -> Unit = { index ->
                    val (entry, row) = entries[index]
                    // Il pallino del + atterra su OGGI.
                    val target = if (index == nowAt) Modifier.captureTarget(CaptureMode.TASK).captureTarget(CaptureMode.DATE)
                        .captureTarget(CaptureMode.PARCEL).captureTarget(CaptureMode.EVENT) else Modifier
                    // Le righe che cambiano posto (spuntate, aggiunte, filtrate) scivolano invece di saltare.
                    Column(
                        Modifier
                            .animateItem(fadeInSpec = Motion.settle(), placementSpec = Motion.settle(), fadeOutSpec = Motion.settle())
                            .fillMaxWidth().then(target).padding(bottom = if (index == entries.lastIndex) 4.dp else 0.dp),
                    ) {
                        // Il confine fra passato e adesso: la pagina si apre qui, e qui la lista fa resistenza.
                        // Il segno del mese di oggi sta sopra "OGGI", non sotto.
                        // La pagina si apre col mese in cima, subito sopra "OGGI".
                        val monthAbove = index == nowAt && index > 0 && entry.month != null && !entry.todayHeader
                        // La riga di Oggi è già il segno "OGGI".
                        if (entry.todayHeader) {
                            // Tenendo premuto OGGI: il fumetto per eliminare i promemoria già fatti (prima stava in fondo, in Completati).
                            TimelineRow(entry, top = index > 0, bottom = true, onClick = { openRow(row) },
                                onLongClick = done.takeIf { it.isNotEmpty() }?.let { finished -> {
                                    haptic(Haptic.LONG_PRESS)
                                    // Le fatte di oggi: testata e il tasto ④, come ogni fumetto.
                                    ActionBubble.show(
                                        BubbleHead("Fatte", if (finished.size == 1) "1 di oggi" else "${finished.size} di oggi"),
                                        Slot.delete {
                                            NotesStore.clearDone { t -> finished.any { it.id == t.id } }
                                            offerUndo(finished, if (finished.size == 1) "Eliminato 1 completato" else "Eliminati ${finished.size} completati")
                                        },
                                    )
                                } })
                        } else {
                        if (index == nowAt && index > 0) {
                            if (monthAbove) {
                                TimelineMonthMarker(entry.month!!)
                            }
                            TimelineNowMarker(Modifier.padding(horizontal = 16.dp))
                        }
                        val dayKey = row.day?.let { "day:${it.toEpochDay()}" }
                        TimelineRow(
                            entry,
                            top = index > 0,
                            bottom = index < entries.lastIndex,
                            onClick = { openRow(row) },
                            onLongClick = { ActionBubble.withExtra(listOfNotNull(onlyRow(row))) { rowActions(row) } },
                            onDayLongClick = row.day?.takeIf { entry.dayLabel != null }?.let { day -> { showDay(day, entry.dayLabel!!) } },
                            dayHeld = dayKey != null && ActionBubble.heldBy(dayKey),
                            showMonth = !monthAbove,
                            onIcon = row.task?.takeIf { it.tickable }?.let { task -> { NotesStore.toggleTask(task.id) } },
                        )
                        }
                    }
                }
                items(habitsAt, key = { entryKeys[it] }, contentType = { "timeline" }) { drawEntry(it) }
                if (showHabits) {
                    item(key = "habits-row") {
                        HabitsTodayRow(
                            done = data.habits.count { it.isDone(today) },
                            total = data.habits.size,
                            open = false,
                            modifier = Modifier.animateItem().captureTarget(CaptureMode.HABIT),
                            // Tenendo premuto: lo stesso fumetto, come ogni cosa con delle azioni (regola del tocco lungo).
                            onLongClick = {
                                haptic(Haptic.LONG_PRESS)
                                showHabits(data.habits, today) { openItem(ItemKind.HABIT, it.id) }
                            },
                        ) {
                            // Le abitudini si segnano dal fumetto in basso, non aprendo la lista sul posto (1.421).
                            haptic(Haptic.TICK)
                            showHabits(data.habits, today) { openItem(ItemKind.HABIT, it.id) }
                        }
                    }
                }
                items(entries.size - habitsAt, key = { entryKeys[it + habitsAt] }, contentType = { "timeline" }) { drawEntry(it + habitsAt) }
            }
            // Spazio in fondo: l'ultima riga non finisce sotto la barra.
            item(key = "bottom-space") {
                // Si apre su "OGGI" in cima allo schermo anche con poco sotto (Antonio): il resto resta vuoto.
                val density = androidx.compose.ui.platform.LocalDensity.current
                val viewport = listState.layoutInfo.viewportSize.height
                // Prima della misura: uno schermo intero, così OGGI può stare in cima già al primo fotogramma.
                val screen = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
                val room = if (below == null && nowItem != null) screen else with(density) { nowRoom(viewport, 0, below).toDp() }
                Spacer(Modifier.height(maxOf(72.dp, room)))
            }
        }
        // Le pillole sopra la lista (idee 86 e 87): in cima le righe nuove arrivate sopra, in fondo la strada per OGGI.
        val pillScope = rememberCoroutineScope()
        val firstVisible by remember { derivedStateOf { listState.firstVisibleItemIndex } }
        LaunchedEffect(firstVisible, entries, timelineIndex) {
            listMonth = listMonthAt(entries.map { it.second.day }, firstVisible - timelineIndex)
            listDay = entries.drop((firstVisible - timelineIndex).coerceAtLeast(0)).firstOrNull { it.second.day != null }?.second?.day
        }
        val above = remember(arrived, entryKeys, firstVisible, timelineIndex) {
            AgendaPills.newAbove(arrived.mapNotNull { k -> entryKeys.indexOf(k).takeIf { it >= 0 }?.plus(timelineIndex) }, firstVisible)
        }
        // Le righe nuove che si vedono già non contano più.
        LaunchedEffect(above, arrived) {
            if (arrived.isNotEmpty() && above.isEmpty()) arrived = emptySet()
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = above.isNotEmpty(),
            enter = androidx.compose.animation.fadeIn(Motion.settle()) + androidx.compose.animation.scaleIn(Motion.lively(), initialScale = 0.9f),
            exit = androidx.compose.animation.fadeOut(Motion.settle()),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = listPadding.calculateTopPadding() + 4.dp),
        ) {
            val count = above.size
            AgendaPill(AgendaPills.newLabel(maxOf(count, 1))) {
                above.firstOrNull()?.let { pillScope.launch { listState.animateScrollToItem(it) } }
                arrived = emptySet()
            }
        }
        val todayItem = if (entries.isEmpty()) null else timelineIndex + maxOf(nowAt, 0)
        val todayPill = AgendaPills.today(firstVisible, todayItem)
        // Con la barra del + la pillola «Oggi» la disegna la barra, al centro alla stessa altezza del + (Antonio,
        // 2026-12-02): disegnata qui stava sotto la barra, larga tutto lo schermo, e il tocco non arrivava.
        val withBar = LocalBarSpace.current > 0.dp
        val goToday by androidx.compose.runtime.rememberUpdatedState<() -> Unit>({ todayItem?.let { pillScope.launch { listState.animateScrollToItem(it) } } })
        if (withBar) {
            LaunchedEffect(todayPill) { BarPill.now = todayPill?.let { BarPill.Pill(it) { goToday() } } }
            androidx.compose.runtime.DisposableEffect(Unit) { onDispose { BarPill.now = null } }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = todayPill != null && !withBar,
            enter = androidx.compose.animation.fadeIn(Motion.settle()) + androidx.compose.animation.scaleIn(Motion.lively(), initialScale = 0.9f),
            exit = androidx.compose.animation.fadeOut(Motion.settle()),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPadding.calculateBottomPadding() + 12.dp),
        ) {
            var shown by remember { mutableStateOf("Oggi ↑") }
            if (todayPill != null) shown = todayPill
            AgendaPill(shown) { goToday() }
        }
        }
    }
}

/** Quante righe prima dell'inizio o della fine della linea si legge un altro pezzo di calendario. */
private const val NEAR_ROWS = 20



/**
 * Abitudini di ogni giorno: un tocco per spuntare oggi, la serie di giorni di fila, l'ultima settimana.
 * Tiene il dialogo per modificarle e restituisce le righe della lista (niente se non ce ne sono).
 */
@Composable
private fun habitItems(habits: List<Habit>, onDeleted: (Habit) -> Unit): LazyListScope.() -> Unit {
    val openItem = rememberOpenItem()
    val today = LocalDate.now()
    val haptic = rememberHaptic()
    return {
        items(habits, key = { "habit-${it.id}" }) { habit ->
            val doneToday = habit.isDone(today)
            val line = habit.statusLine(LocalDateTime.now())
            CanvasCard(
                onClick = { openItem(ItemKind.HABIT, habit.id) },
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.padding(bottom = 4.dp).fillMaxWidth().bouncyPress(0.98f),
            ) {
                Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(habit.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            line.text + HabitReminder.suffix(habit),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (line.urgent) Urgent.current else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row {
                            habit.lastDays(today).forEach { (day, done) ->
                                // Il pallino è piccolo, ma si tocca tutta la colonna (pallino e iniziale del giorno).
                                Column(
                                    Modifier
                                        .bouncyPress(0.9f)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable {
                                            haptic(if (done) Haptic.TICK else Haptic.CONFIRM)
                                            NotesStore.toggleHabit(habit.id, day)
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    // Oggi non ancora fatto: un anello, così si vede che manca.
                                    val missingToday = !done && day == today
                                    Box(
                                        Modifier
                                            .size(14.dp)
                                            .clip(RoundedCornerShape(3.5.dp))
                                            .background(
                                                when {
                                                    done -> MaterialTheme.colorScheme.primary
                                                    missingToday -> Color.Transparent
                                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                                }
                                            )
                                            .then(
                                                if (missingToday) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(3.5.dp))
                                                else Modifier
                                            ),
                                    )
                                    Text(
                                        day.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, Locale.ITALIAN),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    // La spunta quadrata di Canvas, grande perché è l'azione della scheda.
                    // Tutto il quadrato da 48 si tocca, non solo la spunta (come il tasto di prima).
                    val toggleHabit = {
                        haptic(if (!doneToday) Haptic.CONFIRM else Haptic.TICK)
                        NotesStore.toggleHabit(habit.id)
                    }
                    CheckZone(doneToday, if (doneToday) "Fatta oggi" else "Segna fatta oggi", toggleHabit, border = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

/**
 * La riga "Abitudini" dentro OGGI: quante ne hai fatte oggi su quante sono; toccandola si aprono sotto,
 * una per una con la spunta, e si richiude.
 */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun HabitsTodayRow(done: Int, total: Int, open: Boolean, modifier: Modifier = Modifier, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 180f else 0f, Motion.settle(), label = "habitsTurn")
    val line = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .bouncyPress(0.98f)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            // La linea del tempo a sinistra passa anche qui, senza buchi dentro OGGI (1.465).
            .drawBehind {
                val x = (16 + 11).dp.toPx()
                drawLine(line, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), 2.dp.toPx())
            }
            .padding(start = 44.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Autorenew,
            contentDescription = null,
            tint = if (done == total) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            "Abitudini · $done su $total",
            // TalkBack: dice cosa fa il tocco, ora che non c'è più la freccia.
            modifier = Modifier.weight(1f).semantics { contentDescription = "Abitudini, $done su $total: tocca per segnarle" },
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
/**
 * Una nota nella lista: titolo, anteprima e quando è stata toccata. Tenendo premuto sale il fumetto
 * delle azioni (fissa in alto, condividi, elimina): per le cose di "Salva nelle note" è l'unico modo di gestirle,
 * perché il loro testo con l'indirizzo canvas://open non si mostra mai in un editor.
 */
@Composable
private fun NoteCard(note: Note, onOpen: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val haptic = rememberHaptic()
    val inApp = LocalInAppNav.current
    val context = LocalContext.current
    // Una nota di "Salva nelle note": l'icona dice cos'è e il tocco riapre la cosa.
    val saved = remember(note.text) { SavedLinks.find(note.text) }
    Box(modifier) {
    CanvasCard(
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier
            .fillMaxWidth()
            .bouncyPress()
            .combinedClickable(
                onClick = onOpen,
                onLongClick = {
                    haptic(Haptic.LONG_PRESS)
                    showNoteBubble(context, note, openRoute = { r -> inApp?.openRoute?.invoke(r) })
                },
            ),
    ) {
        Row(Modifier.padding(16.dp)) {
            // L'anteprima di quello che si è salvato: copertina, miniatura del video, foto dell'articolo.
            saved?.takeIf { it.image.isNotBlank() }?.let { SavedPreview(it, it.image) }
            // La foto allegata con la graffetta.
            if (note.photo.isNotEmpty()) NotePhoto(note.photo, Modifier.padding(end = 12.dp).size(width = 96.dp, height = 64.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    saved?.takeIf { it.image.isBlank() }?.let {
                        Icon(
                            savedIcon(it),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 8.dp).size(20.dp),
                        )
                    }
                    Text(
                        note.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = if (saved != null) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (note.pinned) {
                        Icon(
                            Icons.Outlined.PushPin,
                            contentDescription = "Fissata",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Checklist.progressLabel(note.text)?.let { progress ->
                    Text(
                        progress,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (note.body.isNotBlank()) {
                    Text(
                        Checklist.preview(note.body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    relativeTime(Instant.ofEpochMilli(note.updatedAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    }
}

/**
 * La miniatura a sinistra di una nota salvata: quadrata per musica, radio e podcast, larga per
 * video e articoli. Sopra, la piccola icona che dice cos'è.
 */
@Composable
private fun SavedPreview(link: SavedLink, image: String) {
    val square = link is SavedLink.Media && link.item.kind in setOf(ResumeKind.MUSIC, ResumeKind.SPOTIFY, ResumeKind.RADIO, ResumeKind.PODCAST)
    Box(
        Modifier
            .padding(end = 12.dp)
            .size(width = if (square) 64.dp else 96.dp, height = 64.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        coil3.compose.AsyncImage(
            model = image,
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Icon(
            savedIcon(link),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(3.dp)
                .size(14.dp),
        )
    }
}

private fun savedIcon(link: SavedLink) = when (link) {
    is SavedLink.Article -> Icons.AutoMirrored.Outlined.Article
    is SavedLink.Media -> when (link.item.kind) {
        ResumeKind.VIDEO, ResumeKind.YOUTUBE -> Icons.Outlined.SmartDisplay
        ResumeKind.MUSIC, ResumeKind.SPOTIFY -> Icons.Outlined.MusicNote
        ResumeKind.RADIO -> Icons.Outlined.Radio
        ResumeKind.PODCAST -> Icons.Outlined.Podcasts
    }
}

/** Riga sotto il titolo di una data: "12 marzo · compie 30 anni" o "· ogni anno". */
fun com.platinum20.dashboard.notes.TaskItem.dateLine(): String = (nextDay()?.let(::longDate) ?: "Senza data") + when {
    repeat != com.platinum20.dashboard.notes.Repeat.YEARLY -> ""
    else -> yearsAtNext()?.let { " · compie $it anni" } ?: " · ogni anno"
}


@Composable
private fun EmptyHint(text: String) {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.StickyNote2, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** L'ultima nota eliminata dall'editor, finché la lista non offre "Annulla". */
internal object DeletedNote {
    /** Oltre questo tempo non ha più senso proporre di recuperarla. */
    private const val VALID_MS = 15_000L
    private var note: Note? = null
    private var at = 0L

    fun put(removed: Note) {
        note = removed
        at = System.currentTimeMillis()
    }

    fun take(): Note? {
        val removed = note?.takeIf { System.currentTimeMillis() - at < VALID_MS }
        note = null
        return removed
    }
}

/** La foto di una nota, dal file salvato nell'app: ritagliata nella lista, intera nell'editor. */
@Composable
internal fun NotePhoto(path: String, modifier: Modifier, crop: Boolean = true) {
    coil3.compose.AsyncImage(
        model = java.io.File(path),
        contentDescription = "Foto",
        contentScale = if (crop) androidx.compose.ui.layout.ContentScale.Crop else androidx.compose.ui.layout.ContentScale.Fit,
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

/** Dove finisce il titolo di una nota: la prima riga, come nella lista delle Note. */
internal fun noteTitleEnd(text: String): Int = text.indexOf('\n').let { if (it < 0) text.length else it }

/** La prima riga dell'editor grande e in grassetto, con aria sotto: si vede che è il titolo. */
@Composable
private fun rememberTitleLine(): VisualTransformation {
    val title = MaterialTheme.typography.headlineSmall
    return remember(title) {
        VisualTransformation { text ->
            val end = noteTitleEnd(text.text)
            val styled = buildAnnotatedString {
                append(text)
                if (end > 0) {
                    addStyle(SpanStyle(fontSize = title.fontSize, fontWeight = FontWeight.SemiBold, letterSpacing = title.letterSpacing), 0, end)
                    addStyle(ParagraphStyle(lineHeight = title.lineHeight), 0, end)
                }
            }
            TransformedText(styled, OffsetMapping.Identity)
        }
    }
}


/** Gli ultimi eventi letti per la pagina Note: tornando sulla pagina ci sono già, senza comparire dopo. */
internal object NotesEvents {
    private var last: List<CalendarEvent>? = null

    /**
     * Quelli già letti, senza mai fermare lo schermo: la Home li prepara in sottofondo ([warm]), così
     * entrando le righe sono già lì. Se non ci sono ancora, la pagina parte vuota e si riempie subito dopo.
     */
    fun cached(@Suppress("UNUSED_PARAMETER") context: android.content.Context): List<CalendarEvent> = last.orEmpty()

    /** Dalla Home, in sottofondo: legge il calendario una volta sola, prima che si apra l'Agenda. */
    suspend fun warm(context: android.content.Context) {
        if (last == null) runCatching { load(context) }
    }

    /** Quanti giorni avanti: cresce di un anno alla volta scorrendo in fondo, così la linea non finisce mai. */
    var days = EVENT_DAYS
        private set

    /** Un anno in più, fino a [MAX_DAYS]: false quando non si può andare oltre. */
    fun grow(): Boolean {
        if (days >= MAX_DAYS) return false
        days += 365
        return true
    }

    private const val MAX_DAYS = 365 * 30

    /** Niente più da caricare: la linea resta com'è. */
    fun stop() {
        days = MAX_DAYS
    }

    /** Quanti giorni indietro: parte da [PAST_DAYS] e cresce scorrendo in cima, a blocchi di sei mesi. */
    var past = PAST_DAYS
        private set

    fun growPast(): Boolean {
        if (past >= MAX_DAYS) return false
        past += 182
        return true
    }

    fun stopPast() {
        past = MAX_DAYS
    }

    suspend fun load(context: android.content.Context): List<CalendarEvent> =
        // Anche il passato ([past] giorni): sta sopra "Oggi" sulla linea del tempo.
        CalendarRepository.eventsFrom(context, LocalDate.now().minusDays(past.toLong()), past + days)
            .values.flatten().also { last = it }
}
