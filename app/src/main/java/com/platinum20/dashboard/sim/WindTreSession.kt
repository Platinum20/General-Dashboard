package com.platinum20.dashboard.sim

import com.platinum20.dashboard.net.WebSession

/**
 * L'accesso all'area clienti WindTre che resta acceso: cookie e sessionStorage
 * salvati cifrati dopo ogni lettura riuscita e rimessi in ogni WebView nuova (vedi [WebSession]).
 */
object WindTreSession : WebSession(
    "sim",
    listOf("https://ac.windtre.it", "https://www.windtre.it", "https://apigw.windtre.it", "https://login.windtre.it"),
)

/**
 * L'e-mail WindTre, cifrata: la rilettura nascosta rientra da sola quando la sessione scade ([AutoLogin]),
 * al massimo ogni 12 ore, perché ogni accesso fa arrivare una mail col codice. Fra un accesso e l'altro
 * si riusa la sessione salvata ([WindTreSession]); se è già finita resta il dato vecchio con "Rientra".
 */
object WindTreAuto : com.platinum20.dashboard.net.AutoLogin("sim_login", loginEveryMs = 12 * 60 * 60 * 1000L)
