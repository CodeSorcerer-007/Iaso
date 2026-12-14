# Iaso — Native Android Medicine Routine & Reminder Manager

> **Iaso** (named after the Greek goddess of recuperation from illness) is a calm, offline-first Android medicine reminder and adherence tracker built in Kotlin and Jetpack Compose for everyday non-technical users.

---

## 1. Key Highlights & Design Principles

- **Swiss-Minimalist Clarity & Helvetica Typography:** Built with a high-contrast Light & Dark design system (`IasoTheme`, `dynamicColor` disabled for brand consistency), `1.dp` hairline borders, tabular numerals (`tnum`), and bundled Helvetica-metric-compatible sans-serif fonts (`res/font/helvetica_*.ttf` via SIL OFL Liberation Sans) across all typography roles.
- **Uncluttered Daily Routine ("Today" Hero Flow):** Highlights the immediate **Next Up** dose at the top with single-line non-wrapping actions (**Take / Take early**, configurable **Snooze**, **Skip**), distinct **Due now / Overdue / Snoozed / Later / Completed** groups, honest progress (`0 of 0` never shows a fake 100% bar), and adaptive `NavigationRail` in landscape/tablet layouts.
- **Precision Scheduling & Active Cancellation:** Uses `AlarmManager.setExactAndAllowWhileIdle()` across a 3-day upcoming alarm queue (capped at 50 active alarms) derived from a 14-day rolling Room horizon, with graceful inexact fallback and explicit `PendingIntent` cancellation on Dose Action, Pause, Edit, Delete, and Erase All Data.
- **Android OS Features:**
  - **Actionable Notifications & Lock-Screen Privacy:** **Taken**, dynamic **Snooze (`Xm`)**, and **Skip** notification actions, private lock-screen masking (`"Medicine Reminder"` / `"Open Iaso to view details."`), Quiet Hours silent delivery (`setSilent(true)` without losing reminders), and automatic Low-Stock refill notifications on `CHANNEL_REFILLS_ID`.
  - **Tactile Vibration Feedback (`HapticHelper`):** Native Android `VibratorManager` / `VibrationEffect` waveforms when marking doses taken, snoozing/skipping, entering PIN digits, or running live alert tests.
  - **App PIN Lock + Optional Biometric Unlock:** Real 4-digit PIN hashed with salted `PBKDF2WithHmacSHA256` (`AppLockCrypto`), enforced at cold start and app resume (preserved across configuration changes), with optional Android `BiometricPrompt` unlock on API 28+.
- **Complete Schedule & Supply Management:** Full Create and **Edit Medicine** flows, Material 3 `TimePicker` and `DatePicker` (including **Specific calendar dates**), smart category units, Refills & Stock dashboard, JSON file export/import (`CreateDocument` / `OpenDocument` + clipboard), and `android:allowBackup="false"`.

---

## 2. Architecture Overview

```text
app/src/main/java/com/iaso/app/
├── core/
│   ├── model/                  # Domain models (Medicine, ScheduleRule, DoseInstance, Inventory, DoseActionRecord)
│   ├── database/               # Room Database, DAOs, Entities, TypeConverters, and Migrations
│   ├── datastore/              # DataStore UserPreferencesRepository (Privacy, Salted PIN Hash, Snooze, 24h, Haptics, Quiet Hours)
│   ├── security/               # AppLockCrypto (salted PBKDF2WithHmacSHA256 PIN hashing & constant-time verify)
│   ├── scheduler/              # Pure Kotlin DoseInstanceGenerator & AndroidAlarmScheduler
│   ├── notifications/          # NotificationChannels & NotificationHelper (Reminders, Refills, Diagnostics)
│   ├── receiver/               # AlarmReceiver, NotificationActionReceiver, BootAndReconcileReceiver
│   ├── backup/                 # Complete versioned JSON BackupManager export/restore
│   ├── util/                   # HapticHelper (Android Vibrator/VibrationEffect) & Formatters
│   └── designsystem/           # Swiss Palette, Helvetica Type.kt, Light/Dark Theme, Accessible Components & PinPad
├── feature/
│   ├── onboarding/             # Single-screen value walkthrough & contextual Android 13+ permission trigger
│   ├── today/                  # Hero next-dose view, due/snoozed/later/completed timeline, low-stock banner
│   ├── medicines/              # MedicineListScreen, AddEditMedicineScreen (Create + Edit + Pickers), MedicineDetailScreen
│   ├── refills/                # RefillsScreen with schedule-aware days remaining & custom stock adjustments
│   ├── history/                # Recorded history timeline (excludes future upcoming doses) & accessible CorrectionDialog
│   ├── diagnostics/            # ON_RESUME auto-refreshing permission, exact alarm, battery & test alert screen
│   ├── help/                   # Honest local-storage privacy disclosure, reminder reliability tips & emergency info
│   └── settings/               # Snooze duration, 24h format, haptics, quiet hours, PIN/biometrics, JSON file backup, full wipe
└── ui/
    ├── lock/                   # AppLockScreen (portrait + landscape split PIN/Biometric lock overlay)
    ├── navigation/             # Single-Scaffold NavigationBar / NavigationRail + deep links
    └── MainActivity.kt         # Single-activity host with lock-on-resume & DataStore splash readiness
```

---

## 3. Prerequisites & Development Setup

- **Android Studio:** Ladybug / Meerkat / Koala or newer
- **JDK:** OpenJDK 17 or 21 recommended (`assembleRelease` full Lint analysis via AGP 8.7.2 requires JDK <= 21; building R8 release APKs on newer JDKs works with `-x lintVitalAnalyzeRelease`)
- **Android SDK:** Platform 35 (`android-35`), Min SDK 26 (Android 8.0), Target SDK 35 (Android 15)

---

## 4. Build & Test Commands

Run from the root project directory (`e:\Iaso`):

```bash
# 1. Run JVM unit tests
./gradlew testDebugUnitTest

# 2. Run Android instrumented & Compose UI tests on a connected device/emulator
./gradlew connectedDebugAndroidTest

# 3. Assemble & install Debug APK
./gradlew installDebug

# 4. Assemble R8-minified Release APK (pass -x lintVitalAnalyzeRelease if host JDK > 21)
./gradlew assembleRelease
```

Built APK outputs:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release-unsigned.apk`

---

## 5. Automated Test Suite

- **JVM Unit Tests (`app/src/test`, 22 tests across 6 suites):**
  - `DoseInstanceGeneratorTest` (9): Fixed times, selected weekdays, N hours, N days, on/off cycles, leap years, PRN, pauses, specific calendar dates.
  - `ScheduleRuleTest` (4): Plain-language schedule descriptions.
  - `InventoryTest` (3): Low-stock threshold detection and days-remaining estimation.
  - `AdherenceCalculationTest` (3): Completion ratio and zero-scheduled handling.
  - `BackupSerializationTest` (1): Complete schema v1 round-trip including specific dates, cycle days, action records, and refill fields.
  - `AppLockCryptoTest` (2): Salted PBKDF2 hashing randomness and constant-time verification.
- **Android Instrumented Tests (`app/src/androidTest`, 2 suites):**
  - `IasoRepositoryRoomTest`: In-memory Room integration verifying low-stock refill alert dispatch, history filtering of future instances, alarm cancellation on Pause/Erase All Data, and BackupManager round-trip.
  - `SwissUiComponentsTest`: Compose UI test verifying `AppLockScreen` rejects invalid PINs and unlocks on valid 4-digit PIN entry.
