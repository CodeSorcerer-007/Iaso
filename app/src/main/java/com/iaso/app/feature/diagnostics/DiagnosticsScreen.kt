package com.iaso.app.feature.diagnostics

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.iaso.app.R
import com.iaso.app.core.datastore.UserPreferences
import com.iaso.app.core.datastore.UserPreferencesRepository
import com.iaso.app.core.designsystem.IasoThemeTokens
import com.iaso.app.core.designsystem.SwissSurfaceCard
import com.iaso.app.core.scheduler.AlarmScheduler
import com.iaso.app.core.util.Formatters
import com.iaso.app.core.util.HapticHelper
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@Composable
fun DiagnosticsScreen(
    alarmScheduler: AlarmScheduler,
    preferencesRepository: UserPreferencesRepository,
    onTestNotification: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs by preferencesRepository.userPreferencesFlow.collectAsState(initial = UserPreferences())
    var refreshTrigger by remember { mutableIntStateOf(0) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshTrigger++
    }

    val status = remember(refreshTrigger) { alarmScheduler.getDiagnosticStatus() }

    val hasNotificationPermission = remember(refreshTrigger) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    val isIgnoringBatteryOpt = remember(refreshTrigger) {
        val pm = context.getSystemService(PowerManager::class.java)
        pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    }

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
                text = stringResource(R.string.diagnostics_title),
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
                DiagnosticStatusCard(
                    title = "Notifications",
                    isHealthy = hasNotificationPermission,
                    statusLabel = if (hasNotificationPermission) "Allowed" else "Blocked in Android Settings",
                    detail = "Alerts include quick Take, Snooze, and Skip actions.",
                    actionLabel = if (!hasNotificationPermission) "Open App Settings" else null,
                    onAction = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    }
                )
            }

            item {
                DiagnosticStatusCard(
                    title = "Exact Alarm Timing",
                    isHealthy = status.canScheduleExactAlarms,
                    statusLabel = if (status.canScheduleExactAlarms) "Exact timing granted" else "Standard timing (exact permission off)",
                    detail = buildString {
                        append("Upcoming alarms queued: ${status.lastScheduledCount}")
                        status.nextAlarmEpochMillis?.let { millis ->
                            val nextDt = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())
                            append("\nNext reminder: ${Formatters.formatHistoryTimestamp(nextDt, prefs.use24HourFormat)}")
                        }
                    },
                    actionLabel = if (!status.canScheduleExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Grant Exact Alarms" else null,
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        }
                    }
                )
            }

            item {
                DiagnosticStatusCard(
                    title = "Battery Background Allowance",
                    isHealthy = isIgnoringBatteryOpt,
                    statusLabel = if (isIgnoringBatteryOpt) "Unrestricted background activity" else "Battery optimization active (may delay alarms on some phones)",
                    detail = "Keeping Iaso unrestricted helps alarms wake the phone cleanly overnight.",
                    actionLabel = if (!isIgnoringBatteryOpt) "Review Battery Settings" else null,
                    onAction = {
                        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        context.startActivity(intent)
                    }
                )
            }

            item {
                SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Live Alert Test", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Send an instant notification and vibration pulse to verify sound and shade delivery.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                if (prefs.hapticsEnabled) HapticHelper.vibrateAlertPulse(context)
                                onTestNotification()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.onboarding_send_test))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticStatusCard(
    title: String,
    isHealthy: Boolean,
    statusLabel: String,
    detail: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    val ext = IasoThemeTokens.extended
    SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isHealthy) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (isHealthy) ext.takenFg else ext.warning
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (isHealthy) ext.takenFg else ext.warning
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(100.dp),
                    border = BorderStroke(1.dp, ext.hairlineBorder)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
