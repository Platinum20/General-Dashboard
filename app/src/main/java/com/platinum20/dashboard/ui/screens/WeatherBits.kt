package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.weather.Forecast
import com.platinum20.dashboard.weather.HourlyPoint
import com.platinum20.dashboard.weather.asTemp
import java.time.format.DateTimeFormatter

/**
 * Logica pura del grafico del meteo (1.528, scelta B): dove cade ogni ora sulla curva e quanto è alta la sua barra
 * di pioggia, in frazioni 0..1, così il disegno e i test leggono gli stessi numeri.
 */
object WeatherChart {
    /** Altezza di ogni punto della curva: 0 = la più fredda (in basso), 1 = la più calda. Tutte uguali = a metà. */
    fun levels(temps: List<Double>): List<Float> {
        val clean = temps.filter { !it.isNaN() }
        if (clean.isEmpty()) return temps.map { 0.5f }
        val low = clean.min()
        val high = clean.max()
        val span = high - low
        return temps.map { t ->
            if (t.isNaN() || span < 0.5) 0.5f else ((t - low) / span).toFloat().coerceIn(0f, 1f)
        }
    }

    /** Altezza della barra di pioggia: la probabilità in frazione, niente barra sotto il 20% (rumore). */
    fun rain(probability: Int): Float = if (probability < 20) 0f else (probability / 100f).coerceIn(0f, 1f)

    /** Dove scrivere massima e minima sulla curva: il primo punto più caldo e il primo più freddo; null se piatta. */
    fun extremes(temps: List<Double>): Pair<Int, Int>? {
        val clean = temps.withIndex().filter { !it.value.isNaN() }
        if (clean.size < 2) return null
        val hi = clean.maxBy { it.value }
        val lo = clean.minBy { it.value }
        return if (hi.value - lo.value < 1.0) null else hi.index to lo.index
    }

    /** L'ora con la pioggia più probabile, per scriverne la percentuale sopra la barra: solo da 30% in su. */
    fun rainPeak(probabilities: List<Int>): Int? =
        probabilities.withIndex().filter { it.value >= 30 }.maxByOrNull { it.value }?.index

    /** Le etichette sotto il grafico: un'ora ogni [step], la prima detta "Ora". */
    fun labels(hours: List<HourlyPoint>, step: Int = 3): List<Pair<Int, String>> =
        hours.indices.filter { it % step == 0 }.map { i ->
            i to (if (i == 0) "Ora" else hours[i].time.format(DateTimeFormatter.ofPattern("H")))
        }
}

/**
 * La curva della temperatura delle prossime 24 ore con le barre della pioggia sotto, nel blocco colorato della
 * pagina Meteo (1.528, scelta B): la giornata a colpo d'occhio. Sotto, un'ora ogni tre con icona e gradi.
 */
@Composable
fun TempCurve(forecast: Forecast, modifier: Modifier = Modifier) {
    val hours = forecast.hourly.take(24)
    if (hours.size < 2) return
    val content = LocalContentColor.current
    val accent = content
    val rainColor = MaterialTheme.colorScheme.primary
    val levels = WeatherChart.levels(hours.map { it.temperature })
    val extremes = WeatherChart.extremes(hours.map { it.temperature })
    val peak = WeatherChart.rainPeak(hours.map { it.precipitationProbability })
    val measurer = rememberTextMeasurer()
    val tempStyle = MaterialTheme.typography.labelMedium.copy(color = content, fontWeight = FontWeight.SemiBold)
    val rainStyle = MaterialTheme.typography.labelSmall.copy(color = content.copy(alpha = 0.75f))
    Column(modifier.fillMaxWidth()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .height(84.dp)
                .semantics { contentDescription = "Temperatura e pioggia delle prossime 24 ore" },
        ) {
            val step = size.width / (hours.size - 1)
            val top = 6.dp.toPx()
            val curveH = size.height * 0.5f
            // Le barre della pioggia dal fondo: alte quanto la probabilità.
            val barW = (step * 0.55f).coerceAtMost(8.dp.toPx())
            hours.forEachIndexed { i, h ->
                val f = WeatherChart.rain(h.precipitationProbability)
                if (f > 0f) {
                    val bh = (size.height * 0.45f) * f
                    drawRoundRect(
                        color = rainColor.copy(alpha = 0.55f),
                        topLeft = Offset(i * step - barW / 2, size.height - bh),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }
            }
            val path = Path()
            levels.forEachIndexed { i, l ->
                val x = i * step
                val y = top + (1f - l) * curveH
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, accent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Il pallino su "ora".
            drawCircle(accent, radius = 4.dp.toPx(), center = Offset(0f, top + (1f - levels[0]) * curveH))
            // Massima e minima scritte sulla curva, la percentuale sopra la barra più alta (revisione 2026-11-22).
            fun label(text: String, x: Float, y: Float, style: TextStyle) {
                val m = measurer.measure(text, style)
                val left = (x - m.size.width / 2f).coerceIn(0f, size.width - m.size.width)
                drawText(m, topLeft = Offset(left, y))
            }
            extremes?.let { (hi, lo) ->
                listOf(hi to true, lo to false).forEach { (i, high) ->
                    val x = i * step
                    val y = top + (1f - levels[i]) * curveH
                    if (i != 0) drawCircle(accent, radius = 3.dp.toPx(), center = Offset(x, y))
                    val text = hours[i].temperature.asTemp()
                    val h = measurer.measure(text, tempStyle).size.height
                    label(text, x, if (high) y - h - 3.dp.toPx() else y + 4.dp.toPx(), tempStyle)
                }
            }
            peak?.let { i ->
                val bh = (size.height * 0.45f) * WeatherChart.rain(hours[i].precipitationProbability)
                val text = "${hours[i].precipitationProbability}%"
                val h = measurer.measure(text, rainStyle).size.height
                label(text, i * step, size.height - bh - h - 1.dp.toPx(), rainStyle)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            WeatherChart.labels(hours).forEach { (i, label) ->
                val p = hours[i]
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = content.copy(alpha = 0.65f))
                    Icon(weatherIcon(p.code, p.isDay), contentDescription = null, modifier = Modifier.padding(vertical = 3.dp).size(16.dp))
                    Text(p.temperature.asTemp(), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/** Le tessere due per riga; una rimasta sola prende tutta la larghezza (2026-12-07: niente più tessere sempre larghe). */
internal fun detailRows(details: List<WeatherDetail>): List<List<WeatherDetail>> = details.chunked(2)

/** Che cosa dice una tessera: sceglie l'icona accanto al titolo. */
enum class DetailKind { HUMIDITY, WIND, AIR, UV, SUN }

/**
 * Una tessera: etichetta, valore e una parola che dice se è tanto o poco (revisione 2026-11-22), più il disegnino
 * che la fa leggere a colpo d'occhio (2026-12-07): [windFrom] gradi da cui soffia, [airAt] e [sunAt] da 0 a 1.
 */
data class WeatherDetail(
    val label: String,
    val value: String,
    val note: String? = null,
    val kind: DetailKind? = null,
    val windFrom: Int? = null,
    val airAt: Float? = null,
    val sunAt: Float? = null,
)

private fun DetailKind.icon(): ImageVector = when (this) {
    DetailKind.HUMIDITY -> Icons.Outlined.WaterDrop
    DetailKind.WIND -> Icons.Outlined.Air
    DetailKind.AIR -> Icons.Outlined.Eco
    DetailKind.UV -> Icons.Outlined.WbSunny
    DetailKind.SUN -> Icons.Outlined.WbTwilight
}

/** I dettagli del meteo come tessere piccole, due per riga (1.528, scelta B): icona e etichetta, valore, spiegazione. */
@Composable
internal fun DetailTiles(details: List<WeatherDetail>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        detailRows(details).forEach { pair ->
            // Le due tessere di una riga sono alte uguali anche se una ha l'arco del sole.
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { d ->
                    CanvasCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        Column(Modifier.fillMaxHeight().padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                d.kind?.let {
                                    Icon(
                                        it.icon(),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    d.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    d.value,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                d.windFrom?.let {
                                    Spacer(Modifier.width(6.dp))
                                    WindArrow(it, Modifier.size(18.dp))
                                }
                            }
                            if (d.note != null) {
                                Text(
                                    d.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            // Ogni tessera uguale (Antonio 2026-12-15: "tutte diverse e strane"): etichetta, valore,
                            // una riga, e il disegnino in fondo, alto uguale, così nella stessa riga tutto si allinea.
                            if (d.sunAt != null || d.airAt != null) {
                                Spacer(Modifier.weight(1f))
                                Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(TILE_DRAWING), contentAlignment = Alignment.BottomCenter) {
                                    d.sunAt?.let { SunArc(it, Modifier.fillMaxSize()) }
                                    d.airAt?.let { AirBar(it, Modifier.fillMaxWidth().height(8.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** L'altezza del disegnino in fondo alle tessere (arco del sole, barra dell'aria): uguale per tutte. */
private val TILE_DRAWING = 26.dp

/** La freccetta del vento: punta dove va l'aria, cioè dal lato opposto a quello da cui soffia (da nord = giù). */
@Composable
private fun WindArrow(from: Int, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    Canvas(modifier.graphicsLayer { rotationZ = (from + 180f) % 360f }) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val shaft = Path().apply { moveTo(w / 2, h * 0.85f); lineTo(w / 2, h * 0.15f) }
        val head = Path().apply {
            moveTo(w * 0.25f, h * 0.4f); lineTo(w / 2, h * 0.15f); lineTo(w * 0.75f, h * 0.4f)
        }
        drawPath(shaft, ink, style = stroke)
        drawPath(head, ink, style = stroke)
    }
}

/**
 * L'arco del sole: l'orizzonte, il cammino da alba a tramonto e il sole dove sta adesso. La parte già fatta è
 * piena, quella che resta tenue: si vede quanta luce rimane. Prima dell'alba e dopo il tramonto il sole è spento.
 */
@Composable
private fun SunArc(at: Float, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    val sun = MaterialTheme.colorScheme.primary
    val up = at > 0f && at < 1f
    Canvas(modifier) {
        val r = 4.dp.toPx()
        val stroke = 1.6.dp.toPx()
        val base = size.height - stroke
        val left = r
        val right = size.width - r
        val arcW = right - left
        val arcH = (size.height - r - stroke) * 2
        val box = Size(arcW, arcH)
        val topLeft = Offset(left, base - arcH / 2)
        drawLine(ink.copy(alpha = 0.35f), Offset(0f, base), Offset(size.width, base), strokeWidth = stroke, cap = StrokeCap.Round)
        val done = 180f * at
        drawArc(ink.copy(alpha = 0.25f), 180f + done, 180f - done, false, topLeft, box, style = Stroke(stroke, cap = StrokeCap.Round))
        if (done > 0f) drawArc(sun.copy(alpha = if (up) 0.9f else 0.4f), 180f, done, false, topLeft, box, style = Stroke(stroke, cap = StrokeCap.Round))
        val angle = Math.toRadians((180.0 + done))
        val c = Offset(
            left + arcW / 2 + (arcW / 2) * kotlin.math.cos(angle).toFloat(),
            base + (arcH / 2) * kotlin.math.sin(angle).toFloat(),
        )
        if (up) drawCircle(sun, r, c) else drawCircle(ink.copy(alpha = 0.5f), r * 0.8f, c, style = Stroke(stroke))
    }
}

/** La barretta dell'aria: da buona (verde) a pessima (viola), con un pallino sul valore di adesso. */
@Composable
private fun AirBar(at: Float, modifier: Modifier) {
    val ring = MaterialTheme.colorScheme.surface
    val dotInk = MaterialTheme.colorScheme.onSurface
    Canvas(modifier) {
        val h = 4.dp.toPx()
        val y = size.height / 2
        val r = size.height / 2
        drawRoundRect(
            Brush.horizontalGradient(listOf(Color(0xFF5BBF7A), Color(0xFFE2C34A), Color(0xFFE8893E), Color(0xFFD9534F), Color(0xFF9B5DB5))),
            topLeft = Offset(r, y - h / 2),
            size = Size(size.width - 2 * r, h),
            cornerRadius = CornerRadius(h / 2),
        )
        val x = r + (size.width - 2 * r) * at
        drawCircle(ring, r, Offset(x, y))
        drawCircle(dotInk, r - 1.5.dp.toPx(), Offset(x, y))
    }
}
