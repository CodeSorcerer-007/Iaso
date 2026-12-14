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
import java.time.Instant
import java.time.LocalTime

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

                if (instance != null && (instance.state == DoseState.UPCOMING || instance.state == DoseState.DUE || instance.state == DoseState.SNOOZED)) {
                    app.database.doseInstanceDao().update(
                        instance.copy(
                            state = DoseState.DUE,
                            snoozeUntil = null,
                            updatedAt = Instant.now()
                        )
                    )

                    val prefs = app.preferencesRepository.userPreferencesFlow.first()
                    val isQuietNow = if (prefs.quietHoursEnabled) {
                        isWithinQuietHours(LocalTime.now(), prefs.quietHoursStart, prefs.quietHoursEnd)
                    } else false

                    NotificationHelper(context).showDoseReminder(
                        doseInstanceId = doseInstanceId,
                        medicineName = medicineName,
                        doseText = doseText,
                        lockScreenPrivacy = prefs.lockScreenPrivacyEnabled,
                        snoozeMinutes = prefs.defaultSnoozeMinutes,
                        silent = isQuietNow
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun isWithinQuietHours(now: LocalTime, start: LocalTime, end: LocalTime): Boolean {
        return if (start <= end) {
            !now.isBefore(start) && now.isBefore(end)
        } else {
            !now.isBefore(start) || now.isBefore(end)
        }
    }
}
