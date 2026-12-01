package com.iaso.app.inventory

import com.iaso.app.core.model.Inventory
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class InventoryTest {

    @Test
    fun lowStockThreshold_correctlyDetectsLowSupply() {
        val invLow = Inventory(
            medicineId = "med-1",
            currentStock = 4.0,
            consumptionPerDose = 1.0,
            lowStockThreshold = 5.0
        )
        assertThat(invLow.isLowStock).isTrue()

        val invSufficient = Inventory(
            medicineId = "med-1",
            currentStock = 20.0,
            consumptionPerDose = 1.0,
            lowStockThreshold = 5.0
        )
        assertThat(invSufficient.isLowStock).isFalse()
    }

    @Test
    fun calculateDaysRemaining_returnsAccurateEstimate() {
        val inv = Inventory(
            medicineId = "med-2",
            currentStock = 30.0,
            consumptionPerDose = 1.0,
            lowStockThreshold = 5.0
        )

        // 2 doses daily = 30 / (2 * 1) = 15 days
        val days = inv.calculateDaysRemaining(dailyScheduledDoses = 2.0)
        assertThat(days).isEqualTo(15)
    }

    @Test
    fun calculateDaysRemaining_returnsNullOnZeroDoses() {
        val inv = Inventory(
            medicineId = "med-3",
            currentStock = 10.0,
            consumptionPerDose = 1.0
        )

        val days = inv.calculateDaysRemaining(dailyScheduledDoses = 0.0)
        assertThat(days).isNull()
    }
}
