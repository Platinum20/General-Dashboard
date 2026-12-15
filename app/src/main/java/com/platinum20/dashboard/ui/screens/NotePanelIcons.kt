package com.platinum20.dashboard.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Le icone dei pannelli + e Trasforma disegnate a mano (Antonio 2026-12-15): Spunta come Punti e Numeri (tre righe, con le
 * spunte), Tabella, Colonne e Bacheca nello stesso riquadro alto uguale. Il colore lo mette `Icon` (tint).
 */
internal object NotePanelIcons {
    private fun icon(name: String, draw: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = draw,
            )
        }.build()

    /** Il riquadro comune (da 3,4 a 21,20, angoli tondi): così le tre icone dei blocchi sono alte uguali. */
    private fun PathBuilder.frame() {
        moveTo(5.5f, 4f); lineTo(18.5f, 4f)
        quadTo(21f, 4f, 21f, 6.5f); lineTo(21f, 17.5f)
        quadTo(21f, 20f, 18.5f, 20f); lineTo(5.5f, 20f)
        quadTo(3f, 20f, 3f, 17.5f); lineTo(3f, 6.5f)
        quadTo(3f, 4f, 5.5f, 4f); close()
    }

    /** Tre righe con la spunta davanti, come l'elenco puntato e numerato. */
    val Checklist: ImageVector by lazy {
        icon("Checklist3") {
            listOf(6f, 12f, 18f).forEach { y ->
                moveTo(3f, y); lineTo(4.6f, y + 1.6f); lineTo(7.6f, y - 1.6f)
                moveTo(11f, y); lineTo(21f, y)
            }
        }
    }

    val Table: ImageVector by lazy {
        icon("TableEq") { frame(); moveTo(3f, 9.5f); lineTo(21f, 9.5f); moveTo(9f, 9.5f); lineTo(9f, 20f); moveTo(15f, 9.5f); lineTo(15f, 20f) }
    }

    val Columns: ImageVector by lazy {
        icon("ColumnsEq") { frame(); moveTo(9f, 4f); lineTo(9f, 20f); moveTo(15f, 4f); lineTo(15f, 20f) }
    }

    val Board: ImageVector by lazy {
        icon("BoardEq") { frame(); moveTo(7.5f, 8f); lineTo(7.5f, 15f); moveTo(12f, 8f); lineTo(12f, 12f); moveTo(16.5f, 8f); lineTo(16.5f, 17f) }
    }
}
