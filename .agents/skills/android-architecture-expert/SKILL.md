---
name: android-architecture-expert
description: >-
  Use when designing Gradle modules, Room entities/DAOs/migrations, Hilt DI,
  Kotlin Coroutines/Flow state pipelines, WorkManager jobs, DataStore preferences,
  or offline-first domain/data logic for Future Me.
---

# Android Architecture Expert

Enforce modular, offline-first Clean Architecture (`presentation -> domain -> data / intelligence / integrations`).

## Architectural Rules
- Keep `:core:model`, `:core:domain`, and statistical `:core:intelligence` pure Kotlin with zero `android.*` imports.
- Treat the append-only `events` table (`id`, `sequenceOrder`, `eventType`, `occurredAtUtc`, `recordedAtUtc`, `zoneId`, `source`, `supersedesEventId`, `payloadVersion`, `payloadJson`, `note`) as the single source of truth.
- Corrections append superseding events; projections (`challenges`, `unified_activities`, `exercise_sets`) update atomically inside Room `@Transaction` blocks and remain deterministically rebuildable.
- Persist `occurredAtUtc` + `zoneId`; never derive daily rollups using naive local `System.currentTimeMillis()` day math.
- Active timers calculate elapsed duration from persisted UTC start/pause timestamps and reconcile after process death or `BOOT_COMPLETED`.

## Verification Steps
1. Verify pure-Kotlin modules compile without Android SDK dependencies.
2. Enable Room schema JSON export (`exportSchema = true`) and add `MigrationTestHelper` tests for every version bump.
3. Run `./gradlew testDebugUnitTest` after every vertical slice.
