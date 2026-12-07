package com.platinum20.dashboard.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.verticalScroll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.calendar.CalendarEvent
import com.platinum20.dashboard.capture.CaptureComposer
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.SearchKind
import com.platinum20.dashboard.search.CaptureMatch
import com.platinum20.dashboard.search.EverywhereSearch
import com.platinum20.dashboard.tickets.TicketQrStore
import kotlinx.coroutines.delay
import java.time.LocalDate

/**
 * Scrivi nel + e trovi già (idea 11, mockup ricerca/Scrivi-nel-piu): mentre scrivi, sopra il riquadro, al più tre cose
 * che hai già sul telefono, con la parola in blu. Tocco = si apre; tenuto premuto = il suo fumetto, e per note ed eventi
 * "Aggiungi qui" mette quello che hai scritto in fondo. Niente rete: risponde subito. Se non c'è niente non compare.
 */
@Composable
internal fun CaptureMatches(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val text = CaptureComposer.text.text
    val data by NotesStore.data.collectAsStateWithLifecycle()
    val today = rememberToday()
    val finder = rememberFinder()
    val inApp = LocalInAppNav.current
    var events by remember { mutableStateOf(SearchCache.events) }
    val tickets = remember { TicketQrStore.eventIds(context) }
    LaunchedEffect(Unit) { events = SearchCache.events(context, today) }
    var query by remember { mutableStateOf("") }
    // Un attimo dopo l'ultima lettera: mentre si scrive veloce la lista non salta a ogni tasto.
    LaunchedEffect(text) {
        delay(140)
        query = text
    }
    val q = query.trim()
    val found: List<Pair<Found, Any?>> = if (!CaptureMatch.asks(q)) emptyList() else buildList<Pair<Found, Any?>> {
        finder.notes(data, q, emptyMap(), today).forEach { (kind, f) ->
            add(f to if (kind == SearchKind.NOTE) data.notes.firstOrNull { "n${it.id}" == f.key }?.id else null)
        }
        EverywhereSearch.events(events, q, today).forEach { (d, e) ->
            add(finder.event(d, e, q, tickets, com.platinum20.dashboard.search.SearchMatch.score(q, e.title, e.location)) to e)
        }
        finder.myMusic(q).forEach { add(it to null) }
        finder.myVideos(q).forEach { add(it to null) }
    }.let { list -> CaptureMatch.top(list) { p -> p.first.score } }
    // «Come l'ultima volta» (idea 11): scelta, resta solo lei finché il nome è nel riquadro; se no le proposte.
    val chosenTemplate = com.platinum20.dashboard.capture.LastTime.active(CaptureComposer.template, text)
    val templates = chosenTemplate?.let { listOf(it) }
        ?: if (CaptureMatch.asks(q)) com.platinum20.dashboard.capture.LastTime.matches(events, q) else emptyList()
    val names = templates.map { com.platinum20.dashboard.notes.NotesSearch.normalize(it.title) }.toSet()
    val shown = found.filterNot { (_, t) -> t is CalendarEvent && com.platinum20.dashboard.notes.NotesSearch.normalize(t.title) in names }

    AnimatedVisibility(
        shown.isNotEmpty() || templates.isNotEmpty(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        // L'ultima lista resta mentre sparisce, così non si svuota a metà animazione.
        val last = remember { mutableStateOf(shown) }
        val lastTemplates = remember { mutableStateOf(templates) }
        if (shown.isNotEmpty() || templates.isNotEmpty()) { last.value = shown; lastTemplates.value = templates }
        val shape = RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.CARD)
        // Alta quanto lo spazio che il riquadro le lascia sotto la barra di stato (MainActivity): se non basta si scorre
        // dentro, invece di schiacciare il riquadro (2026-12-02, foto di Antonio).
        Column(
            Modifier.fillMaxWidth().padding(bottom = 14.dp).glass(shape)
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(vertical = 6.dp),
        ) {
            if (lastTemplates.value.isNotEmpty()) {
                Text(
                    "COME L'ULTIMA VOLTA",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 18.dp, top = 12.dp, bottom = 2.dp),
                )
                lastTemplates.value.forEach { t -> TemplateRow(t, selected = t == chosenTemplate, today) }
            }
            if (last.value.isNotEmpty()) Text(
                "GIÀ IN CANVAS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 18.dp, top = 12.dp, bottom = 6.dp),
            )
            last.value.forEach { (f, target) ->
                val long = when (target) {
                    is Long -> { { addBubble(f, context) { AddFromPlus.toNote(target, text) } } }
                    is CalendarEvent -> { { addBubble(f, context) { AddFromPlus.toEvent(target, text); true } } }
                    else -> f.onLong
                }
                FoundRow(f.copy(onLong = long), q, onOpened = { CaptureComposer.close() })
            }
            Text(
                "Tutti i risultati per «$q» ›",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        CaptureComposer.close()
                        inApp?.openRoute?.invoke(Routes.search(null, q))
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

/**
 * Una proposta «Come l'ultima volta»: tocco = il nuovo evento prende nome, luogo, durata e avviso di quella volta
 * (la spunta lo dice); toccata di nuovo si toglie. Tenuta premuta, lo stesso fumetto che spiega cosa copia.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TemplateRow(t: com.platinum20.dashboard.capture.LastTime.Template, selected: Boolean, today: LocalDate) {
    val pick = { if (selected) CaptureComposer.dropTemplate() else CaptureComposer.useTemplate(t) }
    val line = com.platinum20.dashboard.capture.LastTime.line(t, today)
    androidx.compose.foundation.layout.Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onLongClick = {
                ActionBubble.show(
                    BubbleHead("Come l'ultima volta", t.title),
                    BubbleAction(
                        if (selected) Icons.Outlined.Close else Icons.Outlined.History,
                        if (selected) "Non copiare" else "Copia quella volta",
                        line, group = BubbleGroup.CREA,
                    ) { pick() },
                )
            }) { pick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        IconTile(if (selected) Icons.Outlined.Check else Icons.Outlined.History, TileAccent.NEUTRAL, size = 38.dp, iconSize = 20.dp)
        androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 12.dp))
        Column(Modifier.weight(1f)) {
            Text(t.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Il fumetto di un risultato nel +: "Aggiungi qui" (quello scritto va in fondo) e Apri. */
private fun addBubble(f: Found, context: android.content.Context, add: () -> Boolean) {
    val written = CaptureComposer.text.text.trim()
    ActionBubble.show(
        BubbleHead(if (f.key.startsWith("e")) "Evento" else "Nota", f.title),
        BubbleAction(
            Icons.Outlined.EditNote, "Aggiungi qui",
            "in fondo: «" + written.take(22) + (if (written.length > 22) "…" else "") + "»",
            group = BubbleGroup.CREA,
        ) {
            if (add()) {
                CaptureComposer.finish()
                CaptureFeedback.tell(context, "Aggiunto a " + f.title)
            }
        },
        Slot.open { CaptureComposer.close(); f.open() },
    )
}
