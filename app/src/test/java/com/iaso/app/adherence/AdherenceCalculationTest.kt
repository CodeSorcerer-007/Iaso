package com.iaso.app.adherence

import com.iaso.app.feature.today.AdherenceStats
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AdherenceCalculationTest {

    @Test
    fun adherencePercentage_computesAccurateRatio() {
        val stats = AdherenceStats(
            totalScheduled = 4,
            takenCount = 3,
            skippedCount = 1,
            missedCount = 0
        )
        // 3 of 4 = 75%
        assertThat(stats.completionPercentage).isEqualTo(75)
    }

    @Test
    fun adherencePercentage_handlesZeroTotalGracefully() {
        val stats = AdherenceStats(totalScheduled = 0)
        assertThat(stats.completionPercentage).isEqualTo(100)
    }

    @Test
    fun adherencePercentage_allTakenGives100() {
        val stats = AdherenceStats(
            totalScheduled = 2,
            takenCount = 2,
            skippedCount = 0,
            missedCount = 0
        )
        assertThat(stats.completionPercentage).isEqualTo(100)
    }
}
