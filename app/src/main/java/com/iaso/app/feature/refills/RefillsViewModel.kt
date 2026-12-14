package com.iaso.app.feature.refills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iaso.app.core.model.Inventory
import com.iaso.app.core.model.Medicine
import com.iaso.app.core.model.ScheduleRule
import com.iaso.app.core.model.ScheduleType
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
        repository.allRulesFlow,
        repository.allInventoryFlow
    ) { meds, rules, inventories ->
        val rulesByMed = rules.groupBy { it.medicineId }
        val invMap = inventories.associateBy { it.medicineId }
        val items = meds.mapNotNull { med ->
            val inv = invMap[med.id] ?: return@mapNotNull null
            val dailyDoses = estimateDailyDoses(rulesByMed[med.id].orEmpty())
            val days = inv.calculateDaysRemaining(dailyScheduledDoses = dailyDoses)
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

    private fun estimateDailyDoses(rules: List<ScheduleRule>): Double {
        return rules.filter { it.isActive }.sumOf { rule ->
            when (rule.type) {
                ScheduleType.FIXED_TIMES -> rule.timesOfDay.size.toDouble()
                ScheduleType.SELECTED_WEEKDAYS ->
                    (rule.timesOfDay.size * (rule.daysOfWeek.size.coerceAtLeast(1))) / 7.0
                ScheduleType.EVERY_N_DAYS -> {
                    val interval = (rule.intervalDays ?: 1).coerceAtLeast(1)
                    rule.timesOfDay.size.toDouble() / interval.toDouble()
                }
                ScheduleType.EVERY_N_HOURS -> {
                    val intervalH = (rule.intervalHours ?: 8).coerceAtLeast(1)
                    val firstHour = rule.timesOfDay.firstOrNull()?.hour ?: 8
                    ((24 - firstHour + intervalH - 1) / intervalH).toDouble().coerceAtLeast(1.0)
                }
                ScheduleType.COURSE_CYCLE -> {
                    val on = (rule.cycleDaysOn ?: 21).coerceAtLeast(1)
                    val off = (rule.cycleDaysOff ?: 7).coerceAtLeast(0)
                    rule.timesOfDay.size.toDouble() * (on.toDouble() / (on + off).coerceAtLeast(1))
                }
                ScheduleType.SPECIFIC_DATES, ScheduleType.AS_NEEDED -> 0.0
            }
        }
    }

    fun recordRefill(medicineId: String, currentStock: Double, addedAmount: Double) {
        viewModelScope.launch {
            repository.updateInventoryStock(
                medicineId = medicineId,
                newStock = (currentStock + addedAmount).coerceAtLeast(0.0),
                lastRefillDate = LocalDate.now()
            )
        }
    }

    fun setExactStock(medicineId: String, newStock: Double) {
        viewModelScope.launch {
            repository.updateInventoryStock(
                medicineId = medicineId,
                newStock = newStock.coerceAtLeast(0.0),
                lastRefillDate = LocalDate.now()
            )
        }
    }
}
