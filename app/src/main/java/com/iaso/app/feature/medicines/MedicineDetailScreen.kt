package com.iaso.app.feature.medicines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.iaso.app.R
import com.iaso.app.core.datastore.UserPreferences
import com.iaso.app.core.datastore.UserPreferencesRepository
import com.iaso.app.core.designsystem.IasoThemeTokens
import com.iaso.app.core.designsystem.StatusBadge
import com.iaso.app.core.designsystem.SwissSectionHeader
import com.iaso.app.core.designsystem.SwissSurfaceCard
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.model.Medicine
import com.iaso.app.core.model.MedicineStatus
import com.iaso.app.core.repository.IasoRepository
import com.iaso.app.core.util.Formatters
import com.iaso.app.core.util.HapticHelper
import kotlinx.coroutines.launch

@Composable
fun MedicineDetailScreen(
    medicineId: String,
    repository: IasoRepository,
    preferencesRepository: UserPreferencesRepository,
    onEditClick: () -> Unit,
    onOpenRefills: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val prefs by preferencesRepository.userPreferencesFlow.collectAsState(initial = UserPreferences())
    val snackbarHostState = remember { SnackbarHostState() }

    var medicine by remember { mutableStateOf<Medicine?>(null) }
    val rules by repository.getRulesForMedicineFlow(medicineId).collectAsState(initial = emptyList())
    val inventory by repository.getInventoryFlow(medicineId).collectAsState(initial = null)
    val history by repository.getHistoryForMedicineFlow(medicineId).collectAsState(initial = emptyList())

    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(medicineId) {
        medicine = repository.getMedicineById(medicineId)
    }

    val med = medicine
    val ext = IasoThemeTokens.extended

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                    Text(
                        text = med?.name ?: "Medicine",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() }
                    )
                }

                if (med != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onEditClick) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit))
                        }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More actions")
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (med.status == MedicineStatus.ACTIVE) "Pause Schedule" else "Resume Schedule") },
                                    onClick = {
                                        showMenu = false
                                        scope.launch {
                                            if (med.status == MedicineStatus.ACTIVE) {
                                                repository.pauseMedicine(med.id)
                                            } else {
                                                repository.resumeMedicine(med.id)
                                            }
                                            medicine = repository.getMedicineById(med.id)
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Medicine", color = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        showMenu = false
                                        showDeleteDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (med == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Loading...", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = Formatters.formatDoseDescription(
                                            med.defaultDoseAmount,
                                            med.doseUnit,
                                            med.strength
                                        ),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    val (bg, fg, lbl) = when (med.status) {
                                        MedicineStatus.ACTIVE -> Triple(ext.takenBg, ext.takenFg, "Active")
                                        MedicineStatus.PAUSED -> Triple(ext.snoozedBg, ext.snoozedFg, "Paused")
                                        MedicineStatus.COMPLETED -> Triple(ext.takenBg, ext.takenFg, "Completed")
                                        MedicineStatus.ARCHIVED -> Triple(ext.skippedBg, ext.skippedFg, "Archived")
                                    }
                                    StatusBadge(text = lbl, backgroundColor = bg, contentColor = fg)
                                }

                                if (!med.instructions.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = med.instructions,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        scope.launch {
                                            if (prefs.hapticsEnabled) HapticHelper.vibrateDoseTaken(context)
                                            repository.logAsNeededDose(
                                                medicineId = med.id,
                                                amount = med.defaultDoseAmount,
                                                unit = med.doseUnit,
                                                note = "Logged manually"
                                            )
                                            snackbarHostState.showSnackbar("Logged ${Formatters.formatAmount(med.defaultDoseAmount)} ${med.doseUnit}")
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(100.dp)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Log Dose Now")
                                }
                            }
                        }
                    }

                    item {
                        SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SwissSectionHeader(title = "Schedule")
                                    TextButton(onClick = onEditClick) {
                                        Text("Edit")
                                    }
                                }
                                if (rules.isEmpty()) {
                                    Text(
                                        text = "No reminder rules configured.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    rules.forEach { rule ->
                                        Text(
                                            text = rule.toPlainLanguageDescription(),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        val inv = inventory
                        SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SwissSectionHeader(title = "Supply & Refills")
                                    OutlinedButton(
                                        onClick = onOpenRefills,
                                        shape = RoundedCornerShape(100.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 36.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        border = BorderStroke(1.dp, ext.hairlineBorder)
                                    ) {
                                        Text("Manage Refills")
                                    }
                                }
                                if (inv != null) {
                                    Text(
                                        text = "${Formatters.formatAmount(inv.currentStock)} ${inv.unit} remaining",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (inv.isLowStock) ext.warning else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Low supply alert at ${Formatters.formatAmount(inv.lowStockThreshold)} ${inv.unit}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = "Supply tracking not enabled for this medicine.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SwissSectionHeader(title = "Recent Activity")
                    }

                    if (history.isEmpty()) {
                        item {
                            SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No past doses recorded yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(history.take(20), key = { it.id }) { dose ->
                            val (bg, fg, lbl) = when (dose.state) {
                                DoseState.TAKEN -> Triple(ext.takenBg, ext.takenFg, "Taken")
                                DoseState.SKIPPED -> Triple(ext.skippedBg, ext.skippedFg, "Skipped")
                                DoseState.MISSED -> Triple(ext.overdueBg, ext.overdueFg, "Missed")
                                DoseState.SNOOZED -> Triple(ext.snoozedBg, ext.snoozedFg, "Snoozed")
                                DoseState.DUE, DoseState.UPCOMING -> Triple(ext.dueBg, ext.dueFg, "Due")
                                DoseState.CANCELLED -> Triple(ext.skippedBg, ext.skippedFg, "Cancelled")
                            }
                            SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = Formatters.formatHistoryTimestamp(dose.scheduledDateTime, prefs.use24HourFormat),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = if (dose.isManualEntry) "${dose.doseText} · Manual" else dose.doseText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusBadge(text = lbl, backgroundColor = bg, contentColor = fg)
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }

    if (showDeleteDialog && med != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Medicine?") },
            text = { Text("Remove ${med.name}, its reminders, and dose history? Active system alarms for this medicine will be cancelled.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        scope.launch {
                            repository.deleteMedicine(med.id)
                            onNavigateBack()
                        }
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
