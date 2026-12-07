package com.platinum20.dashboard.widget

import com.platinum20.dashboard.today.BriefAction
import com.platinum20.dashboard.today.BriefKind
import com.platinum20.dashboard.today.BriefLine
import com.platinum20.dashboard.weather.HourlyPoint
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Una riga di "Adesso" nel widget Oggi, con l'azione rapida se si può fare dalla schermata Home. */
data class WidgetBrief(val text: String, val urgent: Boolean = false, val action: BriefAction? = null, val targetId: Long? = null)

/** Le parti di testo dei widget, separate da RemoteViews per poterle provare. */
object WidgetRows {
    private val LONG_DATE = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)
    private val HOUR = DateTimeFormatter.ofPattern("H")
    private val SHORT_DATE = DateTimeFormatter.ofPattern("EEEE d", Locale.ITALIAN)

    /** Sotto la temperatura: "Sereno · 22°/10° · pioggia 40%" (la pioggia solo dal 30%). */
    fun weatherLine(description: String, max: String?, min: String?, rainChance: Int?): String =
        description +
            (if (max != null && min != null) " · $max/$min" else "") +
            (rainChance?.takeIf { it >= 30 }?.let { " · pioggia $it%" } ?: "")

    /** "LUNEDÌ 9 NOVEMBRE": l'etichetta in cima al widget Oggi. */
    fun dateLabel(day: LocalDate): String = day.format(LONG_DATE).uppercase(Locale.ITALIAN)

    /** "SABATO 21 · ROMA": l'etichetta del blocco colorato del widget Oggi (giro 2). */
    fun todayLabel(day: LocalDate, place: String?): String =
        // Accanto a «ADESSO ›», a destra come il numero delle card (giro 3, 5): «lun 9 · Roma».
        listOfNotNull(
            day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ITALIAN).removeSuffix(".") + " " + day.dayOfMonth,
            place?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")

    /** Cosa ci sta nel widget Oggi: quante ore sotto il meteo (0 = nessuna) e se c'è posto per la prossima cosa. */
    data class TodayParts(val hours: Int, val next: Boolean)

    fun todayParts(size: WidgetSize): TodayParts = TodayParts(
        hours = if (size.heightDp < 150) 0 else (size.widthDp / 52).coerceIn(3, 7),
        next = size.heightDp >= 120,
    )

    /** "Lunedì 9": il titolo del widget Calendario. */
    fun dayTitle(day: LocalDate): String =
        day.format(DateTimeFormatter.ofPattern("EEEE d", Locale.ITALIAN)).replaceFirstChar { it.titlecase(Locale.ITALIAN) }

    /** Azioni che il widget sa fare da solo: pacco arrivato, abitudine fatta. I promemoria non si spuntano (Antonio, 1.376). */
    private val WIDGET_ACTIONS = setOf(BriefAction.PARCEL_ARRIVED, BriefAction.HABIT_DONE)

    /** Le righe di "Adesso" del widget Oggi, con il tasto Fatto quando agisce su una cosa sola. */
    fun briefEntries(lines: List<BriefLine>, max: Int): List<WidgetBrief> =
        lines.take(max.coerceAtLeast(0)).map { line ->
            val id = line.targetIds.singleOrNull()
            if (line.action in WIDGET_ACTIONS && id != null) WidgetBrief(line.text, line.urgent, line.action, id)
            else WidgetBrief(line.text, line.urgent)
        }

    /** Che cosa resta di "Adesso" nel widget, come nella Home dalla 1.314: pioggia, meteo, abitudini. */
    private val ADESSO_KINDS = setOf(BriefKind.RAIN, BriefKind.WEATHER, BriefKind.HABIT)

    /**
     * Le righe del widget Oggi: prima pioggia e abitudini di Adesso, poi tutto Oggi del calendario ([items], le stesse
     * righe del widget Calendario e dell'app, anche le cose finite), niente "oggi" diverso (Antonio, 2026-11-10).
     * Se non c'è posto l'ultima riga dice quante ne restano.
     */
    fun todayEntries(brief: List<BriefLine>, items: List<AgendaRow.Item>, max: Int): List<WidgetBrief> {
        if (max <= 0) return emptyList()
        val all = briefEntries(brief.filter { it.kind in ADESSO_KINDS }, Int.MAX_VALUE) +
            items.map { WidgetBrief(listOfNotNull(it.time, (if (it.done) "✓ " else "") + it.title).joinToString("  "), urgent = it.late) }
        if (all.size <= max) return all
        val shown = (max - 1).coerceAtLeast(1)
        return all.take(shown) + WidgetBrief(AgendaRows.moreText(all.size - shown))
    }

    /** Quante righe di Adesso stanno sotto il blocco del meteo: 34dp l'una, niente se il widget è basso. */
    fun linesForHeight(heightDp: Int): Int = ((heightDp - HERO_DP) / LINE_DP).coerceIn(0, 5)

    private const val HERO_DP = 112
    private const val LINE_DP = 34

    /** Le prossime ore del widget Meteo: una ogni [step], a partire dall'ora dopo quella di adesso. */
    fun hours(hourly: List<HourlyPoint>, now: LocalDateTime, count: Int, step: Int = 2): List<HourlyPoint> {
        val next = hourly.filter { it.time.isAfter(now) }
        return next.filterIndexed { i, _ -> i % step == 0 }.take(count.coerceAtLeast(0))
    }

    /** "15": l'ora di una colonna del widget Meteo. */
    fun hourLabel(time: LocalDateTime): String = time.format(HOUR)

    /** Quante ore stanno nel widget Meteo: servono spazio in altezza e almeno 56dp a colonna. */
    fun hourColumns(size: WidgetSize): Int = if (size.heightDp < 200) 0 else (size.widthDp / 56).coerceIn(3, 6)
}
