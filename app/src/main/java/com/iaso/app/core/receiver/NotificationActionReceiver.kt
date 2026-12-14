package com.iaso.app.core.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.iaso.app.IasoApplication
import com.iaso.app.core.model.ActionSource
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.notifications.NotificationHelper
import com.iaso.app.core.util.HapticHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TAKEN = "com.iaso.app.ACTION_TAKEN"
        const val ACTION_SNOOZE = "com.iaso.app.ACTION_SNOOZE"
        const val ACTION_SKIP = "com.iaso.app.ACTION_SKIP"

        const val EXTRA_DOSE_INSTANCE_ID = "EXTRA_DOSE_INSTANCE_ID"
        const val EXTRA_NOTIFICATION_ID = "EXTRA_NOTIFICATION_ID"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val doseInstanceId = intent.getStringExtra(EXTRA_DOSE_INSTANCE_ID) ?: return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)

        val targetState = when (action) {
            ACTION_TAKEN -> DoseState.TAKEN
            ACTION_SNOOZE -> DoseState.SNOOZED
            ACTION_SKIP -> DoseState.SKIPPED
            else -> return
        }

        if (notificationId != -1) {
            NotificationHelper(context).cancelNotification(notificationId)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as IasoApplication
                val prefs = app.preferencesRepository.userPreferencesFlow.first()

                if (prefs.hapticsEnabled) {
                    if (targetState == DoseState.TAKEN) {
                        HapticHelper.vibrateDoseTaken(context)
                    } else {
                        HapticHelper.vibrateSoftTick(context)
                    }
                }

                app.repository.recordDoseAction(
                    doseInstanceId = doseInstanceId,
                    targetState = targetState,
                    source = ActionSource.NOTIFICATION,
                    snoozeMinutes = prefs.defaultSnoozeMinutes,
                    note = "Recorded from notification"
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
