package com.platinum20.dashboard.ui.screens

import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Gradient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import com.platinum20.dashboard.mail.GmailAuth
import com.platinum20.dashboard.mail.GmailImap
import com.platinum20.dashboard.shifts.ShiftStore
import com.platinum20.dashboard.sim.SimStore
import com.platinum20.dashboard.media.songid.SongId
import android.Manifest
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ThumbDown
import com.platinum20.dashboard.media.youtube.SbAction
import com.platinum20.dashboard.media.youtube.SbCategory
import com.platinum20.dashboard.media.youtube.SponsorBlock
import com.platinum20.dashboard.net.HeavyDownloads
import com.platinum20.dashboard.news.RecapSpeaker
import com.platinum20.dashboard.news.voice.NeuralVoice
import com.platinum20.dashboard.news.voice.ReadingVoice
import com.platinum20.dashboard.news.voice.VoiceStatus
import com.platinum20.dashboard.news.voice.VoiceStore
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Hd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.platinum20.dashboard.BuildConfig
import com.platinum20.dashboard.adblock.AdBlocker
import com.platinum20.dashboard.autofill.AutoFill
import androidx.compose.material.icons.outlined.AutoAwesome
import com.platinum20.dashboard.media.Accounts
import com.platinum20.dashboard.media.MediaService
import com.platinum20.dashboard.media.spotify.SpotifyAuth
import com.platinum20.dashboard.media.youtube.YouTubeAuth
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.platinum20.dashboard.media.spotify.SpotifyStore
import com.platinum20.dashboard.media.spotify.SpotifyWebSession
import com.platinum20.dashboard.media.youtube.YouTubeStore
import com.platinum20.dashboard.settings.AppSettings
import com.platinum20.dashboard.settings.AppTheme
import com.platinum20.dashboard.settings.HomeCard
import com.platinum20.dashboard.update.ApkInstaller
import com.platinum20.dashboard.work.UpdateCheckWorker
import com.platinum20.dashboard.weather.WeatherStore
import com.platinum20.dashboard.work.MorningWorker
import com.platinum20.dashboard.work.RainAlertWorker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Storage
import com.platinum20.dashboard.media.CanvasPlayer
import com.platinum20.dashboard.media.radio.RadioAlarm

/** Le sottopagine delle Impostazioni: prima le sezioni come nella barra in basso, poi l'app. */
enum class SettingsPage(val title: String) {
    HOME("Home"),
    NEWS("News"),
    MEDIA("Media"),
    ALERTS("Notifiche"),
    ACCOUNTS("Account"),
    /** Il nome resta DATA: è nei collegamenti già salvati. */
    DATA("Rete e backup"),
    /** Come si scrive nelle note (idea Notion 11). */
    NOTE("Note"),
    INFO("Informazioni"),
    /** Non sta nel menu: si apre dalla riga SponsorBlock di Media, i tipi di segmento sono tanti. */
    SPONSORBLOCK("SponsorBlock"),
}

/** Sottotitoli che il giro fotografico ha trovato tagliati: testati, devono stare in una riga. */
internal object SettingsLines {
    const val SONG_ID_OFF = "Tocca per incollare il token AudD"
    const val SONG_ID_ON = "Tieni premuto + vicino alla musica"
    const val HIDE_MEMBERS = "Niente video solo per abbonati"
    const val LASTFM_OFF = "Serve la chiave gratis di Last.fm"
    const val LASTFM_ON = "Discover Weekly, Daily Mix, radio"
    const val DIAG = "Tocca per salvarlo o mandarlo"
    const val DIAG_OFF = "Spento: non raccoglie niente"
    /** Quanto ci sta accanto a un interruttore o a un valore breve ("Da attivare"). */
    const val MAX = 34
    val all = listOf(SONG_ID_OFF, SONG_ID_ON, HIDE_MEMBERS, LASTFM_OFF, LASTFM_ON, DIAG, DIAG_OFF)
}

/** Le righe del menu dicono com'è adesso, in una riga sola: così non serve aprirle per saperlo. */
internal object SettingsSummary {
    /** Quanto ci sta in una riga senza puntini (1.402): le righe si riscrivono per starci, non si tagliano. */
    const val MAX = 32

    fun home(visible: Int, total: Int, place: String?): String =
        "$visible card su $total · " + (place?.takeIf { it.length <= 16 }?.let { "meteo di $it" } ?: "meteo qui")

    fun alerts(morning: String?, rain: Boolean, radio: String?, updates: Boolean): String {
        val on = listOfNotNull(
            morning?.let { "mattino alle $it" },
            "pioggia".takeIf { rain },
            radio?.let { "sveglia alle $it" },
            "nuove versioni".takeIf { updates },
        )
        val line = when {
            on.isEmpty() -> return "Tutte spente"
            on.joinToString(" · ").length <= MAX -> on.joinToString(" · ")
            else -> on.first() + " e altre ${on.size - 1}"
        }
        return line.replaceFirstChar { it.uppercase() }
    }
}

/**
 * Impostazioni (1.576, Antonio giro 4): in cima il tema, poi solo righe che aprono la loro pagina e dicono
 * com'è adesso. Le sezioni nell'ordine della barra in basso; sotto l'app: notifiche, account, rete e backup, informazioni.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    onOpenAutoFill: () -> Unit,
    onOpenCustomize: () -> Unit = {},
    onPickPlace: () -> Unit = {},
) {
    val context = LocalContext.current
    val theme by AppSettings.theme.collectAsState()
    val layout by AppSettings.homeLayout.collectAsState()
    val haptic = rememberHaptic()
    remember { RadioAlarm.init(context); VoiceStore.init(context) }
    AutoFill.init(context)
    val autoFillOn by AutoFill.enabled.collectAsState()
    val morning by AppSettings.morning.collectAsState()
    val rain by AppSettings.rainAlert.collectAsState()
    val updates by AppSettings.updateNotify.collectAsState()
    val canNotify = MorningWorker.canNotify(context) || Build.VERSION.SDK_INT < 33
    val alarm by RadioAlarm.settings.collectAsState()
    val voice by AppSettings.readingVoice.collectAsState()
    val wifiOnly by AppSettings.wifiOnlyDownloads.collectAsState()
    val adBlock by AppSettings.adBlock.collectAsState()
    // La località si legge dalle preferenze: si rilegge tornando dalla scelta della città.
    var place by remember { mutableStateOf(WeatherStore.manualPlace(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { place = WeatherStore.manualPlace(context) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection).pageFloor(),
        // La versione nella riga sopra il titolo (1.528): si vede senza scendere in fondo.
        topBar = { TopLevelBar(title = "Impostazioni", subtitle = "Versione ${BuildConfig.VERSION_NAME}", scrollBehavior = scrollBehavior, onBack = onBack) },
    ) { inner ->
        LazyColumn(
            state = rememberTopListState(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = inner.calculateTopPadding(),
                bottom = inner.calculateBottomPadding() + 32.dp + miniPlayerRoom(),
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "look") {
                SettingsBlock("Aspetto") {
                    // Ricarica a mano i colori di Material You (Antonio, 2026-12-03: con Theme Park di Good Lock a volte
                    // Canvas restava coi colori vecchi): la pagina si ricrea e rilegge la tavolozza del telefono.
                    val reloadColors = { haptic(Haptic.TICK); context.findActivity()?.recreate(); Unit }
                    ThemePicker(
                        theme,
                        onLongPress = { option ->
                            if (option == AppTheme.DYNAMIC) ActionBubble.show(
                                BubbleHead("Tema", "Material You"),
                                act(BubbleGroup.CAMBIA, Icons.Outlined.Refresh, "Ricarica i colori", "rilegge i colori dal telefono", onClick = reloadColors),
                            )
                        },
                    ) { option ->
                        if (theme == option && option == AppTheme.DYNAMIC) { reloadColors(); return@ThemePicker }
                        if (theme != option) haptic(Haptic.TICK)
                        AppSettings.setTheme(option)
                    }
                    RowDivider()
                    // L'alone dietro le pagine (1.646 A+B; 1.658 Spento / Fisso / Vivo nel fumetto, come la qualità video).
                    val glowMode by AppSettings.glowMode.collectAsState()
                    val pickGlow = {
                        ActionBubble.show(
                            BubbleHead("Alone", "Col risparmio energetico Vivo torna Fisso da solo"),
                            choice("Alone", *GlowMode.entries.map { m ->
                                BubbleChip(m.label, selected = m == glowMode) { AppSettings.setGlowMode(m) }
                            }.toTypedArray()),
                        )
                    }
                    SettingsItem(
                        icon = Icons.Outlined.Gradient,
                        accent = TileAccent.NEUTRAL,
                        title = "Alone",
                        subtitle = glowMode.detail,
                        value = glowMode.label,
                        showChevron = true,
                        onClick = pickGlow,
                        onLongClick = pickGlow,
                    )
                }
            }
            // Le sezioni nell'ordine della barra in basso, ognuna una riga che apre la sua pagina (1.576).
            item(key = "sections") {
                SettingsBlock("Le sezioni") {
                    MenuRow(Icons.Outlined.Dashboard, TileAccent.BLUE, "Home",
                        SettingsSummary.home(layout.visible.size, HomeCard.entries.size, place?.name)) { onOpenPage(SettingsPage.HOME) }
                    RowDivider()
                    // La sezione Note non c'è più dalla 1.314: la riga porta il nome del calendario unico (1.357).
                    MenuRow(Icons.Outlined.AutoAwesome, TileAccent.GREEN, "Agenda",
                        if (autoFillOn) "Pacchi e scadenze da soli" else "Compilazione automatica spenta",
                        onClick = onOpenAutoFill)
                    RowDivider()
                    val symbolsOn = AppSettings.noteSymbols.collectAsState().value
                    MenuRow(Icons.Outlined.EditNote, TileAccent.GREEN, "Note",
                        if (symbolsOn) "Simboli mentre scrivi: accesi" else "Simboli mentre scrivi: spenti") { onOpenPage(SettingsPage.NOTE) }
                    RowDivider()
                    val hiddenNews = AppSettings.hiddenNewsSources.collectAsState().value.size
                    MenuRow(
                        Icons.Outlined.RecordVoiceOver, TileAccent.PURPLE, "News",
                        "Voce ${voice.label} · " + when (hiddenNews) { 0 -> "tutte le fonti"; 1 -> "1 fonte nascosta"; else -> "$hiddenNews fonti nascoste" },
                    ) {
                        onOpenPage(SettingsPage.NEWS)
                    }
                    RowDivider()
                    MenuRow(Icons.Outlined.PlayCircle, TileAccent.ORANGE, "Media", "Musica, video e salvati") {
                        onOpenPage(SettingsPage.MEDIA)
                    }
                }
            }
            // L'app: Account è una riga come le altre (Antonio, giro 4), arancione se un collegamento è da sistemare.
            item(key = "app") {
                SettingsBlock("L'app") {
                    MenuRow(Icons.Outlined.NotificationsActive, TileAccent.ORANGE, "Notifiche",
                        SettingsSummary.alerts(
                            morning = morning.timeLabel.takeIf { morning.enabled },
                            rain = rain && canNotify,
                            radio = alarm.timeLabel.takeIf { alarm.enabled },
                            updates = updates && canNotify,
                        )) { onOpenPage(SettingsPage.ALERTS) }
                    RowDivider()
                    val tiles = rememberAccountTiles()
                    SettingsItem(
                        icon = Icons.Outlined.AccountCircle,
                        accent = if (tiles.any { it.state == AccountState.ATTENTION }) TileAccent.ORANGE else TileAccent.BLUE,
                        title = "Account",
                        subtitle = AccountTiles.summary(tiles),
                        attention = tiles.any { it.state == AccountState.ATTENTION },
                        showChevron = true,
                        onClick = { onOpenPage(SettingsPage.ACCOUNTS) },
                    )
                    RowDivider()
                    MenuRow(Icons.Outlined.Wifi, TileAccent.BLUE, "Rete e backup",
                        (if (wifiOnly) "Solo Wi-Fi" else "Ogni rete") + " · " + (if (adBlock) "pubblicità bloccate" else "pubblicità visibili")) {
                        onOpenPage(SettingsPage.DATA)
                    }
                    RowDivider()
                    MenuRow(Icons.Outlined.Info, TileAccent.NEUTRAL, "Informazioni", "Novità, aggiornamenti e licenze") {
                        onOpenPage(SettingsPage.INFO)
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, accent: TileAccent, title: String, subtitle: String, onClick: () -> Unit) {
    SettingsItem(icon = icon, accent = accent, title = title, subtitle = subtitle, showChevron = true, onClick = onClick)
}

/** Una sottopagina delle Impostazioni: stesso titolo grande con indietro, gruppi in card. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPageScreen(
    page: SettingsPage,
    onBack: () -> Unit,
    onOpenUpdates: () -> Unit,
    onCustomize: () -> Unit,
    onLogin: (MediaService) -> Unit,
    onPickPlace: () -> Unit,
    onOpenPage: (SettingsPage) -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection).pageFloor(),
        topBar = { TopLevelBar(title = page.title, scrollBehavior = scrollBehavior, onBack = onBack) },
    ) { inner ->
        LazyColumn(
            state = rememberTopListState(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = inner.calculateTopPadding(),
                bottom = inner.calculateBottomPadding() + 32.dp + miniPlayerRoom(),
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            when (page) {
                SettingsPage.HOME -> item { HomePage(onCustomize, onPickPlace) }
                SettingsPage.NEWS -> {
                    item { SettingsBlock("Voce di lettura") { VoicePicker() } }
                    item { SettingsBlock("Fonti · nelle News e nella Home") { NewsSourcesSettings() } }
                }
                // Musica, video, salvati (1.576): il blocco pubblicità sta in Rete e backup, lavora anche negli articoli.
                SettingsPage.MEDIA -> {
                    item { SettingsBlock("Musica") { QueueFillSetting(); RowDivider(); LastFmSetting(); RowDivider(); SongIdSetting() } }
                    item {
                        SettingsBlock("Video") {
                            AutoplaySetting()
                            RowDivider()
                            VideoFilterSettings()
                            RowDivider()
                            DislikeSettings()
                            RowDivider()
                            SponsorBlockRow { onOpenPage(SettingsPage.SPONSORBLOCK) }
                        }
                    }
                    item { SettingsBlock("Salvati") { SavedDownloadSetting() } }
                }
                // Divise per quando arrivano (1.576); le prove si fanno tenendo premuta la riga.
                SettingsPage.ALERTS -> {
                    item { SettingsBlock("Ogni giorno") { MorningSettings(); RowDivider(); RadioAlarmSetting() } }
                    item { SettingsBlock("Quando serve") { RainAlertSetting(); RowDivider(); LiveTripSettings() } }
                    item { SettingsBlock("Canvas") { UpdateNotifySetting() } }
                }
                // Il collegamento WindTre sta qui, non nella pagina SIM (Antonio): là restano solo i dati.
                SettingsPage.ACCOUNTS -> item { AccountsPage(onLogin) }
                SettingsPage.DATA -> {
                    item { SettingsBlock("Rete") { WifiOnlySetting(); RowDivider(); AdBlockSettings() } }
                    item { SettingsBlock("Backup") { BackupSettings() } }
                }
                SettingsPage.NOTE -> {
                    item { SettingsBlock("Mentre scrivi") { NoteSymbolsSetting() } }
                    item { NotePlusUse() }
                }
                SettingsPage.SPONSORBLOCK -> item { SettingsBlock("Salta i pezzi") { SponsorBlockSettings() } }
                SettingsPage.INFO -> {
                    item { AppHero(onClick = onOpenUpdates) }
                    item { InfoBlock() }
                }
            }
        }
    }
}

@Composable
private fun HomePage(onCustomize: () -> Unit, onPickPlace: () -> Unit) {
    val context = LocalContext.current
    val layout by AppSettings.homeLayout.collectAsState()
    var place by remember { mutableStateOf(WeatherStore.manualPlace(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { place = WeatherStore.manualPlace(context) }
    SettingsBlock("Home") {
        SettingsItem(
            icon = Icons.Outlined.Dashboard,
            accent = TileAccent.BLUE,
            title = "Card della Home",
            subtitle = "Quali mostrare e in che ordine",
            value = "${layout.visible.size} su ${HomeCard.entries.size}",
            showChevron = true,
            onClick = onCustomize,
        )
        RowDivider()
        SettingsItem(
            icon = Icons.Outlined.LocationOn,
            accent = TileAccent.GREEN,
            title = "Località del meteo",
            subtitle = if (place != null) "Scelta a mano" else "Dalla posizione del telefono",
            value = place?.name ?: "Automatica",
            showChevron = true,
            onClick = onPickPlace,
        )
    }
}

@Composable
private fun LastFmSetting() {
    val context = LocalContext.current
    remember { com.platinum20.dashboard.media.lastfm.LastFm.init(context) }
    val key by com.platinum20.dashboard.media.lastfm.LastFm.key.collectAsState()
    var editing by remember { mutableStateOf(false) }
    SettingsItem(
        icon = Icons.Outlined.MusicNote,
        accent = TileAccent.BLUE,
        title = "Musica simile",
        subtitle = if (key.isBlank()) SettingsLines.LASTFM_OFF else SettingsLines.LASTFM_ON,
        value = if (key.isBlank()) "Da attivare" else "Attiva",
        showChevron = true,
        onClick = { editing = true },
    )
    if (editing) {
        var value by remember { mutableStateOf(key) }
        CanvasDialog(
            onDismissRequest = { editing = false },
            title = { Text("Musica simile") },
            text = {
                Column {
                    Text(
                        "Incolla la API key di Last.fm (last.fm/api/account/create). Serve per Discover Weekly, i Daily Mix, " +
                            "le radio dei brani, Scopri e le Top 50. Resta solo su questo telefono.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        singleLine = true,
                        label = { Text("API key") },
                        colors = canvasFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                ConfirmButton(onClick = {
                    com.platinum20.dashboard.media.lastfm.LastFm.setKey(value)
                    editing = false
                    com.platinum20.dashboard.media.spotify.MadeStore.refresh(context, force = true)
                }) { Text("Fatto") }
            },
            dismissButton = { DismissButton(onClick = { editing = false }) { Text("Annulla") } },
        )
    }
}

/** Riconoscimento delle canzoni: il token di AudD si incolla qui e resta sul telefono. */
@Composable
private fun SongIdSetting() {
    val context = LocalContext.current
    SongId.init(context)
    val songToken by SongId.token.collectAsState()
    var editing by remember { mutableStateOf(false) }
    SettingsItem(
        icon = Icons.Outlined.MusicNote,
        accent = TileAccent.ORANGE,
        title = "Riconosci canzoni",
        subtitle = if (songToken.isBlank()) SettingsLines.SONG_ID_OFF else SettingsLines.SONG_ID_ON,
        value = if (songToken.isBlank()) "Da attivare" else "Attivo",
        showChevron = true,
        onClick = { editing = true },
    )
    if (editing) {
        var value by remember { mutableStateOf(songToken) }
        CanvasDialog(
            onDismissRequest = { editing = false },
            title = { Text("Riconosci canzoni") },
            text = {
                Column {
                    Text(
                        "Il token di AudD (dashboard.audd.io) resta solo su questo telefono. " +
                            "Le canzoni riconosciute partono su Spotify e finiscono nella playlist «${SongId.PLAYLIST_NAME}».",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        singleLine = true,
                        label = { Text("API token") },
                        colors = canvasFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                ConfirmButton(onClick = { SongId.setToken(value); editing = false }) { Text("Fatto") }
            },
            dismissButton = { DismissButton(onClick = { editing = false }) { Text("Annulla") } },
        )
    }
}

/** La riga di Media che apre la pagina di SponsorBlock: dice se è acceso e quanto ha fatto risparmiare. */
@Composable
private fun SponsorBlockRow(onClick: () -> Unit) {
    val context = LocalContext.current
    val enabled by AppSettings.sponsorBlock.collectAsState()
    SponsorBlock.init(context)
    val stats by SponsorBlock.stats.collectAsState()
    SettingsItem(
        icon = Icons.Outlined.FastForward,
        accent = TileAccent.GREEN,
        title = "SponsorBlock",
        subtitle = when {
            !enabled -> "Salta sponsor e intermezzi nei video"
            stats.skips == 0 -> "Cosa saltare, tipo per tipo"
            else -> "${stats.skips} salti · ${savedLabel(stats.savedMs)} risparmiati"
        },
        value = if (enabled) "Acceso" else "Spento",
        showChevron = true,
        onClick = onClick,
    )
}

/** Riempi la coda: stava in fondo alla coda, ora sta con le altre impostazioni del player. */
@Composable
private fun QueueFillSetting() {
    val on by CanvasPlayer.autoFill.collectAsState()
    SettingsItem(
        icon = Icons.AutoMirrored.Outlined.QueueMusic,
        accent = TileAccent.GREEN,
        title = "Riempi la coda in automatico",
        subtitle = "Tuoi brani Spotify a fine coda",
        onClick = { CanvasPlayer.setAutoFill(!on) },
        trailing = { CanvasSwitch(checked = on, onCheckedChange = hapticToggle { v: Boolean -> CanvasPlayer.setAutoFill(v) }) },
    )
}

@Composable
private fun InfoBlock() {
    val inApp = LocalInAppNav.current
    var showLicenses by remember { mutableStateOf(false) }
    SettingsBlock("Informazioni") {
        SettingsItem(
            icon = Icons.Outlined.Code,
            accent = TileAccent.NEUTRAL,
            title = "Codice sorgente",
            subtitle = BuildConfig.GITHUB_REPO,
            showChevron = true,
            onClick = { inApp?.openWeb("https://github.com/${BuildConfig.GITHUB_REPO}", "Codice sorgente") },
        )
        RowDivider()
        SettingsItem(
            icon = Icons.Outlined.Info,
            accent = TileAccent.NEUTRAL,
            title = "Licenze",
            subtitle = "Font, liste, meteo e voci",
            showChevron = true,
            onClick = { showLicenses = true },
        )
        RowDivider()
        DiagLogItem()
        // Il manuale vivo dei pezzi (revisione congrua 68): solo col registro per il debug acceso.
        val diag by AppSettings.diagLog.collectAsState()
        if (diag) {
            RowDivider()
            SettingsItem(
                icon = Icons.Outlined.Info,
                accent = TileAccent.NEUTRAL,
                title = "Pezzi dell'app",
                subtitle = "Ogni pezzo in una pagina",
                showChevron = true,
                onClick = { inApp?.openRoute?.invoke(com.platinum20.dashboard.Routes.PIECES) },
            )
        }
    }
    if (showLicenses) {
        CanvasDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text("Licenze") },
            text = {
                Text(
                    "Caratteri Inter e Inter Display di Rasmus Andersson, SIL Open Font License 1.1.\n\n" +
                        "Liste del blocco pubblicità: EasyList ed EasyPrivacy (CC BY-SA 3.0, GPLv3), " +
                        "filtri di uBlock Origin (GPLv3), scaricate dai loro siti.\n\n" +
                        "Dati del meteo e località: Open-Meteo.com (CC BY 4.0).\n\n" +
                        "Voci di lettura: Piper (voci paola e riccardo) con sherpa-onnx (Apache 2.0).",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = { DismissButton(onClick = { showLicenses = false }) { Text("Fatto") } },
        )
    }
}

/**
 * Il registro per il debug (1.692, interruttore 1.694): un file con cosa fa l'app, la temperatura e la CPU mentre la usi,
 * da salvare nei Download e mandare in chat quando qualcosa non va (YouTube che scalda il telefono).
 */
@Composable
private fun DiagLogItem() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun notice(text: String) = com.platinum20.dashboard.capture.CaptureFeedback.show(
        com.platinum20.dashboard.capture.CaptureNotice(
            com.platinum20.dashboard.capture.CaptureMode.NOTE, text, undo = null,
            icon = Icons.Outlined.Share, fly = false,
        ),
    )
    fun export(then: (String) -> Unit) {
        scope.launch {
            val text = runCatching { com.platinum20.dashboard.diag.DiagLog.export(context) }.getOrNull()
            if (text == null) notice("Non sono riuscito a leggere il registro") else then(text)
        }
    }
    val open = {
        ActionBubble.show(
            BubbleHead("Registro", "per il debug"),
            act(BubbleGroup.SEGNA, Icons.Outlined.SaveAlt, "Salva nei Download", "un file .txt da allegare in chat") {
                export { text ->
                    val where = saveTextToDownloads(context, stampedName("canvas-registro"), text)
                    notice(if (where != null) "Salvato in " + where.substringAfterLast('/') else "Non sono riuscito a salvarlo")
                }
            },
            act(BubbleGroup.METTI, Icons.Outlined.Share, "Manda a…", "WhatsApp, Gmail e le altre app") {
                export { text -> runCatching { shareTextFile(context, stampedName("canvas-registro"), text) } }
            },
            Slot.clear(confirm = "Tocca ancora: il registro ricomincia da zero") { com.platinum20.dashboard.diag.DiagLog.clear() },
        )
    }
    // Spento di default (Antonio, 1.694): l'interruttore lo accende; acceso, il tocco apre Salva/Manda/Svuota.
    val on by AppSettings.diagLog.collectAsState()
    val toggle = { com.platinum20.dashboard.diag.DiagLog.setEnabled(!on) }
    SettingsItem(
        icon = Icons.Outlined.BugReport,
        accent = TileAccent.NEUTRAL,
        title = "Registro per il debug",
        subtitle = if (on) SettingsLines.DIAG else SettingsLines.DIAG_OFF,
        onClick = if (on) open else toggle,
        onLongClick = if (on) open else null,
        trailing = { CanvasSwitch(checked = on, onCheckedChange = hapticToggle { toggle() }) },
    )
}

/** Titolo del gruppo fuori, righe dentro una card. */
@Composable
internal fun SettingsBlock(title: String, content: @Composable () -> Unit) {
    Column {
        SectionHeader(title)
        Spacer(Modifier.height(4.dp))
        SettingsGroup(content)
    }
}

/** La card in fondo: l'app, la sua versione e le novità. */
@Composable
private fun AppHero(onClick: () -> Unit) {
    HeroCard(onClick = onClick) {
        Row(Modifier.padding(HERO_PAD), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Brush,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Canvas", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Versione ${BuildConfig.VERSION_NAME} · novità e aggiornamenti",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                )
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
        }
    }
}

/**
 * Il tema si sceglie guardandolo: tre anteprime in miniatura (fondo, una card, il colore d'accento),
 * quella scelta ha l'anello e si ingrandisce appena.
 */
private val ThemeTileShape = RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.CARD)

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun ThemePicker(selected: AppTheme, onLongPress: (AppTheme) -> Unit = {}, onSelect: (AppTheme) -> Unit) {
    Column(Modifier.padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTheme.entries.forEach { option ->
                val on = option == selected
                val ring by animateColorAsState(
                    if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    tween(Motion.ENTER_MS, easing = Motion.Decelerate),
                    label = "themeRing",
                )
                val (bg, card, accent) = themeSwatch(option)
                // "Puro" mostra metà bianco e metà nero: di giorno e di sera.
                val fill = if (option == AppTheme.AMOLED) {
                    Brush.horizontalGradient(0f to Color.White, 0.5f to Color.White, 0.5f to Color.Black, 1f to Color.Black)
                } else SolidColor(bg)
                Column(
                    Modifier
                        .weight(1f)
                        .bouncyPress(0.94f)
                        .clip(ThemeTileShape) // Stessa curva della miniatura: il contorno in alto non viene tagliato.
                        .combinedClickable(onClick = { onSelect(option) }, onLongClick = { onLongPress(option) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(76.dp)
                            // Un solo contorno sulla forma dell'anteprima: sottile e neutro, quella scelta più spesso e
                            // del colore del tema. Niente anello staccato con lo spazio in mezzo (Antonio, 1.649).
                            .clip(ThemeTileShape)
                            .background(fill)
                            .border(if (on) 2.5.dp else 1.dp, ring, ThemeTileShape)
                            .padding(10.dp),
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(card)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(Modifier.fillMaxWidth(0.7f).height(5.dp).clip(CircleShape).background(accent))
                            Box(Modifier.fillMaxWidth(0.45f).height(5.dp).clip(CircleShape).background(accent.copy(alpha = 0.35f)))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        option.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
        AnimatedContent(
            selected.description,
            transitionSpec = { fadeIn(tween(Motion.ENTER_MS)).togetherWith(fadeOut(tween(Motion.EXIT_MS))) },
            label = "themeText",
        ) { text ->
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp),
            )
        }
    }
}

/** Fondo, card e accento di ogni tema, per le anteprime. Material You usa i colori del telefono se ci sono. */
@Composable
private fun themeSwatch(theme: AppTheme): Triple<Color, Color, Color> {
    val context = LocalContext.current
    return when (theme) {
        AppTheme.CANVAS -> Triple(Color(0xFFF5F3EE), Color.White, Color(0xFF3550E8))
        AppTheme.AMOLED -> Triple(Color.White, Color(0xFF1E1D1A), Color(0xFF9AABFF))
        AppTheme.DYNAMIC -> if (Build.VERSION.SDK_INT >= 31) {
            val scheme = androidx.compose.material3.dynamicLightColorScheme(context)
            Triple(scheme.surfaceContainer, scheme.surfaceContainerLowest, scheme.primary)
        } else {
            Triple(Color(0xFFE8EEF8), Color.White, Color(0xFF4A6FA5))
        }
    }
}

@Composable
internal fun SettingsHeader(text: String) {
    SectionHeader(text, Modifier.padding(top = 14.dp, bottom = 2.dp))
}

/** Riga che apre un'altra pagina: titolo, descrizione e freccia. */
@Composable
internal fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    accent: TileAccent = TileAccent.BLUE,
) {
    SettingsItem(icon = icon, title = title, subtitle = subtitle, showChevron = showChevron, onClick = onClick, accent = accent)
}

/** Un gruppo di righe in una card, separate da linee sottili. */
@Composable
internal fun SettingsGroup(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        // Le stesse card di vetro delle altre pagine (Antonio, 1.649).
        color = MaterialTheme.colorScheme.glassCard,
        border = glassRim(),
    ) {
        Column { content() }
    }
}

/**
 * Riga delle impostazioni: icona nel quadratino colorato, titolo, una riga di descrizione,
 * il valore attuale a destra (o un comando) e la freccia se apre un'altra pagina.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    accent: TileAccent = TileAccent.BLUE,
    /** Tenendo premuto: il fumetto con le azioni della riga (regola del tocco lungo). */
    onLongClick: (() -> Unit)? = null,
    /** Il sottotitolo in arancione: qui c'è qualcosa da sistemare. */
    attention: Boolean = false,
    /** La riga fa una cosa (esporta, dimentica): il verbo blu a destra, quarta regola delle righe (revisione congrua 59). */
    verb: String? = null,
) {
    // La riga Canvas (revisione congrua 8 e 59): stesse misure di tutte le altre righe dell'app. Un valore che si
    // tocca per cambiarlo ha la freccia accanto, come una riga che apre una pagina: si vede che si tocca.
    val showChevron = showChevron || (value != null && onClick != null)
    CanvasRow(
        title = title,
        subtitle = subtitle,
        subtitleColor = if (attention) Urgent.current else androidx.compose.ui.graphics.Color.Unspecified,
        modifier = if (onClick != null || onLongClick != null) Modifier.bouncyPress(0.98f) else Modifier,
        lead = { IconTile(icon, accent, size = 36.dp, iconSize = RowSpec.ICON - 2.dp) },
        trailing = if (value == null && trailing == null && !showChevron && verb == null) null else {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (verb != null) Text(verb, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                    if (value != null) Text(
                        value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 140.dp),
                    )
                    if (trailing != null) {
                        if (value != null) Spacer(Modifier.width(8.dp))
                        trailing()
                    }
                    if (showChevron) Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                    )
                }
            }
        },
        onClick = onClick ?: onLongClick,
        onLongClick = onLongClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MorningSettings() {
    val context = LocalContext.current
    val morning by AppSettings.morning.collectAsState()
    var pickTime by remember { mutableStateOf(false) }

    fun enable(on: Boolean) {
        AppSettings.setMorning(morning.copy(enabled = on))
        MorningWorker.schedule(context)
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) enable(true)
    }
    // Il permesso chiesto dal tasto "Invia una prova": appena concesso parte la prova.
    val testPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) MorningWorker.sendTest(context)
    }

    Column {
        val toggle = {
            if (!morning.enabled && !MorningWorker.canNotify(context) && Build.VERSION.SDK_INT >= 33) {
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                enable(!morning.enabled)
            }
        }
        val sendTest = {
            if (!MorningWorker.canNotify(context) && Build.VERSION.SDK_INT >= 33) {
                testPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                MorningWorker.sendTest(context)
            }
        }
        // L'orario sta a destra della riga; la prova col tocco lungo (1.576), non più due righe a parte.
        val actions = {
            ActionBubble.show(
                BubbleHead("Notifica del mattino", "alle ${morning.timeLabel}"),
                act(BubbleGroup.CAMBIA, Icons.Outlined.Schedule, "Cambia orario", "adesso alle ${morning.timeLabel}") { pickTime = true },
                act(BubbleGroup.CREA, Icons.Outlined.Send, "Invia una prova", "arriva subito quella di oggi") { sendTest() },
            )
        }
        SettingsItem(
            icon = Icons.Outlined.NotificationsActive,
            accent = TileAccent.ORANGE,
            title = "Notifica del mattino",
            subtitle = if (morning.enabled) "Alle ${morning.timeLabel} · meteo, impegni e notizie" else "Spenta",
            onClick = toggle,
            onLongClick = actions,
            // Accendi/spegni = interruttore e basta (revisione congrua 59): l'ora sta nella riga sotto, si cambia tenendo premuto.
            trailing = { CanvasSwitch(checked = morning.enabled, onCheckedChange = hapticToggle { toggle() }) },
        )
    }

    if (pickTime) {
        TimePickDialog(
            initial = java.time.LocalTime.of(morning.hour, morning.minute),
            onDismiss = { pickTime = false },
            title = "Orario della notifica",
        ) { t ->
            AppSettings.setMorning(morning.copy(hour = t.hour, minute = t.minute))
            MorningWorker.schedule(context)
            pickTime = false
        }
    }
}

/**
 * La voce si sceglie come il tema: tre riquadri con l'onda della voce, quella scelta ha l'anello,
 * e sotto una riga sola che dice com'è (o a che punto è il download).
 */
@Composable
private fun VoicePicker() {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val selected by AppSettings.readingVoice.collectAsState()
    remember { VoiceStore.init(context) }
    val status by VoiceStore.status.collectAsState()
    Column(Modifier.padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ReadingVoice.entries.forEach { option ->
                val on = option == selected
                val ring by animateColorAsState(
                    if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    tween(Motion.ENTER_MS, easing = Motion.Decelerate),
                    label = "voiceRing",
                )
                val state = status[option] ?: VoiceStatus.Missing
                Column(
                    Modifier
                        .weight(1f)
                        .bouncyPress(0.94f)
                        .clip(ThemeTileShape)
                        .clickable {
                            haptic(Haptic.TICK)
                            RecapSpeaker.retryNeural()
                            // Un tocco sceglie la voce e la fa sentire subito; se manca, la scarica.
                            AppSettings.setReadingVoice(option)
                            if (state == VoiceStatus.Ready) {
                                RecapSpeaker.play(context, listOf(voiceSample(option)), title = "Voce: ${option.label}")
                            } else {
                                RecapSpeaker.stop()
                                VoiceStore.download(option, context)
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(76.dp)
                            // Un solo contorno, come le miniature dei temi.
                            .clip(ThemeTileShape)
                            .background(MaterialTheme.colorScheme.glassCard)
                            .border(if (on) 2.5.dp else 1.dp, ring, ThemeTileShape)
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        VoiceWave(on, state)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        option.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
        val failure by NeuralVoice.failure.collectAsState()
        val selectedState = status[selected] ?: VoiceStatus.Missing
        val line = failure?.takeIf { selectedState == VoiceStatus.Ready }
            ?.let { "${selected.label} non parte, legge la voce del telefono: $it" }
            ?: voiceLine(selected, selectedState)
        // Un errore lungo si legge tutto con un tocco sulla riga.
        var whole by remember { mutableStateOf(false) }
        AnimatedContent(
            line,
            transitionSpec = { fadeIn(tween(Motion.ENTER_MS)).togetherWith(fadeOut(tween(Motion.EXIT_MS))) },
            label = "voiceText",
        ) { text ->
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (whole) 6 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { whole = !whole }
                    .padding(start = 4.dp, top = 8.dp),
            )
        }
    }
}

/** L'onda di una voce neurale: si riempie col download e respira piano quando è la voce scelta. */
@Composable
private fun VoiceWave(on: Boolean, state: VoiceStatus) {
    val heights = listOf(0.35f, 0.7f, 1f, 0.55f, 0.85f, 0.4f)
    val filled = when (state) {
        is VoiceStatus.Downloading -> state.progress
        VoiceStatus.Ready -> 1f
        else -> 0f
    }
    val grown by animateFloatAsState(filled, tween(Motion.ENTER_MS, easing = Motion.Decelerate), label = "voiceFill")
    val accent = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        heights.forEachIndexed { index, height ->
            val done = (index + 1f) / heights.size <= grown + 0.001f
            Box(
                Modifier
                    .weight(1f)
                    .height((34 * height).dp)
                    .clip(CircleShape)
                    .background(if (done) accent else accent.copy(alpha = 0.22f)),
            )
        }
    }
}

private fun voiceSample(voice: ReadingVoice): String =
    "Ciao, sono ${voice.label}. Ti leggo le notizie e il punto del giorno, anche senza internet."

/** La riga sotto i riquadri: com'è la voce, a che punto è il download, o perché non è partito. */
private fun voiceLine(voice: ReadingVoice, state: VoiceStatus): String = when (state) {
    is VoiceStatus.Downloading -> "Scarico ${voice.label}… ${(state.progress * 100).toInt()}%"
    is VoiceStatus.Failed -> state.message
    VoiceStatus.Waiting -> HeavyDownloads.BLOCKED
    VoiceStatus.Missing -> "${voice.description} · si scarica una volta (${voice.sizeMb} MB)"
    VoiceStatus.Ready -> "${voice.description} · tocca per sentirla"
}

/** Download pesanti solo col Wi-Fi: voci, aggiornamenti dell'app e media salvati. */
@Composable
private fun WifiOnlySetting() {
    val enabled by AppSettings.wifiOnlyDownloads.collectAsState()
    val context = LocalContext.current
    val toggle = {
        AppSettings.setWifiOnlyDownloads(!enabled)
        // I download dei salvati prendono subito la rete giusta.
        com.platinum20.dashboard.work.SavedDownloadWorker.schedule(context)
        com.platinum20.dashboard.work.SavedDownloadWorker.now(context)
    }
    SettingsItem(
        icon = Icons.Outlined.Wifi,
        accent = TileAccent.BLUE,
        title = "Scarica solo col Wi-Fi",
        subtitle = if (enabled) "Voci, salvati e aggiornamenti" else "Scarica con qualunque rete",
        onClick = toggle,
        trailing = { CanvasSwitch(checked = enabled, onCheckedChange = hapticToggle { toggle() }) },
    )
}

/** Avviso pioggia: una notifica quando sta per piovere dove sei. */
@Composable
private fun RainAlertSetting() {
    val context = LocalContext.current
    val enabled by AppSettings.rainAlert.collectAsState()

    fun set(on: Boolean) {
        AppSettings.setRainAlert(on)
        RainAlertWorker.schedule(context)
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) set(true)
    }
    val blocked = enabled && !MorningWorker.canNotify(context) && Build.VERSION.SDK_INT >= 33
    val toggle = {
        if (!enabled && !MorningWorker.canNotify(context) && Build.VERSION.SDK_INT >= 33) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            set(!enabled)
        }
    }
    SettingsItem(
        icon = Icons.Outlined.Umbrella,
        accent = TileAccent.BLUE,
        title = "Avvisami se sta per piovere",
        subtitle = when {
            blocked -> "Notifiche bloccate: tocca per consentirle"
            enabled -> "Una notifica circa mezz'ora prima, dalle 7 alle 23"
            else -> "Una notifica quando la pioggia è in arrivo"
        },
        onClick = toggle,
        trailing = { CanvasSwitch(checked = enabled && !blocked, onCheckedChange = hapticToggle { toggle() }) },
    )
}

/**
 * I media salvati sul telefono (2026-11-21, Antonio: al posto dello zaino del treno): video di YouTube ed episodi si
 * scaricano quando li salvi, col Wi-Fi se "Scarica solo col Wi-Fi" è acceso. I brani di Spotify no: sono protetti.
 */
@Composable
private fun SavedDownloadSetting() {
    val enabled by AppSettings.downloadSaved.collectAsState()
    val wifiOnly by AppSettings.wifiOnlyDownloads.collectAsState()
    val files by com.platinum20.dashboard.media.SavedDownloads.files.collectAsState()
    val context = LocalContext.current
    remember { com.platinum20.dashboard.media.SavedDownloads.init(context) }
    val ready = remember(files) { com.platinum20.dashboard.media.SavedDownloadPlan.readyLine(files.size, com.platinum20.dashboard.media.SavedDownloads.bytes()) }
    fun set(on: Boolean) {
        AppSettings.setDownloadSaved(on)
        com.platinum20.dashboard.work.SavedDownloadWorker.now(context)
    }
    SettingsItem(
        icon = Icons.Outlined.DownloadForOffline,
        accent = TileAccent.BLUE,
        title = "Scarica i salvati",
        subtitle = when {
            !enabled -> "Video e podcast salvati solo in streaming"
            ready != null -> ready
            wifiOnly -> "Video e podcast salvati, appena c'è il Wi-Fi"
            else -> "Video e podcast salvati, appena li salvi"
        },
        onClick = { set(!enabled) },
        trailing = { CanvasSwitch(checked = enabled, onCheckedChange = hapticToggle { set(it) }) },
    )
    if (enabled) {
        // 1.557 (Antonio): Full HD di default; i file pesano circa cinque volte quelli a 360p.
        val height by AppSettings.savedQuality.collectAsState()
        val quality = com.platinum20.dashboard.media.SavedQuality.of(height)
        RowDivider()
        SettingsItem(
            icon = Icons.Outlined.Hd,
            accent = TileAccent.BLUE,
            title = "Qualità dei video",
            subtitle = quality.detail,
            value = quality.label,
            showChevron = true,
            onClick = {
                ActionBubble.show(
                    BubbleHead("Qualità dei video", quality.detail),
                    choice("Qualità", *com.platinum20.dashboard.media.SavedQuality.entries.map { q ->
                        BubbleChip(q.label, selected = q == quality) {
                            AppSettings.setSavedQuality(q.height)
                            com.platinum20.dashboard.work.SavedDownloadWorker.now(context)
                        }
                    }.toTypedArray()),
                )
            },
        )
    }
}

/**
 * Il viaggio vivo: un'ora prima del treno (tre del volo) una notifica sola con minuti alla partenza, ritardo, binario e biglietto;
 * sotto, il turno dal vivo (2026-11-21): da tre quarti d'ora prima alla fine, poi il riepilogo.
 */
@Composable
private fun LiveTripSettings() {
    val context = LocalContext.current
    val trains by AppSettings.liveTrips.collectAsState()
    val shifts by AppSettings.liveShifts.collectAsState()
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pending?.invoke()
        pending = null
    }
    val needsPermission = !MorningWorker.canNotify(context) && Build.VERSION.SDK_INT >= 33
    fun change(on: Boolean, apply: (Boolean) -> Unit) {
        val done = { apply(on); com.platinum20.dashboard.work.TripLiveWorker.schedule(context) }
        if (on && needsPermission) {
            pending = done
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else done()
    }
    // La prova (Antonio, 2026-11-20): un treno finto che in un minuto e mezzo passa attesa, ritardo, viaggio
    // senza rete e arrivo, con la notifica vera. Dalla 1.576 sta nel tocco lungo della riga, non in una riga sua.
    val demo by com.platinum20.dashboard.work.TripLiveDemo.running.collectAsState()
    val toggleDemo = {
        val start = { com.platinum20.dashboard.work.TripLiveDemo.toggle(context) }
        if (needsPermission && !demo) {
            pending = start
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else start()
    }
    val trainActions = {
        ActionBubble.show(
            BubbleHead("Viaggio dal vivo"),
            act(
                BubbleGroup.CREA, Icons.Outlined.PlayCircle,
                if (demo) "Ferma la prova" else "Prova con un treno finto",
                if (demo) "il treno finto sta viaggiando" else "dalla partenza all'arrivo",
            ) { toggleDemo() },
        )
    }
    SettingsItem(
        icon = Icons.Outlined.Train,
        accent = TileAccent.BLUE,
        title = "Viaggio dal vivo",
        subtitle = when {
            demo -> "Prova: il treno finto viaggia"
            trains && needsPermission -> "Notifiche bloccate · tocca"
            trains -> "Treni, voli, bus e traghetti"
            else -> "Segue il viaggio fino all'arrivo"
        },
        onClick = { change(!trains || needsPermission, AppSettings::setLiveTrips) },
        onLongClick = trainActions,
        trailing = { CanvasSwitch(checked = trains && !needsPermission, onCheckedChange = hapticToggle { change(it, AppSettings::setLiveTrips) }) },
    )
    RowDivider()
    SettingsItem(
        icon = Icons.Outlined.Schedule,
        accent = TileAccent.BLUE,
        title = "Turno dal vivo",
        subtitle = if (shifts) SHIFT_LIVE_ON else SHIFT_LIVE_OFF,
        onClick = { change(!shifts, AppSettings::setLiveShifts) },
        trailing = { CanvasSwitch(checked = shifts && !needsPermission, onCheckedChange = hapticToggle { change(it, AppSettings::setLiveShifts) }) },
    )
}

/** Aggiornamenti automatici: si installano da soli, o arriva l'avviso dove Android non lo permette. */
@Composable
private fun UpdateNotifySetting() {
    val context = LocalContext.current
    val enabled by AppSettings.updateNotify.collectAsState()

    fun set(on: Boolean) {
        AppSettings.setUpdateNotify(on)
        UpdateCheckWorker.schedule(context)
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) set(true)
    }
    // Quando si installano da soli le notifiche non servono.
    val silent = ApkInstaller.canInstallSilently(context)
    val blocked = enabled && !silent && !MorningWorker.canNotify(context) && Build.VERSION.SDK_INT >= 33
    val toggle = {
        if (!silent && !MorningWorker.canNotify(context) && Build.VERSION.SDK_INT >= 33) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            set(!enabled)
        }
    }
    SettingsItem(
        icon = Icons.Outlined.SystemUpdate,
        accent = TileAccent.NEUTRAL,
        title = "Aggiornamenti automatici",
        subtitle = when {
            silent -> "Si installano da soli quando non usi l'app"
            blocked -> "Notifiche bloccate: tocca per consentirle"
            else -> "Una notifica quando esce un aggiornamento"
        },
        onClick = toggle,
        trailing = { CanvasSwitch(checked = enabled && !blocked, onCheckedChange = hapticToggle { toggle() }) },
    )
}

/** I filtri di Video (prima chip nella pagina): si scelgono una volta e restano. */
/** Le fonti delle News: spente quelle nascoste tenendo premuta una notizia ("Nascondi ANSA"). */
@Composable
private fun NewsSourcesSettings() {
    val hidden by AppSettings.hiddenNewsSources.collectAsState()
    // Quante storie dà oggi ogni fonte: l'unico motivo per guardare questa lista (punto 51).
    val news by com.platinum20.dashboard.news.NewsStore.result.collectAsState()
    LaunchedEffect(Unit) { if (news == null) com.platinum20.dashboard.news.NewsStore.restore() }
    val counts = remember(news) { com.platinum20.dashboard.news.NewsStories.todayBySource(news?.items.orEmpty(), java.time.LocalDate.now()) }
    com.platinum20.dashboard.news.NewsSources.all.forEachIndexed { index, source ->
        if (index > 0) RowDivider()
        val on = source.id !in hidden
        SettingsItem(
            icon = Icons.Outlined.Newspaper,
            accent = TileAccent.NEUTRAL,
            title = source.name,
            subtitle = if (on) com.platinum20.dashboard.news.NewsStories.todayLabel(counts[source.id] ?: 0) else "Nascosta",
            onClick = { AppSettings.setNewsSourceHidden(source.id, on) },
            trailing = { CanvasSwitch(checked = on, onCheckedChange = hapticToggle { v: Boolean -> AppSettings.setNewsSourceHidden(source.id, !v) }) },
        )
    }
}

@Composable
private fun VideoFilterSettings() {
    val shorts by AppSettings.hideShorts.collectAsState()
    val live by AppSettings.hideLive.collectAsState()
    val members by AppSettings.hideMembers.collectAsState()
    SettingsItem(
        icon = Icons.Outlined.OndemandVideo,
        accent = TileAccent.ORANGE,
        title = "Escludi Shorts",
        subtitle = "Niente Shorts in Video",
        onClick = { AppSettings.setHideShorts(!shorts) },
        trailing = { CanvasSwitch(checked = shorts, onCheckedChange = hapticToggle { on: Boolean -> AppSettings.setHideShorts(on) }) },
    )
    RowDivider()
    SettingsItem(
        icon = Icons.Outlined.LiveTv,
        accent = TileAccent.ORANGE,
        title = "Escludi live",
        subtitle = "Niente dirette in Video",
        onClick = { AppSettings.setHideLive(!live) },
        trailing = { CanvasSwitch(checked = live, onCheckedChange = hapticToggle { on: Boolean -> AppSettings.setHideLive(on) }) },
    )
    RowDivider()
    SettingsItem(
        icon = Icons.Outlined.Lock,
        accent = TileAccent.ORANGE,
        title = "Escludi video per membri",
        subtitle = SettingsLines.HIDE_MEMBERS,
        onClick = { AppSettings.setHideMembers(!members) },
        trailing = { CanvasSwitch(checked = members, onCheckedChange = hapticToggle { on: Boolean -> AppSettings.setHideMembers(on) }) },
    )
}

/** Finita la coda parte un video proposto: vale per tutto il player, sta in Riproduzione. */
/** -> diventa →, 1/2 diventa ½ (idea Notion 11): il tasto indietro subito dopo lo rimette com'era. */
@Composable
private fun NoteSymbolsSetting() {
    val on by AppSettings.noteSymbols.collectAsState()
    SettingsItem(
        icon = Icons.Outlined.EditNote,
        accent = TileAccent.GREEN,
        title = "Simboli da soli",
        subtitle = "-> diventa →, 1/2 diventa ½",
        onClick = { AppSettings.setNoteSymbols(!on) },
        trailing = { CanvasSwitch(checked = on, onCheckedChange = hapticToggle { v: Boolean -> AppSettings.setNoteSymbols(v) }) },
    )
}

/**
 * Il + della nota, quanto lo usi (giro 4, proposta 13): ogni cosa con le volte che l'hai usata. Dopo 30 giorni quelle
 * mai usate lo dicono, e «Togli» le leva dal + (tutto resta: «Rimetti» la riporta).
 */
@Composable
private fun NotePlusUse() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { com.platinum20.dashboard.usage.FeatureUse.init(context) }
    val st by com.platinum20.dashboard.usage.FeatureUse.state.collectAsState()
    val ready = com.platinum20.dashboard.usage.FeatureUse.ready(st.since, System.currentTimeMillis())
    // Prima le mai usate (quelle da decidere), poi dalla più usata.
    val rows = NOTE_PLUS.sortedWith(compareBy<String> { (st.counts[it] ?: 0) > 0 }.thenByDescending { st.counts[it] ?: 0 })
    SettingsBlock("Nel + della nota") {
        rows.forEachIndexed { i, label ->
            if (i > 0) RowDivider()
            val hidden = label in st.hidden
            val count = st.counts[label] ?: 0
            SettingsItem(
                icon = notePlusIcon(label),
                accent = TileAccent.NEUTRAL,
                title = label,
                subtitle = com.platinum20.dashboard.usage.FeatureUse.line(count, hidden, ready),
                attention = ready && count == 0 && !hidden,
                verb = if (hidden) "Rimetti" else "Togli",
                onClick = { com.platinum20.dashboard.usage.FeatureUse.setHidden(context, label, !hidden) },
            )
        }
    }
}

@Composable
private fun AutoplaySetting() {
    val autoplay by AppSettings.autoplayNext.collectAsState()
    SettingsItem(
        icon = Icons.Outlined.SkipNext,
        accent = TileAccent.ORANGE,
        title = "Riproduci il video successivo",
        subtitle = "Dopo un video, parte un proposto",
        onClick = { AppSettings.setAutoplayNext(!autoplay) },
        trailing = { CanvasSwitch(checked = autoplay, onCheckedChange = hapticToggle { on: Boolean -> AppSettings.setAutoplayNext(on) }) },
    )
}

/**
 * SponsorBlock: acceso o spento e, sotto, ogni tipo di segmento con le quattro scelte
 * dell'estensione ufficiale (salta da solo, tasto, solo nella barra, ignora).
 */
@Composable
private fun SponsorBlockSettings() {
    val context = LocalContext.current
    val enabled by AppSettings.sponsorBlock.collectAsState()
    val actions by AppSettings.sponsorActions.collectAsState()
    SponsorBlock.init(context)
    val stats by SponsorBlock.stats.collectAsState()
    SettingsItem(
        icon = Icons.Outlined.FastForward,
        accent = TileAccent.GREEN,
        title = "SponsorBlock",
        subtitle = when {
            !enabled -> "Spento"
            stats.skips == 0 -> "Salta sponsor e intermezzi nei video"
            else -> "${stats.skips} salti · ${savedLabel(stats.savedMs)} risparmiati"
        },
        onClick = { AppSettings.setSponsorBlock(!enabled) },
        trailing = { CanvasSwitch(checked = enabled, onCheckedChange = hapticToggle { on: Boolean -> AppSettings.setSponsorBlock(on) }) },
    )
    AnimatedVisibility(
        visible = enabled,
        enter = expandVertically(tween(Motion.ENTER_MS, easing = Motion.Decelerate)) + fadeIn(tween(Motion.ENTER_MS)),
        exit = shrinkVertically(tween(Motion.ENTER_MS - 80, easing = Motion.Accelerate)) + fadeOut(tween(Motion.EXIT_MS)),
    ) { Column {
        SbCategory.entries.forEach { category ->
            RowDivider()
            SponsorCategoryRow(category, actions[category] ?: category.default)
        }
    } }
}

/** Una riga per tipo di segmento: il colore della barra, cosa contiene e la scelta di adesso. */
@Composable
private fun SponsorCategoryRow(category: SbCategory, action: SbAction) {
    val color = Color(category.color)
    Row(
        Modifier
            .fillMaxWidth()
            .bouncyPress(0.98f)
            .clickable {
                ActionBubble.show(
                    BubbleHead("Sponsor nei video", category.actionDetail(action)),
                    choice(category.label, *category.actions.map { c ->
                        BubbleChip(category.actionLabel(c), selected = c == action) { AppSettings.setSponsorAction(category, c) }
                    }.toTypedArray()),
                )
            }
            .heightIn(min = 56.dp)
            .padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(category.label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                category.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            category.shortLabel(action),
            style = MaterialTheme.typography.bodyMedium,
            color = if (action == SbAction.OFF) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
    }
}

private fun sponsorIcon(action: SbAction): ImageVector = when (action) {
    SbAction.AUTO -> Icons.Outlined.FastForward
    SbAction.MANUAL -> Icons.Outlined.TouchApp
    SbAction.SHOW -> Icons.Outlined.LinearScale
    SbAction.OFF -> Icons.Outlined.Block
}

/** Tempo risparmiato: "40 s", "12 min", "3 h 5 min". */
internal fun savedLabel(ms: Long): String {
    val minutes = ms / 60_000
    return when {
        ms < 60_000 -> "${ms / 1000} s"
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0L -> "${minutes / 60} h"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }
}

/** Return YouTube Dislike: i Non mi piace stimati accanto ai Mi piace nella pagina del video. */
@Composable
private fun DislikeSettings() {
    val enabled by AppSettings.dislikes.collectAsState()
    SettingsItem(
        icon = Icons.Outlined.ThumbDown,
        accent = TileAccent.ORANGE,
        title = "Mostra i Non mi piace",
        subtitle = "Stima di Return YouTube Dislike",
        onClick = { AppSettings.setDislikes(!enabled) },
        trailing = { CanvasSwitch(checked = enabled, onCheckedChange = hapticToggle { on: Boolean -> AppSettings.setDislikes(on) }) },
    )
}

/** Blocco pubblicità nei player di YouTube e Spotify (spostato qui da Media). */
@Composable
private fun AdBlockSettings() {
    val enabled by AppSettings.adBlock.collectAsState()
    val blocked by AdBlocker.blocked.collectAsState()
    val toggle = { on: Boolean -> AppSettings.setAdBlock(on) }
    SettingsItem(
        icon = Icons.Outlined.Shield,
        accent = TileAccent.PURPLE,
        title = "Blocco pubblicità",
        subtitle = if (enabled) "Player e articoli · $blocked bloccate" else "Spento",
        onClick = { toggle(!enabled) },
        trailing = { CanvasSwitch(checked = enabled, onCheckedChange = hapticToggle(toggle)) },
    )
    if (enabled) {
        RowDivider()
        AdBlockListsRow()
    }
}

/** Le liste dei filtri del blocco pubblicità, sotto l'interruttore quando è acceso. */
@Composable
private fun AdBlockListsRow() {
    val status by AdBlocker.status.collectAsState()
    SettingsItem(
        icon = Icons.Outlined.FilterList,
        accent = TileAccent.NEUTRAL,
        title = "Liste dei filtri",
        subtitle = adBlockStatusText(status),
        trailing = {
            CanvasButton("Aggiorna", { AdBlocker.updateNow() }, enabled = !status.updating)
        },
    )
}

/** "EasyList, EasyPrivacy e uBlock Origin · 163.784 regole · aggiornate il 22 ott". */
private fun adBlockStatusText(status: AdBlocker.Status): String {
    val parts = mutableListOf<String>()
    when {
        status.updating -> parts += "Aggiornamento in corso…"
        !status.ready -> parts += "Caricamento delle liste…"
        else -> parts += "%,d regole".format(Locale.ITALY, status.rules)
    }
    parts += status.updatedAt?.let {
        "aggiornate il " + SimpleDateFormat("d MMM", Locale.ITALIAN).format(Date(it))
    } ?: "liste incluse nell'app"
    status.lastError?.let { parts += it }
    return parts.joinToString(" · ").replaceFirstChar { it.uppercase() }
}

/** Sottotitoli di "Turno dal vivo": corti, per stare su una riga (prima finivano coi puntini). */
internal const val SHIFT_LIVE_ON = "Da 45 minuti prima a fine turno"
internal const val SHIFT_LIVE_OFF = "Ti segue il turno fino alla fine"
