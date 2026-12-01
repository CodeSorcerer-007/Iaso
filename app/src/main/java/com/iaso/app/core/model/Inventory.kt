package com.iaso.app.core.model

import java.time.LocalDate

data class Inventory(
    val medicineId: String,
    val currentStock: Double,
    val unit: String = "tablets",
    val consumptionPerDose: Double = 1.0,
    val lowStockThreshold: Double = 5.0,
    val refillReminderEnabled: Boolean = true,
    val lastRefillDate: LocalDate? = null
) {
    val isLowStock: Boolean
        get() = currentStock <= lowStockThreshold

    fun calculateDaysRemaining(dailyScheduledDoses: Double): Int? {
        if (dailyScheduledDoses <= 0.0 || consumptionPerDose <= 0.0) return null
        val dailyConsumption = dailyScheduledDoses * consumptionPerDose
        return (currentStock / dailyConsumption).toInt()
    }
}
