package com.platinum20.dashboard.notes

/**
 * Più comandi della tastiera nello stesso fotogramma (2026-12-09, «xiao» + Invio): il campo li applica al suo testo,
 * che non ha ancora le regole dell'editor applicate al comando prima (la voce nuova dopo Invio, il blocco tolto…). Qui
 * si prende solo la modifica della tastiera ([raw] → [typed]) e la si rifà sul testo dell'editor ([ours], nato da
 * [raw]). Prima le regole confrontavano con un testo vecchio: Invio in una lista non faceva la voce nuova, e un testo
 * poteva tornare due volte. Pura.
 */
object ImeRebase {
    data class Result(val text: String, val map: (Int) -> Int)

    private data class Diff(val a: Int, val b: Int, val ins: String) {
        val delta: Int get() = ins.length - (b - a)
    }

    private fun diff(from: String, to: String): Diff {
        var a = 0
        val max = minOf(from.length, to.length)
        while (a < max && from[a] == to[a]) a++
        var s = 0
        while (s < max - a && from[from.length - 1 - s] == to[to.length - 1 - s]) s++
        return Diff(a, from.length - s, to.substring(a, to.length - s))
    }

    /** Null = le due modifiche si toccano: meglio tenere quello della tastiera così com'è. */
    fun apply(raw: String, typed: String, ours: String): Result? {
        if (raw == ours) return Result(typed) { it }
        if (raw == typed) return Result(ours) { it }
        val k = diff(raw, typed)
        val o = diff(raw, ours)
        return when {
            // La tastiera scrive dopo (o proprio dove finisce) quello che ha fatto l'editor: va dopo.
            k.a >= o.b -> {
                val t = ours.substring(0, k.a + o.delta) + k.ins + ours.substring(k.b + o.delta)
                Result(t) { p -> if (p < o.a) p else if (p >= o.b) p + o.delta else o.a + o.ins.length }
            }
            k.b <= o.a -> {
                val t = ours.substring(0, k.a) + k.ins + ours.substring(k.b)
                val oa = o.a + k.delta
                val ob = o.b + k.delta
                Result(t) { p -> if (p < oa) p else if (p >= ob) p + o.delta else oa + o.ins.length }
            }
            else -> null
        }
    }
}
