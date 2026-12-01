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

    val repository: IasoRepository by lazy {
        IasoRepository(database, alarmScheduler)
    }

    val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(this)
    }

    override fun onCreate() {
        super.onCreate()
        // Ensure channels are created on startup
        notificationHelper

        // Reconcile pending instances and alarms safely on app launch
        applicationScope.launch {
            repository.reconcileAlarmsAndInstances()
        }
    }
}
