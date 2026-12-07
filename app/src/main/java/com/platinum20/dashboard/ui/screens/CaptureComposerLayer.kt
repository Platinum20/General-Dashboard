package com.platinum20.dashboard.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.Add
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick as semanticsClick
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.ui.unit.sp
import com.platinum20.dashboard.capture.CaptureHints
import com.platinum20.dashboard.capture.icon
import com.platinum20.dashboard.settings.AppSettings
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.delay
import com.platinum20.dashboard.capture.CaptureComposer
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.capture.CaptureGuess
import com.platinum20.dashboard.capture.CaptureNotice
import com.platinum20.dashboard.capture.PhotoAttach
import com.platinum20.dashboard.docs.DocumentsStore
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.ReceiptReader
import com.platinum20.dashboard.capture.CaptureMode
import android.net.Uri
import com.platinum20.dashboard.capture.VoiceCapture
import kotlinx.coroutines.launch

/**
 * Il + toccato: la barra in basso diventa il campo per scrivere (vedi [CaptureComposerInput]).
 * Qui il velo sotto la barra: toccando fuori, Indietro o chiudendo la tastiera la nota si annulla.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoxScope.CaptureComposerVeil() {
    val open = CaptureComposer.isOpen
    BubbleBack(open) { CaptureComposer.close() }
    // Il primo "indietro" lo usa la tastiera per chiudersi: anche quello annulla la nota.
    val imeVisible = WindowInsets.isImeVisible
    var imeShown by remember { mutableStateOf(false) }
    // Mentre si detta la tastiera si chiude da sola: quello non annulla niente.
    val dictating = CaptureComposer.dictating
    val attaching = CaptureComposer.attaching
    LaunchedEffect(imeVisible, open, dictating, attaching) {
        if (!open || attaching) imeShown = false
        else if (imeVisible) imeShown = true
        else if (imeShown && !dictating) CaptureComposer.close()
    }
    // Un velo scuro (1.532): mentre si scrive la pagina sotto non si legge più e non confonde; toccando fuori si chiude.
    AnimatedVisibility(open, enter = fadeIn(), exit = fadeOut(tween(Motion.EXIT_MS)), modifier = Modifier.matchParentSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = CaptureHints.VEIL_ALPHA))
                .pointerInput(Unit) { detectTapGestures { CaptureComposer.close() } },
        )
    }
}

/** Invia quello che c'è nella barra: si salva da solo nel tipo giusto, il dialogo solo se manca qualcosa. */
@Composable
internal fun rememberComposerSend(onNeedsDialog: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    val needsDialog by rememberUpdatedState(onNeedsDialog)
    return remember {
        {
            val value = CaptureComposer.text.text.trim()
            val chosen = CaptureComposer.chosen
            val template = com.platinum20.dashboard.capture.LastTime.active(CaptureComposer.template, value)
            CaptureComposer.finish()
            // Righe "- " (1.641, Antonio): ognuna un Da fare, un solo fumetto con Annulla per tutte.
            val items = com.platinum20.dashboard.capture.CaptureMarks.dashItems(value)
            if (items != null && (chosen == null || chosen == com.platinum20.dashboard.capture.CaptureDestination.TODO)) {
                haptic(Haptic.CONFIRM)
                scope.launch {
                    val undos = items.mapNotNull { item ->
                        (VoiceCapture.save(context, item, com.platinum20.dashboard.capture.CaptureDestination.TODO) as? VoiceCapture.Outcome.Saved)?.undo
                    }
                    AppSettings.countCaptureSave()
                    CaptureFeedback.show(
                        CaptureNotice(CaptureMode.TASK, "${items.size} cose da fare salvate", undo = { undos.forEach { it() } }),
                    )
                }
            } else if (value.isNotEmpty()) {
                haptic(Haptic.CONFIRM)
                scope.launch {
                    when (val outcome = VoiceCapture.save(context, value, chosen, template)) {
                        VoiceCapture.Outcome.NeedsDialog -> needsDialog(value)
                        // Calendario senza giorno: si chiede solo quando, nel fumetto (1.536), non più il dialogo.
                        is VoiceCapture.Outcome.NeedsWhen -> CaptureWhenAsk.askDay(context, scope, outcome.text, outcome.template)
                        is VoiceCapture.Outcome.Answered -> com.platinum20.dashboard.capture.CaptureAsk.show(context, outcome.answer)
                        is VoiceCapture.Outcome.Saved -> {
                            AppSettings.countCaptureSave()
                            CaptureFeedback.show(CaptureNotice(outcome.mode, outcome.message, outcome.undo, open = outcome.open))
                        }
                    }
                }
            }
        }
    }
}

/** Le due strade per allegare: fotocamera o galleria. */
private class PhotoPick(val camera: () -> Unit, val gallery: () -> Unit)

/**
 * La graffetta: scatta o scegli una foto, Canvas la legge e la scrive nella barra. Si controlla e
 * si invia come sempre.
 */
@Composable
private fun rememberPhotoAttach(onReading: (Boolean) -> Unit): PhotoPick {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reading by rememberUpdatedState(onReading)
    fun readInto(uri: Uri?, cameraFile: Boolean) {
        if (uri == null) { CaptureComposer.attaching = false; return }
        reading(true)
        scope.launch {
            DocumentsStore.init(context)
            val waiting = DocumentsStore.waitingBack()
            val found = PhotoAttach.decide(PhotoAttach.rows(context, uri), waitingBack = waiting != null)
            val isDoc = found is PhotoAttach.Found.Document || found is PhotoAttach.Found.Back
            // Se diventa una nota la foto si tiene, copiata nell'app; quella della fotocamera in cache no.
            val kept = when {
                isDoc -> {
                    val kind = (found as? PhotoAttach.Found.Document)?.scan?.kind ?: waiting?.kind ?: com.platinum20.dashboard.docs.DocKind.OTHER
                    DocumentsStore.keep(context, uri, kind)
                }
                found is PhotoAttach.Found.Photo -> PhotoAttach.keep(context, uri)?.let { DocumentsStore.Kept(it, null) }
                else -> null
            }
            if (cameraFile) runCatching { java.io.File(context.cacheDir, "receipts/scontrino.jpg").delete() }
            reading(false)
            CaptureComposer.attaching = false
            when {
                found is PhotoAttach.Found.Text -> CaptureComposer.append(found.text)
                isDoc && kept != null -> {
                    CaptureComposer.finish()
                    val notice = if (found is PhotoAttach.Found.Back && waiting != null) {
                        DocumentsStore.addBack(waiting.id, kept, found.scan)
                        CaptureNotice(CaptureMode.NOTE, "Retro aggiunto a ${waiting.title}", undo = { DocumentsStore.removeBack(waiting.id) }, icon = Icons.Outlined.Badge)
                    } else {
                        val doc = DocumentsStore.addFront(kept, (found as PhotoAttach.Found.Document).scan)
                        CaptureNotice(CaptureMode.NOTE, "${doc.title} in Documenti · ora il retro", undo = { DocumentsStore.delete(doc.id) }, icon = Icons.Outlined.Badge)
                    }
                    CaptureFeedback.show(notice)
                }
                kept != null -> {
                    // Quello già scritto nella barra fa da titolo della nota.
                    val title = CaptureComposer.text.text.trim().ifEmpty { "Foto" }
                    val note = NotesStore.addPhotoNote(listOf(title, (found as PhotoAttach.Found.Photo).text).filter { it.isNotBlank() }.joinToString("\n"), kept.path)
                    CaptureComposer.finish()
                    CaptureFeedback.show(CaptureNotice(CaptureMode.NOTE, "Foto salvata nelle note", undo = { NotesStore.deleteNote(note.id) }))
                }
            }
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        readInto(if (ok) ReceiptReader.photoUri(context) else null, cameraFile = true)
    }
    val inApp = LocalInAppNav.current
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        // Un video del telefono si guarda nel player unico (1.475: "Sul telefono" non sta più in Video).
        if (uri != null && context.contentResolver.getType(uri)?.startsWith("video/") == true) {
            CaptureComposer.attaching = false
            CaptureComposer.close()
            runCatching { com.platinum20.dashboard.media.MediaLauncher.playVideo(context, uri) }
                .onSuccess { route -> inApp?.openRoute?.invoke(route) }
                .onFailure { CaptureFeedback.tell(context, "Non riesco ad aprire questo video") }
        } else readInto(uri, cameraFile = false)
    }
    // Le scelte stanno dentro il riquadro, come in Claude (1.635): niente fumetto sopra.
    fun go(start: () -> Unit) {
        CaptureComposer.attaching = true
        runCatching(start).onFailure { CaptureComposer.attaching = false }
    }
    return remember {
        PhotoPick(
            camera = { go { camera.launch(ReceiptReader.photoUri(context)) } },
            gallery = { go { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) } },
        )
    }
}

/**
 * Il riquadro per scrivere (1.634, come nell'app Claude): in cima dove andrà (le chip), poi il campo che cresce col
 * testo fino a sei righe, sotto i tasti come in Claude: + per allegare a sinistra, microfono e Invia a destra.
 * Il microfono detta dentro il testo a mani libere.
 */
@Composable
internal fun CaptureComposerInput(modifier: Modifier = Modifier, onSend: () -> Unit) {
    val haptic = rememberHaptic()
    val text = CaptureComposer.text
    var reading by remember { mutableStateOf(false) }
    val attach = rememberPhotoAttach { reading = it }
    // Il + apre dentro il riquadro le scelte per allegare, come in Claude; ritoccato (ora è una ×) le chiude.
    var tray by remember { mutableStateOf(false) }
    val empty = text.text.isEmpty()
    // Il segnaposto è un esempio che cambia: insegna cosa si può scrivere senza occupare una riga in più.
    var exampleAt by remember { mutableStateOf(0) }
    LaunchedEffect(empty, reading) {
        while (empty && !reading) {
            delay(CaptureHints.EXAMPLE_MS)
            exampleAt += 1
        }
    }
    // Misure dell'app Claude (Antonio, 1.636): riquadro alto, testo più grande staccato dai tasti, tasti pieni.
    // Aprendo (1.639, Antonio): il + è già diventato la freccia; la bolla le cresce attorno e il resto compare dopo.
    val reveal = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(REVEAL_DELAY_MS)
        reveal.animateTo(1f, tween(220))
    }
    val appear = Modifier.graphicsLayer { alpha = reveal.value }
    Column(modifier.padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 10.dp)) {
        CaptureDestinationChips(text.text, Modifier.padding(start = 4.dp, end = 4.dp, bottom = 16.dp).then(appear))
        // Copiato da poco e campo vuoto: una chip "Incolla" in cima (1.641, Antonio). Si guarda solo l'ora della copia,
        // non il testo: leggerlo farebbe comparire l'avviso di Android a ogni apertura; si legge quando la tocchi.
        val clipboard = LocalContext.current.getSystemService(android.content.ClipboardManager::class.java)
        val fresh = remember {
            val desc = runCatching { clipboard?.primaryClipDescription }.getOrNull()
            desc != null && desc.hasMimeType(android.content.ClipDescription.MIMETYPE_TEXT_PLAIN) &&
                CaptureHints.freshClip(desc.timestamp, System.currentTimeMillis())
        }
        if (empty && fresh) androidx.compose.material3.AssistChip(
            onClick = {
                haptic(Haptic.TICK)
                val pasted = runCatching { clipboard?.primaryClip?.getItemAt(0)?.coerceToText(null)?.toString() }.getOrNull()?.trim().orEmpty()
                if (pasted.isNotEmpty()) CaptureComposer.text = TextFieldValue(pasted, TextRange(pasted.length))
            },
            label = { Text("Incolla quello che hai copiato", style = MaterialTheme.typography.labelLarge, maxLines = 1) },
            leadingIcon = { Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp)) },
            shape = androidx.compose.foundation.shape.CircleShape,
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp).then(appear),
        )
        // Sotto: testo, allegati e tasti, con la X che svuota tutto sospesa sopra la freccia.
        Box(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
        // A destra il testo lascia il posto alla X (sempre, così non va a capo di colpo alla prima lettera).
        // Alto almeno quanto serve perché la X (sopra la freccia) resti tutta dentro e si possa toccare tutta.
        Box(Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(start = 12.dp, end = CLEAR_ROOM_DP.dp, bottom = 22.dp).then(appear), contentAlignment = Alignment.TopStart) {
            val style = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 26.sp)
            if (empty) {
                // Prima la riga che spiega la freccia (1.637), poi gli esempi che girano.
                val hint = when {
                    reading -> "Leggo la foto…"
                    exampleAt == 0 -> CaptureHints.GESTURE
                    else -> CaptureHints.example(exampleAt - 1)
                }
                Crossfade(hint, animationSpec = tween(Motion.EXIT_MS), label = "esempio") { shown ->
                    Text(shown, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            // Cresce col testo fino a sei righe, poi scorre dentro.
            BasicTextField(
                value = text,
                onValueChange = { CaptureComposer.text = it },
                textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                // "domani", "alle 9": colorate mentre scrivi, così vedi che le ho capite (1.641, Antonio).
                visualTransformation = rememberWhenColors(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .autoFocus()
                    .semantics { contentDescription = "Scrivi" },
            )
        }
        AnimatedVisibility(
            visible = tray,
            enter = fadeIn(Motion.lively()) + expandVertically(Motion.lively(), expandFrom = Alignment.Bottom),
            exit = fadeOut(tween(Motion.EXIT_MS)) + shrinkVertically(Motion.settle(), shrinkTowards = Alignment.Bottom),
        ) {
            // Come "Aggiungi contesto" in Claude (Antonio, 1.635): la X e il titolo, sotto le tessere col bordo.
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp).padding(bottom = 14.dp)) {
                Box(Modifier.fillMaxWidth().padding(bottom = 10.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.align(Alignment.CenterStart)) {
                        ComposerKey(Icons.Outlined.Close, "Chiudi", plain = true) { haptic(Haptic.TICK); tray = false }
                    }
                    Text("Allega", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                    TrayTile(Icons.Outlined.PhotoCamera, "Fotocamera", Modifier.weight(1f)) { haptic(Haptic.TICK); tray = false; attach.camera() }
                    TrayTile(Icons.Outlined.PhotoLibrary, "Foto", Modifier.weight(1f)) { haptic(Haptic.TICK); tray = false; attach.gallery() }
                }
            }
        }
        // I tasti come nell'app Claude (1.636, Antonio): la graffetta per allegare a sinistra, a destra solo la freccia. Il microfono
        // non c'è: tenendo premuta la freccia si detta (i gesti li legge la barra in MainActivity, che resta sotto il dito).
        // Si chiude toccando fuori o con Indietro; la X sopra la freccia svuota soltanto.
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            // La graffetta (Antonio, 1.636): un + a sinistra sembrava il + di destra che si spostava.
            Box(appear) {
                // Tenuta premuta apre subito la fotocamera (1.641, Antonio).
                ComposerKey(
                    Icons.Outlined.AttachFile,
                    if (tray) "Chiudi allegati" else "Allega",
                    onLongClick = { if (!reading) { haptic(Haptic.CONFIRM); tray = false; attach.camera() } },
                ) { if (!reading) { haptic(Haptic.TICK); tray = !tray } }
            }
            Spacer(Modifier.weight(1f))
            // La freccia è il + di prima: parte dal suo punto (un poco più in basso a destra) e si assesta nella bolla.
            val settle = remember { androidx.compose.animation.core.Animatable(1f) }
            LaunchedEffect(Unit) { settle.animateTo(0f, Motion.lively()) }
            Box(Modifier.graphicsLayer {
                translationX = settle.value * 10.dp.toPx()
                translationY = settle.value * 10.dp.toPx()
            }) {
                ComposerKey(Icons.Outlined.ArrowUpward, "Inserisci", main = true, touch = false) { onSend() }
            }
        }
        }
        // La X (Antonio, 1.652): solo quando c'è qualcosa, sopra la freccia. Abbastanza in alto da restare fuori
        // dall'angolo dove la barra legge i gesti della freccia (64dp), così tenere premuto e trascinare non cambiano.
        androidx.compose.animation.AnimatedVisibility(
            visible = !empty && !tray,
            enter = fadeIn(Motion.lively()) + androidx.compose.animation.scaleIn(Motion.lively(), initialScale = 0.6f),
            exit = fadeOut(tween(Motion.EXIT_MS)) + androidx.compose.animation.scaleOut(tween(Motion.EXIT_MS), targetScale = 0.6f),
            modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = CLEAR_LIFT_DP.dp).then(appear),
        ) {
            // Solo la X, senza bollino (Antonio, 2026-12-02).
            ComposerKey(Icons.Outlined.Close, "Cancella tutto", plain = true) {
                haptic(Haptic.TICK)
                CaptureComposer.clear()
            }
        }
        }
    }
}

/** Quanto sta sopra il fondo dei tasti la X: con il fondo del riquadro (10) arriva ai 64dp dei gesti, senza entrarci. */
private const val CLEAR_LIFT_DP = 54

/** Lo spazio a destra del testo per la X. */
private const val CLEAR_ROOM_DP = 44

/** Colora le parole del quando ([CaptureMarks.whenRanges]) senza toccare il testo. */
@Composable
private fun rememberWhenColors(color: Color): androidx.compose.ui.text.input.VisualTransformation = remember(color) {
    androidx.compose.ui.text.input.VisualTransformation { text ->
        val ranges = com.platinum20.dashboard.capture.CaptureMarks.whenRanges(text.text)
        if (ranges.isEmpty()) androidx.compose.ui.text.input.TransformedText(text, androidx.compose.ui.text.input.OffsetMapping.Identity)
        else {
            val styled = androidx.compose.ui.text.AnnotatedString.Builder(text).apply {
                ranges.forEach {
                    addStyle(androidx.compose.ui.text.SpanStyle(color = color, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), it.first, it.last + 1)
                }
            }.toAnnotatedString()
            androidx.compose.ui.text.input.TransformedText(styled, androidx.compose.ui.text.input.OffsetMapping.Identity)
        }
    }
}

/** Quanto aspetta il resto del riquadro prima di comparire: prima cresce la bolla attorno alla freccia. */
private const val REVEAL_DELAY_MS = 120L

/** Grande come il play di Riprendi e l'ingranaggio (Antonio, 1.636): tutti i tasti tondi uguali. */
internal const val COMPOSER_KEY_DP = 40

/** Un tasto tondo del riquadro: grigio, o blu pieno per Invia (blu = azione). */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
internal fun ComposerKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    main: Boolean = false,
    enabled: Boolean = true,
    /** Solo il contorno (il + per allegare, come in Claude). */
    outlined: Boolean = false,
    /** Solo l'icona, senza fondo (il microfono accanto a Invia). */
    plain: Boolean = false,
    /** Rotazione dell'icona in gradi (il + che diventa ×). */
    iconTurn: Float = 0f,
    /** Da 0 a 1: quanto diventa rosso (il vocale trascinato verso il cestino). */
    danger: Float = 0f,
    /** False: il tocco lo legge chi sta sopra (la freccia, che tenuta premuta detta); resta solo per l'accessibilità. */
    touch: Boolean = true,
    /** Tenuto premuto (la graffetta = fotocamera). */
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val base = when {
        main && enabled -> MaterialTheme.colorScheme.primary
        main -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        outlined || plain -> Color.Transparent
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    }
    val bg = if (danger > 0f) androidx.compose.ui.graphics.lerp(base, DangerRed, danger) else base
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(COMPOSER_KEY_DP.dp)
            .bouncyPress(0.88f)
            .clip(CircleShape)
            .background(bg)
            .then(if (outlined) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape) else Modifier)
            .then(
                when {
                    !touch -> Modifier
                    onLongClick != null -> Modifier.combinedClickable(enabled = enabled, onLongClick = onLongClick, onClick = onClick)
                    else -> Modifier.clickable(enabled = enabled, onClick = onClick)
                },
            )
            .semantics {
                contentDescription = label
                if (!touch) semanticsClick(label = label) { onClick(); true }
            },
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = when {
                danger > 0.5f -> MaterialTheme.colorScheme.onError
                main -> MaterialTheme.colorScheme.onPrimary
                else -> MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = iconTurn },
        )
    }
}

/** Una scelta per allegare dentro il riquadro: icona sopra, nome sotto, come le tessere di Claude. */
@Composable
private fun TrayTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .bouncyPress(0.95f)
            .clip(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.TILE))
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

/**
 * Sopra la barra del "+" (1.532, Antonio scelta A): cosa diventa, come fila di chip. Canvas accende da
 * sola quella giusta; toccandone un'altra si corregge (vince fino a quando si chiude). Niente bolla trasparente sopra
 * la pagina: prima l'anteprima copriva il Calendario e sembrava rotta. Dettando non c'è (si salva appena si lascia).
 */
@Composable
internal fun CaptureDestinationChips(text: String, modifier: Modifier = Modifier) {
    val haptic = rememberHaptic()
    val row = remember(text) { com.platinum20.dashboard.capture.CapturePreview.of(text) }
    val auto = remember(text, row) { row?.let { com.platinum20.dashboard.capture.CaptureDestination.of(it.mode, text) } }
    // Sempre in vista, anche a campo vuoto (2026-12-02, Antonio non trovava più come mettere un evento): toccando
    // "Evento" prima di scrivere, quello che scrivi va in Agenda, e se manca il giorno lo chiede il fumetto.
    run {
        val lit = CaptureComposer.chosen ?: auto
        // In Agenda la chip dice anche il giorno capito ("Evento · Domani"): si vede subito se ha letto bene.
        val day = row?.takeIf { lit == com.platinum20.dashboard.capture.CaptureDestination.CALENDAR && CaptureComposer.chosen == null }
            ?.detail?.substringBefore(" · ")?.takeIf { it.isNotBlank() && !it.startsWith("Scrivi") }
        // I quattro gettoni stanno sempre tutti interi (2026-12-02, foto di Antonio: «Abitudine» tagliato sul bordo):
        // larghi uguali; il giorno capito sta nella riga sotto.
        val asksDay = CaptureComposer.chosen == com.platinum20.dashboard.capture.CaptureDestination.CALENDAR &&
            remember(text) { com.platinum20.dashboard.capture.CaptureWhen.needed(com.platinum20.dashboard.capture.CaptureDestination.CALENDAR, text) }
        androidx.compose.foundation.layout.Column(modifier) {
            androidx.compose.foundation.layout.Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            ) {
                com.platinum20.dashboard.capture.CaptureDestination.entries.forEach { d ->
                    val on = d == lit
                    val label = d.label
                    Box(
                        Modifier
                            .weight(1f)
                            .height(40.dp)
                            .bouncyPress(0.94f)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.card)
                            .then(
                                if (on) Modifier else Modifier.border(
                                    1.dp, MaterialTheme.colorScheme.outlineVariant, androidx.compose.foundation.shape.CircleShape,
                                ),
                            )
                            .clickable {
                                haptic(Haptic.TICK)
                                // Toccando quella già scelta (da Canvas o a mano) si torna all'automatico.
                                CaptureComposer.chosen = if (d == auto || d == CaptureComposer.chosen) null else d
                            }
                            .semantics { contentDescription = if (on) "Diventa: ${d.label}" else "Fallo diventare: ${d.label}" }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            // Sotto, una riga: quando l'ha capito ("In Agenda · Domani · 10:00–11:00"), così i gettoni restano interi;
            // Evento scelto a mano su un testo senza giorno: cosa succede inviando.
            val line = when {
                asksDay -> "Inviando ti chiedo il giorno e l'ora"
                day != null -> "In Agenda · " + row?.detail
                else -> null
            }
            if (line != null) Text(
                line,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp, top = 8.dp),
            )
        }
    }
}
