package com.iaso.app.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.iaso.app.core.model.ActionSource
import com.iaso.app.core.model.DoseActionRecord
import com.iaso.app.core.model.DoseState
import java.time.Instant

@Entity(
    tableName = "dose_action_records",
    foreignKeys = [
        ForeignKey(
            entity = DoseInstanceEntity::class,
            parentColumns = ["id"],
            childColumns = ["doseInstanceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("doseInstanceId"),
        Index("medicineId"),
        Index("actionTime")
    ]
)
data class DoseActionRecordEntity(
    @PrimaryKey val id: String,
    val doseInstanceId: String,
    val medicineId: String,
    val previousState: DoseState?,
    val newState: DoseState,
    val actionTime: Instant,
    val source: ActionSource,
    val note: String?,
    val correctionReason: String?,
    val isCorrection: Boolean
) {
    fun toDomain(): DoseActionRecord = DoseActionRecord(
        id = id,
        doseInstanceId = doseInstanceId,
        medicineId = medicineId,
        previousState = previousState,
        newState = newState,
        actionTime = actionTime,
        source = source,
        note = note,
        correctionReason = correctionReason,
        isCorrection = isCorrection
    )

    companion object {
        fun fromDomain(r: DoseActionRecord): DoseActionRecordEntity = DoseActionRecordEntity(
            id = r.id,
            doseInstanceId = r.doseInstanceId,
            medicineId = r.medicineId,
            previousState = r.previousState,
            newState = r.newState,
            actionTime = r.actionTime,
            source = r.source,
            note = r.note,
            correctionReason = r.correctionReason,
            isCorrection = r.isCorrection
        )
    }
}
