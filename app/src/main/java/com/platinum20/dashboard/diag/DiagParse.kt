package com.platinum20.dashboard.diag

/**
 * Pure: i conti del registro per il debug (calore, CPU), separati da Android così si provano nei test.
 */
internal object DiagParse {
    /** Un thread da /proc/self/task/<tid>/stat: nome e tempo di CPU (utente + sistema) in tick. */
    data class ThreadTicks(val name: String, val ticks: Long)

    /**
     * Legge una riga di /proc/.../stat. Il nome sta fra parentesi e può contenere spazi e ")":
     * si taglia all'ultima ")", poi utime e stime sono il 12° e 13° campo dopo.
     */
    fun threadTicks(line: String): ThreadTicks? {
        val open = line.indexOf('(')
        val close = line.lastIndexOf(')')
        if (open < 0 || close < open) return null
        val name = line.substring(open + 1, close).trim()
        val rest = line.substring(close + 1).trim().split(' ').filter { it.isNotEmpty() }
        // rest[0] = stato, rest[11] = utime, rest[12] = stime
        val utime = rest.getOrNull(11)?.toLongOrNull() ?: return null
        val stime = rest.getOrNull(12)?.toLongOrNull() ?: return null
        return ThreadTicks(name, utime + stime)
    }

    /**
     * I thread che hanno usato più CPU fra due campioni, sommati per nome (i tanti "DefaultDispatch" diventano uno).
     * Percentuale di UN core: 100 = un core sempre pieno. Restano fuori quelli sotto [minPercent].
     */
    fun topThreads(
        before: Map<Int, ThreadTicks>,
        after: Map<Int, ThreadTicks>,
        ticksPerSecond: Long,
        seconds: Double,
        n: Int = 6,
        minPercent: Int = 2,
    ): List<Pair<String, Int>> {
        if (seconds <= 0 || ticksPerSecond <= 0) return emptyList()
        val byName = HashMap<String, Long>()
        for ((tid, now) in after) {
            val delta = now.ticks - (before[tid]?.ticks ?: now.ticks)
            if (delta > 0) byName[now.name] = (byName[now.name] ?: 0) + delta
        }
        return byName.entries
            .map { it.key to percent(it.value, ticksPerSecond, seconds) }
            .filter { it.second >= minPercent }
            .sortedByDescending { it.second }
            .take(n)
    }

    /** Tick di CPU in percentuale di un core nel tempo passato. */
    fun percent(ticks: Long, ticksPerSecond: Long, seconds: Double): Int =
        if (seconds <= 0 || ticksPerSecond <= 0) 0 else Math.round(ticks * 100.0 / ticksPerSecond / seconds).toInt()

    /** PowerManager.THERMAL_STATUS_*: il nome in italiano, per leggerlo senza tabella accanto. */
    fun thermalName(status: Int): String = when (status) {
        0 -> "normale"
        1 -> "lieve"
        2 -> "moderato"
        3 -> "forte"
        4 -> "critico"
        5 -> "emergenza"
        6 -> "spegnimento"
        else -> "?"
    }

    /** I decoder fatti dal processore e non dal chip video: scaldano molto di più. */
    fun isSoftwareDecoder(name: String): Boolean {
        val n = name.lowercase()
        return n.startsWith("omx.google.") || n.startsWith("c2.android.") || n.contains(".sw.") ||
            n.startsWith("ffmpeg") || n.contains("libgav1") || n.contains("dav1d")
    }
}
