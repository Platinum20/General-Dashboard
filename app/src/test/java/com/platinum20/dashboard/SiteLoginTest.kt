package com.platinum20.dashboard

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.platinum20.dashboard.net.SiteLogin
import com.platinum20.dashboard.net.SiteLogin.Outcome
import com.platinum20.dashboard.shifts.CreatorsLink
import com.platinum20.dashboard.sim.WindTreLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** L'accesso unico ai siti (WindTre, Creators Pro): le stesse regole per tutti. */
@RunWith(AndroidJUnit4::class)
class SiteLoginTest {
    private fun outcome(got: Boolean = false, blocked: Boolean = false, loginSeen: Boolean = false, url: String? = null, refused: Boolean = false) =
        SiteLogin.outcome(got, blocked, loginSeen, url, refused)

    /** Un 401 seguito dai dati (token rinnovato dalla pagina) non è un accesso scaduto. */
    @Test
    fun refusalWithDataIsNotExpired() {
        assertEquals(Outcome.READ, outcome(got = true, refused = true))
        assertEquals(Outcome.READ, outcome(got = true, loginSeen = true, url = "https://app.creatorspro.com/login"))
    }

    @Test
    fun noDataAndSiteSaysNoIsExpired() {
        assertEquals(Outcome.GONE, outcome(loginSeen = true, url = "https://ac.windtre.it/"))
        assertEquals(Outcome.GONE, outcome(refused = true))
        assertEquals(Outcome.GONE, outcome(url = "https://login.windtre.it/x"))
        assertEquals(Outcome.GONE, outcome(url = "https://app.creatorspro.com/auth/sign-in"))
    }

    /** Rete lenta o pagina che non risponde: non si dice "scaduto", si riprova al giro dopo. */
    @Test
    fun silenceIsNotExpired() {
        assertEquals(Outcome.NOTHING, outcome(url = "https://ac.windtre.it/"))
        assertEquals(Outcome.NOTHING, outcome())
    }

    /** Il controllo anti-robot vince su tutto il resto: ci si ferma, non si dice solo "scaduto". */
    @Test
    fun botCheckStops() {
        assertEquals(Outcome.BLOCKED, outcome(blocked = true, loginSeen = true))
        assertTrue(SiteLogin.isBotCheck("https://validate.perfdrive.com/?ssa=1"))
        assertFalse(SiteLogin.isBotCheck("https://ac.windtre.it/"))
        assertFalse(SiteLogin.isBotCheck(null))
    }

    @Test
    fun hiddenReadsAreSpaced() {
        val min = 60 * 1000L
        val gap = WindTreLink.autoGapMs
        assertTrue(SiteLogin.autoAllowed(0L, 0L, 100 * min, gap))
        // La Home riaperta un minuto dopo non riparte.
        assertFalse(SiteLogin.autoAllowed(100 * min, 0L, 101 * min, gap))
        assertTrue(SiteLogin.autoAllowed(100 * min, 0L, 120 * min, gap))
        // Durante il blocco anti-robot niente, anche se è passato tanto.
        assertFalse(SiteLogin.autoAllowed(0L, 500 * min, 400 * min, gap))
        // Creators: il turno in corso rilegge ogni 5 minuti, e passa.
        assertTrue(SiteLogin.autoAllowed(100 * min, 0L, 105 * min, CreatorsLink.autoGapMs))
        assertFalse(SiteLogin.autoAllowed(100 * min, 0L, 101 * min, CreatorsLink.autoGapMs))
    }

    @Test
    fun keepsMissingCookiesOnly() {
        assertEquals(listOf("refresh=b"), CreatorsLink.session.missing("sid=a; refresh=b", "sid=z"))
    }

    /** WindTre: l'accesso da solo resta al massimo ogni 12 ore (ogni accesso = una mail col codice). */
    @Test
    fun windTreStillLogsInAtMostEveryTwelveHours() {
        val h12 = 12 * 60 * 60 * 1000L
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("sim_login", android.content.Context.MODE_PRIVATE).edit().clear().apply()
        WindTreLink.auto.begin(ctx)
        assertTrue(WindTreLink.auto.mayFill(now = 5 * h12))
        WindTreLink.auto.begin(ctx)
        assertFalse(WindTreLink.auto.mayFill(now = 5 * h12 + h12 - 1))
        WindTreLink.auto.begin(ctx)
        assertTrue(WindTreLink.auto.mayFill(now = 6 * h12))
    }

    /** Senza Gmail (o con la password per app rifiutata) WindTre non rientra da solo: il codice per mail non si legge. */
    @Test
    fun noGmailNoAutoLogin() {
        assertTrue(SiteLogin.gmailReady(linked = true, rejected = false))
        assertFalse(SiteLogin.gmailReady(linked = false, rejected = false))
        assertFalse(SiteLogin.gmailReady(linked = true, rejected = true))
    }
}
