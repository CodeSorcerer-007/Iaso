# MASTER BUILD PROMPT — GOD-TIER NATIVE ANDROID MEDICINE REMINDER APP

> **Instruction to the AI coding agent:** Build a complete, production-quality, genuinely native Android application using this specification. The app's primary purpose is to help people remember medicines and accurately record what they did. Reliability, correctness, privacy, accessibility, and honest behavior take priority over flashy visuals or an inflated feature count. Do not deliver a prototype, a Figma-like mock-up, placeholder screens, simulated actions, or non-functional buttons.

---

## 1. Mission and product standard

Create an exceptionally capable medicine reminder and medication routine manager for Android. It should be the app a user can confidently rely on every day to organize medicines, receive timely reminders, record doses, understand their adherence history, manage refills, and optionally coordinate reminders with a trusted caregiver.

The app must be:

- **Native Android:** Kotlin-first, using Jetpack Compose and current Android platform APIs. Do not wrap a website in a WebView or use a cross-platform shell as the main application.
- **Offline-first:** Core medicine records, schedules, reminders, logs, and history must work without an internet connection.
- **Reliability-focused:** Design reminders around Android's real alarm and background-execution behavior. Never claim that delivery is guaranteed under every device setting or manufacturer restriction.
- **Privacy-first:** Medication data is sensitive. Keep it on-device by default. No advertising, sale of data, undisclosed analytics, or mandatory account.
- **Clinically cautious:** This is a reminder and record-keeping tool, not a doctor, pharmacist, diagnostic tool, or prescribing system. Never invent dosage instructions, recommend a medicine, change a prescription, or tell a user to double a missed dose.
- **Accessible and polished:** Make everyday actions obvious, quick, legible, and usable by people with different levels of technical ability and accessibility needs.

The result should feel like a carefully engineered, premium utility: calm, minimal, trustworthy, fast, and visually refined. Avoid generic AI-generated gradients, excessive glow, needless animation, cluttered dashboards, and decorative elements that interfere with the user's task.

## 2. Non-negotiable engineering rules

1. Implement every feature marked **P0** in this document before optional features.
2. Do not use fake data in production screens. Demo data must be clearly labelled and removable.
3. Every button, menu item, switch, notification action, chart, and navigation destination must work. If a capability cannot be completed, remove or clearly disable it and explain why; never pretend it works.
4. Never silently drop a reminder, dose log, medicine record, or user-entered instruction.
5. Avoid duplicate reminders after app updates, reboot, timezone changes, edits, or repeated scheduling operations.
6. Persist important user actions before showing success. Handle database, permission, and scheduling failures visibly and safely.
7. Use database transactions for operations that affect a medicine and its reminder schedule together.
8. Never treat a notification being displayed as proof that a dose was taken. A dose is taken only when the user explicitly records it.
9. Never infer that a dose was missed merely because the app process was not running. Reconcile it from persisted schedule instances and user actions.
10. Build against the latest stable Android SDK available in the development environment. Verify platform behavior against current official Android documentation instead of relying on outdated assumptions.
11. Do not request permissions without a clear user-facing reason and a feature that needs them.
12. Do not make reminder reliability depend on internet, push notifications, a remote server, or an AI service.
13. Do not log medication names, doses, notes, or other sensitive health-related content to Logcat, crash reports, analytics, or debug telemetry.
14. Never use `WorkManager` as the sole mechanism for an exact clock-time medicine reminder. Use the appropriate Android alarm APIs and use WorkManager for deferrable maintenance work.
15. Never misuse full-screen intent, accessibility services, device-admin privileges, overlay permissions, or battery-optimization exemption requests to force the app to run.

## 3. Recommended technology stack

Use modern, stable Android technologies and justify any deviation:

- **Language:** Kotlin.
- **UI:** Jetpack Compose, Material 3, Navigation Compose.
- **Architecture:** Clean, modular MVVM or a similarly well-defined layered architecture; unidirectional UI state flow.
- **Async/state:** Kotlin Coroutines and Flow.
- **Local database:** Room with migrations and foreign-key constraints.
- **Preferences:** DataStore.
- **Dependency injection:** Hilt, or another maintainable DI solution.
- **Background maintenance:** WorkManager for deferrable tasks such as cleanup, backup preparation, and non-time-critical stock checks.
- **Precise reminders:** AlarmManager with exact-alarm handling appropriate to the current Android version and app eligibility. Use immutable, explicitly scoped PendingIntents and stable identities.
- **Notifications:** NotificationCompat / Android notification APIs with well-defined channels and actionable notifications.
- **Security:** Android Keystore-backed cryptographic key management where encryption is implemented; use established cryptographic libraries and authenticated encryption. Do not invent cryptography.
- **Testing:** JUnit, coroutine test tools, Room tests, Compose UI tests, and instrumented tests where appropriate.

Keep modules and responsibilities understandable. A suggested separation is `app`, `core:model`, `core:database`, `core:notifications`, `core:designsystem`, `feature:home`, `feature:medicines`, `feature:schedule`, `feature:history`, `feature:refills`, `feature:settings`, and `feature:backup`. A smaller project structure is acceptable if it preserves clear boundaries.

## 4. Core information model

Design a robust, versioned data model. At minimum, support the following entities and relationships.

### 4.1 Medicine

Each medicine record should support:

- Display name (required).
- Generic name and brand name (optional, user-entered).
- Medicine category/type (tablet, capsule, liquid, injection, inhaler, drops, topical, patch, powder, other).
- Strength and unit (for example, 500 mg) as user-entered descriptive information.
- Dosage form and route (optional; user-entered, never medically inferred).
- Prescribed dose amount and dose unit (user-entered, with sensible validation but no medical recommendation).
- Optional photo, colour/shape description, manufacturer, and barcode/QR reference.
- Prescribing clinician, pharmacy, prescription date, start date, end date, and notes (all optional).
- Instructions such as “take with food” or “before bed” entered by the user. Present them as user-provided instructions, not app-generated advice.
- Active, paused, completed, or archived status.
- Refill/stock settings and low-stock threshold.
- Creation and modification timestamps.

Do not require every field. The basic flow should allow a user to add a medicine with only a name and schedule. Clearly distinguish medicine strength from the amount the user takes.

### 4.2 Dose schedule

A medicine may have one or more schedule rules. Support:

- One or multiple fixed times per day.
- Selected weekdays.
- Every N hours, with clear handling of the chosen start time and schedule boundaries.
- Every N days.
- Specific calendar dates.
- Start and end dates, including open-ended schedules.
- A course/cycle pattern, such as N days on followed by M days off, with a visible preview before saving.
- Different doses at different scheduled times, when entered by the user.
- Temporary pause and resume, with explicit treatment of doses falling inside the pause.
- Schedule edits that apply from a chosen date/time, preserving prior dose history.
- Optional reminders before or after a scheduled time, configured by the user.

**As-needed (PRN) medicines:** Allow users to record an as-needed medicine without inventing recurring reminders. Provide a clear “Log a dose” action and optional user-configured safety note. Do not calculate a safe next dose, maximum daily dose, or minimum interval unless the user has entered verified instructions and the app is only displaying them verbatim. Do not present the app as validating whether another dose is safe.

### 4.3 Scheduled dose instance

Generate stable individual dose instances from schedule rules. Each instance should include:

- Unique ID and medicine reference.
- Scheduled local date/time plus enough timezone/offset context to interpret it later.
- Expected dose text captured for that occurrence.
- State: upcoming, due, taken, snoozed, skipped, missed, or cancelled.
- Actual action timestamp and optional note.
- Source of the action (app, notification action, wearable/other supported integration).
- A stable identity to prevent duplicate scheduling or duplicate logging.

Do not rewrite historical dose instances when a user edits a schedule. Future instances may be recalculated from the effective date of the new rule.

### 4.4 Adherence and audit history

Record every user action with timestamps. Keep a history of status changes so accidental taps can be corrected transparently. Do not erase a dose event silently. Allow a user to correct a past entry and show that it was edited.

## 5. Required feature set

### P0 — Daily medicine management

- Add, view, edit, pause, resume, complete, archive, and delete a medicine.
- Add multiple medicines and multiple schedules per medicine.
- Search and filter medicines by name, status, schedule, and category.
- Sort by next dose, name, recently added, and low stock.
- Display a clear medicine detail page with schedule, instructions, refill status, and recent dose history.
- Support duplicate-name medicines without confusing their identities.
- Confirm destructive actions and provide undo where safe.

### P0 — Reminder engine and notifications

This is the most important subsystem. Implement it as a first-class, testable component.

- Schedule reminders for the actual next dose instances using AlarmManager where exact timing is appropriate and permitted.
- Respect Android's notification permission and exact-alarm access rules for the target OS version. Explain why each permission is needed at the point it becomes relevant.
- Request notification permission contextually, not immediately on first launch without explanation.
- If exact alarms are unavailable, explain the limitation, show the available settings path, and use a clearly disclosed best-effort fallback. Never label an inexact reminder as exact.
- Create separate, user-configurable notification channels for medicine reminders and non-urgent app notices. Let the operating system's channel settings remain authoritative.
- Notification content should be concise and privacy-aware. Provide a setting to hide medicine names and dose details on the lock screen.
- Provide actionable notification controls: **Taken**, **Snooze**, and **Skip**. Each action must update the database and reminder state exactly once, even if invoked repeatedly or delivered late.
- Snooze duration must be configurable. Prevent snoozing a dose that is already taken, skipped, or cancelled.
- Handle late delivery: on app launch or system event, reconcile due instances and show an honest catch-up view rather than firing a burst of stale notifications.
- Do not automatically mark a dose taken or skipped based on notification dismissal.
- Do not create an endless alarm loop or an intrusive escalation pattern. Any repeat/escalation behavior must be opt-in, bounded, and configurable.
- Offer optional reminder sound, vibration, and notification style settings while respecting Android and user device settings.
- Provide a “Test reminder” feature that schedules a clearly labelled test notification without changing real medicine adherence records.
- Maintain an in-app reminder diagnostics page showing permission state, next scheduled reminder, last scheduling result, and any known limitation, without exposing private medicine data unnecessarily.

#### Required lifecycle and timing cases

Test and correctly handle:

- Device reboot.
- App update and app process recreation.
- App force-stop limitations (explain that Android may prevent automatic work until the user manually opens the app again; do not claim to bypass this).
- Device time changes forward or backward.
- Timezone changes and travel.
- Daylight-saving transitions in regions that observe them.
- Locale and 12/24-hour format changes.
- Medicine creation, edits, pause/resume, completion, and deletion.
- Notification permission being denied, revoked, or disabled in system settings.
- Exact-alarm access being denied, revoked, or unavailable.
- Battery saver, Doze, standby, and manufacturer-specific background restrictions.
- Multiple reminders at the same time.
- A reminder arriving after its scheduled time.
- Repeated notification actions and duplicate broadcast delivery.

Use a single, well-designed scheduling coordinator. Reconcile persisted schedules and scheduled dose instances after relevant events. Avoid a design that schedules every future dose indefinitely; maintain an appropriate rolling scheduling horizon and explain the strategy. Keep alarm identity deterministic and cancel obsolete alarms during rescheduling.

### P0 — Home / Today dashboard

The first screen should answer three questions immediately: **What is due? What have I taken? What is next?**

Include:

- Today's timeline grouped into overdue, due now, upcoming, and completed.
- A prominent next-dose card.
- Clear status indicators with text as well as colour.
- Quick actions for Taken, Snooze, and Skip.
- A compact summary of today's progress, without shaming language.
- A way to review missed or unresolved doses.
- Empty states that guide the user to add their first medicine.
- A date selector to review another day without altering today's data.

Do not use guilt, streak pressure, alarming language, or gamification that could shame a user for missing a dose.

### P0 — Dose logging and history

- Log a dose from the dashboard, medicine page, and notification.
- Record taken, skipped, and user-confirmed missed states distinctly.
- Allow correction of an incorrect action with an audit trail.
- Allow a user to add a historical dose entry with its actual time, clearly marked as manually entered.
- Show a calendar and chronological history.
- Filter by medicine and status.
- Show a helpful adherence summary by day/week/month, with the calculation explained.
- Exclude cancelled schedule instances from adherence denominators.
- Clearly distinguish “not recorded” from “confirmed missed.”
- Never imply that adherence percentages measure treatment effectiveness.

### P0 — Onboarding and setup

- Explain the app's purpose and limitations plainly.
- Let the user create a local profile optionally (for example, name or preferred display label); do not require an account.
- Add a first medicine through a short, guided flow.
- Explain notification and exact-alarm permissions with contextual rationale.
- Provide a reminder test and a setup health check.
- Make it possible to skip optional setup and complete it later.
- Never ask for unnecessary health information.

### P0 — Data safety and privacy

- Store data locally by default.
- Use Android Keystore-backed keys and a reputable authenticated-encryption implementation if encrypting sensitive database content. Define key lifecycle, backup implications, and recovery behavior. Do not invent a cryptographic scheme.
- Protect backups. Never place plaintext medicine data in a publicly accessible location.
- Offer app lock with device credential/biometric authentication where supported. Make it optional and explain recovery implications.
- Hide sensitive notification content on the lock screen by default or provide a clear first-run choice.
- Provide export, backup, restore, and complete-data-deletion tools.
- Clearly state what data is included in an export and whether it is encrypted.
- Validate imported data, protect against malformed files, and prevent duplicate records during restore.
- No mandatory cloud account, ads, data brokerage, or hidden network transmission.
- If optional crash reporting or analytics is added, make it opt-in, disclose precisely what is collected, and exclude medicine names, doses, notes, schedules, and health details.
- Provide a privacy policy that accurately describes the implemented behavior. Do not make claims that have not been verified in the code.

### P1 — Refills and inventory

- Let users enter current quantity, quantity unit, amount used per dose, and low-stock threshold.
- Deduct inventory only when the user records a dose as taken, based on the user-entered consumption amount.
- Do not deduct for skipped, snoozed, or missed doses.
- Let users correct stock with a reason (purchase, adjustment, damaged/lost, other).
- Estimate days remaining only when the schedule and consumption quantity allow a defensible calculation. Label it as an estimate.
- Notify users when stock is low or a refill date is approaching.
- Allow refill reminders to be disabled independently of medicine reminders.
- Support pharmacy/contact details as optional user-entered data.

### P1 — Personalization and convenience

- User-configurable snooze intervals.
- Quiet hours / notification presentation preferences, with a warning that suppressing reminders can make a dose easier to miss.
- Week-start day, time format, theme, font scaling, and language preferences.
- Light, dark, and system theme. Use dynamic colour only when it improves clarity.
- Optional home-screen widgets for today's progress and next reminder. Respect lock-screen privacy.
- Quick Settings tile only if it provides a genuine, safe shortcut.
- Search, filters, tags, and favourites.
- Optional medicine photo and prescription attachment stored privately.
- Helpful empty states, contextual help, and an in-app FAQ.

### P1 — Trusted caregiver support

Design this as optional and privacy-sensitive, not as a default data-sharing mechanism.

- A user may choose to share selected adherence information with a trusted person only after explicit consent.
- Clearly show exactly what will be shared, with whom, and how to revoke access.
- Do not share medicine names, doses, notes, or health data by default.
- Do not silently message or call anyone when a dose is missed.
- If caregiver synchronization is implemented, use a properly authenticated, secure backend with explicit consent, revocation, access controls, and documented retention. Do not create a fake “sync” UI that stores nothing.
- The complete local-only app must remain useful if caregiver support is not configured.

### P2 — Optional integrations

Only implement an integration if it can be completed, tested, and explained honestly:

- Wear OS companion for viewing and recording reminders, with conflict-safe synchronization.
- Health Connect integration only where supported and genuinely necessary. Request the minimum data types and explain the direction and purpose of data transfer. Do not assume Health Connect is a medicine scheduling or prescribing authority.
- Calendar export as an opt-in convenience, with a warning about sensitive details in shared calendars.
- Barcode scanning to help a user attach an identifier to a medicine. Do not treat a barcode scan or image recognition as authoritative medicine identification or dosage verification.

Do not let optional integrations delay or weaken the core reminder engine.

## 6. User experience and visual design

Create a distinctive, premium utility interface. The app should feel calm and dependable, not like a hospital system or a generic dashboard template.

### Design principles

- Minimal visual hierarchy with strong typography and generous spacing.
- Prioritize readability and one-handed use.
- Keep the primary action for a due dose large and unambiguous.
- Use colour semantically and consistently, but never rely on colour alone to communicate status.
- Use subtle motion only when it helps orientation or confirms an action.
- Avoid excessive cards, nested containers, decorative gradients, neon glow, tiny text, and unnecessary illustrations.
- Ensure light and dark themes both have excellent contrast.
- Support Android edge-to-edge layouts and system bars correctly.
- Respect display cutouts, gesture navigation, font scaling, tablets, foldables, and different screen densities.
- Use accessible labels and touch targets; support TalkBack and switch access.
- Do not hide important actions behind gestures alone.

### Suggested navigation

Use a small, consistent navigation structure, for example:

1. **Today** — dose timeline and next reminder.
2. **Medicines** — list, search, and medicine details.
3. **History** — calendar and adherence records.
4. **More / Settings** — refills, backup, privacy, diagnostics, help.

Do not force this exact structure if user testing shows a clearer one. Avoid a navigation bar with too many destinations.

### Required screens

- Onboarding and permission education.
- Today dashboard.
- Add/edit medicine flow.
- Medicine details.
- Schedule builder with human-readable schedule preview.
- Dose action confirmation where ambiguity exists.
- Dose history/calendar.
- Refills and inventory.
- Notification and reminder settings.
- Reminder diagnostics.
- Backup/export/import/restore.
- Privacy and app-lock settings.
- Help, FAQ, about, and app limitations.
- Empty, loading, error, permission-denied, and offline states where relevant.

Before saving a schedule, show a plain-language preview such as “Every day at 8:00 AM and 8:00 PM, starting 26 November” and ask the user to confirm. Make timezone assumptions visible when needed.

## 7. Medical safety and content rules

This app is a personal reminder and record-keeping tool. It must not behave like a clinician.

- Do not recommend medicines, diagnose conditions, interpret symptoms, or determine whether a medicine is suitable.
- Do not suggest starting, stopping, increasing, decreasing, splitting, crushing, or combining medicines.
- Do not tell the user to take a missed dose now or to double the next dose.
- If a user asks what to do after a missed dose, show a neutral message such as: “Follow the instructions from your prescriber or medicine leaflet. If you are unsure, contact a pharmacist or healthcare professional.”
- Do not calculate a safe next dose for PRN medicines or determine overdose risk.
- Do not generate drug-interaction, contraindication, pregnancy, allergy, or dosage warnings from an unverified or AI-generated database.
- If a future verified reference feature is added, cite the authoritative source, show its update date, explain its limitations, and avoid turning informational content into personalized medical advice.
- Do not identify a pill from a photo as a definitive result.
- Provide an obvious route to emergency services information only as a general emergency direction; do not pretend to monitor the user or detect emergencies.
- Include clear language that reminders can be delayed or suppressed by Android settings, device restrictions, or force-stop behavior and should not be the user's only medication safety mechanism.

## 8. Scheduling architecture and correctness requirements

Treat scheduling as a domain problem, not as a UI side effect.

### Required design

- Separate schedule-rule interpretation from alarm registration.
- Use a deterministic dose-instance generator that can be tested without Android framework dependencies.
- Define the source of truth: the local database is authoritative; OS alarms are registrations derived from persisted dose instances.
- Define idempotent operations for schedule, reschedule, cancel, and reconcile.
- Use stable PendingIntent request codes/data identities and appropriate flags. Ensure actions cannot be spoofed by external apps.
- Use explicit receivers and validate every incoming action against the stored dose instance.
- Make notification actions idempotent and transaction-safe.
- Reschedule after boot and relevant time, timezone, package-replacement, or permission changes, subject to Android platform behavior and app eligibility.
- Handle exact-alarm capability changes. Reconcile alarms when the app becomes active.
- Schedule only a bounded future horizon and replenish it safely.
- Distinguish wall-clock schedules (for example, 8:00 AM local time) from elapsed-time schedules (for example, every 8 hours). Document the semantics and implement them correctly.
- Decide and document how a recurring local time behaves when clocks jump or a daylight-saving time creates a missing or repeated local time. Never silently create duplicate doses.
- Do not let a schedule edit rewrite a dose that has already been taken.
- When a medicine is paused, completed, or deleted, cancel future alarms and update future instances safely while preserving history.

### Failure handling

- If an alarm cannot be registered, persist the failure state and show a useful explanation in diagnostics.
- If notification permission is disabled, do not claim that reminders will appear.
- If exact alarm access is missing, explain whether timing may be delayed and show the relevant settings route when available.
- If a manufacturer battery manager can restrict delivery, provide neutral troubleshooting guidance; do not promise a universal fix.
- If the device is force-stopped, explain that Android may prevent receivers and scheduled work from running until the user launches the app again.

## 9. Data integrity, migrations, and recovery

- Use Room migrations; never solve schema changes by destructively clearing user data.
- Add database constraints and indexes for common queries.
- Use transactions for medicine changes, schedule updates, dose logging, inventory changes, and restore operations.
- Keep schedule-rule versions so historical dose instances can be understood after edits.
- Use stable IDs, not medicine names, as identity.
- Make backup and restore versioned and migration-aware.
- Validate imported files, sizes, schema versions, references, timestamps, and enum values.
- Reject corrupted or unsupported imports with an understandable explanation and no partial overwrite.
- Provide a pre-restore backup or rollback strategy.
- Ensure the app remains usable after a failed restore.
- Clearly explain what happens if app data is cleared or the app is uninstalled. Do not imply local data survives without a backup.

## 10. Accessibility, localization, and international readiness

- Support TalkBack semantics and meaningful content descriptions.
- Respect Android font scaling and display size settings without clipping.
- Meet accessible contrast standards.
- Use large, clearly labelled dose actions.
- Avoid communicating status using colour alone.
- Use locale-aware dates, numbers, pluralization, and 12/24-hour time formatting.
- Store schedule instants and local-time recurrence rules correctly; never store a recurring local reminder as a fixed UTC time without preserving its intended timezone semantics.
- Keep all user-facing strings in Android resources for localization.
- Start with English, but architect for additional languages. Do not machine-translate medical instructions without review.

## 11. Performance and quality

- Fast cold start and smooth navigation on mid-range Android devices.
- Avoid main-thread database or file operations.
- Use efficient paging/lazy lists for large medicine histories.
- Keep battery usage low; do not poll continuously.
- Avoid unnecessary network access.
- Handle process death and configuration changes correctly.
- Provide robust state restoration without duplicating actions.
- No crashes on empty databases, malformed optional fields, or missing permissions.
- Use structured, privacy-safe logging. Never log sensitive medication data.

## 12. Required testing matrix

Write automated tests, not just a manual test checklist. Include at least the following.

### Unit tests

- Every schedule recurrence type.
- Weekday and date-boundary calculations.
- Month/year transitions and leap years.
- Timezone changes and daylight-saving gaps/overlaps.
- Wall-clock versus elapsed-time schedule semantics.
- Course/cycle schedules.
- Schedule edits with an effective date.
- Pausing, resuming, completing, and deleting medicines.
- Dose state transitions and invalid transitions.
- Repeated notification actions and idempotency.
- Adherence calculations, including unknown/unrecorded and cancelled doses.
- Inventory calculations and adjustments.
- Backup serialization, import validation, and migrations.

### Repository / integration tests

- Room insert/update/delete and transactional consistency.
- Schedule rule to dose-instance generation.
- Alarm scheduling and cancellation through an injectable abstraction.
- Boot/time-change reconciliation through testable receiver/coordinator boundaries.
- Notification action processing.
- Database migration from every released schema version available in the project.

### UI tests

- First-run onboarding and permission-denied states.
- Add a medicine and schedule.
- Edit, pause, resume, complete, and delete a medicine.
- Record Taken, Snooze, and Skip.
- Review history and correct an erroneous entry.
- Create an as-needed medicine and manually log it.
- Set low-stock details and record a refill.
- Export and restore a backup.
- Change theme, time format, and lock-screen privacy settings.
- Large text, TalkBack-friendly labels, and narrow screen layouts.

### Device / manual verification

Test on multiple Android versions, at least one physical device, and at least one emulator. Test Android's exact-alarm and notification permission states. Verify behavior after reboot, time changes, timezone changes, Doze/battery saver, app update, and force-stop followed by manual relaunch. Clearly document any behavior that cannot be reliably automated.

### Release gates

Do not call the app production-ready unless:

- The project builds successfully in release mode.
- All required automated tests pass.
- There are no placeholder screens or fake actions.
- Reminder behavior has been validated on real Android devices.
- Database migrations and backup/restore have been tested.
- Permission-denied and alarm-registration-failure states are understandable.
- Accessibility checks have been completed.
- No sensitive medication information appears in logs or unintended network traffic.
- The release build has no debug-only behavior or embedded test data.

## 13. Deliverables

Provide all of the following in the project:

1. Complete Android Studio project with source code and Gradle configuration.
2. Buildable debug and release variants.
3. A clean README with prerequisites, setup, build, test, and installation instructions.
4. Architecture document showing modules, data flow, database entities, and reminder lifecycle.
5. A reminder reliability document describing exact-alarm behavior, permission states, reboot/time/timezone reconciliation, Doze, manufacturer restrictions, and force-stop limitations.
6. Privacy/data document describing local storage, encryption, backups, exports, network behavior, and deletion.
7. Test suite and a test-results summary.
8. A feature-completion checklist mapping each requirement in this prompt to its implementation and tests.
9. Known limitations list. Be explicit; do not hide unresolved Android restrictions or unsupported features.
10. App icon, adaptive icon, splash screen, and polished screenshots for the implemented app.

## 14. Required implementation workflow

Work in phases, but continue through implementation rather than stopping after a plan.

### Phase A — Inspect and plan

- Inspect the existing repository and toolchain, if one exists.
- Identify the current stable Android SDK and relevant permission/API behavior from official Android documentation.
- Propose architecture, data model, reminder lifecycle, and implementation plan.
- Record assumptions and risks, especially around exact alarms and background execution.

### Phase B — Build the foundation

- Create the native Android project.
- Set up architecture, dependency injection, Room, migrations, DataStore, navigation, design system, and test infrastructure.
- Implement medicine and schedule domain models.

### Phase C — Implement the reminder engine first

- Implement deterministic schedule generation.
- Implement persisted dose instances.
- Implement alarm scheduling, cancellation, reconciliation, and notification actions.
- Add permission handling and reminder diagnostics.
- Write and run scheduling tests before polishing the UI.

### Phase D — Implement product features

- Build onboarding, Today, medicine management, schedule builder, dose logging, history, settings, and privacy.
- Add refills and optional convenience features only after P0 is stable.

### Phase E — Verify and harden

- Run unit, repository, instrumented, and UI tests.
- Build release APK/AAB as appropriate.
- Fix crashes, lint issues, accessibility issues, data-loss risks, duplicate alarms, and notification-state errors.
- Test on a physical Android device.

### Phase F — Final handoff

- Provide exact build/install commands and output paths.
- Summarize what is implemented and tested.
- List anything incomplete, unverified, or dependent on device settings.
- Never claim a test passed unless it was actually run and its result observed.

## 15. Definition of done

The app is done only when a real user can install it on an Android phone, add multiple medicines with different schedules, receive the supported reminders under the device's actual permission settings, record doses from both the app and notifications, review accurate history, manage refills, back up and restore their data, and understand any limitations that could affect reminder delivery.

A beautiful interface is not enough. A long feature list is not enough. The core schedule engine, notification actions, data integrity, privacy, accessibility, and failure handling must work.

**Final instruction:** Make sensible product and design decisions without repeatedly asking the user to approve routine implementation details. When a requirement is technically impossible or restricted by Android, explain the limitation and implement the safest honest alternative. Prioritize a smaller set of fully working, thoroughly tested capabilities over a larger set of incomplete features.
