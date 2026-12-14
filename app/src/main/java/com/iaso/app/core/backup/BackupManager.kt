package com.iaso.app.core.backup

import androidx.room.withTransaction
import com.iaso.app.core.database.IasoDatabase
import com.iaso.app.core.database.entity.DoseActionRecordEntity
import com.iaso.app.core.database.entity.DoseInstanceEntity
import com.iaso.app.core.database.entity.InventoryEntity
import com.iaso.app.core.database.entity.MedicineEntity
import com.iaso.app.core.database.entity.ScheduleRuleEntity
import com.iaso.app.core.model.ActionSource
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.model.MedicineCategory
import com.iaso.app.core.model.MedicineStatus
import com.iaso.app.core.model.ScheduleType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAtEpochMillis: Long = System.currentTimeMillis(),
    val app: String = "Iaso",
    val medicines: List<BackupMedicine>,
    val scheduleRules: List<BackupScheduleRule>,
    val doseInstances: List<BackupDoseInstance>,
    val actionRecords: List<BackupActionRecord>,
    val inventory: List<BackupInventory>
)

@Serializable
data class BackupMedicine(
    val id: String,
    val name: String,
    val genericName: String? = null,
    val category: String,
    val strength: String? = null,
    val dosageFormAndRoute: String? = null,
    val defaultDoseAmount: Double,
    val doseUnit: String,
    val instructions: String? = null,
    val status: String,
    val colorHex: String? = null,
    val prescribingClinician: String? = null,
    val pharmacy: String? = null,
    val prescriptionDate: String? = null,
    val notes: String? = null
)

@Serializable
data class BackupScheduleRule(
    val id: String,
    val medicineId: String,
    val type: String,
    val timesOfDay: List<String>,
    val daysOfWeek: List<String>,
    val intervalHours: Int? = null,
    val intervalDays: Int? = null,
    val specificDates: List<String> = emptyList(),
    val cycleDaysOn: Int? = null,
    val cycleDaysOff: Int? = null,
    val startDate: String,
    val endDate: String? = null,
    val dosageAmount: Double,
    val doseUnit: String,
    val pausedUntil: String? = null,
    val isActive: Boolean = true
)

@Serializable
data class BackupDoseInstance(
    val id: String,
    val medicineId: String,
    val scheduleRuleId: String? = null,
    val medicineName: String,
    val doseText: String,
    val scheduledDateTime: String,
    val zoneId: String,
    val state: String,
    val actualActionTimeEpochMillis: Long? = null,
    val snoozeUntil: String? = null,
    val actionNote: String? = null,
    val actionSource: String? = null,
    val isManualEntry: Boolean
)

@Serializable
data class BackupActionRecord(
    val id: String,
    val doseInstanceId: String,
    val medicineId: String,
    val previousState: String? = null,
    val newState: String,
    val actionTimeEpochMillis: Long,
    val source: String,
    val note: String? = null,
    val correctionReason: String? = null,
    val isCorrection: Boolean = false
)

@Serializable
data class BackupInventory(
    val medicineId: String,
    val currentStock: Double,
    val unit: String,
    val consumptionPerDose: Double,
    val lowStockThreshold: Double,
    val refillReminderEnabled: Boolean = true,
    val lastRefillDate: String? = null
)

class BackupManager(private val database: IasoDatabase) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportToJson(): String {
        val meds = database.medicineDao().getAllSnapshot().map {
            BackupMedicine(
                id = it.id,
                name = it.name,
                genericName = it.genericName,
                category = it.category.name,
                strength = it.strength,
                dosageFormAndRoute = it.dosageFormAndRoute,
                defaultDoseAmount = it.defaultDoseAmount,
                doseUnit = it.doseUnit,
                instructions = it.instructions,
                status = it.status.name,
                colorHex = it.colorHex,
                prescribingClinician = it.prescribingClinician,
                pharmacy = it.pharmacy,
                prescriptionDate = it.prescriptionDate?.toString(),
                notes = it.notes
            )
        }

        val rules = database.scheduleRuleDao().getAllSnapshot().map {
            BackupScheduleRule(
                id = it.id,
                medicineId = it.medicineId,
                type = it.type.name,
                timesOfDay = it.timesOfDay.map { t -> t.toString() },
                daysOfWeek = it.daysOfWeek.map { d -> d.name },
                intervalHours = it.intervalHours,
                intervalDays = it.intervalDays,
                specificDates = it.specificDates.map { d -> d.toString() },
                cycleDaysOn = it.cycleDaysOn,
                cycleDaysOff = it.cycleDaysOff,
                startDate = it.startDate.toString(),
                endDate = it.endDate?.toString(),
                dosageAmount = it.dosageAmount,
                doseUnit = it.doseUnit,
                pausedUntil = it.pausedUntil?.toString(),
                isActive = it.isActive
            )
        }

        val instances = database.doseInstanceDao().getAllSnapshot().map {
            BackupDoseInstance(
                id = it.id,
                medicineId = it.medicineId,
                scheduleRuleId = it.scheduleRuleId,
                medicineName = it.medicineName,
                doseText = it.doseText,
                scheduledDateTime = it.scheduledDateTime.toString(),
                zoneId = it.zoneId,
                state = it.state.name,
                actualActionTimeEpochMillis = it.actualActionTime?.toEpochMilli(),
                snoozeUntil = it.snoozeUntil?.toString(),
                actionNote = it.actionNote,
                actionSource = it.actionSource?.name,
                isManualEntry = it.isManualEntry
            )
        }

        val actions = database.doseActionRecordDao().getAllSnapshot().map {
            BackupActionRecord(
                id = it.id,
                doseInstanceId = it.doseInstanceId,
                medicineId = it.medicineId,
                previousState = it.previousState?.name,
                newState = it.newState.name,
                actionTimeEpochMillis = it.actionTime.toEpochMilli(),
                source = it.source.name,
                note = it.note,
                correctionReason = it.correctionReason,
                isCorrection = it.isCorrection
            )
        }

        val inventory = database.inventoryDao().getAllSnapshot().map {
            BackupInventory(
                medicineId = it.medicineId,
                currentStock = it.currentStock,
                unit = it.unit,
                consumptionPerDose = it.consumptionPerDose,
                lowStockThreshold = it.lowStockThreshold,
                refillReminderEnabled = it.refillReminderEnabled,
                lastRefillDate = it.lastRefillDate?.toString()
            )
        }

        val payload = BackupPayload(
            medicines = meds,
            scheduleRules = rules,
            doseInstances = instances,
            actionRecords = actions,
            inventory = inventory
        )

        return json.encodeToString(payload)
    }

    suspend fun restoreFromJson(jsonString: String): Result<Int> {
        return runCatching {
            val payload = json.decodeFromString<BackupPayload>(jsonString)
            if (payload.version > 1) {
                error("Unsupported backup schema version: ${payload.version}")
            }

            database.withTransaction {
                for (m in payload.medicines) {
                    val medEntity = MedicineEntity(
                        id = m.id,
                        name = m.name,
                        genericName = m.genericName,
                        category = runCatching { MedicineCategory.valueOf(m.category) }.getOrDefault(MedicineCategory.OTHER),
                        strength = m.strength,
                        dosageFormAndRoute = m.dosageFormAndRoute,
                        defaultDoseAmount = m.defaultDoseAmount,
                        doseUnit = m.doseUnit,
                        instructions = m.instructions,
                        status = runCatching { MedicineStatus.valueOf(m.status) }.getOrDefault(MedicineStatus.ACTIVE),
                        colorHex = m.colorHex,
                        prescribingClinician = m.prescribingClinician,
                        pharmacy = m.pharmacy,
                        prescriptionDate = m.prescriptionDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                        notes = m.notes,
                        createdAt = Instant.now(),
                        updatedAt = Instant.now()
                    )
                    database.medicineDao().insert(medEntity)
                }

                for (r in payload.scheduleRules) {
                    val ruleEntity = ScheduleRuleEntity(
                        id = r.id,
                        medicineId = r.medicineId,
                        type = runCatching { ScheduleType.valueOf(r.type) }.getOrDefault(ScheduleType.FIXED_TIMES),
                        timesOfDay = r.timesOfDay.mapNotNull { runCatching { LocalTime.parse(it) }.getOrNull() },
                        daysOfWeek = r.daysOfWeek.mapNotNull { runCatching { DayOfWeek.valueOf(it) }.getOrNull() }.toSet(),
                        intervalHours = r.intervalHours,
                        intervalDays = r.intervalDays,
                        specificDates = r.specificDates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() },
                        cycleDaysOn = r.cycleDaysOn,
                        cycleDaysOff = r.cycleDaysOff,
                        startDate = runCatching { LocalDate.parse(r.startDate) }.getOrDefault(LocalDate.now()),
                        endDate = r.endDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                        dosageAmount = r.dosageAmount,
                        doseUnit = r.doseUnit,
                        pausedUntil = r.pausedUntil?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                        isActive = r.isActive,
                        createdAt = Instant.now()
                    )
                    database.scheduleRuleDao().insert(ruleEntity)
                }

                for (d in payload.doseInstances) {
                    val instEntity = DoseInstanceEntity(
                        id = d.id,
                        medicineId = d.medicineId,
                        scheduleRuleId = d.scheduleRuleId,
                        medicineName = d.medicineName,
                        doseText = d.doseText,
                        scheduledDateTime = runCatching { LocalDateTime.parse(d.scheduledDateTime) }.getOrDefault(LocalDateTime.now()),
                        zoneId = d.zoneId,
                        state = runCatching { DoseState.valueOf(d.state) }.getOrDefault(DoseState.UPCOMING),
                        actualActionTime = d.actualActionTimeEpochMillis?.let { Instant.ofEpochMilli(it) },
                        snoozeUntil = d.snoozeUntil?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() },
                        actionNote = d.actionNote,
                        actionSource = d.actionSource?.let { runCatching { ActionSource.valueOf(it) }.getOrNull() },
                        isManualEntry = d.isManualEntry,
                        createdAt = Instant.now(),
                        updatedAt = Instant.now()
                    )
                    database.doseInstanceDao().insert(instEntity)
                }

                for (a in payload.actionRecords) {
                    val recordEntity = DoseActionRecordEntity(
                        id = a.id,
                        doseInstanceId = a.doseInstanceId,
                        medicineId = a.medicineId,
                        previousState = a.previousState?.let { runCatching { DoseState.valueOf(it) }.getOrNull() },
                        newState = runCatching { DoseState.valueOf(a.newState) }.getOrDefault(DoseState.UPCOMING),
                        actionTime = Instant.ofEpochMilli(a.actionTimeEpochMillis),
                        source = runCatching { ActionSource.valueOf(a.source) }.getOrDefault(ActionSource.MANUAL_ENTRY),
                        note = a.note,
                        correctionReason = a.correctionReason,
                        isCorrection = a.isCorrection || a.correctionReason != null
                    )
                    database.doseActionRecordDao().insert(recordEntity)
                }

                for (inv in payload.inventory) {
                    val invEntity = InventoryEntity(
                        medicineId = inv.medicineId,
                        currentStock = inv.currentStock,
                        unit = inv.unit,
                        consumptionPerDose = inv.consumptionPerDose,
                        lowStockThreshold = inv.lowStockThreshold,
                        refillReminderEnabled = inv.refillReminderEnabled,
                        lastRefillDate = inv.lastRefillDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    )
                    database.inventoryDao().insertOrUpdate(invEntity)
                }
            }

            payload.medicines.size
        }
    }

    suspend fun clearAllData() {
        database.withTransaction {
            database.clearAllTables()
        }
    }
}
