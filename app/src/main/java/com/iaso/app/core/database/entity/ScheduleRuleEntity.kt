package com.iaso.app.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.iaso.app.core.model.ScheduleRule
import com.iaso.app.core.model.ScheduleType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

@Entity(
    tableName = "schedule_rules",
    foreignKeys = [
        ForeignKey(
            entity = MedicineEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("medicineId")]
)
data class ScheduleRuleEntity(
    @PrimaryKey val id: String,
    val medicineId: String,
    val type: ScheduleType,
    val timesOfDay: List<LocalTime>,
    val daysOfWeek: Set<DayOfWeek>,
    val intervalHours: Int?,
    val intervalDays: Int?,
    val specificDates: List<LocalDate>,
    val cycleDaysOn: Int?,
    val cycleDaysOff: Int?,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val dosageAmount: Double,
    val doseUnit: String,
    val pausedUntil: LocalDate?,
    val isActive: Boolean,
    val createdAt: Instant
) {
    fun toDomain(): ScheduleRule = ScheduleRule(
        id = id,
        medicineId = medicineId,
        type = type,
        timesOfDay = timesOfDay,
        daysOfWeek = daysOfWeek,
        intervalHours = intervalHours,
        intervalDays = intervalDays,
        specificDates = specificDates,
        cycleDaysOn = cycleDaysOn,
        cycleDaysOff = cycleDaysOff,
        startDate = startDate,
        endDate = endDate,
        dosageAmount = dosageAmount,
        doseUnit = doseUnit,
        pausedUntil = pausedUntil,
        isActive = isActive,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(r: ScheduleRule): ScheduleRuleEntity = ScheduleRuleEntity(
            id = r.id,
            medicineId = r.medicineId,
            type = r.type,
            timesOfDay = r.timesOfDay,
            daysOfWeek = r.daysOfWeek,
            intervalHours = r.intervalHours,
            intervalDays = r.intervalDays,
            specificDates = r.specificDates,
            cycleDaysOn = r.cycleDaysOn,
            cycleDaysOff = r.cycleDaysOff,
            startDate = r.startDate,
            endDate = r.endDate,
            dosageAmount = r.dosageAmount,
            doseUnit = r.doseUnit,
            pausedUntil = r.pausedUntil,
            isActive = r.isActive,
            createdAt = r.createdAt
        )
    }
}
