package com.iaso.app.feature.medicines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iaso.app.core.designsystem.StatusBadge
import com.iaso.app.core.model.DoseInstance
import com.iaso.app.core.model.Inventory
import com.iaso.app.core.model.Medicine
import com.iaso.app.core.model.MedicineStatus
import com.iaso.app.core.model.ScheduleRule
import com.iaso.app.core.repository.IasoRepository
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicineDetailScreen(
    medicineId: String,
    repository: IasoRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var medicine by remember { mutableStateOf<Medicine?>(null) }
    val rules by repository.getRulesForMedicineFlow(medicineId).collectAsState(initial = emptyList())
    val inventory by repository.getInventoryFlow(medicineId).collectAsState(initial = null)
    val history by repository.getHistoryForMedicineFlow(medicineId).collectAsState(initial = emptyList())
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(medicineId) {
        medicine = repository.getMedicineById(medicineId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(medicine?.name ?: "Medicine Details", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val currentMed = medicine
        if (currentMed == null) {
            BoxLoading(modifier = Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentMed.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = currentMed.status.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (currentMed.status == MedicineStatus.ACTIVE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                            if (!currentMed.genericName.isNullOrBlank()) {
                                Text(
                                    text = "Generic: ${currentMed.genericName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Strength: ${currentMed.strength ?: "Not specified"} • Dose: ${currentMed.defaultDoseAmount} ${currentMed.doseUnit}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (!currentMed.instructions.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Instructions: ${currentMed.instructions}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                // Inventory & Refill Card
                item {
                    InventoryCard(
                        inventory = inventory,
                        onUpdateStock = { newStock ->
                            coroutineScope.launch {
                                repository.updateInventoryStock(currentMed.id, newStock)
                            }
                        }
                    )
                }

                // Schedule Rules Section
                item {
                    Text("Schedules & Routines", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    rules.forEach { rule ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = rule.type.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = rule.toPlainLanguageDescription(),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                // Actions: Log PRN Dose / Pause / Resume
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    repository.logAsNeededDose(
                                        medicineId = currentMed.id,
                                        amount = currentMed.defaultDoseAmount,
                                        unit = currentMed.doseUnit,
                                        note = "Logged manually as-needed"
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Log Dose Now")
                        }

                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    if (currentMed.status == MedicineStatus.ACTIVE) {
                                        repository.pauseMedicine(currentMed.id)
                                    } else {
                                        repository.resumeMedicine(currentMed.id)
                                    }
                                    medicine = repository.getMedicineById(currentMed.id)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (currentMed.status == MedicineStatus.ACTIVE) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (currentMed.status == MedicineStatus.ACTIVE) "Pause" else "Resume")
                        }
                    }
                }

                // Recent History
                item {
                    Text("Recent Dose History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                if (history.isEmpty()) {
                    item {
                        Text(
                            text = "No doses recorded yet for this medicine.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(history.take(10), key = { it.id }) { dose ->
                        HistoryMiniItem(dose)
                    }
                }

                item { Spacer(modifier = Modifier.height(48.dp)) }
            }
        }
    }
}

@Composable
fun InventoryCard(
    inventory: Inventory?,
    onUpdateStock: (Double) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (inventory?.isLowStock == true) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("Inventory & Refills", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            if (inventory != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Current Stock: ${inventory.currentStock} ${inventory.unit}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Low stock threshold: ${inventory.lowStockThreshold} ${inventory.unit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (inventory.isLowStock) {
                        Text("LOW STOCK", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onUpdateStock(inventory.currentStock + 10) }) {
                        Text("+10 Refill")
                    }
                    OutlinedButton(onClick = { onUpdateStock(inventory.currentStock + 30) }) {
                        Text("+30 Refill")
                    }
                }
            } else {
                Text("No inventory tracked for this medicine.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun HistoryMiniItem(dose: DoseInstance) {
    val formatter = DateTimeFormatter.ofPattern("MMM d, h:mm a")
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(dose.scheduledDateTime.format(formatter), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(dose.doseText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        StatusBadge(state = dose.state)
    }
}

@Composable
fun BoxLoading(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Loading...")
    }
}
