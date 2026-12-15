package com.platinum20.dashboard.media

/**
 * Una voce della coda: [id] resta lo stesso anche se la voce si sposta, così la lista anima bene. [manual] = messa a
 * mano ("Subito dopo", "In fondo"): una lista nuova non la cancella.
 */
data class QueueEntry(val id: Long, val item: ResumeItem, val manual: Boolean = false)

/** "Ripeti" del player (1.563): spento, tutta la coda, solo questo brano. Un tocco passa al successivo. */
enum class Repeat {
    OFF, ALL, ONE;

    fun next(): Repeat = values()[(ordinal + 1) % values().size]
}

/** La coda in un momento: le voci e quella che suona (-1 se nessuna). */
data class QueueState(val entries: List<QueueEntry> = emptyList(), val current: Int = -1) {
    val now: QueueEntry? get() = entries.getOrNull(current)
    val upcoming: List<QueueEntry> get() = if (current < 0) entries else entries.drop(current + 1)
    val hasNext: Boolean get() = current + 1 < entries.size
    val hasPrevious: Boolean get() = current > 0
}

/**
 * La coda unica dell'app: YouTube, musica, Spotify, radio e podcast uno dopo l'altro, in qualunque
 * ordine. Le operazioni sulla lista sono funzioni pure (provate nei test); [CanvasPlayer] le applica,
 * le salva e suona la voce corrente.
 */
object QueueOps {
    /** Stessa cosa? Per YouTube conta il video, che sia guardato o ascoltato. */
    fun same(a: ResumeItem, b: ResumeItem): Boolean {
        fun family(k: ResumeKind) = if (k == ResumeKind.MUSIC) ResumeKind.YOUTUBE else k
        return family(a.kind) == family(b.kind) && a.key == b.key
    }

    /**
     * Suona [item] adesso: se è già la corrente resta lì (aggiornata), se è la prossima si va avanti,
     * se no entra subito dopo la corrente e lo diventa. Quello che veniva dopo resta in coda.
     */
    fun playNow(state: QueueState, item: ResumeItem, id: Long): QueueState {
        val now = state.now
        if (now != null && same(now.item, item)) {
            return state.copy(entries = state.entries.toMutableList().also { it[state.current] = now.copy(item = item) })
        }
        val next = state.entries.getOrNull(state.current + 1)
        if (next != null && same(next.item, item)) {
            return QueueState(state.entries.toMutableList().also { it[state.current + 1] = next.copy(item = item) }, state.current + 1)
        }
        val at = state.current + 1
        val list = state.entries.toMutableList().apply { add(at, QueueEntry(id, item)) }
        return QueueState(list, at)
    }

    fun add(state: QueueState, item: ResumeItem, id: Long, manual: Boolean = false): QueueState =
        state.copy(entries = state.entries + QueueEntry(id, item, manual))

    /** Subito dopo quella che suona. */
    fun addNext(state: QueueState, item: ResumeItem, id: Long, manual: Boolean = false): QueueState {
        val at = (state.current + 1).coerceAtMost(state.entries.size)
        return state.copy(entries = state.entries.toMutableList().apply { add(at, QueueEntry(id, item, manual)) })
    }

    /**
     * Una lista (un album, una playlist, i video di un canale) che parte da [start]: quella toccata suona, il resto
     * della lista la segue in ordine e sostituisce quello che veniva dopo. Le voci messe a mano restano (Antonio
     * 15 dic): suonano subito dopo quella toccata, prima del resto della lista.
     */
    fun playList(state: QueueState, items: List<ResumeItem>, start: Int, firstId: Long): QueueState {
        if (items.isEmpty()) return state
        val past = if (state.current < 0) emptyList() else state.entries.take(state.current + 1)
        val manual = state.upcoming.filter { it.manual }
        val at = start.coerceIn(0, items.size - 1)
        val added = items.mapIndexed { i, it -> QueueEntry(firstId + i, it) }
        val entries = past + added.take(at + 1) + manual + added.drop(at + 1)
        return QueueState(entries, past.size + at)
    }

    fun remove(state: QueueState, id: Long): QueueState {
        val index = state.entries.indexOfFirst { it.id == id }
        if (index < 0) return state
        val list = state.entries.filterNot { it.id == id }
        val current = when {
            index < state.current -> state.current - 1
            // Tolta quella che suona: "avanti" porta a quella che la seguiva.
            index == state.current -> state.current - 1
            else -> state.current
        }
        return QueueState(list, current.coerceAtMost(list.size - 1))
    }

    /** Sposta di [by] posti (-1 su, +1 giù), seguendo la voce corrente se si scavalca. */
    fun move(state: QueueState, id: Long, by: Int): QueueState {
        val from = state.entries.indexOfFirst { it.id == id }
        if (from < 0) return state
        val to = (from + by).coerceIn(0, state.entries.size - 1)
        if (to == from) return state
        val list = state.entries.toMutableList()
        val entry = list.removeAt(from)
        list.add(to, entry)
        val current = when (state.current) {
            from -> to
            in minOf(from, to)..maxOf(from, to) -> if (to < from) state.current + 1 else state.current - 1
            else -> state.current
        }
        return QueueState(list, current)
    }

    /** "Casuale" acceso (1.563): quelle che vengono dopo si mescolano, quella che suona e le passate restano dove sono. */
    fun shuffleUpcoming(state: QueueState, random: kotlin.random.Random): QueueState {
        val keep = state.current + 1
        if (state.entries.size - keep < 2) return state
        return state.copy(entries = state.entries.take(keep) + state.entries.drop(keep).shuffled(random))
    }

    /**
     * "Casuale" spento: quelle che vengono dopo tornano nell'ordine di prima ([order] = gli id com'erano), le voci
     * arrivate nel frattempo restano in fondo nell'ordine in cui sono.
     */
    fun unshuffle(state: QueueState, order: List<Long>): QueueState {
        val keep = state.current + 1
        val rank = order.withIndex().associate { (i, id) -> id to i }
        val upcoming = state.entries.drop(keep).sortedBy { rank[it.id] ?: Int.MAX_VALUE }
        return state.copy(entries = state.entries.take(keep) + upcoming)
    }

    /** Dove si va con "avanti" (1.563): la successiva; a coda finita con "ripeti tutto" si ricomincia dalla prima. */
    fun nextIndex(state: QueueState, repeat: Repeat): Int? = when {
        state.hasNext -> state.current + 1
        repeat == Repeat.ALL && state.entries.isNotEmpty() -> 0
        else -> null
    }

    fun jump(state: QueueState, id: Long): QueueState {
        val index = state.entries.indexOfFirst { it.id == id }
        return if (index < 0) state else state.copy(current = index)
    }

    /**
     * Toccata una voce che viene dopo: parte lei e sparisce da "Dopo", ma quelle che c'erano prima
     * restano in coda (non si saltano tutte fino a lì).
     */
    fun pick(state: QueueState, id: Long): QueueState {
        val index = state.entries.indexOfFirst { it.id == id }
        if (index < 0 || index == state.current) return state
        val list = state.entries.toMutableList()
        val entry = list.removeAt(index)
        // Tolta una passata, la corrente scala di un posto.
        val current = if (index < state.current) state.current - 1 else state.current
        list.add(current + 1, entry)
        return QueueState(list, current + 1)
    }

    /** Rimette una voce tolta al suo posto ([index] nella lista di prima), per "Annulla". */
    fun restore(state: QueueState, entry: QueueEntry, index: Int): QueueState {
        if (state.entries.any { it.id == entry.id }) return state
        val at = index.coerceIn(0, state.entries.size)
        val list = state.entries.toMutableList().apply { add(at, entry) }
        return QueueState(list, if (state.current >= at) state.current + 1 else state.current)
    }

    /** Toglie quello che deve ancora venire (la corrente e le passate restano). */
    fun clearUpcoming(state: QueueState): QueueState =
        if (state.current < 0) QueueState() else QueueState(state.entries.take(state.current + 1), state.current)

    /** Tiene al massimo [keep] voci già ascoltate prima della corrente. */
    fun trim(state: QueueState, keep: Int = 30): QueueState {
        val drop = (state.current - keep).coerceAtLeast(0)
        return if (drop == 0) state else QueueState(state.entries.drop(drop), state.current - drop)
    }
}

/**
 * "Riempi in automatico": quando la coda di Spotify sta per finire si aggiungono altri tuoi brani.
 * Prima quelli degli artisti dell'ultima voce (così il genere resta quello), poi gli altri mescolati;
 * mai uno già in coda o ascoltato da poco.
 */
object QueueFill {
    /** Sotto questo numero di voci dopo quella che suona si riempie. */
    const val LOW = 3
    /** Quante se ne aggiungono ogni volta. */
    const val BATCH = 10

    fun needed(state: QueueState): Boolean {
        val last = state.entries.lastOrNull() ?: return false
        return last.item.kind == ResumeKind.SPOTIFY && state.upcoming.size < LOW
    }

    fun pick(state: QueueState, pool: List<ResumeItem>, seed: Long, count: Int = BATCH): List<ResumeItem> {
        val inQueue = state.entries.map { it.item }
        val fresh = pool.filter { it.kind == ResumeKind.SPOTIFY && it.key.isNotBlank() }
            .distinctBy { it.key }
            .filter { candidate -> inQueue.none { QueueOps.same(it, candidate) } }
        val artists = state.entries.lastOrNull()?.item?.let(::artistsOf).orEmpty().toSet()
        val random = kotlin.random.Random(seed)
        val (near, far) = fresh.shuffled(random).partition { t -> artistsOf(t).any { it in artists } }
        // Al massimo metà dello stesso artista: è un riempimento, non la sua discografia.
        val first = near.take(count / 2)
        return (first + (far + near.drop(first.size)).take(count - first.size)).shuffled(random)
    }

    private fun artistsOf(item: ResumeItem): List<String> =
        item.subtitle.substringBefore(" · ").split(", ").map { it.trim() }.filter { it.isNotBlank() }
}
