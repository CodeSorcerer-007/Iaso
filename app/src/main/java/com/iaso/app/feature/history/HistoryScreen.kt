package com.iaso.app.feature.history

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.iaso.app.R
import com.iaso.app.core.designsystem.AccessibleRadioRow
import com.iaso.app.core.designsystem.IasoThemeTokens
import com.iaso.app.core.designsystem.StatusBadge
import com.iaso.app.core.designsystem.SwissSurfaceCard
import com.iaso.app.core.model.DoseInstance
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.util.Formatters
import com.iaso.app.core.util.HapticHelper

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var correctingDose by remember { mutableStateOf<DoseInstance?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = stringResource(R.string.history_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics { heading() }
        )

        SwissSurfaceCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = if (uiState.totalRecorded == 0) {
                            "No recorded doses yet"
                        } else {
                            "${uiState.adherencePercentage}% On-Schedule Rate"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (uiState.totalRecorded == 0) {
                            "Doses you take, skip, or miss will appear here."
                        } else {
                            "${uiState.totalTaken} Taken · ${uiState.totalSkipped} Skipped · ${uiState.totalMissed} Missed"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = uiState.adherencePercentage?.let { "$it%" } ?: "—",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = uiState.selectedStateFilter == null,
                    onClick = { viewModel.onStatusFilter(null) },
                    label = { Text("All") }
                )
            }
            val filterStates = listOf(
                DoseState.TAKEN to "Taken",
                DoseState.SKIPPED to "Skipped",
                DoseState.MISSED to "Missed",
                DoseState.SNOOZED to "Snoozed"
            )
            items(filterStates) { (state, label) ->
                FilterChip(
                    selected = uiState.selectedStateFilter == state,
                    onClick = {
                        viewModel.onStatusFilter(if (uiState.selectedStateFilter == state) null else state)
                    },
                    label = { Text(label) }
                )
            }
        }

        if (uiState.medicines.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.selectedMedicineId == null,
                        onClick = { viewModel.onMedicineFilter(null) },
                        label = { Text("All Medicines") }
                    )
                }
                items(uiState.medicines, key = { it.id }) { med ->
                    FilterChip(
                        selected = uiState.selectedMedicineId == med.id,
                        onClick = {
                            viewModel.onMedicineFilter(if (uiState.selectedMedicineId == med.id) null else med.id)
                        },
                        label = { Text(med.name) }
                    )
                }
            }
        }

        if (uiState.doses.isEmpty() && !uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No history records found", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Try clearing filters or logging a dose from Today.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.doses, key = { it.id }) { dose ->
                    HistoryDoseCard(
                        dose = dose,
                        use24HourFormat = uiState.use24HourFormat,
                        onCorrectClick = { correctingDose = dose }
                    )
                }
            }
        }
    }

    correctingDose?.let { dose ->
        CorrectionDialog(
            dose = dose,
            use24HourFormat = uiState.use24HourFormat,
            onDismiss = { correctingDose = null },
            onConfirm = { newState, reason ->
                if (uiState.hapticsEnabled) HapticHelper.vibrateDoseTaken(context)
                viewModel.correctDose(dose.id, newState, reason)
                correctingDose = null
            }
        )
    }
}

@Composable
private fun HistoryDoseCard(
    dose: DoseInstance,
    use24HourFormat: Boolean,
    onCorrectClick: () -> Unit
) {
    val ext = IasoThemeTokens.extended
    val (bg, fg, label) = when (dose.state) {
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = Formatters.formatHistoryTimestamp(dose.scheduledDateTime, use24HourFormat),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = dose.medicineName,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (dose.isManualEntry) "${dose.doseText} · Manual" else dose.doseText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!dose.actionNote.isNullOrBlank()) {
                    Text(
                        text = dose.actionNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(text = label, backgroundColor = bg, contentColor = fg)
                IconButton(
                    onClick = onCorrectClick,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Correct dose status",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun CorrectionDialog(
    dose: DoseInstance,
    use24HourFormat: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (DoseState, String) -> Unit
) {
    var selectedState by remember {
        mutableStateOf(
            if (dose.state in listOf(DoseState.TAKEN, DoseState.SKIPPED, DoseState.MISSED)) {
                dose.state
            } else {
                DoseState.TAKEN
            }
        )
    }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Correct Dose Status") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${dose.medicineName} · ${Formatters.formatHistoryTimestamp(dose.scheduledDateTime, use24HourFormat)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                listOf(
                    DoseState.TAKEN to "Taken",
                    DoseState.SKIPPED to "Skipped",
                    DoseState.MISSED to "Missed"
                ).forEach { (state, label) ->
                    AccessibleRadioRow(
                        label = label,
                        selected = selectedState == state,
                        onClick = { selectedState = state }
                    )
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason *") },
                    placeholder = { Text("e.g. Logged later than scheduled") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (reason.isNotBlank()) {
                        onConfirm(selectedState, reason.trim())
                    }
                },
                enabled = reason.isNotBlank(),
                shape = RoundedCornerShape(100.dp),
                border = BorderStroke(0.dp, MaterialTheme.colorScheme.primary)
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
