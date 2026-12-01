package com.iaso.app.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.iaso.app.core.model.Inventory
import java.time.LocalDate

@Entity(
    tableName = "inventory",
    foreignKeys = [
        ForeignKey(
            entity = MedicineEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicineId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class InventoryEntity(
    @PrimaryKey val medicineId: String,
    val currentStock: Double,
    val unit: String,
    val consumptionPerDose: Double,
    val lowStockThreshold: Double,
    val refillReminderEnabled: Boolean,
    val lastRefillDate: LocalDate?
) {
    fun toDomain(): Inventory = Inventory(
        medicineId = medicineId,
        currentStock = currentStock,
        unit = unit,
        consumptionPerDose = consumptionPerDose,
        lowStockThreshold = lowStockThreshold,
        refillReminderEnabled = refillReminderEnabled,
        lastRefillDate = lastRefillDate
    )

    companion object {
        fun fromDomain(i: Inventory): InventoryEntity = InventoryEntity(
            medicineId = i.medicineId,
            currentStock = i.currentStock,
            unit = i.unit,
            consumptionPerDose = i.consumptionPerDose,
            lowStockThreshold = i.lowStockThreshold,
            refillReminderEnabled = i.refillReminderEnabled,
            lastRefillDate = i.lastRefillDate
        )
    }
}
