package com.platinum20.dashboard.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/**
 * I giorni dentro il fumetto: una riga di chip che scorre di lato, da oggi per due mesi, e «Altro…» ferma a destra
 * che apre il mese lì sotto (solo quando serve un giorno lontano). Un tocco sceglie, il fumetto resta aperto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DayChooser(selected: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit) {
    val haptic = rememberHaptic()
    var month by remember { mutableStateOf(!PickerDays.onChips(selected, today)) }
    val days = remember(today) { PickerDays.days(today) }
    val far = !PickerDays.onChips(selected, today)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // I giorni su una riga che scorre di lato (Antonio, 2026-12-01: «le scelte della data come riga che scorre»),
        // «Altro…» fermo a destra per i giorni più lontani.
        val at = days.indexOf(selected).coerceAtLeast(0)
        val row = rememberLazyListState(initialFirstVisibleItemIndex = (at - 1).coerceAtLeast(0))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            LazyRow(state = row, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(days.size) { i ->
                    val d = days[i]
                    val c = BubbleChip(PickerDays.chipLabel(d, today), selected = d == selected) { haptic(Haptic.TICK); month = false; onPick(d) }
                    BubbleChipCell(c, named = true, modifier = Modifier.width(if (c.label.length > 6) 96.dp else 78.dp), icons = false) { c.onClick() }
                }
            }
            val other = BubbleChip(PickerDays.otherLabel(selected, today), selected = far || month) { haptic(Haptic.TICK); month = !month }
            BubbleChipCell(other, named = true, modifier = Modifier.width(if (far) 112.dp else 78.dp), icons = false) { other.onClick() }
        }
        AnimatedVisibility(month) {
            // Il mese di Material, senza la sua testata: dentro il fumetto, non in una finestra sua.
            val state = rememberDatePickerState(initialSelectedDateMillis = selected.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            LaunchedEffect(state) {
                snapshotFlow { state.selectedDateMillis }.collect { ms ->
                    ms?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }?.takeIf { it != selected }?.let(onPick)
                }
            }
            DatePicker(
                state = state,
                title = null,
                headline = null,
                showModeToggle = false,
                colors = DatePickerDefaults.colors(containerColor = Color.Transparent),
            )
        }
    }
}

/** L'ora a rotella (ore e minuti), con sotto gli orari veloci: niente quadrante dell'orologio. */
@Composable
internal fun TimeChooser(time: LocalTime, onChange: (LocalTime) -> Unit) {
    val haptic = rememberHaptic()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Wheel(24, time.hour, label = { "%02d".format(it) }) { onChange(time.withHour(it)) }
            Text(":", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = 8.dp))
            Wheel(60, time.minute, label = { "%02d".format(it) }) { onChange(time.withMinute(it)) }
        }
        val chips = PickerDays.quickTimes.map { t ->
            BubbleChip("%d:%02d".format(t.hour, t.minute), selected = t == time) { haptic(Haptic.TICK); onChange(t) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            chips.forEach { c -> BubbleChipCell(c, named = true, modifier = Modifier.weight(1f), icons = false) { c.onClick() } }
        }
    }
}

private val WHEEL_ROW = 40.dp

/**
 * Una rotella: tre righe visibili, quella in mezzo è la scelta. Si ferma sempre su un numero (snap)
 * e vibra piano a ogni scatto. Se il valore cambia da fuori (un orario veloce) gira da sola fin lì.
 */
@Composable
private fun Wheel(count: Int, value: Int, label: (Int) -> String, onValue: (Int) -> Unit) {
    val haptic = rememberHaptic()
    val state = rememberLazyListState(initialFirstVisibleItemIndex = value)
    val centered by remember {
        derivedStateOf {
            val half = state.layoutInfo.visibleItemsInfo.firstOrNull()?.size?.div(2) ?: 0
            (state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > half) 1 else 0).coerceIn(0, count - 1)
        }
    }
    // Mentre gira da sola verso un valore scelto da fuori, i numeri che passano non contano.
    var turning by remember { mutableStateOf(false) }
    LaunchedEffect(centered) {
        if (!turning && centered != value) { haptic(Haptic.TICK); onValue(centered) }
    }
    LaunchedEffect(value) {
        if (centered != value && !(state.isScrollInProgress && !turning)) {
            turning = true
            try { state.animateScrollToItem(value) } finally { turning = false }
        }
    }
    val line = MaterialTheme.colorScheme.outlineVariant
    Box(
        Modifier.width(84.dp).height(WHEEL_ROW * 3).drawBehind {
            val top = WHEEL_ROW.toPx()
            drawRect(line, topLeft = androidx.compose.ui.geometry.Offset(0f, top), size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
            drawRect(line, topLeft = androidx.compose.ui.geometry.Offset(0f, top * 2), size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
        },
    ) {
        LazyColumn(
            state = state,
            flingBehavior = rememberSnapFlingBehavior(state),
            contentPadding = PaddingValues(vertical = WHEEL_ROW),
            modifier = Modifier.fillMaxWidth().height(WHEEL_ROW * 3),
        ) {
            items(count) { i ->
                val on = i == centered
                Text(
                    label(i),
                    textAlign = TextAlign.Center,
                    fontSize = if (on) 26.sp else 18.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WHEEL_ROW)
                        .wrapContentHeight(Alignment.CenterVertically)
                        .clickable(remember { MutableInteractionSource() }, indication = null) { onValue(i) },
                )
            }
        }
    }
}
