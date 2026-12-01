package com.iaso.app.model

import com.iaso.app.core.model.ScheduleRule
import com.iaso.app.core.model.ScheduleType
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class ScheduleRuleTest {

    @Test
    fun fixedTimes_toPlainLanguageDescription() {
        val rule = ScheduleRule(
            id = "r1",
            medicineId = "m1",
            type = ScheduleType.FIXED_TIMES,
            timesOfDay = listOf(LocalTime.of(8, 0), LocalTime.of(20, 0)),
            startDate = LocalDate.of(2026, 11, 26)
        )

        val desc = rule.toPlainLanguageDescription()
        assertThat(desc).isEqualTo("Every day at 08:00, 20:00, starting 2026-11-26")
    }

    @Test
    fun selectedWeekdays_toPlainLanguageDescription() {
        val rule = ScheduleRule(
            id = "r2",
            medicineId = "m1",
            type = ScheduleType.SELECTED_WEEKDAYS,
            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            timesOfDay = listOf(LocalTime.of(9, 30)),
            startDate = LocalDate.of(2026, 11, 26)
        )

        val desc = rule.toPlainLanguageDescription()
        assertThat(desc).contains("Every Monday, Wednesday, Friday at 09:30")
    }

    @Test
    fun everyNHours_toPlainLanguageDescription() {
        val rule = ScheduleRule(
            id = "r3",
            medicineId = "m1",
            type = ScheduleType.EVERY_N_HOURS,
            intervalHours = 8,
            timesOfDay = listOf(LocalTime.of(8, 0)),
            startDate = LocalDate.of(2026, 11, 26)
        )

        val desc = rule.toPlainLanguageDescription()
        assertThat(desc).isEqualTo("Every 8 hours from 08:00 daily, starting 2026-11-26")
    }

    @Test
    fun asNeeded_toPlainLanguageDescription() {
        val rule = ScheduleRule(
            id = "r4",
            medicineId = "m1",
            type = ScheduleType.AS_NEEDED,
            startDate = LocalDate.of(2026, 11, 26)
        )

        val desc = rule.toPlainLanguageDescription()
        assertThat(desc).isEqualTo("As-needed (PRN) without scheduled alarms")
    }
}
