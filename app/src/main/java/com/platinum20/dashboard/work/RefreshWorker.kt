package com.platinum20.dashboard.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.platinum20.dashboard.news.NewsRecap
import com.platinum20.dashboard.net.DiskCache
import com.platinum20.dashboard.news.NewsStore
import com.platinum20.dashboard.notes.NotesStore
import com.platinum20.dashboard.weather.WeatherStore
import com.platinum20.dashboard.news.NewsStories
import com.platinum20.dashboard.widget.NewsWidget
import com.platinum20.dashboard.widget.Widgets
import java.util.concurrent.TimeUnit

/** Aggiorna meteo (e notizie, solo col widget News) in background, poi ridisegna i widget. */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        com.platinum20.dashboard.diag.DiagLog.work(applicationContext, "RefreshWorker")
        DiskCache.init(applicationContext)
        runCatching { NotesStore.init(applicationContext) }
        // Il Cestino che si svuota e le note che si rifanno da sole (idee Notion 1 e 3), anche con l'app chiusa.
        runCatching { NotesStore.daily() }
        val weather = runCatching { WeatherStore.fetch(applicationContext, freshLocation = false) }
        // Le notizie con l'app chiusa servono solo al widget News (1.532, Antonio): senza widget si leggono all'apertura.
        val news = runCatching {
            check(Widgets.ids(applicationContext, NewsWidget::class.java).isNotEmpty())
            val result = NewsStore.load(force = true)
            val feed = NewsStore.widgetFeed(applicationContext, result.items)
            NewsWidget.save(applicationContext, NewsStories.forWidget(feed), feed.fresh.size)
        }
        // Ogni ora (e dopo mezzanotte) tutti i widget si ridisegnano: meteo, Adesso, il giorno nuovo.
        Widgets.refresh(applicationContext)
        return if (weather.isFailure && runAttemptCount < 2) Result.retry() else Result.success()
    }

    companion object {
        private const val PERIODIC = "dashboard_refresh"
        private const val ONCE = "dashboard_refresh_now"

        private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RefreshWorker>(1, TimeUnit.HOURS)
                .setConstraints(network)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<RefreshWorker>().setConstraints(network).build()
            WorkManager.getInstance(context).enqueueUniqueWork(ONCE, ExistingWorkPolicy.REPLACE, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(PERIODIC)
        }
    }
}
