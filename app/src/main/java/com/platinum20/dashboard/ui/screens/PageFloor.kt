package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import com.platinum20.dashboard.settings.AppSettings
import com.platinum20.dashboard.weather.WeatherCodes
import com.platinum20.dashboard.weather.WeatherStore
import kotlin.math.hypot
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavBackStackEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalTime

/**
 * L'alone dietro le pagine (1.646, Antonio: mockup A+B in ui-rinnovo/AB): tre macchie morbide coi colori del tema
 * (con Material You quelli dello sfondo del telefono). In [GlowMode.FIXED] si raffreddano in grigio ardesia solo quando
 * piove; in [GlowMode.LIVE] (1.658, proposta alone/ punti 1, 2, 5, 7) seguono anche l'ora del giorno e tutto il cielo,
 * e scorrono piano con la pagina. Ferme fra un cambio e l'altro: niente animazioni continue, niente consumo.
 */
object Glow {
    /** Una macchia: centro e colore. Il centro è in frazioni dello schermo, il raggio è mezza diagonale. */
    data class Blob(val x: Float, val y: Float, val color: Color)

    /** Le quattro fasce del giorno, dall'alba e dal tramonto veri del meteo. */
    enum class Phase { MORNING, DAY, EVENING, NIGHT }

    /** Il cielo come lo legge l'alone: cinque facce, il resto del meteo ci ricade dentro. */
    enum class Sky { CLEAR, CLOUDY, RAIN, SNOW, FOG }

    private val RAIN_DARK = Color(0xFF3A4250)
    private val RAIN_LIGHT = Color(0xFFCDD6E0)
    private val GOLD = Color(0xFFD08A38)
    private val ROSE = Color(0xFFB4486E)
    private val GREY_DARK = Color(0xFF4A4446)
    private val GREY_LIGHT = Color(0xFFD9D4D2)
    private val ICE_DARK = Color(0xFF8A9CC0)
    private val ICE_LIGHT = Color(0xFFE2EAF4)
    private val FOG_DARK = Color(0xFF6E6468)
    private val FOG_LIGHT = Color(0xFFE4DEDC)

    /** Il vecchio modo (Fisso): colori del tema, grigio ardesia quando piove. */
    fun blobs(primary: Color, wine: Color, dark: Boolean, rainy: Boolean, strong: Color = primary): List<Blob> =
        blobs(primary, wine, dark, if (rainy) Sky.RAIN else null, Phase.DAY, strong)

    /**
     * Le macchie, tutte dalla tinta del colore principale (mai dal terzo colore di Material You, che sul telefono di
     * Antonio è verde oliva: 1.647 virava al cachi). Al buio sono toni scuri, quasi neri come nel mockup A+B
     * (brace, vino, ambra spenta); di giorno pastelli leggeri. [wine] = il rosso scuro del tema per la macchia a destra.
     * [sky] null = cielo ignorato (sereno senza ritocchi). Il tema resta sempre sotto: cielo e ora lo spostano, non lo
     * sostituiscono (tranne la pioggia, che è sempre stata ardesia).
     */
    fun blobs(primary: Color, wine: Color, dark: Boolean, sky: Sky?, phase: Phase, strong: Color = primary): List<Blob> {
        val side = lerp(primary, wine, 0.5f)
        val tint = lerp(primary, strong, 0.3f)
        val base = if (dark) listOf(
            Blob(0.10f, 0.04f, lerp(primary, Color.Black, 0.22f).copy(alpha = 0.85f)),
            Blob(0.96f, 0.36f, lerp(side, Color.Black, 0.45f).copy(alpha = 0.75f)),
            Blob(0.18f, 0.92f, lerp(primary, Color.Black, 0.5f).copy(alpha = 0.6f)),
        ) else listOf(
            // Di giorno il pastello da solo non si vedeva sulla carta e il vetro sembrava bianco pieno (Antonio, 1.648):
            // un po' del colore pieno del tema dà all'alone abbastanza colore da far leggere le card come vetro.
            Blob(0.10f, 0.04f, tint.copy(alpha = 0.6f)),
            Blob(0.96f, 0.36f, lerp(tint, wine, 0.4f).copy(alpha = 0.45f)),
            Blob(0.18f, 0.92f, tint.copy(alpha = 0.4f)),
        )
        return base.mapIndexed { i, b -> b.copy(color = timed(skied(b.color, sky, dark, i), phase, dark, i)) }
    }

    /**
     * Il cielo sul colore di una macchia ([i] = 0 in alto, 1 a destra, 2 in basso). Solo una sfumatura: il colore del
     * tema (Material You) deve restare riconoscibile con ogni tempo, prima con la pioggia diventava grigio ardesia
     * e sembrava che il tema non si applicasse (Antonio, 2026-12-03).
     */
    internal fun skied(c: Color, sky: Sky?, dark: Boolean, i: Int): Color {
        fun toward(target: Color, t: Float, alpha: Float = c.alpha) = lerp(c, target.copy(alpha = c.alpha), t).copy(alpha = alpha)
        return when (sky) {
            null -> c
            // Col sole il colore è più pieno: un filo di luce in più (mai oltre l'opaco).
            Sky.CLEAR -> c.copy(alpha = minOf(1f, c.alpha * 1.12f))
            Sky.CLOUDY -> toward(if (dark) GREY_DARK else GREY_LIGHT, 0.2f, c.alpha * 0.9f)
            Sky.RAIN -> toward(if (dark) RAIN_DARK else RAIN_LIGHT, 0.35f)
            Sky.SNOW -> toward(if (dark) ICE_DARK else ICE_LIGHT, 0.3f, c.alpha * 0.9f)
            // La nebbia è un velo uniforme: le tre macchie quasi uguali e più tenui.
            Sky.FOG -> toward(if (dark) FOG_DARK else FOG_LIGHT, 0.3f, (if (dark) 0.7f else 0.5f) - i * 0.03f)
        }
    }

    /** L'ora sul colore: mattina dorata, giorno così com'è, sera rosata e calda, notte più tenue ma sempre del tema. */
    internal fun timed(c: Color, phase: Phase, dark: Boolean, i: Int): Color = when (phase) {
        Phase.DAY -> c
        Phase.MORNING -> lerp(c, GOLD.copy(alpha = c.alpha), if (i == 0) 0.35f else 0.22f)
        Phase.EVENING -> lerp(c, ROSE.copy(alpha = c.alpha), if (i == 1) 0.35f else 0.22f).copy(alpha = minOf(1f, c.alpha * 1.05f))
        // Meno luce negli occhi a letto, ma mai spenta: spenta, di sera l'app sembrava senza tema.
        Phase.NIGHT -> if (dark) lerp(c, Color.Black.copy(alpha = c.alpha), 0.15f).copy(alpha = c.alpha * 0.85f) else c.copy(alpha = c.alpha * 0.9f)
    }

    fun blobs(scheme: ColorScheme, sky: Sky?, phase: Phase): List<Blob> {
        val dark = scheme.background.luminance() < 0.5f
        return blobs(liftedBase(scheme.primaryContainer, scheme.primary, dark), scheme.errorContainer,
            dark = dark, sky = sky, phase = phase, strong = scheme.primary)
    }

    /**
     * Al buio un colore principale già quasi nero (il blu notte di Canvas e Puro) scurito ancora sparirebbe: lo si
     * schiarisce verso l'accento finché l'alone si vede come col marrone di Material You (1.649, tutti i temi).
     */
    fun liftedBase(container: Color, accent: Color, dark: Boolean): Color =
        if (dark && container.luminance() < 0.06f) lerp(container, accent, 0.35f) else container

    /** Piove adesso? Basta il codice del meteo attuale (pioggia, pioviggine, temporale). */
    fun rainy(code: Int?): Boolean = code != null && sky(code) == Sky.RAIN

    fun sky(code: Int): Sky = when (WeatherCodes.kind(code)) {
        WeatherCodes.Kind.CLEAR, WeatherCodes.Kind.PARTLY -> Sky.CLEAR
        WeatherCodes.Kind.CLOUDY -> Sky.CLOUDY
        WeatherCodes.Kind.FOG -> Sky.FOG
        WeatherCodes.Kind.DRIZZLE, WeatherCodes.Kind.RAIN, WeatherCodes.Kind.STORM -> Sky.RAIN
        WeatherCodes.Kind.SNOW -> Sky.SNOW
    }

    /** Senza meteo: alba e tramonto di una giornata media. */
    private val DEFAULT_SUNRISE: LocalTime = LocalTime.of(6, 45)
    private val DEFAULT_SUNSET: LocalTime = LocalTime.of(18, 45)

    /**
     * Gli inizi delle fasce, in ordine: mattina da mezz'ora prima dell'alba, giorno due ore e mezza dopo l'alba,
     * sera da un'ora e mezza prima del tramonto, notte da un'ora dopo.
     */
    fun starts(sunrise: LocalTime?, sunset: LocalTime?): List<Pair<LocalTime, Phase>> {
        val rise = sunrise ?: DEFAULT_SUNRISE
        val set = sunset ?: DEFAULT_SUNSET
        return listOf(
            rise.minusMinutes(30) to Phase.MORNING,
            rise.plusMinutes(150) to Phase.DAY,
            set.minusMinutes(90) to Phase.EVENING,
            set.plusMinutes(60) to Phase.NIGHT,
        )
    }

    fun phase(now: LocalTime, sunrise: LocalTime?, sunset: LocalTime?): Phase =
        starts(sunrise, sunset).lastOrNull { !now.isBefore(it.first) }?.second ?: Phase.NIGHT

    /** Millisecondi al prossimo cambio di fascia (almeno un minuto): l'alone si sveglia solo lì. */
    fun untilNextChange(now: LocalTime, sunrise: LocalTime?, sunset: LocalTime?): Long {
        val next = starts(sunrise, sunset).map { it.first }.firstOrNull { it.isAfter(now) }
        val seconds = if (next != null) java.time.Duration.between(now, next).seconds
        else java.time.Duration.between(now, LocalTime.MAX).seconds + 1 +
            java.time.Duration.between(LocalTime.MIDNIGHT, starts(sunrise, sunset).first().first).seconds
        return maxOf(60_000L, seconds * 1000 + 1000)
    }

    /** Quanto sale l'alone mentre la pagina scorre: un quarto, fino a un terzo di schermo (poi resta lì). */
    const val PARALLAX = 0.25f
    const val PARALLAX_MAX = 0.33f
    fun parallax(scrolled: Float, screenH: Float): Float = (scrolled * PARALLAX).coerceIn(0f, screenH * PARALLAX_MAX)
}

/** Spento = fondo pieno; Fisso = tema + pioggia (com'era); Vivo = anche ora, cielo e scorrimento. */
enum class GlowMode(val label: String, val detail: String) {
    OFF("Spento", "Fondo pieno, senza alone"),
    FIXED("Fisso", "Colori del tema, grigio quando piove"),
    LIVE("Vivo", "Segue l'ora, il cielo e lo scorrimento"),
}

/** Il risparmio energetico del telefono: con lui acceso l'alone Vivo torna Fisso da solo. */
object PowerSaver {
    private val _on = MutableStateFlow(false)
    val on: StateFlow<Boolean> = _on.asStateFlow()
    @Volatile private var started = false

    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        val pm = app.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        _on.value = pm.isPowerSaveMode
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) { _on.value = pm.isPowerSaveMode }
        }
        runCatching { app.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)) }
    }
}

/**
 * Quanto è scorsa la pagina, condiviso da tutti gli aloni della stessa destinazione (pagina e barra del titolo),
 * così salgono insieme senza giunte. Conta solo il primo alone che riceve lo scorrimento: due aloni annidati non
 * lo sommano due volte.
 */
private class FloorScroll {
    val scrolled = mutableFloatStateOf(0f)
    var owner: Any? = null
}

private val floorScrolls = java.util.WeakHashMap<Any, FloorScroll>()

/**
 * Il fondo di una pagina: il colore dell'app e, se acceso, l'alone. Disegnato nelle coordinate dello schermo, così
 * pagina, barra del titolo e una card che cresce nella sua pagina mostrano lo stesso alone senza giunte.
 * Le pagine lo mettono sul loro Scaffold (con containerColor trasparente) al posto del fondo pieno.
 */
fun Modifier.pageFloor(): Modifier = composed {
    val context = LocalContext.current
    remember { PowerSaver.start(context) }
    val chosen by AppSettings.glowMode.collectAsState()
    val saving by PowerSaver.on.collectAsState()
    val mode = if (chosen == GlowMode.LIVE && saving) GlowMode.FIXED else chosen
    val live = mode == GlowMode.LIVE
    val scheme = MaterialTheme.colorScheme
    val bg = scheme.background
    val forecast = WeatherStore.state.collectAsState().value.forecast
    val code = forecast?.current?.code
    val sky = when {
        mode == GlowMode.OFF -> null
        live -> code?.let { Glow.sky(it) }
        Glow.rainy(code) -> Glow.Sky.RAIN
        else -> null
    }
    val rise = forecast?.today?.sunrise?.toLocalTime()
    val set = forecast?.today?.sunset?.toLocalTime()
    // L'ora conta solo in Vivo: un solo risveglio per cambio di fascia, quattro al giorno.
    val phase by produceState(if (live) Glow.phase(LocalTime.now(), rise, set) else Glow.Phase.DAY, live, rise, set) {
        if (!live) { value = Glow.Phase.DAY; return@produceState }
        while (true) {
            value = Glow.phase(LocalTime.now(), rise, set)
            delay(Glow.untilNextChange(LocalTime.now(), rise, set))
        }
    }
    val target = remember(scheme, sky, phase, mode) {
        if (mode == GlowMode.OFF) emptyList() else Glow.blobs(scheme, sky, phase)
    }
    // Quando cambia qualcosa (fascia, cielo, tema) i colori sfumano col passo dell'app, poi tutto torna fermo.
    val c0 by animateColorAsState(target.getOrNull(0)?.color ?: Color.Transparent, Motion.settle(), label = "glow0")
    val c1 by animateColorAsState(target.getOrNull(1)?.color ?: Color.Transparent, Motion.settle(), label = "glow1")
    val c2 by animateColorAsState(target.getOrNull(2)?.color ?: Color.Transparent, Motion.settle(), label = "glow2")
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val screenW = config.screenWidthDp * density.density
    val screenH = config.screenHeightDp * density.density
    var pos by remember { mutableStateOf(Offset.Zero) }
    // Lo scorrimento solo dentro una pagina vera (una destinazione della navigazione), non sul fondo comune sotto.
    val entry = LocalLifecycleOwner.current
    val scroll = remember(entry, live) {
        if (live && entry is NavBackStackEntry) synchronized(floorScrolls) { floorScrolls.getOrPut(entry) { FloorScroll() } } else null
    }
    val connection = remember(scroll) {
        scroll?.let { s ->
            object : NestedScrollConnection {
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (consumed.y != 0f) {
                        if (s.owner == null) s.owner = this
                        if (s.owner === this) s.scrolled.floatValue = (s.scrolled.floatValue - consumed.y).coerceAtLeast(0f)
                    }
                    return Offset.Zero
                }
            }
        }
    }
    this
        .then(if (connection == null) Modifier else Modifier.nestedScroll(connection))
        .then(if (target.isEmpty()) Modifier else Modifier.onGloballyPositioned { pos = it.positionInWindow() })
        .drawBehind {
            drawRect(bg)
            if (target.isEmpty()) return@drawBehind
            val w = maxOf(screenW, size.width)
            val h = maxOf(screenH, size.height)
            val radius = hypot(w, h) * 0.5f
            val lift = scroll?.let { Glow.parallax(it.scrolled.floatValue, screenH) } ?: 0f
            target.forEachIndexed { i, b ->
                val color = when (i) { 0 -> c0; 1 -> c1; else -> c2 }
                val center = Offset(b.x * w - pos.x, b.y * h - pos.y - lift)
                drawRect(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = center, radius = radius))
            }
        }
}

/** Una pagina senza Scaffold: il fondo con l'alone a tutto schermo. */
@androidx.compose.runtime.Composable
fun PageFloor(content: @androidx.compose.runtime.Composable () -> Unit) {
    Box(Modifier.fillMaxSize().pageFloor()) { content() }
}
