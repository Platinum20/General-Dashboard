package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.CheckBox as OutlinedCheckBoxIcon
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.capture.CaptureMode
import com.platinum20.dashboard.capture.CaptureNotice
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.notes.Habit
import com.platinum20.dashboard.notes.NotesData
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.today.BriefAction
import com.platinum20.dashboard.today.BriefLine
import java.time.LocalDate

/** Quello che si può annullare dopo un'azione rapida di "Adesso". */
data class BriefUndo(val message: String, val undo: () -> Unit)

object BriefActions {
    /**
     * Esegue l'azione di una riga di "Adesso" e restituisce come annullarla.
     * null se la cosa non c'è più (già chiusa altrove) o se l'azione apre un elenco ([BriefAction.HABITS]).
     */
    fun perform(line: BriefLine, data: NotesData, today: LocalDate = LocalDate.now()): BriefUndo? {
        val id = line.targetIds.firstOrNull() ?: return null
        return when (line.action) {
            BriefAction.TASK_DONE -> {
                val task = data.tasks.firstOrNull { it.id == id } ?: return null
                NotesStore.setTaskDone(id)
                BriefUndo(if (task.repeat != null) "Spostato alla prossima volta: ${task.text}" else "Fatto: ${task.text}") {
                    NotesStore.restoreTask(task)
                }
            }
            BriefAction.PARCEL_ARRIVED -> {
                val parcel = data.parcels.firstOrNull { it.id == id && !it.delivered } ?: return null
                NotesStore.toggleDelivered(id)
                BriefUndo("Consegnato: ${parcel.title}") { NotesStore.toggleDelivered(id) }
            }
            BriefAction.HABIT_DONE -> {
                val habit = data.habits.firstOrNull { it.id == id && !it.isDone(today) } ?: return null
                NotesStore.toggleHabit(id, today)
                BriefUndo("Fatto: ${habit.title}") { NotesStore.toggleHabit(id, today) }
            }
            BriefAction.HABITS, null -> null
        }
    }

    fun label(action: BriefAction): String = when (action) {
        BriefAction.TASK_DONE -> "Segna fatto"
        BriefAction.PARCEL_ARRIVED -> "Consegnato"
        BriefAction.HABIT_DONE -> "Abitudine fatta"
        BriefAction.HABITS -> "Spunta le abitudini"
    }
}

/** Il bottoncino tondo a destra di una riga di "Adesso". */
@Composable
fun BriefActionButton(action: BriefAction, onClick: () -> Unit) {
    val content = LocalContentColor.current
    Box(
        modifier = Modifier
            .size(30.dp)
            .bouncyPress(0.9f)
            .clip(CircleShape)
            .background(content.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (action == BriefAction.HABITS) Icons.Outlined.Checklist else Icons.Outlined.Done,
            contentDescription = BriefActions.label(action),
            tint = content,
            modifier = Modifier.size(17.dp),
        )
    }
}

/** Le abitudini che mancano oggi, da spuntare senza aprire Note. */
@Composable
fun HabitsTodayDialog(habits: List<Habit>, today: LocalDate, onToggle: (Habit) -> Unit, onDismiss: () -> Unit) {
    CanvasDialog(
        onDismissRequest = onDismiss,
        title = { Text("Abitudini di oggi") },
        text = {
            Column {
                habits.forEach { habit ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onToggle(habit) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { CanvasCheck(habit.isDone(today)) }
                        Text(habit.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = { DismissButton(onClick = onDismiss) { Text("Fatto") } },
    )
}

/**
 * Le abitudini di oggi nel fumetto in basso (1.421, punto 19): toccando la riga "Abitudini · 0 su 2" in Home o
 * nel calendario si apre questo, una riga per abitudine; toccandone una si segna (o si toglie) per oggi.
 * Tenendone premuta una salgono le sue azioni (1.535, Antonio non trovava come cancellarle): [habitActions].
 */
internal fun showHabits(habits: List<Habit>, today: java.time.LocalDate, open: (Habit) -> Unit) {
    ActionBubble.show(
        BubbleHead("Abitudini di oggi", "tocca per segnare, tieni premuto per altro"),
        *habits.map { h ->
            val done = h.isDone(today)
            val flame = habitFlame(h, today)
            BubbleAction(
                icon = if (done) Icons.Filled.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                title = h.title,
                // L'ora del promemoria nella riga sotto: a sinistra sempre l'icona (Antonio, 2026-12-07).
                detail = listOfNotNull(
                    h.remindAt?.let { "%02d:%02d".format(it.hour, it.minute) },
                    when {
                        done -> "fatta oggi" + (flame?.let { " · $it di fila" } ?: "")
                        flame != null -> "$flame di fila"
                        else -> "manca oggi"
                    },
                ).joinToString(" · "),
                group = BubbleGroup.SEGNA,
                onClick = { NotesStore.toggleHabit(h.id, today) },
                onLongClick = { showHabit(h, today, open) },
            )
        }.toTypedArray(),
    )
}

/** Il fumetto di un'abitudine: Fatto per oggi, poi Apri · Elimina (con "Annulla" che rimette la serie). */
internal fun showHabit(h: Habit, today: java.time.LocalDate, open: (Habit) -> Unit) {
    val done = h.isDone(today)
    ActionBubble.show(
        BubbleHead("Abitudine", h.title + (habitFlame(h, today)?.let { " · $it di fila" } ?: "")),
        BubbleAction(
            if (done) Icons.Outlined.CheckBoxOutlineBlank else Icons.Outlined.OutlinedCheckBoxIcon,
            if (done) "Togli da oggi" else "Fatto",
            if (done) "non più fatta oggi" else "segnata per oggi, la serie sale",
            group = BubbleGroup.SEGNA,
        ) { NotesStore.toggleHabit(h.id, today) },
        Slot.open { open(h) },
        Slot.delete {
            NotesStore.deleteHabit(h.id)
            CaptureFeedback.show(
                CaptureNotice(CaptureMode.HABIT, "Abitudine eliminata", undo = { NotesStore.restoreHabit(h) }, icon = Icons.Outlined.Delete, fly = false),
            )
        },
    )
}

/**
 * Le abitudini in cima a "Da fare" (1.535, Antonio 2026-11-20): la serie a destra, fiamma disegnata + "5" (giorni di
 * fila, settimane per quelle "N volte a settimana"); null se la serie è a zero. Dal 1.545 niente emoji: la fiamma è
 * [HabitFlameIcon], disegnata nello stile delle icone Canvas (Antonio).
 */
internal fun habitFlame(h: Habit, today: java.time.LocalDate): Int? =
    (if (h.weekly) h.weekStreak(today) else h.streak(today)).takeIf { it > 0 }

/**
 * La riga sotto il nome in "Da fare": fatta = spenta fino a domani; se manca, "Manca oggi" in grigio per tutto il giorno
 * e arancione solo dalle [HABIT_LATE_HOUR], quando la fiamma rischia davvero (Antonio, 2026-11-21).
 * Le settimanali dicono a che punto è la settimana e si accendono solo se senza oggi non si arriva all'obiettivo.
 */
internal fun habitTodoLine(h: Habit, now: java.time.LocalDateTime): com.platinum20.dashboard.notes.HabitLine? {
    val today = now.toLocalDate()
    val week = "${h.weekCount(today)} su ${h.perWeek} questa settimana"
    val late = now.hour >= HABIT_LATE_HOUR
    // A che ora (idea 12) e, se la serie si è rotta, l'ultima volta (idea R3-10): "Manca oggi · alle 21 · ultima volta lunedì".
    val extra = listOfNotNull(habitAt(h), habitLast(h, today)).joinToString("") { " · $it" }
    return when {
        h.isDone(today) -> com.platinum20.dashboard.notes.HabitLine(if (h.weekly) "Fatta oggi · $week" else "Fatta oggi · torna domani", urgent = false)
        h.weekly -> com.platinum20.dashboard.notes.HabitLine(if (h.needsReminder(now)) "Manca oggi · $week" + extra else week, urgent = late && h.needsReminder(now))
        else -> com.platinum20.dashboard.notes.HabitLine("Manca oggi$extra", urgent = late)
    }
}

/** "alle 21", "alle 21:30": l'ora dell'avviso dell'abitudine (idea 12); null senza avviso. */
internal fun habitAt(h: Habit): String? = h.remindAt?.let { t -> "alle " + if (t.minute == 0) "${t.hour}" else "${t.hour}:%02d".format(t.minute) }

/**
 * L'ultima volta che l'hai fatta, se non è ieri (idea R3-10): "ultima volta lunedì" in settimana, "ultima volta il 12 nov"
 * più indietro. Null se ieri (la serie va) o mai.
 */
internal fun habitLast(h: Habit, today: java.time.LocalDate): String? {
    val last = h.done.filter { it.isBefore(today) }.maxOrNull() ?: return null
    if (last == today.minusDays(1)) return null
    val days = java.time.temporal.ChronoUnit.DAYS.between(last, today)
    return "ultima volta " + if (days < 7) last.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ITALIAN)
    else "il " + last.format(java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.ITALIAN)).replace(".", "")
}

/** Da quest'ora "Manca oggi" diventa arancione nella card Da fare. */
internal const val HABIT_LATE_HOUR = 20

/** Il testo della riga delle abitudini, uguale in Home e nel calendario. */
internal fun habitsLine(habits: List<Habit>, today: java.time.LocalDate): String =
    "Abitudini · ${habits.count { it.isDone(today) }} su ${habits.size}"
