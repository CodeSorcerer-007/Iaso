package com.iaso.app.backup

import com.iaso.app.core.backup.BackupMedicine
import com.iaso.app.core.backup.BackupPayload
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Test

class BackupSerializationTest {

    private val json = Json { prettyPrint = true }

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
            scheduleRules = emptyList(),
            doseInstances = emptyList(),
            actionRecords = emptyList(),
            inventory = emptyList()
        )

        val encoded = json.encodeToString(payload)
        assertThat(encoded).contains("Metformin")
        assertThat(encoded).contains("TABLET")

        val decoded = json.decodeFromString<BackupPayload>(encoded)
        assertThat(decoded.version).isEqualTo(1)
        assertThat(decoded.medicines).hasSize(1)
        assertThat(decoded.medicines[0].name).isEqualTo("Metformin")
        assertThat(decoded.medicines[0].strength).isEqualTo("850 mg")
    }
}
