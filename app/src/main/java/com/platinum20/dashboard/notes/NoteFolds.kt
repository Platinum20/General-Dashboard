package com.platinum20.dashboard.notes

import android.content.Context

/**
 * Le parti chiuse di ogni nota (2026-12-08): titoli e voci con sotto-voci chiusi restano chiusi quando riapri la nota,
 * come in Notion. Per nota, il testo delle righe chiuse; nelle preferenze, non nel testo della nota.
 */
object NoteFolds {
    private const val PREFS = "note_folds"

    fun get(context: Context, id: Long?): Set<String> {
        if (id == null) return emptySet()
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(id.toString(), null)?.toSet().orEmpty()
    }

    fun set(context: Context, id: Long?, folded: Set<String>) {
        if (id == null) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (folded.isEmpty()) prefs.edit().remove(id.toString()).apply() else prefs.edit().putStringSet(id.toString(), folded.toSet()).apply()
    }
}
