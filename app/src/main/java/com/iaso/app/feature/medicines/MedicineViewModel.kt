package com.iaso.app.feature.medicines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iaso.app.core.model.Inventory
import com.iaso.app.core.model.Medicine
import com.iaso.app.core.model.MedicineCategory
import com.iaso.app.core.model.MedicineStatus
import com.iaso.app.core.model.ScheduleRule
import com.iaso.app.core.model.ScheduleType
import com.iaso.app.core.repository.IasoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class MedicineItemUi(
    val medicine: Medicine,
    val rules: List<ScheduleRule>,
    val inventory: Inventory?
)

data class MedicineListUiState(
    val medicines: List<MedicineItemUi> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: MedicineCategory? = null,
    val selectedStatus: MedicineStatus? = null,
    val isLoading: Boolean = false
)

class MedicineViewModel(
    private val repository: IasoRepository
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val selectedCategoryFlow = MutableStateFlow<MedicineCategory?>(null)
    private val selectedStatusFlow = MutableStateFlow<MedicineStatus?>(null)

    val uiState: StateFlow<MedicineListUiState> = combine(
        repository.allMedicinesFlow,
        searchQueryFlow,
        selectedCategoryFlow,
        selectedStatusFlow
    ) { allMeds, query, category, status ->
        val filtered = allMeds.filter { med ->
            val matchesQuery = query.isBlank() ||
                med.name.contains(query, ignoreCase = true) ||
                (med.genericName?.contains(query, ignoreCase = true) == true)
            val matchesCategory = category == null || med.category == category
            val matchesStatus = status == null || med.status == status
            matchesQuery && matchesCategory && matchesStatus
        }

        val items = filtered.map { med ->
            MedicineItemUi(
                medicine = med,
                rules = emptyList(), // Can be loaded on demand or per item
                inventory = null
            )
        }

        MedicineListUiState(
            medicines = items,
            searchQuery = query,
            selectedCategory = category,
            selectedStatus = status,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MedicineListUiState(isLoading = true)
    )

    fun onSearchQueryChanged(query: String) {
        searchQueryFlow.value = query
    }

    fun onCategoryFilterSelected(category: MedicineCategory?) {
        selectedCategoryFlow.value = category
    }

    fun onStatusFilterSelected(status: MedicineStatus?) {
        selectedStatusFlow.value = status
    }

    fun pauseMedicine(medicineId: String) {
        viewModelScope.launch {
            repository.pauseMedicine(medicineId)
        }
    }

    fun resumeMedicine(medicineId: String) {
        viewModelScope.launch {
            repository.resumeMedicine(medicineId)
        }
    }

    fun deleteMedicine(medicineId: String) {
        viewModelScope.launch {
            repository.deleteMedicine(medicineId)
        }
    }

    fun createMedicine(
        name: String,
        genericName: String?,
        category: MedicineCategory,
        strength: String?,
        dosageForm: String?,
        amount: Double,
        unit: String,
        instructions: String?,
        scheduleType: ScheduleType,
        times: List<LocalTime>,
        weekdays: Set<DayOfWeek>,
        intervalHours: Int?,
        intervalDays: Int?,
        cycleOn: Int?,
        cycleOff: Int?,
        startDate: LocalDate,
        endDate: LocalDate?,
        initialStock: Double,
        lowStockThreshold: Double,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val medicineId = UUID.randomUUID().toString()
            val medicine = Medicine(
                id = medicineId,
                name = name.trim(),
                genericName = genericName?.trim()?.ifBlank { null },
                category = category,
                strength = strength?.trim()?.ifBlank { null },
                dosageFormAndRoute = dosageForm?.trim()?.ifBlank { null },
                defaultDoseAmount = amount,
                doseUnit = unit.trim(),
                instructions = instructions?.trim()?.ifBlank { null },
                status = MedicineStatus.ACTIVE
            )

            val rule = ScheduleRule(
                id = UUID.randomUUID().toString(),
                medicineId = medicineId,
                type = scheduleType,
                timesOfDay = times,
                daysOfWeek = weekdays,
                intervalHours = intervalHours,
                intervalDays = intervalDays,
                cycleDaysOn = cycleOn,
                cycleDaysOff = cycleOff,
                startDate = startDate,
                endDate = endDate,
                dosageAmount = amount,
                doseUnit = unit
            )

            val inventory = if (initialStock > 0.0) {
                Inventory(
                    medicineId = medicineId,
                    currentStock = initialStock,
                    unit = unit,
                    consumptionPerDose = amount,
                    lowStockThreshold = lowStockThreshold,
                    refillReminderEnabled = true
                )
            } else null

            repository.addMedicineWithScheduleAndInventory(
                medicine = medicine,
                rules = listOf(rule),
                initialInventory = inventory
            )

            onSuccess()
        }
    }
}
