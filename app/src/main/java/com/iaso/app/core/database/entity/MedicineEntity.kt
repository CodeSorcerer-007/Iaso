package com.iaso.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.iaso.app.core.model.Medicine
import com.iaso.app.core.model.MedicineCategory
import com.iaso.app.core.model.MedicineStatus
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val genericName: String?,
    val category: MedicineCategory,
    val strength: String?,
    val dosageFormAndRoute: String?,
    val defaultDoseAmount: Double,
    val doseUnit: String,
    val instructions: String?,
    val status: MedicineStatus,
    val colorHex: String?,
    val prescribingClinician: String?,
    val pharmacy: String?,
    val prescriptionDate: LocalDate?,
    val notes: String?,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    fun toDomain(): Medicine = Medicine(
        id = id,
        name = name,
        genericName = genericName,
        category = category,
        strength = strength,
        dosageFormAndRoute = dosageFormAndRoute,
        defaultDoseAmount = defaultDoseAmount,
        doseUnit = doseUnit,
        instructions = instructions,
        status = status,
        colorHex = colorHex,
        prescribingClinician = prescribingClinician,
        pharmacy = pharmacy,
        prescriptionDate = prescriptionDate,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(m: Medicine): MedicineEntity = MedicineEntity(
            id = m.id,
            name = m.name,
            genericName = m.genericName,
            category = m.category,
            strength = m.strength,
            dosageFormAndRoute = m.dosageFormAndRoute,
            defaultDoseAmount = m.defaultDoseAmount,
            doseUnit = m.doseUnit,
            instructions = m.instructions,
            status = m.status,
            colorHex = m.colorHex,
            prescribingClinician = m.prescribingClinician,
            pharmacy = m.pharmacy,
            prescriptionDate = m.prescriptionDate,
            notes = m.notes,
            createdAt = m.createdAt,
            updatedAt = m.updatedAt
        )
    }
}
