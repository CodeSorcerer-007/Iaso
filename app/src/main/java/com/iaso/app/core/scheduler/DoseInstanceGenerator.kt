package com.iaso.app.core.scheduler

import com.iaso.app.core.model.DoseInstance
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.model.Medicine
import com.iaso.app.core.model.ScheduleRule
import com.iaso.app.core.model.ScheduleType
import com.iaso.app.core.util.Formatters
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Pure Kotlin deterministic dose instance generator.
 * Free of Android framework dependencies, ensuring fast, reproducible unit testing.
 */
class DoseInstanceGenerator {

    fun generateInstancesForRule(
        medicine: Medicine,
        rule: ScheduleRule,
        fromDateTime: LocalDateTime,
        toDateTime: LocalDateTime,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DoseInstance> {
        if (!rule.isActive || rule.type == ScheduleType.AS_NEEDED) {
            return emptyList()
        }

        val instances = mutableListOf<DoseInstance>()
        val startInclusive = maxOf(fromDateTime.toLocalDate(), rule.startDate)
        val endInclusive = if (rule.endDate != null) minOf(toDateTime.toLocalDate(), rule.endDate) else toDateTime.toLocalDate()

        if (startInclusive.isAfter(endInclusive)) {
            return emptyList()
        }

        var currentDate = startInclusive
        while (!currentDate.isAfter(endInclusive)) {
            if (rule.pausedUntil != null && !currentDate.isAfter(rule.pausedUntil)) {
                currentDate = currentDate.plusDays(1)
                continue
            }

            when (rule.type) {
                ScheduleType.FIXED_TIMES -> {
                    for (time in rule.timesOfDay) {
                        val dt = LocalDateTime.of(currentDate, time)
                        if (dt in fromDateTime..toDateTime) {
                            instances.add(createInstance(medicine, rule, dt, zoneId))
                        }
                    }
                }

                ScheduleType.SELECTED_WEEKDAYS -> {
                    if (rule.daysOfWeek.contains(currentDate.dayOfWeek)) {
                        for (time in rule.timesOfDay) {
                            val dt = LocalDateTime.of(currentDate, time)
                            if (dt in fromDateTime..toDateTime) {
                                instances.add(createInstance(medicine, rule, dt, zoneId))
                            }
                        }
                    }
                }

                ScheduleType.EVERY_N_DAYS -> {
                    val interval = (rule.intervalDays ?: 1).coerceAtLeast(1)
                    val daysBetween = ChronoUnit.DAYS.between(rule.startDate, currentDate)
                    if (daysBetween >= 0 && daysBetween % interval == 0L) {
                        for (time in rule.timesOfDay) {
                            val dt = LocalDateTime.of(currentDate, time)
                            if (dt in fromDateTime..toDateTime) {
                                instances.add(createInstance(medicine, rule, dt, zoneId))
                            }
                        }
                    }
                }

                ScheduleType.EVERY_N_HOURS -> {
                    val intervalHours = (rule.intervalHours ?: 8).coerceAtLeast(1)
                    val baseTime = rule.timesOfDay.firstOrNull() ?: LocalTime.of(8, 0)
                    var cursorTime = baseTime
                    while (true) {
                        val dt = LocalDateTime.of(currentDate, cursorTime)
                        if (dt in fromDateTime..toDateTime) {
                            instances.add(createInstance(medicine, rule, dt, zoneId))
                        }
                        val nextHour = cursorTime.hour + intervalHours
                        if (nextHour >= 24) break
                        cursorTime = cursorTime.plusHours(intervalHours.toLong())
                    }
                }

                ScheduleType.COURSE_CYCLE -> {
                    val daysOn = (rule.cycleDaysOn ?: 21).coerceAtLeast(1)
                    val daysOff = (rule.cycleDaysOff ?: 7).coerceAtLeast(0)
                    val cycleLength = daysOn + daysOff
                    val daysFromStart = ChronoUnit.DAYS.between(rule.startDate, currentDate)
                    if (daysFromStart >= 0) {
                        val dayInCycle = (daysFromStart % cycleLength).toInt()
                        if (dayInCycle < daysOn) {
                            for (time in rule.timesOfDay) {
                                val dt = LocalDateTime.of(currentDate, time)
                                if (dt in fromDateTime..toDateTime) {
                                    instances.add(createInstance(medicine, rule, dt, zoneId))
                                }
                            }
                        }
                    }
                }

                ScheduleType.SPECIFIC_DATES -> {
                    if (rule.specificDates.contains(currentDate)) {
                        for (time in rule.timesOfDay) {
                            val dt = LocalDateTime.of(currentDate, time)
                            if (dt in fromDateTime..toDateTime) {
                                instances.add(createInstance(medicine, rule, dt, zoneId))
                            }
                        }
                    }
                }

                ScheduleType.AS_NEEDED -> {
                    // Logged manually by user
                }
            }
            currentDate = currentDate.plusDays(1)
        }

        return instances
    }

    private fun createInstance(
        medicine: Medicine,
        rule: ScheduleRule,
        dateTime: LocalDateTime,
        zoneId: ZoneId
    ): DoseInstance {
        val epochSeconds = dateTime.atZone(zoneId).toEpochSecond()
        val stableId = "${medicine.id}_$epochSeconds"
        val doseDescription = Formatters.formatDoseDescription(
            amount = rule.dosageAmount,
            unit = rule.doseUnit,
            strength = medicine.strength
        )

        return DoseInstance(
            id = stableId,
            medicineId = medicine.id,
            scheduleRuleId = rule.id,
            medicineName = medicine.name,
            doseText = doseDescription,
            scheduledDateTime = dateTime,
            zoneId = zoneId.id,
            state = DoseState.UPCOMING
        )
    }
}
