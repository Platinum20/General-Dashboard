package com.platinum20.dashboard.ui.screens

import androidx.compose.animation.togetherWith
import com.platinum20.dashboard.media.CanvasPlayer
import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.ResumeKind
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import com.platinum20.dashboard.notes.NoteLists
import androidx.compose.material.icons.outlined.Replay
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Link
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Rotate90DegreesCw
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.RemoveDone
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.height
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.notes.NoteVersions
import com.platinum20.dashboard.notes.NotePdf
import com.platinum20.dashboard.notes.NoteAudio
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.filled.PushPin as PushPinFilled
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.platinum20.dashboard.capture.CaptureFeedback
import androidx.compose.material.icons.outlined.AttachFile
import com.platinum20.dashboard.capture.Dictation
import com.platinum20.dashboard.capture.PhotoAttach
import com.platinum20.dashboard.notes.Checklist
import com.platinum20.dashboard.notes.NoteFormat
import com.platinum20.dashboard.notes.NoteLines
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import com.platinum20.dashboard.notes.NotePhotoFiles
import com.platinum20.dashboard.notes.NotePhotos
import com.platinum20.dashboard.notes.NoteText
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.ReceiptReader
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Editor di una nota lunga (1.529, Antonio scelta B di /mnt/project-files/editor-note/): fatto come le altre schede.
 * In alto Indietro e una riga sola (quando o "Salvata ora", voci fatte, foto); il titolo; le foto in fila sotto il titolo (tocca = grande,
 * tieni premuto = fumetto, tieni premuto e trascina = ordine); il testo. In basso "Aggiungi" a sinistra (foto, scatta,
 * detta; tenuto premuto = lo stesso fumetto) e "Altro" a destra. Punti, spunte, titoletti e grassetto stanno solo nella barra
 * sopra la tastiera (1.577). Si salva da sola.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NoteEditorScreen(noteId: Long?, find: String = "", at: String = "", onBack: () -> Unit) {
    val context = LocalContext.current
    NotesStore.init(context)
    com.platinum20.dashboard.notes.NoteSeek.init(context)
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    var id by remember { mutableStateOf(noteId) }
    val first = remember { NoteText.split(noteId?.let { NotesStore.note(it)?.text }.orEmpty()) }
    var title by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(first.first)) }
    var body by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(first.second)) }
    val text = NoteText.join(title.text, body.text)
    var deleted by remember { mutableStateOf(false) }
    val data by NotesStore.data.collectAsStateWithLifecycle()
    val current = id?.let { now -> data.notes.firstOrNull { it.id == now } }
    val pinned = current?.pinned ?: false
    val photos = current?.photos.orEmpty()
    // Bloccata (idea Notion 2): si legge, si spunta e si copia, ma la tastiera non si apre.
    val locked = current?.locked == true
    // I simboli da soli (idea Notion 11): -> diventa →; il tasto indietro subito dopo lo rimette com'era.
    val symbolsOn by com.platinum20.dashboard.settings.AppSettings.noteSymbols.collectAsStateWithLifecycle()
    var lastSymbol by remember { mutableStateOf<com.platinum20.dashboard.notes.NoteAutoSymbols.Done?>(null) }
    fun withSymbols(old: TextFieldValue, v: TextFieldValue): TextFieldValue {
        if (!symbolsOn || old.text == v.text) return v
        val at = v.selection.end
        val undone = lastSymbol?.let { com.platinum20.dashboard.notes.NoteAutoSymbols.undo(it, old.text, v.text, at) }
        lastSymbol = null
        if (undone != null) return TextFieldValue(undone.first, TextRange(undone.second))
        if (!v.selection.collapsed) return v
        val r = com.platinum20.dashboard.notes.NoteAutoSymbols.fix(old.text, v.text, at) ?: return v
        lastSymbol = r.done
        return TextFieldValue(r.text, TextRange(r.cursor))
    }
    // Quando è stata scritta e toccata l'ultima volta, prima di aprirla adesso.
    val opened = remember { noteId?.let { NotesStore.note(it) } }
    var viewer by remember { mutableStateOf<Int?>(null) }
    var arranging by remember { mutableStateOf(false) }
    var bodyFocused by remember { mutableStateOf(false) }
    // La pagina che scorre e cosa se ne vede sullo schermo (1.594): la riga in cui si scrive resta sopra la tastiera.
    val pageScroll = rememberScrollState()
    var viewTop by remember { mutableFloatStateOf(0f) }
    var tappedBelow by remember { mutableIntStateOf(0) }
    var viewBottom by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var barTop by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    val lineRoom = with(androidx.compose.ui.platform.LocalDensity.current) { 24.dp.toPx() }
    val bodyFocus = remember { NoteBodyFocus() }
    // La casella in basso, come Sheets (Antonio 2026-12-15): riga o casella scelta senza tastiera.
    val sheet = remember { NoteSheet() }
    // Il vetro della barra sfoca la nota che le passa sotto (la sorgente è il testo, non la pagina intera: niente giri).
    val editorHaze = remember { dev.chrisbanes.haze.HazeState() }
    val editorBackdrop = remember { Backdrop() }
    BackHandler(enabled = sheet.picked && !sheet.writing) { sheet.clear() }
    // "Cerca nella nota" (1.579): null = chiuso.
    // Aperta da Cerca ovunque (2026-11-23, idea 9): la ricerca nella nota parte già con la parola trovata.
    var finding by remember { mutableStateOf(find.takeIf { it.isNotBlank() }) }
    var findAt by remember { mutableIntStateOf(0) }
    val found = remember(body.text, finding) { finding?.let { NoteLines.matches(body.text, it) }.orEmpty() }
    BackHandler(enabled = finding != null) { finding = null }
    // L'indice dei titoli (1.586): il titolo toccato e un numero che cambia a ogni tocco.
    var reveal by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // Aperta da un link "@" a un titolo (2026-12-08): quel titolo sale in cima.
    LaunchedEffect(at) {
        if (at.isBlank()) return@LaunchedEffect
        // Il testo deve essere già disegnato: prima non si sa dove sta il titolo.
        kotlinx.coroutines.delay(400)
        // Un titolo, o una riga qualsiasi (Copia il link alla riga, 2026-12-15).
        (NoteLines.headings(body.text).firstOrNull { it.second == at }?.first
            ?: NoteLines.parse(body.text).firstOrNull { NoteLines.plainLine(body.text.substring(it.start, it.end)) == at }?.start)
            ?.let { reveal = it to 1 }
    }
    // Le parti chiuse (2026-12-08): restano chiuse alla prossima apertura; «Chiudi tutto» / «Apri tutto» da Altro.
    val foldedStart = remember(noteId) { com.platinum20.dashboard.notes.NoteFolds.get(context, noteId) }
    var foldAll by remember { mutableStateOf<Pair<Boolean, Int>?>(null) }
    val inApp = LocalInAppNav.current
    // "Ricordamelo" sulla riga e il posto della nota (idee 16 e 11, NoteExtrasUi.kt).
    val extras = rememberNoteExtras()

    // Quando è stata salvata l'ultima volta da qui: la riga in alto dice "Salvata ora" (2026-11-24, proposta 8).
    var savedAt by remember { mutableLongStateOf(0L) }
    var justSaved by remember { mutableStateOf(false) }
    // L'ultimo testo salvato da qui: se la nota cambia da fuori (un blocco sincronizzato scritto in un'altra nota,
    // 2026-12-08), tornando qui si ricarica invece di risalvare quello vecchio.
    var lastSaved by remember { mutableStateOf(noteId?.let { NotesStore.note(it)?.text }) }
    fun save(next: String = NoteText.join(title.text, body.text)) {
        lastSaved = next
        val before = id?.let { NotesStore.note(it)?.text }
        id = NotesStore.saveNote(id, next) ?: id
        if (before != next) savedAt = System.currentTimeMillis()
    }
    LaunchedEffect(savedAt) {
        if (savedAt == 0L) return@LaunchedEffect
        justSaved = true
        kotlinx.coroutines.delay(60_000)
        justSaved = false
    }

    // Scrivendo si salva alla prima pausa (2026-11-24, proposta 10), non a ogni lettera: ogni salvataggio riscriveva
    // tutto il file delle note, ridisegnava la pagina intera. Uscendo o andando in un'altra app si salva subito.
    var typedTick by remember { mutableIntStateOf(0) }
    fun typed() { typedTick++ }
    LaunchedEffect(typedTick) {
        if (typedTick == 0) return@LaunchedEffect
        kotlinx.coroutines.delay(SAVE_PAUSE_MS)
        save()
    }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val watch = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP && !deleted) {
                val now = NoteText.join(title.text, body.text)
                NotesStore.saveNote(id, now)?.let { id = it }
                lastSaved = now
            }
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START && !deleted) {
                val stored = id?.let { NotesStore.note(it)?.text }
                val mine = NoteText.join(title.text, body.text)
                if (stored != null && stored != lastSaved && stored != mine) {
                    val (t, b) = NoteText.split(stored)
                    title = TextFieldValue(t)
                    body = TextFieldValue(b, TextRange(body.selection.end.coerceAtMost(b.length)))
                    lastSaved = stored
                }
            }
        }
        lifecycle.addObserver(watch)
        onDispose { lifecycle.removeObserver(watch) }
    }

    fun setText(next: String) {
        val (t, b) = NoteText.split(next)
        title = TextFieldValue(t)
        body = TextFieldValue(b)
        save(next)
    }

    DisposableEffect(Unit) {
        onDispose { if (!deleted) NotesStore.saveNote(id, NoteText.join(title.text, body.text)) }
    }

    // ---- Foto ----
    // Le note con la stessa foto due volte (prima della 1.552 si poteva) tornano con una sola.
    LaunchedEffect(noteId) {
        val nid = noteId ?: return@LaunchedEffect
        val now = NotesStore.note(nid)?.photos.orEmpty()
        if (now.size < 2) return@LaunchedEffect
        val keep = NotePhotos.unique(now, NotePhotoFiles.fingerprints(now))
        if (keep != now) NotesStore.editNotePhotos(nid) { list -> list.filter { it in keep } }
    }
    suspend fun attach(picked: List<String>) {
        // La stessa foto scelta di nuovo non si aggiunge: il suo file copiato si butta.
        val prints = NotePhotoFiles.fingerprints(photos + picked)
        val paths = NotePhotos.unique(photos + picked, prints).filter { it in picked && it !in photos }
        (picked - paths.toSet() - photos.toSet()).forEach { java.io.File(it).delete() }
        if (paths.isEmpty()) return
        val nid = id
        if (nid == null || NotesStore.note(nid) == null) {
            // Nota nuova: nasce con la prima foto (una nota con foto resta anche senza testo).
            val note = NotesStore.addPhotoNote(text, paths.first())
            id = note.id
            if (paths.size > 1) NotesStore.editNotePhotos(note.id) { NotePhotos.add(it, paths.drop(1)) }
        } else {
            NotesStore.editNotePhotos(nid) { NotePhotos.add(it, paths) }
        }
        haptic(Haptic.CONFIRM)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PICK)) { uris ->
        if (uris.isNotEmpty()) scope.launch { attach(uris.mapNotNull { PhotoAttach.keep(context, it) }) }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) scope.launch { PhotoAttach.keep(context, ReceiptReader.photoUri(context))?.let { attach(listOf(it)) } }
    }
    fun pickPhotos() = gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    // ---- Le foto nel testo (1.591): dove c'è il cursore, non solo in cima ----
    val inlinePick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PICK)) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            val paths = uris.mapNotNull { PhotoAttach.keep(context, it) }
            if (paths.isEmpty()) return@launch
            var t = body.text
            var at = body.selection.end.coerceIn(0, t.length)
            paths.forEach { p ->
                val e = NoteLines.insertBlock(t, at, NoteLines.imageLine(p))
                t = e.text
                at = e.start
            }
            body = TextFieldValue(t, TextRange(at))
            save()
            haptic(Haptic.CONFIRM)
        }
    }
    fun pickInline() = inlinePick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    // Un file dentro la nota (idea 9): PDF o altro, copiato fra i file di Canvas, dove c'è il cursore.
    val filePick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val line = com.platinum20.dashboard.notes.NoteFiles.keep(context, uri) ?: run {
                CaptureFeedback.tell(context, "Il file non si legge")
                return@launch
            }
            val e = NoteLines.insertBlock(body.text, body.selection.end.coerceIn(0, body.text.length), line)
            body = TextFieldValue(e.text, TextRange(e.start))
            save()
            haptic(Haptic.CONFIRM)
        }
    }
    fun pickFile() = filePick.launch(arrayOf("*/*"))

    // ---- La copertina (1.590): una foto in cima alla nota ----
    val coverPick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val nid = id
        if (uri != null && nid != null) scope.launch {
            PhotoAttach.keep(context, uri)?.let { path ->
                NotesStore.setNoteCover(nid, path)
                haptic(Haptic.CONFIRM)
            }
        }
    }
    fun pickCover() = coverPick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    fun coverActions(nid: Long, now: String?): Array<BubbleAction> = listOfNotNull(
        act(BubbleGroup.CAMBIA, Icons.Outlined.Image, if (now == null) "Aggiungi una copertina" else "Cambia la copertina", "una foto in cima alla nota") { pickCover() },
        now?.let {
            Slot.remove {
                NotesStore.setNoteCover(nid, null)
                CaptureFeedback.tell(context, "Copertina tolta", Icons.Outlined.Delete, "Annulla") { NotesStore.setNoteCover(nid, it) }
            }
        },
    ).toTypedArray()

    fun removePhoto(path: String) {
        val nid = id ?: return
        val before = NotesStore.note(nid) ?: return
        val index = before.photos.indexOf(path)
        haptic(Haptic.TOGGLE_OFF)
        NotesStore.editNotePhotos(nid) { NotePhotos.remove(it, path) }
        CaptureFeedback.tell(context, "Foto tolta", Icons.Outlined.Delete, "Annulla") {
            // Una nota fatta solo di quella foto è sparita con lei: torna tutta.
            if (NotesStore.note(nid) == null) NotesStore.restoreNote(before)
            else NotesStore.editNotePhotos(nid) { NotePhotos.restore(it, path, index) }
        }
    }
    fun rotatePhoto(path: String) {
        val nid = id ?: return
        scope.launch {
            val turned = NotePhotoFiles.rotate(context, path)
            if (turned == null) CaptureFeedback.tell(context, "Non riesco a girare la foto")
            else NotesStore.editNotePhotos(nid) { NotePhotos.replace(it, path, turned) }
        }
    }
    /** Una foto del testo va fra quelle in cima (2026-11-24): la riga è già tolta dal campo. */
    fun photoToTop(path: String) {
        save()
        val nid = id ?: return
        NotesStore.editNotePhotos(nid) { NotePhotos.add(it, listOf(path)) }
        haptic(Haptic.CONFIRM)
    }
    fun photoActions(path: String, open: Boolean): Array<BubbleAction> {
        val index = photos.indexOf(path)
        val nid = id
        return listOfNotNull(
            if (open) Slot.open { viewer = index.coerceAtLeast(0) } else null,
            if (index > 0 && nid != null) act(BubbleGroup.CAMBIA, Icons.Outlined.Star, "Metti per prima", "diventa la copertina in Agenda") {
                haptic(Haptic.CONFIRM)
                NotesStore.editNotePhotos(nid) { NotePhotos.toFront(it, path) }
            } else null,
            // Dalle foto in cima al testo (2026-11-24, proposta 6): dove sta il cursore, se no in fondo.
            if (nid != null) act(BubbleGroup.CAMBIA, Icons.AutoMirrored.Outlined.Notes, "Metti nel testo", if (bodyFocused) "dove sta il cursore" else "in fondo alla nota") {
                val at = if (bodyFocused) body.selection.end.coerceIn(0, body.text.length) else body.text.length
                val e = NoteLines.insertBlock(body.text, at, NoteLines.imageLine(path))
                body = TextFieldValue(e.text, TextRange(e.start))
                save()
                NotesStore.editNotePhotos(nid) { NotePhotos.remove(it, path) }
                haptic(Haptic.CONFIRM)
            } else null,
            // Testo da una foto (1.588): quello che c'è scritto nella foto va in fondo alla nota.
            act(BubbleGroup.CREA, Icons.Outlined.DocumentScanner, "Copia il testo nella nota", "quello scritto nella foto, in fondo") {
                scope.launch {
                    val rows = PhotoAttach.rows(context, android.net.Uri.fromFile(java.io.File(path)))
                    if (rows.isEmpty()) { CaptureFeedback.tell(context, "Nella foto non ho trovato testo"); return@launch }
                    val add = rows.joinToString("\n")
                    val next = if (body.text.isBlank()) add else body.text.trimEnd('\n') + "\n" + add
                    body = TextFieldValue(next, TextRange(next.length))
                    save()
                    haptic(Haptic.CONFIRM)
                    CaptureFeedback.tell(context, "Testo copiato nella nota", Icons.Outlined.DocumentScanner)
                }
            },
            act(BubbleGroup.CAMBIA, Icons.Outlined.Rotate90DegreesCw, "Ruota", "di un quarto di giro") { rotatePhoto(path) },
            Slot.share { NotePhotoFiles.share(context, "", listOf(path)) },
            Slot.remove { removePhoto(path) },
        ).toTypedArray()
    }

    // ---- Dettatura: il testo va dove c'è il cursore (in fondo alla lista se è una lista) ----
    val dictation = remember { Dictation(context) }
    DisposableEffect(Unit) { onDispose { dictation.cancel() } }
    fun startDictation() {
        haptic(Haptic.TOGGLE_ON)
        dictation.start { heard ->
            if (heard.isNullOrBlank()) return@start
            val (next, cursor) = NoteText.insert(body.text, body.selection.end, heard)
            body = TextFieldValue(next, TextRange(cursor))
            save()
        }
        dictation.lock()
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) startDictation() }
    fun dictate() {
        when {
            dictation.listening -> { haptic(Haptic.TOGGLE_OFF); dictation.release() }
            !dictation.hasPermission() -> micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
            else -> startDictation()
        }
    }

    /** "Tutto fatto": l'ultima voce spuntata. Niente cambia da solo, si possono togliere le fatte. */
    fun allDone() {
        CaptureFeedback.tell(context, "Tutto fatto", Icons.Outlined.TaskAlt, "Togli le fatte") {
            body = TextFieldValue(NoteLines.removeDone(body.text))
            save()
        }
    }

    // ---- Disegno a mano (1.588) ----
    var drawing by remember { mutableStateOf(false) }
    var askPreview by remember { mutableStateOf(false) }
    fun draw() { haptic(Haptic.TICK); drawing = true }

    // ---- Audio nella nota (1.588): la riga-link va sotto la riga del cursore ----
    val recordingSince by NoteAudio.recordingSince.collectAsStateWithLifecycle()
    // Uscendo dalla nota mentre si registra, l'audio resta nella nota invece di perdersi.
    DisposableEffect(Unit) {
        onDispose {
            if (!deleted && NoteAudio.recordingSince.value != null) NoteAudio.stop()?.let { line ->
                val e = NoteText.insertLine(body.text, body.selection.end, line)
                body = TextFieldValue(e.first, TextRange(e.second))
                NotesStore.saveNote(id, NoteText.join(title.text, body.text))
            }
            NoteAudio.cancel(); NoteAudio.stopPlaying()
        }
    }
    fun startRecording() {
        if (NoteAudio.start(context)) haptic(Haptic.TOGGLE_ON) else CaptureFeedback.tell(context, "Il microfono non si apre")
    }
    val recordPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) startRecording() }
    fun record() {
        when {
            recordingSince != null -> {
                haptic(Haptic.TOGGLE_OFF)
                val line = NoteAudio.stop()
                if (line == null) { CaptureFeedback.tell(context, "Audio troppo corto"); return }
                val e = NoteText.insertLine(body.text, body.selection.end, line)
                body = TextFieldValue(e.first, TextRange(e.second))
                save()
            }
            !dictation.hasPermission() -> recordPermission.launch(android.Manifest.permission.RECORD_AUDIO)
            else -> startRecording()
        }
    }

    // ---- PDF (1.588) ----
    fun exportPdf() {
        save()
        scope.launch {
            val file = runCatching { NotePdf.make(context, title.text, body.text, photos) }.getOrNull()
            if (file == null) { CaptureFeedback.tell(context, "Il PDF non si è fatto"); return@launch }
            val saved = NotePdf.saveToDownloads(context, file)
            haptic(Haptic.CONFIRM)
            CaptureFeedback.tell(context, if (saved) "PDF nei Download" else "PDF pronto", Icons.Outlined.PictureAsPdf, "Condividi") {
                runCatching {
                    val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("application/pdf")
                        .putExtra(android.content.Intent.EXTRA_STREAM, uri).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    context.startActivity(android.content.Intent.createChooser(send, title.text.ifBlank { "Nota" }).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }
    }

    // ---- Versioni precedenti (1.588): il testo di quando si è aperta la nota resta come versione se lo si cambia ----
    NoteVersions.init(context)
    val openedText = remember { noteId?.let { NotesStore.note(it)?.text } }
    DisposableEffect(Unit) {
        onDispose {
            val nid = id
            if (nid != null && !deleted && openedText != null && openedText != NoteText.join(title.text, body.text)) NoteVersions.keep(nid, openedText)
        }
    }
    fun versions() {
        val nid = id ?: return
        val list = NoteVersions.of(nid)
        haptic(Haptic.LONG_PRESS)
        if (list.isEmpty()) { CaptureFeedback.tell(context, "Niente versioni vecchie · si tengono quando cambi la nota"); return }
        ActionBubble.show(
            BubbleHead("Versioni precedenti", title.text),
            *list.take(8).map { v ->
                BubbleAction(Icons.Outlined.History, NoteText.moment(v.at, v.at), NoteText.versionLine(v.text, text)) {
                    val before = text
                    setText(v.text)
                    CaptureFeedback.tell(context, "Versione rimessa", Icons.Outlined.History, "Annulla") { setText(before) }
                }
            }.toTypedArray(),
        )
    }

    // ---- Da elenco di brani a Spotify (1.606, idea 18): una playlist coi brani trovati ----
    fun songsToSpotify(songs: List<String>) {
        val name = com.platinum20.dashboard.media.spotify.SpotifyPlaylists.cleanName(title.text.ifBlank { "Dalla nota" })
        CaptureFeedback.tell(context, "Cerco ${songs.size} brani su Spotify…", Icons.AutoMirrored.Outlined.QueueMusic)
        scope.launch {
            val found = com.platinum20.dashboard.media.spotify.SpotifyStore.findTracks(songs)
            val tracks = found.data.orEmpty()
            when {
                found.error != null && tracks.isEmpty() -> CaptureFeedback.tell(context, found.error)
                tracks.isEmpty() -> CaptureFeedback.tell(context, "Niente brani trovati su Spotify")
                else -> com.platinum20.dashboard.media.spotify.SpotifyStore.createPlaylistWith(name, tracks).fold(
                    onSuccess = { made ->
                        haptic(Haptic.CONFIRM)
                        CaptureFeedback.tell(context, "Playlist \"${made.title}\": ${tracks.size} su ${songs.size} brani", Icons.AutoMirrored.Outlined.QueueMusic, "Apri") {
                            inApp?.openRoute(Routes.spotifyItem(made))
                        }
                    },
                    onFailure = { CaptureFeedback.tell(context, it.message ?: "Spotify non risponde, riprova") },
                )
            }
        }
    }

    /**
     * Il + dell'editor (2026-11-24, /mnt/project-files/editor-fluido/): solo quello che si aggiunge, in tre file (foto e
     * voce, blocchi, collega). Lo stesso fumetto dal + in basso e dal + della barra sopra la tastiera.
     */
    fun add() {
        haptic(Haptic.LONG_PRESS)
        val target = RichBar.Target(Unit, { body }, { v -> body = v; save() })
        val entries = slashEntries(target) { pid, name -> openNoteLink(inApp, "${NoteFormat.NOTE_LINK}$pid", name) }
        fun entry(entryId: String, label: String): BubbleChip? = entries.firstOrNull { it.id == entryId }?.let { x ->
            BubbleChip(label, icon = x.icon) {
                x.run(body)
                if (entryId == "collega") scope.launch { kotlinx.coroutines.delay(150); bodyFocus.request() }
            }
        }
        ActionBubble.show(
            BubbleHead("Aggiungi", "nella nota"),
            // Il + fa solo "aggiungi". Sempre tutto, sempre nello stesso ordine (Antonio 2026-12-09: via «Le tue» e «Altre»):
            // quello che scatti o registri, i blocchi per scrivere, gli altri pezzi, poi le cose dell'app e i collegamenti.
            *listOfNotNull(
                choice(
                    "Foto e voce",
                    // Una foto sola: va dove sta il cursore; senza cursore, in cima. Si sposta dal suo fumetto.
                    BubbleChip("Foto", icon = Icons.Outlined.Image) { if (bodyFocused) pickInline() else pickPhotos() },
                    BubbleChip("Scatta", icon = Icons.Outlined.PhotoCamera) { camera.launch(ReceiptReader.photoUri(context)) },
                    BubbleChip("Vocale", icon = Icons.Outlined.GraphicEq) { record() },
                    BubbleChip("Detta", icon = Icons.Outlined.Mic) { dictate() },
                ),
                choice("Blocchi", *listOfNotNull(entry("tabella", "Tabella"), entry("colonne", "Colonne"), entry("bacheca", "Bacheca"), entry("codice", "Codice"), entry("linea", "Linea")).toTypedArray()),
                choice(
                    "Altri pezzi",
                    *listOfNotNull(BubbleChip("File", icon = Icons.Outlined.AttachFile) { pickFile() }, BubbleChip("Disegno", icon = Icons.Outlined.Draw) { draw() }, entry("pulsante", "Pulsante"),
                        // L'anteprima di un sito (2026-12-14): prima solo incollando un indirizzo da solo e Invio.
                        BubbleChip("Anteprima", icon = Icons.Outlined.Link) { haptic(Haptic.TICK); askPreview = true }).toTypedArray(),
                ),
                // Pezzi dell'app dentro la nota: blocchi vivi.
                choice("Dall'app", *listOfNotNull(entry("agenda", "Agenda"), entry("abitudine", "Abitudine"), entry("manca", "Quanto manca")).toTypedArray()),
                choice("Collega", *listOfNotNull(entry("sottonota", "Sotto-nota"), entry("collega", "Un'altra nota")).toTypedArray()),
                // Una Raccolta dentro la nota (idee Notion, 2026-12-08): le etichette più usate, tocco = il blocco con le sue note.
                choice(
                    "Raccolta",
                    *com.platinum20.dashboard.notes.NoteSmart.allTags(NotesStore.data.value)
                        .filter { t -> t !in com.platinum20.dashboard.notes.NoteSmart.tags(body.text) }.take(4).map { t ->
                            BubbleChip("#$t") {
                                val e = NoteLines.insertBlock(body.text, body.selection.end, com.platinum20.dashboard.notes.Collections.blockLine(t))
                                target.set(TextFieldValue(e.text, TextRange(e.start)))
                            }
                        }.toTypedArray(),
                ),
            ).filter { it.chips.isNotEmpty() }.toTypedArray(),
        )
    }

    fun emojiAction(nid: Long, now: String?): BubbleAction = noteEmojiDots(nid, now)

    /**
     * Altro (Antonio 2026-11-24, "troppe opzioni"): 3 righe (Cerca, Ascolta, Archivia), le cose da fare con la nota in
     * una fila di chip, le emoji e i tasti. Copia il testo e il PDF stanno dentro Condividi, che trasforma il fumetto.
     */
    fun more() {
        haptic(Haptic.LONG_PRESS)
        val nid = id?.takeIf { current != null }
        val songs = com.platinum20.dashboard.notes.NoteSpoken.songs(body.text)
        val heads = NoteLines.headings(body.text)
        ActionBubble.show(
            BubbleHead("Nota", listOfNotNull(current?.emoji, title.text.ifBlank { "Nuova nota" }).joinToString(" ")),
            *listOfNotNull(
                if (body.text.isBlank()) null else act(BubbleGroup.VAI, Icons.Outlined.Search, "Cerca nella nota", "le parole trovate si colorano") {
                    findAt = 0
                    finding = ""
                },
                if (body.text.isBlank()) null else act(BubbleGroup.METTI, Icons.Outlined.Headphones, "Ascolta", "te la legge la voce delle news") {
                    save()
                    val script = com.platinum20.dashboard.notes.NoteSpoken.script(title.text, body.text)
                    com.platinum20.dashboard.news.Readings.listen(
                        context, com.platinum20.dashboard.news.ReadingKind.NOTE, script, title = title.text.ifBlank { "Nota" },
                        labels = script.map(com.platinum20.dashboard.news.RecapReader::chapterLabel),
                    )
                },
                // Quello che si fa con la nota: nomi che si spiegano da soli, quindi chip invece di righe.
                listOfNotNull(
                    nid?.let { BubbleChip("Copertina") { pickCover() } },
                    id?.takeIf { NoteVersions.of(it).isNotEmpty() }?.let { BubbleChip("Versioni") { versions() } },
                    if (text.isBlank()) null else BubbleChip("Duplica") {
                        save()
                        val copy = NoteText.join(NoteText.copyTitle(title.text), NoteLines.uncheckAll(body.text))
                        NotesStore.saveNote(null, copy)?.let { made ->
                            current?.emoji?.let { NotesStore.setNoteEmoji(made, it) }
                            inApp?.openRoute(Routes.noteEdit(made))
                        }
                    },
                    current?.let { n -> BubbleChip("Info") { save(); NotesStore.note(n.id)?.let { showNoteInfo(it) } } },
                    current?.takeIf { text.isNotBlank() }?.let { n -> BubbleChip("Rifalla") { save(); NotesStore.note(n.id)?.let { showNoteRemake(context, it) } } },
                ).takeIf { it.isNotEmpty() }?.let { choice("Con la nota", *it.toTypedArray()) },
                songs.takeIf { it.isNotEmpty() }?.let { list ->
                    act(BubbleGroup.CREA, Icons.AutoMirrored.Outlined.QueueMusic, "Playlist su Spotify", "con i ${list.size} brani scritti nella nota") { songsToSpotify(list) }
                },
                // Le parti che si chiudono (2026-12-08): titoli e voci con sotto-voci, tutte insieme.
                NoteLines.foldKeys(body.text).takeIf { it.isNotEmpty() }?.let {
                    choice(
                        "Parti",
                        BubbleChip("Chiudi tutto", icon = Icons.Outlined.UnfoldLess) { haptic(Haptic.TICK); foldAll = true to ((foldAll?.second ?: 0) + 1) },
                        BubbleChip("Apri tutto", icon = Icons.Outlined.UnfoldMore) { haptic(Haptic.TICK); foldAll = false to ((foldAll?.second ?: 0) + 1) },
                    )
                },
                // L'indice dei titoli (proposta 8): era una fila di chip sopra il testo.
                heads.takeIf { it.size >= 2 }?.let { list ->
                    choice("Vai a un titolo", *list.take(8).map { (at, name) ->
                        BubbleChip(name.take(18)) { haptic(Haptic.TICK); reveal = at to ((reveal?.second ?: 0) + 1) }
                    }.toTypedArray())
                },
                nid?.let { n ->
                    if (current?.archivedAt == null) act(BubbleGroup.METTI, Icons.Outlined.Archive, "Archivia", "esce dalla card, resta nell'archivio") {
                        NotesStore.toggleNoteArchive(n)
                        CaptureFeedback.tell(context, "Archiviata", Icons.Outlined.Archive, "Annulla") { NotesStore.toggleNoteArchive(n) }
                    } else act(BubbleGroup.METTI, Icons.Outlined.Unarchive, "Rimetti in Appunti", "torna nella card della Home") { NotesStore.toggleNoteArchive(n) }
                },
                current?.let { n -> noteLockAction(context, n) },
                nid?.let { emojiAction(it, current?.emoji) },
                // Barra: Fissa · Condividi · Elimina.
                nid?.let { n ->
                    Slot.pin(pinned) {
                        haptic(if (pinned) Haptic.TOGGLE_OFF else Haptic.TOGGLE_ON)
                        NotesStore.togglePin(n)
                    }
                },
                // Condividi diventa Copia il testo · Salva come PDF · Manda a… (Antonio 2026-11-24).
                // Le spunte escono come ☐ / ☑, i titoletti senza segni (ShareTexts.note, Antonio 2026-11-26).
                if (text.isBlank() && photos.isEmpty()) null else com.platinum20.dashboard.share.ShareTexts.note(text).let { out ->
                    Slot.share(
                        copy = if (out.isBlank()) null else { { Clip.copy(context, "Nota", out, "Testo copiato") } },
                        copyDetail = com.platinum20.dashboard.share.ShareTexts.preview(out),
                        pdf = { exportPdf() },
                        pdfDetail = if (photos.isEmpty()) "nei Download, da mandare o stampare" else "con le foto, nei Download",
                        sendDetail = when (photos.size) { 0 -> "WhatsApp, Gmail e le altre app"; 1 -> "il testo e la foto"; else -> "il testo e le ${photos.size} foto" },
                    ) { NotePhotoFiles.share(context, out, photos) }
                },
                Slot.delete(also = DetailMarks.alsoLine(photos.size, DetailMarks.audioCount(text))) {
                    deleted = true
                    id?.let { n ->
                        NotesStore.note(n)?.let(DeletedNote::put)
                        NotesStore.trashNote(n)
                    }
                    onBack()
                },
            ).toTypedArray(),
        )
    }

    /**
     * I pannelli della barra unica (2026-12-15, al posto della tastiera): + (tutto quello che si aggiunge, era il vecchio +),
     * Trasforma in (il tipo della riga scelta) e Nota (era il vecchio Altro). Ogni voce fa subito la cosa e chiude il pannello;
     * quelle che scelgono qualcosa aprono il loro fumetto di sempre.
     */
    fun panelSections(panel: BarPanel, close: () -> Unit): List<PanelSection> {
        val target = RichBar.Target(Unit, { body }, { v -> body = v; save() })
        val entries = slashEntries(target) { pid, name -> openNoteLink(inApp, "${NoteFormat.NOTE_LINK}$pid", name) }
        fun key(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean = false, danger: Boolean = false, run: () -> Unit) =
            BarKey(icon, label, on = on, danger = danger) { haptic(Haptic.TICK); close(); run() }
        fun entry(entryId: String, label: String): BarKey? = entries.firstOrNull { it.id == entryId }?.let { x ->
            key(x.icon, label) {
                x.run(body)
                // Dopo un pezzo nuovo si scrive subito sotto, nella casella (anche dopo Colonne o Tabella: le loro caselle
                // si toccano dopo).
                scope.launch { kotlinx.coroutines.delay(150); if (!locked) { sheet.pickLine(); sheet.write() } }
            }
        }
        val nid = id?.takeIf { current != null }
        return when (panel) {
            BarPanel.ADD -> {
                val tags = com.platinum20.dashboard.notes.NoteSmart.allTags(data).filter { it !in com.platinum20.dashboard.notes.NoteSmart.tags(body.text) }
                listOf(
                    PanelSection("Foto e voce", listOf(
                        // Una foto sola: va nella riga scelta; senza una riga scelta, in cima. Si sposta dal suo fumetto.
                        key(Icons.Outlined.Image, "Foto") { if (sheet.line || bodyFocused) pickInline() else pickPhotos() },
                        key(Icons.Outlined.PhotoCamera, "Scatta") { camera.launch(ReceiptReader.photoUri(context)) },
                        key(Icons.Outlined.Draw, "Disegno") { draw() },
                        key(Icons.Outlined.AttachFile, "File") { pickFile() },
                        key(Icons.Outlined.GraphicEq, "Vocale") { record() },
                        key(Icons.Outlined.Mic, "Detta") { dictate() },
                    )),
                    PanelSection("Blocchi", listOfNotNull(
                        entry("tabella", "Tabella"), entry("colonne", "Colonne"), entry("bacheca", "Bacheca"), entry("codice", "Codice"),
                        entry("linea", "Linea"), entry("pulsante", "Pulsante"),
                        key(Icons.Outlined.Link, "Anteprima di un sito") { askPreview = true },
                    )),
                    PanelSection("Dall'app", listOfNotNull(entry("agenda", "Agenda del giorno"), entry("abitudine", "Abitudine"), entry("manca", "Quanto manca"))),
                    PanelSection("Collega", listOfNotNull(entry("sottonota", "Sotto-nota"), entry("collega", "Un'altra nota"))),
                    // Una Raccolta dentro la nota: le etichette che non ci sono ancora.
                    PanelSection("Raccolta", tags.take(8).map { t ->
                        key(Icons.Outlined.Tag, "#$t") {
                            val e = NoteLines.insertBlock(body.text, body.selection.end, com.platinum20.dashboard.notes.Collections.blockLine(t))
                            target.set(TextFieldValue(e.text, TextRange(e.start)))
                        }
                    }),
                )
            }
            BarPanel.TRASFORMA -> {
                val line = NoteLines.lineAt(body.text, body.selection.end.coerceIn(0, body.text.length))
                fun kind(k: NoteLines.Kind, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) = key(icon, label, on = line.kind == k) {
                    (sheet.target ?: target).let { t ->
                        val now = t.value()
                        val e = NoteLines.renumber(NoteLines.setKind(now.text, now.selection.min, now.selection.max, k))
                        t.set(TextFieldValue(e.text, TextRange(e.start, e.end)))
                    }
                }
                if (line.isBlock) emptyList() else listOf(
                    PanelSection("Trasforma in", transformKeys { k, icon, label -> kind(k, icon, label) } + listOf(
                        // La riga diventa una pagina dentro questa nota.
                        key(Icons.Outlined.Description, "Sotto-nota") {
                            val t = sheet.target ?: target
                            val now = t.value()
                            val l = NoteLines.lineAt(now.text, now.selection.end.coerceIn(0, now.text.length))
                            if (l.end > l.contentStart) {
                                t.set(TextFieldValue(now.text, TextRange(l.contentStart, l.end)))
                                selectionToSubNote(context, t)
                            }
                        },
                    )),
                )
            }
            BarPanel.NOTA -> {
                val songs = com.platinum20.dashboard.notes.NoteSpoken.songs(body.text)
                val out = if (text.isBlank() && photos.isEmpty()) "" else com.platinum20.dashboard.share.ShareTexts.note(text)
                val heads = NoteLines.headings(body.text)
                listOf(
                    PanelSection("La nota", listOfNotNull(
                        if (body.text.isBlank()) null else key(Icons.Outlined.Search, "Cerca nella nota") { findAt = 0; finding = "" },
                        if (text.isBlank() && photos.isEmpty()) null else key(Icons.Outlined.Share, "Condividi") {
                            // Lo stesso fumetto di Condividi di sempre: PDF, Copia, Manda a…
                            ActionBubble.show(
                                BubbleHead("Condividi", title.text.ifBlank { "Nota" }),
                                *shareRows(
                                    copy = if (out.isBlank()) null else { { Clip.copy(context, "Nota", out, "Testo copiato") } },
                                    copyTitle = "Copia il testo",
                                    copyDetail = com.platinum20.dashboard.share.ShareTexts.preview(out),
                                    pdf = { exportPdf() },
                                    send = { NotePhotoFiles.share(context, out, photos) },
                                    pdfDetail = if (photos.isEmpty()) "nei Download, da mandare o stampare" else "con le foto, nei Download",
                                    sendDetail = when (photos.size) { 0 -> "WhatsApp, Gmail e le altre app"; 1 -> "il testo e la foto"; else -> "il testo e le ${photos.size} foto" },
                                ).toTypedArray(),
                            )
                        },
                        nid?.let { n ->
                            key(if (pinned) Icons.Filled.PushPinFilled else Icons.Outlined.PushPin, if (pinned) "Fissata in cima" else "Fissa in cima", on = pinned) {
                                haptic(if (pinned) Haptic.TOGGLE_OFF else Haptic.TOGGLE_ON)
                                NotesStore.togglePin(n)
                            }
                        },
                        if (body.text.isBlank()) null else key(Icons.Outlined.Headphones, "Ascolta") {
                            save()
                            val script = com.platinum20.dashboard.notes.NoteSpoken.script(title.text, body.text)
                            // Dalla coda unica, come l'Ascolta di Altro: la lettura finisce in Riprendi.
                            com.platinum20.dashboard.news.Readings.listen(
                                context, com.platinum20.dashboard.news.ReadingKind.NOTE, script, title = title.text.ifBlank { "Nota" },
                                labels = script.map(com.platinum20.dashboard.news.RecapReader::chapterLabel),
                            )
                        },
                        if (text.isBlank()) null else key(Icons.Outlined.FileCopy, "Duplica") {
                            save()
                            val copy = NoteText.join(NoteText.copyTitle(title.text), NoteLines.uncheckAll(body.text))
                            NotesStore.saveNote(null, copy)?.let { made ->
                                current?.emoji?.let { NotesStore.setNoteEmoji(made, it) }
                                inApp?.openRoute(Routes.noteEdit(made))
                            }
                        },
                        nid?.let { key(Icons.Outlined.AddPhotoAlternate, "Copertina") { pickCover() } },
                        nid?.let { n -> key(Icons.Outlined.EmojiEmotions, "Simbolo") { ActionBubble.show(BubbleHead("Simbolo della nota", title.text), emojiAction(n, current?.emoji)) } },
                        current?.let { n -> key(Icons.Outlined.Lock, "Blocca") { sheet.clear(); noteLockAction(context, n).onClick() } },
                        current?.takeIf { text.isNotBlank() }?.let { n -> key(Icons.Outlined.Replay, "Rifalla") { save(); NotesStore.note(n.id)?.let { showNoteRemake(context, it) } } },
                        id?.takeIf { NoteVersions.of(it).isNotEmpty() }?.let { key(Icons.Outlined.History, "Versioni") { versions() } },
                        current?.let { n -> key(Icons.Outlined.Info, "Info") { save(); NotesStore.note(n.id)?.let { showNoteInfo(it) } } },
                        songs.takeIf { it.isNotEmpty() }?.let { list -> key(Icons.AutoMirrored.Outlined.QueueMusic, "Playlist su Spotify") { songsToSpotify(list) } },
                        if (NoteLines.foldKeys(body.text).isEmpty()) null else key(Icons.Outlined.UnfoldLess, "Chiudi tutto") { foldAll = true to ((foldAll?.second ?: 0) + 1) },
                        if (NoteLines.foldKeys(body.text).isEmpty()) null else key(Icons.Outlined.UnfoldMore, "Apri tutto") { foldAll = false to ((foldAll?.second ?: 0) + 1) },
                        nid?.let { n ->
                            if (current?.archivedAt == null) key(Icons.Outlined.Archive, "Archivia") {
                                NotesStore.toggleNoteArchive(n)
                                CaptureFeedback.tell(context, "Archiviata", Icons.Outlined.Archive, "Annulla") { NotesStore.toggleNoteArchive(n) }
                            } else key(Icons.Outlined.Unarchive, "Rimetti in Appunti") { NotesStore.toggleNoteArchive(n) }
                        },
                        // Ultima e rossa, come nei fumetti: va nel Cestino per 30 giorni.
                        key(Icons.Outlined.Delete, "Elimina", danger = true) {
                            deleted = true
                            id?.let { n ->
                                NotesStore.note(n)?.let(DeletedNote::put)
                                NotesStore.trashNote(n)
                            }
                            onBack()
                        },
                    )),
                    PanelSection("Vai a un titolo", if (heads.size < 2) emptyList() else heads.take(12).map { (at, name) ->
                        key(Icons.Outlined.Title, name) { reveal = at to ((reveal?.second ?: 0) + 1) }
                    }),
                )
            }
        }
    }

    val slashExtras = listOf(
        SlashItem(Icons.Outlined.Image, "Foto", "dove c'è il cursore") { pickInline() },
        SlashItem(Icons.Outlined.PhotoCamera, "Scatta", "con la fotocamera") { camera.launch(ReceiptReader.photoUri(context)) },
        SlashItem(Icons.Outlined.Mic, "Detta", "dove c'è il cursore") { dictate() },
        SlashItem(Icons.Outlined.Draw, "Disegno", "a mano") { draw() },
        SlashItem(Icons.Outlined.GraphicEq, "Vocale", "registra") { record() },
    )
    // Ricordamelo sulla voce tenuta premuta (2026-11-24, era in Altro).
    val lineMore: (String, Int) -> List<BubbleAction> = { t, at -> listOf(extras.remindChoice({ save(); id }, title.text, t, at, id)) }
    // «Ricordamelo» della lista "@" (2026-12-15): la riga del cursore domani alle 9, con il link a questa nota.
    DisposableEffect(Unit) {
        RichBar.remindLine = { line ->
            save()
            id?.let { extras.remind(it, title.text, line, com.platinum20.dashboard.notes.LineReminder.tomorrowMorning(java.time.LocalDateTime.now())) }
        }
        onDispose { RichBar.remindLine = null }
    }
    val keyboardCtl = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusCtl = androidx.compose.ui.platform.LocalFocusManager.current

    val meta = when {
        dictation.listening -> dictation.partial.ifBlank { "Ti ascolto…" }
        recordingSince != null -> "Registro l'audio… tocca Ferma"
        arranging -> "Trascina per cambiare l'ordine"
        else -> listOfNotNull(
            when {
                justSaved -> "Salvata ora"
                current != null -> NoteText.moment(current.createdAt, current.updatedAt)
                opened != null -> NoteText.moment(opened.createdAt, opened.updatedAt)
                else -> "Nuova nota"
            },
            if (pinned) "fissata" else null,
            if (locked) "bloccata" else null,
            current?.remake?.let { "si rifà " + it.label },
            // Di chi sono gli appunti, da dove viene la nota e quante versioni vecchie ha (versione 5: R3-23, 98, 79).
            com.platinum20.dashboard.notes.NoteOrigin.about((current ?: opened)?.about),
            com.platinum20.dashboard.notes.NoteOrigin.from(text),
            (current ?: opened)?.id?.let { com.platinum20.dashboard.notes.NoteOrigin.versions(com.platinum20.dashboard.notes.NoteVersions.of(it).size) },
            // Il conteggio delle parole non serve (proposta 8): resta solo quante voci sono fatte.
            Checklist.progressLabel(text),
            NotePhotos.label(photos.size),
        ).joinToString(" · ")
    }

    Box(Modifier.fillMaxSize()) {
        androidx.compose.runtime.CompositionLocalProvider(LocalNoteSheet provides (if (locked) null else sheet)) {
        Scaffold(
            modifier = Modifier.pageFloor(), containerColor = androidx.compose.ui.graphics.Color.Transparent,
            topBar = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 4.dp, end = 24.dp, top = 4.dp),
                ) {
                    // Col nome della pagina dove si torna; mentre si cerca nella nota la casella prende il posto.
                    if (finding != null) IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = Says.BACK)
                    }
                    finding?.let { query ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)) {
                            CanvasSearchField(
                                value = query,
                                onValueChange = { finding = it; findAt = 0 },
                                placeholder = "Cerca nella nota",
                                trailing = {
                                    if (query.isNotBlank()) Text(
                                        if (found.isEmpty()) "nessuna" else "${findAt + 1} di ${found.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                modifier = Modifier.weight(1f).autoFocus(),
                            )
                            Spacer(Modifier.size(6.dp))
                            RoundIconButton(Icons.Outlined.KeyboardArrowUp, "Quella prima") {
                                if (found.isNotEmpty()) { haptic(Haptic.TICK); findAt = (findAt - 1 + found.size) % found.size }
                            }
                            RoundIconButton(Icons.Outlined.KeyboardArrowDown, "Quella dopo") {
                                if (found.isNotEmpty()) { haptic(Haptic.TICK); findAt = (findAt + 1) % found.size }
                            }
                            RoundIconButton(Icons.Outlined.Close, "Chiudi la ricerca") { finding = null }
                        }
                    }
                    // La riga sopra il titolo, come nelle altre schede; mentre detti dice quello che sta capendo.
                    // "Salvata ora" entra dal basso e quella di prima esce in alto (2026-11-24, proposta 4); mentre detti il
                    // testo cambia sul posto, senza movimento a ogni parola.
                    val metaKey = when { dictation.listening -> "detta"; recordingSince != null -> "registra"; arranging -> "ordine"; justSaved -> "salvata"; else -> "nota" }
                    // La riga sta a destra sulla riga della freccia (Antonio 2 dic), come nelle altre pagine.
                    if (finding == null) Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    ) {
                    BackArrow(onBack)
                    androidx.compose.animation.AnimatedContent(
                        targetState = metaKey to meta.uppercase(),
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                        contentAlignment = Alignment.CenterEnd,
                        contentKey = { it.first },
                        transitionSpec = {
                            (androidx.compose.animation.fadeIn(Motion.settle()) + androidx.compose.animation.slideInVertically(Motion.settle()) { it / 2 }) togetherWith
                                (androidx.compose.animation.fadeOut(Motion.settle()) + androidx.compose.animation.slideOutVertically(Motion.settle()) { -it / 2 })
                        },
                        label = "meta",
                    ) { (_, line) ->
                        Text(
                            line,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (dictation.listening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    }
                }
            },
            bottomBar = {
                val place = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .miniPlayerFloor()
                    // Il bordo alto della barra (sopra la tastiera): sotto lì il testo non si vede (1.594).
                    .onGloballyPositioned { barTop = it.boundsInRoot().top }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                // Mentre si scrive, al posto dei due tasti: la barra delle righe (1.555). Si scambiano sfumando, e il + resta
                // quasi nello stesso punto: diventa il primo tasto della barra (2026-11-24, proposta 3).
                // La barra unica (2026-12-15): sempre lì, con sopra la casella della riga o della casella scelta. Mentre
                // registri o detti, o con la nota bloccata, al suo posto il tasto per fermare o sbloccare.
                androidx.compose.foundation.layout.Column(place) {
                    if (locked || recordingSince != null || dictation.listening) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        if (recordingSince != null) {
                            HoldRoundButton(Icons.Outlined.Stop, "Ferma", tint = MaterialTheme.colorScheme.primary, onClick = { record() })
                        } else if (dictation.listening) {
                            HoldRoundButton(Icons.Outlined.Stop, "Ferma", tint = MaterialTheme.colorScheme.primary, onClick = { dictate() })
                        } else {
                            // Bloccata: il lucchetto, un tocco la sblocca.
                            HoldRoundButton(Icons.Outlined.Lock, "Sblocca", onClick = { haptic(Haptic.TOGGLE_OFF); current?.let { NotesStore.setNoteLocked(it.id, false) } })
                        }
                        Text(
                            if (dictation.listening || recordingSince != null) "Ferma" else "Bloccata · tocca per sbloccare",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        RoundIconButton(Icons.Outlined.MoreHoriz, "Altro") { more() }
                    } else androidx.compose.runtime.CompositionLocalProvider(LocalHazeState provides editorHaze, LocalBackdrop provides editorBackdrop) {
                        NoteBar(
                            fallback = sheet.target,
                            panelFor = { p, close -> panelSections(p, close) },
                            onKeyboard = { open ->
                                if (open) {
                                    // Senza una riga scelta: quella dove sta il cursore (in una nota nuova, la prima).
                                    if (!sheet.picked) sheet.pickLine()
                                    sheet.write()
                                } else {
                                    keyboardCtl?.hide()
                                    focusCtl.clearFocus()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (sheet.picked && !locked) NoteSheetBox(
                                sheet = sheet,
                                body = body,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified),
                                slashExtras = slashExtras,
                                lineMore = lineMore,
                                modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 4.dp),
                            )
                        }
                    }
                }
            },
        ) { inner ->
            @OptIn(ExperimentalLayoutApi::class)
            val imeOpen = WindowInsets.isImeVisible
            val bodyStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified)
            val titleStyle = MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            Column(
                Modifier
                    .fillMaxSize()
                    // La pagina arriva fino in fondo, sotto la barra: il vetro della barra deve vedere il testo e l'alone
                    // dietro di sé (Antonio 2026-12-15: «c'è tipo uno sfondo che copre tutto»). Lo spazio della barra
                    // diventa margine dentro lo scorrimento, così l'ultima riga sale sopra la barra.
                    .padding(top = inner.calculateTopPadding())
                    .onGloballyPositioned { it.boundsInRoot().let { b -> viewTop = b.top; viewBottom = b.bottom } }
                    .glassSource(editorHaze, editorBackdrop)
                    // L'alone della pagina dentro la sorgente del vetro (lo stesso, in coordinate dello schermo).
                    .pageFloor()
                    .hideSheetOnDrag(sheet) { keyboardCtl?.hide(); focusCtl.clearFocus() }
                    .verticalScroll(pageScroll)
                    .padding(top = 12.dp, bottom = 12.dp + inner.calculateBottomPadding()),
            ) {
                // La copertina (1.590): in cima, larga quanto la pagina; tocco o tieni premuto = cambiala o toglila.
                current?.cover?.let { path ->
                    coil3.compose.AsyncImage(
                        model = java.io.File(path),
                        contentDescription = "Copertina",
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 14.dp)
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.CARD))
                            .combinedClickable(
                                onLongClick = { id?.let { nid -> haptic(Haptic.LONG_PRESS); ActionBubble.show(BubbleHead("Copertina"), *coverActions(nid, path)) } },
                            ) { id?.let { nid -> haptic(Haptic.TICK); ActionBubble.show(BubbleHead("Copertina"), *coverActions(nid, path)) } },
                    )
                }
                var titleBase by remember { mutableStateOf<Float?>(null) }
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.Top) {
                    // L'emoji della nota: a sinistra del titolo, sulla stessa riga; tocco o tieni premuto = cambiala.
                    current?.emoji?.let { e ->
                        // Il simbolo al centro delle lettere della prima riga del titolo, non sulla sua linea di base.
                        val glyphBox = with(LocalDensity.current) {
                            val fontPx = titleStyle.fontSize.toPx()
                            (2f * ((titleBase ?: fontPx * 1.1f) - fontPx * 0.36f)).coerceAtLeast(fontPx).toDp()
                        }
                        // Il colore scelto per la nota (Antonio 2026-12-15) anche sul suo simbolo.
                        val itemColors by com.platinum20.dashboard.notes.ItemColors.colors.collectAsState()
                        val symbolTint = id?.let { itemColors[com.platinum20.dashboard.notes.ItemColors.note(it)] }?.let { androidx.compose.ui.graphics.Color(it) }
                        SymbolGlyph(
                            e,
                            size = 24.sp,
                            color = symbolTint ?: MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .size(width = 30.dp, height = glyphBox)
                                .combinedClickable(
                                    onClickLabel = "Cambia il simbolo",
                                    onLongClick = { id?.let { nid -> haptic(Haptic.LONG_PRESS); ActionBubble.show(BubbleHead("Simbolo della nota", title.text), emojiAction(nid, e)) } },
                                ) { id?.let { nid -> haptic(Haptic.TICK); ActionBubble.show(BubbleHead("Simbolo della nota", title.text), emojiAction(nid, e)) } },
                        )
                    }
                    BasicTextField(
                        value = title,
                        readOnly = locked,
                        onValueChange = { typedValue ->
                            val v = withSymbols(title, typedValue)
                            // Invio (o un testo incollato su più righe) nel titolo: il resto scende nel testo.
                            val cut = v.text.indexOf('\n')
                            if (cut < 0) {
                                title = v
                            } else {
                                val rest = v.text.substring(cut + 1)
                                title = TextFieldValue(v.text.substring(0, cut))
                                val joined = if (body.text.isEmpty()) rest else rest + "\n" + body.text
                                body = TextFieldValue(joined, TextRange(rest.length))
                                // Si continua a scrivere nella casella, sulla prima riga del testo.
                                if (!locked) { sheet.pickLine(); sheet.write() } else bodyFocus.request()
                            }
                            // Salva alla prima pausa: niente perso se l'app viene chiusa (si salva anche uscendo).
                            if (cut < 0) typed() else save()
                        },
                        textStyle = titleStyle,
                        onTextLayout = { if (it.lineCount > 0) titleBase = it.getLineBaseline(0) },
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        decorationBox = { field ->
                            Box {
                                if (title.text.isEmpty()) Text("Titolo", style = titleStyle, color = faint)
                                field()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { if (it.isFocused) sheet.clear() }
                            .testTag("noteTitle")
                            .autoFocus(enabled = noteId == null),
                    )
                }
                // In una Raccolta (idee Notion): l'etichetta, lo stato e la data sotto il titolo.
                CollectionProps(id, Modifier.padding(top = 8.dp))
                // A che punto sei (idea Notion 19): con delle spunte, la linea sotto il titolo si riempie.
                com.platinum20.dashboard.notes.Checklist.progress(text)?.let { (doneCount, total) ->
                    NoteProgressLine(doneCount, total, Modifier.padding(start = 24.dp, end = 24.dp, top = 10.dp))
                }
                if (photos.isNotEmpty()) {
                    Spacer(Modifier.size(14.dp))
                    PhotoStrip(
                        photos = photos,
                        onOpen = { viewer = it },
                        onMenu = { path -> haptic(Haptic.LONG_PRESS); ActionBubble.show(BubbleHead("Foto"), *photoActions(path, open = true)) },
                        onMove = { from, to -> id?.let { nid -> NotesStore.editNotePhotos(nid) { NotePhotos.move(it, from, to) } } },
                        onArranging = { arranging = it },
                        onAdd = { haptic(Haptic.TICK); pickPhotos() },
                        onAddMenu = { add() },
                    )
                }
                Spacer(Modifier.size(12.dp))
                // "Detta qui" nel menu del testo tolto (Antonio 2026-11-24): "Detta" del + scrive già dove sta il cursore.
                // L'editor a pezzi (2026-12-09): testo e blocchi separati, ognuno disegnato per davvero.
                NoteBody(
                    value = body,
                    focus = bodyFocus,
                    onValueChange = { typedValue ->
                        val v = withSymbols(body, typedValue)
                        val changed = v.text != body.text
                        body = v
                        if (changed) typed()
                    },
                    readOnly = locked,
                    tapParts = locked,
                    textStyle = bodyStyle,
                    placeholder = "Scrivi qui…",
                    onFocusChange = { bodyFocused = it },
                    keepInView = { top, bottom, mode ->
                        pageScroll.keepLine(scope, top, bottom, mode, viewTop, minOf(viewBottom, barTop - RichBar.floatPx), lineRoom)
                    },
                    tappedBelow = tappedBelow,
                    sendToTodo = true,
                    noteId = id,
                    lineMore = lineMore,
                    onAdd = { add() },
                    onPhotoToTop = { path -> photoToTop(path) },
                    lineHandle = !locked,
                    onAllDone = { allDone() },
                    find = finding,
                    findAt = findAt.coerceAtMost((found.size - 1).coerceAtLeast(0)),
                    revealAt = reveal,
                    foldedStart = foldedStart,
                    onFolded = { f -> com.platinum20.dashboard.notes.NoteFolds.set(context, id, f) },
                    foldAll = foldAll,
                    slashExtras = slashExtras,
                    // Spostando una riga col dito vicino al bordo, la pagina scorre (più veloce più sei vicino).
                    edgeScroll = { y ->
                        val zone = lineRoom * 3
                        val bottom = minOf(viewBottom, barTop)
                        val d = when {
                            y > bottom - zone -> (y - (bottom - zone)) / zone * 22f
                            y < viewTop + zone -> -((viewTop + zone) - y) / zone * 22f
                            else -> 0f
                        }
                        if (d != 0f) pageScroll.dispatchRawDelta(d)
                    },
                    // Con la tastiera aperta niente altezza minima: se no la pagina scorre per mostrarla tutta e titolo e foto
                    // finiscono fuori dallo schermo (1.559).
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .testTag("noteBody"),
                )
                // Una nota nuova e vuota (idea Notion 5): sotto il cursore si può partire da un modello.
                if (current == null && text.isEmpty() && photos.isEmpty()) {
                    NoteTemplateStrip(data.notes, Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) { t ->
                        haptic(Haptic.TICK)
                        val (t0, b0) = com.platinum20.dashboard.notes.NoteTemplates.start(t)
                        title = TextFieldValue(t0, TextRange(t0.length))
                        body = TextFieldValue(b0)
                        save(NoteText.join(t0, b0))
                    }
                }
                // L'indice delle sotto-note (2026-12-08): in fondo, solo se ce ne sono; scrivendo no.
                if (!imeOpen) SubNotesIndex(body.text, Modifier.padding(start = 12.dp, end = 12.dp, top = 16.dp))
                // Tocco sotto l'ultima riga (1.586): il cursore va in fondo e, se l'ultima riga è una voce, ne apre una nuova.
                // Con la tastiera aperta lo spazio è più basso: se no la pagina scorre e titolo e foto escono (1.559).
                Box(
                    Modifier
                        .fillMaxWidth()
                        // Scrivendo (1.591) sotto c'è tanto spazio vuoto: la riga può salire in alto, mai sotto la tastiera.
                        .height(if (imeOpen && bodyFocused) (LocalConfiguration.current.screenHeightDp * 0.6f).dp else if (imeOpen) 120.dp else 320.dp)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = !locked) {
                            val e = NoteLines.tapBelow(body.text)
                            val changed = e.text != body.text
                            body = TextFieldValue(e.text, TextRange(e.start))
                            if (changed) save()
                            tappedBelow++
                            // Come Sheets: l'ultima riga diventa quella della casella, senza tastiera (se scrivevi, resta).
                            if (!locked) { val was = sheet.writing || bodyFocused || imeOpen; sheet.pickLine(); if (was) sheet.write() } else bodyFocus.request()
                        },
                )
            }
        }
        }

        if (askPreview) {
            BoardTextDialog(
                title = "Anteprima di un sito",
                start = "",
                hint = "L'indirizzo, per esempio canvas.it",
                onDone = { t ->
                    askPreview = false
                    NoteFormat.webUrl(t)?.let { url ->
                        val e = NoteLines.insertBlock(body.text, body.selection.end, NoteLines.bookmarkLine(url))
                        body = TextFieldValue(e.text, TextRange(e.start))
                        save()
                    }
                },
                onDismiss = { askPreview = false },
            )
        }
        // Le foto a tutto schermo, sopra l'editor: di lato fra le foto, giù per chiudere.
        if (drawing) {
            NoteDrawingLayer(
                onDone = { strokes, size ->
                    drawing = false
                    scope.launch { saveDrawing(context, strokes, size)?.let { attach(listOf(it)) } }
                },
                onClose = { drawing = false },
            )
        }
        viewer?.let { start ->
            if (photos.isEmpty()) {
                LaunchedEffect(Unit) { viewer = null }
            } else {
                PhotoViewer(
                    photos = photos,
                    start = start.coerceIn(0, photos.size - 1),
                    onClose = { viewer = null },
                    onRemove = { path -> removePhoto(path) },
                    onMore = { path -> haptic(Haptic.LONG_PRESS); ActionBubble.show(BubbleHead("Foto"), *photoActions(path, open = false)) },
                )
            }
        }
    }
}

/** I simboli da scegliere per una nota (al posto delle emoji, 2026-12-02). */
private val NOTE_EMOJIS = com.platinum20.dashboard.notes.NoteSymbols.choices

/** "Simbolo" (Antonio 2026-11-24, simboli dal 2026-12-02): una fila di bolle piccole che non scorre; ritoccare quello di adesso lo toglie. */
internal fun noteEmojiDots(nid: Long, now: String?): BubbleAction = dots(
    "Simbolo",
    *noteEmojiRow(now).map { e -> BubbleChip(e, selected = e == now, emoji = e) { NotesStore.setNoteEmoji(nid, if (e == now) null else e) } }.toTypedArray(),
)

/** Pura: le otto emoji della fila; quella di adesso c'è sempre (al posto dell'ultima se non è fra le solite). */
internal fun noteEmojiRow(now: String?): List<String> =
    if (now == null || now in NOTE_EMOJIS) NOTE_EMOJIS else NOTE_EMOJIS.dropLast(1) + now

/** Quante foto si scelgono al massimo in una volta dalla galleria. */
private const val MAX_PICK = 20

/** La pausa dopo cui si salva quello che si sta scrivendo (2026-11-24). */
internal const val SAVE_PAUSE_MS = 500L

/** Il tasto tondo delle schede, che sa anche il tieni premuto (qui: "Aggiungi" tenuto = lo stesso fumetto). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HoldRoundButton(icon: ImageVector, label: String, tint: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .size(40.dp)
            .bouncyPress(0.9f)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.glassTile)
            .border(glassRim(), CircleShape)
            .combinedClickable(onClickLabel = label, onLongClick = onLongClick, onClick = onClick),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
    }
}

/**
 * Le foto sotto il titolo (1.575): la prima grande, a destra due più piccole una sopra l'altra; scorrendo a destra le
 * altre a pagine 2x2. Tocca = a tutto schermo; tieni premuto e lascia = fumetto; tieni premuto e trascina = cambia
 * l'ordine (le altre si fanno da parte, una vibrazione a ogni posto). Per ultimo un riquadro col "+" (1.586): tocca =
 * foto dalla galleria, tieni premuto = anche scatta o detta. Si aggiungono anche da "Aggiungi" in basso.
 */
@Composable
private fun PhotoStrip(
    photos: List<String>,
    onOpen: (Int) -> Unit,
    onMenu: (String) -> Unit,
    onMove: (Int, Int) -> Unit,
    onArranging: (Boolean) -> Unit,
    onAdd: () -> Unit,
    onAddMenu: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
        PhotoMosaic(photos, maxWidth, onOpen, onMenu, onMove, onArranging, onAdd, onAddMenu)
    }
}

private val PHOTO_GAP = 8.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoMosaic(
    photos: List<String>,
    width: androidx.compose.ui.unit.Dp,
    onOpen: (Int) -> Unit,
    onMenu: (String) -> Unit,
    onMove: (Int, Int) -> Unit,
    onArranging: (Boolean) -> Unit,
    onAdd: () -> Unit,
    onAddMenu: () -> Unit,
) {
    val haptic = rememberHaptic()
    val density = LocalDensity.current
    // Un posto in più, l'ultimo, per il riquadro "+"; le foto si spostano solo fra i loro posti.
    val withAdd = with(density) { NotePhotos.slots(photos.size + 1, width.toPx(), PHOTO_GAP.toPx()) }
    val slots = withAdd.take(photos.size)
    val addSlot = withAdd.last()
    val slop = with(density) { 12.dp.toPx() }
    val current by rememberUpdatedState(photos)
    val places by rememberUpdatedState(slots)
    // I gesti restano accesi fra una foto e l'altra: leggono sempre le azioni di adesso.
    val open by rememberUpdatedState(onOpen)
    val menu by rememberUpdatedState(onMenu)
    val move by rememberUpdatedState(onMove)
    val arrange by rememberUpdatedState(onArranging)
    var dragFrom by remember { mutableStateOf<Int?>(null) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var lastTarget by remember { mutableIntStateOf(-1) }
    fun targetOf(from: Int): Int {
        val s = places.getOrNull(from) ?: return from
        return NotePhotos.nearest(places, s.cx + dragX, s.cy + dragY)
    }
    val totalW = with(density) { NotePhotos.mosaicWidth(withAdd).toDp() }
    val totalH = with(density) { (slots.firstOrNull()?.size ?: 0f).toDp() }
    Box(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState(), enabled = dragFrom == null),
    ) {
        Box(Modifier.size(width = totalW, height = totalH)) {
            photos.forEachIndexed { i, path ->
                key(path) {
                    val from = dragFrom
                    val to = from?.let { targetOf(it) }
                    val shift = if (from != null && to != null) NotePhotos.shift(i, from, to) else 0
                    val held = from == i
                    // Ogni foto va (animata) al posto che le tocca: anche la misura cambia fra grande e piccola.
                    val slot = slots.getOrNull(if (held) i else i + shift) ?: slots[i]
                    val x by animateFloatAsState(slot.x, Motion.settle(), label = "x")
                    val y by animateFloatAsState(slot.y, Motion.settle(), label = "y")
                    val side by animateFloatAsState(slot.size, Motion.settle(), label = "lato")
                    val lift by animateFloatAsState(if (held) 1.06f else 1f, Motion.lively(), label = "presa")
                    Box(
                        Modifier
                            .offset { androidx.compose.ui.unit.IntOffset(x.roundToInt(), y.roundToInt()) }
                            .size(with(density) { side.toDp() })
                            .zIndex(if (held) 1f else 0f)
                            .graphicsLayer {
                                translationX = if (held) dragX else 0f
                                translationY = if (held) dragY else 0f
                                scaleX = lift
                                scaleY = lift
                            }
                            .clip(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.CARD))
                            .pointerInput(path) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    // 0 = tenuto premuto, 1 = lasciato subito (tocco), 2 = scorrimento della fila.
                                    var outcome = 0
                                    withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                        outcome = if (waitForUpOrCancellation() != null) 1 else 2
                                    }
                                    val index = current.indexOf(path)
                                    when (outcome) {
                                        1 -> open(index)
                                        0 -> {
                                            haptic(Haptic.GRAB)
                                            dragFrom = index
                                            dragX = 0f
                                            dragY = 0f
                                            lastTarget = index
                                            var moved = 0f
                                            drag(down.id) { change ->
                                                val d = change.positionChange()
                                                change.consume()
                                                dragX += d.x
                                                dragY += d.y
                                                moved += abs(d.x) + abs(d.y)
                                                if (moved > slop) arrange(true)
                                                val t = targetOf(index)
                                                if (t != lastTarget) {
                                                    lastTarget = t
                                                    haptic(Haptic.TICK)
                                                }
                                            }
                                            val t = targetOf(index)
                                            dragFrom = null
                                            dragX = 0f
                                            dragY = 0f
                                            arrange(false)
                                            when {
                                                moved <= slop -> menu(path)
                                                t != index -> {
                                                    haptic(Haptic.SNAP)
                                                    move(index, t)
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                    ) {
                        NotePhoto(path, Modifier.fillMaxSize(), crop = true)
                    }
                }
            }
            val ax by animateFloatAsState(addSlot.x, Motion.settle(), label = "x+")
            val ay by animateFloatAsState(addSlot.y, Motion.settle(), label = "y+")
            val aside by animateFloatAsState(addSlot.size, Motion.settle(), label = "lato+")
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { androidx.compose.ui.unit.IntOffset(ax.roundToInt(), ay.roundToInt()) }
                    .size(with(density) { aside.toDp() })
                    .bouncyPress(0.95f)
                    .clip(RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.CARD))
                    .background(MaterialTheme.colorScheme.glassTile)
                    .border(glassRim(), RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.CARD))
                    .combinedClickable(onClickLabel = "Aggiungi foto", onLongClick = onAddMenu, onClick = onAdd),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Aggiungi foto", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
            }
        }
    }
}

/** Le foto della nota a tutto schermo: di lato fra le foto, giù per chiudere; in basso "Togli" e "Altro". */
@Composable
private fun PhotoViewer(
    photos: List<String>,
    start: Int,
    onClose: () -> Unit,
    onRemove: (String) -> Unit,
    onMore: (String) -> Unit,
) {
    BackHandler(onBack = onClose)
    val pager = rememberPagerState(initialPage = start) { photos.size }
    val density = LocalDensity.current
    val closeAt = with(density) { 120.dp.toPx() }
    var pull by remember { mutableFloatStateOf(0f) }
    val back by animateFloatAsState(pull, Motion.gesture(), label = "chiudi")
    val page = pager.currentPage.coerceIn(0, photos.size - 1)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (1f - abs(back) / (closeAt * 3)).coerceIn(0.4f, 1f)))
            // Assorbe i tocchi: sotto c'è l'editor.
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false) } },
    ) {
        HorizontalPager(
            state = pager,
            key = { photos.getOrElse(it) { "" } },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = back }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (abs(pull) > closeAt) onClose() else pull = 0f },
                        onDragCancel = { pull = 0f },
                    ) { change, dy ->
                        change.consume()
                        pull += dy
                    }
                },
        ) { i ->
            coil3.compose.AsyncImage(
                model = java.io.File(photos[i]),
                contentDescription = "Foto ${i + 1} di ${photos.size}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 4.dp, end = 24.dp, top = 4.dp),
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = Says.BACK, tint = Color.White)
            }
            Spacer(Modifier.weight(1f))
            Text("${page + 1} di ${photos.size}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            RoundIconButton(Icons.Outlined.Close, "Togli") { photos.getOrNull(page)?.let(onRemove) }
            Text(
                "Togli",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(photos.size.coerceAtMost(10)) { i ->
                    Box(Modifier.size(width = if (i == page) 16.dp else 6.dp, height = 6.dp).clip(CircleShape).background(Color.White.copy(alpha = if (i == page) 0.9f else 0.35f)))
                }
            }
            Spacer(Modifier.width(12.dp).weight(1f))
            RoundIconButton(Icons.Outlined.MoreHoriz, "Altro") { photos.getOrNull(page)?.let(onMore) }
        }
    }
}

/**
 * Tiene la riga del cursore ([top]..[bottom], sullo schermo) nella parte visibile [visTop]..[visBottom] (sopra barra e
 * tastiera). Toccata: resta dov'è, o sale a un terzo se finirebbe sotto la tastiera. Scrivendo, quando la riga scende oltre metà,
 * la pagina la riporta in alto (un terzo): non si scrive mai sotto la tastiera. Muovendo solo il cursore basta che si veda.
 */
internal fun keepLineDelta(top: Float, bottom: Float, mode: LineFollow, visTop: Float, visBottom: Float, margin: Float): Float {
    val h = visBottom - visTop
    if (h <= margin * 3) return 0f
    return when {
        // Toccata (2026-11-24, proposta 9): resta dov'è se si vede; se la tastiera la coprirebbe sale a un terzo, non in cima.
        mode == LineFollow.TAPPED && (bottom > visBottom - margin || top < visTop) -> top - (visTop + h * 0.3f)
        mode == LineFollow.TAPPED -> 0f
        mode == LineFollow.TYPING && bottom > visTop + h * 0.55f -> top - (visTop + h * 0.3f)
        bottom > visBottom - margin -> bottom - (visBottom - margin)
        top < visTop + margin -> top - (visTop + margin)
        else -> 0f
    }
}

private fun androidx.compose.foundation.ScrollState.keepLine(
    scope: kotlinx.coroutines.CoroutineScope, top: Float, bottom: Float, mode: LineFollow, visTop: Float, visBottom: Float, margin: Float,
) {
    val delta = keepLineDelta(top, bottom, mode, visTop, visBottom, margin)
    if (kotlin.math.abs(delta) < 1f) return
    scope.launch { animateScrollBy(delta, Motion.settle()) }
}
