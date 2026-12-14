package com.iaso.app.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.iaso.app.R
import com.iaso.app.core.designsystem.AccessibleSwitchRow
import com.iaso.app.core.designsystem.IasoBrandLockup
import com.iaso.app.core.designsystem.IasoThemeTokens
import com.iaso.app.core.designsystem.SwissPinPad
import com.iaso.app.core.designsystem.SwissSectionHeader
import com.iaso.app.core.designsystem.SwissSurfaceCard
import com.iaso.app.core.util.Formatters
import com.iaso.app.core.util.HapticHelper
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateToDiagnostics: () -> Unit,
    onNavigateToRefills: () -> Unit,
    onNavigateToHelp: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var snoozeDropdownExpanded by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showQuietStartPicker by remember { mutableStateOf(false) }
    var showQuietEndPicker by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf<String?>(null) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val biometricSupported = remember { isDeviceBiometricAvailable(context) }

    val createBackupFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val content = showBackupDialog ?: return@rememberLauncherForActivityResult
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(content.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                scope.launch { snackbarHostState.showSnackbar("Backup file saved") }
            }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("Failed to save file: ${it.message}") }
            }
        }
    }

    val openBackupFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text != null) {
                viewModel.restoreBackup(text) { success, msg ->
                    if (success && prefs.hapticsEnabled) HapticHelper.vibrateDoseTaken(context)
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                    if (success) showRestoreDialog = false
                }
            } else {
                scope.launch { snackbarHostState.showSnackbar("Could not read selected file") }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
            }

            item {
                SwissSectionHeader(title = "Reminders & Display")
                SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("Default Snooze", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "How long a snoozed dose waits",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            ExposedDropdownMenuBox(
                                expanded = snoozeDropdownExpanded,
                                onExpandedChange = { snoozeDropdownExpanded = !snoozeDropdownExpanded },
                                modifier = Modifier.width(120.dp)
                            ) {
                                OutlinedTextField(
                                    value = "${prefs.defaultSnoozeMinutes} min",
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = snoozeDropdownExpanded) },
                                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = snoozeDropdownExpanded,
                                    onDismissRequest = { snoozeDropdownExpanded = false }
                                ) {
                                    listOf(5, 10, 15, 30, 60).forEach { mins ->
                                        DropdownMenuItem(
                                            text = { Text("$mins min") },
                                            onClick = {
                                                viewModel.setSnoozeMinutes(mins)
                                                snoozeDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = IasoThemeTokens.extended.hairlineBorder)

                        AccessibleSwitchRow(
                            title = "24-Hour Time",
                            subtitle = "Show 14:30 instead of 2:30 PM",
                            checked = prefs.use24HourFormat,
                            onCheckedChange = viewModel::toggle24HourFormat
                        )

                        HorizontalDivider(color = IasoThemeTokens.extended.hairlineBorder)

                        AccessibleSwitchRow(
                            title = "Vibration & Haptic Feedback",
                            subtitle = "Gentle tactile pulse when logging doses",
                            checked = prefs.hapticsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) HapticHelper.vibrateSoftTick(context)
                                viewModel.toggleHaptics(enabled)
                            }
                        )

                        HorizontalDivider(color = IasoThemeTokens.extended.hairlineBorder)

                        AccessibleSwitchRow(
                            title = "Quiet Hours",
                            subtitle = "Deliver reminders silently during rest hours without losing alerts",
                            checked = prefs.quietHoursEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setQuietHours(enabled, prefs.quietHoursStart, prefs.quietHoursEnd)
                            }
                        )

                        if (prefs.quietHoursEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showQuietStartPicker = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(100.dp),
                                    border = BorderStroke(1.dp, IasoThemeTokens.extended.hairlineBorder)
                                ) {
                                    Text("From ${Formatters.formatTime(prefs.quietHoursStart, prefs.use24HourFormat)}")
                                }
                                OutlinedButton(
                                    onClick = { showQuietEndPicker = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(100.dp),
                                    border = BorderStroke(1.dp, IasoThemeTokens.extended.hairlineBorder)
                                ) {
                                    Text("Until ${Formatters.formatTime(prefs.quietHoursEnd, prefs.use24HourFormat)}")
                                }
                            }
                        }
                    }
                }
            }

            item {
                SwissSectionHeader(title = "Privacy & Security")
                SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        AccessibleSwitchRow(
                            title = "Hide Details on Lock Screen",
                            subtitle = "Only show 'Medicine Reminder' until unlocked",
                            checked = prefs.lockScreenPrivacyEnabled,
                            onCheckedChange = viewModel::toggleLockScreenPrivacy
                        )

                        HorizontalDivider(color = IasoThemeTokens.extended.hairlineBorder)

                        AccessibleSwitchRow(
                            title = "App PIN Lock",
                            subtitle = if (prefs.appLockEnabled) {
                                "4-digit PIN required on app launch & resume"
                            } else {
                                "Require a 4-digit PIN to open Iaso"
                            },
                            checked = prefs.appLockEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    showPinSetupDialog = true
                                } else {
                                    viewModel.disableAppLock()
                                }
                            }
                        )

                        if (prefs.appLockEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { showPinSetupDialog = true }) {
                                    Text("Change PIN")
                                }
                            }

                            if (biometricSupported) {
                                HorizontalDivider(color = IasoThemeTokens.extended.hairlineBorder)
                                AccessibleSwitchRow(
                                    title = "Biometric Unlock",
                                    subtitle = "Use fingerprint or face unlock when available",
                                    checked = prefs.biometricLockEnabled,
                                    onCheckedChange = viewModel::setBiometricLock
                                )
                            }
                        }
                    }
                }
            }

            item {
                SwissSectionHeader(title = "Care Tools & Backup")
                SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Default.Inventory2,
                            title = "Refills & Stock",
                            subtitle = "View low supplies and update bottle counts",
                            onClick = onNavigateToRefills
                        )
                        HorizontalDivider(color = IasoThemeTokens.extended.hairlineBorder)
                        SettingsActionRow(
                            icon = Icons.Default.CheckCircle,
                            title = "Reminder Health",
                            subtitle = "Check exact alarms, permissions, and test alerts",
                            onClick = onNavigateToDiagnostics
                        )
                        HorizontalDivider(color = IasoThemeTokens.extended.hairlineBorder)
                        SettingsActionRow(
                            icon = Icons.Default.Download,
                            title = "Export Backup",
                            subtitle = "Save or copy your offline medicine data as JSON",
                            onClick = {
                                viewModel.exportBackup { json -> showBackupDialog = json }
                            }
                        )
                        HorizontalDivider(color = IasoThemeTokens.extended.hairlineBorder)
                        SettingsActionRow(
                            icon = Icons.Default.Upload,
                            title = "Restore Backup",
                            subtitle = "Import a saved JSON backup file or paste JSON",
                            onClick = { showRestoreDialog = true }
                        )
                        HorizontalDivider(color = IasoThemeTokens.extended.hairlineBorder)
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Filled.HelpOutline,
                            title = stringResource(R.string.help_title),
                            subtitle = "Data storage guarantees & clinical notes",
                            onClick = onNavigateToHelp
                        )
                    }
                }
            }

            item {
                SwissSectionHeader(title = "Reset", color = MaterialTheme.colorScheme.error)
                SwissSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                ) {
                    SettingsActionRow(
                        icon = Icons.Default.DeleteForever,
                        title = "Erase All Local Data",
                        subtitle = "Delete all medicines, logs, and cancel active alarms",
                        titleColor = MaterialTheme.colorScheme.error,
                        onClick = { showClearDialog = true }
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IasoBrandLockup(markSize = 28.dp, tileStyle = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            hapticsEnabled = prefs.hapticsEnabled,
            onDismiss = { showPinSetupDialog = false },
            onPinConfirmed = { pin ->
                viewModel.enableAppLockWithPin(pin, prefs.biometricLockEnabled)
                showPinSetupDialog = false
                scope.launch { snackbarHostState.showSnackbar("App PIN lock enabled") }
            }
        )
    }

    if (showQuietStartPicker) {
        val state = rememberTimePickerState(
            initialHour = prefs.quietHoursStart.hour,
            initialMinute = prefs.quietHoursStart.minute,
            is24Hour = prefs.use24HourFormat
        )
        AlertDialog(
            onDismissRequest = { showQuietStartPicker = false },
            title = { Text("Quiet Hours Start") },
            text = { Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state) } },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setQuietHours(true, LocalTime.of(state.hour, state.minute), prefs.quietHoursEnd)
                        showQuietStartPicker = false
                    }
                ) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showQuietStartPicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (showQuietEndPicker) {
        val state = rememberTimePickerState(
            initialHour = prefs.quietHoursEnd.hour,
            initialMinute = prefs.quietHoursEnd.minute,
            is24Hour = prefs.use24HourFormat
        )
        AlertDialog(
            onDismissRequest = { showQuietEndPicker = false },
            title = { Text("Quiet Hours End") },
            text = { Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state) } },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setQuietHours(true, prefs.quietHoursStart, LocalTime.of(state.hour, state.minute))
                        showQuietEndPicker = false
                    }
                ) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showQuietEndPicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    showBackupDialog?.let { jsonText ->
        AlertDialog(
            onDismissRequest = { showBackupDialog = null },
            title = { Text("Export Offline Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Store this file safely. It contains unencrypted names and dose history.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = jsonText,
                        onValueChange = {},
                        readOnly = true,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Iaso Backup", jsonText))
                            showBackupDialog = null
                            scope.launch { snackbarHostState.showSnackbar("Copied JSON to clipboard") }
                        }
                    ) {
                        Text("Copy")
                    }
                    Button(
                        onClick = {
                            createBackupFileLauncher.launch("iaso_backup_${LocalDate.now()}.json")
                        }
                    ) {
                        Text("Save File")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = null }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (showRestoreDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Restore Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { openBackupFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text("Choose .json Backup File")
                    }
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        label = { Text("Or paste JSON backup here") },
                        maxLines = 7,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreBackup(jsonInput) { success, msg ->
                            if (success && prefs.hapticsEnabled) HapticHelper.vibrateDoseTaken(context)
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                            if (success) showRestoreDialog = false
                        }
                    },
                    enabled = jsonInput.isNotBlank()
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Erase All Local Data?") },
            text = {
                Text("This permanently deletes every medicine, schedule, history record, PIN lock, and cancels all pending alarms on this phone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        viewModel.clearAllData {
                            scope.launch { snackbarHostState.showSnackbar("All local data and alarms erased") }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Erase Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PinSetupDialog(
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onPinConfirmed: (String) -> Unit
) {
    val context = LocalContext.current
    var firstPin by remember { mutableStateOf<String?>(null) }
    var currentInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (firstPin == null) "Choose 4-Digit PIN" else "Confirm 4-Digit PIN")
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (firstPin == null) "Enter a new PIN to lock Iaso." else "Re-enter the same 4 digits to confirm.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                SwissPinPad(
                    enteredDigits = currentInput,
                    onDigitPress = { digit ->
                        if (currentInput.length < 4) {
                            if (hapticsEnabled) HapticHelper.vibrateSoftTick(context)
                            errorText = null
                            val next = currentInput + digit
                            currentInput = next
                            if (next.length == 4) {
                                if (firstPin == null) {
                                    firstPin = next
                                    currentInput = ""
                                } else if (firstPin == next) {
                                    if (hapticsEnabled) HapticHelper.vibrateDoseTaken(context)
                                    onPinConfirmed(next)
                                } else {
                                    if (hapticsEnabled) HapticHelper.vibrateAlertPulse(context)
                                    errorText = "PINs did not match. Start again."
                                    firstPin = null
                                    currentInput = ""
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (currentInput.isNotEmpty()) {
                            if (hapticsEnabled) HapticHelper.vibrateSoftTick(context)
                            currentInput = currentInput.dropLast(1)
                        }
                    },
                    errorText = errorText
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    titleColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (titleColor == MaterialTheme.colorScheme.error) titleColor else MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun isDeviceBiometricAvailable(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val manager = context.getSystemService(BiometricManager::class.java)
        @Suppress("DEPRECATION")
        manager?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
    } else {
        false
    }
}
