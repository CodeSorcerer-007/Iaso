# Feature Completion Checklist — Iaso

This matrix maps core requirements to verified source implementations and automated tests.

| Priority | Requirement | Status | Implementation Detail | Automated Test Verification |
|:---|:---|:---:|:---|:---|
| **P0** | **Medicine Create & Edit CRUD** | ✅ Verified | `MedicineListScreen.kt`, `AddEditMedicineScreen.kt` (Create + Edit + Material 3 `TimePicker` & `DatePicker`), `MedicineDetailScreen.kt`, `IasoRepository.kt` | `DoseInstanceGeneratorTest`, `IasoRepositoryRoomTest` |
| **P0** | **All 7 Schedule Modes** | ✅ Verified | Fixed times, Selected weekdays, Every N hours/days, Course cycle, Specific calendar dates (`DatePickerDialog`), and As-needed PRN | `DoseInstanceGeneratorTest` (all modes incl. Feb 29 & specific dates) |
| **P0** | **Search, Filter & Plain Summaries** | ✅ Verified | `MedicineViewModel.kt` + `MedicineListScreen.kt` showing live rule summaries & stock per card | `ScheduleRuleTest`, ADB UI checks |
| **P0** | **Precision Reminders & Cancellation** | ✅ Verified | `AndroidAlarmScheduler.kt` (`setExactAndAllowWhileIdle` across 3-day / max-50 window + `cancelAlarms`) | `IasoRepositoryRoomTest`, `dumpsys alarm` ADB audit |
| **P0** | **Contextual Permissions & Onboarding** | ✅ Verified | Single-screen `OnboardingScreen.kt` + contextual `POST_NOTIFICATIONS` on API 33+; `DiagnosticsScreen.kt` `ON_RESUME` refresh | ADB cold launch & Diagnostics checks |
| **P0** | **Actionable Notifications & Channels** | ✅ Verified | `NotificationHelper.kt` (`Reminders`, `Refills`, `Diagnostics`), dynamic `Snooze (Xm)`, Lock-Screen privacy shield, Quiet Hours `setSilent(true)` | ADB `dumpsys notification` verification |
| **P0** | **Haptic & Vibration Feedback** | ✅ Verified | `HapticHelper.kt` using OS `VibratorManager` / `VibrationEffect` waveforms across Take, Snooze/Skip, PIN & Test Alert | Compiled + wired with user toggle |
| **P0** | **Today Hero Experience** | ✅ Verified | `TodayScreen.kt` & `TodayViewModel.kt`: Next Up Hero Card, non-wrapping pills, visible `Snoozed` items, honest `0/0` state, low-stock banner | `AdherenceCalculationTest`, ADB Light/Dark/1.3x/Landscape checks |
| **P0** | **Clean History & Audit Corrections** | ✅ Verified | `DoseInstanceDao` excludes future `UPCOMING`; `HistoryScreen.kt` filters by status/medicine with accessible `CorrectionDialog` | `IasoRepositoryRoomTest`, ADB UI checks |
| **P1** | **Refills & Low-Stock Alerts** | ✅ Verified | `RefillsScreen.kt` reachable from Today, Medicines, Detail, Settings; auto-notifies on `CHANNEL_REFILLS_ID` when crossing `<= threshold` | `InventoryTest`, `IasoRepositoryRoomTest`, ADB verified |
| **P1** | **App PIN Lock & Biometrics** | ✅ Verified | Salted `PBKDF2WithHmacSHA256` in `AppLockCrypto.kt`, `AppLockScreen.kt` (portrait & landscape), optional `BiometricPrompt` (API 28+) | `AppLockCryptoTest`, `SwissUiComponentsTest`, ADB + DataStore verified |
| **P1** | **Portable Backup & Complete Erase** | ✅ Verified | `BackupManager.kt` JSON file (`CreateDocument`/`OpenDocument`) + clipboard export/import incl. rules/actions/inventory; full alarm wipe | `BackupSerializationTest`, `IasoRepositoryRoomTest`, ADB verified |
| **P1** | **Botanical Brand & Documentation** | ✅ Verified | Adaptive + monochrome launcher icons (`ic_launcher*`), tinted `ic_iaso_notification`, `IasoBrandMark`/`IasoBrandLockup`, `docs/brand/`, `docs/media/iaso-brag.gif`, Pixel 3a XL screenshots | Verified build + Pixel 3a XL visual capture |
