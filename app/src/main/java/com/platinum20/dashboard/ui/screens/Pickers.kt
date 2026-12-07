package com.platinum20.dashboard.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.notes.DateIdea
import com.platinum20.dashboard.notes.Habit
import com.platinum20.dashboard.notes.HabitIdea
import com.platinum20.dashboard.notes.QuickParse
import com.platinum20.dashboard.notes.Repeat
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.work.MorningWorker
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
private val dayFormat = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ITALIAN)
private val longDayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN)

/** "Oggi 18:00", "Domani 9:30", "ven 25 ott 10:00". */
fun dueLabel(dueAt: Long): String {
    val dt = Instant.ofEpochMilli(dueAt).atZone(ZoneId.systemDefault()).toLocalDateTime()
    val today = LocalDate.now()
    val day = when (dt.toLocalDate()) {
        today -> "Oggi"
        today.plusDays(1) -> "Domani"
        today.minusDays(1) -> "Ieri"
        else -> dt.toLocalDate().format(dayFormat)
    }
    return "$day ${dt.format(timeFormat)}"
}

fun longDate(date: LocalDate): String = date.format(longDayFormat).replaceFirstChar { it.uppercase() }

/** Il giorno da solo (scadenza di un documento, arrivo di un pacco, inizio di un evento di tutto il giorno). */
@Composable
fun DatePickDialog(initial: LocalDate, onDismiss: () -> Unit, onConfirm: (LocalDate) -> Unit) {
    var date by remember { mutableStateOf(initial) }
    val today = rememberToday()
    CanvasDialog(
        onDismissRequest = onDismiss,
        // Un fumetto «Quando» solo (revisione congrua 25): in testa quello scelto, sotto il mese, poi Fatto.
        title = { Text("Quando · " + PickerDays.confirmLabel(date, null, today), maxLines = 1) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { DayChooser(date, today) { date = it } } },
        confirmButton = { ConfirmButton(onClick = { onConfirm(date) }) { Text("Fatto") } },
        dismissButton = { DismissButton(onClick = onDismiss) { Text("Annulla") } },
    )
}

/** Giorno e ora nello stesso fumetto (Antonio, dicembre 2026): prima erano due finestre, il mese e poi l'orologio. */
@Composable
fun DateTimePickDialog(
    initial: Long?,
    onDismiss: () -> Unit,
    /** Se c'è, sotto le rotelle il chip «Tutto il giorno» (giro 2, 10): acceso, toglie l'ora e dà solo il giorno. */
    onAllDay: ((LocalDate) -> Unit)? = null,
    onConfirm: (Long) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val start = remember {
        initial?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDateTime() }
            ?: LocalDateTime.now().plusHours(1).withMinute(0)
    }
    val today = rememberToday()
    var date by remember { mutableStateOf(start.toLocalDate()) }
    var time by remember { mutableStateOf(start.toLocalTime().withSecond(0).withNano(0)) }
    var whole by remember { mutableStateOf(false) }
    CanvasDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Quando · " + if (whole) PickerDays.chipLabel(date, today) else PickerDays.confirmLabel(date, time, today), maxLines = 1)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DayChooser(date, today) { date = it }
                if (!whole) {
                    Spacer(Modifier.height(8.dp))
                    TimeChooser(time) { time = it }
                }
                if (onAllDay != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
                        CanvasChip(whole, { whole = !whole }, "Tutto il giorno")
                    }
                }
            }
        },
        confirmButton = {
            ConfirmButton(onClick = {
                if (whole && onAllDay != null) onAllDay(date) else onConfirm(date.atTime(time).atZone(zone).toInstant().toEpochMilli())
            }) { Text("Fatto") }
        },
        dismissButton = { DismissButton(onClick = onDismiss) { Text("Annulla") } },
    )
}

/**
 * Il quando di un evento in un fumetto solo (scelta D, 2026-12-03): Inizio e Fine si scelgono coi chip in basso,
 * il mese sempre aperto e le rotelle seguono quello scelto. Spostando l'inizio la durata resta; Tutto il giorno
 * toglie le rotelle. Prima erano due fumetti separati e un interruttore fuori.
 */
@Composable
fun EventWhenDialog(
    initial: com.platinum20.dashboard.calendar.EventEdits.When,
    onDismiss: () -> Unit,
    /** Un evento che si ripete: in fondo si sceglie se cambia solo questa volta o tutte. */
    series: Boolean = false,
    onConfirm: (com.platinum20.dashboard.calendar.EventEdits.When, Boolean) -> Unit,
) {
    val today = rememberToday()
    var all by remember { mutableStateOf(false) }
    var w by remember { mutableStateOf(initial) }
    var editEnd by remember { mutableStateOf(false) }
    val E = com.platinum20.dashboard.calendar.EventEdits
    val shown = if (editEnd) w.end else w.start
    CanvasDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quando · " + PickerDays.chipLabel(w.start, w.allDay, today), maxLines = 1) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DayChooser(shown.toLocalDate(), today) { d ->
                    w = if (editEnd) E.moveEnd(w, d.atTime(w.end.toLocalTime())) else E.moveStart(w, d.atTime(w.start.toLocalTime()))
                }
                if (!w.allDay) {
                    Spacer(Modifier.height(8.dp))
                    TimeChooser(shown.toLocalTime().withSecond(0).withNano(0)) { t ->
                        w = if (editEnd) E.moveEnd(w, w.end.toLocalDate().atTime(t)) else E.moveStart(w, w.start.toLocalDate().atTime(t))
                    }
                }
                Spacer(Modifier.height(8.dp))
                // I chip in basso, sopra i tasti, come in ogni fumetto: quale estremo cambi, e tutto il giorno.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    CanvasChip(!editEnd, { editEnd = false }, "Inizio " + PickerDays.chipLabel(w.start, w.allDay, today))
                    CanvasChip(editEnd, { editEnd = true }, "Fine " + PickerDays.chipLabel(w.end, w.allDay, today))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
                    CanvasChip(w.allDay, { w = E.allDay(w, !w.allDay) }, "Tutto il giorno")
                }
                if (series) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        CanvasChip(!all, { all = false }, "Solo questa volta")
                        CanvasChip(all, { all = true }, "Tutte le volte")
                    }
                }
            }
        },
        confirmButton = { ConfirmButton(onClick = { onConfirm(w, all) }) { Text("Fatto") } },
        dismissButton = { DismissButton(onClick = onDismiss) { Text("Annulla") } },
    )
}

/** Solo l'ora (l'avviso di un'abitudine): le rotelle e gli orari veloci. */
@Composable
fun TimePickDialog(initial: LocalTime, onDismiss: () -> Unit, title: String = "Avviso alle", onConfirm: (LocalTime) -> Unit) {
    var time by remember { mutableStateOf(initial.withSecond(0).withNano(0)) }
    CanvasDialog(
        onDismissRequest = onDismiss,
        title = { Text("$title ${time.format(timeFormat)}", maxLines = 1) },
        text = { TimeChooser(time) { time = it } },
        confirmButton = { ConfirmButton(onClick = { onConfirm(time) }) { Text("Fatto") } },
        dismissButton = { DismissButton(onClick = onDismiss) { Text("Annulla") } },
    )
}

/**
 * Sotto il campo di un nuovo promemoria: mostra quando suonerà l'avviso
 * mentre si scrive "domani alle 9…", così si vede subito se è stato capito.
 */
@Composable
fun QuickPreview(draft: String, modifier: Modifier = Modifier) {
    val entry = remember(draft) { if (draft.isBlank()) null else QuickParse.parse(draft) }
    val due = entry?.due ?: return
    val ms = due.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Spacer(Modifier.size(6.dp))
        Text(
            dueLabel(ms) + (entry.repeat?.let { " · ${it.label}" } ?: "") + " · \"${entry.text}\"",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
