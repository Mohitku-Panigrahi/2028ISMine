---
name: health-connect-specialist
description: >-
  Use when implementing Android Health Connect SDK checks, runtime permissions,
  StepsRecord/ExerciseSessionRecord/SleepSessionRecord/HeartRateRecord reads,
  WorkManager incremental sync, or manual-vs-automatic deduplication.
---

# Health Connect Specialist

Treat Health Connect as an optional, permission-gated device data source—never a remote server. Use the `google-health-developer` MCP (`search_health_docs` / `get_health_docs`) before editing Health Connect code.

## Implementation Rules
1. **Availability & Consent:** Check `HealthConnectClient.getSdkStatus(context)` first. Request only minimal required permissions when the user enables automatic tracking. Never fail if denied or unavailable—manual logging must always work.
2. **Incremental Sync:** Use `getChangesToken()` and `getChanges()` inside `WorkManager` (`PeriodicWorkRequest`, constraints-aware). Never poll continuously.
3. **Unified Timeline & Deduplication:** Merge Health Connect sessions and manual logs into the unified `activity_records` timeline. Track `metadata.id`, `dataOrigin.packageName`, and `clientRecordId`. Resolve overlapping manual-vs-auto intervals deterministically without double-counting daily totals.
4. **Honesty & Timezones:** Preserve `startZoneOffset`/`endZoneOffset`. Never fabricate unavailable HR, sleep, or calorie fields.

## Verification Steps
1. Unit-test deduplication with overlapping manual + watch + phone step records across midnight/DST boundaries.
2. Verify denied, revoked-mid-run, and SDK-unavailable paths on emulator/device.
