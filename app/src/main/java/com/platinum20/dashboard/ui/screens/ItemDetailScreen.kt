package com.platinum20.dashboard.ui.screens

import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.capture.CaptureMode
import com.platinum20.dashboard.capture.CaptureNotice
import com.platinum20.dashboard.notes.HabitReminder
import com.platinum20.dashboard.notes.NotesData
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.notes.WhenText
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Le cose delle Note che si aprono a schermo intero, con la stessa pagina degli eventi del calendario.
 * Promemoria e date da ricordare sono la stessa cosa dalla 1.361 ([TASK], anche tutto il giorno).
 */
enum class ItemKind { TASK, PARCEL, HABIT }

/** Che cosa dice una riga della scheda: decide l'icona. */
enum class LineKind { WHEN, ALL_DAY, REPEAT, ALERT, PLACE, NOTES, STATUS, CODE }

data class DetailLine(val kind: LineKind, val text: String)

/** La scheda di una cosa: titolo e righe, come quella di un evento. */
data class ItemDetail(val title: String, val lines: List<DetailLine>)


private fun daysText(days: Long): String = when (days) {
    0L -> "Oggi"
    1L -> "Domani"
    -1L -> "Ieri"
    in 2..Long.MAX_VALUE -> "Tra $days giorni"
    else -> "${-days} giorni fa"
}

/**
 * Le righe di un promemoria o di una data, nello stesso ordine della scheda di un evento (Antonio: "che abbiano
 * le stesse cose"): quando, tutto il giorno, si ripete, avviso, luogo, note, e quanto manca. Pura, per i test.
 */
internal fun taskLines(t: TaskItem, now: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()): List<DetailLine> {
    val today = now.toLocalDate()
    val day = t.nextDay(today, zone)
    val time = t.dueAt?.takeIf { !t.allDay }?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalTime().format(hourFormat) }
    val status = when {
        t.done -> "Fatto"
        day == null -> "Da fare"
        else -> daysText(ChronoUnit.DAYS.between(today, day)) + (t.yearsAtNext(today, zone)?.let { " · compie $it anni" } ?: "")
    }
    return listOfNotNull(
        DetailLine(LineKind.WHEN, day?.let { com.platinum20.dashboard.today.DayWords.cap(com.platinum20.dashboard.today.DayWords.day(it, today)) + (time?.let { h -> ", $h" } ?: "") } ?: "Senza data"),
        // Con una data si vede sempre tutto: sono le righe che si toccano per cambiarlo.
        day?.let { DetailLine(LineKind.ALL_DAY, if (t.allDay) "Tutto il giorno" else "A un'ora precisa") },
        day?.let { DetailLine(LineKind.REPEAT, WhenText.repeat(t.repeat)) },
        day?.let { DetailLine(LineKind.ALERT, WhenText.alert(t)) },
        DetailLine(LineKind.PLACE, t.place),
        DetailLine(LineKind.NOTES, t.notes),
        DetailLine(LineKind.STATUS, status),
    )
}

private val hourFormat = DateTimeFormatter.ofPattern("HH:mm")

/** La riga piccola sopra la data nella pagina di un pacco: «In viaggio · Amazon», «Problema · in ritardo da 2 giorni», «Consegnato». */
internal fun parcelPageStatus(p: com.platinum20.dashboard.notes.Parcel, today: LocalDate): String {
    val carrier = p.carrier.takeIf { it != com.platinum20.dashboard.notes.Carrier.OTHER }?.label
    parcelStatus(p.copy(window = null, pickup = null), past = p.delivered, today = today).takeIf { it.urgent }?.line?.let { return it }
    return (listOf(com.platinum20.dashboard.notes.ParcelWord.of(p, p.delivered, today).label) + listOfNotNull(carrier.takeIf { !p.delivered }, "reso".takeIf { p.returning && !p.delivered })).joinToString(" · ")
}

/** Le righe della scheda per ogni tipo; null se la cosa non c'è più. Pura, per i test. */
fun itemDetail(data: NotesData, kind: ItemKind, id: Long, now: LocalDateTime = LocalDateTime.now()): ItemDetail? {
    val today = now.toLocalDate()
    return when (kind) {
        ItemKind.TASK -> data.tasks.firstOrNull { it.id == id }?.let { t -> ItemDetail(t.text.ifBlank { "(Senza titolo)" }, taskLines(t, now)) }
        ItemKind.PARCEL -> data.parcels.firstOrNull { it.id == id }?.let { p ->
            ItemDetail(
                p.title.ifBlank { "Pacco" },
                listOfNotNull(
                    DetailLine(
                        LineKind.WHEN,
                        when {
                            p.deliveredOn != null -> "Consegnato " + com.platinum20.dashboard.today.DayWords.day(p.deliveredOn, today)
                            // Dove ritirarlo al posto di un secondo «Da ritirare» (giro 2, 4).
                            p.pickup != null -> p.pickup.ifBlank { "Da ritirare" }
                            // Il reso "torna", il pacco "arriva"; con la fascia della notifica (idea 23).
                            p.expected != null -> (if (p.returning) "Torna " else "Arriva ") +
                                com.platinum20.dashboard.today.DayWords.day(p.expected, today) + (p.window?.let { ", $it" } ?: "")
                            else -> "Data di arrivo non nota"
                        },
                    ),
                    DetailLine(LineKind.CODE, p.code.takeIf { it.isNotBlank() }?.let { "$it · ${p.carrier.label}" } ?: "Niente codice · aggiungilo"),
                    // Sopra la data: chi lo porta e com'è messo, senza ripetere fascia, punto di ritiro e codice che
                    // stanno già sotto (in ritardo e fermo in arancio come in Agenda).
                    DetailLine(LineKind.STATUS, parcelPageStatus(p, today)),
                ),
            )
        }
        ItemKind.HABIT -> data.habits.firstOrNull { it.id == id }?.let { h ->
            ItemDetail(
                h.title,
                listOf(
                    DetailLine(LineKind.REPEAT, if (h.weekly) "${h.perWeek} volte a settimana" else "Ogni giorno"),
                    DetailLine(LineKind.WHEN, h.remindAt?.let { "Avviso alle " + it.format(DateTimeFormatter.ofPattern("HH:mm")) } ?: "Niente avviso"),
                    DetailLine(LineKind.STATUS, h.statusLine(now).text + HabitReminder.suffix(h)),
                ),
            )
        }
    }
}

private fun LineKind.icon(): ImageVector = when (this) {
    LineKind.WHEN -> Icons.Outlined.Schedule
    LineKind.ALL_DAY -> Icons.Outlined.WbSunny
    LineKind.REPEAT -> Icons.Outlined.Repeat
    LineKind.ALERT -> Icons.Outlined.Notifications
    LineKind.PLACE -> Icons.Outlined.Place
    LineKind.NOTES -> Icons.AutoMirrored.Outlined.Notes
    LineKind.STATUS -> Icons.Outlined.Info
    LineKind.CODE -> Icons.Outlined.QrCode2
}

/** Il colore del pallino accanto al titolo, come quello del calendario per gli eventi. */
@Composable
private fun ItemKind.dot(): Color = when (this) {
    ItemKind.TASK, ItemKind.HABIT -> MaterialTheme.colorScheme.primary
    ItemKind.PARCEL -> MaterialTheme.colorScheme.secondary
}

/** La riga piccola in alto nella scheda: che cosa è. */
private fun ItemKind.metaLabel(task: TaskItem? = null): String = when (this) {
    // Una data che non si spunta è un evento (promemoria ed eventi sono una cosa sola, 1.739): mai «Da fare».
    ItemKind.TASK -> if (task != null && !task.tickable) "Evento" else "Da fare"
    ItemKind.PARCEL -> "Pacco"
    ItemKind.HABIT -> "Abitudine"
}

private fun undo(message: String, restore: () -> Unit) {
    CaptureFeedback.show(CaptureNotice(CaptureMode.NOTE, message, undo = restore, icon = Icons.Outlined.Delete, fly = false))
}

/**
 * La pagina a schermo intero di promemoria, date, pacchi e abitudini: la stessa dell'evento
 * (titolo col pallino, una scheda di righe; in basso l'azione principale e "Altro" con Elimina). Si modifica qui dentro: il titolo si scrive, le righe si toccano.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailScreen(kind: ItemKind, id: Long, onBack: () -> Unit) {
    val data by NotesStore.data.collectAsState()
    val haptic = rememberHaptic()
    val inApp = LocalInAppNav.current
    var picker by remember { mutableStateOf<Picker?>(null) }
    val detail = itemDetail(data, kind, id)
    // Il colore scelto dal pallino (Antonio 2026-12-07: "qualunque cosa in agenda"), se no quello del tipo.
    val context = androidx.compose.ui.platform.LocalContext.current
    val itemColors by com.platinum20.dashboard.notes.ItemColors.colors.collectAsState()
    val dotColor = itemColors[kind.colorKey(id)]?.let { Color(it) } ?: kind.dot()
    // Eliminata dal dialogo o da qui: si torna indietro e l'"Annulla" resta in fondo.
    fun gone(message: String, restore: () -> Unit) {
        haptic(Haptic.CONFIRM)
        undo(message, restore)
        onBack()
    }
    val delete: (() -> Unit)? = if (detail == null) null else when (kind) {
        ItemKind.TASK -> data.tasks.firstOrNull { it.id == id }?.let { t -> { NotesStore.deleteTask(id); gone("Eliminata") { NotesStore.restoreTask(t) } } }
        ItemKind.PARCEL -> data.parcels.firstOrNull { it.id == id }?.let { p -> { NotesStore.deleteParcel(id); gone("Pacco eliminato") { NotesStore.restoreParcel(p) } } }
        ItemKind.HABIT -> data.habits.firstOrNull { it.id == id }?.let { h -> { NotesStore.deleteHabit(id); gone("Abitudine eliminata") { NotesStore.restoreHabit(h) } } }
    }
    // L'azione di tutti i giorni in basso a sinistra, come la lista nell'editor delle note (Antonio).
    val action: Triple<ImageVector, String, () -> Unit>? = when (kind) {
        ItemKind.TASK -> data.tasks.firstOrNull { it.id == id }?.takeIf { it.tickable }?.let { t ->
            Triple(if (t.done) Icons.Outlined.CheckBoxOutlineBlank else Icons.Outlined.CheckBox, if (t.done) "Da rifare" else "Segna come fatto") {
                haptic(if (t.done) Haptic.TICK else Haptic.CONFIRM)
                NotesStore.toggleTask(id)
            }
        }
        ItemKind.HABIT -> data.habits.firstOrNull { it.id == id }?.let { h ->
            val done = h.isDone(LocalDate.now())
            Triple(if (done) Icons.Outlined.CheckBoxOutlineBlank else Icons.Outlined.CheckBox, if (done) "Non fatta oggi" else "Fatta oggi") {
                haptic(if (done) Haptic.TICK else Haptic.CONFIRM)
                NotesStore.toggleHabit(id)
            }
        }
        ItemKind.PARCEL -> data.parcels.firstOrNull { it.id == id }?.let { p ->
            Triple(if (p.delivered) Icons.Outlined.CheckBoxOutlineBlank else Icons.Outlined.CheckBox, if (p.delivered) "Non ancora arrivato" else "È arrivato") {
                haptic(if (p.delivered) Haptic.TICK else Haptic.CONFIRM)
                NotesStore.toggleDelivered(id)
            }
        }
        else -> null
    }
    val tracking = if (kind == ItemKind.PARCEL) data.parcels.firstOrNull { it.id == id }?.takeIf { !it.delivered }?.let { p ->
        p.trackingUrl()?.let { url -> { inApp?.openWeb?.invoke(url, p.carrier.label); Unit } }
    } else null
    val task = if (kind == ItemKind.TASK) data.tasks.firstOrNull { it.id == id } else null
    val share = when (kind) {
        ItemKind.TASK -> task?.let { taskShare(context, it) }
        ItemKind.PARCEL -> data.parcels.firstOrNull { it.id == id }?.let { parcelShare(context, it) }
        ItemKind.HABIT -> null
    }
    DetailPage(
        onBack = onBack,
        onEdit = null,
        onDelete = delete,
        meta = if (detail == null) null else kind.metaLabel(task),
        primary = action?.let { (icon, text, onClick) -> DetailAction(icon, text, onClick) },
        // La pagina del corriere si apre dentro Canvas, non nel browser.
        // Le azioni che prima stavano tenendo premuta la riga (Antonio, 2026-11-11): qui, con un tocco.
        // "Altro" = il fumetto del tieni premuto, senza Apri (ci sei già).
        head = detail?.let { BubbleHead(kind.metaLabel(task), it.title, dotColor.toArgb()) },
        more = listOfNotNull(
            tracking?.let { open -> act(BubbleGroup.VAI, Icons.Outlined.LocalShipping, "Traccia la spedizione", "dove si trova adesso, in Canvas", onClick = open) },
            task?.let { snoozeAction(it) },
            share,
        ),
    ) {
        if (detail == null) {
            DetailMissing(Icons.Outlined.EventBusy, "Questa cosa non c'è più")
            return@DetailPage
        }
        // Si modifica tutto qui, senza dialogo (Antonio): il titolo si scrive, le righe si toccano.
        EditableDetailTitle(
            "$kind-$id", detail.title, dotColor, sharedKey = SharedKeys.item(kind, id),
            onDot = {
                haptic(Haptic.TICK)
                showItemColorBubble(context, kind.colorKey(id), kind.metaLabel(task), detail.title, dotColor.toArgb())
            },
        ) { title -> rename(kind, id, data, title) }
        // Il quando nel blocco colorato (1.528, Antonio scelta B): quanto manca sopra, la data grande; toccandolo si cambia.
        val whenLine = detail.lines.firstOrNull { it.kind == LineKind.WHEN }?.takeIf { it.text != "Senza data" }
        val statusLine = detail.lines.firstOrNull { it.kind == LineKind.STATUS }
        if (whenLine != null) {
            val edit = lineEdit(kind, id, data, LineKind.WHEN) as? LineEdit.Tap
            WhenHeroCard(
                WhenText3(statusLine?.text.orEmpty(), whenLine.text, ""),
                onClick = edit?.let { e -> { picker = e.picker ?: run { e.onClick(); null } } },
                // Tieni premuto: le scelte del quando nel fumetto, come ogni riga (regola della pressione lunga).
                onLongClick = edit?.onClear?.let { clear -> { ActionBubble.show(BubbleHead("Data", whenLine.text), Slot.remove(onClick = clear)) } },
            )
        }
        // Le note di una cosa da fare stanno negli Appunti in fondo, come su eventi e abitudini (2026-11-24, proposta 6).
        val rest = (if (whenLine != null) detail.lines.filter { it.kind != LineKind.WHEN && it.kind != LineKind.STATUS } else detail.lines)
            .filter { it.kind != LineKind.NOTES }
        if (rest.isNotEmpty()) CanvasCard(Modifier.fillMaxWidth()) {
            rest.forEachIndexed { i, line ->
                if (i > 0) RowDivider()
                when (val edit = lineEdit(kind, id, data, line.kind)) {
                    // Il punto di ritiro del pacco porta in Maps (idea R2-5).
                    null -> if (line.kind == LineKind.PLACE) {
                        val place = line.text.removePrefix("Da ritirare · ")
                        DetailLinkRow(line.kind.icon(), line.text) { openDirections(context, place) }
                    } else DetailRow(line.kind.icon(), line.text)
                    is LineEdit.Tap -> DetailTapRow(line.kind.icon(), line.text, onClick = { picker = edit.picker ?: run { edit.onClick(); null } }, onClear = edit.onClear)
                    // Le note con punti e voci da spuntare, come le note lunghe (1.555).
                    is LineEdit.Field -> if (line.kind == LineKind.NOTES) DetailRichRow("$kind-$id-${line.kind}", line.kind.icon(), edit.value, edit.placeholder, edit.onCommit)
                    else DetailFieldRow(
                        "$kind-$id-${line.kind}", line.kind.icon(), edit.value, edit.placeholder, edit.number, edit.prose, edit.onCommit,
                        // Il luogo scritto si apre in Maps con la freccia a destra (idea R2-5).
                        trailing = if (line.kind == LineKind.PLACE && DetailMarks.isPlace(edit.value)) {
                            { DirectionsButton { openDirections(context, edit.value) } }
                        } else null,
                    )
                }
            }
        }
        // Ordine di ogni scheda (revisione congrua 34): Quando › Dettagli › Appunti › Citato in.
        // Gli appunti fissi dell'abitudine (idea 24, 2026-11-23): la scheda della palestra sotto mano quando la spunti.
        // Gli ultimi 30 giorni, la stessa card del blocco nelle note (Antonio 2026-12-08: «anche dentro l'abitudine»).
        if (kind == ItemKind.HABIT) data.habits.firstOrNull { it.id == id }?.let { h ->
            val today = rememberToday()
            fun toggle() { haptic(Haptic.TICK); NotesStore.toggleHabit(id, today) }
            HabitDaysCard(
                habit = h, today = today, modifier = Modifier.fillMaxWidth(), head = "Ultimi 30 giorni",
                onToggleToday = { toggle() }, onOpen = null,
                onLongPress = {
                    haptic(Haptic.LONG_PRESS)
                    ActionBubble.show(
                        BubbleHead("Abitudine", h.title),
                        act(BubbleGroup.SEGNA, Icons.Outlined.Check, if (h.isDone(today)) "Togli «Fatta oggi»" else "Fatta oggi", "il quadratino di oggi") { toggle() },
                    )
                },
            )
        }
        if (kind == ItemKind.HABIT) AttachedNotesBlock(com.platinum20.dashboard.notes.AttachedNotes.habit(id), detail.title)
        if (kind == ItemKind.TASK) data.tasks.firstOrNull { it.id == id }?.let { t ->
            AppuntiCard("task-$id-notes", t.notes, "Note", detail.title, onCommit = { NotesStore.setTaskNotes(id, it) })
        }
        // Le note che citano questa cosa con "@" (2026-11-23).
        CitedIn(listOf(com.platinum20.dashboard.notes.NoteFormat.APP_LINK + com.platinum20.dashboard.Routes.noteItem(kind, id)), Modifier.padding(top = 12.dp))
    }

    when (val p = picker) {
        null -> Unit
        is Picker.DateTime -> DateTimePickDialog(
            p.initial,
            onDismiss = { picker = null },
            onAllDay = p.onAllDay?.let { f -> { d: LocalDate -> f(d); picker = null } },
        ) { p.onPick(it); picker = null }
        is Picker.Date -> DatePickDialog(p.initial, onDismiss = { picker = null }) { p.onPick(it); picker = null }
        is Picker.Time -> TimePickDialog(p.initial, onDismiss = { picker = null }) { p.onPick(it); picker = null }
    }
}

/** Le scelte che si aprono toccando una riga: data e ora, solo data, solo ora. */
private sealed interface Picker {
    class DateTime(val initial: Long?, val onAllDay: ((LocalDate) -> Unit)? = null, val onPick: (Long) -> Unit) : Picker
    class Date(val initial: LocalDate, val onPick: (LocalDate) -> Unit) : Picker
    class Time(val initial: java.time.LocalTime, val onPick: (java.time.LocalTime) -> Unit) : Picker
}

/** Come si cambia una riga: toccandola (un picker o il fumetto) o scrivendoci dentro. */
private sealed interface LineEdit {
    class Tap(val picker: Picker? = null, val onClick: () -> Unit = {}, val onClear: (() -> Unit)? = null) : LineEdit
    class Field(val value: String, val placeholder: String, val number: Boolean, val prose: Boolean = false, val onCommit: (String) -> Unit) : LineEdit
}

/** Il nuovo titolo, salvato nel posto giusto per ogni tipo. */
private fun rename(kind: ItemKind, id: Long, data: NotesData, title: String) {
    when (kind) {
        ItemKind.TASK -> NotesStore.editTask(id, title)
        ItemKind.PARCEL -> data.parcels.firstOrNull { it.id == id }?.let { NotesStore.saveParcel(id, title, it.code, it.expected) }
        ItemKind.HABIT -> data.habits.firstOrNull { it.id == id }?.let { NotesStore.saveHabit(id, title, it.perWeek, it.remindAt) }
    }
}

/** Per ogni riga della scheda, come si modifica; null = si legge e basta (lo stato, i giorni che mancano). */
private fun lineEdit(kind: ItemKind, id: Long, data: NotesData, line: LineKind): LineEdit? {
    return when (kind) {
        ItemKind.TASK -> data.tasks.firstOrNull { it.id == id }?.let { t ->
            when (line) {
                // Tutto il giorno si sceglie solo il giorno; con l'ora, giorno e ora.
                LineKind.WHEN -> LineEdit.Tap(
                    if (t.allDay) Picker.Date(t.nextDay() ?: LocalDate.now()) { NotesStore.setTaskDay(id, it) }
                    else Picker.DateTime(t.dueAt, onAllDay = { NotesStore.setTaskDay(id, it); NotesStore.setTaskAllDay(id, true) }) { NotesStore.setTaskDue(id, it) },
                    onClear = t.dueAt?.let { { NotesStore.setTaskRepeat(id, null); NotesStore.setTaskDue(id, null) } },
                )
                LineKind.ALL_DAY -> LineEdit.Tap(onClick = { NotesStore.setTaskAllDay(id, !t.allDay) })
                LineKind.REPEAT -> LineEdit.Tap(onClick = {
                    ActionBubble.show(
                        BubbleHead("Si ripete", t.text),
                        *listOfNotNull(
                            choice(
                                "Ogni",
                                *com.platinum20.dashboard.notes.Repeat.entries.map { r ->
                                    BubbleChip(repeatChip(r), selected = t.repeat == r) { NotesStore.setTaskRepeat(id, r) }
                                }.toTypedArray(),
                            ),
                            // "Non si ripete" è Togli, il tasto rosso, come per la data.
                            t.repeat?.let { Slot.remove { NotesStore.setTaskRepeat(id, null) } },
                        ).toTypedArray(),
                    )
                })
                LineKind.ALERT -> LineEdit.Tap(onClick = {
                    ActionBubble.show(
                        BubbleHead("Avviso", t.text),
                        // Parole corte e chiare (Antonio 2026-11-24: "all'ora" era ambiguo). Tutto il giorno: alle 9 o il giorno prima.
                        *listOfNotNull(
                            choice("Avviso", *alertChoices(t.allDay).map { a ->
                                BubbleChip(alertChip(a, t.allDay), selected = t.alert == a) { NotesStore.setTaskAlert(id, a) }
                            }.toTypedArray()),
                            // Nessun avviso = Togli, come "non si ripete" e il colore (giro 5, 6 A).
                            if (t.alert != com.platinum20.dashboard.notes.Alert.NONE) Slot.remove { NotesStore.setTaskAlert(id, com.platinum20.dashboard.notes.Alert.NONE) } else null,
                        ).toTypedArray(),
                    )
                })
                LineKind.PLACE -> LineEdit.Field(t.place, "Luogo", number = false, prose = true) { NotesStore.setTaskPlace(id, it) }
                LineKind.NOTES -> LineEdit.Field(t.notes, "Note", number = false, prose = true) { NotesStore.setTaskNotes(id, it) }
                else -> null
            }
        }
        ItemKind.PARCEL -> data.parcels.firstOrNull { it.id == id }?.let { p ->
            when (line) {
                LineKind.WHEN -> if (p.delivered) null else LineEdit.Tap(
                    Picker.Date(p.expected ?: LocalDate.now()) { NotesStore.saveParcel(id, p.title, p.code, it) },
                    onClear = p.expected?.let { { NotesStore.saveParcel(id, p.title, p.code, null) } },
                )
                LineKind.CODE -> LineEdit.Field(p.code, "Codice di tracciamento", number = false) { NotesStore.saveParcel(id, p.title, it, p.expected) }
                else -> null
            }
        }
        ItemKind.HABIT -> data.habits.firstOrNull { it.id == id }?.let { h ->
            when (line) {
                LineKind.REPEAT -> LineEdit.Tap(onClick = {
                    ActionBubble.show(
                        BubbleHead("Quante volte", h.title),
                        // Una fila di bolle piccole, 1…7: 7 = ogni giorno (Antonio 2026-11-24).
                        dots(
                            "Giorni a settimana",
                            *(1..6).map { n -> BubbleChip("$n", selected = h.perWeek == n) { NotesStore.saveHabit(id, h.title, n, h.remindAt) } }.toTypedArray(),
                            BubbleChip("7", selected = h.perWeek == 0) { NotesStore.saveHabit(id, h.title, 0, h.remindAt) },
                        ),
                    )
                })
                LineKind.WHEN -> LineEdit.Tap(
                    Picker.Time(h.remindAt ?: java.time.LocalTime.of(21, 0)) { NotesStore.saveHabit(id, h.title, h.perWeek, it) },
                    onClear = h.remindAt?.let { { NotesStore.saveHabit(id, h.title, h.perWeek, null) } },
                )
                else -> null
            }
        }
    }
}

/** Apre da qualunque lista la pagina di una cosa delle Note (nei test e nelle anteprime non fa nulla). */
@Composable
fun rememberOpenItem(): (ItemKind, Long) -> Unit {
    val inApp = LocalInAppNav.current
    return remember(inApp) { { kind, id -> inApp?.openRoute?.invoke(Routes.noteItem(kind, id)) } }
}

/** Pura: i chip di "Si ripete" sotto il titolo "Ogni": Giorno, Settimana, Mese, Anno. */
internal fun repeatChip(r: com.platinum20.dashboard.notes.Repeat): String =
    r.label.removePrefix("ogni ").replaceFirstChar { it.uppercase() }

/** Pura: gli avvisi che si possono scegliere; per tutto il giorno solo alle 9 o il giorno prima. */
internal fun alertChoices(allDay: Boolean): List<com.platinum20.dashboard.notes.Alert> =
    com.platinum20.dashboard.notes.Alert.entries.filter { it != com.platinum20.dashboard.notes.Alert.NONE && (!allDay || it.minutesBefore == 0L) }

/** Pura: il nome corto di un avviso nel fumetto ("All'inizio", "Il giorno prima"…). */
internal fun alertChip(a: com.platinum20.dashboard.notes.Alert, allDay: Boolean): String =
    if (allDay && a == com.platinum20.dashboard.notes.Alert.ON_TIME) "Alle 9" else a.label
