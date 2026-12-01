package com.iaso.app.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.iaso.app.core.model.ActionSource
import com.iaso.app.core.model.DoseInstance
import com.iaso.app.core.model.DoseState
import java.time.Instant
import java.time.LocalDateTime

@Entity(
    tableName = "dose_instances",
    foreignKeys = [
        ForeignKey(
            entity = MedicineEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("medicineId"),
        Index("scheduledDateTime"),
        Index("state")
    ]
)
data class DoseInstanceEntity(
    @PrimaryKey val id: String,
    val medicineId: String,
    val scheduleRuleId: String?,
    val medicineName: String,
    val doseText: String,
    val scheduledDateTime: LocalDateTime,
    val zoneId: String,
    val state: DoseState,
    val actualActionTime: Instant?,
    val snoozeUntil: LocalDateTime?,
    val actionNote: String?,
    val actionSource: ActionSource?,
    val isManualEntry: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    fun toDomain(): DoseInstance = DoseInstance(
        id = id,
        medicineId = medicineId,
        scheduleRuleId = scheduleRuleId,
        medicineName = medicineName,
        doseText = doseText,
        scheduledDateTime = scheduledDateTime,
        zoneId = zoneId,
        state = state,
        actualActionTime = actualActionTime,
        snoozeUntil = snoozeUntil,
        actionNote = actionNote,
        actionSource = actionSource,
        isManualEntry = isManualEntry,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(d: DoseInstance): DoseInstanceEntity = DoseInstanceEntity(
            id = d.id,
            medicineId = d.medicineId,
            scheduleRuleId = d.scheduleRuleId,
            medicineName = d.medicineName,
            doseText = d.doseText,
            scheduledDateTime = d.scheduledDateTime,
            zoneId = d.zoneId,
            state = d.state,
            actualActionTime = d.actualActionTime,
            snoozeUntil = d.snoozeUntil,
            actionNote = d.actionNote,
            actionSource = d.actionSource,
            isManualEntry = d.isManualEntry,
            createdAt = d.createdAt,
            updatedAt = d.updatedAt
        )
    }
}
