package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.TextUnit
import com.platinum20.dashboard.notes.NoteSymbols

/**
 * Un simbolo delle note (✎ ☰ ◎ ▦ ♪…) col disegno vero al centro del suo riquadro.
 * Un Text li mette sulla linea di base del font: ogni segno ha l'inchiostro più in alto o più in basso,
 * così sembrano storti accanto al titolo. Qui si misura l'inchiostro e lo si centra (2026-12-02).
 * La dimensione la dà il chiamante col modifier.
 */
@Composable
fun SymbolGlyph(text: String, size: TextUnit, color: Color, modifier: Modifier = Modifier) {
    // I simboli di Canvas (2026-12-02, Antonio sulla guida): tutti la stessa icona a contorno, della stessa misura,
    // al centro del riquadro. I caratteri di prima avevano pesi e larghezze diverse (pieni, vuoti, più grandi).
    symbolIcon(text)?.let { icon ->
        val side = with(LocalDensity.current) { (size.toPx() * 1.1f).toDp() }
        Box(modifier, contentAlignment = androidx.compose.ui.Alignment.Center) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(side))
        }
        return
    }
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

/**
 * L'icona di un simbolo delle note: il carattere salvato ([NoteSymbols]) è il nome, l'icona è come si vede.
 * Null per un segno che non conosce (si scrive come testo).
 */
internal fun symbolIcon(symbol: String): ImageVector? = when (symbol.trim()) {
    NoteSymbols.NOTE -> Icons.Outlined.Edit
    NoteSymbols.LIST -> Icons.AutoMirrored.Outlined.FormatListBulleted
    NoteSymbols.TRIP -> Icons.Outlined.Flight
    NoteSymbols.FOOD -> Icons.Outlined.Restaurant
    NoteSymbols.HEALTH -> Icons.Outlined.MedicalServices
    NoteSymbols.HOME -> Icons.Outlined.Home
    NoteSymbols.WORK -> Icons.Outlined.Work
    NoteSymbols.IDEA -> Icons.Outlined.Lightbulb
    NoteSymbols.NOTEBOOK -> Icons.Outlined.Book
    NoteSymbols.CARE -> Icons.Outlined.Spa
    NoteSymbols.HEART -> Icons.Outlined.FavoriteBorder
    NoteSymbols.GIFT -> Icons.Outlined.CardGiftcard
    NoteSymbols.PIN -> Icons.Outlined.PushPin
    NoteSymbols.GUIDE -> Icons.Outlined.Explore
    NoteSymbols.PLUS -> Icons.Outlined.Add
    NoteSymbols.CALENDAR -> Icons.Outlined.CalendarMonth
    NoteSymbols.MUSIC -> Icons.Outlined.MusicNote
    NoteSymbols.TODO -> Icons.Outlined.CheckBox
    NoteSymbols.NEWS -> Icons.Outlined.Newspaper
    NoteSymbols.SEARCH -> Icons.Outlined.Search
    NoteSymbols.MAIL -> Icons.Outlined.Mail
    NoteSymbols.SIM, NoteSymbols.OLD_SIM -> Icons.Outlined.SimCard
    NoteSymbols.WEATHER -> Icons.Outlined.Umbrella
    NoteSymbols.SHORTCUT -> Icons.Outlined.TouchApp
    NoteSymbols.SETTINGS -> Icons.Outlined.Settings
    // I riquadri "!!" (NoteSymbols.callouts).
    "⚠\uFE0E", "⚠" -> Icons.Outlined.WarningAmber
    "!" -> Icons.Outlined.PriorityHigh
    "✓" -> Icons.Outlined.Check
    "✱" -> Icons.Outlined.Key
    "☏" -> Icons.Outlined.Phone
    else -> null
}

/** Il simbolo di una nota accanto al titolo: sempre in un riquadro della stessa larghezza, così i titoli partono allineati. */
@Composable
fun NoteSymbolMark(symbol: String, color: Color, modifier: Modifier = Modifier, box: androidx.compose.ui.unit.Dp = SYMBOL_BOX) {
    SymbolGlyph(symbol, size = with(LocalDensity.current) { (box * 0.8f).toSp() }, color = color, modifier = modifier.size(box))
}

/** La colonna del simbolo davanti ai titoli delle note. */
val SYMBOL_BOX = androidx.compose.ui.unit.Dp(22f)
