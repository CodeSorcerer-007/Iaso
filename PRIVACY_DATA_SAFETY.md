# Privacy & Data Safety Specification — Iaso

## 1. Privacy Standards

Health and medication routines are sensitive personal information. Iaso is architected from the ground up to protect user privacy:

- **100% Local On-Device Storage:** All medication names, schedules, dose timestamps, notes, and refill records are stored exclusively in the local SQLite/Room database in private app storage (`/data/data/com.iaso.app/databases/`).
- **No Cloud Account Required:** Users do not need to register, create accounts, or provide email addresses.
- **Zero Third-Party Trackers & Ads:** No Firebase Analytics, no Facebook SDK, no advertising identifiers, no data brokers.
- **No Network Transmission:** Reminders and alarms are triggered entirely by local Android OS alarms. No internet connection is ever required to receive or log doses.
- **Zero Sensitive Data in System Telemetry:** Medication names, doses, and personal health notes are strictly excluded from Logcat and crash logs.

---

## 2. Lock Screen Privacy Shield

Android notifications by default display the title and text on the lock screen. In a public setting (e.g. office, transit), this can expose sensitive treatments.

Iaso provides a built-in **Lock Screen Privacy Shield** (enabled by default):
- Main notification (unlocked): `"Time for Amoxicillin" • "1 capsule (500mg)"`
- Public version (`setPublicVersion` for lock screen): `"Medicine Reminder" • "You have a scheduled dose due now."`

This shields sensitive medical details from onlookers while still giving the user actionable notification alerts.

---

## 3. Optional App Lock Protection

Users can enable App Lock in Settings. When enabled, viewing the application requires PIN authentication, preventing casual access when lending the device.

---

## 4. Local Backup, Portable Export & Complete Data Erasure

- **Export:** Users can generate a clean JSON export of their entire database (medicines, schedules, dose instances, audit history, and inventory).
- **Import / Restore:** Validates schema version (`version: 1`), rejects malformed JSON, and executes restoration within a Room database transaction.
- **Complete Erasure ("Erase All Local Data"):** A one-click data wipe that clears all tables and cancels active alarms.
