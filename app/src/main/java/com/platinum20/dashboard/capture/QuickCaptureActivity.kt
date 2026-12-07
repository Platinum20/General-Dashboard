package com.platinum20.dashboard.capture

import com.platinum20.dashboard.ui.screens.ConfirmButton
import com.platinum20.dashboard.ui.screens.DismissButton
import com.platinum20.dashboard.ui.screens.CanvasDialog
import com.platinum20.dashboard.ui.screens.CaptureFeedbackLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.quicksettings.TileService
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import com.platinum20.dashboard.calendar.CalendarRepository
import com.platinum20.dashboard.calendar.QuickEventDraft
import com.platinum20.dashboard.notes.Carrier
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.notes.NoteInbox
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.lifecycle.lifecycleScope
import com.platinum20.dashboard.settings.AppSettings
import com.platinum20.dashboard.ui.screens.QuickPreview
import com.platinum20.dashboard.ui.screens.dueLabel
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import com.platinum20.dashboard.work.MorningWorker

/**
 * Cattura al volo: una finestrella sopra qualunque app per salvare un promemoria
 * ("domani alle 9 dentista") o una nota. Si apre dal riquadro delle impostazioni rapide,
 * dalle scorciatoie dell'icona e da "Salva in Canvas" nel menu Condividi.
 */
class QuickCaptureActivity : ComponentActivity() {

    /** Salvato: la finestrella sparisce e resta la bolla di vetro di Canvas, poi l'attività si chiude (giro 3, 11). */
    private var leaving by mutableStateOf(false)

    /** Chiude subito, o dopo la bolla se ce n'è una appena mostrata (con Annulla resta di più, come nell'app). */
    private fun closeSoon() {
        val shown = CaptureFeedback.shownWithin(1_000)
        if (shown == null) return finish()
        leaving = true
        lifecycleScope.launch {
            kotlinx.coroutines.delay(if (shown.undo != null || shown.open != null) 4_400L else 3_000L)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        CaptureFeedback.active = true
    }

    override fun onPause() {
        CaptureFeedback.active = false
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSettings.init(this)
        NotesStore.init(this)

        val shared = sharedText(intent)
        val image = sharedImage(intent)
        val mode = when {
            intent.action == ACTION_NEW_NOTE -> CaptureMode.NOTE
            // Una mail di spedizione condivisa: c'è un codice di tracciamento.
            shared != null && Carrier.findCode(shared) != null -> CaptureMode.PARCEL
            // Un testo lungo o su più righe è più una nota che un promemoria.
            shared != null && (shared.contains('\n') || shared.length > 120) -> CaptureMode.NOTE
            else -> CaptureMode.TASK
        }

        setContent {
            val theme by AppSettings.theme.collectAsState()
            GeneralDashboardTheme(theme = theme) {
                // Da Condividi (1.606, idea 23): prima dove va, una nota nuova o in fondo a una delle ultime.
                var choosing by rememberSaveable { mutableStateOf(shared != null || image != null) }
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                if (leaving) Unit
                else if (choosing) {
                    ShareChoice(
                        text = shared,
                        image = image,
                        onNew = {
                            if (image == null) choosing = false
                            else keepImage(image) { path -> NotesStore.addPhotoNote(shared.orEmpty(), path); "Nuova nota con la foto" }
                        },
                        onAdd = { note ->
                            if (image != null) {
                                keepImage(image) { path ->
                                    NotesStore.editNotePhotos(note.id) { it + path }
                                    shared?.let { NoteInbox.appendTo(note.id, listOf(it)) }
                                    "Foto in \"${note.title}\""
                                }
                            } else {
                                NoteInbox.appendTo(note.id, shared.orEmpty().lines())
                                CaptureFeedback.tell(this@QuickCaptureActivity, "In \"${note.title}\"", CaptureMode.NOTE.icon)
                                closeSoon()
                            }
                        },
                        onClose = ::finish,
                    )
                } else {
                    CaptureDialog(initial = shared.orEmpty(), initialMode = mode, onClose = ::closeSoon)
                }
                // La stessa bolla di vetro dell'app, al posto dell'avviso grigio del telefono.
                CaptureFeedbackLayer(onNotes = false)
                }
            }
        }
    }

    /** Una foto condivisa da un'altra app (la galleria, la fotocamera, una chat). */
    private fun sharedImage(intent: Intent?): android.net.Uri? {
        if (intent?.action != Intent.ACTION_SEND || intent.type?.startsWith("image/") != true) return null
        @Suppress("DEPRECATION")
        return if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
        else intent.getParcelableExtra(Intent.EXTRA_STREAM)
    }

    /** Copia la foto dentro Canvas (quella dell'altra app può sparire), poi [then] la mette nella nota e dice dove. */
    private fun keepImage(uri: android.net.Uri, then: (String) -> String) {
        lifecycleScope.launch {
            val path = PhotoAttach.keep(this@QuickCaptureActivity, uri)
            val message = if (path == null) "La foto non si legge" else then(path)
            CaptureFeedback.tell(this@QuickCaptureActivity, message, CaptureMode.NOTE.icon)
            closeSoon()
        }
    }

    private fun sharedText(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
        // Molte app mettono il titolo nell'oggetto e il link nel testo: teniamo entrambi.
        return listOf(subject, text).filter { it.isNotEmpty() }.distinct().joinToString("\n").ifEmpty { null }
    }

    companion object {
        const val ACTION_NEW_TASK = "com.platinum20.dashboard.NEW_TASK"
        const val ACTION_NEW_NOTE = "com.platinum20.dashboard.NEW_NOTE"

        fun intent(context: Context, note: Boolean = false): Intent =
            Intent(context, QuickCaptureActivity::class.java)
                .setAction(if (note) ACTION_NEW_NOTE else ACTION_NEW_TASK)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }
}

internal enum class CaptureMode(val label: String, val title: String, val hint: String) {
    TASK("Da fare", "Cosa da fare", "Es. comprare il latte"),
    NOTE("Nota", "Nuova nota", "Scrivi… la prima riga fa da titolo"),
    HABIT("Abitudine", "Nuova abitudine", "Es. ogni giorno leggere 20 pagine"),
    DATE("Data", "Data da ricordare", "Es. compleanno di Marta 12 marzo"),
    PARCEL("Pacco", "Pacco in arrivo", "Cosa arriva e il codice di tracciamento"),
    EVENT("Evento", "Nuovo evento", "Es. venerdì alle 20 cena da Luca"),
}

@Composable
internal fun CaptureDialog(initial: String, initialMode: CaptureMode, onClose: () -> Unit) {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf(initial) }
    // Niente da scegliere: partendo da "Promemoria" il tipo lo decide Canvas da quello che si scrive
    // (o si detta). Solo le scorciatoie dirette (nuova nota, evento dalle Note) lo fissano.
    val auto = initialMode == CaptureMode.TASK
    val mode = remember(text) { if (auto) CaptureGuess.guess(text) else initialMode }
    val focus = remember { FocusRequester() }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onClose() }
    val scope = rememberCoroutineScope()
    val event = remember(text, mode) { if (mode == CaptureMode.EVENT) CaptureGuess.eventDraft(text) else null }

    // Quello che non va resta scritto nella finestrella, sotto il testo (non un avviso che copre).
    var problem by remember { mutableStateOf<String?>(null) }
    fun toast(message: String) { problem = message }
    // Salvato: il fumetto di vetro di Canvas, anche qui fuori dall'app; l'avviso del telefono solo se non si può.
    fun saved(mode: CaptureMode, message: String, undo: (() -> Unit)? = null, open: com.platinum20.dashboard.OpenRequest? = null) {
        val notice = CaptureNotice(mode, message, undo?.let { u -> suspend { u() } }, open = open)
        if (!CaptureFeedback.show(notice)) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    // L'evento va nel calendario principale del telefono: lo vedono Oggi, Adesso, il widget e Calendario.
    fun saveEvent() {
        val draft = event ?: return toast("Scrivi anche quando: es. domani alle 15")
        scope.launch {
            val calendar = CalendarRepository.writableCalendars(context).firstOrNull()
            if (calendar == null) {
                toast("Niente calendario in cui scrivere")
                return@launch
            }
            val id = CalendarRepository.save(context, draft.toDraft(calendar.id))
            if (id != null) {
                val app = context.applicationContext
                val notice = CaptureNotice(CaptureMode.EVENT, "In Agenda · ${eventLine(draft)}", undo = { CalendarRepository.delete(app, id) })
                if (!CaptureFeedback.show(notice)) Toast.makeText(context, notice.message, Toast.LENGTH_SHORT).show()
                onClose()
            } else {
                toast("Il calendario non ha accettato l'evento")
            }
        }
    }
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) saveEvent() else toast("Serve il permesso del calendario per salvare l'evento")
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    val save = save@{
        if (text.isBlank()) return@save onClose()
        when (mode) {
            CaptureMode.NOTE, CaptureMode.PARCEL, CaptureMode.HABIT, CaptureMode.DATE -> {
                val result = CaptureSave.save(mode, text)
                if (!result.ok) return@save toast(result.message)
                saved(mode, result.message, result.undo, result.open)
            }
            CaptureMode.EVENT -> {
                if (CalendarRepository.canWrite(context)) {
                    saveEvent()
                } else {
                    calendarPermission.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                }
                // Si chiude da solo quando l'evento è salvato.
                return@save
            }
            CaptureMode.TASK -> {
                val result = CaptureSave.save(mode, text)
                val due = result.dueAt
                saved(mode, result.message, result.undo, result.open)
                // Senza permesso l'avviso non suonerebbe: lo chiediamo qui, una volta.
                if (due != null && Build.VERSION.SDK_INT >= 33 && !MorningWorker.canNotify(context)) {
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    return@save
                }
            }
        }
        onClose()
    }

    CanvasDialog(
        onDismissRequest = onClose,
        title = { Text(if (auto) "Aggiungi" else mode.title) },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; problem = null },
                    placeholder = { Text(if (auto) AUTO_HINT else mode.hint) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    maxLines = if (mode == CaptureMode.NOTE) 8 else 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (mode == CaptureMode.NOTE) 120.dp else 56.dp)
                        .focusRequester(focus),
                )
                problem?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.labelMedium, color = com.platinum20.dashboard.ui.screens.Urgent.current)
                }
                Spacer(Modifier.height(8.dp))
                // Non una scelta ma una risposta: che cosa diventa quello che hai scritto.
                if (text.isNotBlank()) CaptureKindTag(mode)
                Spacer(Modifier.height(4.dp))
                CapturePreview(mode, text)
            }
        },
        confirmButton = { ConfirmButton(onClick = save, enabled = text.isNotBlank()) { Text("Aggiungi") } },
        dismissButton = { DismissButton(onClick = onClose) { Text("Annulla") } },
    )
}

/** L'icona di ogni tipo: la stessa nell'etichetta del + e nel messaggio dopo il salvataggio. */
internal val CaptureMode.icon: ImageVector
    get() = when (this) {
        CaptureMode.TASK -> Icons.Outlined.TaskAlt
        CaptureMode.NOTE -> Icons.AutoMirrored.Outlined.StickyNote2
        CaptureMode.HABIT -> Icons.Outlined.Autorenew
        CaptureMode.DATE -> Icons.Outlined.Cake
        CaptureMode.PARCEL -> Icons.Outlined.LocalShipping
        CaptureMode.EVENT -> Icons.Outlined.Event
    }

/** Che cosa ha capito Canvas: la scadenza, il giorno dell'evento. */
@Composable
internal fun CapturePreview(mode: CaptureMode, text: String) {
    when (mode) {
        CaptureMode.TASK -> QuickPreview(text)
        CaptureMode.PARCEL, CaptureMode.HABIT, CaptureMode.DATE -> CaptureSave.preview(mode, text)?.let {
            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        CaptureMode.EVENT -> if (text.isNotBlank()) {
            val event = remember(text) { CaptureGuess.eventDraft(text) }
            Text(
                event?.let { "${eventLine(it)} · ${it.title}" } ?: "Scrivi anche quando: es. domani alle 15",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        CaptureMode.NOTE -> Unit
    }
}

/** "Diventa: Nota", con l'icona: cambia da solo mentre si scrive. */
@Composable
internal fun CaptureKindTag(mode: CaptureMode) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(mode.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            "Diventa: " + mode.label.lowercase().let { if (mode == CaptureMode.EVENT) "evento in calendario" else it },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Con il tipo automatico il suggerimento mostra che si può scrivere di tutto. */
internal const val AUTO_HINT = "Scrivi, Canvas capisce cos'è"

private val eventDay = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ITALIAN)
private val eventHour = DateTimeFormatter.ofPattern("HH:mm")

/** "Ven 24 ott 20:00–21:00", oppure "Sab 25 ott · tutto il giorno". */
internal fun eventLine(e: QuickEventDraft): String {
    val day = e.start.format(eventDay).replaceFirstChar { it.uppercase() }
    return if (e.allDay) "$day · tutto il giorno" else "$day ${e.start.format(eventHour)}–${e.end.format(eventHour)}"
}

/**
 * "Salva in Canvas" da un'altra app (1.606, idea 23): una nota nuova, o in fondo a una delle note toccate per ultime.
 * Non si esce mai da quello che si stava facendo: è una finestrella sopra l'altra app.
 */
@Composable
internal fun ShareChoice(
    text: String?,
    image: android.net.Uri?,
    onNew: () -> Unit,
    onAdd: (com.platinum20.dashboard.notes.Note) -> Unit,
    onClose: () -> Unit,
) {
    val data by NotesStore.data.collectAsState()
    val recent = remember(data) { NoteInbox.recent(data.notes, 3, SavedLinks::livesElsewhere) }
    CanvasDialog(
        onDismissRequest = onClose,
        title = { Text("Salva in Canvas") },
        text = {
            Column {
                ShareRow(
                    if (image != null) "Nuova nota" else "Nuovo in Canvas",
                    if (image != null) "con la foto, scrivi dopo" else "Canvas capisce cos'è",
                    onNew,
                )
                recent.forEach { n ->
                    ShareRow("Aggiungi a \"${n.title}\"", "modificata " + com.platinum20.dashboard.ui.screens.relativeTime(java.time.Instant.ofEpochMilli(n.updatedAt))) { onAdd(n) }
                }
                text?.takeIf { image == null }?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it.take(120), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
            }
        },
        // Una scelta, niente da annullare: si chiude toccando fuori o con Indietro (giro 3, 10).
        confirmButton = {},
    )
}

/** Una scelta della finestrella: titolo e una riga sotto, come le righe dei fumetti. */
@Composable
private fun ShareRow(title: String, detail: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        Text(detail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** Riquadro "Nota Canvas" nelle impostazioni rapide (1.606, idea 25): si apre subito una nota nuova, anche a telefono bloccato. */
class QuickNoteTile : TileService() {
    override fun onClick() {
        super.onClick()
        val open = {
            val intent = QuickCaptureActivity.intent(this, note = true)
            if (Build.VERSION.SDK_INT >= 34) {
                startActivityAndCollapse(
                    PendingIntent.getActivity(this, 1, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                )
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
        if (isLocked) unlockAndRun { open() } else open()
    }
}

/** Riquadro "Da fare al volo" nelle impostazioni rapide (la tendina in alto). */
class QuickCaptureTile : TileService() {
    override fun onClick() {
        super.onClick()
        val open = {
            val intent = QuickCaptureActivity.intent(this)
            if (Build.VERSION.SDK_INT >= 34) {
                startActivityAndCollapse(
                    PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                )
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
        if (isLocked) unlockAndRun { open() } else open()
    }
}
