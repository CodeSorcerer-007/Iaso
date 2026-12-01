package com.iaso.app.core.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

enum class ScheduleType(val label: String) {
    FIXED_TIMES("Daily fixed times"),
    SELECTED_WEEKDAYS("Specific days of week"),
    EVERY_N_HOURS("Interval (Every N hours)"),
    EVERY_N_DAYS("Every N days"),
    SPECIFIC_DATES("Specific calendar dates"),
    COURSE_CYCLE("Course cycle (Days on / Days off)"),
    AS_NEEDED("As-needed (PRN)")
}

data class ScheduleRule(
    val id: String,
    val medicineId: String,
    val type: ScheduleType,
    val timesOfDay: List<LocalTime> = emptyList(),
    val daysOfWeek: Set<DayOfWeek> = emptySet(),
    val intervalHours: Int? = null,
    val intervalDays: Int? = null,
    val specificDates: List<LocalDate> = emptyList(),
    val cycleDaysOn: Int? = null,
    val cycleDaysOff: Int? = null,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val dosageAmount: Double = 1.0,
    val doseUnit: String = "dose",
    val pausedUntil: LocalDate? = null,
    val isActive: Boolean = true,
    val createdAt: Instant = Instant.now()
) {
    /**
     * Plain-language summary preview for confirmation before saving.
     */
    fun toPlainLanguageDescription(): String {
        return when (type) {
            ScheduleType.FIXED_TIMES -> {
                val times = timesOfDay.sorted().joinToString(", ") { it.toString() }
                "Every day at $times, starting $startDate" + (if (endDate != null) " until $endDate" else "")
            }
            ScheduleType.SELECTED_WEEKDAYS -> {
                val days = daysOfWeek.sortedBy { it.value }.joinToString(", ") { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }
                val times = timesOfDay.sorted().joinToString(", ") { it.toString() }
                "Every $days at $times, starting $startDate" + (if (endDate != null) " until $endDate" else "")
            }
            ScheduleType.EVERY_N_HOURS -> {
                val start = timesOfDay.firstOrNull() ?: LocalTime.of(8, 0)
                "Every $intervalHours hours from $start daily, starting $startDate"
            }
            ScheduleType.EVERY_N_DAYS -> {
                val times = timesOfDay.sorted().joinToString(", ") { it.toString() }
                "Every $intervalDays days at $times, starting $startDate"
            }
            ScheduleType.COURSE_CYCLE -> {
                val times = timesOfDay.sorted().joinToString(", ") { it.toString() }
                "Cycle: $cycleDaysOn days taking, $cycleDaysOff days pause at $times, starting $startDate"
            }
            ScheduleType.SPECIFIC_DATES -> {
                "On selected dates: ${specificDates.joinToString(", ")}"
            }
            ScheduleType.AS_NEEDED -> {
                "As-needed (PRN) without scheduled alarms"
            }
        }
    }
}
