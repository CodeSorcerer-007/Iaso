package com.iaso.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.iaso.app.R
import com.iaso.app.core.receiver.NotificationActionReceiver
import com.iaso.app.ui.MainActivity

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_REMINDERS_ID = "channel_iaso_reminders"
        const val CHANNEL_REFILLS_ID = "channel_iaso_refills"
        const val CHANNEL_DIAGNOSTICS_ID = "channel_iaso_diagnostics"
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Reminders Channel (High Importance)
            val remindersChannel = NotificationChannel(
                CHANNEL_REMINDERS_ID,
                context.getString(R.string.notification_channel_reminders_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_reminders_desc)
                enableVibration(true)
                setShowBadge(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            }

            // Refills Channel (Default Importance)
            val refillsChannel = NotificationChannel(
                CHANNEL_REFILLS_ID,
                context.getString(R.string.notification_channel_refills_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_refills_desc)
                enableVibration(false)
            }

            // Diagnostics Channel (Default Importance)
            val diagnosticsChannel = NotificationChannel(
                CHANNEL_DIAGNOSTICS_ID,
                context.getString(R.string.notification_channel_diagnostics_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_diagnostics_desc)
            }

            notificationManager.createNotificationChannels(
                listOf(remindersChannel, refillsChannel, diagnosticsChannel)
            )
        }
    }

    fun showDoseReminder(
        doseInstanceId: String,
        medicineName: String,
        doseText: String,
        lockScreenPrivacy: Boolean = true
    ) {
        val notificationId = (doseInstanceId.hashCode() and 0x7FFFFFFF)

        // Open App Intent
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_DESTINATION", "today")
            putExtra("EXTRA_DOSE_INSTANCE_ID", doseInstanceId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action: Taken
        val takenIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_TAKEN
            putExtra(NotificationActionReceiver.EXTRA_DOSE_INSTANCE_ID, doseInstanceId)
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val takenPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 1,
            takenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action: Snooze
        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SNOOZE
            putExtra(NotificationActionReceiver.EXTRA_DOSE_INSTANCE_ID, doseInstanceId)
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action: Skip
        val skipIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SKIP
            putExtra(NotificationActionReceiver.EXTRA_DOSE_INSTANCE_ID, doseInstanceId)
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val skipPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 3,
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build Public (Lockscreen) Notification
        val publicNotification = NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.notification_privacy_title))
            .setContentText(context.getString(R.string.notification_privacy_text))
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .build()

        // Build Main Notification
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Time for $medicineName")
            .setContentText(doseText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentPendingIntent)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true)
            .setOngoing(false)
            .apply {
                if (lockScreenPrivacy) {
                    setPublicVersion(publicNotification)
                    setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                } else {
                    setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                }
            }
            .addAction(android.R.drawable.ic_menu_agenda, "Taken", takenPendingIntent)
            .addAction(android.R.drawable.ic_popup_reminder, "Snooze (15m)", snoozePendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Skip", skipPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked
        }
    }

    fun showTestNotification() {
        val testNotification = NotificationCompat.Builder(context, CHANNEL_DIAGNOSTICS_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Iaso Reminder Diagnostic Test")
            .setContentText("Alarms and notification delivery are functioning correctly.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(99999, testNotification)
        } catch (_: SecurityException) {}
    }

    fun cancelNotification(notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
