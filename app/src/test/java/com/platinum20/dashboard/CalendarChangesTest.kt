package com.platinum20.dashboard

import android.content.Context
import android.os.Looper
import android.provider.CalendarContract
import androidx.test.core.app.ApplicationProvider
import com.platinum20.dashboard.calendar.CalendarChanges
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Un evento nuovo si vede subito: l'Agenda ascolta il calendario invece di aspettare di rientrare. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarChangesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test fun unCambioDellAppSiDiceSubito() {
        val before = CalendarChanges.version.value
        CalendarChanges.bump()
        assertEquals(before + 1, CalendarChanges.version.value)
    }

    @Test fun unaRafficaDalCalendarioEUnaRileturaSola() {
        CalendarChanges.watch(context)
        val before = CalendarChanges.version.value
        repeat(5) { context.contentResolver.notifyChange(CalendarContract.Events.CONTENT_URI, null) }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(CalendarChanges.PAUSE_MS * 3))
        assertEquals(before + 1, CalendarChanges.version.value)
    }
}
