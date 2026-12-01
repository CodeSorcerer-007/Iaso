package com.iaso.app.core.model

import java.time.Instant
import java.time.LocalDateTime

enum class DoseState {
    UPCOMING,
    DUE,
    TAKEN,
    SNOOZED,
    SKIPPED,
    MISSED,
    CANCELLED
}

enum class ActionSource {
    APP,
    NOTIFICATION,
    AUTO_RECONCILE,
    MANUAL_ENTRY
}

data class DoseInstance(
    val id: String,
    val medicineId: String,
    val scheduleRuleId: String? = null,
    val medicineName: String,
    val doseText: String,
    val scheduledDateTime: LocalDateTime,
    val zoneId: String,
    val state: DoseState = DoseState.UPCOMING,
    val actualActionTime: Instant? = null,
    val snoozeUntil: LocalDateTime? = null,
    val actionNote: String? = null,
    val actionSource: ActionSource? = null,
    val isManualEntry: Boolean = false,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now()
)
