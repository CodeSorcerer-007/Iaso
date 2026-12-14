# Reminder Reliability Document — Iaso

## 1. Operating System Background Rules

Modern Android releases (API 26–35) enforce Doze mode, App Standby buckets, exact-alarm permissions, and OEM battery savers. Iaso handles alarm scheduling transparently within official Android APIs.

---

## 2. Alarm API Strategy

| Condition | API Call Used | Behavior |
|:---|:---|:---|
| Exact Alarms Granted (`SCHEDULE_EXACT_ALARM`) | `setExactAndAllowWhileIdle(RTC_WAKEUP, triggerMillis, pendingIntent)` | Fires at the scheduled minute even when the phone is in Doze mode. |
| Exact Alarms Denied or Revoked | `setAndAllowWhileIdle(RTC_WAKEUP, triggerMillis, pendingIntent)` | Best-effort wake up with inexact timing fallback, surfaced cleanly in Diagnostics. |

### Contextual Permission Handling
- Onboarding introduces reminder functionality and on Android 13+ (API 33+) offers an explicit **Allow Reminders** button instead of interrupting cold launch with an unprompted OS dialog.
- **Reminder Health** (`DiagnosticsScreen`) re-evaluates notification permission, `canScheduleExactAlarms()`, and battery optimization status live on `ON_RESUME`.

### Quiet Hours & Tactile Alerts
- **Haptic Waveforms:** High-priority reminders configure channel vibration (`CHANNEL_REMINDERS_ID`), and in-app actions trigger tactile `VibrationEffect` patterns via `HapticHelper` (toggleable in Settings).
- **Quiet Hours:** When Quiet Hours are active (`quietHoursStart..quietHoursEnd`, supporting overnight ranges), reminders still deliver reliably to the notification shade with `setSilent(true)` (suppressing sound/vibration without silently dropping doses).

---

## 3. System Event Reconciliations & Cancellation

`BootAndReconcileReceiver` listens for `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, and `TIMEZONE_CHANGED` to reconcile missed windows and re-register active alarms.

Iaso also cancels stale `PendingIntent`s explicitly via `AlarmScheduler.cancelAlarms(...)` whenever:
- A dose is marked **Taken** or **Skipped**
- A medicine schedule is **Paused**, **Edited**, or **Deleted**
- A dose exceeds the 2-hour overdue reconciliation window (`MISSED`)
- The user runs **Erase All Local Data**

---

## 4. Bounded Rolling Horizon Scheduling

1. Schedule rules expand deterministically across a **14-day rolling horizon** in Room.
2. Upcoming `UPCOMING`, `DUE`, and `SNOOZED` doses within the next **3 days (up to 50 alarms)** are queued in `AlarmManager` using either `snoozeUntil` or `scheduledDateTime`.
3. Every dose action, refill, resume, and app start replenishes the queue cleanly without duplicate alarms.
