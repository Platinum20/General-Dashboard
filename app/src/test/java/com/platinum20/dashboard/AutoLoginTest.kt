package com.platinum20.dashboard

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import com.platinum20.dashboard.net.AutoLogin
import com.platinum20.dashboard.sim.WindTreCode
import com.platinum20.dashboard.sim.WindTreLink
import com.platinum20.dashboard.today.Invite
import com.platinum20.dashboard.today.Invites
import com.platinum20.dashboard.ui.screens.AccountState
import com.platinum20.dashboard.ui.screens.AccountTiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AutoLoginTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    /** Utente e password entrano come stringhe JS quotate: non possono chiudere lo script. */
    @Test
    fun fillScriptQuotesTheValues() {
        val js = AutoLogin.fillScript("CanvasSim", "me@x.it", "a\"b</script>');x()")
        assertFalse(js.contains("</script>"))
        assertFalse(js.contains("a\"b"))
        assertTrue(js.contains("\"me@x.it\""))
        assertTrue(js.contains("CanvasSim.mayFill()"))
    }

    @Test
    fun captureAndCodeGoToTheGivenBridge() {
        assertTrue(AutoLogin.captureScript("CanvasShift").contains("CanvasShift.typed("))
        val code = AutoLogin.codeScript("CanvasSim")
        assertTrue(code.contains("CanvasSim.codeSeen()"))
        assertTrue(code.contains("CanvasSim.code()"))
    }

    /** Si salva solo dopo una lettura riuscita, e una password sbagliata non resta. */
    @Test
    fun savedOnlyAfterConfirm() {
        val auto = AutoLogin("test_login")
        auto.clear(context)
        auto.typed("antonio@x.it", "")
        auto.typed("", "segreta")
        assertNull(auto.saved(context))
        auto.confirm(context)
        assertEquals("antonio@x.it" to "segreta", auto.saved(context))
        // Password nuova, utente uguale (la pagina della password non ha il campo utente).
        auto.typed("", "nuova")
        auto.confirm(context)
        assertEquals("antonio@x.it" to "nuova", auto.saved(context))
        auto.clear(context)
        assertNull(auto.saved(context))
    }

    /** WindTre non ha password: e-mail, poi il codice per mail. Basta l'e-mail. */
    @Test
    fun emailOnlyLoginIsSaved() {
        val auto = AutoLogin("test_login4")
        auto.clear(context)
        auto.typed("antonio@x.it", "")
        auto.confirm(context)
        assertEquals("antonio@x.it" to "", auto.saved(context))
        assertTrue(AutoLogin.fillScript("CanvasSim", "antonio@x.it", "").contains("codeFields()"))
        auto.clear(context)
    }

    /** Al massimo tre invii per rilettura: con la password cambiata non si insiste. */
    @Test
    fun stopsAfterThreeTries() {
        val auto = AutoLogin("test_login2")
        auto.begin()
        assertTrue(auto.mayFill()); assertTrue(auto.mayFill()); assertTrue(auto.mayFill())
        assertFalse(auto.mayFill())
        auto.begin()
        assertTrue(auto.mayFill())
    }

    @Test
    fun codeSeenOnlyOncePerRead() {
        val auto = AutoLogin("test_login3")
        auto.begin()
        assertTrue(auto.codeSeen())
        assertFalse(auto.codeSeen())
        auto.begin()
        assertEquals(0L, auto.codeAskedAt)
        // Un campo "codice" qualsiasi senza aver inviato il modulo non fa cercare nella posta (batteria).
        assertFalse(auto.codeSeen(allowed = false))
        assertFalse(auto.submitted)
        auto.mayFill()
        assertTrue(auto.submitted)
    }

    /** Scaduto l'accesso, si riprova da soli ogni 6 ore e solo con l'e-mail salvata (ogni tentativo = una mail). */
    @Test
    fun expiredRetriesEverySixHoursWithSavedLogin() {
        assertTrue(AutoLogin.retryDue(0L, AutoLogin.RETRY_EXPIRED_MS))
        assertFalse(AutoLogin.retryDue(1_000L, 1_000L + AutoLogin.RETRY_EXPIRED_MS - 1))
        val auto = AutoLogin("test_login5")
        auto.clear(context)
        val now = 10L * AutoLogin.RETRY_EXPIRED_MS
        assertFalse(auto.mayRetryExpired(context, now))
        auto.typed("antonio@x.it", "")
        auto.confirm(context)
        assertTrue(auto.mayRetryExpired(context, now))
        assertFalse(auto.mayRetryExpired(context, now + 60_000))
        assertTrue(auto.mayRetryExpired(context, now + AutoLogin.RETRY_EXPIRED_MS))
        auto.clear(context)
    }

    /** Dopo un invio si aspetta prima di rimandare, e la forma della pagina va nel registro. */
    @Test
    fun fillScriptWaitsAndTellsThePage() {
        val js = AutoLogin.fillScript("CanvasSim", "antonio@x.it", "")
        assertTrue(js.contains("< ${AutoLogin.SEND_GAP_MS}"))
        assertTrue(js.contains("CanvasSim.page("))
        assertFalse(js.contains("\$bridge"))
    }

    /** La mail vera di WindTre (Antonio, 2026-11-24). */
    @Test
    fun windTreCodeFromTheMail() {
        assertEquals("981707", WindTreCode.fromText("981707 è il tuo codice di verifica."))
        assertEquals("505988", WindTreCode.fromText("Nuovo accesso all'App WINDTRE. Il tuo codice di verifica è 505988. Vale 5 minuti"))
        assertNull(WindTreCode.fromText("La tua offerta si rinnova il 12/12"))
    }

    @Test
    fun sessionGoneOnlyWhenTheSiteSaysSo() {
        assertTrue(WindTreLink.sessionGone(true, "https://ac.windtre.it/"))
        assertTrue(WindTreLink.sessionGone(false, "https://login.windtre.it/x"))
        assertFalse(WindTreLink.sessionGone(false, "https://ac.windtre.it/"))
        assertFalse(WindTreLink.sessionGone(false, null))
    }

    @Test
    fun hiddenReadsAreSpacedAndStopAtTheBotCheck() {
        val min = 60 * 1000L
        assertTrue(WindTreLink.autoAllowed(0L, 0L, 100 * min))
        // La Home riaperta un minuto dopo non riparte.
        assertFalse(WindTreLink.autoAllowed(100 * min, 0L, 101 * min))
        assertTrue(WindTreLink.autoAllowed(100 * min, 0L, 120 * min))
        // Durante il blocco anti-robot niente, anche se è passato tanto.
        assertFalse(WindTreLink.autoAllowed(0L, 500 * min, 400 * min))
        assertTrue(WindTreLink.isBotCheck("https://validate.perfdrive.com/?ssa=1"))
        assertFalse(WindTreLink.isBotCheck("https://ac.windtre.it/"))
        assertFalse(WindTreLink.isBotCheck(null))
    }

    @Test
    fun simExpiredAsksToComeBackIn() {
        val t = AccountTiles.build(false, false, false, false, sim = true, simStale = false, shifts = false, shiftsExpired = false, simExpired = true)
        val sim = t.first { it.name == "WindTre" }
        assertEquals(AccountState.ATTENTION, sim.state)
        assertEquals("Rientra", sim.line)
        assertEquals(listOf(Invite.SIM), Invites.pending(false, true, true, true, simExpired = true))
    }

    /** WindTre: l'accesso da solo (= una mail col codice) al massimo ogni 12 ore; i tentativi della stessa rilettura valgono. */
    @Test
    fun autoLoginAtMostEveryTwelveHours() {
        val h12 = 12 * 60 * 60 * 1000L
        val auto = AutoLogin("test_every", loginEveryMs = h12)
        auto.clear(context)
        context.getSharedPreferences("test_every", Context.MODE_PRIVATE).edit().clear().apply()
        auto.begin(context)
        assertTrue(auto.mayFill(now = 1_000_000L))
        assertTrue(auto.mayFill(now = 1_012_000L))
        auto.begin(context)
        assertFalse(auto.mayFill(now = 1_000_000L + h12 - 1))
        assertTrue(auto.heldBack)
        auto.begin(context)
        assertTrue(auto.mayFill(now = 1_000_000L + h12))
        // Senza limite (Creators Pro, con la password: niente mail) si invia sempre.
        val free = AutoLogin("test_free")
        free.begin(context)
        assertTrue(free.mayFill())
        assertTrue(AutoLogin.loginDue(5L, 6L, 0L))
        assertFalse(AutoLogin.loginDue(5L, 6L, 10L))
        assertTrue(AutoLogin.loginDue(0L, 6L, 10L))
    }
}
