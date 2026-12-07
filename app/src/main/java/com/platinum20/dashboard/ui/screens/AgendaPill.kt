package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp

/**
 * La pillola che una pagina mette al centro della riga del + (la «Oggi ↑» dell'Agenda). La disegna la barra, sopra
 * la pagina: disegnata dalla pagina stava sotto la barra larga tutto lo schermo e il tocco non arrivava (Antonio, 2 dic).
 */
object BarPill {
    data class Pill(val text: String, val onClick: () -> Unit)
    var now by androidx.compose.runtime.mutableStateOf<Pill?>(null)
    /** Il filtro acceso («Solo turni ✕»): passa davanti a «Oggi», un tocco lo spegne (bozza B, 2026-12-07). */
    var filter by androidx.compose.runtime.mutableStateOf<Pill?>(null)
    val shown: Pill? get() = filter ?: now
}

/** La pillola di un filtro acceso: il nome e la croce per spegnerlo. */
internal fun filterPill(text: String) = "$text  ✕"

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
            // Niente vetro: la pillola sta dentro la pagina, e il vetro che legge la pagina sotto (backdrop del NavHost)
            // leggeva sé stesso e faceva chiudere l'app appena compariva (1.674.0). Card piena col suo bordo.
            .shadow(6.dp, shape)
            .background(MaterialTheme.colorScheme.card, shape)
            .border(glassRim(), shape)
            .clickable { haptic(Haptic.TICK); onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
    )
}
