# Known Limitations & Platform Boundary Document — Iaso

In compliance with engineering integrity guidelines (Rule Section 2 & 13), this document transparently describes real-world Android platform constraints and how Iaso behaves under each condition.

---

## 1. Android Force-Stop Limitation

- **Platform Constraint:** When an Android user navigates to **System Settings > Apps > Iaso > Force Stop**, the Android OS places the application package in a stopped state. Android explicitly prevents any `BroadcastReceiver`, `AlarmManager` wake-up, or background work from triggering for stopped applications until the user manually taps the app icon in the launcher.
- **Iaso Behavior:** Iaso does not attempt to circumvent this core OS security boundary. When reopened, `IasoApplication` immediately reconciles missed alarms and catches up transparently.

---

## 2. OEM Battery Optimization & Task Killers

- **Platform Constraint:** Certain device manufacturers (including Xiaomi/MIUI, Samsung/OneUI, Huawei, and OnePlus) employ proprietary power-management services that can suppress exact alarms or kill background receivers if an app has not been actively opened for several days.
- **Iaso Behavior:** Iaso provides an in-app **Device Optimization Notice** in the Diagnostics screen that explains this behavior plainly and provides guidance for setting the app's battery usage to "Unrestricted" in Android system settings.

---

## 3. Exact Alarm Permission Revocation on Android 12+

- **Platform Constraint:** On Android 12 (API 31) and higher, users or system policies can revoke `SCHEDULE_EXACT_ALARM` permission at any time.
- **Iaso Behavior:** Iaso checks `canScheduleExactAlarms()` before each alarm registration. If revoked, Iaso automatically catches the `SecurityException`, logs the diagnostic warning, falls back to `setAndAllowWhileIdle()` (inexact window), and displays an alert in the Diagnostics screen with a direct link to Android settings.

---

## 4. Clinical Scope Limitations

- **Personal Record Tool:** Iaso is exclusively a routine reminder and adherence recorder. It does not contain an AI medical diagnostician, drug-interaction checker, or pregnancy/allergy validator.
- **Missed Dose Direction:** Iaso explicitly instructs users never to double doses and provides a direct emergency dialer button if an accidental crisis occurs.
