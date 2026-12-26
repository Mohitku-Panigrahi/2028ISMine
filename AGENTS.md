# Project: Future Me — Personal Transformation Android OS

## Core Identity & Product Rules
- Native Android app (Kotlin, Jetpack Compose, Material 3, Room, Coroutines/Flow, WorkManager, DataStore, optional Health Connect).
- Offline-first and private by default. No mandatory login, backend, telemetry, or paid AI APIs.
- User sovereignty: never impose a compulsory daily timetable, never auto-assign challenges, and never use guilt, shame, or punitive streaks.
- Do not duplicate companion laptop apps: leave full DSA/CS roadmaps to `90 Days Elite Engineer` and psychology/CBT/decision journaling to `WHOAMI`; allow direct manual logging of solved DSA problem counts and calm reminders inside Future Me without connecting to external laptop databases.

## Architecture & Source of Truth
- Layered modular boundaries: `:app` -> `:feature:*` -> `:core:domain` -> `:core:data` / `:core:intelligence`.
- `:core:model`, `:core:domain`, and statistical `:core:intelligence` must remain pure Kotlin with zero `android.*` imports.
- Append-only `events` table is the single source of truth (`id`, `sequenceOrder`, `eventType`, `occurredAtUtc`, `recordedAtUtc`, `zoneId`, `source`, `supersedesEventId`, `payloadVersion`, `payloadJson`, `note`).
- Corrections append superseding events; never silently mutate historical facts.
- Challenges, reverse targets, muscle balances, readiness estimates, and forecasts are derived projections—never authoritative facts.

## Time, Reliability & Integrations
- Persist UTC timestamps + `zoneId`. Derive active timers strictly from persisted timestamps; recover safely across process death and reboot.
- Health Connect is optional and permission-gated. Never double-count manual and automatic records; support graceful fallback when denied.
- Future Me stays standalone with no mandatory laptop/companion app syncing; users log DSA problem counts directly and configure optional self-reminders.

## Intelligence & Evidence Integrity
- Keep Facts, Derived Metrics, Predictions, and Recommendations strictly separated in domain models and UI.
- Classify all discovered techniques (`STRONG_EVIDENCE`, `PROMISING_LIMITED`, `EXPERIMENTAL_PERSONAL`; exclude `UNSUPPORTED`) with citations and limitations.
- Suppress statistical forecasts below 14 days of usable data; every insight must trace to real user records and dates.
- Never claim 1 missed workout causes muscle loss; never diagnose medical conditions.

## Engineering & Verification Standards
- Plan before editing; work one approved phase and vertical slice at a time.
- Never log sensitive personal health, note, or companion-app data. Disable Android Auto Backup (`android:allowBackup="false"`).
- Never bundle `Images/` raw reference photographs inside the Android APK.
- Every phase requires unit tests (reverse targets, DST/date boundaries, deduplication, recovery rules), Room migration tests, and UI/accessibility verification.
- Never ship fake/sample user data in release builds. Report exact files changed and real test outputs after every slice.
