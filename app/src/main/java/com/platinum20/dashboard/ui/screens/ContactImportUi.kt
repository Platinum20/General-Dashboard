package com.platinum20.dashboard.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.platinum20.dashboard.notes.ContactCandidate
import com.platinum20.dashboard.notes.ContactDates
import com.platinum20.dashboard.notes.TaskItem
import com.platinum20.dashboard.notes.NotesStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.format.TextStyle
import java.util.Locale

/** "12 marzo · classe 1990" oppure "12 marzo · già in Date". */
internal fun contactDateLine(c: ContactCandidate, locale: Locale = Locale.ITALIAN): String {
    val md = c.date.monthDay
    val day = "${md.dayOfMonth} ${md.month.getDisplayName(TextStyle.FULL, locale)}"
    return listOfNotNull(
        day,
        if (c.already) "già in Date" else c.date.year?.let { if (c.date.anniversary) "dal $it" else "classe $it" },
    ).joinToString(" · ")
}

/** Da quante date "ogni anno" in su l'invito a importare dalla rubrica sparisce. */
internal const val CONTACT_IMPORT_UNTIL = 3

/** L'invito a importare i compleanni: solo finché le date ogni anno sono poche. */
internal fun showContactImport(dates: List<TaskItem>): Boolean =
    dates.count { it.repeat == com.platinum20.dashboard.notes.Repeat.YEARLY } < CONTACT_IMPORT_UNTIL
