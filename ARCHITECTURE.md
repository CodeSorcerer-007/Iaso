# Architecture Specification — Iaso

## 1. Architectural Philosophy

Iaso follows **Unidirectional Data Flow (UDF)**, strict offline-first persistence, and single-source-of-truth Room transactions.

```mermaid
flowchart TD
    UI["Jetpack Compose Screens (Today, Medicines, Refills, History, Settings)"]
    VM["ViewModels (StateFlow UI State + UserPreferences)"]
    Repo["IasoRepository (Room Transactions + Low-Stock Callback)"]
    DB[("Room SQLite Database")]
    Gen["DoseInstanceGenerator (Deterministic 14-Day Horizon)"]
    AlarmEngine["AndroidAlarmScheduler (3-Day / Max-50 Alarm Queue)"]
    NotifEngine["NotificationHelper (Reminders, Refills, Diagnostics + Privacy)"]
    Haptics["HapticHelper (Android Vibrator / VibrationEffect)"]
    Receivers["BroadcastReceivers (Alarm, NotificationAction, BootAndReconcile)"]

    UI -->|Actions| VM
    UI -->|Tactile confirm| Haptics
    VM -->|Observes Flow| Repo
    Repo -->|withTransaction| DB
    Repo -->|Generates instances| Gen
    Repo -->|Queues or cancels PendingIntents| AlarmEngine
    Repo -->|Low-stock cross| NotifEngine
    AlarmEngine -->|RTC_WAKEUP| Receivers
    Receivers -->|Posts notification| NotifEngine
    NotifEngine -->|Take / Snooze / Skip| Receivers
    Receivers -->|Updates state & stock| Repo
```

---

## 2. Information Model & Entity Relationships

```mermaid
erDiagram
    MEDICINE ||--o{ SCHEDULE_RULE : "has schedule"
    MEDICINE ||--o{ DOSE_INSTANCE : "generates"
    MEDICINE ||--o| INVENTORY : "tracks stock"
    DOSE_INSTANCE ||--o{ DOSE_ACTION_RECORD : "audit history"

    MEDICINE {
        string id PK
        string name
        string genericName
        string category
        string strength
        double defaultDoseAmount
        string doseUnit
        string instructions
        string status
        timestamp createdAt
    }

    SCHEDULE_RULE {
        string id PK
        string medicineId FK
        string type
        string timesOfDay
        string daysOfWeek
        string specificDates
        int intervalHours
        int intervalDays
        int cycleDaysOn
        int cycleDaysOff
        date startDate
        date endDate
        boolean isActive
    }

    DOSE_INSTANCE {
        string id PK
        string medicineId FK
        string scheduleRuleId FK
        string medicineName
        string doseText
        datetime scheduledDateTime
        string zoneId
        string state
        timestamp actualActionTime
        datetime snoozeUntil
        string actionNote
        string actionSource
        boolean isManualEntry
    }

    DOSE_ACTION_RECORD {
        string id PK
        string doseInstanceId FK
        string medicineId FK
        string previousState
        string newState
        timestamp actionTime
        string source
        string note
        string correctionReason
        boolean isCorrection
    }

    INVENTORY {
        string medicineId PK, FK
        double currentStock
        string unit
        double consumptionPerDose
        double lowStockThreshold
        boolean refillReminderEnabled
        date lastRefillDate
    }
```

---

## 3. State Machine & Adherence Integrity

```mermaid
stateDiagram-v2
    [*] --> UPCOMING : Generated from ScheduleRule
    UPCOMING --> DUE : Scheduled alarm fires
    UPCOMING --> TAKEN : Taken early (Deducts stock)
    DUE --> TAKEN : Recorded Taken (Deducts stock)
    DUE --> SNOOZED : Snoozed (+defaultSnoozeMinutes)
    DUE --> SKIPPED : Recorded Skip (No stock deduction)
    DUE --> MISSED : 2hr elapsed without action (Auto-reconciled)
    SNOOZED --> DUE : Snooze alarm fires
    SNOOZED --> MISSED : 2hr past snoozeUntil (Auto-reconciled)
    UPCOMING --> CANCELLED : Schedule paused, edited, or deleted

    TAKEN --> SKIPPED : User correction (Rolls back stock)
    SKIPPED --> TAKEN : User correction (Deducts stock)
    MISSED --> TAKEN : Historical manual correction (Deducts stock)
```

- **History Visibility:** `DoseInstanceDao` history queries exclude future unresolved `UPCOMING` entries (`state != 'UPCOMING' OR scheduledDateTime <= now`), preventing future 14-day schedule rows from cluttering History.
- **Honest Adherence Ratios:** `AdherenceStats` returns `0%` (`0f` progress) when `totalScheduled == 0`, and `HistoryScreen` displays `—` ("No recorded doses yet") when zero scheduled doses have reached a final state. Manual PRN doses are logged for clinical history without distorting scheduled adherence denominators.

---

## 4. Idempotency & Lifecycle Guarantees

1. **Deterministic Instance & PendingIntent IDs:** Each scheduled dose ID is `${medicineId}_${scheduledEpochSeconds}` and its alarm/notification request code is `(instance.id.hashCode() and 0x7FFFFFFF)`.
2. **Active Alarm Cancellation:** `IasoRepository` queries active instance IDs and calls `alarmScheduler.cancelAlarm(s)` before completing `recordDoseAction` (non-snooze), `pauseMedicine`, `updateMedicineWithScheduleAndInventory`, `deleteMedicine`, `reconcileAlarmsAndInstances` (expired items), and `clearAllLocalData`.
3. **Configuration-Safe Lock State:** `MainActivity` tracks `wasBackgrounded` only when `!isChangingConfigurations`, so rotating the device, resizing display scale, or switching Dark Mode does not lock an authenticated user out mid-session.
4. **R8 Shrinking:** Release builds enable `isMinifyEnabled = true` and `isShrinkResources = true` with `app/proguard-rules.pro` rules for `kotlinx.serialization`, Room entities/DAOs, and AndroidManifest components.
