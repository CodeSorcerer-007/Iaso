package com.iaso.app.scheduler

import com.iaso.app.core.model.Medicine
import com.iaso.app.core.model.MedicineCategory
import com.iaso.app.core.model.ScheduleRule
import com.iaso.app.core.model.ScheduleType
import com.iaso.app.core.scheduler.DoseInstanceGenerator
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class DoseInstanceGeneratorTest {

    private lateinit var generator: DoseInstanceGenerator
    private lateinit var sampleMedicine: Medicine

    @Before
    fun setup() {
        generator = DoseInstanceGenerator()
        sampleMedicine = Medicine(
            id = "med-test-1",
            name = "Amoxicillin",
            strength = "500 mg",
            category = MedicineCategory.CAPSULE
        )
    }

    @Test
    fun fixedTimesDaily_generatesCorrectInstancesAcrossDays() {
        val rule = ScheduleRule(
            id = "rule-1",
            medicineId = sampleMedicine.id,
            type = ScheduleType.FIXED_TIMES,
            timesOfDay = listOf(LocalTime.of(8, 0), LocalTime.of(20, 0)),
            startDate = LocalDate.of(2026, 11, 25)
        )

        val from = LocalDateTime.of(2026, 11, 25, 0, 0)
        val to = LocalDateTime.of(2026, 11, 27, 23, 59)

        val instances = generator.generateInstancesForRule(sampleMedicine, rule, from, to)

        // 3 days x 2 times/day = 6 instances
        assertThat(instances).hasSize(6)
        assertThat(instances[0].scheduledDateTime).isEqualTo(LocalDateTime.of(2026, 11, 25, 8, 0))
        assertThat(instances[1].scheduledDateTime).isEqualTo(LocalDateTime.of(2026, 11, 25, 20, 0))
        assertThat(instances[5].scheduledDateTime).isEqualTo(LocalDateTime.of(2026, 11, 27, 20, 0))
        assertThat(instances[0].id).isEqualTo("med-test-1_${instances[0].scheduledDateTime.atZone(ZoneId.systemDefault()).toEpochSecond()}")
    }

    @Test
    fun selectedWeekdays_onlyGeneratesOnMatchingDays() {
        // Monday (2026-11-23), Wednesday (2026-11-25), Friday (2026-11-27)
        val rule = ScheduleRule(
            id = "rule-2",
            medicineId = sampleMedicine.id,
            type = ScheduleType.SELECTED_WEEKDAYS,
            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            timesOfDay = listOf(LocalTime.of(9, 0)),
            startDate = LocalDate.of(2026, 11, 23)
        )

        val from = LocalDateTime.of(2026, 11, 23, 0, 0)
        val to = LocalDateTime.of(2026, 11, 29, 23, 59) // 1 full week

        val instances = generator.generateInstancesForRule(sampleMedicine, rule, from, to)

        assertThat(instances).hasSize(3)
        assertThat(instances.map { it.scheduledDateTime.dayOfWeek })
            .containsExactly(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
            .inOrder()
    }

    @Test
    fun everyNHours_generatesAtCorrectIntervals() {
        val rule = ScheduleRule(
            id = "rule-3",
            medicineId = sampleMedicine.id,
            type = ScheduleType.EVERY_N_HOURS,
            timesOfDay = listOf(LocalTime.of(6, 0)),
            intervalHours = 6, // 6:00, 12:00, 18:00
            startDate = LocalDate.of(2026, 11, 25)
        )

        val from = LocalDateTime.of(2026, 11, 25, 0, 0)
        val to = LocalDateTime.of(2026, 11, 25, 23, 59)

        val instances = generator.generateInstancesForRule(sampleMedicine, rule, from, to)

        assertThat(instances).hasSize(3)
        assertThat(instances[0].scheduledDateTime.toLocalTime()).isEqualTo(LocalTime.of(6, 0))
        assertThat(instances[1].scheduledDateTime.toLocalTime()).isEqualTo(LocalTime.of(12, 0))
        assertThat(instances[2].scheduledDateTime.toLocalTime()).isEqualTo(LocalTime.of(18, 0))
    }

    @Test
    fun everyNDays_skipsNonIntervalDays() {
        val rule = ScheduleRule(
            id = "rule-4",
            medicineId = sampleMedicine.id,
            type = ScheduleType.EVERY_N_DAYS,
            timesOfDay = listOf(LocalTime.of(10, 0)),
            intervalDays = 3,
            startDate = LocalDate.of(2026, 11, 1)
        )

        val from = LocalDateTime.of(2026, 11, 1, 0, 0)
        val to = LocalDateTime.of(2026, 11, 10, 23, 59)

        val instances = generator.generateInstancesForRule(sampleMedicine, rule, from, to)

        // Day 1, Day 4, Day 7, Day 10 -> 4 instances
        assertThat(instances).hasSize(4)
        assertThat(instances.map { it.scheduledDateTime.toLocalDate() }).containsExactly(
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 4),
            LocalDate.of(2026, 11, 7),
            LocalDate.of(2026, 11, 10)
        ).inOrder()
    }

    @Test
    fun courseCycle_respectsDaysOnAndDaysOff() {
        // 3 days on, 2 days off
        val rule = ScheduleRule(
            id = "rule-5",
            medicineId = sampleMedicine.id,
            type = ScheduleType.COURSE_CYCLE,
            timesOfDay = listOf(LocalTime.of(8, 0)),
            cycleDaysOn = 3,
            cycleDaysOff = 2,
            startDate = LocalDate.of(2026, 11, 1)
        )

        val from = LocalDateTime.of(2026, 11, 1, 0, 0)
        val to = LocalDateTime.of(2026, 11, 6, 23, 59) // 6 days

        val instances = generator.generateInstancesForRule(sampleMedicine, rule, from, to)

        // Day 1, 2, 3 (On), Day 4, 5 (Off), Day 6 (On again) -> 4 instances
        assertThat(instances).hasSize(4)
        assertThat(instances.map { it.scheduledDateTime.toLocalDate() }).containsExactly(
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 2),
            LocalDate.of(2026, 11, 3),
            LocalDate.of(2026, 11, 6)
        ).inOrder()
    }

    @Test
    fun leapYear_handlesFebruary29thCorrectly() {
        // Leap year 2028: Feb 28, Feb 29, Mar 1
        val rule = ScheduleRule(
            id = "rule-leap",
            medicineId = sampleMedicine.id,
            type = ScheduleType.FIXED_TIMES,
            timesOfDay = listOf(LocalTime.of(12, 0)),
            startDate = LocalDate.of(2028, 2, 28)
        )

        val from = LocalDateTime.of(2028, 2, 28, 0, 0)
        val to = LocalDateTime.of(2028, 3, 1, 23, 59)

        val instances = generator.generateInstancesForRule(sampleMedicine, rule, from, to)

        assertThat(instances).hasSize(3)
        assertThat(instances[1].scheduledDateTime.toLocalDate()).isEqualTo(LocalDate.of(2028, 2, 29))
    }

    @Test
    fun asNeeded_returnsZeroScheduledInstances() {
        val rule = ScheduleRule(
            id = "rule-prn",
            medicineId = sampleMedicine.id,
            type = ScheduleType.AS_NEEDED,
            startDate = LocalDate.of(2026, 11, 25)
        )

        val from = LocalDateTime.of(2026, 11, 25, 0, 0)
        val to = LocalDateTime.of(2026, 11, 30, 23, 59)

        val instances = generator.generateInstancesForRule(sampleMedicine, rule, from, to)

        assertThat(instances).isEmpty()
    }

    @Test
    fun pausedRule_suppressesInstancesDuringPausePeriod() {
        val rule = ScheduleRule(
            id = "rule-paused",
            medicineId = sampleMedicine.id,
            type = ScheduleType.FIXED_TIMES,
            timesOfDay = listOf(LocalTime.of(8, 0)),
            startDate = LocalDate.of(2026, 11, 20),
            pausedUntil = LocalDate.of(2026, 11, 25) // paused through Nov 25
        )

        val from = LocalDateTime.of(2026, 11, 24, 0, 0)
        val to = LocalDateTime.of(2026, 11, 27, 23, 59)

        val instances = generator.generateInstancesForRule(sampleMedicine, rule, from, to)

        // Nov 24, 25 are paused. Nov 26, 27 are active -> 2 instances
        assertThat(instances).hasSize(2)
        assertThat(instances[0].scheduledDateTime.toLocalDate()).isEqualTo(LocalDate.of(2026, 11, 26))
        assertThat(instances[1].scheduledDateTime.toLocalDate()).isEqualTo(LocalDate.of(2026, 11, 27))
    }

    @Test
    fun specificDates_generatesOnlyOnChosenDatesAndFormatsDoseCleanly() {
        val rule = ScheduleRule(
            id = "rule-specific",
            medicineId = sampleMedicine.id,
            type = ScheduleType.SPECIFIC_DATES,
            specificDates = listOf(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 5)),
            timesOfDay = listOf(LocalTime.of(9, 30)),
            startDate = LocalDate.of(2026, 12, 1),
            dosageAmount = 1.0,
            doseUnit = "capsule"
        )

        val from = LocalDateTime.of(2026, 12, 1, 0, 0)
        val to = LocalDateTime.of(2026, 12, 7, 23, 59)

        val instances = generator.generateInstancesForRule(sampleMedicine, rule, from, to)

        assertThat(instances).hasSize(2)
        assertThat(instances.map { it.scheduledDateTime.toLocalDate() }).containsExactly(
            LocalDate.of(2026, 12, 2),
            LocalDate.of(2026, 12, 5)
        ).inOrder()
        assertThat(instances[0].doseText).isEqualTo("1 capsule · 500 mg")
    }
}
