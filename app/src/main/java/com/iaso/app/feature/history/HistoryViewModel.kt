package com.iaso.app.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iaso.app.core.datastore.UserPreferencesRepository
import com.iaso.app.core.model.ActionSource
import com.iaso.app.core.model.DoseActionRecord
import com.iaso.app.core.model.DoseInstance
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.model.Medicine
import com.iaso.app.core.repository.IasoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryUiState(
    val doses: List<DoseInstance> = emptyList(),
    val auditTrail: List<DoseActionRecord> = emptyList(),
    val medicines: List<Medicine> = emptyList(),
    val selectedMedicineId: String? = null,
    val selectedStateFilter: DoseState? = null,
    val adherencePercentage: Int? = null,
    val totalRecorded: Int = 0,
    val totalTaken: Int = 0,
    val totalSkipped: Int = 0,
    val totalMissed: Int = 0,
    val use24HourFormat: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val isLoading: Boolean = false
)

class HistoryViewModel(
    private val repository: IasoRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedMedFilter = MutableStateFlow<String?>(null)
    private val selectedStatusFilter = MutableStateFlow<DoseState?>(null)

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.allHistoryFlow,
        repository.getActionAuditFlow(),
        repository.allMedicinesFlow,
        selectedMedFilter,
        selectedStatusFilter,
        preferencesRepository.userPreferencesFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allDoses = values[0] as List<DoseInstance>
        @Suppress("UNCHECKED_CAST")
        val audit = values[1] as List<DoseActionRecord>
        @Suppress("UNCHECKED_CAST")
        val meds = values[2] as List<Medicine>
        val medFilter = values[3] as String?
        val statusFilter = values[4] as DoseState?
        val prefs = values[5] as com.iaso.app.core.datastore.UserPreferences

        val filtered = allDoses.filter { dose ->
            val matchMed = medFilter == null || dose.medicineId == medFilter
            val matchStatus = statusFilter == null || dose.state == statusFilter
            matchMed && matchStatus
        }

        val completed = allDoses.filter {
            !it.isManualEntry && it.state in listOf(DoseState.TAKEN, DoseState.SKIPPED, DoseState.MISSED)
        }
        val takenCount = completed.count { it.state == DoseState.TAKEN }
        val skippedCount = completed.count { it.state == DoseState.SKIPPED }
        val missedCount = completed.count { it.state == DoseState.MISSED }

        val adherence = if (completed.isEmpty()) null else ((takenCount.toDouble() / completed.size) * 100).toInt()

        HistoryUiState(
            doses = filtered,
            auditTrail = audit,
            medicines = meds,
            selectedMedicineId = medFilter,
            selectedStateFilter = statusFilter,
            adherencePercentage = adherence,
            totalRecorded = completed.size,
            totalTaken = takenCount,
            totalSkipped = skippedCount,
            totalMissed = missedCount,
            use24HourFormat = prefs.use24HourFormat,
            hapticsEnabled = prefs.hapticsEnabled,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState(isLoading = true)
    )

    fun onMedicineFilter(medId: String?) {
        selectedMedFilter.value = medId
    }

    fun onStatusFilter(status: DoseState?) {
        selectedStatusFilter.value = status
    }

    fun correctDose(doseId: String, newState: DoseState, reason: String) {
        viewModelScope.launch {
            repository.recordDoseAction(
                doseInstanceId = doseId,
                targetState = newState,
                source = ActionSource.APP,
                note = "Corrected: $reason",
                correctionReason = reason
            )
        }
    }
}
