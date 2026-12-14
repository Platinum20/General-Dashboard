package com.platinum20.dashboard.ui.screens

import com.platinum20.dashboard.agenda.AgendaItem
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

/** L'icona e il nome di ogni vista, per le quattro icone in alto a destra. */
internal fun AgendaView.icon(): ImageVector = when (this) {
    AgendaView.LIST -> Icons.AutoMirrored.Outlined.ViewList
    AgendaView.MONTH -> Icons.Outlined.CalendarMonth
    AgendaView.WEEK -> Icons.Outlined.CalendarViewWeek
    AgendaView.YEAR -> Icons.Outlined.Apps
}

internal fun AgendaView.label(): String = when (this) {
    AgendaView.LIST -> "Lista"
    AgendaView.MONTH -> "Mese"
    AgendaView.WEEK -> "Settimana"
    AgendaView.YEAR -> "Anno"
}

private val SLOT = 38.dp

/**
 * Le quattro viste in fila (Antonio, 2026-12-08: «4 icone in riga, quella illuminata è quella scelta, animala carina»):
 * un vetro con le icone, e sotto la scelta un cerchio pieno che scivola. Il bordo che va avanti corre, quello dietro
 * lo segue con la molla più morbida: il cerchio si allunga mentre scivola e si ricompone all'arrivo.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AgendaViewSwitch(current: AgendaView, onLongPress: (() -> Unit)? = null, onPick: (AgendaView) -> Unit) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    var last by remember { mutableStateOf(current) }
    val forward = current.ordinal >= last.ordinal
    LaunchedEffect(current) { last = current }
    val left by animateDpAsState(SLOT * current.ordinal, if (forward) Motion.settle() else Motion.lively(), label = "sinistra")
    val right by animateDpAsState(SLOT * (current.ordinal + 1), if (forward) Motion.lively() else Motion.settle(), label = "destra")
    // Il fondo come il tasto tondo di prima (glassTile + glassRim), NON Modifier.glass: la barra sta dentro la pagina che
    // il vetro liquido legge, e un vetro che legge sé stesso fa cadere l'app su Android 13+ (crash 1.749, cambiando vista).
    val rim = glassRim()
    Box(
        Modifier.clip(CircleShape).background(colors.glassTile).border(rim, CircleShape).padding(3.dp),
    ) {
        Box(
            Modifier.offset(x = left).width((right - left).coerceAtLeast(SLOT * 0.6f)).height(SLOT)
                .clip(CircleShape).background(colors.primary),
        )
        Row {
            AgendaView.entries.forEach { v ->
                val on = v == current
                val tint by animateColorAsState(if (on) colors.onPrimary else colors.onSurfaceVariant, Motion.settle(), label = "icona")
                Box(
                    Modifier.size(SLOT).clip(CircleShape).bouncyPress(0.9f)
                        // Tieni premuto = il fumetto «Mostra», come l'interruttore delle Raccolte (giro 4, 9 A).
                        .combinedClickable(onClickLabel = v.label(), onLongClick = onLongPress?.let { l -> { haptic(Haptic.LONG_PRESS); l() } }) {
                            if (!on) { haptic(Haptic.TICK); onPick(v) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(v.icon(), contentDescription = v.label(), tint = tint, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/** La pillola «← Oggi» / «Oggi →» di settimana e anno: dove c'è la barra la disegna lei, se no sta in basso. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.ViewTodayPill(pill: String?, padding: PaddingValues, goToday: () -> Unit) {
    val go by rememberUpdatedState(goToday)
    val withBar = LocalBarSpace.current > 0.dp
    if (withBar) {
        val mine = remember { arrayOf<BarPill.Pill?>(null) }
        LaunchedEffect(pill) {
            mine[0] = pill?.let { BarPill.Pill(it) { go() } }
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
        var shown by remember { mutableStateOf("← Oggi") }
        if (pill != null) shown = pill
        AgendaPill(shown) { go() }
    }
}

/** «← Oggi» se si guarda dopo adesso, «Oggi →» se prima: la freccia dice da che parte sta adesso. */
internal fun <T : Comparable<T>> todayArrow(shown: T, now: T): String? = when {
    shown > now -> "← Oggi"
    shown < now -> "Oggi →"
    else -> null
}

private val HOUR_H = 46.dp
private val GUTTER = 30.dp
private val ALL_LANE = 16.dp

/**
 * L'Agenda a settimana (bozza «A», Antonio 2026-12-08): sette colonne con le ore, i turni e gli eventi come blocchi alti
 * quanto durano, le cose senza ora e gli eventi lunghi in alto. Si sfoglia trascinando come il mese; la griglia delle
 * ore scorre in su e in giù e si apre sulla prima cosa della settimana. La linea del colore è adesso.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AgendaWeekView(
    entries: List<Pair<TimelineEntry, AgendaItem>>,
    today: LocalDate,
    padding: PaddingValues,
    /** Il giorno che si guardava nell'altra vista: la settimana si apre lì. */
    startDay: LocalDate?,
    loadedFrom: LocalDate?,
    onWeek: (LocalDate) -> Unit,
    onNearStart: () -> Unit,
    onNearEnd: () -> Unit,
    openRow: (AgendaItem) -> Unit,
    onDay: (LocalDate, WeekPage) -> Unit,
) {
    val zone = remember { ZoneId.systemDefault() }
    val months = remember(entries, today, loadedFrom) { monthRange(entries.mapNotNull { it.second.day }, today, loadedFrom) }
    val weeks = remember(months) { weekRange(months) }
    val opening = remember { mondayOf(startDay ?: today) }
    val start = weeks.indexOf(opening).takeIf { it >= 0 } ?: weeks.indexOf(mondayOf(today)).coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = start) { weeks.size }
    val anchor = remember { arrayOf(weeks.getOrNull(start) ?: mondayOf(today)) }
    LaunchedEffect(pager, weeks) {
        val keep = weeks.indexOf(anchor[0])
        if (keep >= 0 && keep != pager.currentPage) pager.scrollToPage(keep)
        snapshotFlow { pager.currentPage }.collect { i ->
            val w = weeks.getOrNull(i) ?: return@collect
            anchor[0] = w
            onWeek(w)
            if (i <= 2) onNearStart()
            if (i >= weeks.size - 3) onNearEnd()
        }
    }
    // Adesso, aggiornato ogni minuto: la linea scende da sola.
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); now = LocalTime.now() } }
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pager,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
        ) { index ->
            val monday = weeks[index]
            val page = remember(monday, entries) { weekPage(monday, entries, zone) }
            WeekGrid(page, today, now, padding.calculateBottomPadding(), openRow) { day -> onDay(day, page) }
        }
        val nowWeek = mondayOf(today)
        val shown by remember(weeks) { derivedStateOf { weeks.getOrNull(pager.currentPage) } }
        val scope = rememberCoroutineScope()
        ViewTodayPill(shown?.let { todayArrow(it, nowWeek) }, padding) {
            val i = weeks.indexOf(nowWeek)
            if (i >= 0) scope.launch { pager.animateScrollToPage(i) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeekGrid(page: WeekPage, today: LocalDate, now: LocalTime, bottom: Dp, openRow: (AgendaItem) -> Unit, onDay: (LocalDate) -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    val line = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val days = page.days
    Column(Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
            Text(weekTitle(page.monday, today), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(monthCountLabel(page.count), style = MaterialTheme.typography.bodyMedium, color = dim)
        }
        // I giorni: la lettera e il numero; tocco = la bolla del giorno, come nel mese.
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(GUTTER))
            days.forEachIndexed { i, day ->
                val red = redDay(day, page.allDay[i])
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
                        .combinedClickable(onLongClick = { onDay(day) }) { onDay(day) }.padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(listOf("L", "M", "M", "G", "V", "S", "D")[i], style = MaterialTheme.typography.labelMedium, color = dim, fontWeight = FontWeight.Bold)
                    WeekDayNumber(day, today, ink, dim, red)
                }
            }
        }
        // In alto: gli eventi lunghi come barre, poi le cose senza ora di ogni giorno.
        // Le cose di un giorno solo riempiono prima le corsie che le barre lasciano libere quel giorno (come nel mese).
        val freeLanes = (0..6).map { col -> (0 until page.spanLanes).filter { l -> page.spans.none { it.lane == l && col in it.from..it.to } } }
        val allRows = (0..6).maxOf { col -> page.allDay[col].size - freeLanes[col].size }.coerceIn(0, 3)
        val topH = ALL_LANE * (page.spanLanes + allRows)
        if (topH > 0.dp) BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp).height(topH + 2.dp)) {
            val colW = (maxWidth - GUTTER) / 7
            page.spans.forEach { ws ->
                AllDayBar(ws.span.text, Color(ws.span.color), GUTTER + colW * ws.from, colW * (ws.to - ws.from + 1), ALL_LANE * ws.lane, true, onLong = { onDay(page.days[ws.from]) }) { openRow(ws.span.row) }
            }
            page.allDay.forEachIndexed { col, items ->
                val slots = freeLanes[col] + (page.spanLanes until page.spanLanes + allRows)
                val shown = if (items.size > slots.size) items.take((slots.size - 1).coerceAtLeast(0)) else items
                shown.forEachIndexed { i, it ->
                    AllDayBar(it.short, Color(it.color), GUTTER + colW * col, colW, ALL_LANE * slots[i], it.holiday, onLong = { onDay(page.days[col]) }) { openRow(it.row) }
                }
                if (items.size > slots.size && slots.isNotEmpty()) Text(
                    "+${items.size - shown.size}", fontSize = 10.sp, color = dim, textAlign = TextAlign.Center,
                    modifier = Modifier.offset(x = GUTTER + colW * col, y = ALL_LANE * slots.last()).width(colW)
                        .clickable { onDay(page.days[col]) },
                )
            }
        }
        HorizontalDivider(color = line, thickness = 1.dp, modifier = Modifier.padding(top = 4.dp))
        // Le ore: si apre sulla prima cosa della settimana, si scorre per vedere il resto.
        val density = LocalDensity.current
        val scroll = rememberScrollState(with(density) { (HOUR_H * page.firstHour()).roundToPx() })
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll)) {
            val colW = (maxWidth - GUTTER) / 7
            Box(Modifier.fillMaxWidth().height(HOUR_H * 24 + bottom + 8.dp)) {
                (0..24).forEach { h ->
                    Box(Modifier.offset(y = HOUR_H * h).fillMaxWidth()) {
                        HorizontalDivider(color = line.copy(alpha = 0.35f), thickness = 1.dp, modifier = Modifier.padding(start = GUTTER))
                        if (h in 1..23) Text(
                            h.toString(), fontSize = 10.sp, color = dim, textAlign = TextAlign.End,
                            modifier = Modifier.offset(y = (-7).dp).width(GUTTER - 6.dp),
                        )
                    }
                }
                // Oggi la colonna è appena più chiara: si trova subito.
                val todayCol = page.days.indexOf(today)
                if (todayCol >= 0) Box(
                    Modifier.offset(x = GUTTER + colW * todayCol).width(colW).height(HOUR_H * 24)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)),
                )
                page.blocks.forEach { b ->
                    val laneW = colW / b.lanes
                    val past = page.days[b.col].let { d -> d.isBefore(today) || (d == today && b.to <= now.hour * 60 + now.minute) }
                    WeekBlockBox(
                        b, x = GUTTER + colW * b.col + laneW * b.lane, y = HOUR_H * (b.from / 60f), w = laneW,
                        h = (HOUR_H * ((b.to - b.from) / 60f)).coerceAtLeast(20.dp), past = past,
                        onOpen = { openRow(b.item.row) }, onLong = { onDay(page.days[b.col]) },
                    )
                }
                if (todayCol >= 0) {
                    val y = HOUR_H * ((now.hour * 60 + now.minute) / 60f)
                    Box(Modifier.offset(x = GUTTER + colW * todayCol - 3.dp, y = y - 3.dp).size(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                    Box(Modifier.offset(x = GUTTER + colW * todayCol, y = y - 1.dp).width(colW).height(2.dp).background(MaterialTheme.colorScheme.primary))
                }
            }
        }
    }
}

@Composable
private fun WeekDayNumber(day: LocalDate, today: LocalDate, ink: Color, dim: Color, red: Boolean) {
    val isToday = day == today
    Box(
        Modifier.size(26.dp).clip(CircleShape).then(if (isToday) Modifier.background(MaterialTheme.colorScheme.primary) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            day.dayOfMonth.toString(), fontSize = 14.sp,
            fontWeight = if (day.isBefore(today)) FontWeight.Normal else FontWeight.SemiBold,
            color = when {
                isToday -> MaterialTheme.colorScheme.onPrimary
                red -> MaterialTheme.colorScheme.error.copy(alpha = if (day.isBefore(today)) 0.6f else 1f)
                day.isBefore(today) -> dim
                else -> ink
            },
        )
    }
}

/** Una striscia in alto (tutto il giorno o più giorni): tocco = la cosa, tieni premuto = il fumetto del giorno, come i blocchi con l'ora (giro 4, 6). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AllDayBar(text: String, color: Color, x: Dp, w: Dp, y: Dp, filled: Boolean, onLong: () -> Unit, onClick: () -> Unit) {
    val on = if (filled) (if (color.luminance() > 0.45f) Color(0xFF1B1312) else Color.White) else MaterialTheme.colorScheme.onSurface
    Box(
        Modifier.offset(x = x + 1.dp, y = y).width(w - 2.dp).height(ALL_LANE - 2.dp).clip(RoundedCornerShape(4.dp))
            .background(if (filled) color else color.copy(alpha = 0.22f)).combinedClickable(onLongClick = onLong, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.SemiBold, color = on, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 3.dp))
    }
}

private val NARROW_TEXT = 24.dp
private val WIDE_TEXT = 36.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeekBlockBox(b: WeekBlock, x: Dp, y: Dp, w: Dp, h: Dp, past: Boolean, onOpen: () -> Unit, onLong: () -> Unit) {
    val color = Color(b.item.color)
    val on = if (color.luminance() > 0.45f) Color(0xFF1B1312) else Color.White
    val zone = remember { ZoneId.systemDefault() }
    val ev = b.item.row.event
    val hours = if (ev != null && !ev.allDay) shortHour(ev.begin, zone) + "–" + shortHour(ev.end, zone) else b.item.lead.orEmpty()
    // Il turno è «Turno» (le ore sono sotto); il pezzo dopo mezzanotte dice che continua dal giorno prima.
    val base = if (b.item.text.startsWith("Turno")) "Turno" else b.item.text
    val name = if (b.follows) "$base · segue" else base
    Box(
        Modifier.offset(x = x + 1.dp, y = y + 1.dp).width(w - 2.dp).height(h - 2.dp)
            .alpha(if (past) 0.55f else 1f)
            .clip(RoundedCornerShape(6.dp)).background(color)
            .combinedClickable(onLongClick = onLong, onClick = onOpen),
    ) {
        // Affiancati in tre o più la striscia è troppo stretta per le lettere: solo il colore (tocco = si apre),
        // invece di «T u …» illeggibile. Stretta a metà: solo il nome.
        if (w >= NARROW_TEXT) Column(Modifier.padding(horizontal = 3.dp, vertical = 2.dp)) {
            Text(name, fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.SemiBold, color = on, maxLines = if (h > 40.dp) 3 else 1, overflow = TextOverflow.Ellipsis)
            if (w >= WIDE_TEXT && h > 30.dp && hours.isNotEmpty() && !b.follows) Text(hours, fontSize = 10.sp, lineHeight = 11.sp, color = on.copy(alpha = 0.8f), maxLines = 1)
        }
    }
}

/**
 * L'Agenda ad anno (bozza «B», Antonio 2026-12-08): dodici mesi piccoli, ogni giorno un cerchio più pieno quanto più
 * è pieno; si vedono a colpo d'occhio le settimane cariche e quelle libere. Tocco su un mese = il mese.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AgendaYearView(
    entries: List<Pair<TimelineEntry, AgendaItem>>,
    today: LocalDate,
    padding: PaddingValues,
    startYear: Int?,
    loadedFrom: LocalDate?,
    onYear: (Int) -> Unit,
    onMonth: (YearMonth) -> Unit,
) {
    val zone = remember { ZoneId.systemDefault() }
    val months = remember(entries, today, loadedFrom) { monthRange(entries.mapNotNull { it.second.day }, today, loadedFrom) }
    val years = remember(months, today) { yearRange(months, today) }
    val opening = remember { startYear ?: today.year }
    val start = years.indexOf(opening).takeIf { it >= 0 } ?: years.indexOf(today.year).coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = start) { years.size }
    LaunchedEffect(pager, years) {
        snapshotFlow { pager.currentPage }.collect { i -> years.getOrNull(i)?.let(onYear) }
    }
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pager,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding()),
        ) { index ->
            val year = years[index]
            val load = remember(year, entries) { yearLoad(year, entries, zone) }
            val count = remember(year, entries) { yearCount(year, entries, zone) }
            YearGrid(year, load, count, today, onMonth)
        }
        val shown by remember(years) { derivedStateOf { years.getOrNull(pager.currentPage) } }
        val scope = rememberCoroutineScope()
        ViewTodayPill(shown?.let { todayArrow(it, today.year) }, padding) {
            val i = years.indexOf(today.year)
            if (i >= 0) scope.launch { pager.animateScrollToPage(i) }
        }
    }
}

@Composable
private fun YearGrid(year: Int, load: Map<LocalDate, Int>, count: Int, today: LocalDate, onMonth: (YearMonth) -> Unit) {
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
            Text(year.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(monthCountLabel(count), style = MaterialTheme.typography.bodyMedium, color = dim)
        }
        (0 until 4).forEach { r ->
            Row(Modifier.fillMaxWidth().weight(1f)) {
                (0 until 3).forEach { c ->
                    val month = YearMonth.of(year, r * 3 + c + 1)
                    MiniMonth(month, load, today, Modifier.weight(1f).fillMaxHeight()) { onMonth(month) }
                }
            }
        }
    }
}

@Composable
private fun MiniMonth(month: YearMonth, load: Map<LocalDate, Int>, today: LocalDate, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val current = YearMonth.from(today) == month
    val past = month.isBefore(YearMonth.from(today))
    Column(
        modifier.padding(3.dp).clip(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
            .then(if (current) Modifier.border(1.5.dp, colors.primary, RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE)) else Modifier)
            .bouncyPress(0.95f).clickable(onClick = onClick).padding(5.dp)
            .alpha(if (past) 0.6f else 1f),
    ) {
        val name = month.month.getDisplayName(java.time.format.TextStyle.SHORT_STANDALONE, java.util.Locale.ITALIAN).replaceFirstChar { it.uppercase() }.removeSuffix(".")
        Text(name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (current) colors.primary else colors.onSurface, modifier = Modifier.padding(start = 2.dp, bottom = 2.dp))
        val first = month.atDay(1)
        val lead = first.dayOfWeek.value - 1
        val cells = lead + month.lengthOfMonth()
        val rows = (cells + 6) / 7
        (0 until rows).forEach { r ->
            Row(Modifier.fillMaxWidth().weight(1f)) {
                (0 until 7).forEach { c ->
                    val n = r * 7 + c - lead + 1
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        if (n in 1..month.lengthOfMonth()) {
                            val day = month.atDay(n)
                            val level = heatLevel(load[day] ?: 0)
                            val fill = listOf(0f, 0.25f, 0.5f, 0.85f)[level]
                            val isToday = day == today
                            Box(
                                Modifier.size(16.dp).clip(CircleShape)
                                    .background(colors.primary.copy(alpha = fill))
                                    .then(if (isToday) Modifier.border(1.5.dp, colors.onSurface, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                // Giro 4, 8 A: niente scritte sotto 10; il numero resta solo su oggi, gli altri giorni sono il cerchio.
                                if (isToday) Text(
                                    n.toString(), fontSize = 10.sp, lineHeight = 10.sp, maxLines = 1, softWrap = false,
                                    color = if (level == 3) colors.onPrimary else colors.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
