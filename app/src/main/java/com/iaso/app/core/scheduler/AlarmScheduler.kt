package com.iaso.app.core.scheduler

import com.iaso.app.core.model.DoseInstance

data class AlarmDiagnosticStatus(
    val canScheduleExactAlarms: Boolean,
    val isExactAlarmSupported: Boolean,
    val lastScheduledCount: Int,
    val nextAlarmEpochMillis: Long?,
    val nextAlarmInstanceId: String?,
    val lastError: String? = null
)

interface AlarmScheduler {
    fun scheduleAlarm(instance: DoseInstance)
    fun scheduleAlarms(instances: List<DoseInstance>)
    fun cancelAlarm(instanceId: String)
    fun cancelAlarms(instanceIds: List<String>) {
        instanceIds.forEach { cancelAlarm(it) }
    }
    fun canScheduleExactAlarms(): Boolean
    fun getDiagnosticStatus(): AlarmDiagnosticStatus
}
