package com.iaso.app.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iaso.app.core.datastore.UserPreferencesRepository
import com.iaso.app.core.model.ActionSource
import com.iaso.app.core.model.DoseInstance
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.model.Inventory
import com.iaso.app.core.model.Medicine
import com.iaso.app.core.repository.IasoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

data class AdherenceStats(
    val totalScheduled: Int = 0,
    val takenCount: Int = 0,
    val skippedCount: Int = 0,
    val missedCount: Int = 0,
    val pendingCount: Int = 0
) {
    val completionPercentage: Int
        get() = if (totalScheduled == 0) 0 else ((takenCount.toDouble() / totalScheduled) * 100).toInt()

    val completionFraction: Float
        get() = if (totalScheduled == 0) 0f else (takenCount.toFloat() / totalScheduled.toFloat()).coerceIn(0f, 1f)
}

data class LowStockAlertItem(
    val medicine: Medicine,
    val inventory: Inventory
)

data class TodayUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val overdueDoses: List<DoseInstance> = emptyList(),
    val dueNowDoses: List<DoseInstance> = emptyList(),
    val snoozedDoses: List<DoseInstance> = emptyList(),
    val upcomingDoses: List<DoseInstance> = emptyList(),
    val completedDoses: List<DoseInstance> = emptyList(),
    val nextDose: DoseInstance? = null,
    val lowStockAlerts: List<LowStockAlertItem> = emptyList(),
    val defaultSnoozeMinutes: Int = 15,
    val use24HourFormat: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val stats: AdherenceStats = AdherenceStats(),
    val isLoading: Boolean = false
)

class TodayViewModel(
    private val repository: IasoRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<TodayUiState> = selectedDateFlow.flatMapLatest { date ->
        val startOfDay = date.atStartOfDay()
        val endOfDay = date.atTime(23, 59, 59)

        combine(
            repository.getDosesBetweenFlow(startOfDay, endOfDay),
            repository.allMedicinesFlow,
            repository.lowStockInventoryFlow,
            preferencesRepository.userPreferencesFlow
        ) { doses, meds, lowStocks, prefs ->
            val now = LocalDateTime.now()
            val isToday = date == LocalDate.now()
            val medMap = meds.associateBy { it.id }

            val snoozed = doses.filter { it.state == DoseState.SNOOZED }
                .sortedBy { it.snoozeUntil ?: it.scheduledDateTime }

            val overdue = if (isToday) {
                doses.filter {
                    it.state in listOf(DoseState.UPCOMING, DoseState.DUE) &&
                        it.scheduledDateTime.isBefore(now.minusMinutes(15))
                }
            } else emptyList()

            val dueNow = if (isToday) {
                doses.filter {
                    it.state == DoseState.DUE || (
                        it.state == DoseState.UPCOMING &&
                            !it.scheduledDateTime.isBefore(now.minusMinutes(15)) &&
                            !it.scheduledDateTime.isAfter(now.plusMinutes(15))
                        )
                }.distinctBy { it.id }
            } else emptyList()

            val overdueAndDueIds = (overdue.map { it.id } + dueNow.map { it.id }).toSet()

            val upcoming = doses.filter {
                it.state == DoseState.UPCOMING && it.id !in overdueAndDueIds
            }

            val completed = doses.filter {
                it.state in listOf(DoseState.TAKEN, DoseState.SKIPPED, DoseState.MISSED)
            }.sortedByDescending { it.actualActionTime ?: it.scheduledDateTime.atZone(java.time.ZoneId.systemDefault()).toInstant() }

            val nextDose = if (isToday) {
                dueNow.firstOrNull()
                    ?: overdue.firstOrNull()
                    ?: snoozed.firstOrNull()
                    ?: upcoming.firstOrNull()
            } else {
                upcoming.firstOrNull()
            }

            val scheduledForAdherence = doses.filter { !it.isManualEntry && it.state != DoseState.CANCELLED }
            val takenCount = scheduledForAdherence.count { it.state == DoseState.TAKEN }
            val skippedCount = scheduledForAdherence.count { it.state == DoseState.SKIPPED }
            val missedCount = scheduledForAdherence.count { it.state == DoseState.MISSED }
            val pendingCount = scheduledForAdherence.count {
                it.state in listOf(DoseState.UPCOMING, DoseState.DUE, DoseState.SNOOZED)
            }

            val lowStockItems = lowStocks.mapNotNull { inv ->
                val med = medMap[inv.medicineId] ?: return@mapNotNull null
                LowStockAlertItem(med, inv)
            }

            TodayUiState(
                selectedDate = date,
                overdueDoses = overdue,
                dueNowDoses = dueNow,
                snoozedDoses = snoozed,
                upcomingDoses = upcoming,
                completedDoses = completed,
                nextDose = nextDose,
                lowStockAlerts = lowStockItems,
                defaultSnoozeMinutes = prefs.defaultSnoozeMinutes,
                use24HourFormat = prefs.use24HourFormat,
                hapticsEnabled = prefs.hapticsEnabled,
                stats = AdherenceStats(
                    totalScheduled = scheduledForAdherence.size,
                    takenCount = takenCount,
                    skippedCount = skippedCount,
                    missedCount = missedCount,
                    pendingCount = pendingCount
                ),
                isLoading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodayUiState(isLoading = true)
    )

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
    }

    fun selectPreviousDay() {
        selectedDateFlow.value = selectedDateFlow.value.minusDays(1)
    }

    fun selectNextDay() {
        selectedDateFlow.value = selectedDateFlow.value.plusDays(1)
    }

    fun returnToToday() {
        selectedDateFlow.value = LocalDate.now()
    }

    fun recordTaken(doseInstanceId: String) {
        viewModelScope.launch {
            repository.recordDoseAction(doseInstanceId, DoseState.TAKEN, ActionSource.APP)
        }
    }

    fun recordSnooze(doseInstanceId: String) {
        viewModelScope.launch {
            val mins = uiState.value.defaultSnoozeMinutes
            repository.recordDoseAction(
                doseInstanceId = doseInstanceId,
                targetState = DoseState.SNOOZED,
                source = ActionSource.APP,
                snoozeMinutes = mins
            )
        }
    }

    fun recordSkip(doseInstanceId: String) {
        viewModelScope.launch {
            repository.recordDoseAction(doseInstanceId, DoseState.SKIPPED, ActionSource.APP)
        }
    }
}
