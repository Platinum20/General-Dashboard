package com.platinum20.dashboard.settings

import android.content.Context
import android.content.SharedPreferences
import com.platinum20.dashboard.media.youtube.SbAction
import com.platinum20.dashboard.media.youtube.SbCategory
import com.platinum20.dashboard.news.voice.ReadingVoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppTheme(val label: String, val description: String) {
    CANVAS("Canvas", "Carta e inchiostro, chiaro o scuro col telefono"),
    DYNAMIC("Material You", "I colori seguono lo sfondo del telefono"),
    // Il nome resta AMOLED per le preferenze salvate: ora segue chiaro e scuro del telefono.
    AMOLED("Puro", "Bianco di giorno, nero AMOLED di sera"),
}

/**
 * Le card della Dashboard, nell'ordine predefinito: prima quello che serve subito, poi le cose
 * da sistemare, infine le letture. Le descrizioni stanno su una riga sola in Personalizza.
 */
enum class HomeCard(val label: String, val description: String) {
    // Il nome resta WEATHER per le preferenze salvate.
    WEATHER("Adesso", "Meteo e cose da sapere ora"),
    RESUME("Media", "Quello che suona o da riprendere"),
    // Il nome resta DAY per le preferenze salvate: dalla 1.314 è il calendario unico, con le note dentro.
    DAY("Agenda", "Oggi e prossimi giorni"),
    // 1.490: le cose senza scadenza escono dal Calendario in una card loro (Antonio, 2026-11-12).
    // Il nome resta LATER per le preferenze salvate. Dalla 1.616 una card sola con gli appunti (Antonio, 2026-11-24):
    // "Appunti" (JOTTINGS) non c'è più, chi l'aveva salvata la perde senza toccare il resto.
    LATER("Appunti", "Da fare, liste, note e salvati"),
    SIM("SIM", "Giga, minuti e rinnovo"),
    DOCS("Documenti", "Carta d'identità, patente e scadenze"),
    // Il nome resta MAIL per le preferenze salvate. Dalla 1.191 solo le mail importanti: le cose trovate si salvano da sole.
    MAIL("Dalla posta", "Le mail importanti non lette"),
    // Il nome resta RECAP per le preferenze salvate: dalla 1.356 è la card News (le storie nuove dall'ultima visita).
    RECAP("News", "Le notizie nuove dall'ultima visita"),
    // 1.634 (Antonio: "lasciamo solo la Home"): le file di Media diventano due card in fondo alla Home.
    MUSIC("Musica", "Mix, playlist, radio e podcast"),
    VIDEO("Video", "I nuovi video dei canali che segui"),
}

data class HomeLayout(val order: List<HomeCard>, val hidden: Set<HomeCard>) {
    // L'ordine è sempre quello scelto, a ogni ora (Antonio 2026-12-07: tolto il riordino con l'ora).
    val visible: List<HomeCard> get() = order.filter { it !in hidden }

    companion object {
        val DEFAULT = HomeLayout(HomeCard.entries, emptySet())

        /**
         * 2 = 1.182: via "Domani" (sta in Adesso), "Trovati per te" dentro "Dalla posta", ordine nuovo.
         * 3 = 1.186: "La giornata" diventa "Prossimi giorni" e torna visibile anche se era nascosta.
         * 4 = 1.314: diventa il Calendario unico (con le note) e torna visibile; via le card Spese e Note.
         */
        const val VERSION = 4

        /** Le card nuove che arrivano sempre in fondo, qualunque fosse l'ordine salvato. */
        private val BOTTOM_NEW = setOf(HomeCard.MUSIC, HomeCard.VIDEO)

        /**
         * Legge ordine e card nascoste salvate. Da una versione vecchia l'ordine torna quello
         * predefinito e "Dalla posta" resta nascosta solo se lo erano sia Posta sia Trovati per te.
         */
        fun read(orderRaw: String?, hiddenRaw: String?, version: Int): HomeLayout {
            fun names(raw: String?) = raw.orEmpty().split(',').filter { it.isNotBlank() }
            fun parse(list: List<String>) = list.mapNotNull { name -> HomeCard.entries.firstOrNull { it.name == name } }
            val oldHidden = names(hiddenRaw).let { if (version < 4) it - "DAY" else it }
            if (version < 2) {
                val hidden = parse(oldHidden).toMutableSet()
                if (hiddenRaw != null && "MAIL" in oldHidden && "FOUND" !in oldHidden) hidden -= HomeCard.MAIL
                return HomeLayout(DEFAULT.order, hidden)
            }
            val order = parse(names(orderRaw)).distinct().toMutableList()
            // Le card aggiunte in versioni successive finiscono nella loro posizione predefinita.
            HomeCard.entries.forEach { card ->
                // Musica e Video (1.634) vanno in fondo alla Home, sotto tutto quello che c'era.
                if (card !in order && card in BOTTOM_NEW) order.add(card)
                else if (card !in order) {
                    val before = HomeCard.entries.take(card.ordinal).lastOrNull { it in order }
                    order.add(if (before == null) 0 else order.indexOf(before) + 1, card)
                }
            }
            return HomeLayout(order, parse(oldHidden).toSet())
        }
    }
}

data class MorningBrief(val enabled: Boolean = false, val hour: Int = 7, val minute: Int = 30) {
    val timeLabel: String get() = "%02d:%02d".format(hour, minute)
}

/** Preferenze dell'app, salvate sul telefono e osservabili dalla UI. */
object AppSettings {
    private const val PREFS = "settings"
    private const val KEY_THEME = "theme"
    private const val KEY_THEME_VERSION = "theme_version"
    /** 2 = nuovo design 1.55: chi aveva Material You o Sistema passa una volta a Canvas. */
    private const val THEME_VERSION = 2
    private const val KEY_CARD_ORDER = "home_card_order"
    private const val KEY_CARD_HIDDEN = "home_card_hidden"
    private const val KEY_CARD_VERSION = "home_card_version"
    private const val KEY_MORNING_ENABLED = "morning_enabled"
    private const val KEY_MORNING_HOUR = "morning_hour"
    private const val KEY_MORNING_MINUTE = "morning_minute"
    private const val KEY_AD_BLOCK = "ad_block"
    private const val KEY_UPDATE_NOTIFY = "update_notify"
    private const val KEY_RAIN_ALERT = "rain_alert"
    private const val KEY_AGENDA_MONTH = "agenda_month"
    private const val KEY_AGENDA_VIEW = "agenda_view"
    private const val KEY_GLOW = "glow"
    private const val KEY_GLOW_MODE = "glow_mode"
    private const val KEY_LIVE_TRIPS = "live_trips"
    private const val KEY_LIVE_SHIFTS = "live_shifts"
    private const val KEY_TRAIN_PACK = "train_pack"
    private const val KEY_SAVED_QUALITY = "saved_quality"
    private const val KEY_READING_VOICE = "reading_voice"
    private const val KEY_WIFI_ONLY = "wifi_only_downloads"
    private const val KEY_HIDE_SHORTS = "video_hide_shorts"
    private const val KEY_HIDE_LIVE = "video_hide_live"
    private const val KEY_HIDE_MEMBERS = "video_hide_members"
    private const val KEY_HIDDEN_NEWS = "news_hidden_sources"
    private const val KEY_AUTOPLAY_NEXT = "video_autoplay_next"
    private const val KEY_NOTE_SYMBOLS = "note_auto_symbols"
    private const val KEY_DIAG_LOG = "diag_log"
    private const val KEY_SPONSORBLOCK = "video_sponsorblock"
    private const val KEY_SPONSOR_ACTION = "video_sponsorblock_"
    private const val KEY_DISLIKES = "video_dislikes"
    private const val KEY_CAPTURE_SAVES = "capture_saves"

    private lateinit var prefs: SharedPreferences
    private val _theme = MutableStateFlow(AppTheme.CANVAS)
    val theme: StateFlow<AppTheme> = _theme.asStateFlow()
    private val _homeLayout = MutableStateFlow(HomeLayout.DEFAULT)
    val homeLayout: StateFlow<HomeLayout> = _homeLayout.asStateFlow()
    private val _morning = MutableStateFlow(MorningBrief())
    val morning: StateFlow<MorningBrief> = _morning.asStateFlow()
    private val _adBlock = MutableStateFlow(true)
    /** Blocco pubblicità nei player di YouTube e Spotify. */
    val adBlock: StateFlow<Boolean> = _adBlock.asStateFlow()
    private val _updateNotify = MutableStateFlow(true)
    /** Notifica quando su GitHub esce una nuova versione dell'app. */
    val updateNotify: StateFlow<Boolean> = _updateNotify.asStateFlow()
    private val _glowMode = MutableStateFlow(com.platinum20.dashboard.ui.screens.GlowMode.LIVE)
    /**
     * L'alone dietro le pagine (1.646 A+B; 1.658 tre scelte): Spento = fondo pieno, Fisso = tema + pioggia,
     * Vivo = anche ora del giorno, cielo e scorrimento. Chi l'aveva spento col vecchio interruttore resta Spento.
     */
    val glowMode: StateFlow<com.platinum20.dashboard.ui.screens.GlowMode> = _glowMode.asStateFlow()
    private val _agendaView = MutableStateFlow(com.platinum20.dashboard.ui.screens.AgendaView.LIST)
    /** La vista dell'Agenda (le quattro icone in alto a destra, 2026-12-08): si riapre nell'ultima scelta, anche dalla card in Home. */
    val agendaView: StateFlow<com.platinum20.dashboard.ui.screens.AgendaView> = _agendaView.asStateFlow()
    private val _rainAlert = MutableStateFlow(false)
    /** Notifica quando sta per piovere (spenta di default). */
    val rainAlert: StateFlow<Boolean> = _rainAlert.asStateFlow()
    private val _liveTrips = MutableStateFlow(true)
    /** Il viaggio vivo: un'ora prima del treno una notifica sola con ritardo, binario e biglietto (acceso di default). */
    val liveTrips: StateFlow<Boolean> = _liveTrips.asStateFlow()
    private val _liveShifts = MutableStateFlow(true)
    /** Il turno dal vivo ([com.platinum20.dashboard.trips.ShiftLive]): acceso di default dal 2026-11-21. */
    val liveShifts: StateFlow<Boolean> = _liveShifts.asStateFlow()
    private val _downloadSaved = MutableStateFlow(true)
    /** I video e gli episodi salvati si scaricano sul telefono (acceso di default; prima era lo zaino del treno). */
    val downloadSaved: StateFlow<Boolean> = _downloadSaved.asStateFlow()
    private val _savedQuality = MutableStateFlow(com.platinum20.dashboard.media.SavedQuality.DEFAULT.height)
    /** Altezza dei video salvati da scaricare (1080 = Full HD, di default; se non c'è si scende). */
    val savedQuality: StateFlow<Int> = _savedQuality.asStateFlow()
    private val _readingVoice = MutableStateFlow(ReadingVoice.DEFAULT)
    /** La voce che legge notizie e punto del giorno. */
    val readingVoice: StateFlow<ReadingVoice> = _readingVoice.asStateFlow()
    private val _wifiOnlyDownloads = MutableStateFlow(false)
    /** Voci, aggiornamenti e media salvati si scaricano solo col Wi-Fi (spento: scarica con qualunque rete). */
    val wifiOnlyDownloads: StateFlow<Boolean> = _wifiOnlyDownloads.asStateFlow()
    private val _hiddenNewsSources = MutableStateFlow<Set<String>>(emptySet())
    /** Le fonti delle News che non vuoi vedere (id di NewsSources): si nascondono tenendo premuta una notizia. */
    val hiddenNewsSources: StateFlow<Set<String>> = _hiddenNewsSources.asStateFlow()
    private val _hideShorts = MutableStateFlow(true)
    /** In Video niente Shorts nella Home e nelle Iscrizioni (acceso di default). */
    val hideShorts: StateFlow<Boolean> = _hideShorts.asStateFlow()
    private val _hideLive = MutableStateFlow(false)
    /** In Video niente live, in corso o in arrivo. */
    val hideLive: StateFlow<Boolean> = _hideLive.asStateFlow()
    private val _hideMembers = MutableStateFlow(true)
    /** In Video niente video riservati ai membri dei canali (acceso di default). */
    val hideMembers: StateFlow<Boolean> = _hideMembers.asStateFlow()
    private val _diagLog = MutableStateFlow(false)
    /** Registro per il debug (Informazioni): spento di default, così non usa batteria né spazio finché non serve. */
    val diagLog: StateFlow<Boolean> = _diagLog.asStateFlow()
    private val _noteSymbols = MutableStateFlow(true)
    /** Nelle note -> diventa →, 1/2 diventa ½, 3x2 diventa 3×2 mentre scrivi (idea Notion 11): acceso di default. */
    val noteSymbols: StateFlow<Boolean> = _noteSymbols.asStateFlow()
    private val _autoplayNext = MutableStateFlow(true)
    /** Finito un video di YouTube (e la coda), parte da solo uno di quelli proposti, come su YouTube. */
    val autoplayNext: StateFlow<Boolean> = _autoplayNext.asStateFlow()
    private val _sponsorBlock = MutableStateFlow(true)
    /** SponsorBlock nei video di YouTube (acceso di default). */
    val sponsorBlock: StateFlow<Boolean> = _sponsorBlock.asStateFlow()
    private val _sponsorActions = MutableStateFlow(SbCategory.entries.associateWith { it.default })
    /** Cosa fare di ogni tipo di segmento di SponsorBlock. */
    val sponsorActions: StateFlow<Map<SbCategory, SbAction>> = _sponsorActions.asStateFlow()
    private val _dislikes = MutableStateFlow(true)
    /** I "Non mi piace" stimati da Return YouTube Dislike nella pagina del video. */
    val dislikes: StateFlow<Boolean> = _dislikes.asStateFlow()
    private val _captureSaves = MutableStateFlow(0)
    /** Quante cose sono state salvate col +: dopo le prime cinque gli esempi nel campo non servono più. */
    val captureSaves: StateFlow<Int> = _captureSaves.asStateFlow()

    /** Un salvataggio in più col +; si smette di contare quando gli esempi sono già spariti. */
    fun countCaptureSave() {
        if (!::prefs.isInitialized || _captureSaves.value >= 100) return
        _captureSaves.value += 1
        prefs.edit().putInt(KEY_CAPTURE_SAVES, _captureSaves.value).apply()
    }

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        load()
    }

    /** Le impostazioni come stanno nel file, per il backup. */
    fun snapshot(): Map<String, Any?> = if (::prefs.isInitialized) prefs.all else emptyMap()

    /** Sostituisce le impostazioni con quelle di un backup e le rilegge subito. */
    fun restore(values: Map<String, Any?>) {
        if (!::prefs.isInitialized) return
        prefs.edit().clear().apply {
            values.forEach { (key, value) ->
                when (value) {
                    is String -> putString(key, value)
                    is Int -> putInt(key, value)
                    is Long -> putLong(key, value)
                    is Float -> putFloat(key, value)
                    is Boolean -> putBoolean(key, value)
                    is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
                }
            }
        }.commit()
        load()
    }

    private fun load() {
        val savedTheme = prefs.getString(KEY_THEME, null)
            ?.let { name -> AppTheme.entries.firstOrNull { it.name == name } }
        // Il nuovo design si vede una volta per tutti; chi vuole torna a Material You dalle Impostazioni.
        _theme.value = if (prefs.getInt(KEY_THEME_VERSION, 1) < THEME_VERSION) {
            prefs.edit().putInt(KEY_THEME_VERSION, THEME_VERSION).apply()
            if (savedTheme == AppTheme.AMOLED) AppTheme.AMOLED else AppTheme.CANVAS.also { setTheme(it) }
        } else {
            savedTheme ?: AppTheme.CANVAS
        }
        _homeLayout.value = readLayout()
        _morning.value = MorningBrief(
            enabled = prefs.getBoolean(KEY_MORNING_ENABLED, false),
            hour = prefs.getInt(KEY_MORNING_HOUR, 7),
            minute = prefs.getInt(KEY_MORNING_MINUTE, 30),
        )
        _adBlock.value = prefs.getBoolean(KEY_AD_BLOCK, true)
        _updateNotify.value = prefs.getBoolean(KEY_UPDATE_NOTIFY, true)
        _rainAlert.value = prefs.getBoolean(KEY_RAIN_ALERT, false)
        // Prima c'era solo lista o mese: chi aveva il mese lo ritrova.
        _agendaView.value = prefs.getString(KEY_AGENDA_VIEW, null)?.let { n -> com.platinum20.dashboard.ui.screens.AgendaView.entries.firstOrNull { it.name == n } }
            ?: if (prefs.getBoolean(KEY_AGENDA_MONTH, false)) com.platinum20.dashboard.ui.screens.AgendaView.MONTH else com.platinum20.dashboard.ui.screens.AgendaView.LIST
        _glowMode.value = prefs.getString(KEY_GLOW_MODE, null)
            ?.let { name -> com.platinum20.dashboard.ui.screens.GlowMode.entries.firstOrNull { it.name == name } }
            ?: if (prefs.getBoolean(KEY_GLOW, true)) com.platinum20.dashboard.ui.screens.GlowMode.LIVE
            else com.platinum20.dashboard.ui.screens.GlowMode.OFF
        _liveTrips.value = prefs.getBoolean(KEY_LIVE_TRIPS, true)
        _liveShifts.value = prefs.getBoolean(KEY_LIVE_SHIFTS, true)
        _downloadSaved.value = prefs.getBoolean(KEY_TRAIN_PACK, true)
        _savedQuality.value = prefs.getInt(KEY_SAVED_QUALITY, com.platinum20.dashboard.media.SavedQuality.DEFAULT.height)
        _readingVoice.value = ReadingVoice.of(prefs.getString(KEY_READING_VOICE, null))
        _wifiOnlyDownloads.value = prefs.getBoolean(KEY_WIFI_ONLY, false)
        _hideShorts.value = prefs.getBoolean(KEY_HIDE_SHORTS, true)
        _hideLive.value = prefs.getBoolean(KEY_HIDE_LIVE, false)
        _hideMembers.value = prefs.getBoolean(KEY_HIDE_MEMBERS, true)
        _hiddenNewsSources.value = prefs.getStringSet(KEY_HIDDEN_NEWS, emptySet()).orEmpty().toSet()
        _autoplayNext.value = prefs.getBoolean(KEY_AUTOPLAY_NEXT, true)
        _noteSymbols.value = prefs.getBoolean(KEY_NOTE_SYMBOLS, true)
        _diagLog.value = prefs.getBoolean(KEY_DIAG_LOG, false)
        _sponsorBlock.value = prefs.getBoolean(KEY_SPONSORBLOCK, true)
        _sponsorActions.value = SbCategory.entries.associateWith { category ->
            val saved = prefs.getString(KEY_SPONSOR_ACTION + category.key, null)
            SbAction.entries.firstOrNull { it.key == saved && it in category.actions } ?: category.default
        }
        _dislikes.value = prefs.getBoolean(KEY_DISLIKES, true)
        _captureSaves.value = prefs.getInt(KEY_CAPTURE_SAVES, 0)
    }

    fun setSponsorBlock(enabled: Boolean) {
        _sponsorBlock.value = enabled
        prefs.edit().putBoolean(KEY_SPONSORBLOCK, enabled).apply()
    }

    fun setSponsorAction(category: SbCategory, action: SbAction) {
        if (action !in category.actions) return
        _sponsorActions.value = _sponsorActions.value + (category to action)
        prefs.edit().putString(KEY_SPONSOR_ACTION + category.key, action.key).apply()
    }

    fun setDislikes(enabled: Boolean) {
        _dislikes.value = enabled
        prefs.edit().putBoolean(KEY_DISLIKES, enabled).apply()
    }

    fun setMorning(brief: MorningBrief) {
        _morning.value = brief
        prefs.edit()
            .putBoolean(KEY_MORNING_ENABLED, brief.enabled)
            .putInt(KEY_MORNING_HOUR, brief.hour)
            .putInt(KEY_MORNING_MINUTE, brief.minute)
            .apply()
    }

    fun setAdBlock(enabled: Boolean) {
        _adBlock.value = enabled
        prefs.edit().putBoolean(KEY_AD_BLOCK, enabled).apply()
    }

    fun setUpdateNotify(enabled: Boolean) {
        _updateNotify.value = enabled
        prefs.edit().putBoolean(KEY_UPDATE_NOTIFY, enabled).apply()
    }

    fun setWifiOnlyDownloads(enabled: Boolean) {
        _wifiOnlyDownloads.value = enabled
        prefs.edit().putBoolean(KEY_WIFI_ONLY, enabled).apply()
    }

    fun setNewsSourceHidden(id: String, hidden: Boolean) {
        val next = if (hidden) _hiddenNewsSources.value + id else _hiddenNewsSources.value - id
        _hiddenNewsSources.value = next
        prefs.edit().putStringSet(KEY_HIDDEN_NEWS, next).apply()
    }

    fun setHideShorts(enabled: Boolean) {
        _hideShorts.value = enabled
        prefs.edit().putBoolean(KEY_HIDE_SHORTS, enabled).apply()
    }

    fun setHideLive(enabled: Boolean) {
        _hideLive.value = enabled
        prefs.edit().putBoolean(KEY_HIDE_LIVE, enabled).apply()
    }

    fun setHideMembers(enabled: Boolean) {
        _hideMembers.value = enabled
        prefs.edit().putBoolean(KEY_HIDE_MEMBERS, enabled).apply()
    }

    fun setDiagLog(enabled: Boolean) {
        _diagLog.value = enabled
        prefs.edit().putBoolean(KEY_DIAG_LOG, enabled).apply()
    }

    fun setNoteSymbols(enabled: Boolean) {
        _noteSymbols.value = enabled
        prefs.edit().putBoolean(KEY_NOTE_SYMBOLS, enabled).apply()
    }

    fun setAutoplayNext(enabled: Boolean) {
        _autoplayNext.value = enabled
        prefs.edit().putBoolean(KEY_AUTOPLAY_NEXT, enabled).apply()
    }

    fun setReadingVoice(voice: ReadingVoice) {
        _readingVoice.value = voice
        prefs.edit().putString(KEY_READING_VOICE, voice.name).apply()
    }

    fun setGlowMode(mode: com.platinum20.dashboard.ui.screens.GlowMode) {
        _glowMode.value = mode
        prefs.edit().putString(KEY_GLOW_MODE, mode.name).apply()
    }

    fun setAgendaView(view: com.platinum20.dashboard.ui.screens.AgendaView) {
        _agendaView.value = view
        prefs.edit().putString(KEY_AGENDA_VIEW, view.name).apply()
    }

    fun setRainAlert(enabled: Boolean) {
        _rainAlert.value = enabled
        prefs.edit().putBoolean(KEY_RAIN_ALERT, enabled).apply()
    }

    fun setLiveTrips(enabled: Boolean) {
        _liveTrips.value = enabled
        prefs.edit().putBoolean(KEY_LIVE_TRIPS, enabled).apply()
    }

    fun setDownloadSaved(enabled: Boolean) {
        _downloadSaved.value = enabled
        prefs.edit().putBoolean(KEY_TRAIN_PACK, enabled).apply()
    }

    fun setSavedQuality(height: Int) {
        _savedQuality.value = height
        prefs.edit().putInt(KEY_SAVED_QUALITY, height).apply()
    }

    fun setLiveShifts(enabled: Boolean) {
        _liveShifts.value = enabled
        prefs.edit().putBoolean(KEY_LIVE_SHIFTS, enabled).apply()
    }

    private fun readLayout(): HomeLayout {
        val version = prefs.getInt(KEY_CARD_VERSION, 1)
        val layout = HomeLayout.read(prefs.getString(KEY_CARD_ORDER, null), prefs.getString(KEY_CARD_HIDDEN, null), version)
        if (version < HomeLayout.VERSION) {
            prefs.edit()
                .putString(KEY_CARD_ORDER, layout.order.joinToString(",") { it.name })
                .putString(KEY_CARD_HIDDEN, layout.hidden.joinToString(",") { it.name })
                .putInt(KEY_CARD_VERSION, HomeLayout.VERSION)
                .apply()
        }
        return layout
    }

    private fun saveLayout(layout: HomeLayout) {
        _homeLayout.value = layout
        prefs.edit()
            .putString(KEY_CARD_ORDER, layout.order.joinToString(",") { it.name })
            .putString(KEY_CARD_HIDDEN, layout.hidden.joinToString(",") { it.name })
            .apply()
    }

    fun moveCard(card: HomeCard, delta: Int) {
        val layout = _homeLayout.value
        val order = layout.order.toMutableList()
        val from = order.indexOf(card)
        val to = (from + delta).coerceIn(0, order.lastIndex)
        if (from < 0 || from == to) return
        order.add(to, order.removeAt(from))
        saveLayout(layout.copy(order = order))
    }

    /** Sposta [card] al posto di [target] (trascinandola). */
    fun moveCardTo(card: HomeCard, target: HomeCard) {
        val order = _homeLayout.value.order
        moveCard(card, order.indexOf(target) - order.indexOf(card))
    }

    fun setCardVisible(card: HomeCard, visible: Boolean) {
        val layout = _homeLayout.value
        saveLayout(layout.copy(hidden = if (visible) layout.hidden - card else layout.hidden + card))
    }

    fun resetLayout() = saveLayout(HomeLayout.DEFAULT)

    fun setTheme(theme: AppTheme) {
        _theme.value = theme
        prefs.edit().putString(KEY_THEME, theme.name).apply()
    }
}
