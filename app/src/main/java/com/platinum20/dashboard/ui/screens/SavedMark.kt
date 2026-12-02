package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape

/**
 * Il segno unico di «salvato» (Antonio 2 dic): il segnalibro, lo stesso del tasto Salva. Vale per i brani
 * salvati su Spotify, le radio preferite, le notizie e i video salvati; niente più cuori.
 */
object SavedMark {
    /** Il nome del segno dentro una riga di testo (AnnotatedString con [inline]). */
    const val ID = "segno-salvato"

    /** Il segnalibro dentro il testo, alto come le lettere; chi non vede il disegno legge «salvato». */
    fun AnnotatedString.Builder.appendSaved() = appendInlineContent(ID, "salvato")

    /** Da passare a Text(inlineContent = …) quando la riga può avere il segnalibro. */
    val inline: Map<String, InlineTextContent> = mapOf(
        ID to InlineTextContent(Placeholder(1.1.em, 1.1.em, PlaceholderVerticalAlign.TextCenter)) {
            BookmarkGlyph()
        },
    )
}

@Composable
private fun BookmarkGlyph() {
    Icon(Icons.Filled.Bookmark, contentDescription = "salvato", tint = LocalContentColor.current, modifier = Modifier.fillMaxSize())
}

/** Il segnalibro sulla copertina (brani salvati), sullo stesso fondo scuro degli altri segni delle copertine. */
@Composable
fun SavedBadge(modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Box(
        modifier
            .padding(4.dp)
            .size(18.dp)
            .background(Color.Black.copy(alpha = 0.66f), CircleShape),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Icon(Icons.Filled.Bookmark, contentDescription = "salvato", tint = Color.White, modifier = Modifier.size(12.dp))
    }
}
