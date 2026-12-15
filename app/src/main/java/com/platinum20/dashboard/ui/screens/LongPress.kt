package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.combinedClickable as foundationCombinedClickable

/*
 * Il tieni premuto dell'app: sempre la stessa vibrazione (Antonio 2026-12-15: «su alcune cose non vibra», tipo le
 * news). Il combinedClickable di Compose 1.7 non vibra da solo, quindi ogni file importa questo al posto di quello
 * di Compose: stessa firma, in più [Haptic.LONG_PRESS] prima di [onLongClick]. Se il gesto vibrava già per conto
 * suo, [haptic] scarta il secondo colpo ravvicinato: una vibrazione sola.
 */

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.combinedClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = if (onLongClick == null) {
    foundationCombinedClickable(enabled, onClickLabel, role, null, null, onDoubleClick, onClick)
} else composed {
    val long = withLongHaptic(onLongClick)
    foundationCombinedClickable(enabled, onClickLabel, role, onLongClickLabel, long, onDoubleClick, onClick)
}

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.combinedClickable(
    interactionSource: MutableInteractionSource?,
    indication: Indication?,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = if (onLongClick == null) {
    foundationCombinedClickable(interactionSource, indication, enabled, onClickLabel, role, null, null, onDoubleClick, onClick)
} else composed {
    val long = withLongHaptic(onLongClick)
    foundationCombinedClickable(interactionSource, indication, enabled, onClickLabel, role, onLongClickLabel, long, onDoubleClick, onClick)
}

/** Il gesto di tieni premuto con la sua vibrazione davanti; stabile fra le ricomposizioni. */
@androidx.compose.runtime.Composable
private fun withLongHaptic(onLongClick: () -> Unit): () -> Unit {
    val view = LocalView.current
    val current = rememberUpdatedState(onLongClick)
    return remember(view) { { view.haptic(Haptic.LONG_PRESS); current.value() } }
}
