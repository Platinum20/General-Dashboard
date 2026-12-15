package com.platinum20.dashboard.today

import com.platinum20.dashboard.media.Resume
import com.platinum20.dashboard.media.ResumeItem
import com.platinum20.dashboard.media.ResumeKind
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * La card "Riprendi" della Home: la cosa lasciata a metà nelle ultime 24 ore, in un tocco.
 * Sta fuori da "Adesso", che dice solo cose con un orario o una scadenza.
 */
object HomeResume {
    /**
     * Niente card se qualcosa sta già suonando: c'è il mini player, e si ascolta una cosa alla volta.
     * [dismissed] = le voci tolte con «Togli» ([dismissKey]): una nuova riproduzione cambia l'ora e la riporta.
     */
    fun pick(items: List<ResumeItem>, now: Long, somethingPlaying: Boolean, dismissed: Set<String> = emptySet()): ResumeItem? =
        if (somethingPlaying) null else Resume.forAdesso(items.filterNot { dismissKey(it) in dismissed }, now)

    /** La scritta della card quando la cosa è nel player: «In corso» o «In pausa». */
    fun stateLabel(playing: Boolean): String = if (playing) "In corso" else "In pausa"

    /** La voce che suona, col punto a cui è arrivata: la card la mostra come una da riprendere. Pura. */
    fun live(item: ResumeItem, positionMs: Long, durationMs: Long, now: Long): ResumeItem =
        item.copy(
            positionMs = if (item.kind == ResumeKind.RADIO) 0 else positionMs,
            durationMs = durationMs.takeIf { it > 0 && item.kind != ResumeKind.RADIO } ?: item.durationMs,
            at = now,
        )

    /** La chiave di una voce tolta: tipo, chiave e ora, così tornando ad ascoltarla rientra. */
    fun dismissKey(item: ResumeItem): String = "${item.kind.name}|${item.key}|${item.at}"

    /** "mancano 32 min · Geopop": quanto resta prima, poi da chi (canale, artista, podcast). */
    fun detail(item: ResumeItem): String =
        listOf(left(item), item.subtitle).filter { it.isNotBlank() }.joinToString(" · ")

    /** "mancano 32 min", "mancano 1 h 7 min"; senza durata nota "da 12:30" (il punto da cui riparte). */
    fun left(item: ResumeItem): String {
        if (!item.unfinished) return ""
        if (item.durationMs <= 0) return "da ${Resume.clock(item.positionMs)}"
        val min = ((item.durationMs - item.positionMs).coerceAtLeast(0) + 59_999) / 60_000
        return when {
            min <= 1 -> "manca 1 min"
            min < 60 -> "mancano $min min"
            min % 60 == 0L -> "mancano ${min / 60} h"
            else -> "mancano ${min / 60} h ${min % 60} min"
        }
    }

    /** In alto a destra nella card: "oggi, 17:40" o "ieri, 23:10" (la card tiene solo le ultime 24 ore). */
    fun whenLeft(at: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val then = Instant.ofEpochMilli(at).atZone(zone)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val day = when (then.toLocalDate()) {
            today -> "oggi"
            today.minusDays(1) -> "ieri"
            else -> then.toLocalDate().format(DateTimeFormatter.ofPattern("d/M"))
        }
        return "$day, ${then.format(DateTimeFormatter.ofPattern("HH:mm"))}"
    }

    /** Video (YouTube e del telefono) in 16:9, il resto (brani, podcast) con la copertina quadrata. */
    fun wide(kind: ResumeKind): Boolean = kind == ResumeKind.YOUTUBE || kind == ResumeKind.VIDEO
}
