package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.dp

/**
 * Una pillola di vetro che galleggia sulla lista (idee 86 e 87): «Oggi ↑», «↑ 2 nuove». Blu perché è un'azione:
 * toccandola la lista ci va.
 */
@Composable
internal fun AgendaPill(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val haptic = rememberHaptic()
    val shape = RoundedCornerShape(50)
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        modifier = modifier
            .bouncyPress(0.94f)
            .clip(shape)
            .glass(shape)
            .clickable { haptic(Haptic.TICK); onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
    )
}
