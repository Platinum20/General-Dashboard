package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.blur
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
 * La pagina a schermo intero di una cosa sola, uguale per eventi, promemoria, date, abitudini.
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
    /** Che cosa è ("Promemoria", "Treno · Google"): la testata del fumetto di ⋯ quando manca [head]. */
    meta: String? = null,
    primary: DetailAction? = null,
    more: List<BubbleAction> = emptyList(),
    /** La testata del fumetto di "Altro" (lo stesso del tieni premuto, senza Apri); senza, [meta]. */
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
                    .padding(start = 4.dp, end = 6.dp, top = 4.dp),
            ) {
                // Accanto alla freccia il nome della pagina dove si torna (idea R3-29): "‹ Agenda", "‹ Cerca".
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    BackArrow(onBack)
                    // Niente riga info accanto (Antonio 2026-12-15: "poco utile"): solo ← e ⋯.
                    Spacer(Modifier.weight(1f))
                    // ⋯ in alto a destra, sulla riga della freccia (Antonio 2026-12-15), come in tutta l'app.
                    if (extra.isNotEmpty()) MoreButton {
                        ActionBubble.show(head ?: meta?.let { BubbleHead(it) }, *extra.toTypedArray())
                    }
                }
                topExtra?.invoke()
            }
        },
        bottomBar = {
            // Si scrive nel campo Note: la barra delle righe sopra la tastiera al posto dei tasti (1.555), che sfumano uno
            // nell'altro (2026-11-24, proposta 3).
            val writing = richBarShown()
            if (writing || left != null) KeyboardBarSwap(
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
                    // Il posto del ⋯ (salito in alto): la scritta resta al centro.
                    Spacer(Modifier.width(44.dp))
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
 * LA freccia indietro di ogni pagina, col nome della pagina dove si torna accanto (idea R3-29): "← Agenda",
 * "← Notifiche". Freccia e nome stanno in UNA bolla di vetro, come ⋯ dall'altra parte (Antonio 2026-12-15): tutta la
 * bolla si tocca. [tint] per le pagine su fondo scuro (video).
 */
@Composable
fun BackArrow(onBack: () -> Unit, tint: Color = Color.Unspecified, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, @Suppress("UNUSED_PARAMETER") fill: Color? = null) {
    // Niente bolla (Antonio, 1.789): solo freccia e nome; sopra foto e video (inchiostro bianco) un'ombra morbida.
    val back = rememberBackLabel()
    val ink = if (tint == Color.Unspecified) MaterialTheme.colorScheme.onSurface else tint
    val shadowed = tint != Color.Unspecified
    val pill = androidx.compose.foundation.shape.CircleShape
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(40.dp)
            .bouncyPress(0.95f)
            .clip(pill)
            .clickable(onClickLabel = Says.backTo(back), role = androidx.compose.ui.semantics.Role.Button, onClick = onBack)
            .padding(start = 6.dp, end = if (back != null) 10.dp else 6.dp),
    ) {
        SoftShadowIcon(icon ?: Icons.AutoMirrored.Outlined.ArrowBack, Says.backTo(back), ink, shadowed, 22.dp)
        back?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelLarge.let { st -> if (shadowed) st.copy(shadow = SoftShadow) else st },
                color = if (tint == Color.Unspecified) MaterialTheme.colorScheme.onSurface else tint,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp).widthIn(max = 150.dp),
            )
        }
    }
}

/** L'ombra morbida dei tasti senza bolla sopra foto e video: si leggono anche su un bianco. */
internal val SoftShadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(0f, 1.5f), 8f)

/** Un'icona con la sua ombra morbida dietro ([shadowed]), per i tasti senza bolla. */
@Composable
internal fun SoftShadowIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String?, tint: Color, shadowed: Boolean, size: androidx.compose.ui.unit.Dp) {
    Box(contentAlignment = Alignment.Center) {
        if (shadowed) Icon(
            icon, contentDescription = null, tint = Color.Black.copy(alpha = 0.5f),
            modifier = Modifier.size(size).offset(y = 1.dp).blur(3.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded),
        )
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size))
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
fun EditableDetailTitle(key: Any, value: String, dot: Color, onDot: (() -> Unit)? = null, onCommit: (String) -> Unit) {
    var text by androidx.compose.runtime.saveable.rememberSaveable(key) { androidx.compose.runtime.mutableStateOf(value) }
    val commit by androidx.compose.runtime.rememberUpdatedState(onCommit)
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
            modifier = Modifier.weight(1f),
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

/** Una riga in cui si scrive (importo, luogo): si salva da sola quando smetti di scrivere. */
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
    // Uscendo dalla pagina prima della pausa, quello scritto si salva lo stesso (l'anno del compleanno si perdeva).
    // `text` letto qui è quello vivo (anche se la pagina si chiude prima di ridisegnarsi).
    val saved by androidx.compose.runtime.rememberUpdatedState(value)
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { if (text.trim() != saved.trim()) commit(text.trim()) }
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
