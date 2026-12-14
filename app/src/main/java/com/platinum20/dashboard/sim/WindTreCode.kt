package com.platinum20.dashboard.sim

import android.content.Context
import com.platinum20.dashboard.mail.MailCode

/**
 * Il codice di conferma che WindTre manda per mail a ogni accesso nuovo ("981707 è il tuo codice di
 * verifica.", da accesso-clienti@windtre.it, vale 5 minuti), letto da Gmail con [MailCode].
 */
object WindTreCode {
    private const val QUERY = "from:accesso-clienti@windtre.it newer_than:1d"

    /** Il codice dall'oggetto (o dal testo) della mail; null se non c'è. */
    fun fromText(text: String): String? =
        Regex("""(\d{4,8})\s+è il tuo codice""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)
            ?: Regex("""codice di verifica è\s*(\d{4,8})""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)

    suspend fun await(context: Context, since: Long): String? = MailCode.await(context, QUERY, since, ::fromText)
}
