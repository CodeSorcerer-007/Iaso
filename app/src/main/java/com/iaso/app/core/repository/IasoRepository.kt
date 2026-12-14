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
import com.iaso.app.core.util.Formatters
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
    private val instanceGenerator: DoseInstanceGenerator = DoseInstanceGenerator(),
    private val onLowStockAlert: ((Medicine, Inventory) -> Unit)? = null
) {
    private val medicineDao = database.medicineDao()
    private val scheduleRuleDao = database.scheduleRuleDao()
    private val doseInstanceDao = database.doseInstanceDao()
    private val doseActionRecordDao = database.doseActionRecordDao()
    private val inventoryDao = database.inventoryDao()

    val allMedicinesFlow: Flow<List<Medicine>> = medicineDao.getAllFlow()
        .map { list -> list.map { it.toDomain() } }

    val allRulesFlow: Flow<List<ScheduleRule>> = scheduleRuleDao.getAllFlow()
        .map { list -> list.map { it.toDomain() } }

    val activeMedicinesFlow: Flow<List<Medicine>> = medicineDao.getByStatusFlow(MedicineStatus.ACTIVE)
        .map { list -> list.map { it.toDomain() } }

    fun searchMedicinesFlow(query: String): Flow<List<Medicine>> = medicineDao.searchMedicinesFlow(query)
        .map { list -> list.map { it.toDomain() } }

    suspend fun getMedicineById(id: String): Medicine? = medicineDao.getById(id)?.toDomain()

    suspend fun getRulesForMedicine(medicineId: String): List<ScheduleRule> =
        scheduleRuleDao.getRulesForMedicine(medicineId).map { it.toDomain() }

    fun getRulesForMedicineFlow(medicineId: String): Flow<List<ScheduleRule>> =
        scheduleRuleDao.getRulesForMedicineFlow(medicineId).map { list -> list.map { it.toDomain() } }

    suspend fun getInventory(medicineId: String): Inventory? =
        inventoryDao.getByMedicineId(medicineId)?.toDomain()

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
        doseInstanceDao.getHistoryForMedicineFlow(medicineId, LocalDateTime.now())
            .map { list -> list.map { it.toDomain() } }

    val allHistoryFlow: Flow<List<DoseInstance>> =
        doseInstanceDao.getAllHistoryFlow(LocalDateTime.now())
            .map { list -> list.map { it.toDomain() } }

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

        rescheduleNextAlarms()
    }

    suspend fun updateMedicineWithScheduleAndInventory(
        medicine: Medicine,
        rules: List<ScheduleRule>,
        inventory: Inventory?,
        zoneId: ZoneId = ZoneId.systemDefault()
    ) {
        var idsToCancel: List<String> = emptyList()
        val now = LocalDateTime.now()
        database.withTransaction {
            medicineDao.update(MedicineEntity.fromDomain(medicine.copy(updatedAt = Instant.now())))
            scheduleRuleDao.deleteByMedicineId(medicine.id)
            scheduleRuleDao.insertAll(rules.map { ScheduleRuleEntity.fromDomain(it) })

            if (inventory != null) {
                inventoryDao.insertOrUpdate(InventoryEntity.fromDomain(inventory))
            } else {
                inventoryDao.deleteByMedicineId(medicine.id)
            }

            idsToCancel = doseInstanceDao.getFutureActiveIdsForMedicine(medicine.id, now)
            doseInstanceDao.deleteFutureUpcomingForMedicine(medicine.id, now)

            if (medicine.status == MedicineStatus.ACTIVE) {
                val regenerated = mutableListOf<DoseInstance>()
                for (rule in rules) {
                    regenerated.addAll(
                        instanceGenerator.generateInstancesForRule(
                            medicine = medicine,
                            rule = rule,
                            fromDateTime = now,
                            toDateTime = now.plusDays(14),
                            zoneId = zoneId
                        )
                    )
                }
                if (regenerated.isNotEmpty()) {
                    doseInstanceDao.insertAll(regenerated.map { DoseInstanceEntity.fromDomain(it) })
                }
            }
        }

        if (idsToCancel.isNotEmpty()) {
            alarmScheduler.cancelAlarms(idsToCancel)
        }
        rescheduleNextAlarms()
    }

    suspend fun updateMedicine(medicine: Medicine) {
        database.withTransaction {
            medicineDao.getById(medicine.id) ?: return@withTransaction
            medicineDao.update(MedicineEntity.fromDomain(medicine.copy(updatedAt = Instant.now())))
        }
    }

    suspend fun pauseMedicine(medicineId: String) {
        var idsToCancel: List<String> = emptyList()
        val now = LocalDateTime.now()
        database.withTransaction {
            val med = medicineDao.getById(medicineId) ?: return@withTransaction
            medicineDao.update(med.copy(status = MedicineStatus.PAUSED, updatedAt = Instant.now()))
            idsToCancel = doseInstanceDao.getFutureActiveIdsForMedicine(medicineId, now)
            doseInstanceDao.deleteFutureUpcomingForMedicine(medicineId, now)
        }
        if (idsToCancel.isNotEmpty()) {
            alarmScheduler.cancelAlarms(idsToCancel)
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
        var idsToCancel: List<String> = emptyList()
        database.withTransaction {
            idsToCancel = doseInstanceDao.getActiveIdsForMedicine(medicineId)
            medicineDao.deleteById(medicineId)
        }
        if (idsToCancel.isNotEmpty()) {
            alarmScheduler.cancelAlarms(idsToCancel)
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
        var triggeredLowStock: Pair<Medicine, Inventory>? = null

        database.withTransaction {
            val instanceEntity = doseInstanceDao.getById(doseInstanceId) ?: return@withTransaction
            val previousState = instanceEntity.state

            if (previousState == targetState && targetState != DoseState.SNOOZED) return@withTransaction

            val nowInstant = Instant.now()
            val nowDateTime = LocalDateTime.now()
            val snoozeUntil = if (targetState == DoseState.SNOOZED) {
                nowDateTime.plusMinutes(snoozeMinutes.toLong())
            } else null

            val updatedInstance = instanceEntity.copy(
                state = targetState,
                actualActionTime = nowInstant,
                snoozeUntil = snoozeUntil,
                actionNote = note ?: instanceEntity.actionNote,
                actionSource = source,
                updatedAt = nowInstant
            )
            doseInstanceDao.update(updatedInstance)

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

            val inventory = inventoryDao.getByMedicineId(instanceEntity.medicineId)
            if (inventory != null) {
                if (targetState == DoseState.TAKEN && previousState != DoseState.TAKEN) {
                    val newStock = (inventory.currentStock - inventory.consumptionPerDose).coerceAtLeast(0.0)
                    val updatedInv = inventory.copy(currentStock = newStock)
                    inventoryDao.update(updatedInv)
                    if (updatedInv.refillReminderEnabled && newStock <= updatedInv.lowStockThreshold) {
                        val med = medicineDao.getById(instanceEntity.medicineId)?.toDomain()
                        if (med != null) {
                            triggeredLowStock = med to updatedInv.toDomain()
                        }
                    }
                } else if (previousState == DoseState.TAKEN && targetState != DoseState.TAKEN) {
                    val newStock = inventory.currentStock + inventory.consumptionPerDose
                    inventoryDao.update(inventory.copy(currentStock = newStock))
                }
            }
        }

        if (targetState != DoseState.SNOOZED) {
            alarmScheduler.cancelAlarm(doseInstanceId)
        }
        rescheduleNextAlarms()

        triggeredLowStock?.let { (med, inv) ->
            onLowStockAlert?.invoke(med, inv)
        }
    }

    suspend fun logAsNeededDose(
        medicineId: String,
        amount: Double,
        unit: String,
        actionTime: LocalDateTime = LocalDateTime.now(),
        note: String? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ) {
        var triggeredLowStock: Pair<Medicine, Inventory>? = null

        database.withTransaction {
            val med = medicineDao.getById(medicineId) ?: return@withTransaction
            val instanceId = "prn_${medicineId}_${System.currentTimeMillis()}"
            val doseDesc = Formatters.formatDoseDescription(amount, unit, med.strength)
            val nowInstant = Instant.now()
            val instance = DoseInstanceEntity(
                id = instanceId,
                medicineId = medicineId,
                scheduleRuleId = null,
                medicineName = med.name,
                doseText = doseDesc,
                scheduledDateTime = actionTime,
                zoneId = zoneId.id,
                state = DoseState.TAKEN,
                actualActionTime = nowInstant,
                snoozeUntil = null,
                actionNote = note,
                actionSource = ActionSource.MANUAL_ENTRY,
                isManualEntry = true,
                createdAt = nowInstant,
                updatedAt = nowInstant
            )
            doseInstanceDao.insert(instance)

            doseActionRecordDao.insert(
                DoseActionRecordEntity(
                    id = UUID.randomUUID().toString(),
                    doseInstanceId = instanceId,
                    medicineId = medicineId,
                    previousState = null,
                    newState = DoseState.TAKEN,
                    actionTime = nowInstant,
                    source = ActionSource.MANUAL_ENTRY,
                    note = note,
                    correctionReason = null,
                    isCorrection = false
                )
            )

            val inventory = inventoryDao.getByMedicineId(medicineId)
            if (inventory != null) {
                val newStock = (inventory.currentStock - amount).coerceAtLeast(0.0)
                val updatedInv = inventory.copy(currentStock = newStock)
                inventoryDao.update(updatedInv)
                if (updatedInv.refillReminderEnabled && newStock <= updatedInv.lowStockThreshold) {
                    triggeredLowStock = med.toDomain() to updatedInv.toDomain()
                }
            }
        }

        triggeredLowStock?.let { (med, inv) ->
            onLowStockAlert?.invoke(med, inv)
        }
    }

    suspend fun updateInventoryStock(medicineId: String, newStock: Double, lastRefillDate: LocalDate? = LocalDate.now()) {
        database.withTransaction {
            val inv = inventoryDao.getByMedicineId(medicineId)
            if (inv != null) {
                inventoryDao.update(inv.copy(currentStock = newStock.coerceAtLeast(0.0), lastRefillDate = lastRefillDate))
            }
        }
    }

    suspend fun reconcileAlarmsAndInstances(now: LocalDateTime = LocalDateTime.now(), zoneId: ZoneId = ZoneId.systemDefault()) {
        var expiredIds: List<String> = emptyList()
        database.withTransaction {
            val overdueCutoff = now.minusHours(2)
            val overdue = doseInstanceDao.getOverdueUnresolved(overdueCutoff)
            expiredIds = overdue.map { it.id }
            for (dose in overdue) {
                doseInstanceDao.update(
                    dose.copy(
                        state = DoseState.MISSED,
                        snoozeUntil = null,
                        updatedAt = Instant.now()
                    )
                )
                doseActionRecordDao.insert(
                    DoseActionRecordEntity(
                        id = UUID.randomUUID().toString(),
                        doseInstanceId = dose.id,
                        medicineId = dose.medicineId,
                        previousState = dose.state,
                        newState = DoseState.MISSED,
                        actionTime = Instant.now(),
                        source = ActionSource.AUTO_RECONCILE,
                        note = "Auto-marked missed after overdue window",
                        correctionReason = null,
                        isCorrection = false
                    )
                )
            }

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

        if (expiredIds.isNotEmpty()) {
            alarmScheduler.cancelAlarms(expiredIds)
        }
        rescheduleNextAlarms()
    }

    suspend fun clearAllLocalData() {
        val activeIds = doseInstanceDao.getAllActiveIds()
        database.withTransaction {
            database.clearAllTables()
        }
        if (activeIds.isNotEmpty()) {
            alarmScheduler.cancelAlarms(activeIds)
        }
        rescheduleNextAlarms()
    }

    suspend fun rescheduleNextAlarms() {
        val now = LocalDateTime.now()
        val upcoming = doseInstanceDao.getDueOrUpcomingBefore(now.plusDays(3)).take(50)
        alarmScheduler.scheduleAlarms(upcoming.map { it.toDomain() })
    }
}
