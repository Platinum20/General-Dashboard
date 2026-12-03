package com.platinum20.dashboard.diag

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.system.Os
import android.system.OsConstants
import androidx.core.content.ContextCompat
import com.platinum20.dashboard.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicInteger

/**
 * Il registro per il debug (Antonio, 1.692: "YouTube scalda il telefono, voglio mandarti un log").
 * Scrive in un file dell'app cosa succede (pagine, player, decoder, pagine web nascoste, lavori in
 * background) e, ogni [SAMPLE_MS] mentre l'app è aperta o qualcosa suona, un campione: temperatura
 * della batteria, stato termico, CPU dell'app e i thread che la usano, fotogrammi disegnati, video.
 * Leggero: un file e qualche lettura di /proc ogni 15 secondi, niente quando l'app è ferma.
 * Spento di default ([com.platinum20.dashboard.settings.AppSettings.diagLog], 1.694): da spento non scrive niente
 * e il file viene cancellato.
 * Si esporta da Impostazioni › Informazioni › Registro per il debug, con in fondo il logcat dell'app.
 */
object DiagLog {
    private const val SAMPLE_MS = 15_000L
    private const val MAX_BYTES = 1_500_000L
    private const val FILE = "registro.txt"
    private const val OLD = "registro-prima.txt"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pending = StringBuilder()
    private val time = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss.SSS")
    @Volatile private var dir: File? = null
    @Volatile private var app: Context? = null
    private var started = false

    /** Si raccoglie solo con l'interruttore acceso in Informazioni. */
    val on: Boolean get() = com.platinum20.dashboard.settings.AppSettings.diagLog.value

    /** MainActivity visibile: si campiona anche senza musica (le animazioni della UI scaldano pure loro). */
    @Volatile var foreground = false
        private set

    /** Fotogrammi che l'app ha disegnato dall'ultimo campione (FrameMetrics, non ne chiede di nuovi). */
    private val frames = AtomicInteger()
    private val slowFrames = AtomicInteger()

    // Ultimo campione, per le differenze.
    @Volatile private var lastThreads: Map<Int, DiagParse.ThreadTicks> = emptyMap()
    private var lastProcTicks = -1L
    private var lastAt = 0L

    fun init(context: Context) {
        synchronized(this) {
            if (started) return
            started = true
        }
        val ctx = context.applicationContext
        app = ctx
        com.platinum20.dashboard.settings.AppSettings.init(ctx)
        dir = File(ctx.filesDir, "diag").apply { mkdirs() }
        if (!on) wipe()
        event("avvio", "processo ${Process.myPid()} · Canvas ${BuildConfig.VERSION_NAME}")
        runCatching { listenSystem(ctx) }
        scope.launch {
            while (true) {
                // Spento: il ciclo dorme finché non lo riaccendi (niente risvegli ogni 15 secondi).
                if (!on) {
                    com.platinum20.dashboard.settings.AppSettings.diagLog.first { it }
                    lastAt = 0
                    lastProcTicks = -1
                }
                delay(SAMPLE_MS)
                if (on && (foreground || DiagExo.playing)) runCatching { sample(ctx) }.onFailure { event("errore", "campione: ${it.message}") }
                flush()
            }
        }
    }

    /** Una riga nel registro. Sicura da qualunque thread; se il registro non è partito resta in memoria. */
    fun event(tag: String, text: String) {
        if (!on) return
        val line = LocalDateTime.now().format(time) + "  " + tag.padEnd(10) + text.replace('\n', ' ') + "\n"
        val big: Boolean
        synchronized(pending) {
            pending.append(line)
            big = pending.length > 64_000
        }
        if (big) scope.launch { flush() }
    }

    /** Un lavoro in background che parte (aggiornamenti, posta, turni...): spesso si sovrappone al video. */
    fun work(context: Context, name: String) {
        init(context)
        event("lavoro", name)
    }

    fun setForeground(visible: Boolean) {
        if (foreground == visible) return
        foreground = visible
        event("app", if (visible) "in primo piano" else "in background")
        if (!visible) scope.launch { flush() }
    }

    /** Dalla finestra di MainActivity: ogni fotogramma disegnato, e se ci ha messo più di 16 ms. */
    fun frame(totalNanos: Long) {
        if (!on) return
        frames.incrementAndGet()
        if (totalNanos > 16_700_000L) slowFrames.incrementAndGet()
    }

    @Synchronized
    private fun flush() {
        val d = dir ?: return
        val text = synchronized(pending) {
            if (pending.isEmpty()) return
            pending.toString().also { pending.setLength(0) }
        }
        runCatching {
            val file = File(d, FILE)
            if (file.length() > MAX_BYTES) {
                val old = File(d, OLD)
                old.delete()
                file.renameTo(old)
            }
            File(d, FILE).appendText(text)
        }
    }

    /** Acceso o spento dall'interruttore: spento, il registro sparisce dal telefono. */
    fun setEnabled(enabled: Boolean) {
        com.platinum20.dashboard.settings.AppSettings.setDiagLog(enabled)
        if (enabled) {
            event("registro", "acceso · Canvas ${BuildConfig.VERSION_NAME}")
            scope.launch { flush() }
        } else {
            scope.launch { wipe() }
        }
    }

    private fun wipe() {
        synchronized(pending) { pending.setLength(0) }
        dir?.let { File(it, FILE).delete(); File(it, OLD).delete() }
        lastThreads = emptyMap()
        lastProcTicks = -1
        lastAt = 0
    }

    /** Ricomincia da zero (prima di una prova: svuota, guarda un video 10 minuti, manda). */
    fun clear() {
        scope.launch {
            wipe()
            event("registro", "svuotato")
            flush()
        }
    }

    /** Il testo da mandare: chi è il telefono, le impostazioni che contano, il registro e il logcat dell'app. */
    suspend fun export(context: Context): String = withContext(Dispatchers.IO) {
        init(context)
        flush()
        val d = dir
        buildString {
            append(header(context.applicationContext))
            append("\n=== REGISTRO ===\n")
            d?.let { File(it, OLD) }?.takeIf { it.exists() }?.let { append(it.readText()) }
            d?.let { File(it, FILE) }?.takeIf { it.exists() }?.let { append(it.readText()) }
            append("\n=== LOGCAT (solo Canvas) ===\n")
            append(logcat())
        }
    }

    private fun header(context: Context): String = buildString {
        append("Canvas ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · registro per il debug\n")
        append("Creato ${LocalDateTime.now()}\n")
        append("Telefono ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE}) · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n")
        runCatching { append("Chip ${if (Build.VERSION.SDK_INT >= 31) Build.SOC_MANUFACTURER + " " + Build.SOC_MODEL else Build.HARDWARE}\n") }
        runCatching {
            val display = ContextCompat.getDisplayOrDefault(context)
            append("Schermo ${display.refreshRate.toInt()} Hz\n")
        }
        runCatching {
            val pm = context.getSystemService(PowerManager::class.java)
            append("Risparmio energetico ${if (pm.isPowerSaveMode) "attivo" else "spento"}\n")
        }
        runCatching {
            val s = com.platinum20.dashboard.settings.AppSettings
            append("Tema ${s.theme.value} · alone ${s.glowMode.value} · prossimo video da solo ${s.autoplayNext.value} · blocco pubblicità ${s.adBlock.value}\n")
        }
        runCatching {
            val yt = com.platinum20.dashboard.media.Accounts.isLoggedIn(com.platinum20.dashboard.media.MediaService.YOUTUBE)
            val sp = com.platinum20.dashboard.media.Accounts.isLoggedIn(com.platinum20.dashboard.media.MediaService.SPOTIFY)
            append("Accesso YouTube $yt · Spotify $sp\n")
        }
    }

    /** Il logcat del solo processo di Canvas (Android lo concede senza permessi): decoder, GC, fotogrammi saltati. */
    private suspend fun logcat(): String = withTimeoutOrNull(8_000) {
        runCatching {
            // Molte righe, poi via il rumore di Android (posizione dello schermo del video a ogni fotogramma):
            // prima ne restavano solo 9 minuti.
            val p = ProcessBuilder("logcat", "-d", "-v", "threadtime", "-t", "40000", "--pid=${Process.myPid()}")
                .redirectErrorStream(true).start()
            val lines = p.inputStream.bufferedReader().use { r -> r.lineSequence().filterNot(DiagParse::isNoise).toList() }
            lines.takeLast(8000).joinToString("\n", postfix = "\n")
        }.getOrElse { "logcat non disponibile: ${it.message}\n" }
    } ?: "logcat non ha risposto\n"

    private fun listenSystem(context: Context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                event(
                    "sistema",
                    when (intent.action) {
                        Intent.ACTION_SCREEN_ON -> "schermo acceso"
                        Intent.ACTION_SCREEN_OFF -> "schermo spento"
                        Intent.ACTION_POWER_CONNECTED -> "in carica"
                        Intent.ACTION_POWER_DISCONNECTED -> "staccato dalla carica"
                        PowerManager.ACTION_POWER_SAVE_MODE_CHANGED ->
                            "risparmio energetico " + if (c.getSystemService(PowerManager::class.java).isPowerSaveMode) "attivo" else "spento"
                        else -> intent.action.orEmpty()
                    },
                )
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        if (Build.VERSION.SDK_INT >= 29) {
            context.getSystemService(PowerManager::class.java).addThermalStatusListener(ContextCompat.getMainExecutor(context)) {
                event("termico", "stato ${DiagParse.thermalName(it)} ($it)")
            }
        }
    }

    private fun sample(context: Context) {
        val now = SystemClock.elapsedRealtime()
        val seconds = if (lastAt > 0) (now - lastAt) / 1000.0 else 0.0
        lastAt = now
        val parts = mutableListOf<String>()

        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let { b ->
            val temp = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            val level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val plugged = b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
            if (temp != Int.MIN_VALUE) parts += "batteria %.1f°C %d%%%s".format(temp / 10.0, level * 100 / scale, if (plugged) " in carica" else "")
        }
        val pm = context.getSystemService(PowerManager::class.java)
        if (Build.VERSION.SDK_INT >= 29) {
            val status = pm.currentThermalStatus
            var t = "termico ${DiagParse.thermalName(status)}"
            if (Build.VERSION.SDK_INT >= 30) {
                val headroom = pm.getThermalHeadroom(10)
                if (!headroom.isNaN()) t += " margine %.2f".format(headroom)
            }
            parts += t
        }

        val clk = runCatching { Os.sysconf(OsConstants._SC_CLK_TCK) }.getOrDefault(100L)
        val threads = readThreads()
        // Il totale dal processo, non dalla somma dei thread: un thread finito toglieva i suoi tick (-1874%).
        val procTicks = runCatching { DiagParse.threadTicks(File("/proc/self/stat").readText())?.ticks }.getOrNull() ?: -1L
        if (seconds > 0 && lastProcTicks >= 0 && procTicks >= lastProcTicks) {
            parts += "CPU app ${DiagParse.percent(procTicks - lastProcTicks, clk, seconds)}% di un core"
            val top = DiagParse.topThreads(lastThreads, threads, clk, seconds)
            if (top.isNotEmpty()) parts += "thread: " + top.joinToString(", ") { "${it.first} ${it.second}%" }
            heavyWork(top)
        }
        lastThreads = threads
        lastProcTicks = procTicks
        parts += "${threads.size} thread"

        val f = frames.getAndSet(0)
        val slow = slowFrames.getAndSet(0)
        if (seconds > 0) parts += "UI %.0f fps (%d lenti)".format(f / seconds, slow)

        DiagExo.summary()?.let { parts += it }
        val rt = Runtime.getRuntime()
        parts += "heap ${(rt.totalMemory() - rt.freeMemory()) / 1_048_576} MB"
        runCatching {
            val am = context.getSystemService(ActivityManager::class.java)
            val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            if (mi.lowMemory) parts += "memoria del telefono bassa"
        }
        if (pm.isPowerSaveMode) parts += "risparmio energetico"
        event("campione", parts.joinToString(" · "))
    }

    /**
     * I lavori in sottofondo hanno tutti lo stesso nome ("DefaultDispatch"): quando pesano si fotografa cosa stanno
     * facendo, cioè le prime righe del codice di Canvas nei loro thread (e nel thread principale se è lui a pesare).
     */
    private fun heavyWork(top: List<Pair<String, Int>>) {
        val busyWorkers = top.any { it.first.startsWith("DefaultDispatch") && it.second >= 15 }
        val busyMain = top.any { it.first == mainName && it.second >= 30 }
        if (!busyWorkers && !busyMain) return
        val seen = HashSet<String>()
        Thread.getAllStackTraces().forEach { (thread, stack) ->
            val worker = thread.name.startsWith("DefaultDispatcher") && thread.state == Thread.State.RUNNABLE
            val main = thread === android.os.Looper.getMainLooper().thread
            if (!(busyWorkers && worker) && !(busyMain && main)) return@forEach
            val frames = DiagParse.appFrames(stack.map { it.className + "." + it.methodName })
            if (frames.isNotEmpty() && seen.add(frames)) event("pesante", (if (main) "principale: " else "sottofondo: ") + frames)
        }
    }

    /** Il nome del thread principale in /proc: il nome del pacchetto, tagliato a 15 caratteri dalla fine. */
    private val mainName: String by lazy { BuildConfig.APPLICATION_ID.takeLast(15) }

    private fun readThreads(): Map<Int, DiagParse.ThreadTicks> {
        val out = HashMap<Int, DiagParse.ThreadTicks>()
        File("/proc/self/task").listFiles()?.forEach { t ->
            val tid = t.name.toIntOrNull() ?: return@forEach
            runCatching { DiagParse.threadTicks(File(t, "stat").readText()) }.getOrNull()?.let { out[tid] = it }
        }
        return out
    }
}
