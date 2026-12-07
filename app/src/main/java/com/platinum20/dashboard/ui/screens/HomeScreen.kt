package com.platinum20.dashboard.ui.screens

import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Settings
import coil3.compose.AsyncImage
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.background
import com.platinum20.dashboard.today.HomeResume
import com.platinum20.dashboard.today.Upcoming
import com.platinum20.dashboard.today.UpcomingItem
import com.platinum20.dashboard.media.Playback
import com.platinum20.dashboard.capture.SavedLinks
import com.platinum20.dashboard.capture.SavedLink
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.calendar.CalendarRepository
import com.platinum20.dashboard.media.VideoLibrary
import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.MediaHistory
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import com.platinum20.dashboard.Routes
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Euro
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.platinum20.dashboard.news.NewsHistory
import com.platinum20.dashboard.news.NewsItem
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.today.BriefKind
import com.platinum20.dashboard.today.BriefLine
import com.platinum20.dashboard.today.Briefing
import com.platinum20.dashboard.today.BriefAction
import com.platinum20.dashboard.today.Greeting
import com.platinum20.dashboard.news.NewsRecap
import com.platinum20.dashboard.news.NewsStore
import com.platinum20.dashboard.news.NewsFeed
import com.platinum20.dashboard.news.NewsStories
import com.platinum20.dashboard.news.NewsStory
import com.platinum20.dashboard.news.reader.ArticleVerifier
import com.platinum20.dashboard.autofill.AutoFill
import com.platinum20.dashboard.mail.GmailAuth
import com.platinum20.dashboard.mail.GmailImap
import com.platinum20.dashboard.mail.MailStore
import com.platinum20.dashboard.calendar.CalendarAsk
import com.platinum20.dashboard.settings.AppSettings
import com.platinum20.dashboard.today.Invites
import com.platinum20.dashboard.settings.HomeCard
import com.platinum20.dashboard.weather.LocationProvider
import com.platinum20.dashboard.weather.WeatherCodes
import com.platinum20.dashboard.weather.WeatherState
import com.platinum20.dashboard.weather.WeatherStore
import com.platinum20.dashboard.weather.asTemp
import com.platinum20.dashboard.widget.NewsWidget
import com.platinum20.dashboard.widget.Widgets
import com.platinum20.dashboard.net.userMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Headphones
import com.platinum20.dashboard.news.RecapReader
import com.platinum20.dashboard.news.RecapSpeaker
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    bottomPadding: PaddingValues,
    onOpenNews: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenArticle: (NewsItem) -> Unit,
    onOpenNotes: () -> Unit,
    onCustomize: () -> Unit,
    onSearch: () -> Unit = {},
    onOpenAutoFill: () -> Unit = {},
    onOpenNote: (Long) -> Unit = {},
) {
    val context = LocalContext.current
    val openItem = rememberOpenItem()
    val inApp = LocalInAppNav.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    WeatherStore.init(context)
    val weather by WeatherStore.state.collectAsStateWithLifecycle()
    var hasLocation by remember { mutableStateOf(LocationProvider.hasPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        hasLocation = result.values.any { it }
        if (hasLocation) WeatherStore.refresh(context, force = true)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasLocation = LocationProvider.hasPermission(context)
        if (hasLocation) WeatherStore.refresh(context)
    }

    val news = rememberNewsCardState()
    val listState = rememberTopListState()
    LaunchedEffect(Unit) {
        TabReselect.events.collect { if (it == Routes.HOME) listState.animateScrollToItem(0) }
    }
    val layout by AppSettings.homeLayout.collectAsStateWithLifecycle()
    var calendarRefresh by remember { mutableStateOf(0) }
    val agenda = rememberAgenda(calendarRefresh)
    NotesStore.init(context)
    val notes by NotesStore.data.collectAsStateWithLifecycle()
    // Ricalcola "Adesso" ogni minuto: "tra 25 min" deve scendere da solo.
    val minute by produceState(LocalDateTime.now()) {
        while (true) {
            delay(60_000L - System.currentTimeMillis() % 60_000L)
            value = LocalDateTime.now()
        }
    }
    // Saluto e data seguono l'orologio: lasciando l'app aperta la notte, la mattina dice "Buongiorno".
    // La data è il titolo, il saluto la riga piccola sopra (1.402): la data serve, il saluto no.
    val today = remember(minute.toLocalDate()) { Greeting.dateTitle(minute.toLocalDate()) }
    MediaHistory.init(context)
    VideoLibrary.init(context)
    val mediaHistory by MediaHistory.items.collectAsStateWithLifecycle()
    val videos by VideoLibrary.recent.collectAsStateWithLifecycle()
    val playingNow by Playback.now.collectAsStateWithLifecycle()
    val somethingPlaying = playingNow?.let { it.playing || it.loading } == true
    val resume = remember(minute, mediaHistory, videos, somethingPlaying) {
        HomeResume.pick(mediaHistory + videos.map(ResumeItem::fromVideo), System.currentTimeMillis(), somethingPlaying)
    }
    // L'Agenda trova già pronti i suoi eventi, letti qui in sottofondo (prima li leggeva fermando lo schermo).
    LaunchedEffect(agenda.granted) { if (agenda.granted) NotesEvents.warm(context) }
    // "Prossimi giorni": la settimana da domani, in un posto solo.
    val weekAhead by produceState(emptyMap<LocalDate, List<CalendarEvent>>(), minute.toLocalDate(), agenda.granted, calendarRefresh) {
        value = if (agenda.granted) CalendarRepository.eventsFrom(context, minute.toLocalDate().plusDays(1), Upcoming.DAYS) else emptyMap()
    }
    // I turni di Creators Pro: con la Home aperta si rileggono spesso, e ogni cambio ridisegna il calendario.
    remember { com.platinum20.dashboard.shifts.ShiftStore.init(context) }
    val shifts by com.platinum20.dashboard.shifts.ShiftStore.shifts.collectAsStateWithLifecycle()
    val workPay by com.platinum20.dashboard.shifts.ShiftStore.pay.collectAsStateWithLifecycle()
    LaunchedEffect(shifts, workPay) { calendarRefresh++ }
    // Un evento messo col "+" o arrivato dal telefono: Agenda e "Prossimi giorni" si rileggono subito.
    LaunchedEffect(Unit) {
        com.platinum20.dashboard.calendar.CalendarChanges.watch(context)
        com.platinum20.dashboard.calendar.CalendarChanges.version.drop(1).collect { calendarRefresh++ }
    }
    AutoRefresh(everyMs = com.platinum20.dashboard.shifts.ShiftStore.STALE_MS) {
        val work = com.platinum20.dashboard.shifts.ShiftStore
        if (work.linked.value && !work.expired.value && work.isStale()) com.platinum20.dashboard.shifts.CreatorsLink.refresh(context)
    }
    // Il rinnovo dell'offerta SIM va fra i prossimi giorni (Antonio).
    remember { com.platinum20.dashboard.sim.SimStore.init(context) }
    val sim by com.platinum20.dashboard.sim.SimStore.status.collectAsStateWithLifecycle()
    val simLinked by com.platinum20.dashboard.sim.SimStore.linked.collectAsStateWithLifecycle()
    val simExpired by com.platinum20.dashboard.sim.SimStore.expired.collectAsStateWithLifecycle()
    val simRenewal = sim?.renewal?.takeIf { simLinked }
    // Il calendario unico (1.314): oggi in cima con le note senza data, poi i prossimi giorni.
    val calendar = remember(minute, agenda.today, weekAhead, notes, simRenewal) {
        dueDays(
            notes.tasks, notes.parcels, agenda.today.orEmpty() + weekAhead.values.flatten(),
            simRenewal = simRenewal, withToday = true, notes = notes.notes, endRows = true,
        )
    }
    val briefing = remember(minute, weather.forecast, agenda.today, agenda.tomorrow, notes) {
        Briefing.build(
            minute, weather.forecast, agenda.today, agenda.tomorrow, notes.openItems,
            habits = notes.habits, parcels = notes.parcels,
            withTomorrow = false, wholeDay = true, max = Int.MAX_VALUE,
        ).filter { it.kind in ADESSO_KINDS }.take(Briefing.CARD_MAX)
    }
    // Azioni rapide di "Adesso": per qualche secondo si può annullare, come in Note.
    val haptic = rememberHaptic()
    var habitIds by remember { mutableStateOf<List<Long>?>(null) }
    habitIds?.let { ids ->
        HabitsTodayDialog(
            habits = notes.habits.filter { it.id in ids },
            today = minute.toLocalDate(),
            onToggle = { haptic(Haptic.CONFIRM); NotesStore.toggleHabit(it.id, minute.toLocalDate()) },
            onDismiss = { habitIds = null },
        )
    }
    // I widget ricalcolano Adesso e il calendario da soli: qui solo il segnale che gli eventi sono cambiati.
    LaunchedEffect(agenda.today, agenda.tomorrow) {
        if (agenda.today != null) Widgets.refresh(context)
    }
    val agendaOff by CalendarAsk.off.collectAsStateWithLifecycle()
    AutoFill.init(context)
    val autoFillEnabled by AutoFill.enabled.collectAsStateWithLifecycle()
    val autoFillDismissed by AutoFill.introDismissed.collectAsStateWithLifecycle()
    // Gli accessi scaduti finiscono nella riga Impostazioni in fondo (punto 21 D).
    com.platinum20.dashboard.shifts.ShiftStore.init(context)
    val shiftsExpired by com.platinum20.dashboard.shifts.ShiftStore.expired.collectAsStateWithLifecycle()
    MailStore.init(context)
    com.platinum20.dashboard.docs.DocumentsStore.init(context)
    val docs by com.platinum20.dashboard.docs.DocumentsStore.docs.collectAsStateWithLifecycle()
    val gmailOAuth by GmailAuth.connected.collectAsStateWithLifecycle()
    val gmailImap by GmailImap.linked.collectAsStateWithLifecycle()
    val gmailConnected = gmailOAuth || gmailImap
    // Le cose senza scadenza (da fare, note, foto, salvati): la card "Per dopo", fuori dal Calendario.
    val loose = remember(calendar, notes, minute) { looseItems(calendar.filter { it.rows.isNotEmpty() }, notes.notes, minute.toLocalDate()).pending() }
    val todos = remember(loose) { loose.todos() }
    val jottings = remember(loose) { loose.jottings() }
    // Una card compare solo se ha qualcosa da dire.
    // Media, Musica e Video sono una card sola (revisione congrua 36 A): sta dove era la prima delle tre.
    val cards = mediaMerged(layout.visibleAt(minute.hour)).filter { card ->
        when (card) {
            // Senza permesso l'agenda non occupa la cima: l'invito sta in fondo (InvitesRow).
            HomeCard.RESUME -> true
            HomeCard.MAIL -> gmailConnected
            HomeCard.DOCS -> docs.isNotEmpty()
            // Proposta 38 (Antonio, 2026-12-07): Agenda e Appunti restano anche vuote, con la loro frase;
            // le altre card vuote si nascondono.
            HomeCard.LATER -> true
            HomeCard.SIM -> simLinked || sim != null
            // La card News resta sempre: senza nuove mostra le ultime già viste (Antonio, 2026-11-21).
            else -> true
        }
    }

    // Una card della pagina, nel posto scelto in Personalizza.
    val cardContent: @Composable (HomeCard) -> Unit = { card ->
        when (card) {
            HomeCard.WEATHER -> WeatherCard(
                state = weather,
                hasPermission = hasLocation,
                onRequestPermission = {
                    permissionLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                    )
                },
                onRetry = { WeatherStore.refresh(context, force = true) },
                onClick = onOpenWeather,
                briefing = briefing,
                onBriefAction = { line ->
                    haptic(Haptic.CONFIRM)
                    if (line.action == BriefAction.HABITS) habitIds = line.targetIds
                    else BriefActions.perform(line, notes, minute.toLocalDate())?.let { u ->
                        // L'Annulla è il fumetto di vetro in fondo, come ovunque: la card Adesso resta ferma.
                        com.platinum20.dashboard.capture.CaptureFeedback.show(
                            com.platinum20.dashboard.capture.CaptureNotice(
                                com.platinum20.dashboard.capture.CaptureMode.TASK, u.message, undo = { u.undo() },
                                icon = Icons.Outlined.TaskAlt, fly = false,
                            ),
                        )
                    }
                },
                onOpenBrief = { line ->
                    // La riga di una cosa sola apre la sua scheda (Antonio); le righe che ne riassumono tante, la pagina.
                    val id = line.openId
                    val event = line.event
                    when {
                        event != null -> inApp?.openEvent?.invoke(event)
                        id != null && (line.kind == BriefKind.TASK || line.kind == BriefKind.DATE) -> openItem(ItemKind.TASK, id)
                        id != null && line.kind == BriefKind.PARCEL -> openItem(ItemKind.PARCEL, id)
                        else -> when (line.kind) {
                            BriefKind.EVENT -> inApp?.openCalendar?.invoke()
                            BriefKind.MONEY -> inApp?.openRoute?.invoke(Routes.SIM)
                            BriefKind.TASK, BriefKind.DATE, BriefKind.HABIT, BriefKind.PARCEL -> onOpenNotes()
                            BriefKind.RAIN, BriefKind.WEATHER -> onOpenWeather()
                            BriefKind.FREE -> Unit
                        }
                    }
                },
            )
            HomeCard.DAY -> CalendarCard(
                groups = calendar,
                today = minute.toLocalDate(),
                // Le abitudini stanno in "Da fare" (1.535): nel Calendario non c'è più la riga "Abitudini".
                onOpenAll = {
                    haptic(Haptic.TICK)
                    onOpenNotes()
                },
            )
            // La stessa card di Media: quello che suona adesso oppure l'ultima cosa da riprendere.
            HomeCard.RESUME -> HomeMediaCard(
                now = playingNow,
                resume = resume,
                onNow = {
                    haptic(Haptic.TICK)
                    inApp?.openRoute?.invoke(Routes.PLAYER)
                },
                onResume = { item ->
                    haptic(Haptic.TICK)
                    openResumeItem(context, item) { route -> inApp?.openRoute?.invoke(route) }
                },
                open = { inApp?.openRoute?.invoke(it) },
            )
            HomeCard.LATER -> LaterCard(todos, jottings, habits = notes.habits, notes = notes.notes, onOpen = {
                haptic(Haptic.TICK)
                inApp?.openRoute?.invoke(Routes.LATER_ARCHIVE)
            })
            HomeCard.SIM -> ContiCard(onOpenSim = { inApp?.openRoute?.invoke(Routes.SIM) })
            HomeCard.DOCS -> DocumentsCard(onOpen = { id ->
                haptic(Haptic.TICK)
                inApp?.openRoute?.invoke(Routes.document(id))
            })
            HomeCard.MAIL -> FromMailCard(onOpenMail = { id -> inApp?.openRoute?.invoke(Routes.mail(id)) })
            HomeCard.RECAP -> NewsCard(
                state = news,
                onOpenArticle = {
                    NewsHistory.init(context)
                    NewsHistory.markRead(it.link)
                    onOpenArticle(it)
                },
                onOpenNews = onOpenNews,
            )
            // Dentro la card Media ([mediaMerged]): qui non arrivano più.
            HomeCard.MUSIC, HomeCard.VIDEO -> Unit
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection).pageFloor(),
        contentWindowInsets = topLevelInsets,
        topBar = {
            // La data fa da titolo, il saluto sta piccolo sopra; scorrendo resta solo "Martedì 10".
            TopLevelBar(
                title = today,
                subtitle = Greeting.subtitle(minute.hour, minute.toLocalDate()),
                scrollBehavior = scrollBehavior,
                // L'ingranaggio sulla riga del titolo (1.634, Antonio): le Impostazioni non si aprono più tirando giù il +.
                actions = {
                    val openSettings = LocalOpenSettings.current
                    BareIconButton(Icons.Outlined.Settings, "Impostazioni") { haptic(Haptic.TICK); openSettings?.invoke() }
                },
            )
        },
    ) { inner ->
        // Si aggiorna da sola (meteo, notizie del riepilogo, agenda); trascinare dall'alto apre la ricerca.
        AutoRefresh {
            if (hasLocation || WeatherStore.manualPlace(context) != null) WeatherStore.refresh(context)
            runCatching { NewsStore.load() }
            if (MailStore.connected()) runCatching { MailStore.sync(context) }
            calendarRefresh++
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = inner.calculateTopPadding()),
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = bottomPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Le card nell'ordine scelto in Personalizza, senza animazioni della lista: anche solo la sfumata (1.472)
            // lasciava la SIM sopra il fondo del Calendario quando questo cambiava altezza (Antonio, 2026-11-11 e 11-12).
            // Le card entrano già con la loro cascata ([entrance]).
            // Le cose da sistemare stanno in cima, sotto il titolo (1.528): una riga arancione, solo se ce ne sono.
            val invites = Invites.pending(
                agendaVisible = !(agendaOff ?: CalendarAsk.isOff(context)),
                calendarGranted = agenda.granted,
                autoFillEnabled = autoFillEnabled,
                autoFillDismissed = autoFillDismissed,
                shiftsExpired = shiftsExpired,
                simExpired = simLinked && simExpired,
            )
            if (invites.isNotEmpty()) item(key = "invites") {
                InvitesRow(
                    invites = invites,
                    onAllowCalendar = agenda.requestPermission,
                    onOpenAutoFill = onOpenAutoFill,
                    onDismissAutoFill = { AutoFill.dismissIntro() },
                )
            }
            items(cards, key = { it.name }) { cardContent(it) }
        }
        }
    }
}

/** La card News in Home: le storie divise dal segno dell'ultima visita, come nella scheda. */
data class NewsCardState(
    val feed: NewsFeed = NewsFeed(emptyList(), emptyList(), null),
    /** Le righe della card: non lette prima, poi le già lette (aprire la scheda News non segna niente). */
    val home: List<NewsStory> = emptyList(),
    val unreadCount: Int = 0,
    val read: Set<String> = emptySet(),
    val loading: Boolean = true,
    val error: String? = null,
    val retry: () -> Unit = {},
)

/**
 * Scarica le notizie (se non già in memoria), controlla quali si possono leggere e ne ricava le storie
 * nuove dall'ultima visita alle News. Solo articoli che il lettore sa aprire, come nella scheda.
 */
@Composable
fun rememberNewsCardState(): NewsCardState {
    val result by NewsStore.result.collectAsStateWithLifecycle()
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf(0) }
    LaunchedEffect(attempt) {
        error = null
        runCatching { NewsStore.load(force = attempt > 0) }
            .onFailure { if (it !is CancellationException) error = it.userMessage("Notizie non disponibili.") }
    }
    LaunchedEffect(result) { result?.let { NewsStore.verifyLatest(it.items) } }
    val context = LocalContext.current
    NewsHistory.init(context)
    val verification by ArticleVerifier.state.collectAsStateWithLifecycle()
    val hidden by AppSettings.hiddenNewsSources.collectAsStateWithLifecycle()
    val since by NewsHistory.lastVisitFlow.collectAsStateWithLifecycle()
    val readList by NewsHistory.read.collectAsStateWithLifecycle()
    val stories = rememberStories(result?.items.orEmpty(), verification.readable, hidden)
    val feed = remember(stories, since, readList) { NewsStories.split(stories, since, readList.toSet()) }
    // Il widget mostra le stesse storie nuove della Home.
    LaunchedEffect(feed) {
        val forWidget = NewsStories.forWidget(feed)
        if (forWidget.isNotEmpty()) NewsWidget.save(context, forWidget, feed.fresh.size)
    }
    val readSet = remember(readList) { readList.toSet() }
    val unread = remember(stories, readSet) { NewsStories.unread(stories, readSet) }
    val home = remember(stories, readSet) { NewsStories.forHome(stories, readSet) }
    return NewsCardState(
        feed = feed,
        home = home,
        unreadCount = unread.size,
        read = readSet,
        loading = feed.isEmpty && error == null && (result == null || verification.pending > 0 || stories.isEmpty() && result?.items?.isNotEmpty() == true),
        error = error,
        retry = { attempt++ },
    )
}

@Composable
private fun WeatherCard(
    state: WeatherState,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRetry: () -> Unit,
    onClick: () -> Unit,
    briefing: List<BriefLine>,
    onBriefAction: (BriefLine) -> Unit,
    onOpenBrief: (BriefLine) -> Unit,
) {
    val forecast = state.forecast
    val inApp = LocalInAppNav.current
    val context = LocalContext.current
    // "Adesso" è l'unico blocco colorato della pagina (colore del tema, Material You compreso): l'occhio parte da qui.
    CanvasCard(
        onClick = { if (forecast != null) onClick() else if (!hasPermission) onRequestPermission() else onRetry() },
        // Tenendo premuto, le azioni del meteo (regola del tocco lungo, revisione Meteo 2026-11-22).
        onLongClick = {
            ActionBubble.show(
                BubbleHead("Meteo"),
                act(BubbleGroup.CAMBIA, Icons.Outlined.Refresh, "Aggiorna adesso", "rilegge il meteo") { WeatherStore.refresh(context, force = true) },
                act(BubbleGroup.CAMBIA, Icons.Outlined.LocationOn, "Cambia località", "la tua posizione o una città") {
                    inApp?.openRoute?.invoke(Routes.WEATHER_PLACE)
                },
                Slot.open(onClick),
            )
        },
        // Pieno con una sfumatura (1.646, A+B): il colore resta quello del tema, il vetro attorno lo fa risaltare.
        modifier = Modifier.fillMaxWidth().sharedItem(SharedKeys.WEATHER, rounded = true)
            .background(heroBrush(MaterialTheme.colorScheme.primaryContainer), MaterialTheme.shapes.extraLarge).bouncyPress(0.98f),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        // Una riga sola, niente ore (Antonio, 2026-11-22, scelta C): le ore si leggono aprendo la pagina.
        WeatherSummary(state, hasPermission, onRequestPermission, onRetry, alone = briefing.isEmpty())
        if (briefing.isNotEmpty()) {
            Column(Modifier.padding(bottom = 10.dp)) {
                briefing.forEach { line -> BriefRow(line, onAction = { onBriefAction(line) }) { onOpenBrief(line) } }
            }
        }
    }
}

/**
 * L'arancio di ciò che è urgente in "Adesso": fisso, non preso dal tema, così resta arancio anche
 * con Material You (dove il terziario viene dallo sfondo del telefono). Scuro col tema chiaro e
 * chiaro col tema scuro, sempre con contrasto almeno 4,5:1 sul blocco colorato.
 */
internal object Urgent {
    val onLight = Color(0xFFA63C17)
    val onDark = Color(0xFFFF9466)

    /**
     * Ambra al posto dell'arancio quando il tema è già rosso o arancio (Material You rossastro): lì "adesso", "attenzione"
     * ed "Elimina" diventavano tre rossi uguali (revisione congrua 1 A, Antonio 2026-12-04).
     */
    val amberOnLight = Color(0xFF6E4A00)
    val amberOnDark = Color(0xFFF2C14E)

    /** Il colore del tema è caldo (rosso, arancio, rosa): l'arancio non si distinguerebbe. */
    fun warm(primary: Color): Boolean {
        val r = primary.red; val g = primary.green; val b = primary.blue
        val max = maxOf(r, g, b); val min = minOf(r, g, b)
        val delta = max - min
        if (max <= 0f || delta / max < 0.2f) return false
        val hue = when (max) {
            r -> 60f * (((g - b) / delta) % 6f)
            g -> 60f * ((b - r) / delta + 2f)
            else -> 60f * ((r - g) / delta + 4f)
        }.let { if (it < 0f) it + 360f else it }
        return hue <= 50f || hue >= 320f
    }

    fun color(darkTheme: Boolean, primary: Color? = null): Color = when {
        primary != null && warm(primary) -> if (darkTheme) amberOnDark else amberOnLight
        darkTheme -> onDark
        else -> onLight
    }

    /** Il colore dell'attenzione giusto per il tema che si vede adesso. */
    val current: Color
        @Composable get() = color(MaterialTheme.colorScheme.background.luminance() < 0.5f, MaterialTheme.colorScheme.primary)

    /** Rapporto di contrasto WCAG tra due colori (1..21). */
    fun contrast(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
    }
}

/** Una riga di "Adesso": icona, testo, in evidenza se è urgente. */
@Composable
private fun BriefRow(line: BriefLine, onAction: () -> Unit, onClick: () -> Unit) {
    val icon = when (line.kind) {
        BriefKind.EVENT -> Icons.Outlined.Event
        BriefKind.RAIN -> Icons.Outlined.Umbrella
        BriefKind.TASK -> Icons.Outlined.TaskAlt
        BriefKind.DATE -> Icons.Outlined.Celebration
        BriefKind.WEATHER -> line.weatherCode?.let { weatherIcon(it) } ?: Icons.Outlined.WbSunny
        BriefKind.HABIT -> Icons.Outlined.Autorenew
        BriefKind.PARCEL -> Icons.Outlined.LocalShipping
        BriefKind.MONEY -> Icons.Outlined.Euro
        BriefKind.FREE -> Icons.Outlined.CheckCircle
    }
    val content = LocalContentColor.current
    val urgent = Urgent.current
    val color = if (line.urgent) urgent else content.copy(alpha = 0.7f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (line.kind != BriefKind.FREE) Modifier.bouncyPress(0.98f) else Modifier)
            .clickable(enabled = line.kind != BriefKind.FREE, onClick = onClick)
            // Le misure della riga compatta di Canvas (giro 2, 8): stesso margine, colonna e spazio delle altre liste.
            .heightIn(min = 44.dp)
            .padding(start = RowSpec.H_PAD, end = if (line.action != null) 12.dp else RowSpec.H_PAD, top = RowSize.COMPACT.vertical, bottom = RowSize.COMPACT.vertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(RowSpec.LEAD), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(RowSpec.ICON))
        }
        Spacer(Modifier.width(RowSpec.GAP))
        Text(
            line.text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (line.urgent) content else content.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        line.action?.let { action ->
            Spacer(Modifier.size(8.dp))
            BriefActionButton(action, onClick = onAction)
        }
    }
}

@Composable
private fun WeatherSummary(
    state: WeatherState,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRetry: () -> Unit,
    /** Nessuna riga sotto: stesso margine sopra e sotto, così il meteo sta al centro della card. */
    alone: Boolean,
) {
    val forecast = state.forecast
    when {
        forecast != null -> WeatherNowCompact(forecast, state.loading, bottom = if (alone) 14.dp else 8.dp)
        !hasPermission -> CardMessage(
            icon = Icons.Outlined.LocationOn,
            title = "Meteo",
            text = "Consenti la posizione per vedere il meteo del posto in cui sei.",
            action = "Consenti",
            onAction = onRequestPermission,
        )
        // Mentre cerca: la forma del meteo in grigio, già alla sua altezza, invece della rotella.
        state.loading || state.error == null -> Row(
            modifier = Modifier
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 14.dp)
                .semantics(mergeDescendants = true) { contentDescription = "Cerco il meteo della tua zona" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // La stessa forma dell'eroe compatto: icona, temperatura, una riga.
            Placeholder(30.dp, 30.dp, shape = CircleShape)
            Spacer(Modifier.size(10.dp))
            Placeholder(56.dp, 32.dp)
            Spacer(Modifier.size(12.dp))
            Placeholder(130.dp, 12.dp)
        }
        else -> CardMessage(
            icon = Icons.Outlined.WbSunny,
            title = "Meteo non disponibile",
            text = state.error ?: "",
            action = "Riprova",
            onAction = onRetry,
        )
    }
}

/**
 * La card News: quante storie da leggere e tre righe, una per fatto: prima le non lette, poi le
 * ultime già lette (più chiare). Letta = aperta, non vista nella scheda News. Resta sempre in Home. Un tocco fuori dalle righe apre la scheda News.
 */
@Composable
private fun NewsCard(
    state: NewsCardState,
    onOpenArticle: (NewsItem) -> Unit,
    onOpenNews: () -> Unit,
) {
    val context = LocalContext.current
    run {
        val feed = state.feed
        // Prima le non lette, poi le ultime già lette: la card non sparisce dopo una visita alle News.
        val shown = state.home
        fun isRead(story: NewsStory) = story.items.any { it.link in state.read }
        // "25 nuove dalle 18:40" sta sulla riga del titolo, tutto a destra: una riga in meno (Antonio, 2026-11-10).
        CardSection("News", modifier = Modifier.sharedItem(SharedKeys.NEWS, rounded = true), onClick = onOpenNews, onLongClick = if (feed.isEmpty) null else ({
            ActionBubble.show(
                BubbleHead("News", NewsStories.unreadLine(state.unreadCount)),
                act(BubbleGroup.METTI, Icons.Outlined.Headphones, "Ascolta", "le notizie della card, una dopo l'altra") { listenStories(context, shown, null) },
                act(BubbleGroup.SEGNA, Icons.Outlined.DoneAll, "Segna come lette", "le notizie della card") {
                    NewsHistory.init(context)
                    shown.forEach { story -> story.items.forEach { NewsHistory.markRead(it.link) } }
                },
                Slot.open(onOpenNews),
            )
        }), trailing = {
            if (!feed.isEmpty) Text(
                NewsStories.unreadLine(state.unreadCount),
                style = MaterialTheme.typography.labelMedium,
                color = if (state.unreadCount == 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 12.dp, end = 4.dp),
            )
        }) {
            Column(Modifier.padding(bottom = 4.dp)) {
                when {
                    !feed.isEmpty -> {
                        shown.forEachIndexed { index, story ->
                            if (index > 0) RowDivider()
                            StoryRow(
                                story,
                                read = { false },
                                onOpen = onOpenArticle,
                                // Le già lette un po' più chiare, come nella scheda News.
                                dim = if (isRead(story)) 0.85f else 1f,
                                onLongClick = { ActionBubble.show(*storyActions(context, story) {}) },
                                expandable = false,
                                scope = SharedRows.HOME,
                                thumb = if (index == 0) 56.dp else 0.dp,
                                horizontal = 16.dp,
                            )
                        }
                    }
                    // Errore = la riga di stato di tutta l'app (revisione congrua 19).
                    state.error != null -> StatusRow(state.error, warn = true, action = "Riprova", onAction = state.retry)
                    // Mentre raccoglie: tre righe grigie al posto delle storie, così la card non si allunga dopo.
                    else -> Column(
                        Modifier.semantics(mergeDescendants = true) { contentDescription = "Raccolgo le notizie" },
                    ) {
                        listOf(0.82f, 0.64f, 0.74f).forEachIndexed { index, w ->
                            if (index > 0) RowDivider()
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                PlaceholderLine(w, 14.dp)
                                PlaceholderLine(w * 0.6f, 10.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardMessage(
    icon: ImageVector,
    title: String,
    text: String,
    action: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Sta dentro "Adesso", sul fondo scuro: colori presi dal contenuto della card.
        val content = LocalContentColor.current
        Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
        Spacer(Modifier.size(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = content.copy(alpha = 0.75f))
        }
        Spacer(Modifier.size(8.dp))
        GlassButton(onClick = onAction) { Text(action) }
    }
}

/**
 * Che cosa resta in "Adesso" dalla 1.314: il meteo, la pioggia, le abitudini. Impegni, promemoria, date e pacchi
 * di oggi stanno in cima al calendario, un posto solo per ogni cosa (Antonio).
 */
// Le abitudini stanno nel Calendario, sotto OGGI (punto 19): in Adesso solo pioggia e meteo.
private val ADESSO_KINDS = setOf(BriefKind.RAIN, BriefKind.WEATHER)

/** Pura: Media, Musica e Video diventano una card sola (RESUME), al posto della prima delle tre che si vede. */
internal fun mediaMerged(cards: List<HomeCard>): List<HomeCard> {
    val media = setOf(HomeCard.RESUME, HomeCard.MUSIC, HomeCard.VIDEO)
    val at = cards.indexOfFirst { it in media }
    if (at < 0) return cards
    return cards.filterIndexed { i, c -> c !in media || i == at }.map { if (it in media) HomeCard.RESUME else it }
}
