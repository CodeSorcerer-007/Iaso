package com.iaso.app.backup

import com.iaso.app.core.backup.BackupActionRecord
import com.iaso.app.core.backup.BackupInventory
import com.iaso.app.core.backup.BackupMedicine
import com.iaso.app.core.backup.BackupPayload
import com.iaso.app.core.backup.BackupScheduleRule
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Test

class BackupSerializationTest {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    @Test
    fun backupPayload_serializesAndDeserializesAccurately() {
        val payload = BackupPayload(
            version = 1,
            exportedAtEpochMillis = 1700000000000L,
            app = "Iaso",
            medicines = listOf(
                BackupMedicine(
                    id = "med-test-1",
                    name = "Metformin",
                    genericName = "Metformin Hydrochloride",
                    category = "TABLET",
                    strength = "850 mg",
                    dosageFormAndRoute = "Oral tablet",
                    defaultDoseAmount = 1.0,
                    doseUnit = "tablet",
                    instructions = "Take with dinner",
                    status = "ACTIVE"
                )
            ),
            scheduleRules = listOf(
                BackupScheduleRule(
                    id = "rule-1",
                    medicineId = "med-test-1",
                    type = "SPECIFIC_DATES",
                    timesOfDay = listOf("08:30"),
                    daysOfWeek = emptyList(),
                    specificDates = listOf("2026-12-20", "2026-12-25"),
                    cycleDaysOn = 21,
                    cycleDaysOff = 7,
                    startDate = "2026-12-14",
                    dosageAmount = 1.0,
                    doseUnit = "tablet"
                )
            ),
            doseInstances = emptyList(),
            actionRecords = listOf(
                BackupActionRecord(
                    id = "act-1",
                    doseInstanceId = "dose-1",
                    medicineId = "med-test-1",
                    previousState = "UPCOMING",
                    newState = "TAKEN",
                    actionTimeEpochMillis = 1700000005000L,
                    source = "APP",
                    correctionReason = "Took earlier",
                    isCorrection = true
                )
            ),
            inventory = listOf(
                BackupInventory(
                    medicineId = "med-test-1",
                    currentStock = 28.0,
                    unit = "tablet",
                    consumptionPerDose = 1.0,
                    lowStockThreshold = 5.0,
                    refillReminderEnabled = true,
                    lastRefillDate = "2026-12-01"
                )
            )
        )

        val encoded = json.encodeToString(payload)
        assertThat(encoded).contains("Metformin")
        assertThat(encoded).contains("2026-12-20")

        val decoded = json.decodeFromString<BackupPayload>(encoded)
        assertThat(decoded.version).isEqualTo(1)
        assertThat(decoded.medicines).hasSize(1)
        assertThat(decoded.medicines[0].name).isEqualTo("Metformin")
        assertThat(decoded.medicines[0].strength).isEqualTo("850 mg")
        assertThat(decoded.scheduleRules[0].specificDates).containsExactly("2026-12-20", "2026-12-25")
        assertThat(decoded.actionRecords[0].isCorrection).isTrue()
        assertThat(decoded.inventory[0].lastRefillDate).isEqualTo("2026-12-01")
    }
}
