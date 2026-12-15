package com.platinum20.dashboard.ui.screens

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import com.platinum20.dashboard.notes.NoteFormat

/**
 * I formati dentro le caselle piccole della nota, colonne e tabella (2026-11-26, la guida mostrava "**Rotella**"):
 * grassetto, corsivo, barrato, evidenziato e colori come nel testo, e i segni non si vedono mai.
 */
internal class InlineMarks(private val accent: Color, private val marker: Color = Color(0x66FFD54F)) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText = inlineMarks(text.text, accent, marker, bands = true)

    override fun equals(other: Any?) = other is InlineMarks && other.accent == accent && other.marker == marker
    override fun hashCode() = accent.hashCode() * 31 + marker.hashCode()
}

/** Il testo con i formati e senza segni, e come si passa da un punto del testo vero a quello disegnato. */
internal fun inlineMarks(raw: String, accent: Color, marker: Color, bands: Boolean = false): TransformedText {
    val hidden = NoteFormat.hidden(raw)
    val spans = NoteFormat.spans(raw)
    if (hidden.isEmpty() && spans.isEmpty()) return TransformedText(AnnotatedString(raw), OffsetMapping.Identity)
    val styled = buildAnnotatedString {
        append(raw)
        spans.forEach { s ->
            val style = when (s.kind) {
                NoteFormat.Kind.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
                NoteFormat.Kind.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                NoteFormat.Kind.STRIKE -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                NoteFormat.Kind.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
                NoteFormat.Kind.HEADING -> SpanStyle(fontWeight = FontWeight.SemiBold)
                NoteFormat.Kind.HIGHLIGHT -> SpanStyle(background = marker)
                NoteFormat.Kind.COLOR -> NoteFormat.colorAt(raw, s.start)?.let { c ->
                    if (c.isUpperCase()) SpanStyle(background = noteColor(c)) else SpanStyle(color = noteColor(c))
                }
                NoteFormat.Kind.LINK, NoteFormat.Kind.URL -> SpanStyle(color = accent)
                NoteFormat.Kind.MARK -> null
            }
            if (style != null) addStyle(style, s.start, s.end)
        }
    }
    val shown = buildAnnotatedString {
        var at = 0
        hidden.forEach { r ->
            if (r.first > at) append(styled.subSequence(at, r.first))
            at = maxOf(at, r.last + 1)
        }
        if (at < raw.length) append(styled.subSequence(at, raw.length))
    }.let { if (bands) withBands(it) else it }
    val collapse = NoteFormat.Collapse(hidden)
    val mapping = object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = collapse.toShown(offset).coerceIn(0, shown.length)
        override fun transformedToOriginal(offset: Int) = collapse.toText(offset).coerceIn(0, raw.length)
    }
    return TransformedText(shown, mapping)
}

/** Gli sfondi tolti dal testo e messi da parte come strisce ([BAND_TAG]): li disegna [textBands], alti quanto le lettere. */
internal fun withBands(t: AnnotatedString): AnnotatedString {
    val bg = t.spanStyles.filter { it.item.background.isSpecified }
    if (bg.isEmpty()) return t
    return buildAnnotatedString {
        append(
            AnnotatedString(
                t.text,
                spanStyles = t.spanStyles.map { if (it.item.background.isSpecified) AnnotatedString.Range(it.item.copy(background = Color.Unspecified), it.start, it.end) else it },
                paragraphStyles = t.paragraphStyles,
            ),
        )
        bg.forEach { addStringAnnotation(BAND_TAG, it.item.background.toArgb().toString(), it.start, it.end) }
    }
}

/**
 * Le strisce di sfondo (evidenziatore, colori di sfondo) sotto il testo di una casella (2026-11-30): come nel testo della
 * nota, alte quanto le lettere e non quanto la riga. Va sul contenitore che ha la stessa origine del testo.
 */
internal fun Modifier.textBands(layout: () -> TextLayoutResult?): Modifier = drawBehind {
    val l = layout() ?: return@drawBehind
    val t = l.layoutInput.text
    val bands = t.getStringAnnotations(BAND_TAG, 0, t.length)
    if (bands.isEmpty()) return@drawBehind
    val font = l.layoutInput.style.fontSize.let { if (it.isSp) it.toPx() else 16.sp.toPx() }
    val pad = 1.dp.toPx()
    val side = 2.dp.toPx()
    val corner = CornerRadius(4.dp.toPx())
    bands.forEach { b ->
        val s0 = b.start.coerceIn(0, t.length)
        val e0 = b.end.coerceIn(s0, t.length)
        if (s0 >= e0) return@forEach
        val first = l.getLineForOffset(s0)
        val last = l.getLineForOffset(e0 - 1)
        for (row in first..last) {
            val x0 = (if (row == first) l.getHorizontalPosition(s0, true) else l.getLineLeft(row)) - side
            val x1 = (if (row == last) l.getHorizontalPosition(e0, true) else l.getLineRight(row)) + side
            val y = bandSpan(l.getLineBaseline(row), font, pad)
            drawRoundRect(Color(b.item.toInt()), Offset(minOf(x0, x1), y.start), Size(kotlin.math.abs(x1 - x0), y.endInclusive - y.start), corner)
        }
    }
}
