package com.platinum20.dashboard.ui.screens

import com.platinum20.dashboard.agenda.AgendaItem
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

private val NUMBER_H = 28.dp
/** Una corsia delle barre di più giorni: bassa, così sotto ci stanno le cose di un giorno (Antonio, 2026-12-07). */
private val LANE_H = 14.dp
/**
 * L'altezza di una riga di nome: segue la grandezza del testo del telefono. Fissa in dp, col testo più grande
 * la seconda riga non ci stava e il nome finiva coi puntini invece di andare a capo (Antonio, 1.698).
 */
private val LINE_H: Dp
    @Composable @androidx.compose.runtime.ReadOnlyComposable
    get() = with(androidx.compose.ui.platform.LocalDensity.current) { 15.sp.toDp() }

/** Quanto è larga, più o meno, una lettera dei nomi (10.5 sp). */
private val CHAR_W: Dp
    @Composable @androidx.compose.runtime.ReadOnlyComposable
    get() = with(androidx.compose.ui.platform.LocalDensity.current) { 6.sp.toDp() }
private val WEEKDAYS = listOf("L", "M", "M", "G", "V", "S", "D")

/**
 * L'Agenda a mese (bozza «A2», Antonio 2026-12-03): un mese per pagina, si sfoglia trascinando a sinistra e a
 * destra, si apre sul mese di adesso. In ogni casella i nomi corti; gli eventi di più giorni sono una barra col
 * nome. Tocco (o tocco lungo) su un giorno = la bolla in basso con le cose di quel giorno.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AgendaMonthView(
    entries: List<Pair<TimelineEntry, AgendaItem>>,
    today: LocalDate,
    padding: PaddingValues,
    /** Il mese che si sta guardando: tornando alla lista si riparte da lì ([listStartFor]). */
    onMonth: (YearMonth) -> Unit = {},
    /** Il mese su cui aprirsi: quello che si guardava nella lista; null = il mese di adesso. */
    startMonth: YearMonth? = null,
    /** Da dove il calendario è già letto: si sfoglia fin lì anche nei mesi vuoti. */
    loadedFrom: LocalDate? = null,
    /** Arrivati al primo (o all'ultimo) mese: leggerne un altro pezzo, come fa la lista scorrendo. */
    onNearStart: () -> Unit = {},
    onNearEnd: () -> Unit = {},
    onDay: (LocalDate, MonthPage) -> Unit,
) {
    val zone = remember { ZoneId.systemDefault() }
    val months = remember(entries, today, loadedFrom) { monthRange(entries.mapNotNull { it.second.day }, today, loadedFrom) }
    val opening = remember { startMonth ?: YearMonth.from(today) }
    val start = months.indexOf(opening).takeIf { it >= 0 } ?: months.indexOf(YearMonth.from(today)).coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = start) { months.size }
    // Il mese guardato resta quello anche quando davanti se ne aggiungono altri (la pagina cambia numero).
    val anchor = remember { arrayOf(months.getOrNull(start) ?: YearMonth.from(today)) }
    androidx.compose.runtime.LaunchedEffect(pager, months) {
        val keep = months.indexOf(anchor[0])
        if (keep >= 0 && keep != pager.currentPage) pager.scrollToPage(keep)
        androidx.compose.runtime.snapshotFlow { pager.currentPage }.collect { i ->
            val m = months.getOrNull(i) ?: return@collect
            anchor[0] = m
            onMonth(m)
            if (i <= 1) onNearStart()
            if (i >= months.size - 2) onNearEnd()
        }
    }
    Box(Modifier.fillMaxSize()) {
    HorizontalPager(
        state = pager,
        beyondViewportPageCount = 1,
        modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding()),
    ) { index ->
        val month = months[index]
        val page = remember(month, entries) { monthPage(month, entries, zone) }
        MonthGrid(page, today) { day -> onDay(day, page) }
    }
    // «← Oggi» / «Oggi →» come la pillola della lista: la freccia dice da che parte sta il mese di adesso.
    val nowMonth = YearMonth.from(today)
    val shownMonth by remember(months) { androidx.compose.runtime.derivedStateOf { months.getOrNull(pager.currentPage) } }
    val pill = shownMonth?.let { AgendaPills.todayMonth(it, nowMonth) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val goToday by androidx.compose.runtime.rememberUpdatedState<() -> Unit>({
        val i = months.indexOf(nowMonth)
        if (i >= 0) scope.launch { pager.animateScrollToPage(i) }
    })
    val withBar = LocalBarSpace.current > 0.dp
    if (withBar) {
        val mine = remember { arrayOf<BarPill.Pill?>(null) }
        androidx.compose.runtime.LaunchedEffect(pill) {
            mine[0] = pill?.let { BarPill.Pill(it) { goToday() } }
            BarPill.now = mine[0]
        }
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { if (BarPill.now === mine[0]) BarPill.now = null } }
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = pill != null && !withBar,
        enter = androidx.compose.animation.fadeIn(Motion.settle()) + androidx.compose.animation.scaleIn(Motion.lively(), initialScale = 0.9f),
        exit = androidx.compose.animation.fadeOut(Motion.settle()),
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = padding.calculateBottomPadding() + 12.dp),
    ) {
        var shown by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("← Oggi") }
        if (pill != null) shown = pill
        AgendaPill(shown) { goToday() }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MonthGrid(page: MonthPage, today: LocalDate, onDay: (LocalDate) -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    val line = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    Column(Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
        // Il nome del mese e quanti impegni ha: solo questo mese (regola dei mesi).
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                monthTitle(page.month, today),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(monthCountLabel(page.count), style = MaterialTheme.typography.bodyMedium, color = dim)
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            WEEKDAYS.forEach {
                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = dim, fontWeight = FontWeight.Bold)
            }
        }
        page.weeks.forEach { week ->
            HorizontalDivider(color = line, thickness = 1.dp)
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val cellW = maxWidth / 7
                // Lettere per riga di una casella, a occhio: oltre, il nome va a capo.
                val perLine = ((cellW - 10.dp) / CHAR_W).toInt().coerceAtLeast(4)
                val cellH = maxHeight
                Row(Modifier.fillMaxSize()) {
                    // Niente return dentro il ciclo: in un @Composable un'uscita a metà rompe i gruppi di Compose e
                    // l'app cade sfogliando i mesi (1.695, Antonio). Le caselle vuote sono un ramo dell'if.
                    week.days.forEachIndexed { col, day ->
                        if (day == null) OtherMonthCell(week.all.getOrNull(col), dim) else {
                            // Ogni giorno conta solo le barre che passano da lui: le corsie libere si riusano.
                            val occupied = week.lanesAt(col)
                            val room = ((cellH - NUMBER_H - LANE_H * occupied.size - 4.dp) / LINE_H).toInt()
                            DayCell(page, day, today, room, perLine, occupied, ink, dim, onDay)
                        }
                    }
                }
                // Le barre degli eventi di più giorni, sopra le caselle: col nome in ogni settimana che attraversano.
                week.spans.forEach { ws -> SpanBar(ws, cellW) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun androidx.compose.foundation.layout.RowScope.DayCell(
    page: MonthPage, day: LocalDate, today: LocalDate, room: Int, perLine: Int, occupied: List<Boolean>, ink: Color, dim: Color, onDay: (LocalDate) -> Unit,
) {
    val items = page.items[day].orEmpty()
    val lines = items.map { labelLines(it.short, perLine) }
    val plan = cellPlan(occupied, lines, room)
    val lifted = plan.inLanes.size
    Box(
        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
            .combinedClickable(onLongClick = { onDay(day) }) { onDay(day) },
    ) {
        Column {
            DayNumber(day, today, ink, dim, redDay(day, items))
            Spacer(Modifier.height(LANE_H * plan.top))
            items.drop(lifted).take(plan.below).forEachIndexed { i, it -> CellLabel(it.short, Color(it.color), ink, lines[lifted + i], pill = it.holiday) }
            if (plan.more > 0) Text(
                "+${plan.more}", fontSize = 10.sp, lineHeight = 14.sp, color = dim, maxLines = 1,
                modifier = Modifier.height(LINE_H).padding(start = 6.dp),
            )
        }
        // Le prime cose del giorno nelle corsie che le barre lasciano libere, su una riga come le barre.
        plan.inLanes.forEachIndexed { i, lane ->
            val it = items[i]
            Box(Modifier.offset(y = NUMBER_H + LANE_H * lane).height(LANE_H - 2.dp)) {
                CellLabel(it.short, Color(it.color), ink, 1, single = true, pill = it.holiday)
            }
        }
    }
}

/** Il giorno del mese prima o dopo: solo il numero, grigio, come nel calendario di Samsung. Niente cose, niente tocco. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.OtherMonthCell(day: LocalDate?, dim: Color) {
    Box(Modifier.weight(1f).fillMaxHeight()) {
        if (day != null) Box(Modifier.fillMaxWidth().padding(top = 2.dp).height(24.dp), contentAlignment = Alignment.Center) {
            val sunday = day.dayOfWeek == java.time.DayOfWeek.SUNDAY
            Text(day.dayOfMonth.toString(), fontSize = 13.sp, color = (if (sunday) RED_DAY else dim).copy(alpha = 0.4f))
        }
    }
}

/** Il rosso delle domeniche e delle feste: solo il numero, come nei calendari di carta. */
/** Domeniche e feste: il rosso del tema, lo stesso di Elimina (giro 4, 7 A). */
private val RED_DAY: Color
    @Composable get() = MaterialTheme.colorScheme.error

@Composable
private fun DayNumber(day: LocalDate, today: LocalDate, ink: Color, dim: Color, red: Boolean = false) {
    val isToday = day == today
    // Il numero al centro della casella, sopra le lettere dei giorni (Antonio, 2026-12-07).
    Box(Modifier.fillMaxWidth().padding(top = 2.dp), contentAlignment = Alignment.Center) {
    Box(Modifier.size(24.dp).clip(CircleShape)
        .then(if (isToday) Modifier.background(MaterialTheme.colorScheme.primary) else Modifier), contentAlignment = Alignment.Center) {
        Text(
            day.dayOfMonth.toString(),
            fontSize = 13.sp,
            fontWeight = if (day.isBefore(today)) FontWeight.Normal else FontWeight.SemiBold,
            color = when {
                isToday -> MaterialTheme.colorScheme.onPrimary
                red && day.isBefore(today) -> RED_DAY.copy(alpha = 0.6f)
                red -> RED_DAY
                day.isBefore(today) -> dim
                else -> ink
            },
        )
    }
    }
    Spacer(Modifier.height(NUMBER_H - 26.dp))
}

@Composable
private fun CellLabel(text: String, color: Color, ink: Color, lines: Int, single: Boolean = false, pill: Boolean = false) {
    if (pill) {
        // Le feste: una pillola piena del loro colore, così non si confondono coi turni (Antonio, 2026-12-07).
        val on = if (color.luminance() > 0.45f) Color(0xFF1B1312) else Color.White
        Box(
            Modifier.padding(start = 2.dp, end = 2.dp, bottom = if (single) 0.dp else 2.dp).fillMaxWidth()
                .clip(RoundedCornerShape(4.dp)).background(color),
        ) {
            Text(
                text, fontSize = if (single) 10.sp else 10.5.sp, lineHeight = if (single) 12.sp else 14.sp, color = on,
                fontWeight = FontWeight.Medium, maxLines = if (single) 1 else maxOf(lines, 3), overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 3.dp),
            )
        }
    } else {
    // Il nome va a capo (fino a tre righe) invece di essere tagliato (Antonio, 2026-12-03). Niente altezza fissa:
    // con un'altezza in dp il testo non ci stava e finiva coi puntini sulla prima riga. La barretta segue il testo.
    // [single]: dentro una corsia libera fra le barre, una riga sola alta come una barra.
    Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min).padding(start = 3.dp, end = 1.dp, bottom = if (single) 0.dp else 2.dp)) {
        Box(Modifier.padding(vertical = 2.dp).width(3.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(color))
        Text(
            text, fontSize = if (single) 10.sp else 10.5.sp, lineHeight = if (single) 12.sp else 14.sp, color = ink, maxLines = if (single) 1 else maxOf(lines, 3),
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 3.dp),
        )
    }
    }
}

@Composable
private fun SpanBar(ws: WeekSpan, cellW: Dp) {
    val color = Color(ws.span.color)
    val onColor = if (color.luminance() > 0.45f) Color(0xFF1B1312) else Color.White
    Box(
        Modifier.offset(x = cellW * ws.from + 2.dp, y = NUMBER_H + LANE_H * ws.lane)
            .width(cellW * (ws.to - ws.from + 1) - 4.dp).height(LANE_H - 2.dp)
            .clip(RoundedCornerShape(4.dp)).background(color),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            ws.span.text, fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, color = onColor,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/** L'icona di una riga nella bolla del giorno: il mezzo per i viaggi, la valigetta per i turni, la SIM, il resto evento o promemoria. */
internal fun monthRowIcon(row: AgendaItem): ImageVector = row.event?.let { eventIcon(it) } ?: when (row.kind) {
    com.platinum20.dashboard.agenda.AgendaKind.SIM -> Icons.Outlined.SimCard
    com.platinum20.dashboard.agenda.AgendaKind.TODO, com.platinum20.dashboard.agenda.AgendaKind.REMINDER -> Icons.Outlined.TaskAlt
    com.platinum20.dashboard.agenda.AgendaKind.DATE -> Icons.Outlined.CalendarMonth
    else -> Icons.Outlined.Event
}

/**
 * La bolla di un giorno toccato nel mese: in testa il giorno, una riga per ogni cosa (tocco = la apre), «Aggiungi
 * in questo giorno», e in basso «Apri» (la lista, su quel giorno) e Condividi.
 */
internal fun showMonthDay(
    context: android.content.Context,
    day: LocalDate,
    today: LocalDate,
    page: MonthPage,
    openRow: (AgendaItem) -> Unit,
    onOpenInList: (LocalDate) -> Unit,
) = showDayBubble(context, day, today, page.dayRows(day), openRow, onOpenInList)

/** La bolla di un giorno, dal mese o dalla settimana: le sue cose, «Aggiungi in questo giorno», Apri e Condividi. */
internal fun showDayBubble(
    context: android.content.Context,
    day: LocalDate,
    today: LocalDate,
    rows: List<Pair<String, MonthItem>>,
    openRow: (AgendaItem) -> Unit,
    onOpenInList: (LocalDate) -> Unit,
) {
    val nice = day.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM", java.util.Locale.ITALIAN))
    val name = when (day) {
        today -> "Oggi · $nice"
        today.plusDays(1) -> "Domani · $nice"
        today.minusDays(1) -> "Ieri · $nice"
        else -> nice.replaceFirstChar { it.uppercase() }
    }
    val add = dayAddPrefix(day, today)
    ActionBubble.source = "day:${day.toEpochDay()}"
    ActionBubble.show(
        BubbleHead("Giorno", name),
        *(rows.map { (_, item) -> act(BubbleGroup.VAI, monthRowIcon(item.row), item.text, item.detail) { openRow(item.row) } } +
            listOfNotNull(
                add?.let {
                    act(BubbleGroup.CREA, Icons.Outlined.Add, "Aggiungi in questo giorno", "Il + con la data già scritta") {
                        com.platinum20.dashboard.capture.CaptureComposer.open(it)
                    }
                },
                BubbleAction(Icons.AutoMirrored.Outlined.ViewList, "Apri", slot = BubbleSlot.MAIN) { onOpenInList(day) },
                rows.takeIf { it.isNotEmpty() }?.let {
                    Slot.shareText(context, dayShareText(name, it.map { (_, i) -> i.lead to i.text }))
                },
            )).toTypedArray(),
    )
}
