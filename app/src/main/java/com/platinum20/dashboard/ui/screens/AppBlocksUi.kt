package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platinum20.dashboard.notes.AppBlocks
import com.platinum20.dashboard.notes.Habit
import com.platinum20.dashboard.notes.Parcel
import com.platinum20.dashboard.notes.ParcelWord
import java.time.LocalDate

/**
 * LA cornice di ogni blocco dentro la nota (giro 4, proposta 1): Pacco, Abitudine, Quanto manca, Agenda del giorno,
 * Raccolta, Codice. Vetro, angoli delle tessere, titolo piccolo grigio in maiuscolo come le card della Home, con «›»
 * quando un tocco apre la sua pagina. Un tocco apre la cosa, tieni premuto = le scelte.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NoteBlockFrame(
    head: String,
    modifier: Modifier,
    onTap: (() -> Unit)?,
    onLongPress: (() -> Unit)?,
    trailing: String? = null,
    opens: Boolean = onTap != null,
    padded: Boolean = true,
    headEnd: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
            .background(colors.glassCard)
            .border(glassRim(), RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
            .combinedClickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = { onTap?.invoke() }, onLongClick = onLongPress)
            .then(if (padded) Modifier.padding(horizontal = 12.dp, vertical = 10.dp) else Modifier),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (head.isNotEmpty() || trailing != null) Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = if (padded) Modifier else Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp),
        ) {
            NoteBlockHead(head, opens, Modifier.weight(1f))
            if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelSmall, color = colors.primary, maxLines = 1)
            headEnd?.invoke()
        }
        content()
    }
}

/** Il titolo piccolo dei blocchi: maiuscolo, grigio, «›» se apre una pagina (come «DA FARE ›» nelle card della Home). */
@Composable
internal fun NoteBlockHead(head: String, opens: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Text(
        head.uppercase() + if (opens && head.isNotEmpty()) " ›" else "",
        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant,
        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier,
    )
}

/** Una riga da scegliere dentro il blocco appena messo («Quale pacco?»): niente fumetto sopra il fumetto del +. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PickRow(title: String, detail: String?, onPick: () -> Unit, onLongPress: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(onClick = onPick, onLongClick = onLongPress)
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Il pacco nella nota: quattro passi, lo stato in una riga; arrivato, tutti accesi. Senza pacco: la scelta. */
@Composable
internal fun NoteParcelBlock(
    parcel: Parcel?,
    choices: List<Parcel>,
    today: LocalDate,
    modifier: Modifier,
    onPick: (Parcel) -> Unit,
    onOpen: (Parcel) -> Unit,
    onLongPress: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    if (parcel == null) {
        NoteBlockFrame("Quale pacco?", modifier, null, onLongPress) {
            if (choices.isEmpty()) Text("Niente pacchi da seguire · scrivi il codice nella nota e toccalo", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            else choices.forEach { p -> PickRow(p.title.ifBlank { "Pacco" }, parcelLine(p, p.delivered, today), { onPick(p) }, onLongPress) }
        }
        return
    }
    val word = ParcelWord.of(parcel, parcel.delivered, today)
    val status = parcelStatus(parcel, parcel.delivered, today)
    val urgent = status.urgent
    val accent = if (urgent) Urgent.current else colors.primary
    NoteBlockFrame("Pacco · " + parcel.title.ifBlank { "Pacco" }, modifier, { onOpen(parcel) }, onLongPress) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(AppBlocks.PARCEL_STEPS) { i ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                        .background(if (i < AppBlocks.parcelSteps(word)) accent else colors.onSurfaceVariant.copy(alpha = 0.25f)),
                )
            }
        }
        Text(
            status.line ?: word.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (urgent) Urgent.current else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * L'abitudine e i suoi ultimi 30 giorni (proposta 6): un quadratino per giorno (fatto acceso), la serie e «Fatta oggi».
 * La stessa card sta nella pagina dell'abitudine (Antonio: «metti quel blocco anche dentro l'abitudine»).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HabitDaysCard(
    habit: Habit,
    today: LocalDate,
    modifier: Modifier,
    head: String,
    onToggleToday: () -> Unit,
    onOpen: (() -> Unit)?,
    onLongPress: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val days = habit.lastDays(today, AppBlocks.HABIT_DAYS)
    NoteBlockFrame(head, modifier, onOpen, onLongPress) {
        days.chunked(15).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                week.forEach { (day, done) ->
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(3.dp))
                            .background(
                                when {
                                    done -> colors.primary
                                    day == today -> colors.primary.copy(alpha = 0.22f)
                                    else -> colors.onSurfaceVariant.copy(alpha = 0.18f)
                                },
                            ),
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(AppBlocks.habitLine(habit, today), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            val done = habit.isDone(today)
            Text(
                if (done) "Fatta oggi ✓" else "Fatta oggi",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (done) colors.onSurfaceVariant else colors.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .combinedClickable(onClick = onToggleToday, onLongClick = onLongPress)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

/** Nella nota senza abitudine scelta: le abitudini da toccare. */
@Composable
internal fun NoteHabitPick(habits: List<Habit>, today: LocalDate, modifier: Modifier, onPick: (Habit) -> Unit, onLongPress: (() -> Unit)?) {
    NoteBlockFrame("Quale abitudine?", modifier, null, onLongPress) {
        if (habits.isEmpty()) Text("Niente abitudini · creane una dal + in basso", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else habits.forEach { h -> PickRow(h.title, h.statusLine(today.atTime(12, 0)).text, { onPick(h) }, onLongPress) }
    }
}

/** Quanto manca (proposta 9): il numero grande, la parola accanto e il giorno sotto. Gli ultimi giorni in arancio. */
@Composable
internal fun NoteCountBlock(
    count: AppBlocks.Count?,
    detail: String,
    modifier: Modifier,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    NoteBlockFrame("", modifier, onTap, onLongPress) {
        if (count == null) {
            Text("Scegli il giorno", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.primary)
            return@NoteBlockFrame
        }
        val tint = when {
            count.urgent -> Urgent.current
            count.past -> colors.onSurfaceVariant
            else -> colors.primary
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(count.number, fontSize = 40.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold, color = tint)
            Column(Modifier.padding(start = 12.dp)) {
                if (count.word.isNotEmpty()) Text(count.word, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface, maxLines = 1)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}


/**
 * Il pezzo dell'app sulla riga [index] della nota: sceglie quale dei tre disegnare e cosa fanno tocco e pressione lunga.
 * Sta qui e non in RichNote per non allungarlo ancora.
 */
@Composable
internal fun AppBlockOnLine(
    raw: String,
    index: Int,
    data: com.platinum20.dashboard.notes.NotesData,
    readOnly: Boolean,
    modifier: Modifier,
    inApp: InAppNav?,
    /** Cambia la riga del blocco con un'altra. */
    replace: (String) -> Unit,
    /** Arrivato il pacco: spunta la riga sopra, se la riga del blocco è ancora questa. */
    tickAbove: (String) -> Unit,
    pickDay: () -> Unit,
    remove: (String) -> Unit,
) {
    val haptic = rememberHaptic()
    val today = rememberToday()
    val id = AppBlocks.id(raw)
    when (AppBlocks.type(raw)) {
        AppBlocks.Type.PARCEL -> {
            val parcel = data.parcels.firstOrNull { it.id == id }
            // Consegnato da pochi giorni: la spunta subito sopra si mette da sola; dopo resta come la lasci.
            val delivered = parcel?.deliveredOn?.let { !it.isBefore(today.minusDays(AppBlocks.TICK_DAYS)) } == true
            androidx.compose.runtime.LaunchedEffect(delivered, parcel?.id) {
                if (delivered && !readOnly) tickAbove(raw)
            }
            NoteParcelBlock(
                parcel = parcel,
                choices = data.parcels.sortedWith(compareBy<Parcel> { it.delivered }.thenByDescending { it.id }).take(6),
                today = today,
                modifier = modifier,
                onPick = { p -> haptic(Haptic.TICK); replace(AppBlocks.parcelLine(p.id)) },
                onOpen = { p -> haptic(Haptic.TICK); inApp?.openRoute?.invoke(com.platinum20.dashboard.Routes.noteItem(ItemKind.PARCEL, p.id)) },
                onLongPress = if (readOnly) null else ({
                    haptic(Haptic.LONG_PRESS)
                    ActionBubble.show(
                        BubbleHead("Pacco", parcel?.title?.ifBlank { null } ?: "da scegliere"),
                        *listOfNotNull(
                            parcel?.let { p -> Slot.open { inApp?.openRoute?.invoke(com.platinum20.dashboard.Routes.noteItem(ItemKind.PARCEL, p.id)) } },
                            parcel?.let { act(BubbleGroup.CAMBIA, Icons.Outlined.SwapHoriz, "Un altro pacco", "il blocco torna a chiedere quale") { replace(AppBlocks.parcelLine(0)) } },
                            Slot.remove { remove("Pacco tolto dalla nota") },
                        ).toTypedArray(),
                    )
                }),
            )
        }
        AppBlocks.Type.HABIT -> {
            val habit = data.habits.firstOrNull { it.id == id }
            if (habit == null) NoteHabitPick(
                habits = data.habits, today = today, modifier = modifier,
                onPick = { h -> haptic(Haptic.TICK); replace(AppBlocks.habitLine(h.id)) },
                onLongPress = if (readOnly) null else ({ haptic(Haptic.LONG_PRESS); ActionBubble.show(BubbleHead("Abitudine", "da scegliere"), Slot.remove { remove("Abitudine tolta dalla nota") }) }),
            ) else HabitDaysCard(
                habit = habit, today = today, modifier = modifier, head = "Abitudine · " + habit.title,
                onToggleToday = { haptic(Haptic.TICK); com.platinum20.dashboard.notes.NotesStore.toggleHabit(habit.id, today) },
                onOpen = { haptic(Haptic.TICK); inApp?.openRoute?.invoke(com.platinum20.dashboard.Routes.noteItem(ItemKind.HABIT, habit.id)) },
                onLongPress = if (readOnly) null else ({
                    haptic(Haptic.LONG_PRESS)
                    ActionBubble.show(
                        BubbleHead("Abitudine", habit.title),
                        Slot.open { inApp?.openRoute?.invoke(com.platinum20.dashboard.Routes.noteItem(ItemKind.HABIT, habit.id)) },
                        act(BubbleGroup.CAMBIA, Icons.Outlined.SwapHoriz, "Un'altra abitudine", "il blocco torna a chiedere quale") { replace(AppBlocks.habitLine(0)) },
                        Slot.remove { remove("Abitudine tolta dalla nota") },
                    )
                }),
            )
        }
        AppBlocks.Type.COUNT -> {
            val target = AppBlocks.target(raw)
            NoteCountBlock(
                count = target?.let { AppBlocks.count(it, today) },
                detail = target?.let { AppBlocks.countDetail(it, today) }.orEmpty(),
                modifier = modifier,
                onTap = { if (!readOnly) { haptic(Haptic.TICK); pickDay() } },
                onLongPress = if (readOnly) null else ({
                    haptic(Haptic.LONG_PRESS)
                    ActionBubble.show(
                        BubbleHead("Quanto manca", target?.let { AppBlocks.countDetail(it, today) } ?: "senza giorno"),
                        act(BubbleGroup.CAMBIA, Icons.Outlined.Event, "Cambia il giorno", "il conto riparte da lì") { pickDay() },
                        Slot.remove { remove("Conto tolto dalla nota") },
                    )
                }),
            )
        }
        null -> {}
    }
}
