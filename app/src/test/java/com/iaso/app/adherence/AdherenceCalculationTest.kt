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
        assertThat(stats.completionPercentage).isEqualTo(75)
        assertThat(stats.completionFraction).isWithin(0.001f).of(0.75f)
    }

    @Test
    fun adherencePercentage_handlesZeroTotalWithoutFake100() {
        val stats = AdherenceStats(totalScheduled = 0)
        assertThat(stats.completionPercentage).isEqualTo(0)
        assertThat(stats.completionFraction).isWithin(0.001f).of(0f)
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
        assertThat(stats.completionFraction).isWithin(0.001f).of(1.0f)
    }
}
