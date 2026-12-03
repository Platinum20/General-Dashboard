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
import androidx.compose.material3.Switch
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
    val today = remember { LocalDate.now() }
    CanvasDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quale giorno") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { DayChooser(date, today) { date = it } } },
        confirmButton = { ConfirmButton(onClick = { onConfirm(date) }) { Text(PickerDays.confirmLabel(date, null, today)) } },
        dismissButton = { DismissButton(onClick = onDismiss) { Text("Annulla") } },
    )
}

/** Giorno e ora nello stesso fumetto (Antonio, dicembre 2026): prima erano due finestre, il mese e poi l'orologio. */
@Composable
fun DateTimePickDialog(initial: Long?, onDismiss: () -> Unit, onConfirm: (Long) -> Unit) {
    val zone = ZoneId.systemDefault()
    val start = remember {
        initial?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDateTime() }
            ?: LocalDateTime.now().plusHours(1).withMinute(0)
    }
    val today = remember { LocalDate.now() }
    var date by remember { mutableStateOf(start.toLocalDate()) }
    var time by remember { mutableStateOf(start.toLocalTime().withSecond(0).withNano(0)) }
    CanvasDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quando") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DayChooser(date, today) { date = it }
                Spacer(Modifier.height(8.dp))
                TimeChooser(time) { time = it }
            }
        },
        confirmButton = {
            ConfirmButton(onClick = { onConfirm(date.atTime(time).atZone(zone).toInstant().toEpochMilli()) }) {
                Text(PickerDays.confirmLabel(date, time, today), maxLines = 1)
            }
        },
        dismissButton = { DismissButton(onClick = onDismiss) { Text("Annulla") } },
    )
}

/** Solo l'ora (l'avviso di un'abitudine): le rotelle e gli orari veloci. */
@Composable
fun TimePickDialog(initial: LocalTime, onDismiss: () -> Unit, title: String = "Avviso alle", onConfirm: (LocalTime) -> Unit) {
    var time by remember { mutableStateOf(initial.withSecond(0).withNano(0)) }
    CanvasDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimeChooser(time) { time = it } },
        confirmButton = { ConfirmButton(onClick = { onConfirm(time) }) { Text("Alle " + time.format(timeFormat)) } },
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
