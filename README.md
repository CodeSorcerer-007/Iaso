# Iaso — Native Android Medicine Routine & Reminder Manager

> **Iaso** (Named after the Greek goddess of recuperation from illness) is a production-quality, genuinely native Android application built in Kotlin with Jetpack Compose. It empowers users to reliably organize medications, receive exact-time reminders, log doses with an immutable audit trail, monitor inventory refills, and review adherence history—strictly offline-first with zero tracking.

---

## 1. Key Highlights & Principles

- **100% Native Kotlin & Jetpack Compose:** Declarative UI using Material 3, Unidirectional Data Flow (UDF), and Android Navigation Compose.
- **Offline-First & Privacy-Focused:** All medicine records, dosage histories, and schedules stay on your device in a Room database. No account creation, no analytics, no ads, no cloud telemetry.
- **Precision Scheduling Engine:** Uses Android's `AlarmManager.setExactAndAllowWhileIdle()` with deterministic instance generation and graceful inexact fallback if exact alarm permission is denied.
- **Deterministic Rolling Horizon:** Calculates and stores individual dose instances across a rolling 14-day window. Historical doses are immutable, ensuring tamper-proof audit trails.
- **Actionable Notifications with Lockscreen Privacy:** Directly record **Taken**, **Snooze (15m)**, or **Skip** from notifications. An optional privacy shield masks medication names and dosages on lockscreens.
- **Refills & Inventory Tracking:** Deducts stock **only** when doses are marked as Taken. Calculates estimated days remaining and warns when reaching a custom low-stock threshold.
- **Clinically Cautious Design:** Formatted as an honest, calm utility. Does not prescribe, diagnose, advise on missed dose doubling, or use gamified guilt streaks.

---

## 2. Architecture Overview

Iaso follows a clean layered Architecture:
```
app/src/main/java/com/iaso/app/
├── core/
│   ├── model/                  # Domain entities (Medicine, ScheduleRule, DoseInstance, Inventory, ActionRecord)
│   ├── database/               # Room Database, DAOs, Entities, Type Converters, and Migrations
│   ├── datastore/              # DataStore UserPreferencesRepository (Privacy, App Lock, Snooze)
│   ├── scheduler/              # Pure Kotlin DoseInstanceGenerator & AndroidAlarmScheduler
│   ├── notifications/          # NotificationChannels & Privacy-Aware NotificationHelper
│   ├── receiver/               # AlarmReceiver, NotificationActionReceiver, BootAndReconcileReceiver
│   ├── backup/                 # Versioned JSON BackupManager for export/restore & data erasure
│   └── designsystem/           # Material 3 Theme, Clinical Color Palette, StatusBadges
├── feature/
│   ├── today/                  # Today dashboard, timeline (Overdue, Due Now, Upcoming, Completed)
│   ├── medicines/              # CRUD, search, category filters, and plain-language schedule builder
│   ├── history/                # Adherence percentage with formula transparency & correction dialogs
│   ├── refills/                # Inventory supply overview, low-stock alerts, and refill logger
│   ├── diagnostics/            # Live verification of alarm permissions, next trigger time, & test notifications
│   ├── help/                   # Mandatory clinical caution statement, emergency guidance, & FAQ
│   └── settings/               # Privacy toggles, snooze durations, export/restore, & data wipe
└── ui/
    ├── navigation/             # Navigation Compose graph & Bottom Navigation Bar
    └── MainActivity.kt         # Single-activity host with edge-to-edge support
```

---

## 3. Prerequisites & Development Setup

- **Android Studio:** Ladybug / Meerkat / Koala or newer
- **JDK:** OpenJDK 21 (or Java 17 minimum)
- **Android SDK:** Platform 35 (`android-35`), Build-tools `35.0.0` (or `34.0.0+`)
- **Min SDK:** 26 (Android 8.0 Oreo) — Covers >95% of active Android devices with native `java.time` support
- **Target SDK:** 35 (Android 15)

---

## 4. Build & Test Commands

Run the following commands from the root project directory (`e:\Iaso`):

```bash
# 1. Run all automated unit tests
./gradlew testDebugUnitTest

# 2. Assemble Debug APK
./gradlew assembleDebug

# 3. Assemble Release APK
./gradlew assembleRelease

# 4. Install onto connected Android device or emulator
./gradlew installDebug
```

Built APK outputs:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release-unsigned.apk`

---

## 5. Automated Test Suite

Iaso includes comprehensive automated tests covering:
- **DoseInstanceGeneratorTest:** Fixed times daily, selected weekdays, every N hours, every N days, cycle courses (e.g. 21 days on, 7 days off), leap-year transitions (Feb 29), and pause periods.
- **ScheduleRuleTest:** Plain-language preview verification for user confirmation.
- **InventoryTest:** Stock deduction, low-stock threshold detection, and days remaining estimation.
- **AdherenceCalculationTest:** Accurate percentage calculation excluding cancelled instances.
- **BackupManagerTest:** Schema version 1 JSON export, validation, and restore.
