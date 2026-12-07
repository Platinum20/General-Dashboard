package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Le misure della riga Canvas, uguali in tutta l'app (revisione congrua 4, 6 e 8, Antonio 2026-12-04): prima c'erano
 * circa 45 righe diverse, con margini da 8 a 20, icone da 18 a 32 e altezze da 41 a 72.
 * - margine a sinistra e a destra [H_PAD]
 * - la colonna di sinistra larga [LEAD] (icona 24 o copertina fino a 48 centrata dentro), poi [GAP] e il testo:
 *   il testo parte sempre dallo stesso punto
 * - tre altezze: [RowSize]
 */
object RowSpec {
    val H_PAD = 16.dp
    /**
     * La colonna dell'icona a sinistra è larga quanto l'icona, con lo stesso vuoto prima ([LEAD_PAD]) e dopo ([GAP]):
     * circa la metà del vuoto di prima (Antonio, 7 dic). Le tessere e le copertine più larghe la allargano da sole.
     */
    val LEAD = 22.dp
    val LEAD_PAD = 12.dp
    val GAP = 12.dp
    val ICON = 22.dp
    val COVER = 44.dp
    /** Dove parte il testo di una riga con l'icona, dal bordo della card. */
    val TEXT_START: Dp get() = LEAD_PAD + LEAD + GAP
}

/** Le tre altezze della riga: compatta (brani, coda), normale (quasi tutto), grande (copertina o due righe). */
enum class RowSize(val min: Dp, val vertical: Dp) {
    COMPACT(52.dp, 4.dp),
    NORMAL(60.dp, 8.dp),
    LARGE(72.dp, 10.dp),
}

/**
 * LA riga di Canvas: a sinistra ora, icona o copertina ([lead]), in mezzo il nome e al massimo una riga ([subtitle]),
 * a destra un valore o un'azione ([trailing]). Tocco e tieni premuto come ovunque.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CanvasRow(
    title: AnnotatedString,
    modifier: Modifier = Modifier,
    subtitle: AnnotatedString? = null,
    lead: (@Composable () -> Unit)? = null,
    leadWidth: Dp = RowSpec.LEAD,
    trailing: (@Composable () -> Unit)? = null,
    size: RowSize = RowSize.NORMAL,
    titleColor: Color = Color.Unspecified,
    titleWeight: FontWeight? = null,
    titleLines: Int = 1,
    subtitleColor: Color = Color.Unspecified,
    horizontal: Dp = RowSpec.H_PAD,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val click = if (onClick != null || onLongClick != null) {
        Modifier.clip(MaterialTheme.shapes.medium).combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
    } else Modifier
    Row(
        modifier.entrance().fillMaxWidth().heightIn(min = size.min).then(click)
            // Con l'icona a sinistra il vuoto prima dell'icona è uguale a quello dopo (Antonio, 7 dic).
            .padding(start = if (lead != null && horizontal == RowSpec.H_PAD) RowSpec.LEAD_PAD else horizontal, end = horizontal, top = size.vertical, bottom = size.vertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (lead != null) {
            Box(Modifier.widthIn(min = leadWidth), contentAlignment = Alignment.Center) { lead() }
            Spacer(Modifier.width(RowSpec.GAP))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (titleColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else titleColor,
                fontWeight = titleWeight,
                maxLines = maxOf(titleLines, nameLines()),
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null && subtitle.isNotEmpty()) Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (subtitleColor == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** La stessa riga con testo semplice. */
@Composable
fun CanvasRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    lead: (@Composable () -> Unit)? = null,
    leadWidth: Dp = RowSpec.LEAD,
    trailing: (@Composable () -> Unit)? = null,
    size: RowSize = RowSize.NORMAL,
    titleColor: Color = Color.Unspecified,
    titleWeight: FontWeight? = null,
    titleLines: Int = 1,
    subtitleColor: Color = Color.Unspecified,
    horizontal: Dp = RowSpec.H_PAD,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) = CanvasRow(
    AnnotatedString(title), modifier, subtitle?.let(::AnnotatedString), lead, leadWidth, trailing, size,
    titleColor, titleWeight, titleLines, subtitleColor, horizontal, onClick, onLongClick,
)

/** Il valore a destra di una riga: «3:41», «9 gg», «Vivo ›». */
@Composable
fun RowValue(text: String, color: Color = Color.Unspecified) = Text(
    text,
    style = MaterialTheme.typography.labelMedium,
    color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else color,
    maxLines = 1,
)

/** Il filo fra due righe: lo stesso margine a sinistra e a destra (Antonio, 7 dic). */
@Composable
fun RowLine(modifier: Modifier = Modifier) = androidx.compose.material3.HorizontalDivider(
    // Lo stesso margine a sinistra e a destra (Antonio, 7 dic).
    modifier.padding(horizontal = RowSpec.H_PAD),
    thickness = 1.dp,
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
)

/**
 * L'interruttore Canvas (revisione congrua 14 A): più piccolo di quello di Material, col colore delle chip scelte.
 * Stessi parametri dello Switch, così si scambia senza cambiare il resto.
 */
@Composable
fun CanvasSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val track by androidx.compose.animation.animateColorAsState(
        if (checked) colors.primary else colors.onSurface.copy(alpha = 0.16f), Motion.settle(), label = "switchTrack",
    )
    val knob by androidx.compose.animation.animateColorAsState(
        if (checked) colors.onPrimary else colors.onSurfaceVariant, Motion.settle(), label = "switchKnob",
    )
    val x by androidx.compose.animation.core.animateDpAsState(if (checked) 19.dp else 3.dp, Motion.settle(), label = "switchX")
    val toggle = if (onCheckedChange != null && enabled) {
        Modifier.toggleable(value = checked, enabled = true, role = androidx.compose.ui.semantics.Role.Switch) { onCheckedChange(it) }
    } else Modifier
    // 48 dp di zona da toccare (revisione congrua 71), il disegno resta 40 × 24.
    Box(modifier.size(48.dp).then(toggle).alpha(if (enabled) 1f else 0.4f), contentAlignment = Alignment.Center) {
        Box(Modifier.size(width = 40.dp, height = 24.dp).clip(androidx.compose.foundation.shape.CircleShape).background(track)) {
            Box(
                Modifier.offset(x = x, y = 3.dp).size(18.dp).clip(androidx.compose.foundation.shape.CircleShape).background(knob),
            )
        }
    }
}

/**
 * La barra di avanzamento Canvas (revisione congrua 11): una sola, 4 dp, tonda, pista tenue e colore pieno.
 * Vale per download, lettura, video visti a metà e caricamenti.
 */
@Composable
fun ProgressLine(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    track: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    height: androidx.compose.ui.unit.Dp = 4.dp,
) {
    Box(
        modifier.fillMaxWidth().height(height).clip(androidx.compose.foundation.shape.CircleShape).background(track),
    ) {
        Box(
            Modifier.fillMaxHeight()
                .fillMaxWidth(progress().coerceIn(0f, 1f))
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(color),
        )
    }
}

/**
 * Il segnetto Canvas (revisione congrua 21) per «nuovo», la fonte, i conteggi: 11 punti, angolo 6, fondo tenue.
 * [accent] = blu, solo per ciò che è nuovo o adesso.
 */
@Composable
fun CanvasMark(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val colors = MaterialTheme.colorScheme
    val ink = if (accent) colors.primary else colors.onSurfaceVariant
    Row(
        modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(com.platinum20.dashboard.ui.theme.Corner.MARK))
            .background(if (accent) colors.primary.copy(alpha = 0.14f) else colors.onSurface.copy(alpha = 0.08f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            androidx.compose.material3.Icon(it, contentDescription = null, tint = ink, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = ink,
            maxLines = 1,
        )
    }
}
