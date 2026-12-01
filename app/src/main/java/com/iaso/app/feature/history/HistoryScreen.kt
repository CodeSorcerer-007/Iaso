package com.iaso.app.feature.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iaso.app.core.designsystem.StatusBadge
import com.iaso.app.core.model.DoseInstance
import com.iaso.app.core.model.DoseState
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var editingDose by remember { mutableStateOf<DoseInstance?>(null) }

    Scaffold(modifier = modifier.fillMaxSize()) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Adherence & History",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
            )

            // Transparent Adherence Summary Card
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recorded Adherence", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${uiState.adherencePercentage}%",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Calculated as: ${uiState.totalTaken} taken / ${uiState.totalRecorded} total recorded doses (${uiState.totalSkipped} skipped, ${uiState.totalMissed} missed). Does not assess medical efficacy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Filters
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.selectedStateFilter == null,
                    onClick = { viewModel.onStatusFilter(null) },
                    label = { Text("All Statuses") }
                )
                listOf(DoseState.TAKEN, DoseState.SKIPPED, DoseState.MISSED, DoseState.SNOOZED).forEach { state ->
                    FilterChip(
                        selected = uiState.selectedStateFilter == state,
                        onClick = { viewModel.onStatusFilter(if (uiState.selectedStateFilter == state) null else state) },
                        label = { Text(state.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // History List
            if (uiState.doses.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No recorded doses match", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.doses, key = { it.id }) { dose ->
                        HistoryCard(
                            dose = dose,
                            onEdit = { editingDose = dose }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(48.dp)) }
                }
            }
        }
    }

    editingDose?.let { dose ->
        CorrectionDialog(
            dose = dose,
            onDismiss = { editingDose = null },
            onConfirm = { newState, reason ->
                viewModel.correctDose(dose.id, newState, reason)
                editingDose = null
            }
        )
    }
}

@Composable
fun HistoryCard(
    dose: DoseInstance,
    onEdit: () -> Unit
) {
    val formatter = DateTimeFormatter.ofPattern("EEE, d MMM • h:mm a")
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(dose.medicineName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${dose.doseText} • ${dose.scheduledDateTime.format(formatter)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!dose.actionNote.isNullOrBlank()) {
                    Text(
                        "Note: ${dose.actionNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            StatusBadge(state = dose.state)
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Correct Entry", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun CorrectionDialog(
    dose: DoseInstance,
    onDismiss: () -> Unit,
    onConfirm: (DoseState, String) -> Unit
) {
    var selectedState by remember { mutableStateOf(dose.state) }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Correct Dose Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Medicine: ${dose.medicineName}", fontWeight = FontWeight.Bold)
                Text("Select the actual state:")
                listOf(DoseState.TAKEN, DoseState.SKIPPED, DoseState.MISSED).forEach { state ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedState == state,
                            onClick = { selectedState = state }
                        )
                        Text(state.name.lowercase().replaceFirstChar { it.uppercase() })
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; error = null },
                    label = { Text("Reason for Correction (Required)") },
                    placeholder = { Text("e.g. Accidental tap, taken later") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (reason.isBlank()) {
                        error = "A reason is required for audit history."
                    } else {
                        onConfirm(selectedState, reason.trim())
                    }
                }
            ) {
                Text("Save Correction")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
