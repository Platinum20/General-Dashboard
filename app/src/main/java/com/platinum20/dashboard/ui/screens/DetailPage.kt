package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.unit.isSpecified
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Il tasto in basso a sinistra di una scheda: l'azione di tutti i giorni (Fatto, È arrivato, Modifica). */
internal data class DetailAction(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/**
 * La pagina a schermo intero di una cosa sola, uguale per eventi, promemoria, date, pacchi, abitudini.
 * Dalla 1.315 ha la forma dell'editor delle note (Antonio): in alto solo Indietro e una riga piccola, in fondo
 * a sinistra l'azione principale ([primary], o Modifica) e a destra "Altro", che apre il fumetto di vetro
 * con il resto ([more], Modifica se non sta già a sinistra, Elimina).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetailPage(
    onBack: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    /** La riga piccola sopra il titolo ("PROMEMORIA", "EVENTO"), come la data di modifica delle note. */
    meta: String? = null,
    primary: DetailAction? = null,
    more: List<BubbleAction> = emptyList(),
    /** La testata del fumetto di "Altro" (lo stesso del tieni premuto, senza Apri); senza, la riga [meta]. */
    head: BubbleHead? = null,
    /** Per ciò che non si può annullare: Elimina si tocca due volte e mostra questa riga. */
    deleteConfirm: String? = null,
    /** Il sottotitolo di Modifica nel fumetto. */
    editDetail: String = "cambia i dettagli",
    /** Lo scorrimento della pagina, per chi deve leggerlo (il lettore: avanzamento e punto da riprendere). */
    scroll: androidx.compose.foundation.ScrollState? = null,
    /** Sotto la riga piccola in alto, per esempio la barra di avanzamento del lettore. */
    topExtra: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val haptic = rememberHaptic()
    val left = primary ?: onEdit?.let { DetailAction(Icons.Outlined.Edit, "Modifica", it) }
    val extra = more +
        listOfNotNull(
            onEdit?.takeIf { primary != null }?.let { act(BubbleGroup.CAMBIA, Icons.Outlined.Edit, "Modifica", editDetail, onClick = it) },
            onDelete?.let { Slot.delete(confirm = deleteConfirm, onClick = it) },
        )
    Scaffold(
        modifier = Modifier.pageFloor(), containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 24.dp, top = 4.dp),
            ) {
                // Accanto alla freccia il nome della pagina dove si torna (idea R3-29): "‹ Agenda", "‹ Cerca".
                // La riga di cosa è («TRENO · DALLA MAIL») sta a destra sulla riga della freccia (Antonio 2 dic).
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    BackArrow(onBack)
                    Text(
                        meta?.uppercase().orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                    )
                }
                topExtra?.invoke()
            }
        },
        bottomBar = {
            // Si scrive nel campo Note: la barra delle righe sopra la tastiera al posto dei tasti (1.555), che sfumano uno
            // nell'altro (2026-11-24, proposta 3).
            val writing = richBarShown()
            if (writing || left != null || extra.isNotEmpty()) KeyboardBarSwap(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .miniPlayerFloor()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                writing,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    left?.let { action ->
                        RoundIconButton(action.icon, action.label, onClick = action.onClick)
                    }
                    Text(
                        left?.label.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    if (extra.isNotEmpty()) {
                        RoundIconButton(Icons.Outlined.MoreHoriz, "Altro") {
                            haptic(Haptic.LONG_PRESS)
                            ActionBubble.show(head ?: meta?.let { BubbleHead(it) }, *extra.toTypedArray())
                        }
                    }
                }
            }
        },
    ) { inner ->
        Column(
            Modifier
                .padding(inner)
                .verticalScroll(scroll ?: rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/** Il NavController per le pagine che devono guardare la pila (la freccia col nome della pagina prima). */
val LocalNavController = androidx.compose.runtime.staticCompositionLocalOf<androidx.navigation.NavController?> { null }

/**
 * LA freccia indietro di ogni pagina, col nome della pagina dove si torna accanto (idea R3-29): "‹ Agenda",
 * "‹ Notifiche", "‹ Lo Zoo di 105". Anche il nome si tocca. [tint] per le pagine su fondo scuro (video).
 */
@Composable
fun BackArrow(onBack: () -> Unit, tint: Color = Color.Unspecified, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    val back = rememberBackLabel()
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(
                icon ?: Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = Says.backTo(back),
                // Fuori da una TopAppBar il colore del contenuto è nero anche col tema scuro: la freccia usa l'inchiostro del tema.
                tint = if (tint == Color.Unspecified) MaterialTheme.colorScheme.onSurface else tint,
            )
        }
        back?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelLarge,
                color = if (tint == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else tint.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
            )
        }
    }
}

/** Il nome della pagina sotto questa nella pila, letto una volta all'apertura; null fuori dal NavHost. */
@Composable
internal fun rememberBackLabel(): String? {
    val nav = LocalNavController.current ?: return null
    val entry = androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner.current as? androidx.navigation.NavBackStackEntry
        ?: return null
    return androidx.compose.runtime.remember(entry.id) {
        val stack = nav.currentBackStack.value
        val i = stack.indexOfFirst { it.id == entry.id }
        // La pila comincia col grafo stesso (senza route): sotto la prima pagina non c'è niente da nominare.
        val prev = stack.getOrNull(i - 1)?.takeIf { it.destination.route != null } ?: return@remember null
        DetailMarks.backLabel(prev.destination.route) { key ->
            runCatching { prev.arguments?.getString(key) }.getOrNull()
        }
    }
}

/** Il titolo grande col pallino colorato davanti (il colore del calendario, o del tipo). */
@Composable
fun DetailTitle(title: String, dot: Color, onDot: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
        TitleDot(dot, onDot)
        // Il colore scritto: senza, fuori da una Surface il titolo veniva nero sul fondo scuro.
        Text(title.ifBlank { "(Senza titolo)" }, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Il pallino davanti al titolo e lo spazio dopo, insieme: con [onDot] tutto quel pezzo si tocca (Antonio 2026-12-06:
 * "cambiare colore agli eventi cliccando sul pallino"), così il dito lo prende senza spostare il titolo.
 */
@Composable
private fun TitleDot(dot: Color, onDot: (() -> Unit)?) {
    Box(
        Modifier
            .width(22.dp)
            .height(32.dp)
            .then(
                if (onDot == null) Modifier
                else Modifier.bouncyPress(0.9f).clickable(onClickLabel = "Cambia colore", onClick = onDot)
                    .semantics { contentDescription = "Colore" },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
    }
}

/**
 * Il margine di ogni riga della scheda: uguale per righe da leggere, da toccare e da scrivere, così icone e testi
 * stanno in colonna (foto di Antonio, 7 dic: "Luogo" partiva più a sinistra delle righe sopra).
 */
val DetailRowPad: Modifier = Modifier.fillMaxWidth().heightIn(min = RowSize.COMPACT.min)
    // Il contenuto più basso dell'altezza minima sta in mezzo, non in alto (foto di Antonio, 7 dic: icone e testo alti).
    .wrapContentHeight(Alignment.CenterVertically)
    .padding(start = RowSpec.LEAD_PAD, end = RowSpec.H_PAD, top = 12.dp, bottom = 12.dp)

/**
 * L'icona a sinistra di una riga della scheda, nella colonna della riga Canvas, centrata sulla PRIMA riga di testo
 * (non sul blocco): con il testo su più righe resta accanto alla prima, con una riga sola è centrata.
 */
@Composable
fun DetailLead(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    val line = MaterialTheme.typography.bodyMedium.lineHeight
    val lineDp = with(androidx.compose.ui.platform.LocalDensity.current) { if (line.isSpecified) line.toDp() else 20.dp }
    Box(Modifier.width(RowSpec.LEAD).height(lineDp), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.requiredSize(RowSpec.ICON))
    }
    Spacer(Modifier.width(RowSpec.GAP))
}

/** Una riga della scheda: icona grigia e testo. */
@Composable
fun DetailRow(icon: ImageVector, text: String, maxLines: Int = 3) {
    // Le misure della riga Canvas (revisione congrua 8): stessa icona, stesso rientro del testo.
    Row(DetailRowPad, verticalAlignment = Alignment.Top) {
        DetailLead(icon)
        Text(text, style = MaterialTheme.typography.bodyMedium, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

/** Una riga piccola in fondo che spiega qualcosa. */
@Composable
fun DetailNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 4.dp),
    )
}

/** Quando la cosa è stata eliminata altrove. */
@Composable
fun DetailMissing(icon: ImageVector, text: String) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Il titolo che si scrive direttamente nella pagina (Antonio: niente dialogo per modificare). Si salva
 * da solo mezzo secondo dopo l'ultima lettera; vuoto non si salva.
 */
@Composable
fun EditableDetailTitle(key: Any, value: String, dot: Color, sharedKey: String? = null, onDot: (() -> Unit)? = null, onCommit: (String) -> Unit) {
    var text by androidx.compose.runtime.saveable.rememberSaveable(key) { androidx.compose.runtime.mutableStateOf(value) }
    val commit by androidx.compose.runtime.rememberUpdatedState(onCommit)
    // La lista da cui si è aperta la scheda, letta una volta: tornando indietro il titolo vola nella stessa riga.
    val origin = androidx.compose.runtime.remember { SharedRows.origin }
    androidx.compose.runtime.LaunchedEffect(text) {
        kotlinx.coroutines.delay(500)
        if (text.isNotBlank() && text.trim() != value.trim()) commit(text.trim())
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
        TitleDot(dot, onDot)
        androidx.compose.foundation.text.BasicTextField(
            value = text,
            onValueChange = { text = it },
            textStyle = MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences),
            // Aprendo dalla riga del calendario, il titolo arriva volando da lì.
            modifier = Modifier.weight(1f).sharedItem(sharedKey?.let { SharedRows.key(origin, it) }),
            decorationBox = { inner ->
                if (text.isEmpty()) Text("Titolo", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                inner()
            },
        )
    }
}

/** Una riga che si tocca per cambiarla (data, ripetizione, categoria…), con la X per toglierla se si può. */
@Composable
fun DetailTapRow(icon: ImageVector, text: String, onClick: () -> Unit, onClear: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().bouncyPress(0.98f).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) { DetailRow(icon, text) }
        onClear?.let {
            androidx.compose.material3.IconButton(onClick = it) {
                Icon(Icons.Outlined.Close, contentDescription = "Togli", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Una riga che porta altrove (idea R2-5): testo nel colore delle azioni e "↗" a destra, così si vede che si tocca
 * (luogo → Maps, numero → chiamata).
 */
@Composable
fun DetailLinkRow(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier.bouncyPress(0.98f).clickable(onClick = onClick).then(DetailRowPad),
        verticalAlignment = Alignment.Top,
    ) {
        DetailLead(icon, tint = MaterialTheme.colorScheme.primary)
        Text(
            text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
            maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text("↗", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
}

/** La "↗" in fondo a una riga che si scrive: porta il luogo in Maps senza toccare il testo. */
@Composable
fun DirectionsButton(onClick: () -> Unit) {
    // Non un TextButton: i suoi 48dp di altezza minima allargavano la riga del luogo (foto di Antonio, 2 dic).
    Text(
        "Mappa ↗",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        modifier = Modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** Il percorso fino a [place] in Google Maps; senza Maps, qualunque app di mappe; senza nessuna, un messaggio. */
fun openDirections(context: android.content.Context, place: String) {
    val maps = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(DetailMarks.directionsUrl(place)))
        .setPackage("com.google.android.apps.maps")
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    val geo = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0?q=" + android.net.Uri.encode(place.trim())))
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(maps) }
        .recoverCatching { context.startActivity(geo) }
        .onFailure { com.platinum20.dashboard.capture.CaptureFeedback.tell(context, "Niente app di mappe sul telefono") }
}

/** Una riga in cui si scrive (importo, codice del pacco): si salva da sola quando smetti di scrivere. */
@Composable
fun DetailFieldRow(
    key: Any, icon: ImageVector, value: String, placeholder: String, number: Boolean = false,
    /** Testo libero (note, luogo): più righe e la maiuscola solo a inizio frase, non tutto maiuscolo come un codice. */
    prose: Boolean = false,
    onCommit: (String) -> Unit,
    /** Un'azione in fondo a destra della riga (es. copia il numero del documento). */
    trailing: (@Composable () -> Unit)? = null,
) {
    var text by androidx.compose.runtime.saveable.rememberSaveable(key) { androidx.compose.runtime.mutableStateOf(value) }
    val commit by androidx.compose.runtime.rememberUpdatedState(onCommit)
    androidx.compose.runtime.LaunchedEffect(text) {
        kotlinx.coroutines.delay(600)
        if (text.trim() != value.trim()) commit(text.trim())
    }
    Row(DetailRowPad, verticalAlignment = Alignment.Top) {
        DetailLead(icon)
        androidx.compose.foundation.text.BasicTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = !prose,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = if (number) androidx.compose.ui.text.input.KeyboardType.Decimal else androidx.compose.ui.text.input.KeyboardType.Text,
                capitalization = when {
                    number -> androidx.compose.ui.text.input.KeyboardCapitalization.None
                    prose -> androidx.compose.ui.text.input.KeyboardCapitalization.Sentences
                    else -> androidx.compose.ui.text.input.KeyboardCapitalization.Characters
                },
            ),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (text.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                inner()
            },
        )
        trailing?.invoke()
    }
}
