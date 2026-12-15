package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.platinum20.dashboard.capture.CaptureFeedback
import com.platinum20.dashboard.media.MediaHistory
import com.platinum20.dashboard.media.Resume
import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.coverImage
import com.platinum20.dashboard.today.HomeResume

/**
 * La card Riprendi della Home (mockup A, Antonio 2026-12-08): titolo «Riprendi» dentro la card (solo testo) con
 * quando l'hai lasciata, miniatura 16:9 per i video e quadrata per brani e podcast con la barra sul bordo,
 * «mancano 32 min» invece di «12:30 di 45:00». Niente tasto play (Antonio 2026-12-08): tocco sulla card = riparte; tieni premuto = il fumetto del media con
 * Ricomincia da capo e Togli.
 */
@Composable
internal fun HomeResumeCard(
    item: ResumeItem,
    onPlay: () -> Unit,
    openRoute: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
    /** Il titolo «Riprendi» e quando l'hai lasciata: nel player vuoto lo porta solo la prima card della fila. */
    titled: Boolean = true,
    /**
     * La scritta in alto: «Riprendi», o «In corso» / «In pausa» quando è quella nel player. La card resta identica
     * negli stati, cambia solo questa parola (Antonio 2026-12-15: prima saltava da una card all'altra).
     */
    label: String = "Riprendi",
    /** Tenendola premuta; null = il fumetto di Riprendi (con Ricomincia e Togli). */
    onLongPress: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val now = System.currentTimeMillis()
    CanvasCard(
        modifier.fillMaxWidth().bouncyPress(0.98f),
        onClick = onPlay,
        onLongClick = {
            haptic(Haptic.LONG_PRESS)
            onLongPress?.invoke() ?: showResumeBubble(context, item, openRoute)
        },
    ) {
        // Solo testo, niente › (Antonio 2026-12-08): non c'è una pagina Riprendi dove andare.
        if (titled) CardTitle(
            label,
            trailing = {
                // Quando suona l'ora non serve: è adesso. Lo spazio resta, così nulla si sposta.
                Text(
                    if (onLongPress == null) HomeResume.whenLeft(item.at, now) else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(end = 4.dp),
                )
            },
        )
        Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = if (titled) 0.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
            ResumeCover(item)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val left = HomeResume.left(item)
                Text(
                    buildAnnotatedString {
                        if (left.isNotBlank()) withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) { append(left) }
                        if (left.isNotBlank() && item.subtitle.isNotBlank()) append(" · ")
                        append(item.subtitle)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** La copertina com'è: 16:9 per i video, quadrata per il resto; la barra di dove eri sul bordo in basso. */
@Composable
private fun ResumeCover(item: ResumeItem) {
    val wide = HomeResume.wide(item.kind)
    val w = if (wide) 80.dp else 56.dp
    val h = if (wide) 45.dp else 56.dp
    Box(Modifier.width(w).height(h).clip(MaterialTheme.shapes.small), contentAlignment = Alignment.Center) {
        IconTile(item.icon(), item.accent(), size = h, iconSize = (h.value / 2).dp)
        if (item.kind == com.platinum20.dashboard.media.ResumeKind.READING && item.image.isBlank()) {
            SpeechCover(Modifier.width(w).height(h), item.title, item.subtitle)
        }
        if (item.coverImage().isNotBlank()) {
            AsyncImage(model = item.coverImage(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.width(w).height(h))
        }
        if (item.durationMs > 0) {
            ProgressLine(
                progress = { item.progress },
                modifier = Modifier.align(Alignment.BottomCenter),
                track = Color.Black.copy(alpha = 0.45f),
                height = 3.dp,
            )
        }
    }
}

/** Il fumetto di sempre del media, più «Ricomincia da capo» e «Togli» (esce dalla card, resta in Cronologia). */
internal fun showResumeBubble(context: android.content.Context, item: ResumeItem, openRoute: ((String) -> Unit)?) {
    val restart = openRoute?.let { open ->
        act(BubbleGroup.CAMBIA, Icons.Outlined.Replay, "Ricomincia da capo", "da 0:00 invece che da ${Resume.clock(item.positionMs)}") {
            openResumeItem(context, item.copy(positionMs = 0), openRoute = open)
        }
    }
    val key = HomeResume.dismissKey(item)
    showMediaBubble(
        context, item, openRoute,
        extra = listOfNotNull(restart),
        remove = Slot.remove {
            MediaHistory.dismiss(key)
            CaptureFeedback.tell(context, "Tolto da Riprendi", Icons.Outlined.Replay) { MediaHistory.dismiss(key, back = true) }
        },
    )
}
