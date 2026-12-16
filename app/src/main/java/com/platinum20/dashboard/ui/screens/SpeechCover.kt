package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.platinum20.dashboard.news.ReadingKind
import com.platinum20.dashboard.news.Readings
import com.platinum20.dashboard.news.RecapReader
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Blue = Color(0xFF3550E8)
private val Night = Color(0xFF141C5C)
private val Orange = Color(0xFFD9572B)

/** I colori della copertina per cosa si legge: blu per il punto del giorno, verde acqua per le note, viola per le notizie. */
private fun colorsOf(kind: ReadingKind): Pair<Color, Color> = when (kind) {
    ReadingKind.RECAP -> Blue to Night
    ReadingKind.NOTE -> Color(0xFF1E8A7A) to Color(0xFF0E3B36)
    ReadingKind.ARTICLE -> Color(0xFF6A3FD0) to Color(0xFF241552)
}

private fun iconOf(kind: ReadingKind): ImageVector = when (kind) {
    ReadingKind.RECAP -> Icons.Outlined.GraphicEq
    ReadingKind.NOTE -> Icons.AutoMirrored.Outlined.StickyNote2
    ReadingKind.ARTICLE -> Icons.Outlined.Newspaper
}

/**
 * La copertina di una lettura ad alta voce: i colori di cosa si legge (punto del giorno, nota, notizia), un "sole" che
 * sorge e l'icona al centro. Niente scritte: il titolo sta già sotto (Antonio 2026-12-16). Da 40dp a tutto schermo.
 * [label]: la riga "Nota", "Notizia · Il Post", "Il punto del giorno" della voce ([Playing.coverLabel]).
 */
@Composable
fun SpeechCover(
    modifier: Modifier = Modifier,
    title: String = RecapReader.TITLE,
    label: String = "",
    /** Solo colori e sole, niente scritte: lo sfondo del mini player, che il titolo lo scrive già (Antonio 2026-12-15). */
    artOnly: Boolean = false,
) {
    val kind = Readings.kindOfLabel(label)
    val (top, bottom) = colorsOf(kind)
    BoxWithConstraints(
        modifier.background(Brush.linearGradient(listOf(top, bottom), start = Offset.Zero, end = Offset.Infinite)),
    ) {
        val side = maxWidth
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension
            // Il sole arancione che spunta in alto a destra, con due aloni.
            val sun = Offset(size.width * 0.82f, size.height * 0.2f)
            drawCircle(Orange.copy(alpha = 0.18f), radius = r * 0.42f, center = sun)
            drawCircle(Orange.copy(alpha = 0.35f), radius = r * 0.28f, center = sun)
            drawCircle(Orange, radius = r * 0.16f, center = sun)
            // Onde della voce in basso.
            for (i in 0 until 3) {
                drawCircle(
                    Color.White.copy(alpha = 0.06f + 0.03f * i),
                    radius = r * (0.9f - 0.2f * i),
                    center = Offset(size.width * 0.1f, size.height * 1.05f),
                )
            }
        }
        // Niente scritte sopra: il titolo sta già sotto o accanto (Antonio 2026-12-16).
        if (!artOnly) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(iconOf(kind), contentDescription = null, tint = Color.White, modifier = Modifier.size((side * 0.5f).coerceAtMost(96.dp)))
            }
        }
    }
}
