package com.iaso.app.feature.refills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iaso.app.core.model.Inventory
import com.iaso.app.core.model.Medicine
import com.iaso.app.core.repository.IasoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class RefillItemUi(
    val medicine: Medicine,
    val inventory: Inventory,
    val estimatedDaysRemaining: Int?
)

data class RefillsUiState(
    val lowStockItems: List<RefillItemUi> = emptyList(),
    val normalStockItems: List<RefillItemUi> = emptyList(),
    val isLoading: Boolean = false
)

class RefillsViewModel(
    private val repository: IasoRepository
) : ViewModel() {

    val uiState: StateFlow<RefillsUiState> = combine(
        repository.allMedicinesFlow,
        repository.allInventoryFlow
    ) { meds, inventories ->
        val invMap = inventories.associateBy { it.medicineId }
        val items = meds.mapNotNull { med ->
            val inv = invMap[med.id] ?: return@mapNotNull null
            // Estimate 2 doses per day as standard baseline if schedule isn't fully expanded
            val days = inv.calculateDaysRemaining(dailyScheduledDoses = 2.0)
            RefillItemUi(
                medicine = med,
                inventory = inv,
                estimatedDaysRemaining = days
            )
        }

        val low = items.filter { it.inventory.isLowStock }
        val normal = items.filter { !it.inventory.isLowStock }

        RefillsUiState(
            lowStockItems = low,
            normalStockItems = normal,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RefillsUiState(isLoading = true)
    )

    fun recordRefill(medicineId: String, currentStock: Double, addedAmount: Double) {
        viewModelScope.launch {
            repository.updateInventoryStock(
                medicineId = medicineId,
                newStock = currentStock + addedAmount,
                lastRefillDate = LocalDate.now()
            )
        }
    }
}
