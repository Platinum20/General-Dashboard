package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Le copertine fatte apposta per le tessere Radio e "I tuoi podcast" in fondo alla card Musica (Antonio 2026-12-16:
 * "fai una copertina nuova, fatta ad hoc", non il mosaico dei loghi di quello che segui). Disegnate, sempre uguali,
 * con lo stesso schema dei mix: colore pieno, un disegno, l'etichetta piccola e il nome grande in basso.
 */
internal object ListenCovers {
    enum class Kind(val badge: String, val label: String, val top: Long, val bottom: Long) {
        RADIO("In diretta", "Radio", 0xFFD2335C, 0xFF3D0F2A),
        PODCAST("Da ascoltare", "Podcast", 0xFF7B4DE0, 0xFF1E1149),
    }
}

/** Una delle due copertine: si adatta alla tessera (e a qualsiasi lato). */
@Composable
internal fun ListenCover(kind: ListenCovers.Kind, modifier: Modifier = Modifier) {
    val top = Color(kind.top)
    val bottom = Color(kind.bottom)
    BoxWithConstraints(modifier.background(Brush.linearGradient(listOf(top, bottom), start = Offset.Zero, end = Offset.Infinite))) {
        val side: Dp = maxWidth
        Canvas(Modifier.fillMaxSize()) {
            when (kind) {
                ListenCovers.Kind.RADIO -> drawRadio()
                ListenCovers.Kind.PODCAST -> drawPodcast()
            }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(side * 0.08f)) {
            Text(
                kind.badge.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                fontSize = (side.value * 0.07f).coerceIn(9f, 14f).sp,
                color = Color.White.copy(alpha = 0.85f), maxLines = 1,
            )
            Text(
                kind.label,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                fontSize = (side.value * 0.15f).coerceIn(14f, 40f).sp,
                lineHeight = (side.value * 0.16f).coerceIn(15f, 42f).sp,
                color = Color.White, maxLines = 1,
            )
        }
    }
}

/** Un'antenna che trasmette: il punto acceso e tre onde per parte, più grandi aloni dietro. */
private fun DrawScope.drawRadio() {
    val r = size.minDimension
    val c = Offset(size.width * 0.62f, size.height * 0.36f)
    // Aloni grandi e tenui, come il segnale che si allarga.
    for (i in 0 until 3) drawCircle(Color.White.copy(alpha = 0.05f + 0.02f * i), radius = r * (0.72f - 0.18f * i), center = c)
    val stroke = r * 0.045f
    for (i in 1..3) {
        val radius = r * (0.09f + 0.085f * i)
        val alpha = 1f - 0.22f * (i - 1)
        val box = Size(radius * 2, radius * 2)
        val at = Offset(c.x - radius, c.y - radius)
        drawArc(Color.White.copy(alpha = alpha), -42f, 84f, false, at, box, style = Stroke(stroke, cap = StrokeCap.Round))
        drawArc(Color.White.copy(alpha = alpha), 138f, 84f, false, at, box, style = Stroke(stroke, cap = StrokeCap.Round))
    }
    // L'antenna: il punto acceso e l'asta sotto.
    drawLine(Color.White.copy(alpha = 0.9f), c, Offset(c.x, c.y + r * 0.26f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawCircle(Color.White, radius = r * 0.065f, center = c)
}

/** Un microfono da studio con le onde della voce ai lati. */
private fun DrawScope.drawPodcast() {
    val r = size.minDimension
    val cx = size.width * 0.62f
    val cy = size.height * 0.28f
    drawCircle(Color.White.copy(alpha = 0.06f), radius = r * 0.62f, center = Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = 0.08f), radius = r * 0.42f, center = Offset(cx, cy))
    val stroke = r * 0.04f
    // La capsula del microfono.
    val w = r * 0.2f
    val h = r * 0.32f
    drawRoundRect(Color.White, Offset(cx - w / 2, cy - h / 2), Size(w, h), CornerRadius(w / 2, w / 2))
    // La griglia: tre righe scure sulla capsula.
    for (i in -1..1) {
        val y = cy - h * 0.1f + i * h * 0.13f
        drawLine(Color(0xFF1E1149).copy(alpha = 0.35f), Offset(cx - w * 0.28f, y), Offset(cx + w * 0.28f, y), strokeWidth = stroke * 0.5f, cap = StrokeCap.Round)
    }
    // Il supporto a U, l'asta e la base.
    val u = w * 0.85f
    drawArc(
        Color.White.copy(alpha = 0.9f), 0f, 180f, false,
        Offset(cx - u, cy - u * 0.2f), Size(u * 2, u * 1.6f), style = Stroke(stroke, cap = StrokeCap.Round),
    )
    val stemTop = cy - u * 0.2f + u * 1.6f
    drawLine(Color.White.copy(alpha = 0.9f), Offset(cx, stemTop), Offset(cx, stemTop + r * 0.07f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.9f), Offset(cx - r * 0.08f, stemTop + r * 0.07f), Offset(cx + r * 0.08f, stemTop + r * 0.07f), strokeWidth = stroke, cap = StrokeCap.Round)
    // Le onde della voce, corte a sinistra e a destra.
    val bars = floatArrayOf(0.08f, 0.15f, 0.1f)
    bars.forEachIndexed { i, len ->
        val dx = r * (0.2f + 0.07f * i)
        val a = 0.85f - 0.2f * i
        drawLine(Color.White.copy(alpha = a), Offset(cx - dx, cy - r * len / 2), Offset(cx - dx, cy + r * len / 2), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = a), Offset(cx + dx, cy - r * len / 2), Offset(cx + dx, cy + r * len / 2), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}
