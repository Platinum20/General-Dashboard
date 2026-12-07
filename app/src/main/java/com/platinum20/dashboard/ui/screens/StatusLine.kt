package com.platinum20.dashboard.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.Instant

/**
 * Lo stato di un collegamento (WindTre, Creators Pro, Gmail), per la regola "lo stato dice la
 * verità" (revisione 1.402): un dato vecchio lo dice, un accesso scaduto lo dice, e l'azione è lì accanto.
 */
data class LinkStatus(val kind: Kind, val line: String?) {
    enum class Kind { OK, STALE, EXPIRED, ERROR }

    /** Il dato sotto va mostrato sbiadito: c'è, ma non è di adesso. */
    val faded: Boolean get() = kind != Kind.OK

    companion object {
        /** Qualcosa non si è caricato: la frase + «Riprova» accanto, arancio (revisione congrua 19). */
        fun error(line: String): LinkStatus = LinkStatus(Kind.ERROR, line)

        /**
         * [readAt] = l'ultima lettura buona (0 = mai). Vecchio oltre [staleAfter]: di solito più volte il giro
         * di rilettura, così una lettura saltata non accende niente.
         */
        fun of(linked: Boolean, expired: Boolean, readAt: Long, now: Long, staleAfter: Long, ago: (Long) -> String = ::agoLabel): LinkStatus = when {
            !linked -> LinkStatus(Kind.OK, null)
            expired -> LinkStatus(Kind.EXPIRED, "Accesso scaduto" + (readAt.takeIf { it > 0 }?.let { " · dati di " + ago(it) } ?: ""))
            readAt > 0 && now - readAt > staleAfter -> LinkStatus(Kind.STALE, "Letto " + ago(readAt))
            else -> LinkStatus(Kind.OK, null)
        }

        private fun agoLabel(at: Long): String = relativeTime(Instant.ofEpochMilli(at))
    }
}

/**
 * La riga di stato dentro una card, sopra il dato: icona, la frase e l'azione ("Rientra", "Aggiorna").
 * Entra dall'alto una volta, con [Motion.settle] (tabella delle animazioni della revisione).
 */
@Composable
fun StatusLine(status: LinkStatus, action: String?, onAction: (() -> Unit)?, modifier: Modifier = Modifier, start: Dp = 16.dp) {
    val text = status.line
    val shown = remember(status.kind) { androidx.compose.animation.core.MutableTransitionState(false) }.apply { targetState = text != null }
    AnimatedVisibility(shown, enter = fadeIn(Motion.settle()) + expandVertically(Motion.settle(), expandFrom = Alignment.Top), modifier = modifier) {
        StatusRow(text.orEmpty(), warn = status.kind == LinkStatus.Kind.EXPIRED || status.kind == LinkStatus.Kind.ERROR, action = action, onAction = onAction, start = start)
    }
}

/**
 * LA riga di stato (revisione congrua 19 e 62), uguale in Home e nelle pagine: pallino, cosa succede, il verbo blu
 * a destra («Aggiornato 3 h fa · Aggiorna», «WindTre è uscito · Rientra»). Pallino arancio = attenzione, grigio = solo
 * vecchio. [onClick] = tutta la riga si tocca (la Home apre il fumetto con le scelte).
 */
@Composable
fun StatusRow(
    text: String,
    warn: Boolean,
    action: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
    start: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
) {
    val tint = if (warn) Urgent.current else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = start, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(tint, CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = tint,
            maxLines = nameLines(),
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (action != null && onAction != null) CanvasButton(action, onClick = onAction)
    }
}

/** Quanto è sbiadito il dato vecchio sotto la riga di stato. */
const val FADED_ALPHA = 0.5f
