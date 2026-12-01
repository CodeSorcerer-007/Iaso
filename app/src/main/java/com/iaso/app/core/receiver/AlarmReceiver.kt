package com.iaso.app.core.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.iaso.app.IasoApplication
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_DOSE_ALARM = "com.iaso.app.ACTION_DOSE_ALARM"
        const val EXTRA_DOSE_INSTANCE_ID = "EXTRA_DOSE_INSTANCE_ID"
        const val EXTRA_MEDICINE_ID = "EXTRA_MEDICINE_ID"
        const val EXTRA_MEDICINE_NAME = "EXTRA_MEDICINE_NAME"
        const val EXTRA_DOSE_TEXT = "EXTRA_DOSE_TEXT"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_DOSE_ALARM) return

        val doseInstanceId = intent.getStringExtra(EXTRA_DOSE_INSTANCE_ID) ?: return
        val medicineName = intent.getStringExtra(EXTRA_MEDICINE_NAME) ?: "Medicine"
        val doseText = intent.getStringExtra(EXTRA_DOSE_TEXT) ?: "Scheduled dose"

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as IasoApplication
                val instance = app.database.doseInstanceDao().getById(doseInstanceId)

                // Only alert if instance is still UPCOMING, DUE, or SNOOZED
                if (instance != null && (instance.state == DoseState.UPCOMING || instance.state == DoseState.DUE || instance.state == DoseState.SNOOZED)) {
                    // Update state to DUE
                    app.database.doseInstanceDao().update(instance.copy(state = DoseState.DUE))

                    val prefs = app.preferencesRepository.userPreferencesFlow.first()
                    val notificationHelper = NotificationHelper(context)
                    notificationHelper.showDoseReminder(
                        doseInstanceId = doseInstanceId,
                        medicineName = medicineName,
                        doseText = doseText,
                        lockScreenPrivacy = prefs.lockScreenPrivacyEnabled
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
