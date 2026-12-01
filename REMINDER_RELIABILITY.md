# Reminder Reliability Document — Iaso

## 1. Operating System Background Rules

Reminders in medical routine applications must be treated with engineering rigor. Modern Android operating systems (API 26 through 35) enforce aggressive background restrictions, Doze modes, app standby buckets, and OEM battery managers.

This document details how Iaso manages alarm delivery honestly and reliably.

---

## 2. Alarm API Strategy

Iaso utilizes `AlarmManager` with the following hierarchy:

| Condition | API Call Used | Behavior |
|:---|:---|:---|
| Exact Alarms Granted (`SCHEDULE_EXACT_ALARM`) | `setExactAndAllowWhileIdle(RTC_WAKEUP, triggerMillis, pendingIntent)` | Wakes the device from Doze mode at the precise minute specified. |
| Exact Alarms Denied or Revoked | `setAndAllowWhileIdle(RTC_WAKEUP, triggerMillis, pendingIntent)` | Best-effort wake up. Android may delay delivery by up to 10–15 minutes during deep Doze. Clearly communicated in Diagnostics. |

### Contextual Permission Handling

Iaso does **not** spam permission dialogs upon first launch.
- Onboarding introduces why reminders require notifications.
- When on Android 13+ (API 33+), `POST_NOTIFICATIONS` is requested contextually.
- On Android 12+ (API 31+), `AlarmManager.canScheduleExactAlarms()` is checked. If revoked, a deep link into Android settings is surfaced on the Diagnostics page.

---

## 3. System Event Reconciliations

Alarms registered with Android's `AlarmManager` are cleared by the operating system under specific lifecycle transitions:
- Device reboot
- Timezone changes (travel)
- Clock jumps (manual clock adjustment or Daylight Saving Time)
- Application package updates

### Solution: `BootAndReconcileReceiver`

Iaso declares a registered `BroadcastReceiver` listening for:
- `android.intent.action.BOOT_COMPLETED`
- `android.intent.action.MY_PACKAGE_REPLACED`
- `android.intent.action.TIME_SET`
- `android.intent.action.TIMEZONE_CHANGED`

When any of these events fire, `BootAndReconcileReceiver` wakes the app via `goAsync()`, loads the active schedule rules from Room, reconciles any instances that became overdue, and re-registers `AlarmManager` alarms for the next 24-hour window.

---

## 4. Bounded Rolling Horizon Scheduling

Iaso does **not** schedule thousands of alarms infinitely into the future:
1. Schedule rules generate instances across a **14-day rolling horizon**.
2. Only the immediate **24-hour upcoming window** has active OS alarms registered in `AlarmManager`.
3. Whenever a dose is taken, skipped, snoozed, or the app is opened, the queue is refreshed and replenished.

---

## 5. Known Limitations & OEM Battery Savers

- **Force-Stop Limitation:** If the user manually goes to Android System Settings and taps "Force Stop", Android disables all `BroadcastReceiver`s and alarms for that app until the user manually taps the app icon to open it again. No app can bypass this security boundary.
- **OEM Battery Killers:** Devices manufactured by Xiaomi (MIUI), Huawei, OnePlus (OxygenOS), and Samsung sometimes restrict apps from background alarms when unused for several days. Iaso includes neutral troubleshooting advice guiding users to set battery optimization to "Unrestricted" in system settings.
