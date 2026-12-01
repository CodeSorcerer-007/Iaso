# Architecture Specification — Iaso

## 1. Architectural Philosophy

Iaso is built with strict adherence to **Unidirectional Data Flow (UDF)**, clean separation of concerns, and defensive data persistence.

```mermaid
flowchart TD
    UI["Jetpack Compose UI Screens (Today, Medicines, History, Refills, Settings)"]
    VM["Jetpack ViewModels (StateFlow UI State)"]
    Repo["IasoRepository (Single Source of Truth, Room Transactions)"]
    DB[("Room SQLite Database (Persistent Entities)")]
    Gen["DoseInstanceGenerator (Deterministic Rolling Horizon)"]
    AlarmEngine["AlarmScheduler (AlarmManager RTC_WAKEUP)"]
    NotifEngine["NotificationHelper (Privacy-Aware NotificationCompat)"]
    Receivers["BroadcastReceivers (Alarm, Actions, Boot/Time Reconcile)"]

    UI -->|Events / Actions| VM
    VM -->|Observes Flow| Repo
    Repo -->|withTransaction| DB
    Repo -->|Derives Instances| Gen
    Repo -->|Registers Next Alarms| AlarmEngine
    AlarmEngine -->|Triggers at scheduled time| Receivers
    Receivers -->|Dispatches Notification| NotifEngine
    NotifEngine -->|Action Taken / Snooze / Skip| Receivers
    Receivers -->|Updates state & deducts stock| Repo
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
    }

    INVENTORY {
        string medicineId PK, FK
        double currentStock
        string unit
        double consumptionPerDose
        double lowStockThreshold
        boolean refillReminderEnabled
    }
```

---

## 3. State Machine: Dose Lifecycle

Every scheduled dose adheres to a well-defined state machine:

```mermaid
stateDiagram-v2
    [*] --> UPCOMING : Generated from ScheduleRule
    UPCOMING --> DUE : Scheduled alarm fires
    DUE --> TAKEN : User records Taken (Deducts stock)
    DUE --> SNOOZED : User records Snooze (Reschedules +15m)
    DUE --> SKIPPED : User records Skip (No stock deduction)
    DUE --> MISSED : 2hr elapsed without action (Auto-reconciled)
    SNOOZED --> DUE : Snooze alarm triggers
    UPCOMING --> CANCELLED : Schedule paused or medicine deleted

    TAKEN --> SKIPPED : User correction (Rolls back stock)
    SKIPPED --> TAKEN : User correction (Deducts stock)
    MISSED --> TAKEN : Historical manual correction (Deducts stock)
```

---

## 4. Idempotency and Transaction Guarantees

1. **Deterministic Identities:** Each scheduled dose instance has an ID derived as `${medicineId}_${scheduledEpochSeconds}`. This prevents duplicate instances from ever being inserted during repeated reconciliation passes.
2. **Database Transactions:** Every multi-step operation (e.g. creating a medicine + schedules + initial stock + rolling window instances) runs within Room's `withTransaction` block. If any step fails, the database rolls back completely.
3. **PendingIntent Determinism:** Request codes for alarms and notification action buttons are deterministically derived from `(instance.id.hashCode() and 0x7FFFFFFF)`. Broadcast delivery of the same intent multiple times cannot produce phantom duplicates.
