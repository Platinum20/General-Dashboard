package com.platinum20.dashboard.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.platinum20.dashboard.autofill.AutoFill
import com.platinum20.dashboard.autofill.AutoFillRules
import com.platinum20.dashboard.autofill.Found
import com.platinum20.dashboard.autofill.SmsScanner
import com.platinum20.dashboard.autofill.Suggestion
import com.platinum20.dashboard.autofill.SuggestionState
import com.platinum20.dashboard.autofill.SuggestionText
import com.platinum20.dashboard.mail.GmailAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun Found.icon(): ImageVector = when (this) {
    is Found.NewParcel, is Found.Delivered -> Icons.Outlined.Inventory2
    is Found.Deadline -> Icons.Outlined.Event
}

/**
 * In Oggi: le cose trovate da sole da confermare (o appena salvate, da annullare).
 * Se la funzione è spenta, una volta sola, l'invito ad accenderla.
 */
/**
 * In cima alla card Appunti della Home: le cose trovate da sole che aspettano te (1.690, Antonio: "farmele accettare
 * manualmente"). Ogni riga ha Ignora e Aggiungi; tenendola premuta, le stesse due nel fumetto.
 */
@Composable
internal fun WaitingFound(rows: List<Suggestion>) {
    val haptic = rememberHaptic()
    rows.forEach { s ->
        SuggestionRow(
            s,
            onAccept = { haptic(Haptic.CONFIRM); AutoFill.accept(s.id) },
            onDismiss = { haptic(Haptic.TICK); AutoFill.dismiss(s.id) },
            onUndo = {},
            onLongClick = {
                haptic(Haptic.LONG_PRESS)
                ActionBubble.show(
                    BubbleHead("Trovato", SuggestionText.title(s.found)),
                    act(BubbleGroup.CREA, Icons.Outlined.Check, "Aggiungi", if (s.found is Found.Deadline) "va in Agenda come data" else "va in Agenda tra i pacchi") { AutoFill.accept(s.id) },
                    act(BubbleGroup.METTI, Icons.Outlined.Close, "Ignora", "non lo aggiunge e non lo ripropone") { AutoFill.dismiss(s.id) },
                )
            },
        )
    }
}

/** Una cosa trovata da sola, con Ignora e Aggiungi. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun SuggestionRow(s: Suggestion, onAccept: () -> Unit, onDismiss: () -> Unit, onUndo: () -> Unit, onLongClick: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth()
            .combinedClickable(onClick = onLongClick, onLongClick = onLongClick)
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(s.found.icon(), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(SuggestionText.title(s.found), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                SuggestionText.detail(s),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (s.state == SuggestionState.PENDING) {
            IconButton(onClick = onDismiss, modifier = Modifier.bouncyPress(0.9f)) {
                Icon(Icons.Outlined.Close, contentDescription = "Ignora", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onAccept, modifier = Modifier.bouncyPress(0.9f)) {
                Icon(Icons.Outlined.Check, contentDescription = "Aggiungi", tint = MaterialTheme.colorScheme.primary)
            }
        } else {
            DismissButton(onClick = onUndo) { Text("Annulla") }
        }
    }
}

private fun openListenerSettings(context: Context) {
    val component = AutoFill.listenerComponent(context)
    val intents = buildList {
        if (Build.VERSION.SDK_INT >= 30) {
            add(Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString()))
        }
        add(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }
    for (intent in intents) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: ActivityNotFoundException) {
        }
    }
}

internal fun openAppInfo(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/** Impostazioni > Compila da solo: accensione, permessi, SMS e cronologia. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoFillScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    AutoFill.init(context)
    val enabled by AutoFill.enabled.collectAsStateWithLifecycle()
    val items by AutoFill.items.collectAsStateWithLifecycle()
    var allowed by remember { mutableStateOf(AutoFill.listenerAllowed(context)) }
    var smsAllowed by remember { mutableStateOf(SmsScanner.canRead(context)) }
    var smsResult by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        allowed = AutoFill.listenerAllowed(context)
        smsAllowed = SmsScanner.canRead(context)
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    fun scanSms() {
        scanning = true
        scope.launch {
            val n = withContext(Dispatchers.IO) { runCatching { SmsScanner.scan(context) }.getOrDefault(0) }
            scanning = false
            smsResult = when (n) {
                0 -> "Niente di nuovo negli SMS degli ultimi ${SmsScanner.DAYS} giorni"
                1 -> "Trovata 1 cosa: salvata in Note"
                else -> "Trovate $n cose: salvate in Note"
            }
        }
    }
    val smsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        smsAllowed = granted
        if (granted) scanSms() else smsResult = "Permesso negato. Se Android lo blocca: Info app > ⋮ > Consenti impostazioni con limitazioni"
    }
    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection).pageFloor(),
        topBar = {
            TopLevelBar(
                title = "Compila da solo",
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { inner ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = inner.calculateTopPadding(),
                bottom = inner.calculateBottomPadding() + 16.dp + miniPlayerRoom(),
            ),
        ) {
            item {
                Text(
                    "Canvas legge le notifiche che arrivano sul telefono e ci trova pacchi in arrivo (Amazon, Poste, BRT, GLS, DHL), " +
                        "scadenze, prenotazioni e rinnovi. Con Gmail collegato (Impostazioni › Account) legge le mail intere. " +
                        "Chat, banche e app di pagamento non vengono lette. Niente lascia il telefono.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
                )
            }
            item { SettingsHeader("Notifiche") }
            item {
                SettingsGroup {
                    val toggle = {
                        val on = !enabled
                        AutoFill.setEnabled(on)
                        if (on && !allowed) openListenerSettings(context)
                        if (on && Build.VERSION.SDK_INT >= 33) notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    SettingsItem(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Compila da solo",
                        subtitle = when {
                            !enabled -> "Spento"
                            allowed -> "Acceso · le cose trovate aspettano in Home"
                            else -> "Manca l'accesso alle notifiche"
                        },
                        onClick = toggle,
                        trailing = { CanvasSwitch(checked = enabled, onCheckedChange = hapticToggle { toggle() }) },
                    )
                    if (enabled && !allowed) {
                        RowDivider()
                        SettingsItem(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "Consenti l'accesso alle notifiche",
                            subtitle = "Attiva Canvas nell'elenco",
                            onClick = { openListenerSettings(context) },
                            trailing = { GlassButton(onClick = { openListenerSettings(context) }) { Text("Apri") } },
                        )
                        RowDivider()
                        SettingsItem(
                            icon = Icons.Outlined.Info,
                            title = "\"Impostazione con limitazioni\"?",
                            subtitle = "Info app › ⋮ › Consenti",
                            onClick = { openAppInfo(context) },
                            trailing = { GlassButton(onClick = { openAppInfo(context) }) { Text("Info app") } },
                        )
                    }
                }
            }
            item { SettingsHeader("SMS") }
            item {
                SettingsGroup {
                    SettingsItem(
                        icon = Icons.Outlined.Sms,
                        title = "Cerca negli SMS",
                        subtitle = smsResult ?: "Pagamenti con carta, corrieri e appuntamenti degli ultimi ${SmsScanner.DAYS} giorni",
                        onClick = {
                            if (!scanning) {
                                if (smsAllowed) scanSms() else smsPermission.launch(Manifest.permission.READ_SMS)
                            }
                        },
                        trailing = {
                            GlassButton(
                                enabled = !scanning,
                                onClick = { if (smsAllowed) scanSms() else smsPermission.launch(Manifest.permission.READ_SMS) },
                            ) { Text(if (scanning) "Cerco…" else "Cerca") }
                        },
                    )
                }
            }
            // Solo quello che è entrato davvero: gli scartati restano nascosti (servono solo a non riproporli).
            val recent = items.filter { it.state == SuggestionState.ADDED }.take(15)
            if (recent.isNotEmpty()) {
                item { SettingsHeader("Ultimi aggiunti") }
                item {
                    SettingsGroup {
                        recent.forEachIndexed { index, s ->
                            if (index > 0) RowDivider()
                            SettingsItem(
                                icon = s.found.icon(),
                                title = SuggestionText.title(s.found),
                                subtitle = SuggestionText.detail(s),
                                trailing = if (s.ref != null) {
                                    { DangerButton(onClick = { AutoFill.undo(s.id) }) { Text("Togli") } }
                                } else null,
                            )
                        }
                        RowDivider()
                        SettingsItem(
                            icon = Icons.Outlined.DeleteSweep,
                            title = "Dimentica la cronologia",
                            subtitle = "Quello già salvato resta",
                            verb = "Dimentica",
                            onClick = { AutoFill.forgetAll() },
                        )
                    }
                }
            }
        }
    }
}
