package com.platinum20.dashboard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.platinum20.dashboard.Routes
import com.platinum20.dashboard.today.Invite
import com.platinum20.dashboard.today.Invites

/**
 * In cima a Oggi, sotto il titolo, solo quando c'è qualcosa da sistemare: la riga di stato «● WindTre è uscito · Rientra».
 * Il tocco apre il fumetto con le scelte; sistemato tutto, sparisce.
 */
@Composable
fun InvitesRow(
    invites: List<Invite>,
    onAllowCalendar: () -> Unit,
    onOpenAutoFill: () -> Unit,
    onDismissAutoFill: () -> Unit,
) {
    val (what, verb) = Invites.status(invites) ?: return
    val context = LocalContext.current
    val inApp = LocalInAppNav.current
    val haptic = rememberHaptic()
    // La stessa riga di stato delle pagine (revisione congrua 62): pallino arancio, cosa, verbo blu a destra.
    val open: () -> Unit = {
        haptic(Haptic.TICK)
        val choices = invites.map { invite ->
            when (invite) {
                Invite.SHIFTS -> act(BubbleGroup.CAMBIA, Icons.Outlined.Work, "Rientra nei turni", "l'accesso a Creators Pro è scaduto") {
                    inApp?.openRoute?.invoke(Routes.SHIFTS)
                }
                Invite.SIM -> act(BubbleGroup.CAMBIA, Icons.Outlined.SimCard, "Rientra in WindTre", "non sono riuscito a rientrare da solo") {
                    inApp?.openRoute?.invoke(Routes.SIM)
                }
                Invite.AGENDA -> act(BubbleGroup.CAMBIA, Icons.Outlined.CalendarMonth, "Consenti l'agenda", "gli impegni del telefono qui", onClick = onAllowCalendar)
                Invite.AUTOFILL -> act(BubbleGroup.CAMBIA, Icons.Outlined.AutoAwesome, "Attiva Compila da solo", "scadenze e prenotazioni dalle notifiche", onClick = onOpenAutoFill)
            }
        }
        // "Non ora" toglie solo gli inviti: un accesso scaduto resta finché non rientri.
        val later = if (Invite.AGENDA in invites || Invite.AUTOFILL in invites) {
            listOf(act(BubbleGroup.METTI, Icons.Outlined.Snooze, "Non ora", "le ritrovi nelle Impostazioni") {
                if (Invite.AGENDA in invites) hideAgenda(context)
                if (Invite.AUTOFILL in invites) onDismissAutoFill()
            })
        } else emptyList()
        ActionBubble.show(BubbleHead("Da sistemare", if (invites.size == 1) "1 cosa" else "${invites.size} cose"), *(choices + later).toTypedArray())
    }
    StatusRow(what, warn = true, action = verb, onAction = open, start = 4.dp, onClick = open)
}
