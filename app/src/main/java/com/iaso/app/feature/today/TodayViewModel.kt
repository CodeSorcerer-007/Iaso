package com.iaso.app.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iaso.app.core.model.ActionSource
import com.iaso.app.core.model.DoseInstance
import com.iaso.app.core.model.DoseState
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
        get() = if (totalScheduled == 0) 100 else ((takenCount.toDouble() / totalScheduled) * 100).toInt()
}

data class TodayUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val overdueDoses: List<DoseInstance> = emptyList(),
    val dueNowDoses: List<DoseInstance> = emptyList(),
    val upcomingDoses: List<DoseInstance> = emptyList(),
    val completedDoses: List<DoseInstance> = emptyList(),
    val nextDose: DoseInstance? = null,
    val stats: AdherenceStats = AdherenceStats(),
    val isLoading: Boolean = false
)

class TodayViewModel(
    private val repository: IasoRepository
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<TodayUiState> = selectedDateFlow.flatMapLatest { selectedDate ->
        val startOfDay = selectedDate.atStartOfDay()
        val endOfDay = selectedDate.atTime(23, 59, 59)

        repository.getDosesBetweenFlow(startOfDay, endOfDay).combine(
            repository.allMedicinesFlow
        ) { doses, _ ->
            val now = LocalDateTime.now()
            val overdue = doses.filter {
                it.state in listOf(DoseState.UPCOMING, DoseState.DUE, DoseState.SNOOZED) &&
                    it.scheduledDateTime.isBefore(now.minusMinutes(15))
            }
            val dueNow = doses.filter {
                it.state in listOf(DoseState.UPCOMING, DoseState.DUE, DoseState.SNOOZED) &&
                    !it.scheduledDateTime.isBefore(now.minusMinutes(15)) &&
                    !it.scheduledDateTime.isAfter(now.plusMinutes(15))
            }
            val upcoming = doses.filter {
                it.state == DoseState.UPCOMING && it.scheduledDateTime.isAfter(now.plusMinutes(15))
            }
            val completed = doses.filter {
                it.state in listOf(DoseState.TAKEN, DoseState.SKIPPED, DoseState.MISSED)
            }

            val nextDose = (dueNow + upcoming + overdue).firstOrNull()

            val stats = AdherenceStats(
                totalScheduled = doses.size,
                takenCount = doses.count { it.state == DoseState.TAKEN },
                skippedCount = doses.count { it.state == DoseState.SKIPPED },
                missedCount = doses.count { it.state == DoseState.MISSED },
                pendingCount = (overdue.size + dueNow.size + upcoming.size)
            )

            TodayUiState(
                selectedDate = selectedDate,
                overdueDoses = overdue,
                dueNowDoses = dueNow,
                upcomingDoses = upcoming,
                completedDoses = completed,
                nextDose = nextDose,
                stats = stats,
                isLoading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodayUiState(isLoading = true)
    )

    fun onDateSelected(date: LocalDate) {
        selectedDateFlow.value = date
    }

    fun recordTaken(doseId: String) {
        viewModelScope.launch {
            repository.recordDoseAction(
                doseInstanceId = doseId,
                targetState = DoseState.TAKEN,
                source = ActionSource.APP,
                note = "Recorded from Today Dashboard"
            )
        }
    }

    fun recordSnooze(doseId: String, minutes: Int = 15) {
        viewModelScope.launch {
            repository.recordDoseAction(
                doseInstanceId = doseId,
                targetState = DoseState.SNOOZED,
                source = ActionSource.APP,
                snoozeMinutes = minutes,
                note = "Snoozed for $minutes minutes"
            )
        }
    }

    fun recordSkip(doseId: String) {
        viewModelScope.launch {
            repository.recordDoseAction(
                doseInstanceId = doseId,
                targetState = DoseState.SKIPPED,
                source = ActionSource.APP,
                note = "Skipped from Today Dashboard"
            )
        }
    }
}
