package com.platinum20.dashboard.notes

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * La nota a margine (idee da Notion, Antonio 2026-12-08): un appunto attaccato a una riga, solo per te. Sta in fondo alla
 * riga come `[✎](margine:testo)`; l'editor ne fa un segno piccolo che si tocca. Non va nel testo condiviso, nel PDF, nella
 * voce né nelle righe fuori dall'editor. Pure, provate nei test.
 */
object NoteMargins {
    const val SCHEME = "margine:"
    const val MARK = "✎"
    private val rx = Regex(""" ?\[✎]\(margine:([^)\s]*)\)""")

    private fun encode(s: String) = URLEncoder.encode(s.replace('\n', ' ').trim(), "UTF-8")
    private fun decode(s: String) = runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault(s)

    /** Il testo di una nota a margine dal suo indirizzo. */
    fun fromUrl(url: String): String = decode(url.removePrefix(SCHEME))

    /** La nota a margine di una riga, se c'è. */
    fun of(line: String): String? = rx.find(line)?.groupValues?.get(1)?.let(::decode)

    /** Quante note a margine ha il testo. */
    fun count(text: String): Int = rx.findAll(text).count()

    /** La riga [index] con la nota a margine [note] (vuota o null = tolta), sempre in fondo alla riga. */
    fun set(text: String, index: Int, note: String?): String {
        val lines = text.split('\n').toMutableList()
        if (index !in lines.indices) return text
        val bare = rx.replace(lines[index], "").trimEnd()
        lines[index] = if (note.isNullOrBlank()) bare else "$bare [$MARK]($SCHEME${encode(note)})"
        return lines.joinToString("\n")
    }

    /** Il testo senza le note a margine: quello che esce dalla nota. */
    fun strip(text: String): String = if (!text.contains(SCHEME)) text else rx.replace(text, "")
}
