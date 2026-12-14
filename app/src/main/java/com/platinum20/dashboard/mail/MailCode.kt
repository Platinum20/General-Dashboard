package com.platinum20.dashboard.mail

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Il codice di conferma che un sito manda per mail a ogni accesso nuovo, letto da Gmail ([GmailImap]):
 * così l'accesso da solo ([com.platinum20.dashboard.net.SiteLogin]) rientra senza di te. Uno per tutti i siti:
 * il sito dice solo la ricerca e come trovare il codice nel testo. Solo lettura: la mail non si segna come letta.
 */
object MailCode {
    /** Di solito arriva in pochi secondi: oltre un minuto non si aspetta (batteria). */
    private const val WAIT_MS = 60_000L

    /** Aspetta la mail di [query] arrivata dopo [since] e ne prende il codice con [parse]; null senza Gmail o se non arriva. */
    suspend fun await(context: Context, query: String, since: Long, parse: (String) -> String?): String? = withContext(Dispatchers.IO) {
        val end = System.currentTimeMillis() + WAIT_MS
        // Una sola connessione per tutta l'attesa, non una nuova a ogni controllo.
        val session = runCatching { GmailImap.session(context) }.getOrNull() ?: return@withContext null
        session.use { s ->
            delay(5_000)
            while (System.currentTimeMillis() < end) {
                val found = runCatching {
                    s.search(query).sortedDescending().take(2).firstNotNullOfOrNull { uid ->
                        // Un minuto di margine: l'orologio della mail e quello del telefono non coincidono al secondo.
                        s.message(uid)?.takeIf { it.at >= since - 60_000 }?.let { parse(it.subject) ?: parse(it.body) }
                    }
                }.getOrElse { return@withContext null }
                if (found != null) return@withContext found
                delay(10_000)
            }
        }
        null
    }
}
