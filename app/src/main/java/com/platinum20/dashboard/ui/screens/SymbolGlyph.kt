package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.TextUnit

/**
 * Un simbolo delle note (✎ ☰ ◎ ▦ ♪…) col disegno vero al centro del suo riquadro.
 * Un Text li mette sulla linea di base del font: ogni segno ha l'inchiostro più in alto o più in basso,
 * così sembrano storti accanto al titolo. Qui si misura l'inchiostro e lo si centra (2026-12-02).
 * La dimensione la dà il chiamante col modifier.
 */
@Composable
fun SymbolGlyph(text: String, size: TextUnit, color: Color, modifier: Modifier = Modifier) {
    val paint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val bounds = remember { android.graphics.Rect() }
    Box(
        modifier.drawBehind {
            paint.textSize = size.toPx()
            paint.color = color.toArgb()
            paint.getTextBounds(text, 0, text.length, bounds)
            if (bounds.isEmpty) return@drawBehind
            val (x, y) = inkOrigin(this.size.width, this.size.height, bounds.left, bounds.top, bounds.right, bounds.bottom)
            drawIntoCanvas { it.nativeCanvas.drawText(text, x, y, paint) }
        },
    )
}

/** Dove scrivere il testo perché il riquadro dell'inchiostro (relativo alla linea di base) stia al centro di w×h. */
internal fun inkOrigin(w: Float, h: Float, left: Int, top: Int, right: Int, bottom: Int): Pair<Float, Float> =
    (w / 2f - (left + right) / 2f) to (h / 2f - (top + bottom) / 2f)
