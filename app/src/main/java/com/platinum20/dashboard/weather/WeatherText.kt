package com.platinum20.dashboard.weather

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Le frasi del meteo (revisione 2026-11-22, Antonio: card C + pagina A): ogni numero con una parola che dice
 * se è tanto o poco, massima e minima scritte per esteso. Logica pura, così i test leggono le stesse frasi.
 */
object WeatherText {

    /** "max 19° · min 10°": "19° / 10°" non diceva quale fosse la massima. */
    fun range(max: Double, min: Double): String = "max ${max.asTemp()} · min ${min.asTemp()}"

    /** La minima da adesso alle 7 di domattina: la sera conta quella, non la minima di oggi già passata. */
    fun tonightMin(hours: List<HourlyPoint>, now: LocalDateTime): Double? {
        val until = now.toLocalDate().plusDays(1).atTime(7, 0)
        return hours.filter { !it.time.isBefore(now.withMinute(0)) && it.time.isBefore(until) && !it.temperature.isNaN() }
            .minOfOrNull { it.temperature }
    }

    /** La riga della sera in Adesso: "Domani sereno · max 19° · min 9°", la pioggia solo da 40% in su. */
    fun tomorrowLine(d: DailyPoint): String {
        val sky = WeatherCodes.description(d.code).lowercase()
        val wet = wet(d.code)
        // Solo «(forte)»: «pioggia debole 60% (moderata)» si contraddiceva.
        val amount = rainAmount(d.precipitationSum)?.takeIf { it == "forte" }?.let { " ($it)" }.orEmpty()
        val rain = when {
            d.precipitationProbability < 40 -> ""
            wet -> " ${d.precipitationProbability}%$amount"
            else -> " · pioggia ${d.precipitationProbability}%$amount"
        }
        return "Domani $sky$rain · ${range(d.max, d.min)}"
    }

    /** Una nota del meteo accanto al cielo, e se va in arancio (idee 14, 15, 58, 92). */
    data class Note(val text: String, val urgent: Boolean = false)

    /** Da quanti km/h il vento si dice (idea 14). */
    const val WIND_STRONG = 30.0

    /** Quante ore avanti si guarda per un temporale (idea 92). */
    const val STORM_HOURS = 6

    private val clock = java.time.format.DateTimeFormatter.ofPattern("HH:mm")

    /**
     * La cosa del meteo che cambia i piani adesso, una sola, in quest'ordine: un temporale in arrivo «⚡ temporale
     * alle 17» (arancio), la pioggia che smette «smette verso le 17», il vento forte «vento 45 km/h», l'alba o il
     * tramonto nell'ora prima «tramonto 16:34». Null se niente.
     */
    fun nowNote(
        current: CurrentWeather, hourly: List<HourlyPoint>, today: DailyPoint?,
        nowcast: List<Pair<LocalDateTime, Double>>, now: LocalDateTime,
    ): Note? {
        val stormNow = WeatherCodes.kind(current.code) == WeatherCodes.Kind.STORM
        if (!stormNow) hourly.filter { it.time.isAfter(now) && !it.time.isAfter(now.plusHours(STORM_HOURS.toLong())) }
            .firstOrNull { WeatherCodes.kind(it.code) == WeatherCodes.Kind.STORM }
            ?.let { return Note("ϟ temporale alle ${it.time.hour}", urgent = true) }
        val raining = current.precipitation >= 0.1 || wet(current.code)
        if (raining) {
            val upcoming = nowcast.filter { !it.first.isBefore(now) }
            val stop = upcoming.firstOrNull { it.second < 0.1 }?.first
                ?: hourly.firstOrNull { it.time.isAfter(now) && !wet(it.code) && it.precipitationProbability < 40 }?.time
            stop?.takeIf { it.isBefore(now.plusHours(12)) }?.let { return Note("smette verso le ${it.format(clock)}") }
        }
        if (current.windSpeed >= WIND_STRONG) return Note("vento ${current.windSpeed.toInt()} km/h")
        today?.sunset?.takeIf { it.isAfter(now) && !it.isAfter(now.plusHours(1)) }?.let { return Note("tramonto ${it.format(clock)}") }
        today?.sunrise?.takeIf { it.isAfter(now) && !it.isAfter(now.plusHours(1)) }?.let { return Note("alba ${it.format(clock)}") }
        return null
    }

    /** Quanta pioggia (idea 59): «poca», «moderata», «forte» dai millimetri del giorno; null se non piove. */
    fun rainAmount(mm: Double): String? = when {
        mm < 0.2 -> null
        mm < 2.0 -> "poca"
        mm < 10.0 -> "moderata"
        else -> "forte"
    }

    private fun wet(code: Int): Boolean =
        WeatherCodes.kind(code) in setOf(WeatherCodes.Kind.DRIZZLE, WeatherCodes.Kind.RAIN, WeatherCodes.Kind.STORM)

    fun humidity(percent: Int): String = when {
        percent < 35 -> "Aria secca"
        percent <= 65 -> "Nella norma"
        percent <= 85 -> "Aria umida"
        else -> "Molto umida"
    }

    /** Da dove arriva il vento, per esteso: i gradi di Open-Meteo sono la direzione di provenienza. */
    fun windFrom(degrees: Int): String {
        val names = listOf("nord", "nord-est", "est", "sud-est", "sud", "sud-ovest", "ovest", "nord-ovest")
        return names[((degrees % 360 + 360) % 360 + 22) / 45 % 8]
    }

    /** "Brezza da nord-ovest": la forza in una parola (scala Beaufort semplificata), poi la provenienza. */
    fun wind(kmh: Double, degrees: Int): String {
        val force = when {
            kmh.isNaN() -> return "–"
            kmh < 2 -> return "Calma"
            kmh < 12 -> "Brezza leggera"
            kmh < 29 -> "Brezza"
            kmh < 50 -> "Vento forte"
            else -> "Burrasca"
        }
        return "$force da ${windFrom(degrees)}"
    }

    fun uv(index: Double): String = when {
        index < 3 -> "Basso"
        index < 6 -> "Moderato"
        index < 8 -> "Alto: meglio la crema"
        index < 11 -> "Molto alto: crema e ombra"
        else -> "Estremo: evita il sole"
    }

    /** "9 ore e 44 minuti di luce" tra alba e tramonto. */
    fun daylight(sunrise: LocalDateTime?, sunset: LocalDateTime?): String? {
        if (sunrise == null || sunset == null || !sunset.isAfter(sunrise)) return null
        val minutes = Duration.between(sunrise, sunset).toMinutes()
        val h = minutes / 60
        val m = minutes % 60
        val hours = if (h == 1L) "1 ora" else "$h ore"
        return when (m) {
            0L -> "$hours di luce"
            1L -> "$hours e 1 minuto di luce"
            else -> "$hours e $m minuti di luce"
        }
    }

    /** Dove sta il sole sull'arco da alba (0) a tramonto (1); prima dell'alba 0, dopo il tramonto 1. */
    fun sunProgress(sunrise: LocalDateTime?, sunset: LocalDateTime?, now: LocalDateTime): Float? {
        if (sunrise == null || sunset == null || !sunset.isAfter(sunrise)) return null
        val total = Duration.between(sunrise, sunset).toMinutes().toFloat()
        return (Duration.between(sunrise, now).toMinutes() / total).coerceIn(0f, 1f)
    }

    /**
     * La riga sotto l'arco, corta perché la tessera è mezza riga: di giorno quanta luce resta ("Ancora 2 h 10 min", la tessera dice già Alba · Tramonto),
     * altrimenti quanta ce n'è in tutto ("9 h 24 min di luce").
     */
    fun daylightShort(sunrise: LocalDateTime?, sunset: LocalDateTime?, now: LocalDateTime): String? {
        if (sunrise == null || sunset == null || !sunset.isAfter(sunrise)) return null
        val day = now.isAfter(sunrise) && now.isBefore(sunset)
        val minutes = Duration.between(if (day) now else sunrise, sunset).toMinutes()
        val h = minutes / 60
        val m = minutes % 60
        val span = when {
            h == 0L -> "$m min"
            m == 0L -> "$h h"
            else -> "$h h $m min"
        }
        return if (day) "Ancora $span" else "$span di luce"
    }

    /** La riga sotto la qualità dell'aria, corta come le altre tessere: cosa vuol dire per stare fuori. */
    fun air(europeanAqi: Int): String = when {
        europeanAqi < 40 -> "Bene per stare fuori"
        europeanAqi < 60 -> "Meno sforzi fuori"
        europeanAqi < 100 -> "Evita sforzi fuori"
        else -> "Meglio stare dentro"
    }

    /** Il pallino sulla barra dell'aria: l'indice europeo da 0 (buona) a 100 e oltre (pessima). */
    fun airPosition(europeanAqi: Int): Float = (europeanAqi / 100f).coerceIn(0f, 1f)

    /**
     * La riga del dato vecchio in cima alla pagina, da [Freshness.label]: "Dati di 5 min fa", "Dati delle 9:05",
     * "Dati di ieri 18:20", "Dati del 20/10".
     */
    fun staleLine(age: String): String = when {
        age.startsWith("alle ") -> "Dati delle " + age.removePrefix("alle ")
        age.first().isDigit() && age.contains('/') -> "Dati del $age"
        else -> "Dati di $age"
    }

    /** Oltre un'ora il dato è vecchio e lo si dice in cima alla pagina; anche subito se l'ultimo giro è fallito. */
    const val STALE_MS = 60 * 60_000L

    fun isStale(fetchedAt: Long, now: Long, failed: Boolean): Boolean = failed || now - fetchedAt > STALE_MS

    /** Le ore mostrate quando si apre un giorno: dalle 6 alle 21, una ogni tre. */
    val DAY_HOURS = listOf(6, 9, 12, 15, 18, 21)

    fun dayHours(all: List<HourlyPoint>, date: LocalDate): List<HourlyPoint> =
        DAY_HOURS.mapNotNull { h -> all.firstOrNull { it.time.toLocalDate() == date && it.time.hour == h } }

    /** La frase sotto le ore di un giorno aperto: il cielo, la pioggia se ce n'è, il vento se si sente. */
    fun dayPhrase(d: DailyPoint): String = listOfNotNull(
        WeatherCodes.description(d.code),
        d.precipitationSum.takeIf { !it.isNaN() && it >= 0.5 }?.let {
            // Se il cielo dice già "Pioggia", solo i millimetri.
            if (wet(d.code)) "${Math.round(it)} mm" else "pioggia ${Math.round(it)} mm"
        },
        d.windMax.takeIf { !it.isNaN() && it >= 12 }?.let { "vento fino a ${Math.round(it)} km/h" },
    ).joinToString(" · ")
}
