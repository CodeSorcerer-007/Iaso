package com.iaso.app.core.database.converter

import androidx.room.TypeConverter
import com.iaso.app.core.model.ActionSource
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.model.MedicineCategory
import com.iaso.app.core.model.MedicineStatus
import com.iaso.app.core.model.ScheduleType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class Converters {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFormatter = DateTimeFormatter.ISO_LOCAL_TIME
    private val dateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    // Instant <-> Long
    @TypeConverter
    fun fromInstant(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun toInstant(value: Long?): Instant? = value?.let { Instant.ofEpochMilli(it) }

    // LocalDate <-> String
    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.format(dateFormatter)

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it, dateFormatter) }

    // LocalTime <-> String
    @TypeConverter
    fun fromLocalTime(value: LocalTime?): String? = value?.format(timeFormatter)

    @TypeConverter
    fun toLocalTime(value: String?): LocalTime? = value?.let { LocalTime.parse(it, timeFormatter) }

    // LocalDateTime <-> String
    @TypeConverter
    fun fromLocalDateTime(value: LocalDateTime?): String? = value?.format(dateTimeFormatter)

    @TypeConverter
    fun toLocalDateTime(value: String?): LocalDateTime? = value?.let { LocalDateTime.parse(it, dateTimeFormatter) }

    // List<LocalTime> <-> String
    @TypeConverter
    fun fromLocalTimeList(value: List<LocalTime>?): String? = value?.joinToString(",") { it.format(timeFormatter) }

    @TypeConverter
    fun toLocalTimeList(value: String?): List<LocalTime> {
        if (value.isNullOrBlank()) return emptyList()
        return value.split(",").map { LocalTime.parse(it, timeFormatter) }
    }

    // Set<DayOfWeek> <-> String
    @TypeConverter
    fun fromDayOfWeekSet(value: Set<DayOfWeek>?): String? = value?.joinToString(",") { it.name }

    @TypeConverter
    fun toDayOfWeekSet(value: String?): Set<DayOfWeek> {
        if (value.isNullOrBlank()) return emptySet()
        return value.split(",").map { DayOfWeek.valueOf(it) }.toSet()
    }

    // List<LocalDate> <-> String
    @TypeConverter
    fun fromLocalDateList(value: List<LocalDate>?): String? = value?.joinToString(",") { it.format(dateFormatter) }

    @TypeConverter
    fun toLocalDateList(value: String?): List<LocalDate> {
        if (value.isNullOrBlank()) return emptyList()
        return value.split(",").map { LocalDate.parse(it, dateFormatter) }
    }

    // Enums
    @TypeConverter
    fun fromMedicineCategory(value: MedicineCategory?): String? = value?.name

    @TypeConverter
    fun toMedicineCategory(value: String?): MedicineCategory? = value?.let { MedicineCategory.valueOf(it) }

    @TypeConverter
    fun fromMedicineStatus(value: MedicineStatus?): String? = value?.name

    @TypeConverter
    fun toMedicineStatus(value: String?): MedicineStatus? = value?.let { MedicineStatus.valueOf(it) }

    @TypeConverter
    fun fromScheduleType(value: ScheduleType?): String? = value?.name

    @TypeConverter
    fun toScheduleType(value: String?): ScheduleType? = value?.let { ScheduleType.valueOf(it) }

    @TypeConverter
    fun fromDoseState(value: DoseState?): String? = value?.name

    @TypeConverter
    fun toDoseState(value: String?): DoseState? = value?.let { DoseState.valueOf(it) }

    @TypeConverter
    fun fromActionSource(value: ActionSource?): String? = value?.name

    @TypeConverter
    fun toActionSource(value: String?): ActionSource? = value?.let { ActionSource.valueOf(it) }
}
