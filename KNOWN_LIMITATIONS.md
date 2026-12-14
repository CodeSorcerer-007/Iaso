# Known Limitations & Platform Boundary Document — Iaso

This document transparently describes Android platform constraints, storage boundaries, and clinical scope limits.

---

## 1. Android Force-Stop Limitation

- **Platform Constraint:** When a user opens **Android Settings > Apps > Iaso > Force Stop**, Android places the package in a stopped state and blocks all `BroadcastReceiver` and `AlarmManager` wakeups until the user manually launches the app again.
- **Iaso Behavior:** Iaso respects OS security boundaries. When reopened, `IasoApplication` immediately reconciles missed doses and re-registers alarms.

---

## 2. OEM Battery Optimization & Task Killers

- **Platform Constraint:** Aggressive background task killers on some OEM skins can defer exact alarms or background work after prolonged inactivity.
- **Iaso Behavior:** `DiagnosticsScreen` ("Reminder Health") inspects exact-alarm and battery-optimization state live on `ON_RESUME` and provides direct links into Android system settings.

---

## 3. Exact Alarm Permission Revocation on Android 12+

- **Platform Constraint:** On Android 12 (API 31+) users or system policy can revoke `SCHEDULE_EXACT_ALARM`.
- **Iaso Behavior:** `AndroidAlarmScheduler` checks `canScheduleExactAlarms()`, catches `SecurityException`, falls back to `setAndAllowWhileIdle()`, and surfaces the state in Reminder Health.

---

## 4. Local Storage Encryption Boundary

- **OS File-Based Encryption vs App-Level DB Encryption:** Iaso disables Android cloud/ADB OS backups (`android:allowBackup="false"`), isolates data in private app storage, hashes the optional App PIN Lock with salted `PBKDF2WithHmacSHA256`, and omits internet permissions. However, the Room SQLite database itself is not wrapped in a separate SQLCipher encryption layer and relies on Android's device-level file encryption when the phone is locked.

---

## 5. Clinical Scope Limitations

- **Personal Routine Tool:** Iaso is an offline medication routine and logbook utility, not a diagnostic tool, drug-interaction checker, or medical advisor. Users should consult their physician or pharmacist before changing doses and contact local emergency services (`112` / `911`) in urgent situations.
