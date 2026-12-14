package com.iaso.app.feature.refills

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.iaso.app.R
import com.iaso.app.core.datastore.UserPreferences
import com.iaso.app.core.datastore.UserPreferencesRepository
import com.iaso.app.core.designsystem.IasoThemeTokens
import com.iaso.app.core.designsystem.StatusBadge
import com.iaso.app.core.designsystem.SwissSectionHeader
import com.iaso.app.core.designsystem.SwissSurfaceCard
import com.iaso.app.core.util.Formatters
import com.iaso.app.core.util.HapticHelper

@Composable
fun RefillsScreen(
    viewModel: RefillsViewModel,
    preferencesRepository: UserPreferencesRepository,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val prefs by preferencesRepository.userPreferencesFlow.collectAsState(initial = UserPreferences())
    val context = LocalContext.current
    var adjustingItem by remember { mutableStateOf<RefillItemUi?>(null) }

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
                text = stringResource(R.string.refills_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )
        }

        if (uiState.lowStockItems.isEmpty() && uiState.normalStockItems.isEmpty() && !uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No refill trackers yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Edit any medicine to add its current bottle count and low-supply alert threshold.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.lowStockItems.isNotEmpty()) {
                    item {
                        SwissSectionHeader(
                            title = "Low Supply (${uiState.lowStockItems.size})",
                            color = IasoThemeTokens.extended.warning
                        )
                    }
                    items(uiState.lowStockItems, key = { it.medicine.id }) { item ->
                        RefillCard(
                            item = item,
                            isLow = true,
                            onQuickRefill = {
                                if (prefs.hapticsEnabled) HapticHelper.vibrateDoseTaken(context)
                                viewModel.recordRefill(item.medicine.id, item.inventory.currentStock, 30.0)
                            },
                            onAdjustClick = { adjustingItem = item }
                        )
                    }
                }

                if (uiState.normalStockItems.isNotEmpty()) {
                    item {
                        SwissSectionHeader(title = "Well Stocked (${uiState.normalStockItems.size})")
                    }
                    items(uiState.normalStockItems, key = { it.medicine.id }) { item ->
                        RefillCard(
                            item = item,
                            isLow = false,
                            onQuickRefill = {
                                if (prefs.hapticsEnabled) HapticHelper.vibrateDoseTaken(context)
                                viewModel.recordRefill(item.medicine.id, item.inventory.currentStock, 30.0)
                            },
                            onAdjustClick = { adjustingItem = item }
                        )
                    }
                }
            }
        }
    }

    adjustingItem?.let { item ->
        CustomRefillDialog(
            item = item,
            onDismiss = { adjustingItem = null },
            onAddAmount = { addAmount ->
                if (prefs.hapticsEnabled) HapticHelper.vibrateDoseTaken(context)
                viewModel.recordRefill(item.medicine.id, item.inventory.currentStock, addAmount)
                adjustingItem = null
            },
            onSetExact = { exactStock ->
                if (prefs.hapticsEnabled) HapticHelper.vibrateDoseTaken(context)
                viewModel.setExactStock(item.medicine.id, exactStock)
                adjustingItem = null
            }
        )
    }
}

@Composable
private fun RefillCard(
    item: RefillItemUi,
    isLow: Boolean,
    onQuickRefill: () -> Unit,
    onAdjustClick: () -> Unit
) {
    val ext = IasoThemeTokens.extended
    SwissSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (isLow) ext.warning else ext.hairlineBorder
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = item.medicine.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${Formatters.formatAmount(item.inventory.currentStock)} ${item.inventory.unit} remaining",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isLow) ext.warning else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    item.estimatedDaysRemaining?.let { days ->
                        Text(
                            text = "Estimated supply: ~$days days",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                StatusBadge(
                    text = if (isLow) "Low supply" else "Sufficient",
                    backgroundColor = if (isLow) ext.snoozedBg else ext.takenBg,
                    contentColor = if (isLow) ext.snoozedFg else ext.takenFg
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onQuickRefill,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 42.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add 30", maxLines = 1, softWrap = false)
                }

                OutlinedButton(
                    onClick = onAdjustClick,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 42.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    border = BorderStroke(1.dp, ext.hairlineBorder)
                ) {
                    Text("Custom Count", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun CustomRefillDialog(
    item: RefillItemUi,
    onDismiss: () -> Unit,
    onAddAmount: (Double) -> Unit,
    onSetExact: (Double) -> Unit
) {
    var quantityText by remember { mutableStateOf("30") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update ${item.medicine.name} Stock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Current count: ${Formatters.formatAmount(item.inventory.currentStock)} ${item.inventory.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it },
                    label = { Text("Quantity (${item.inventory.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val value = quantityText.toDoubleOrNull()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    enabled = value != null && value >= 0.0,
                    onClick = { value?.let(onSetExact) }
                ) {
                    Text("Set Exact")
                }
                Button(
                    enabled = value != null && value > 0.0,
                    onClick = { value?.let(onAddAmount) }
                ) {
                    Text("Add")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
