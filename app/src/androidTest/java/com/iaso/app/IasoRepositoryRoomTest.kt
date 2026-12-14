package com.iaso.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.iaso.app.core.backup.BackupManager
import com.iaso.app.core.database.IasoDatabase
import com.iaso.app.core.model.ActionSource
import com.iaso.app.core.model.DoseInstance
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.model.Inventory
import com.iaso.app.core.model.Medicine
import com.iaso.app.core.model.MedicineCategory
import com.iaso.app.core.model.MedicineStatus
import com.iaso.app.core.model.ScheduleRule
import com.iaso.app.core.model.ScheduleType
import com.iaso.app.core.repository.IasoRepository
import com.iaso.app.core.scheduler.AlarmDiagnosticStatus
import com.iaso.app.core.scheduler.AlarmScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class IasoRepositoryRoomTest {

    private class FakeAlarmScheduler : AlarmScheduler {
        val scheduled = mutableListOf<DoseInstance>()
        val cancelledIds = mutableListOf<String>()

        override fun scheduleAlarm(instance: DoseInstance) {
            scheduled.add(instance)
        }

        override fun scheduleAlarms(instances: List<DoseInstance>) {
            scheduled.clear()
            scheduled.addAll(instances)
        }

        override fun cancelAlarm(instanceId: String) {
            cancelledIds.add(instanceId)
            scheduled.removeAll { it.id == instanceId }
        }

        override fun cancelAlarms(instanceIds: List<String>) {
            cancelledIds.addAll(instanceIds)
            scheduled.removeAll { it.id in instanceIds }
        }

        override fun canScheduleExactAlarms(): Boolean = true

        override fun getDiagnosticStatus(): AlarmDiagnosticStatus = AlarmDiagnosticStatus(
            canScheduleExactAlarms = true,
            isExactAlarmSupported = true,
            lastScheduledCount = scheduled.size,
            nextAlarmEpochMillis = null,
            nextAlarmInstanceId = scheduled.firstOrNull()?.id
        )
    }

    private lateinit var database: IasoDatabase
    private lateinit var scheduler: FakeAlarmScheduler
    private var lowStockEvents = mutableListOf<Pair<String, Double>>()
    private lateinit var repository: IasoRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, IasoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        scheduler = FakeAlarmScheduler()
        lowStockEvents = mutableListOf()
        repository = IasoRepository(
            database = database,
            alarmScheduler = scheduler,
            onLowStockAlert = { med, inv ->
                lowStockEvents.add(med.id to inv.currentStock)
            }
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun pauseAndEraseCancelActiveAlarms_andTakingLowStockTriggersRefillAlert() = runBlocking {
        val med = Medicine(
            id = "med-1",
            name = "Aspirin",
            category = MedicineCategory.TABLET,
            strength = "100 mg",
            defaultDoseAmount = 1.0,
            doseUnit = "tablet"
        )
        val futureDt = LocalDateTime.now().plusHours(1).withSecond(0).withNano(0)
        val rule = ScheduleRule(
            id = "rule-1",
            medicineId = med.id,
            type = ScheduleType.FIXED_TIMES,
            timesOfDay = listOf(futureDt.toLocalTime()),
            startDate = futureDt.toLocalDate()
        )
        val inventory = Inventory(
            medicineId = med.id,
            currentStock = 6.0,
            unit = "tablet",
            consumptionPerDose = 1.0,
            lowStockThreshold = 5.0
        )

        repository.addMedicineWithScheduleAndInventory(med, listOf(rule), inventory)

        assertTrue(scheduler.scheduled.isNotEmpty())
        val upcomingId = scheduler.scheduled.first().id

        val historyBefore = repository.allHistoryFlow.first()
        assertTrue(historyBefore.isEmpty())

        repository.recordDoseAction(upcomingId, DoseState.TAKEN, ActionSource.APP)
        assertTrue(scheduler.cancelledIds.contains(upcomingId))
        assertEquals(listOf("med-1" to 5.0), lowStockEvents)

        val historyAfter = repository.allHistoryFlow.first()
        assertTrue(historyAfter.any { it.id == upcomingId })

        val futureBeforePause = scheduler.scheduled.map { it.id }
        repository.pauseMedicine(med.id)
        val pausedMed = repository.getMedicineById(med.id)
        assertEquals(MedicineStatus.PAUSED, pausedMed?.status)
        assertTrue(scheduler.cancelledIds.containsAll(futureBeforePause))

        repository.resumeMedicine(med.id)
        val backupJson = BackupManager(database).exportToJson()
        val activeBeforeErase = scheduler.scheduled.map { it.id }
        assertTrue(activeBeforeErase.isNotEmpty())

        repository.clearAllLocalData()
        assertTrue(scheduler.cancelledIds.containsAll(activeBeforeErase))
        assertTrue(repository.allMedicinesFlow.first().isEmpty())

        val restoreResult = BackupManager(database).restoreFromJson(backupJson)
        assertTrue(restoreResult.isSuccess)
        assertEquals(1, restoreResult.getOrNull())
        assertTrue(repository.allHistoryFlow.first().any { it.id == upcomingId })
    }
}
