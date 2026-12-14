package com.iaso.app

import android.app.Application
import com.iaso.app.core.database.IasoDatabase
import com.iaso.app.core.datastore.UserPreferencesRepository
import com.iaso.app.core.notifications.NotificationHelper
import com.iaso.app.core.repository.IasoRepository
import com.iaso.app.core.scheduler.AndroidAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class IasoApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: IasoDatabase by lazy {
        IasoDatabase.getInstance(this)
    }

    val alarmScheduler: AndroidAlarmScheduler by lazy {
        AndroidAlarmScheduler(this)
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(this)
    }

    val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(this)
    }

    val repository: IasoRepository by lazy {
        IasoRepository(
            database = database,
            alarmScheduler = alarmScheduler,
            onLowStockAlert = { medicine, inventory ->
                applicationScope.launch {
                    val prefs = preferencesRepository.userPreferencesFlow.first()
                    notificationHelper.showLowStockRefillNotification(
                        medicineId = medicine.id,
                        medicineName = medicine.name,
                        remainingStock = inventory.currentStock,
                        unit = inventory.unit,
                        lockScreenPrivacy = prefs.lockScreenPrivacyEnabled
                    )
                }
            }
        )
    }

    override fun onCreate() {
        super.onCreate()
        notificationHelper

        applicationScope.launch {
            repository.reconcileAlarmsAndInstances()
        }
    }
}
