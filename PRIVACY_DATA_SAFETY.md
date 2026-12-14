# Privacy & Data Safety Specification — Iaso

## 1. Offline & Zero-Tracking Guarantees

- **100% Local On-Device Storage:** Medicines, schedules, dose timestamps, notes, and stock records stay inside the app's private Room SQLite database (`iaso_health.db`) and DataStore preferences (`iaso_user_preferences`).
- **No Network Permissions or Telemetry:** `AndroidManifest.xml` declares zero `INTERNET` permission. There are no cloud accounts, analytics SDKs, ad IDs, or crash uploaders.
- **OS Cloud/ADB Backup Disabled:** `android:allowBackup="false"` prevents unencrypted Google Drive or ADB extraction of your health database.
- **Zero Sensitive Data in Logcat:** Medication names, dose strengths, and user PINs are never logged by application code (verified via live ADB Logcat audits).

---

## 2. Lock Screen Privacy Shield

With **Hide Details on Lock Screen** enabled (default: `true`):
- **Unlocked device notification:** `"Time for Metformin"` · `"1 tablet · 500 mg"` (or low-supply alert details).
- **Locked screen (`setPublicVersion`, `VISIBILITY_PRIVATE`):** `"Medicine Reminder"` · `"Open Iaso to view details."` (and `"Medicine Supply Alert"` for refills).

---

## 3. App PIN Lock & Biometric Unlock

- **Hashed Credentials Only:** Enabling **App PIN Lock** lets the user set a custom 4-digit PIN hashed via `AppLockCrypto` using a 16-byte random salt and `PBKDF2WithHmacSHA256` (10,000 iterations), verified in constant time. Plaintext PINs are never persisted.
- **Lifecycle Enforcement:** `MainActivity` locks immediately on cold launch and whenever returning from background (`ON_STOP` / `ON_START`), while remaining unlocked across device rotation, font scaling, or Dark Mode switches (`!isChangingConfigurations`).
- **Biometrics (API 28+):** Users with PIN lock enabled can optionally pair native Android `BiometricPrompt` authentication.

---

## 4. Storage Encryption Boundary, Export & Full Erasure

- **Honest Storage Note:** The local Room database relies on Android's OS full-disk/file-based encryption rather than separate SQLCipher database encryption.
- **JSON Export & Restore:** Exports complete schema `v1` JSON snapshots (including medicines, specific-date/cycle rules, dose instances, audit records, and refill stock) to a user-selected file via Android Storage Access Framework (`CreateDocument` / `OpenDocument`) or clipboard. Exported JSON files are unencrypted plaintext and should be stored safely.
- **Erase All Local Data:** Atomically clears all Room tables, clears App Lock credentials, and cancels every registered `AlarmManager` `PendingIntent`.
