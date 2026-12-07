package com.platinum20.dashboard.ui.screens

import android.content.Context
import com.platinum20.dashboard.calendar.EventColors
import com.platinum20.dashboard.notes.ItemColors

/**
 * Il fumetto dei colori per le cose che non stanno nel calendario del telefono (Da fare, pacchi, abitudini, turni,
 * viaggi): gli stessi 11 colori degli eventi su una fila, salvati in [ItemColors]. Ritoccare quello acceso torna al
 * colore del tipo.
 */
internal fun showItemColorBubble(context: Context, key: String, kind: String, title: String, shown: Int) {
    ItemColors.init(context)
    val now = EventColors.current(EventColors.DEFAULT, null, ItemColors.of(key))
    ActionBubble.show(
        BubbleHead(kind, title, shown),
        *eventColorActions(EventColors.DEFAULT, now) { choice -> ItemColors.set(context, key, choice?.argb) }.toTypedArray(),
    )
}

/** La chiave del colore di una scheda Da fare/pacco/abitudine. */
internal fun ItemKind.colorKey(id: Long): String = when (this) {
    ItemKind.TASK -> ItemColors.task(id)
    ItemKind.PARCEL -> ItemColors.parcel(id)
    ItemKind.HABIT -> ItemColors.habit(id)
}
