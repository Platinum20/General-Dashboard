package com.platinum20.dashboard

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.platinum20.dashboard.adblock.AdBlocker
import com.platinum20.dashboard.media.spotify.SpotifyPlayer
import com.platinum20.dashboard.net.DiskCache
import com.platinum20.dashboard.net.WebFetcher
import com.platinum20.dashboard.news.NewsStore
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.settings.AppSettings
import com.platinum20.dashboard.ui.theme.GeneralDashboardTheme
import com.platinum20.dashboard.ui.theme.isAppInDarkTheme
import com.platinum20.dashboard.work.MorningWorker
import com.platinum20.dashboard.work.RainAlertWorker
import com.platinum20.dashboard.work.UpdateCheckWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Solo per il giro fotografico (ScreenshotTour): apre una pagina profonda per rotta, senza toccare la UI. */
@androidx.annotation.VisibleForTesting
internal var tourNavigate: ((String) -> Unit)? = null

class MainActivity : ComponentActivity() {
    private val openRequest = mutableStateOf<OpenRequest?>(null)

    /** Video di YouTube a schermo intero: i tasti del volume mostrano la barra del player, non quella di sistema. */
    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent): Boolean =
        com.platinum20.dashboard.ui.screens.FullscreenVolume.onKey(this, keyCode) || super.onKeyDown(keyCode, event)

    override fun onKeyUp(keyCode: Int, event: android.view.KeyEvent): Boolean =
        (com.platinum20.dashboard.ui.screens.FullscreenVolume.active &&
            com.platinum20.dashboard.ui.screens.FullscreenVolume.isVolumeKey(keyCode)) || super.onKeyUp(keyCode, event)

    /**
     * Registro per il debug: app in primo piano o no, e quanti fotogrammi disegna la finestra (FrameMetrics
     * conta quelli fatti, non ne chiede altri: un'animazione che non si ferma mai si vede da qui).
     */
    private fun watchForDiag() {
        val frames = android.view.Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
            com.platinum20.dashboard.diag.DiagLog.frame(metrics.getMetric(android.view.FrameMetrics.TOTAL_DURATION))
        }
        val handler = android.os.Handler(android.os.HandlerThread("CanvasDiagFrames").apply { start() }.looper)
        lifecycle.addObserver(androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_START -> {
                    com.platinum20.dashboard.diag.DiagLog.setForeground(true)
                    // Un giorno nuovo con l'app aperta: Cestino e note che si rifanno da sole (idee Notion 1 e 3).
                    runCatching { com.platinum20.dashboard.notes.NotesStore.init(this); com.platinum20.dashboard.notes.NotesStore.daily() }
                }
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> com.platinum20.dashboard.diag.DiagLog.setForeground(false)
                // Solo col registro acceso: altrimenti ogni fotogramma sveglierebbe un thread per niente.
                androidx.lifecycle.Lifecycle.Event.ON_RESUME ->
                    if (com.platinum20.dashboard.diag.DiagLog.on) runCatching { window.addOnFrameMetricsAvailableListener(frames, handler) }
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> runCatching { window.removeOnFrameMetricsAvailableListener(frames) }
                androidx.lifecycle.Lifecycle.Event.ON_DESTROY -> handler.looper.quitSafely()
                else -> Unit
            }
        })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Un solo caricatore di immagini che sa anche fare i fotogrammi dei video del telefono (1.493).
        // Solo la prima volta: se l'attività rinasce (o un'altra l'ha già creato) Coil rifiuterebbe con un errore.
        runCatching {
            coil3.SingletonImageLoader.setSafe { ctx ->
                coil3.ImageLoader.Builder(ctx).components { add(coil3.video.VideoFrameDecoder.Factory()) }.build()
            }
        }
        AppSettings.init(this)
        com.platinum20.dashboard.diag.DiagLog.init(this)
        watchForDiag()
        com.platinum20.dashboard.trips.TrainLive.init(this)
        // Le note di esempio (2026-11-24): una volta sola, per vedere Home e editor pieni.
        com.platinum20.dashboard.notes.ExampleNotes.seedOnce(this)
        // Gli avvisi dei posti delle note: il sistema li perde, si rimettono a ogni avvio (idea 11).
        runCatching { com.platinum20.dashboard.notes.NotePlaces.registerAll(this) }
        WebFetcher.init(this)
        DiskCache.init(this)
        // Le liste del blocco pubblicità si caricano in sottofondo, pronte per la prima pagina web.
        AdBlocker.init(this)
        // La coda di ascolto ritrovata com'era.
        com.platinum20.dashboard.media.CanvasPlayer.init(this)
        // Il riproduttore di Spotify si accende con l'app e resta pronto: il play parte subito.
        com.platinum20.dashboard.media.spotify.SpotifyAuth.init(this)
        com.platinum20.dashboard.media.youtube.YouTubeStore.init(this)
        if (com.platinum20.dashboard.media.spotify.SpotifyAuth.connected.value) com.platinum20.dashboard.media.spotify.SpotifyPlayer.start(this)
        if (savedInstanceState == null) openRequest.value = OpenRequest.from(intent)
        // YouTube uguale al PC: Guarda più tardi = Note, Mi piace, cronologia (solo con l'accesso fatto nell'app).
        com.platinum20.dashboard.media.youtube.YtSync.start(this)
        lifecycle.addObserver(androidx.lifecycle.LifecycleEventObserver { _, event ->
            // Promemoria = eventi: quelli nuovi passano nel calendario del telefono all'apertura e all'uscita.
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START || event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                com.platinum20.dashboard.calendar.PromemoriaMove.runLater(this)
            }
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START) com.platinum20.dashboard.media.youtube.YtSync.foreground(this)
            // Spotify pronto mentre l'app è aperta; chiusa e in silenzio, il suo riproduttore si spegne (batteria).
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START) com.platinum20.dashboard.media.spotify.SpotifyPlayer.setBackground(this, false)
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) com.platinum20.dashboard.media.spotify.SpotifyPlayer.setBackground(this, true)
        })
        // Lavori in background: notifica del mattino e controllo aggiornamenti.
        // Programmarli avvia WorkManager e il suo database: fuori dal thread principale, il primo frame arriva prima.
        val app = applicationContext
        lifecycleScope.launch(Dispatchers.Default) {
            runCatching {
                // Il vecchio giro orario di aggiornamento non c'è più: via anche se era ancora programmato sul telefono.
                androidx.work.WorkManager.getInstance(app).cancelUniqueWork("dashboard_refresh")
                MorningWorker.schedule(app)
                RainAlertWorker.schedule(app)
                com.platinum20.dashboard.work.TripLiveWorker.schedule(app)
                com.platinum20.dashboard.media.SavedDownloads.init(app)
                com.platinum20.dashboard.work.SavedDownloadWorker.schedule(app)
                com.platinum20.dashboard.work.SavedDownloadWorker.now(app)
                UpdateCheckWorker.schedule(app)
                com.platinum20.dashboard.mail.MailStore.init(app)
                if (com.platinum20.dashboard.mail.MailStore.connected()) com.platinum20.dashboard.work.MailWorker.schedule(app)
                // WindTre e Creators Pro: il giro che tiene vivo l'accesso (si accende solo se collegato).
                com.platinum20.dashboard.settings.Leftovers.clean(app)
                com.platinum20.dashboard.work.KeepAliveWorker.update(app)
                com.platinum20.dashboard.shifts.ShiftStore.init(app)
                if (com.platinum20.dashboard.shifts.ShiftStore.linked.value) com.platinum20.dashboard.work.ShiftWorker.schedule(app)
            }
        }
        // Le notizie salvate tornano in memoria subito, così News e Oggi non partono vuote.
        lifecycleScope.launch { NewsStore.restore() }
        enableEdgeToEdge()
        setContent {
            val theme by AppSettings.theme.collectAsState()
            val dark = isAppInDarkTheme(theme)

            // Icone della barra di stato chiare o scure in base al tema scelto, non solo al sistema.
            DisposableEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            GeneralDashboardTheme(theme = theme) {
                com.platinum20.dashboard.shell.AppRoot(
                    openRequest = openRequest.value,
                    onOpenHandled = { openRequest.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        OpenRequest.from(intent)?.let { openRequest.value = it }
    }

}
