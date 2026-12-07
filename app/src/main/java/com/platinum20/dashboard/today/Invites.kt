package com.platinum20.dashboard.today

/** Le cose da sistemare nelle Impostazioni: da attivare, o un accesso scaduto. */
enum class Invite(val label: String) {
    AGENDA("agenda"),
    AUTOFILL("compila da solo"),
    SHIFTS("turni scaduti"),
    SIM("SIM scaduta"),
}

/**
 * Gli inviti non stanno in cima a Oggi: si raccolgono nella riga "Impostazioni" in fondo, col pallino arancione,
 * che c'è solo quando resta qualcosa da sistemare (punto 21 D). Funzioni pure.
 */
object Invites {
    fun pending(
        agendaVisible: Boolean,
        calendarGranted: Boolean,
        autoFillEnabled: Boolean,
        autoFillDismissed: Boolean,
        shiftsExpired: Boolean = false,
        simExpired: Boolean = false,
    ): List<Invite> = buildList {
        // Prima gli accessi scaduti: senza, i dati smettono di arrivare.
        if (shiftsExpired) add(Invite.SHIFTS)
        if (simExpired) add(Invite.SIM)
        if (agendaVisible && !calendarGranted) add(Invite.AGENDA)
        if (!autoFillEnabled && !autoFillDismissed) add(Invite.AUTOFILL)
    }

    /**
     * La riga arancione con gli stessi verbi della bolla (idea R1-3): "Consenti l'agenda · attiva Compila da solo",
     * "Rientra in Creators Pro e in WindTre". Null se non c'è niente.
     */
    fun line(invites: List<Invite>): String? {
        if (invites.isEmpty()) return null
        val back = invites.mapNotNull { when (it) { Invite.SHIFTS -> "Creators Pro"; Invite.SIM -> "WindTre"; else -> null } }
        val parts = listOfNotNull(
            back.takeIf { it.isNotEmpty() }?.let { "rientra in " + it.joinToString(" e in ") },
            "consenti l'agenda".takeIf { Invite.AGENDA in invites },
            "attiva Compila da solo".takeIf { Invite.AUTOFILL in invites },
        )
        return parts.joinToString(" · ").replaceFirstChar { it.uppercase() }
    }

    /**
     * La riga di stato della Home (revisione congrua 62): cosa succede + il verbo blu a destra. Una cosa sola dice il suo
     * verbo («WindTre è uscito · Rientra»); più cose «2 cose da sistemare · Sistema». Null se non c'è niente.
     */
    fun status(invites: List<Invite>): Pair<String, String>? = when {
        invites.isEmpty() -> null
        invites.size > 1 -> "${invites.size} cose da sistemare" to "Sistema"
        else -> when (invites.single()) {
            Invite.SHIFTS -> "Creators Pro è uscito" to "Rientra"
            Invite.SIM -> "WindTre è uscito" to "Rientra"
            Invite.AGENDA -> "L'agenda del telefono non è qui" to "Consenti"
            Invite.AUTOFILL -> "Compila da solo è spento" to "Attiva"
        }
    }
}
