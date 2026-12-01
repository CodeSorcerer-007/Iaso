package com.iaso.app.core.repository

import androidx.room.withTransaction
import com.iaso.app.core.database.IasoDatabase
import com.iaso.app.core.database.entity.DoseActionRecordEntity
import com.iaso.app.core.database.entity.DoseInstanceEntity
import com.iaso.app.core.database.entity.InventoryEntity
import com.iaso.app.core.database.entity.MedicineEntity
import com.iaso.app.core.database.entity.ScheduleRuleEntity
import com.iaso.app.core.model.ActionSource
import com.iaso.app.core.model.DoseActionRecord
import com.iaso.app.core.model.DoseInstance
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.model.Inventory
import com.iaso.app.core.model.Medicine
import com.iaso.app.core.model.MedicineStatus
import com.iaso.app.core.model.ScheduleRule
import com.iaso.app.core.scheduler.AlarmScheduler
import com.iaso.app.core.scheduler.DoseInstanceGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

class IasoRepository(
    private val database: IasoDatabase,
    private val alarmScheduler: AlarmScheduler,
    private val instanceGenerator: DoseInstanceGenerator = DoseInstanceGenerator()
) {
    private val medicineDao = database.medicineDao()
    private val scheduleRuleDao = database.scheduleRuleDao()
    private val doseInstanceDao = database.doseInstanceDao()
    private val doseActionRecordDao = database.doseActionRecordDao()
    private val inventoryDao = database.inventoryDao()

    val allMedicinesFlow: Flow<List<Medicine>> = medicineDao.getAllFlow()
        .map { list -> list.map { it.toDomain() } }

    val activeMedicinesFlow: Flow<List<Medicine>> = medicineDao.getByStatusFlow(MedicineStatus.ACTIVE)
        .map { list -> list.map { it.toDomain() } }

    fun searchMedicinesFlow(query: String): Flow<List<Medicine>> = medicineDao.searchMedicinesFlow(query)
        .map { list -> list.map { it.toDomain() } }

    suspend fun getMedicineById(id: String): Medicine? = medicineDao.getById(id)?.toDomain()

    fun getRulesForMedicineFlow(medicineId: String): Flow<List<ScheduleRule>> =
        scheduleRuleDao.getRulesForMedicineFlow(medicineId).map { list -> list.map { it.toDomain() } }

    fun getInventoryFlow(medicineId: String): Flow<Inventory?> =
        inventoryDao.getByMedicineIdFlow(medicineId).map { it?.toDomain() }

    val allInventoryFlow: Flow<List<Inventory>> =
        inventoryDao.getAllFlow().map { list -> list.map { it.toDomain() } }

    val lowStockInventoryFlow: Flow<List<Inventory>> =
        inventoryDao.getLowStockFlow().map { list -> list.map { it.toDomain() } }

    fun getTodayDosesFlow(now: LocalDateTime = LocalDateTime.now()): Flow<List<DoseInstance>> {
        val startOfDay = now.toLocalDate().atStartOfDay()
        val endOfDay = now.toLocalDate().atTime(23, 59, 59)
        return doseInstanceDao.getInstancesBetweenFlow(startOfDay, endOfDay)
            .map { list -> list.map { it.toDomain() } }
    }

    fun getDosesBetweenFlow(start: LocalDateTime, end: LocalDateTime): Flow<List<DoseInstance>> =
        doseInstanceDao.getInstancesBetweenFlow(start, end).map { list -> list.map { it.toDomain() } }

    fun getHistoryForMedicineFlow(medicineId: String): Flow<List<DoseInstance>> =
        doseInstanceDao.getHistoryForMedicineFlow(medicineId).map { list -> list.map { it.toDomain() } }

    val allHistoryFlow: Flow<List<DoseInstance>> =
        doseInstanceDao.getAllHistoryFlow().map { list -> list.map { it.toDomain() } }

    fun getActionAuditFlow(): Flow<List<DoseActionRecord>> =
        doseActionRecordDao.getAllRecordsFlow().map { list -> list.map { it.toDomain() } }

    suspend fun getNextScheduledDose(from: LocalDateTime = LocalDateTime.now()): DoseInstance? =
        doseInstanceDao.getNextScheduledDose(from)?.toDomain()

    suspend fun addMedicineWithScheduleAndInventory(
        medicine: Medicine,
        rules: List<ScheduleRule>,
        initialInventory: Inventory? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ) {
        database.withTransaction {
            medicineDao.insert(MedicineEntity.fromDomain(medicine))
            scheduleRuleDao.insertAll(rules.map { ScheduleRuleEntity.fromDomain(it) })
            if (initialInventory != null) {
                inventoryDao.insertOrUpdate(InventoryEntity.fromDomain(initialInventory))
            }

            // Generate rolling horizon instances (14 days)
            val now = LocalDateTime.now()
            val generatedInstances = mutableListOf<DoseInstance>()
            for (rule in rules) {
                generatedInstances.addAll(
                    instanceGenerator.generateInstancesForRule(
                        medicine = medicine,
                        rule = rule,
                        fromDateTime = now,
                        toDateTime = now.plusDays(14),
                        zoneId = zoneId
                    )
                )
            }
            if (generatedInstances.isNotEmpty()) {
                doseInstanceDao.insertAll(generatedInstances.map { DoseInstanceEntity.fromDomain(it) })
            }
        }

        // Schedule alarms for upcoming doses
        rescheduleNextAlarms()
    }

    suspend fun updateMedicine(medicine: Medicine) {
        database.withTransaction {
            val existing = medicineDao.getById(medicine.id) ?: return@withTransaction
            medicineDao.update(MedicineEntity.fromDomain(medicine.copy(updatedAt = Instant.now())))
        }
    }

    suspend fun pauseMedicine(medicineId: String) {
        database.withTransaction {
            val med = medicineDao.getById(medicineId) ?: return@withTransaction
            medicineDao.update(med.copy(status = MedicineStatus.PAUSED, updatedAt = Instant.now()))
            // Cancel upcoming future doses
            doseInstanceDao.deleteFutureUpcomingForMedicine(medicineId, LocalDateTime.now())
        }
        rescheduleNextAlarms()
    }

    suspend fun resumeMedicine(medicineId: String, zoneId: ZoneId = ZoneId.systemDefault()) {
        database.withTransaction {
            val med = medicineDao.getById(medicineId) ?: return@withTransaction
            medicineDao.update(med.copy(status = MedicineStatus.ACTIVE, updatedAt = Instant.now()))
            val rules = scheduleRuleDao.getRulesForMedicine(medicineId).map { it.toDomain() }
            val now = LocalDateTime.now()
            val newInstances = mutableListOf<DoseInstance>()
            for (rule in rules) {
                newInstances.addAll(
                    instanceGenerator.generateInstancesForRule(
                        medicine = med.toDomain(),
                        rule = rule,
                        fromDateTime = now,
                        toDateTime = now.plusDays(14),
                        zoneId = zoneId
                    )
                )
            }
            if (newInstances.isNotEmpty()) {
                doseInstanceDao.insertAll(newInstances.map { DoseInstanceEntity.fromDomain(it) })
            }
        }
        rescheduleNextAlarms()
    }

    suspend fun deleteMedicine(medicineId: String) {
        database.withTransaction {
            doseInstanceDao.deleteFutureUpcomingForMedicine(medicineId, LocalDateTime.now())
            medicineDao.deleteById(medicineId) // Cascades to rules, instances, inventory
        }
        rescheduleNextAlarms()
    }

    suspend fun recordDoseAction(
        doseInstanceId: String,
        targetState: DoseState,
        source: ActionSource,
        snoozeMinutes: Int = 15,
        note: String? = null,
        correctionReason: String? = null
    ) {
        database.withTransaction {
            val instanceEntity = doseInstanceDao.getById(doseInstanceId) ?: return@withTransaction
            val previousState = instanceEntity.state

            // Guard against invalid transition if already processed identically
            if (previousState == targetState && targetState != DoseState.SNOOZED) return@withTransaction

            val nowInstant = Instant.now()
            val nowDateTime = LocalDateTime.now()
            val snoozeUntil = if (targetState == DoseState.SNOOZED) {
                nowDateTime.plusMinutes(snoozeMinutes.toLong())
            } else null

            // 1. Update Dose Instance
            val updatedInstance = instanceEntity.copy(
                state = targetState,
                actualActionTime = nowInstant,
                snoozeUntil = snoozeUntil,
                actionNote = note ?: instanceEntity.actionNote,
                actionSource = source,
                updatedAt = nowInstant
            )
            doseInstanceDao.update(updatedInstance)

            // 2. Audit Trail Record
            val auditRecord = DoseActionRecordEntity(
                id = UUID.randomUUID().toString(),
                doseInstanceId = doseInstanceId,
                medicineId = instanceEntity.medicineId,
                previousState = previousState,
                newState = targetState,
                actionTime = nowInstant,
                source = source,
                note = note,
                correctionReason = correctionReason,
                isCorrection = correctionReason != null
            )
            doseActionRecordDao.insert(auditRecord)

            // 3. Inventory Management (Rule 227: deduct ONLY on TAKEN)
            val inventory = inventoryDao.getByMedicineId(instanceEntity.medicineId)
            if (inventory != null) {
                if (targetState == DoseState.TAKEN && previousState != DoseState.TAKEN) {
                    val newStock = (inventory.currentStock - inventory.consumptionPerDose).coerceAtLeast(0.0)
                    inventoryDao.update(inventory.copy(currentStock = newStock))
                } else if (previousState == DoseState.TAKEN && targetState != DoseState.TAKEN) {
                    // Rollback inventory if correcting a previous mistaken TAKEN to Skipped/Missed
                    val newStock = inventory.currentStock + inventory.consumptionPerDose
                    inventoryDao.update(inventory.copy(currentStock = newStock))
                }
            }
        }

        // Reschedule alarms after state transition
        rescheduleNextAlarms()
    }

    suspend fun logAsNeededDose(
        medicineId: String,
        amount: Double,
        unit: String,
        actionTime: LocalDateTime = LocalDateTime.now(),
        note: String? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ) {
        database.withTransaction {
            val med = medicineDao.getById(medicineId) ?: return@withTransaction
            val instanceId = "prn_${medicineId}_${System.currentTimeMillis()}"
            val instance = DoseInstanceEntity(
                id = instanceId,
                medicineId = medicineId,
                scheduleRuleId = null,
                medicineName = med.name,
                doseText = "$amount $unit",
                scheduledDateTime = actionTime,
                zoneId = zoneId.id,
                state = DoseState.TAKEN,
                actualActionTime = Instant.now(),
                snoozeUntil = null,
                actionNote = note,
                actionSource = ActionSource.MANUAL_ENTRY,
                isManualEntry = true,
                createdAt = Instant.now(),
                updatedAt = Instant.now()
            )
            doseInstanceDao.insert(instance)

            // Audit
            doseActionRecordDao.insert(
                DoseActionRecordEntity(
                    id = UUID.randomUUID().toString(),
                    doseInstanceId = instanceId,
                    medicineId = medicineId,
                    previousState = null,
                    newState = DoseState.TAKEN,
                    actionTime = Instant.now(),
                    source = ActionSource.MANUAL_ENTRY,
                    note = note,
                    correctionReason = null,
                    isCorrection = false
                )
            )

            // Deduct inventory
            val inventory = inventoryDao.getByMedicineId(medicineId)
            if (inventory != null) {
                val newStock = (inventory.currentStock - amount).coerceAtLeast(0.0)
                inventoryDao.update(inventory.copy(currentStock = newStock))
            }
        }
    }

    suspend fun updateInventoryStock(medicineId: String, newStock: Double, lastRefillDate: LocalDate? = LocalDate.now()) {
        database.withTransaction {
            val inv = inventoryDao.getByMedicineId(medicineId)
            if (inv != null) {
                inventoryDao.update(inv.copy(currentStock = newStock, lastRefillDate = lastRefillDate))
            }
        }
    }

    suspend fun reconcileAlarmsAndInstances(now: LocalDateTime = LocalDateTime.now(), zoneId: ZoneId = ZoneId.systemDefault()) {
        database.withTransaction {
            // Mark overdue unrecorded doses older than 2 hours as MISSED
            val overdueCutoff = now.minusHours(2)
            val overdue = doseInstanceDao.getOverdueUnresolved(overdueCutoff)
            for (dose in overdue) {
                doseInstanceDao.update(dose.copy(state = DoseState.MISSED, updatedAt = Instant.now()))
                doseActionRecordDao.insert(
                    DoseActionRecordEntity(
                        id = UUID.randomUUID().toString(),
                        doseInstanceId = dose.id,
                        medicineId = dose.medicineId,
                        previousState = dose.state,
                        newState = DoseState.MISSED,
                        actionTime = Instant.now(),
                        source = ActionSource.AUTO_RECONCILE,
                        note = "Auto-reconciled as missed after overdue threshold",
                        correctionReason = null,
                        isCorrection = false
                    )
                )
            }

            // Replenish rolling window: ensure 14 days of instances ahead
            val activeMedicines = medicineDao.getAllSnapshot().filter { it.status == MedicineStatus.ACTIVE }
            for (med in activeMedicines) {
                val rules = scheduleRuleDao.getRulesForMedicine(med.id).map { it.toDomain() }
                for (rule in rules) {
                    val instances = instanceGenerator.generateInstancesForRule(
                        medicine = med.toDomain(),
                        rule = rule,
                        fromDateTime = now,
                        toDateTime = now.plusDays(14),
                        zoneId = zoneId
                    )
                    if (instances.isNotEmpty()) {
                        doseInstanceDao.insertAll(instances.map { DoseInstanceEntity.fromDomain(it) })
                    }
                }
            }
        }
        rescheduleNextAlarms()
    }

    private suspend fun rescheduleNextAlarms() {
        val now = LocalDateTime.now()
        // Get next upcoming doses within the next 24 hours
        val upcoming = doseInstanceDao.getDueOrUpcomingBefore(now.plusHours(24))
        alarmScheduler.scheduleAlarms(upcoming.map { it.toDomain() })
    }
}
