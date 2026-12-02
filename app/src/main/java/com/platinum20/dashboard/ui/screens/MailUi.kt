package com.platinum20.dashboard.ui.screens

import androidx.compose.material.icons.outlined.Add
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.notes.NotesStore
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.platinum20.dashboard.autofill.AutoFill
import com.platinum20.dashboard.autofill.AutoFillRules
import com.platinum20.dashboard.autofill.SuggestionState
import com.platinum20.dashboard.mail.GmailAuth
import com.platinum20.dashboard.mail.GmailImap
import com.platinum20.dashboard.mail.GmailPasswordException
import com.platinum20.dashboard.mail.MailMessage
import com.platinum20.dashboard.mail.MailStore
import com.platinum20.dashboard.net.userMessage
import com.platinum20.dashboard.work.MailWorker
import kotlinx.coroutines.launch
import java.time.Instant

/** Collegamento a Gmail: chiede il consenso a Google e, appena c'è, legge le mail. */
private class GmailConnect(val start: () -> Unit, val busy: Boolean, val problem: String?)

@Composable
private fun rememberGmailConnect(onConnected: () -> Unit): GmailConnect {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        busy = false
        if (GmailAuth.handleConsent(context, result.data)) onConnected() else problem = "Accesso annullato"
    }
    return GmailConnect(
        start = {
            if (!busy) {
                busy = true
                problem = null
                scope.launch {
                    when (val outcome = GmailAuth.authorize(context)) {
                        is GmailAuth.Outcome.Authorized -> { busy = false; onConnected() }
                        is GmailAuth.Outcome.NeedsConsent -> consent.launch(IntentSenderRequest.Builder(outcome.sender).build())
                        is GmailAuth.Outcome.Failed -> {
                            busy = false
                            problem = if (outcome.notConfigured) "Google non riconosce ancora l'app per Gmail: manca la configurazione su Google Cloud"
                            else "Accesso non riuscito: ${outcome.message}"
                        }
                    }
                }
            }
        },
        busy = busy,
        problem = problem,
    )
}

/**
 * In Oggi, le mail importanti non lette (si aprono in Canvas). Le cose trovate in mail,
 * notifiche e SMS non passano di qui: si salvano da sole in Note.
 */
@Composable
fun FromMailCard(onOpenMail: (String) -> Unit) {
    val context = LocalContext.current
    MailStore.init(context)
    val oauth by GmailAuth.connected.collectAsStateWithLifecycle()
    val imap by GmailImap.linked.collectAsStateWithLifecycle()
    val rejected by GmailImap.rejected.collectAsStateWithLifecycle()
    val gmail = oauth || imap
    val mails by MailStore.important.collectAsStateWithLifecycle()
    val needsConsent by GmailAuth.needsConsent.collectAsStateWithLifecycle()
    var askPassword by remember { mutableStateOf(false) }
    val haptic = rememberHaptic()
    val inApp = LocalInAppNav.current
    NotesStore.init(context)
    val scope = rememberCoroutineScope()
    val connect = rememberGmailConnect(onConnected = { scope.launch { runCatching { MailStore.sync(context) } } })
    val mail = if (gmail) mails else emptyList()
    val consent = if (imap) rejected else oauth && needsConsent
    if (askPassword) {
        GmailPasswordDialog(
            onDismiss = { askPassword = false },
            onLinked = {
                askPassword = false
                scope.launch { runCatching { MailStore.sync(context) } }
            },
        )
    }
    if (mail.isEmpty() && !consent) return

    // Al massimo due in Home (1.528, Antonio scelta B); il numero di tutte a destra del titolo.
    CardSection(title = "Dalla posta", trailing = {
        if (mail.isNotEmpty()) Text(
            if (mail.size == 1) "1 importante" else "${mail.size} importanti",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }) {
        Column {
            // La stessa riga di stato di WindTre (1.402), con "Rientra" lì.
            StatusLine(
                LinkStatus(LinkStatus.Kind.EXPIRED, if (imap) "Gmail non accetta più la password" else connect.problem ?: "Google chiede di ricollegare Gmail").takeIf { consent }
                    ?: LinkStatus(LinkStatus.Kind.OK, null),
                action = "Rientra",
                onAction = {
                    haptic(Haptic.TICK)
                    if (imap) askPassword = true else connect.start()
                },
            )
            // Una conversazione è una riga sola, con quante mail sono (idea 26).
            val notesData by com.platinum20.dashboard.notes.NotesStore.data.collectAsState()
            val codes = remember(notesData) { notesData.parcels.map { it.code.trim() }.filter { it.isNotEmpty() } }
            com.platinum20.dashboard.mail.MailMarks.threads(mail).take(MAX_HOME_MAIL).forEachIndexed { index, (m, count) ->
                if (index > 0 || consent) RowDivider()
                MailRow(m, count, com.platinum20.dashboard.mail.MailMarks.parcel(m, codes), onClick = { haptic(Haptic.TICK); onOpenMail(m.id) }, onLongClick = {
                    haptic(Haptic.LONG_PRESS)
                    ActionBubble.show(
                        BubbleHead("Mail", m.subject.ifBlank { m.from }),
                        *mailNoteActions(context, m, inApp?.let { nav -> { id: Long -> nav.openRoute(com.platinum20.dashboard.Routes.noteEdit(id)) } }).toTypedArray(),
                        Slot.open { onOpenMail(m.id) },
                    )
                })
            }
        }
    }
}

/**
 * "Salva in nota" (1.606, idea 12): della mail solo le cose utili (codice, orario, indirizzo), in una nota nuova
 * o in fondo a una delle ultime note. Le stesse azioni tenendo premuta la riga e da "Altro" nella pagina.
 */
internal fun mailNoteActions(context: android.content.Context, m: MailMessage, openNote: ((Long) -> Unit)?): List<BubbleAction> {
    val lines = com.platinum20.dashboard.mail.MailFacts.noteLines(m)
    val preview = lines.dropLast(1).joinToString(", ").ifBlank { "le cose utili della mail" }
    fun done(id: Long?, name: String) {
        if (id == null) return
        if (openNote == null) CaptureFeedback.tell(context, "In \"$name\"", Icons.Outlined.Mail)
        else CaptureFeedback.tell(context, "In \"$name\"", Icons.Outlined.Mail, "Apri") { openNote(id) }
    }
    // Niente da scorrere (PDF Fila-unica): le ultime tre note scritte, sotto Nuova nota con le righe utili ([preview]).
    val new = BubbleChip("Nuova nota", icon = Icons.Outlined.Add) {
        val title = com.platinum20.dashboard.mail.MailFacts.noteTitle(m)
        done(NotesStore.saveNote(null, com.platinum20.dashboard.notes.NoteInbox.appended(title, lines)), title)
    }
    val recent = com.platinum20.dashboard.notes.NoteInbox.recent(NotesStore.data.value.notes, 3, com.platinum20.dashboard.capture.SavedLinks::livesElsewhere)
    return listOfNotNull(
        recent.takeIf { it.isNotEmpty() }?.let { list ->
            choice("Aggiungi a una nota · $preview".take(48), *list.map { n ->
                BubbleChip(n.title) { if (com.platinum20.dashboard.notes.NoteInbox.appendTo(n.id, lines)) done(n.id, n.title) }
            }.toTypedArray())
        },
        choice(if (recent.isEmpty()) "Salva in nota · $preview".take(48) else "", new),
    )
}

/** Quante mail importanti si vedono nella card in Home. */
internal const val MAX_HOME_MAIL = 2

/** L'iniziale del mittente nel tondo a sinistra della riga (1.528). */
internal fun senderInitial(from: String): String =
    from.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "@"

/** Il tondo con l'iniziale del mittente: la colonna di sinistra della riga Canvas. */
@Composable
private fun SenderDot(from: String) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Text(senderInitial(from), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun MailRow(m: MailMessage, count: Int, parcel: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val due = remember(m.id) { com.platinum20.dashboard.mail.MailMarks.due(m.subject + "\n" + m.snippet + "\n" + m.body, java.time.LocalDate.now()) }
    val first = remember(m.id) { com.platinum20.dashboard.mail.MailMarks.firstLine(m) }
    Row(
        Modifier.fillMaxWidth().combinedClickable(onLongClick = onLongClick, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SenderDot(m.from)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            // Non letta in grassetto, letta normale (idea R3-13): come nella posta, si vede cosa è nuovo.
            Text(
                if (count > 1) "${m.from} · $count mail" else m.from,
                style = MaterialTheme.typography.bodyLarge, fontWeight = if (m.unread) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                m.subject,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (m.unread) FontWeight.SemiBold else FontWeight.Normal,
                color = if (m.unread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // La prima riga del testo, tenue (idea 66): dall'oggetto spesso non si capisce.
            first?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                relativeTime(Instant.ofEpochMilli(m.at)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // «scade il 15» in arancio (idea 64); «pacco in Agenda» se il codice è già lì (idea 95).
            due?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = Urgent.current, maxLines = 1) }
                ?: if (parcel) Text("pacco in Agenda", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1) else Unit
        }
    }
}

/**
 * Collegamento con la password per app di Google: indirizzo e password, si prova subito l'accesso.
 * Non scade come l'accesso Google con l'app "in prova".
 */
@Composable
internal fun GmailPasswordDialog(onDismiss: () -> Unit, onLinked: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    var address by remember { mutableStateOf(GmailImap.address.value) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val ready = '@' in address && password.replace(" ", "").length >= 16 && !busy

    fun link() {
        busy = true
        problem = null
        scope.launch {
            runCatching { GmailImap.link(context, address, password) }.fold(
                onSuccess = {
                    haptic(Haptic.CONFIRM)
                    // Una strada sola: l'accesso Google, se c'era, non serve più.
                    if (GmailAuth.connected.value) GmailAuth.disconnect(context)
                    onLinked()
                },
                onFailure = {
                    problem = if (it is GmailPasswordException) "Gmail non accetta indirizzo e password: controllali"
                    else it.userMessage("Gmail non risponde, riprova")
                },
            )
            busy = false
        }
    }

    CanvasDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Password per app di Google") },
        text = {
            Column {
                Text(
                    "Account Google › Sicurezza › Password per le app (serve la verifica in due passaggi). " +
                        "Sola lettura: Canvas non segna, non sposta e non invia niente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Indirizzo Gmail") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    colors = canvasFieldColors(),
                    modifier = Modifier.fillMaxWidth().autoFocus(address.isEmpty()),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password per app (16 lettere)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (ready) link() }),
                    colors = canvasFieldColors(),
                    modifier = Modifier.fillMaxWidth().autoFocus(address.isNotEmpty()),
                )
                problem?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            ConfirmButton(enabled = ready, onClick = { link() }) { Text(if (busy) "Provo…" else "Collega") }
        },
        dismissButton = {
            DismissButton(enabled = !busy, onClick = onDismiss) { Text("Annulla") }
        },
    )
}

/** Gmail nella pagina Account: tocco o tocco lungo = Leggi adesso, password per app, Scollega. */
@Composable
internal fun GmailAccountRow(tile: AccountTile) {
    val context = LocalContext.current
    MailStore.init(context)
    val oauth by GmailAuth.connected.collectAsStateWithLifecycle()
    val needsConsent by GmailAuth.needsConsent.collectAsStateWithLifecycle()
    val imap by GmailImap.linked.collectAsStateWithLifecycle()
    val rejected by GmailImap.rejected.collectAsStateWithLifecycle()
    val address by GmailImap.address.collectAsStateWithLifecycle()
    val lastSync by MailStore.lastSync.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var syncing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var askPassword by remember { mutableStateOf(false) }
    val connected = imap || oauth
    // Con la password per app l'accesso Google non conta più.
    val broken = if (imap) rejected else needsConsent

    fun syncNow() {
        syncing = true
        result = null
        scope.launch {
            result = runCatching { MailStore.sync(context) }.fold(
                onSuccess = { n ->
                    when {
                        imap && GmailImap.rejected.value -> "Gmail non accetta più la password"
                        !imap && GmailAuth.needsConsent.value -> "Google chiede di ricollegare Gmail"
                        n == 0 -> "Niente di nuovo nelle mail"
                        n == 1 -> "Trovata 1 cosa: la vedi in agenda"
                        else -> "Trovate $n cose: le vedi in agenda"
                    }
                },
                onFailure = { it.userMessage("Gmail non risponde, riprova") },
            )
            syncing = false
        }
    }
    val connect = rememberGmailConnect(onConnected = {
        MailWorker.schedule(context)
        syncNow()
    })
    if (askPassword) {
        GmailPasswordDialog(
            onDismiss = { askPassword = false },
            onLinked = {
                askPassword = false
                MailWorker.schedule(context)
                syncNow()
            },
        )
    }
    fun fix() {
        if (imap || !oauth) askPassword = true else connect.start()
    }

    val actions = {
        ActionBubble.show(
            BubbleHead("Account", "Gmail"),
            *listOfNotNull(
                if (!connected || broken) BubbleAction(Icons.Outlined.Mail, if (connected) "Ricollega" else "Collega", slot = BubbleSlot.MAIN) { fix() } else null,
                if (connected && !broken) act(BubbleGroup.CAMBIA, Icons.Outlined.Refresh, "Leggi adesso", "pacchi e prenotazioni") { if (!syncing) syncNow() } else null,
                if (oauth && !imap) act(BubbleGroup.CAMBIA, Icons.Outlined.Key, "Usa la password per app", "mai più da ricollegare") { askPassword = true } else null,
                if (connected) {
                    Slot.logout(confirm = "Tocca ancora: Canvas smette di leggere le mail") {
                        scope.launch {
                            MailWorker.cancel(context)
                            GmailImap.unlink(context)
                            if (GmailAuth.connected.value) GmailAuth.disconnect(context)
                            MailStore.forget()
                            result = null
                        }
                    }
                } else null,
            ).toTypedArray(),
        )
    }
    SettingsItem(
        icon = Icons.Outlined.Mail,
        accent = TileAccent.NEUTRAL,
        title = "Gmail",
        subtitle = connect.problem ?: when {
            !connected -> "Biglietti e turni dalla posta"
            imap && rejected -> "La password non va più"
            !imap && needsConsent -> "Google chiede di ricollegarlo"
            syncing -> "Leggo le mail…"
            result != null -> result
            lastSync > 0 -> "Letta " + relativeTime(Instant.ofEpochMilli(lastSync))
            imap -> address
            else -> "Sola lettura"
        },
        attention = tile.state == AccountState.ATTENTION,
        onClick = actions,
        onLongClick = actions,
        showChevron = tile.state == AccountState.OK,
        trailing = { if (!connect.busy) AccountTrailing(tile) { fix() } },
    )
}

/**
 * Una mail letta in Canvas (1.528, Antonio scelta B), sulla pagina di dettaglio: l'oggetto come titolo, il
 * mittente sotto, il testo. In basso "Letta" la toglie dalla Home; "Altro" copia il testo.
 */
@Composable
fun MailScreen(id: String, onBack: () -> Unit) {
    val context = LocalContext.current
    MailStore.init(context)
    NotesStore.init(context)
    val mail = remember(id) { MailStore.find(id) }
    val when_ = mail?.let { java.time.Instant.ofEpochMilli(it.at).atZone(java.time.ZoneId.systemDefault()) }
    DetailPage(
        onBack = onBack,
        onEdit = null,
        onDelete = null,
        meta = when_?.let { mailMoment(it.toLocalDateTime(), java.time.LocalDateTime.now()) } ?: "Posta",
        primary = mail?.let {
            DetailAction(Icons.Outlined.DoneAll, "Letta") {
                MailStore.markSeen(id)
                onBack()
            }
        },
        more = mail?.let { m -> mailNoteActions(context, m, LocalInAppNav.current?.let { nav -> { id: Long -> nav.openRoute(com.platinum20.dashboard.Routes.noteEdit(id)) } }) }.orEmpty() + listOfNotNull(
            mail?.let { m ->
                mailShare(context, m)
            },
        ),
    ) {
        if (mail == null) {
            DetailMissing(Icons.Outlined.MailOutline, "Questa mail non è più tra le importanti da leggere.")
            return@DetailPage
        }
        Text(
            mail.subject.ifBlank { "(senza oggetto)" },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            SenderDot(mail.from)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(mail.from, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (mail.fromAddress.isNotEmpty()) {
                    Text(mail.fromAddress, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        SelectionContainer {
            Text(
                mail.body.ifEmpty { mail.snippet },
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

/** "Oggi 10:40", "Ieri 18:02", "Martedì 10:40", "3 novembre": quando è arrivata, sopra il titolo. Pura. */
internal fun mailMoment(at: java.time.LocalDateTime, now: java.time.LocalDateTime): String {
    val days = java.time.temporal.ChronoUnit.DAYS.between(at.toLocalDate(), now.toLocalDate())
    val time = at.format(java.time.format.DateTimeFormatter.ofPattern("H:mm"))
    return when {
        days == 0L -> "Oggi $time"
        days == 1L -> "Ieri $time"
        days in 2..6 -> at.format(java.time.format.DateTimeFormatter.ofPattern("EEEE", java.util.Locale.ITALIAN)).replaceFirstChar { it.uppercase() } + " " + time
        else -> at.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM", java.util.Locale.ITALIAN))
    }
}
