package com.platinum20.dashboard.calendar

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Il calendario è cambiato: un evento messo col "+", cambiato nella sua pagina, o arrivato dalla sincronizzazione.
 * Agenda, Home e widget lo ascoltano e si rileggono subito, senza aspettare di uscire e rientrare (Antonio).
 */
object CalendarChanges {
    private val _version = MutableStateFlow(0)

    /** Cresce a ogni cambio: chi mostra eventi rilegge quando cambia (il primo valore è solo l'inizio). */
    val version: StateFlow<Int> = _version.asStateFlow()

    /** Raffica di avvisi del calendario (la sincronizzazione ne manda tanti) = una rilettura sola. */
    const val PAUSE_MS = 400L

    private val main by lazy { Handler(Looper.getMainLooper()) }
    private var app: Context? = null
    private var watching = false
    private val fire = Runnable { changed() }

    /** Un cambio fatto dall'app: lo dice subito, senza aspettare l'avviso del calendario. */
    fun bump() {
        _version.update { it + 1 }
    }

    private fun changed() {
        bump()
        app?.let { ctx ->
            runCatching { com.platinum20.dashboard.widget.Widgets.refresh(ctx, com.platinum20.dashboard.widget.DashboardWidget::class.java) }
            runCatching { com.platinum20.dashboard.widget.Widgets.refresh(ctx, com.platinum20.dashboard.widget.TasksWidget::class.java) }
        }
    }

    /** Ascolta il calendario del telefono (una volta sola per tutta l'app). */
    fun watch(context: Context) {
        if (watching) return
        val ctx = context.applicationContext
        val observer = object : ContentObserver(main) {
            override fun onChange(selfChange: Boolean) {
                main.removeCallbacks(fire)
                main.postDelayed(fire, PAUSE_MS)
            }
        }
        val ok = runCatching {
            ctx.contentResolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
        }.isSuccess
        if (ok) {
            app = ctx
            watching = true
        }
    }
}
