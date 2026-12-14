package com.iaso.app.feature.help

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.iaso.app.R
import com.iaso.app.core.designsystem.IasoBrandLockup
import com.iaso.app.core.designsystem.SwissSurfaceCard

@Composable
fun HelpScreen(
    onNavigateBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(
                text = stringResource(R.string.help_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HelpCard(
                    title = "How Iaso protects your privacy",
                    body = "Iaso works 100% offline with zero internet permissions, zero analytics, and zero cloud accounts. Android system cloud backups are explicitly disabled (allowBackup=false) so your local database stays strictly on your phone.\n\nIf you want extra protection at the app door, turn on App PIN Lock in Settings (stored as a salted PBKDF2 hash). Note: your local SQLite database relies on your phone's full-disk encryption rather than separate SQLCipher file encryption."
                )
            }
            item {
                HelpCard(
                    title = "Lock-screen privacy",
                    body = "With 'Hide Details on Lock Screen' enabled, reminders show a generic 'Medicine Reminder' label on your locked screen and reveal your medicine name and dose only after you unlock your device."
                )
            }
            item {
                HelpCard(
                    title = "Making reminders dependable",
                    body = "Open Reminder Health in Settings to grant Exact Alarms and disable battery optimization for Iaso. Alarms automatically reschedule when you add, edit, pause, or delete medicines, and after your phone restarts."
                )
            }
            item {
                HelpCard(
                    title = "Clinical care disclaimer",
                    body = "Iaso helps you organize and record daily medicines, not diagnose or prescribe. Always confirm dose changes with your doctor or pharmacist. In an emergency, contact your local emergency number (such as 112 or 911)."
                )
            }
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IasoBrandLockup(markSize = 28.dp, tileStyle = true)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun HelpCard(
    title: String,
    body: String
) {
    SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
