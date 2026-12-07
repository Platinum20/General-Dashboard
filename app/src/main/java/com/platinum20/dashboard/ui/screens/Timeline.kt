package com.platinum20.dashboard.ui.screens

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.animation.core.calculateTargetValue
import com.platinum20.dashboard.capture.captureTarget
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platinum20.dashboard.today.BriefKind

/**
 * Una riga della linea del tempo, uguale nella card "Prossimi giorni" di Oggi e in Note › Prossimi giorni:
 * a sinistra il pallino colorato per tipo e il nome, a destra il giorno e poi la linea con il pallino, sotto il +.
 */
data class TimelineEntry(
    val key: String,
    val kind: BriefKind,
    val text: String,
    /** Il giorno scritto a destra, solo sulla prima riga di quel giorno. */
    val dayLabel: String?,
    /** Colore del calendario per gli eventi, 0 = quello normale. */
    val color: Int = 0,
    /** "Scaduti": il giorno in rosso. */
    val late: Boolean = false,
    /** Già passato: tutto più tenue. */
    val past: Boolean = false,
    /** Sempre visibile dopo il nome, che si accorcia lui (le righe di una nota). */
    val trailing: String? = null,
    /** Il mese che comincia con questa riga ("NOVEMBRE"): sopra si disegna il segno del mese. */
    val month: String? = null,
    /** Un promemoria fatto: spunta piena e nome barrato. */
    val done: Boolean = false,
    /** La miniatura al posto dell'icona: il video da guardare più tardi, la foto della nota. */
    val image: String? = null,
    /** La riga di Oggi: si disegna come il segno "OGGI", non come una voce (Antonio). */
    val todayHeader: Boolean = false,
    /** La prima cosa dopo oggi nel mese in corso: sopra c'è il segno "PIÙ AVANTI" (Antonio). */
    val later: Boolean = false,
    /** Un evento con inizio e fine (treni, turni, impegni): la riga mostra inizio e fine uniti da una linea. */
    val trip: TripStops? = null,
    /** La prima riga di un giorno dopo un altro giorno: sopra c'è un sottile divisore (Antonio). */
    val divider: Boolean = false,
    /** L'ora, su una riga sua sotto il nome (Antonio): "09:30". Dal 1.423 sta nella colonna dell'icona. */
    val time: String? = null,
    /** Una riga piccola sotto il nome: età e quanto manca per le date ("compie 34 anni · tra 12 giorni", punto 23). */
    val detail: String? = null,
    /** Il numero del giorno di [dayLabel] (non più disegnato nel pallino dal 1.472, Antonio). */
    val dayNumber: Int? = null,
    /** Il tipo per il pallino colorato sulla linea; null = quello di [kind]. */
    val dot: RowDot? = null,
    /** Il colore scelto toccando il pallino nella pagina della cosa ([com.platinum20.dashboard.notes.ItemColors]); 0 = quello del tipo. */
    val custom: Int = 0,
    /** Un evento lungo ([isLong]): al posto del pallino un pezzetto di linea che sfuma ([LongSpan]). */
    val span: LongSpan? = null,
    /** La riga sotto in arancio: un pacco in ritardo ("In ritardo da ieri"). Arancio = attenzione. */
    val detailUrgent: Boolean = false,
    /** Già finito oggi (l'evento è passato, il pacco è arrivato): tenue come il passato, ma resta sotto OGGI (idea R2-2). */
    val finished: Boolean = false,
    /** Annullato: il nome barrato (idea 1). */
    val struck: Boolean = false,
    /** «SETTIMANA DEL 7» sopra il giorno: comincia una settimana nuova (idea R2-8). */
    val week: String? = null,
    /** Accanto al nome del giorno, più tenue: «libero» nelle settimane di turni (idea R3-3). */
    val dayNote: String? = null,
    /** Sopra la riga, piccolo: il tempo libero dopo l'impegno prima, «2 h libere» (idea 7). */
    val freeBefore: String? = null,
    /** La riga sotto è quella di una festività: davanti l'icona della festa. */
    val holiday: Boolean = false,
    /** Un giorno vuoto ([AgendaScale]): solo il nome del giorno, tenue, con «libero». */
    val emptyDay: Boolean = false,
    /** Lo spazio (dp) sopra il nome del giorno: la sera e la notte prima ([AgendaScale.gaps]). */
    val gapAboveDay: Float = 0f,
    /** Lo spazio (dp) subito sopra la riga: il tempo dalla cosa prima o dalla mezzanotte. */
    val gapBefore: Float = 0f,
    /** Lo spazio sopra il giorno viene da un giorno vuoto: linea tratteggiata. */
    val gapDashed: Boolean = false,
) {
    /** Tenue: passato o finito oggi. */
    val dim: Boolean get() = past || finished

    /** Il colore del pallino (e del pezzo di linea degli eventi con orario). */
    fun dotColor(): Int = if (custom != 0) custom else (dot ?: RowDot.of(kind)).argb(color)
}

/**
 * Che cosa è una riga del calendario: al posto dell'icona c'è un pallino colorato sulla linea (Antonio, 2026-11-11).
 * Un colore per tipo; gli eventi tengono il colore del loro calendario (i turni hanno il loro).
 */
enum class RowDot(private val argb: Int) {
    EVENT(0xFF2E9E8F.toInt()),
    TRAIN(0xFF2E9E5B.toInt()),
    TASK(0xFFE35D8F.toInt()),
    DATE(0xFFE0A100.toInt()),
    NOTE(0xFF9A968C.toInt()),
    PARCEL(0xFFA0714F.toInt()),
    SIM(0xFF5C7A99.toInt()),
    HABIT(0xFF8BC34A.toInt());

    /** [eventColor]: il colore del calendario, che vale solo per gli eventi (0 = nessuno). */
    fun argb(eventColor: Int): Int = if (this == EVENT && eventColor != 0) eventColor else argb

    companion object {
        fun of(kind: BriefKind): RowDot = when (kind) {
            BriefKind.EVENT -> EVENT
            BriefKind.TASK -> TASK
            BriefKind.DATE -> DATE
            BriefKind.PARCEL -> PARCEL
            BriefKind.HABIT -> HABIT
            else -> NOTE
        }
    }
}

/**
 * Un viaggio in treno su una riga sola (Antonio): in alto l'ora e la stazione di partenza, in basso quelle di
 * arrivo, fra le due quanto dura e che treno è. [begin]/[end] servono per il pallino "sei qui" durante il viaggio.
 */
data class TripStops(
    val departAt: String,
    val from: String,
    val arriveAt: String,
    val to: String,
    val middle: String,
    val begin: Long,
    val end: Long,
    /** Fra inizio e fine, su quante righe servono: le creator di un turno. */
    val names: String? = null,
    /** Il nome su una riga sua sopra inizio e fine (Antonio); null per i treni, dove il nome è la stazione. */
    val title: String? = null,
    /** Un turno: quanti siamo, come icona fra la durata ([middle]) e con chi ([extra]: "In doppio con Marco"). */
    val people: Int? = null,
    val extra: String = "",
    /** Una riga sotto [middle]: per un treno "Intercity 612 · Carrozza 5 · Posto 42D", per un turno venduto, scaglione e guadagno (Antonio). */
    val below: String? = null,
    /** Gli orari del biglietto quando il ritardo li sposta: barrati e piccoli accanto a quelli veri (2026-11-20). */
    val plannedDepart: String? = null,
    val plannedArrive: String? = null,
    /** Il ritardo ("+97 min") dentro [middle], da colorare in arancio: attenzione. */
    val late: String? = null,
    /** La prima cosa da fare dei suoi appunti ("📝 Portare badge", idea 1, 2026-11-23). */
    val memo: String? = null,
    /** Annullato: il nome in alto barrato (idea 1). */
    val struck: Boolean = false,
    /** Si accavalla con un'altra cosa: il pallino rosso in alto a destra, sulla riga del nome (idea R2-10). */
    val clash: Boolean = false,
    /** Nell'Agenda: lo spazio fra inizio e fine in scala col tempo che dura ([AgendaScale.dp]); null = fisso. */
    val scaledMid: Float? = null,
) {
    /**
     * Lo spazio (dp) fra inizio e fine: uguale per tutti, non più in base alla durata, che è già scritta in mezzo
     * ("5 h"). Così ogni evento è alto uguale e stretto (Antonio, 2026-11-10).
     */
    fun midDp(): Float = MID_DP

    /**
     * L'altezza minima fra inizio e fine: quella della durata, ma con le creator in mezzo decide il testo,
     * che dice già quanto dura ("5 h"): niente buchi sopra e sotto (Antonio).
     */
    fun middleMinDp(): Float = scaledMid ?: if (names != null) 0f else midDp()

    /** Quanto del viaggio è fatto (0..1) adesso; null prima di partire e dopo l'arrivo. */
    fun progress(now: Long): Float? =
        if (end > begin && now in begin until end) (now - begin).toFloat() / (end - begin) else null

    companion object {
        const val MID_DP = 14f
    }
}

/**
 * Una riga della linea del tempo. [top]/[bottom]: se la linea continua sopra e sotto il pallino.
 * [onIcon]: per i promemoria in Note, toccando il cerchio a sinistra si segna fatto.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TimelineRow(
    entry: TimelineEntry,
    top: Boolean,
    bottom: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onIcon: (() -> Unit)? = null,
    /** 16 dp dentro una card (Oggi); 0 nelle pagine, dove la linea sta sullo sfondo senza card. */
    start: Dp = 16.dp,
    /** Tenendo premuto: di solito il fumetto di vetro con le azioni ([ActionBubble]). */
    onLongClick: (() -> Unit)? = null,
    /** Vibrare al cambio di mese: solo nelle pagine aperte, non nelle card di anteprima (Antonio). */
    monthTick: Boolean = true,
    /** Il segno del mese è già stato disegnato sopra (sopra "OGGI"): qui non si ripete. */
    showMonth: Boolean = true,
    /** La lista in cui sta la riga ([SharedRows]): il titolo vola solo verso la scheda aperta da qui. */
    sharedScope: String = SharedRows.PAGE,
    /** Tenendo premuto il nome del giorno ("Domani ———"): il fumetto del giorno (Aggiungi, Condividi). */
    onDayLongClick: (() -> Unit)? = null,
    /** Il fumetto aperto è quello di questo giorno: la sua riga resta accesa. */
    dayHeld: Boolean = false,
) {
    val haptic = rememberHaptic()
    val line = MaterialTheme.colorScheme.outlineVariant
    val headed = entry.dayLabel != null && !entry.todayHeader
    val monthShown = showMonth && entry.month != null
    val laterShown = entry.later && !monthShown
    // Sotto un segno (mese, PIÙ AVANTI) il giorno sta sulla riga del segno, non su una riga vuota sua (Antonio).
    // Dal 1.389 il giorno ha sempre la sua riga, col nome a sinistra e la linea fino al pallino (Antonio).
    val dayOnMarker = false
    val dayColor = dayLabelColor(entry.late, entry.past)
    // Il tempo prima del giorno: la sera e la notte, o i giorni vuoti (tratteggio).
    if (entry.dayLabel != null && entry.gapAboveDay > 0f) TimelineTimeGap(entry.gapAboveDay, start, line, dashed = entry.gapDashed)
    if (monthShown) entry.month?.let {
        TimelineMonthMarker(it, start = start, top = top, tick = monthTick,
            day = entry.dayLabel.takeIf { dayOnMarker }, dayColor = dayColor)
    }
    if (laterShown) TimelineMonthMarker("PIÙ AVANTI", start = start, top = top, tick = monthTick,
        day = entry.dayLabel.takeIf { dayOnMarker }, dayColor = dayColor)
    // Fra un giorno e l'altro un filo sottile: si capisce dove finisce un giorno. Dove c'è già un segno, no.
    // Il giorno su una riga sua, con il divisorio sulla stessa riga: "———— Ieri ●" (Antonio). Così la linea non
    // passa sopra il titolo della prima cosa del giorno. Dove c'è già un segno (mese, PIÙ AVANTI) niente filo.
    // La settimana nuova: più leggera del mese, col suo pallino medio. Dove c'è già il mese, no.
    if (headed && !monthShown && !laterShown && entry.span != LongSpan.END_JOINED) entry.week?.let { TimelineWeekMarker(it, start = start, line = line, top = top) }
    if (headed && !dayOnMarker) TimelineDayHeader(
        entry.dayLabel!!, start, line, top,
        note = entry.dayNote,
        rule = true,
        late = entry.late, past = entry.past,
        through = Color(entry.dotColor()).copy(alpha = if (entry.past) 0.55f else 1f).takeIf { entry.span == LongSpan.END_JOINED && entry.trip == null },
        onLongClick = onDayLongClick?.let { long -> { haptic(Haptic.LONG_PRESS); long() } },
        held = dayHeld,
    )
    // Un giorno vuoto è solo il suo nome: «Mer 9 · libero».
    if (entry.emptyDay) return
    // Il tempo dalla cosa prima (o dalla mezzanotte): spazio vuoto con la linea che passa.
    if (!entry.todayHeader && entry.gapBefore > 0f) TimelineTimeGap(entry.gapBefore, start, line, dashed = false)
    // Il tempo libero dopo l'impegno prima: piccolo, sulla linea, senza pallino (idea 7).
    if (!headed && !entry.todayHeader) entry.freeBefore?.let { TimelineFreeGap(it, start = start, line = line) }
    if (entry.todayHeader) {
        TimelineNowMarker(modifier.padding(start = start, end = start), total = entry.trailing, onClick = { haptic(Haptic.TICK); onClick() }, top = top)
        return
    }
    // La riga appena cambiata (spuntata, salvata, spostata) si accende un attimo nel suo nuovo posto.
    val flash = androidx.compose.runtime.remember(entry.key) { androidx.compose.animation.core.Animatable(0f) }
    val flashAt = RowFlash.marks[entry.key]
    androidx.compose.runtime.LaunchedEffect(flashAt) {
        if (flashAt == null || !RowFlash.fresh(entry.key)) return@LaunchedEffect
        flash.snapTo(1f)
        flash.animateTo(0f, androidx.compose.animation.core.tween(RowFlash.FADE_MS, delayMillis = RowFlash.HOLD_MS, easing = Motion.Standard))
    }
    // Spuntando, la riga resta dov'è un attimo già barrata: si vede cosa hai fatto prima che vada al suo posto.
    var ticking by androidx.compose.runtime.remember(entry.key, entry.done) { androidx.compose.runtime.mutableStateOf(false) }
    val pop = androidx.compose.runtime.remember(entry.key) { androidx.compose.animation.core.Animatable(1f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val shownDone = entry.done != ticking
    val tick: (() -> Unit)? = onIcon?.let { act ->
        {
            if (!ticking) {
                ticking = true
                haptic(Haptic.CONFIRM)
                scope.launch {
                    pop.animateTo(1.3f, androidx.compose.animation.core.tween(Motion.EXIT_MS / 2, easing = Motion.Decelerate))
                    pop.animateTo(1f, Motion.lively())
                }
                RowFlash.later(entry.key, act)
            }
        }
    }
    val flashColor = MaterialTheme.colorScheme.primary
    val held = ActionBubble.heldBy(entry.key)
    // Premendo si stringono il pallino (o il pezzo colorato) e il testo, la linea verticale resta ferma (Antonio, 2026-11-11).
    val press = androidx.compose.runtime.remember(entry.key) { androidx.compose.animation.core.Animatable(1f) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            // Una riga appena comparsa è il posto dove atterra il pallino del +, se è a schermo.
            .then(if (flashAt != null) Modifier.captureTarget(RowFlash.target(entry.key)) else Modifier)
            .drawBehind {
                val f = maxOf(flash.value, if (held) 1f else 0f)
                if (f > 0f) drawRoundRect(
                    flashColor.copy(alpha = 0.14f * f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()),
                )
            }
            .bouncyPress(0.98f, external = press)
            .combinedClickable(
                onClick = { SharedRows.origin = sharedScope; onClick() },
                onLongClick = onLongClick?.let { long ->
                    {
                        SharedRows.origin = sharedScope
                        haptic(Haptic.LONG_PRESS)
                        long()
                        // Finché il fumetto è aperto, questa riga resta accesa: si vede di chi sono le azioni.
                        ActionBubble.source = entry.key
                    }
                },
            )
            .padding(start = start, end = start),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = entry.color.takeIf { it != 0 }?.let { Color(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant
        // Il pallino colorato per tipo al posto dell'icona (Antonio, 2026-11-11).
        val dotColor = Color(entry.dotColor()).copy(alpha = if (entry.dim) 0.55f else 1f)
        // La linea del tempo a sinistra (1.465, Antonio, variante H): un turno o un evento con orario colora
        // il suo pezzo di linea, dall'inizio alla fine, invece di avere una lineetta sua.
        val trip = entry.trip
        val tripLine = tripLine()
        TimelineGutter(
            Modifier.fillMaxHeight(),
            line,
            // Il pallino largo quanto il pezzo colorato dei treni ([TRIP_STROKE]): stesso segno, solo più corto (Antonio).
            dot = if (trip != null || entry.span != null) null else dotColor to TRIP_STROKE,
            span = entry.span?.takeIf { trip == null }?.let { it to dotColor },
            top = top || headed,
            bottom = bottom,
            // Il pallino si stringe di più del testo, sennò su 4 dp non si vede.
            press = { 1f - (1f - press.value) * 4f },
            segment = trip?.let {
                TripSegment(
                    color = dotColor,
                    from = TRIP_PAD + (if (it.title != null) tripLine else 0.dp) + tripLine / 2,
                    toBottom = TRIP_PAD + tripLine / 2,
                    progress = it.progress(System.currentTimeMillis()),
                )
            },
        )
        Spacer(Modifier.width(6.dp))
        Row(
            Modifier.weight(1f).graphicsLayer {
                scaleX = press.value
                scaleY = press.value
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
        if (trip != null) {
            TripBlock(trip, tint, entry.dim, Modifier.weight(1f), Modifier.sharedItem(SharedRows.key(sharedScope, entry.key)), rail = false)
        } else {
        // La spunta solo sulle cose che si spuntano: un promemoria con data già fatto tiene la sua ora ed è
        // barrato, come le altre righe passate (Antonio, revisione Agenda 2026-12-01).
        if (onIcon != null || (entry.done && entry.time == null)) {
            // La spunta al centro della colonna dell'ora, larga come quella degli Appunti (giro 3, 4 A).
            Box(Modifier.width(AGENDA_LEAD), contentAlignment = Alignment.Center) {
                CanvasCheck(
                    shownDone,
                    border = tint,
                    description = if (shownDone) "Da fare" else "Fatto",
                    modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value },
                    onToggle = tick,
                )
            }
            Spacer(Modifier.width(8.dp))
        } else if (entry.image != null) {
            // La foto della nota al posto dell'icona, quadrata e grande quanto la riga (1.482): si riconosce subito.
            coil3.compose.AsyncImage(
                model = entry.image.let { if (it.startsWith("/")) java.io.File(it) else it },
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.padding(vertical = 4.dp).size(36.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE)),
            )
            Spacer(Modifier.width(10.dp))
        } else if (entry.time != null && entry.span == null) {
            // Le cose con un orario hanno l'ora nella colonna dell'icona (1.423): una colonna sola a sinistra.
            // Stessa grandezza delle ore dei treni e degli eventi ([TripStop]): una sola misura per le ore (Antonio).
            Text(
                entry.time,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                // Bianca come le ore degli eventi, grigia solo nel passato (revisione Agenda 2026-12-01).
                color = if (entry.dim) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.widthIn(min = AGENDA_LEAD),
            )
            Spacer(Modifier.width(8.dp))
        }
        // Senza ora il nome parte dove partono le ore degli altri: un margine solo (revisione Agenda 2026-12-01).
        Column(Modifier.weight(1f).padding(vertical = 7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
            // Inizio e Fine di un evento lungo: l'ora sulla riga del nome, come gli altri eventi con orario (Antonio, A).
            if (entry.span != null && entry.time != null) {
                Text(entry.time, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (entry.dim) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Spacer(Modifier.width(10.dp))
            }
            Text(
                entry.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (entry.dim || shownDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (shownDone || entry.struck) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Lo stesso titolo della scheda: toccando la riga vola lì ([sharedItem]).
                modifier = Modifier.sharedItem(SharedRows.key(sharedScope, entry.key)),
            )
            }
            // La riga sotto come quella di mezzo degli eventi ("6 h 30 min"): stessa misura ovunque.
            entry.detail?.let {
                val tint = if (entry.detailUrgent && !entry.dim) Urgent.current else MaterialTheme.colorScheme.onSurfaceVariant
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (entry.holiday) androidx.compose.material3.Icon(
                        Icons.Outlined.Celebration, contentDescription = null, tint = tint,
                        modifier = Modifier.padding(end = 5.dp).size(15.dp),
                    )
                    Text(it, style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        entry.trailing?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
        }
        }
        }
    }
}

/** Il pezzo colorato della linea per un evento con orario: da [from] dall'alto a [toBottom] dal fondo. */
private class TripSegment(val color: Color, val from: Dp, val toBottom: Dp, val progress: Float?)

/** L'altezza delle righe di inizio e fine: stretta, come una riga di testo (Antonio, 2026-11-10). */
private val TRIP_LINE = 20.dp

/**
 * [TRIP_LINE], ma mai più bassa del testo: con il carattere grande del telefono l'ora finiva sopra la riga
 * dopo e l'ultima usciva dalla card (2026-11-12).
 */
@Composable
private fun tripLine(): Dp {
    val line = MaterialTheme.typography.bodyMedium.lineHeight
    val text = if (line.isSpecified) with(LocalDensity.current) { line.toDp() } else TRIP_LINE
    return maxOf(TRIP_LINE, text)
}

/** Larga quanto "123,45 €": gli importi fino a mille stanno tutti nella stessa colonna. */
private val TRIP_PAD = 2.dp

/**
 * Il viaggio: a sinistra la linea dalla partenza (cerchio vuoto) all'arrivo (pallino pieno), col pallino
 * "sei qui" mentre sei in treno; a destra ore e stazioni, e in mezzo durata e treno.
 * Gli altri eventi hanno il nome su una riga sua sopra ([TripStops.title]), poi solo gli orari (Antonio).
 */
@Composable
internal fun TripBlock(
    trip: TripStops,
    tint: Color,
    past: Boolean,
    modifier: Modifier,
    title: Modifier = Modifier,
    /** La lineetta sua; nel calendario no: lì il pezzo colorato sta sulla linea del tempo. */
    rail: Boolean = true,
) {
    val text = if (past) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    val sub = MaterialTheme.colorScheme.onSurfaceVariant
    val here = MaterialTheme.colorScheme.primary
    val urgent = Urgent.current
    val progress = trip.progress(System.currentTimeMillis())
    val lineH = tripLine()
    Column(modifier.padding(vertical = TRIP_PAD)) {
        trip.title?.let {
            Box(Modifier.height(lineH), contentAlignment = Alignment.CenterStart) {
                // Il nome dell'evento: toccando la riga vola sul titolo della scheda ([sharedItem]).
                Text(it, style = MaterialTheme.typography.bodyMedium, color = text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = title)
            }
        }
        Row(Modifier.height(IntrinsicSize.Min)) {
            // La linea va dall'inizio alla fine anche quando in mezzo ci sono più righe (le creator).
            Box(
                Modifier.width(if (rail) 16.dp else 0.dp).fillMaxHeight().heightIn(min = lineH * 2 + trip.middleMinDp().dp).drawBehind {
                    if (!rail) return@drawBehind
                    val x = size.width / 2
                    val top = lineH.toPx() / 2
                    val bottom = size.height - lineH.toPx() / 2
                    val r = 4.dp.toPx()
                    val stroke = 2.dp.toPx()
                    drawLine(tint.copy(alpha = 0.55f), Offset(x, top + r), Offset(x, bottom - r), stroke)
                    drawCircle(tint, r - stroke / 2, Offset(x, top), style = Stroke(stroke))
                    drawCircle(tint, r, Offset(x, bottom))
                    progress?.let { drawCircle(here, 4.5.dp.toPx(), Offset(x, top + (bottom - top) * it)) }
                },
            )
            if (rail) Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                TripStop(trip.departAt, trip.from, text, lineH, if (trip.title == null) title else Modifier, trip.plannedDepart, urgent,
                    struck = trip.struck, clash = trip.clash && !past)
                // In mezzo tutto allineato agli orari: le creator e poi durata e guadagno. L'altezza è quella
                // della durata, o di più se il testo non ci sta: niente spazi vuoti con il testo che galleggia.
                Box(Modifier.fillMaxWidth().heightIn(min = trip.middleMinDp().dp), contentAlignment = Alignment.CenterStart) {
                    // Un turno è sempre alto due righe (durata + guadagno), anche prima che ci sia il guadagno:
                    // da fare alto come fatto, con la riga in mezzo al centro (Antonio, 2026-11-11).
                    if (trip.people != null) Column(Modifier.alpha(0f).clearAndSetSemantics { }) {
                        Text(" ", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        Text(" ", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    Column(Modifier.padding(vertical = if (trip.names != null) 4.dp else 0.dp)) {
                        // Una riga sola, anche con tre creator: tutti i turni alti uguali (Antonio).
                        trip.names?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        // Un turno: "5 h · In doppio con Chiara", senza icona, come la riga di mezzo degli altri.
                        if (trip.people != null) Text(
                            listOf(trip.middle, trip.extra).filter { it.isNotEmpty() }.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = sub,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        ) else if (trip.middle.isNotEmpty()) Text(
                            // Il treno su due righe: durata, sotto il biglietto; su una sola si tagliava (Antonio, 1.669).
                            lateMiddle(trip.middle, trip.late, urgent),
                            style = MaterialTheme.typography.labelMedium,
                            color = sub,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        // Le due righe stanno insieme al centro fra partenza e arrivo.
                        trip.below?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        trip.memo?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                TripStop(trip.arriveAt, trip.to, text, lineH, planned = trip.plannedArrive, urgent = urgent)
            }
        }
    }
}

/** Una persona, due o un gruppo: da solo, in doppio, in tre o più. */
internal fun peopleIcon(people: Int) = when {
    people <= 1 -> Icons.Outlined.Person
    people == 2 -> Icons.Outlined.People
    else -> Icons.Outlined.Groups
}

/** Per TalkBack, al posto dell'icona. */
internal fun peopleLabel(people: Int) = when {
    people <= 1 -> "Da solo"
    people == 2 -> "In doppio"
    else -> "In $people"
}

/** [middle] con il ritardo in arancio, il resto com'è. */
private fun lateMiddle(middle: String, late: String?, urgent: Color): androidx.compose.ui.text.AnnotatedString {
    val at = late?.let { middle.indexOf(it) } ?: -1
    return androidx.compose.ui.text.buildAnnotatedString {
        append(middle)
        if (at >= 0) addStyle(androidx.compose.ui.text.SpanStyle(color = urgent), at, at + late!!.length)
    }
}

/**
 * Ora e stazione. Con [planned] l'ora è spostata dal ritardo: in arancio, e accanto quella del biglietto
 * barrata e più piccola, così si vede cosa è cambiato senza perdere l'orario vero.
 */
@Composable
private fun TripStop(
    time: String,
    station: String,
    color: Color,
    height: Dp,
    title: Modifier = Modifier,
    planned: String? = null,
    urgent: Color = color,
    struck: Boolean = false,
    /** Il pallino rosso in fondo alla riga: si accavalla con un'altra cosa (idea R2-10). */
    clash: Boolean = false,
) {
    Row(Modifier.height(height).then(if (clash) Modifier.fillMaxWidth() else Modifier), verticalAlignment = Alignment.CenterVertically) {
        Text(time, style = MaterialTheme.typography.bodyMedium, color = if (planned != null) urgent else color, maxLines = 1)
        if (planned != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                planned,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough,
                maxLines = 1,
                modifier = Modifier.semantics { contentDescription = "invece delle $planned" },
            )
        }
        if (station.isNotEmpty()) {
            Spacer(Modifier.width(10.dp))
            Text(station, style = MaterialTheme.typography.bodyMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textDecoration = if (struck) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                modifier = title.then(if (clash) Modifier.weight(1f) else Modifier))
        }
        if (clash) {
            val red = MaterialTheme.colorScheme.error
            if (station.isEmpty()) Spacer(Modifier.weight(1f))
            Box(
                Modifier.padding(start = 8.dp, end = 4.dp).size(8.dp)
                    .semantics { contentDescription = "Si accavalla con un'altra cosa" }
                    .drawBehind { drawCircle(red) },
            )
        }
    }
}

private val GUTTER = 22.dp

/** Lo spessore del pezzo colorato di un evento con orario, e il diametro del pallino delle altre cose. */
private val TRIP_STROKE = 4.dp

/**
 * Il pallino del giorno (anche OGGI, uguale) e quello più grande del mese. Il numero nel cerchio (1.470) è stato
 * tolto: il giorno si legge nel nome accanto, "Dom 15", e i pallini sono di nuovo piccoli (Antonio, 2026-11-11).
 */
private val DAY_DOT = 8.dp
private val MONTH_DOT = 12.dp
/** La settimana: più grande del giorno, più piccolo del mese. */
private val WEEK_DOT = 10.dp

/** La linea del mese: più spessa di quella dei giorni (1 dp). */
private val MONTH_RULE = 3.dp



/** Il colore del nome del giorno: rosso se in ritardo, tenue se passato, altrimenti inchiostro (blu solo OGGI). */
@Composable
private fun dayLabelColor(late: Boolean, past: Boolean): Color = when {
    late -> MaterialTheme.colorScheme.error
    past -> MaterialTheme.colorScheme.onSurfaceVariant
    else -> MaterialTheme.colorScheme.onSurface
}

/**
 * L'intestazione di un giorno: a sinistra il nome, poi la linea che arriva fino al pallino grande sulla linea
 * del tempo, come OGGI e i mesi: separa dal giorno prima.
 */
@Composable
private fun TimelineDayHeader(label: String, start: Dp, line: Color, top: Boolean, rule: Boolean, late: Boolean, past: Boolean,
    /** Più tenue accanto al nome: «libero». */
    note: String? = null,
    /** La linea di un evento lungo che passa di qui ([LongSpan.END_JOINED]): la linea piena sotto il pallino. */
    through: Color? = null,
    onLongClick: (() -> Unit)? = null,
    held: Boolean = false) {
    val color = dayLabelColor(late, past)
    val glow = MaterialTheme.colorScheme.primary
    val press = if (onLongClick == null) Modifier else Modifier.pointerInput(onLongClick) { detectTapGestures(onLongPress = { onLongClick() }) }
    val dot = when {
        past -> MaterialTheme.colorScheme.outline
        late -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        Modifier.fillMaxWidth().height(26.dp)
            // Acceso finché il suo fumetto è aperto, come le righe tenute premute.
            .drawBehind { if (held) drawRoundRect(glow.copy(alpha = 0.14f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(13.dp.toPx())) }
            .then(press)
            .padding(start = start, end = start).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Il pallino sulla linea a sinistra, il nome e poi il filo fino in fondo: "● Domani ———" (1.465).
        TimelineGutter(Modifier.fillMaxHeight(), line, dot = dot to DAY_DOT, top = top, bottom = true,
            span = through?.let { LongSpan.THROUGH to it })
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
        note?.let {
            Text(" · $it", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).drawBehind { if (rule) drawRect(line) })
    }
}

/**
 * Dove comincia una settimana (idea R2-8): come il segno del mese ma più leggero, scritta piccola e tenue, un
 * tratteggio al posto della riga e nessun pallino: la linea del tempo ci passa dritta.
 */
@Composable
private fun TimelineWeekMarker(label: String, start: Dp, line: Color, top: Boolean) {
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().height(24.dp).padding(start = start, end = start).semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Un pallino fra quello del giorno e quello del mese (Antonio, 2026-12-02): si vede dove comincia la settimana.
        TimelineGutter(Modifier.fillMaxHeight(), line, dot = dim to WEEK_DOT, top = top, bottom = true)
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, letterSpacing = 0.8.sp),
            color = dim, maxLines = 1)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).drawBehind {
            val dash = 4.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(line, Offset(x, size.height / 2), Offset(minOf(x + dash, size.width), size.height / 2), 1.dp.toPx())
                x += dash * 2
            }
        })
    }
}

/** Il tempo che passa (Antonio, 2026-12-07): spazio vuoto alto [height] dp, con la linea del tempo che ci passa. */
@Composable
private fun TimelineTimeGap(height: Float, start: Dp, line: Color, dashed: Boolean) {
    if (height < 1f) return
    Box(
        Modifier.fillMaxWidth().height(height.dp).padding(start = start).clearAndSetSemantics { }.drawBehind {
            val x = GUTTER.toPx() / 2
            val stroke = 2.dp.toPx()
            if (!dashed) { drawLine(line, Offset(x, 0f), Offset(x, size.height), stroke); return@drawBehind }
            val dash = 3.dp.toPx()
            var y = 0f
            while (y < size.height) {
                drawLine(line, Offset(x, y), Offset(x, minOf(y + dash, size.height)), stroke)
                y += dash * 2
            }
        },
    )
}

/** Il tempo libero fra due impegni (idea 7): «2 h libere» piccolo e corsivo, sotto le ore, con la linea che passa. */
@Composable
private fun TimelineFreeGap(label: String, start: Dp, line: Color) {
    Row(
        Modifier.fillMaxWidth().height(20.dp).padding(start = start, end = start),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimelineGutter(Modifier.fillMaxHeight(), line, dot = null, top = true, bottom = true)
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/**
 * Il pezzetto di linea di un evento lungo (Antonio, 2026-12-01): sulla voce d'inizio una lineetta e poi il
 * tratteggio che sfuma; sulla voce di fine il tratteggio e poi la lineetta. Resta dentro la sua riga.
 */
enum class LongSpan {
    START, END,
    /** Inizio e Fine attaccate, senza niente in mezzo: la linea piena le unisce ([joinLongSpans]). */
    START_JOINED, END_JOINED,
    /** Il giorno della fine, attraversato dalla linea. */
    THROUGH,
}

/** Trattini che sfumano da [from] a [to] (y), con l'opacità che va da [a0] a [a1]. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.fadingDashes(color: Color, x: Float, from: Float, to: Float, a0: Float, a1: Float, width: Float) {
    val dash = 3.dp.toPx()
    val gap = 3.dp.toPx()
    val down = to >= from
    val len = kotlin.math.abs(to - from)
    var d = 0f
    while (d < len) {
        val e = minOf(d + dash, len)
        val a = a0 + (a1 - a0) * (d / len)
        val y0 = if (down) from + d else from - d
        val y1 = if (down) from + e else from - e
        drawLine(color.copy(alpha = color.alpha * a), Offset(x, y0), Offset(x, y1), width)
        d += dash + gap
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.longSpan(span: LongSpan, color: Color, x: Float, width: Float) {
    val mid = size.height / 2
    val h = size.height
    val solid = 7.dp.toPx()
    val round = androidx.compose.ui.graphics.StrokeCap.Round
    val a = minOf(6.dp.toPx(), mid)
    when (span) {
        LongSpan.START_JOINED -> { drawLine(color, Offset(x, a), Offset(x, h), width, cap = round); return }
        LongSpan.END_JOINED -> { drawLine(color, Offset(x, 0f), Offset(x, h - a), width, cap = round); return }
        LongSpan.THROUGH -> { drawLine(color, Offset(x, 0f), Offset(x, h), width); return }
        else -> Unit
    }
    // La fine è lo specchio esatto dell'inizio: stesse misure, capovolte (Antonio).
    fun y(v: Float) = if (span == LongSpan.START) v else h - v
    drawLine(color, Offset(x, y(a)), Offset(x, y(mid + solid)), width, cap = round)
    fadingDashes(color, x, y(mid + solid + 3.dp.toPx()), y(h), 0.9f, 0.1f, width)
}

/** Il pezzo di linea di una riga: sopra e/o sotto il centro, con il pallino (colore e grandezza) se c'è. */
@Composable
private fun TimelineGutter(
    modifier: Modifier, line: Color, dot: Pair<Color, Dp>?, top: Boolean, bottom: Boolean, segment: TripSegment? = null,
    /** Un evento lungo: il pezzetto che sfuma, col suo colore. */
    span: Pair<LongSpan, Color>? = null,
    /** La scala della pressione per pallino e pezzo colorato (letta mentre disegna); la linea grigia non si muove. */
    press: () -> Float = { 1f },
) {
    val here = MaterialTheme.colorScheme.primary
    Box(
        modifier.width(GUTTER).drawBehind {
            val x = size.width / 2
            val mid = size.height / 2
            val stroke = 2.dp.toPx()
            if (top) drawLine(line, Offset(x, 0f), Offset(x, mid), stroke)
            if (bottom) drawLine(line, Offset(x, mid), Offset(x, size.height), stroke)
            val k = press().coerceIn(0.5f, 1.2f)
            // Prima la linea dell'evento lungo, poi il pallino del giorno sopra (resta anche dove la linea passa).
            span?.let { (kind, color) -> longSpan(kind, color, x, TRIP_STROKE.toPx() * k) }
            dot?.let { (color, r) -> drawCircle(color, r.toPx() / 2 * k, Offset(x, mid)) }
            segment?.let { s ->
                val a0 = s.from.toPx()
                val b0 = maxOf(a0, size.height - s.toBottom.toPx())
                // Il pezzo colorato si accorcia verso il suo centro, come il testo accanto.
                val c = (a0 + b0) / 2
                val a = c + (a0 - c) * (1f - (1f - k) / 4f)
                val b = c + (b0 - c) * (1f - (1f - k) / 4f)
                drawLine(s.color, Offset(x, a), Offset(x, b), TRIP_STROKE.toPx() * k, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                // Mentre è in corso, il pallino "sei qui" scende lungo il pezzo colorato.
                s.progress?.let { drawCircle(here, 4.5.dp.toPx(), Offset(x, a + (b - a) * it)) }
            }
        },
    )
}

/**
 * Il confine fra passato e adesso nelle pagine con il passato sopra: "Oggi" ben visibile e una riga che
 * arriva fino alla linea, con il pallino grande. Lì la lista fa un po' di resistenza (vedi [PastBarrier]).
 */
@Composable
fun TimelineNowMarker(
    modifier: Modifier = Modifier,
    /** Un valore a destra prima della linea, come accanto al mese. */
    total: String? = null,
    onClick: (() -> Unit)? = null,
    /** Se la linea del tempo continua sopra OGGI (c'è il passato). */
    top: Boolean = true,
    /** La parola del confine: "OGGI" in Agenda, "ADESSO" negli Appunti. */
    label: String = "OGGI",
    /** Senza la linea grigia verticale: per le pagine con righe senza linea del tempo (Appunti). */
    rail: Boolean = true,
) {
    val primary = MaterialTheme.colorScheme.primary
    val railColor = MaterialTheme.colorScheme.outlineVariant
    // Arrivando su OGGI, oltre alla vibrazione, "OGGI" pulsa e una freccetta in su dice che il passato sta sopra.
    val pulse = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    val tick = NowPulse.ticks.intValue
    androidx.compose.runtime.LaunchedEffect(tick) {
        if (tick == 0) return@LaunchedEffect
        pulse.animateTo(1f, androidx.compose.animation.core.tween(Motion.EXIT_MS, easing = Motion.Decelerate))
        pulse.animateTo(0f, androidx.compose.animation.core.tween(Motion.ENTER_MS * 2, easing = Motion.Standard))
    }
    Row(
        (if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).then(modifier).fillMaxWidth().height(32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Il pallino grande sulla linea a sinistra (1.465).
        Box(
            Modifier.width(GUTTER).fillMaxHeight().drawBehind {
                val x = size.width / 2
                val mid = size.height / 2
                // La linea grigia continua sopra e sotto OGGI: niente buchi intorno al pallino.
                if (rail && top) drawLine(railColor, Offset(x, 0f), Offset(x, mid), 2.dp.toPx())
                if (rail) drawLine(railColor, Offset(x, mid), Offset(x, size.height), 2.dp.toPx())
                // Grande quanto il pallino dei giorni ([DAY_DOT], Antonio 2026-11-11).
                drawCircle(primary, DAY_DOT.toPx() / 2 * (1f + 0.4f * pulse.value), Offset(size.width / 2, size.height / 2))
            },
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = primary,
            modifier = Modifier.graphicsLayer {
                val k = 1f + 0.15f * pulse.value
                scaleX = k
                scaleY = k
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
            },
        )
        Icon(
            Icons.Outlined.KeyboardArrowUp,
            contentDescription = null,
            tint = primary,
            modifier = Modifier.padding(start = 4.dp).size(14.dp).graphicsLayer {
                alpha = pulse.value
                translationY = (1f - pulse.value) * 4.dp.toPx()
            },
        )
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier.weight(1f).height(2.dp).drawBehind {
                drawLine(primary, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2.dp.toPx())
            },
        )
        total?.let {
            Spacer(Modifier.width(10.dp))
            Text(it, style = MaterialTheme.typography.labelLarge, color = primary, maxLines = 1)
        }
    }
}

/**
 * Il cambio di mese, come "OGGI" ma più tenue: il nome del mese, una riga fino alla linea e un pallino.
 * Scorrendoci sopra vibra appena (Antonio), così si sente quando si passa da un mese all'altro.
 */
@Composable
fun TimelineMonthMarker(
    label: String,
    start: Dp = 16.dp,
    top: Boolean = true,
    tick: Boolean = true,
    /** Un valore a destra prima della linea. */
    total: String? = null,
    onClick: (() -> Unit)? = null,
    /** Il giorno della prima riga sotto il segno, a destra prima del pallino (Antonio). */
    day: String? = null,
    dayColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    val line = MaterialTheme.colorScheme.outlineVariant
    val month = MaterialTheme.colorScheme.outline
    val ink = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().height(30.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = start, end = start).then(if (tick) Modifier.monthTick() else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(GUTTER).fillMaxHeight().drawBehind {
                val x = size.width / 2
                val mid = size.height / 2
                if (top) drawLine(line, Offset(x, 0f), Offset(x, mid), 2.dp.toPx())
                drawLine(line, Offset(x, mid), Offset(x, size.height), 2.dp.toPx())
                // Il mese è un pallino pieno più grande del cerchio dei giorni (Antonio, 2026-11-11).
                drawCircle(ink, MONTH_DOT.toPx() / 2, Offset(x, mid))
            },
        )
        Spacer(Modifier.width(6.dp))
        // Il mese pesa più dei giorni: scritta in grassetto e linea più spessa (Antonio).
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.weight(1f).height(4.dp).drawBehind {
                drawLine(month, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), MONTH_RULE.toPx())
            },
        )
        total?.let {
            Spacer(Modifier.width(10.dp))
            Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Spacer(Modifier.width(4.dp))
        }
        day?.let {
            Spacer(Modifier.width(if (total != null) 6.dp else 10.dp))
            if (total != null) Text("·", style = MaterialTheme.typography.labelLarge, color = color)
            if (total != null) Spacer(Modifier.width(6.dp))
            Text(it, style = MaterialTheme.typography.labelLarge, color = dayColor, maxLines = 1)
        }
    }
}

/** Quando un segno del mese attraversa la riga immaginaria a [MonthCross.LINE] dello schermo. Logica pura. */
object MonthCross {
    /** Dove sta la riga: un terzo dall'alto, sotto la barra del titolo, dove l'occhio legge. */
    const val LINE = 0.3f

    /** [previous] null = appena comparso: niente vibrazione all'apertura. */
    fun crossed(previous: Float?, now: Float, line: Float): Boolean =
        previous != null && (previous < line) != (now < line)
}

/** Una vibrazione leggera quando questo segno passa la riga di [MonthCross], in su o in giù. */
@Composable
private fun Modifier.monthTick(): Modifier {
    val haptic = rememberHaptic()
    val last = androidx.compose.runtime.remember { floatArrayOf(Float.NaN) }
    return onGloballyPositioned { c ->
        val y = c.positionInWindow().y + c.size.height / 2f
        val line = c.findRootCoordinates().size.height * MonthCross.LINE
        if (MonthCross.crossed(last[0].takeIf { !it.isNaN() }, y, line)) haptic(Haptic.TICK)
        last[0] = y
    }
}

/**
 * La piccola resistenza fra adesso e passato (Antonio): scorrendo verso il passato la lista si ferma sul
 * confine "Oggi" con una vibrazione leggera; se il dito insiste per [threshold] px si passa, con un'altra
 * vibrazione. Un lancio (fling) si ferma sul confine. Logica pura, per i test.
 */
object PastBarrier {
    /** [consumed] = quanto scorrimento trattiene la barriera; [bump]/[through] = quando vibrare. */
    data class Step(val consumed: Float, val pull: Float, val unlocked: Boolean, val bump: Boolean = false, val through: Boolean = false)

    /**
     * [boundary]: dove sta il confine rispetto al bordo alto della lista (px; 0 = proprio in cima, negativo = già
     * passato sopra, positivo = si sta guardando il passato). [delta] > 0 = si scorre verso il passato.
     */
    fun step(boundary: Float?, delta: Float, pull: Float, unlocked: Boolean, threshold: Float, fling: Boolean): Step {
        if (boundary == null) return Step(0f, pull, unlocked)
        // Già nel passato: niente resistenza finché non si torna ad adesso.
        if (boundary > 1f) return Step(0f, 0f, true)
        // Tornati ben dentro adesso: la resistenza si riarma.
        val armed = if (boundary < -threshold) false else unlocked
        if (delta <= 0f || armed) return Step(0f, if (delta <= 0f) 0f else pull, armed)
        val room = -boundary
        if (delta <= room) return Step(0f, pull, false)
        val excess = delta - room
        if (fling) return Step(excess, pull, false)
        val total = pull + excess
        if (total >= threshold) return Step(0f, 0f, true, through = true)
        return Step(excess, total, false, bump = pull == 0f)
    }
}

/**
 * Le righe da accendere un attimo: quella appena spuntata, salvata o spostata. Chi cambia una cosa
 * chiama [mark] con la chiave della sua riga; la riga, dove si trova adesso, si illumina e si spegne.
 */
object RowFlash {
    /** Quanto resta accesa prima di spegnersi, e quanto dura lo spegnimento. */
    const val HOLD_MS = 500
    const val FADE_MS = 900

    /** Quanto la riga spuntata resta al suo posto, barrata, prima di andare tra le cose fatte. */
    const val TICK_MS = 650L

    /** Una riga che compare entro questo tempo si accende ancora (per esempio scorrendo fino a lei). */
    private const val FRESH_MS = 3_000L

    val marks = androidx.compose.runtime.mutableStateMapOf<String, Long>()

    // Fuori dalla composizione: se la riga sparisce dallo schermo intanto, la spunta arriva comunque.
    private val scope by lazy { kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main.immediate) }

    fun mark(key: String, now: Long = android.os.SystemClock.uptimeMillis()) {
        marks[key] = now
    }

    fun fresh(key: String, now: Long = android.os.SystemClock.uptimeMillis()): Boolean = isFresh(marks[key], now)

    /** Logica pura: una riga segnata da poco. */
    fun isFresh(markedAt: Long?, now: Long): Boolean = markedAt != null && now - markedAt in 0..FRESH_MS

    /** La riga segnata più di recente, se è ancora fresca: dove deve atterrare il pallino del +. */
    fun freshest(now: Long = android.os.SystemClock.uptimeMillis()): String? =
        marks.entries.filter { isFresh(it.value, now) }.maxByOrNull { it.value }?.key

    /** La chiave con cui una riga si offre come arrivo del pallino ([com.platinum20.dashboard.capture.CaptureTargets]). */
    fun target(key: String) = "row:$key"

    /**
     * Le righe nuove fra un elenco e il successivo. Al primo elenco niente (la pagina si sta aprendo), e
     * nemmeno quando ne arrivano tante insieme (si è caricato un altro pezzo di calendario): solo le poche
     * cose appena aggiunte.
     */
    fun newKeys(previous: Set<String>?, now: List<String>, armed: Boolean = true): List<String> {
        // Solo subito dopo un salvataggio col +: eventi del telefono, movimenti della banca e righe che
        // entrano nella card perché un'altra è stata spuntata arrivano da soli e non devono accendersi.
        if (previous == null || !armed) return emptyList()
        val added = now.filter { it !in previous }
        return if (added.size > MAX_NEW) emptyList() else added
    }

    private const val MAX_NEW = 3

    /** Quando è stato salvato qualcosa col + l'ultima volta (vedi [arm]). */
    @Volatile private var armedAt = Long.MIN_VALUE / 2

    /** Per quanto dopo un salvataggio una riga nuova si accende. */
    private const val ARMED_MS = 4_000L

    /** Un salvataggio appena fatto: la prossima riga nuova del calendario è la sua. */
    fun arm(now: Long = android.os.SystemClock.uptimeMillis()) {
        armedAt = now
    }

    fun armed(now: Long = android.os.SystemClock.uptimeMillis()): Boolean = isArmed(armedAt, now)

    /** Logica pura: c'è stato un salvataggio da poco. */
    fun isArmed(at: Long, now: Long): Boolean = now - at in 0..ARMED_MS

    /** Esegue [action] dopo [TICK_MS] e poi accende la riga nel suo nuovo posto. */
    fun later(key: String, action: () -> Unit) {
        scope.launch {
            kotlinx.coroutines.delay(TICK_MS)
            action()
            mark(key)
        }
    }
}

/** Le righe che hanno una scheda con il titolo condiviso (vedi [SharedKeys.item]). */
internal fun String.isSharedRow(): Boolean =
    startsWith("task-") || startsWith("date-") || startsWith("parcel-")

/** Accende le righe che compaiono in [keys] dopo la prima volta (vedi [RowFlash.newKeys]). */
@Composable
fun FlashNewRows(keys: List<String>, vararg resetOn: Any?) {
    val previous = androidx.compose.runtime.remember(*resetOn) { arrayOfNulls<Set<String>>(1) }
    androidx.compose.runtime.LaunchedEffect(keys) {
        RowFlash.newKeys(previous[0], keys, armed = RowFlash.armed()).forEach { RowFlash.mark(it) }
        previous[0] = keys.toSet()
    }
}

/**
 * Il lancio verso il passato che arriverebbe oltre OGGI: invece di fermarsi di colpo contro il confine,
 * la lista frena fino a posarsi su OGGI. Restituisce quanti px scorrere (verso il passato) o null se il
 * lancio non arriva al confine, è già sbloccato o va verso il futuro. Logica pura, per i test.
 */
internal fun softStopAtNow(boundary: Float?, velocity: Float, naturalDistance: Float, unlocked: Boolean): Float? {
    if (boundary == null || unlocked || velocity <= 0f) return null
    val room = -boundary
    if (room <= 1f || naturalDistance <= room) return null
    return room
}

/** Quanto dura la frenata su OGGI: come una decelerazione costante dalla velocità del lancio. */
internal fun softStopMs(distance: Float, velocity: Float): Int =
    if (velocity <= 0f) 400 else (2f * distance / velocity * 1000f).toInt().coerceIn(180, 600)

/** Ogni volta che una lista arriva su OGGI: i [TimelineNowMarker] a schermo pulsano. */
object NowPulse {
    val ticks = androidx.compose.runtime.mutableIntStateOf(0)
    fun fire() { ticks.intValue++ }
}

/** La [PastBarrier] collegata a una lista: [itemIndex] è l'item con la linea, [offset] dove sta "Oggi" dentro l'item. */
@Composable
fun rememberPastBarrier(listState: androidx.compose.foundation.lazy.LazyListState, itemIndex: Int, offset: Int?): androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
    val haptic = rememberHaptic()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val threshold = with(density) { 120.dp.toPx() }
    val decay = androidx.compose.animation.rememberSplineBasedDecay<Float>()
    val index by androidx.compose.runtime.rememberUpdatedState(itemIndex)
    val at by androidx.compose.runtime.rememberUpdatedState(offset)
    return androidx.compose.runtime.remember(listState, haptic, threshold, decay) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            var pull = 0f
            var unlocked = false
            var flingStopped = false
            fun boundary(): Float? {
                val o = at ?: return null
                val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                return when {
                    item != null -> (item.offset + o).toFloat()
                    listState.firstVisibleItemIndex > index -> -1e9f
                    else -> 1e9f
                }
            }
            override fun onPreScroll(available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
                val s = PastBarrier.step(
                    boundary(), available.y, pull, unlocked, threshold,
                    fling = source != androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput,
                )
                pull = s.pull
                unlocked = s.unlocked
                if (s.bump) { haptic(Haptic.TICK); NowPulse.fire() }
                // Un lancio che si ferma su OGGI: niente vibrazione, ma OGGI pulsa una volta.
                if (s.consumed > 0f && source != androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput && !flingStopped) {
                    flingStopped = true
                    NowPulse.fire()
                }
                if (s.through) haptic(Haptic.THRESHOLD)
                return Offset(0f, s.consumed)
            }
            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                pull = 0f
                flingStopped = false
                val v = available.y
                val stop = softStopAtNow(boundary(), v, decay.calculateTargetValue(0f, v), unlocked)
                    ?: return androidx.compose.ui.unit.Velocity.Zero
                // Frena fino a OGGI invece di sbatterci contro: il lancio lo prendiamo tutto noi.
                listState.animateScrollBy(-stop, androidx.compose.animation.core.tween(softStopMs(stop, v), easing = Motion.Decelerate))
                NowPulse.fire()
                return available
            }
        }
    }
}

/** La colonna di sinistra delle righe dell'Agenda: l'ora o la spunta, larga come negli Appunti (giro 3, 4 A). */
val AGENDA_LEAD = 44.dp
