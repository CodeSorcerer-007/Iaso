package com.iaso.app.core.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.iaso.app.core.model.DoseInstance
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.receiver.AlarmReceiver
import java.time.ZoneId

class AndroidAlarmScheduler(private val context: Context) : AlarmScheduler {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    @Volatile
    private var lastScheduledCount = 0

    @Volatile
    private var nextAlarmEpochMillis: Long? = null

    @Volatile
    private var nextAlarmInstanceId: String? = null

    @Volatile
    private var lastError: String? = null

    override fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override fun scheduleAlarm(instance: DoseInstance) {
        scheduleAlarms(listOf(instance))
    }

    override fun scheduleAlarms(instances: List<DoseInstance>) {
        val nowMillis = System.currentTimeMillis()
        var earliestMillis: Long? = null
        var earliestId: String? = null
        var count = 0

        for (instance in instances) {
            if (instance.state !in setOf(DoseState.UPCOMING, DoseState.DUE, DoseState.SNOOZED)) {
                cancelAlarm(instance.id)
                continue
            }

            val zone = runCatching { ZoneId.of(instance.zoneId) }.getOrElse { ZoneId.systemDefault() }
            val triggerMillis = instance.snoozeUntil?.atZone(zone)?.toInstant()?.toEpochMilli()
                ?: instance.scheduledDateTime.atZone(zone).toInstant().toEpochMilli()

            // Skip past alarms (allow 2 minutes leeway)
            if (triggerMillis < nowMillis - 120_000) {
                continue
            }

            val intent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_DOSE_ALARM
                putExtra(AlarmReceiver.EXTRA_DOSE_INSTANCE_ID, instance.id)
                putExtra(AlarmReceiver.EXTRA_MEDICINE_ID, instance.medicineId)
                putExtra(AlarmReceiver.EXTRA_MEDICINE_NAME, instance.medicineName)
                putExtra(AlarmReceiver.EXTRA_DOSE_TEXT, instance.doseText)
            }

            val requestCode = (instance.id.hashCode() and 0x7FFFFFFF)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                if (canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerMillis,
                        pendingIntent
                    )
                }
                count++
                if (earliestMillis == null || triggerMillis < earliestMillis) {
                    earliestMillis = triggerMillis
                    earliestId = instance.id
                }
                lastError = null
            } catch (e: SecurityException) {
                lastError = "Exact alarm permission denied: ${e.message}"
                try {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerMillis,
                        pendingIntent
                    )
                    count++
                } catch (fallbackEx: Exception) {
                    lastError = "Alarm scheduling failed: ${fallbackEx.message}"
                }
            } catch (e: Exception) {
                lastError = "Unexpected scheduling failure: ${e.message}"
            }
        }

        lastScheduledCount = count
        nextAlarmEpochMillis = earliestMillis
        nextAlarmInstanceId = earliestId
    }

    override fun cancelAlarm(instanceId: String) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_DOSE_ALARM
            putExtra(AlarmReceiver.EXTRA_DOSE_INSTANCE_ID, instanceId)
        }
        val requestCode = (instanceId.hashCode() and 0x7FFFFFFF)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        if (nextAlarmInstanceId == instanceId) {
            nextAlarmInstanceId = null
            nextAlarmEpochMillis = null
        }
    }

    override fun cancelAlarms(instanceIds: List<String>) {
        instanceIds.forEach { cancelAlarm(it) }
    }

    override fun getDiagnosticStatus(): AlarmDiagnosticStatus {
        return AlarmDiagnosticStatus(
            canScheduleExactAlarms = canScheduleExactAlarms(),
            isExactAlarmSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            lastScheduledCount = lastScheduledCount,
            nextAlarmEpochMillis = nextAlarmEpochMillis,
            nextAlarmInstanceId = nextAlarmInstanceId,
            lastError = lastError
        )
    }
}
