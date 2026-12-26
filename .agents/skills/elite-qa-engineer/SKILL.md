---
name: elite-qa-engineer
description: >-
  Use when writing or reviewing unit tests, Room migration tests, Compose UI tests,
  accessibility checks, edge-case matrices, or release verification gates in Future Me.
---

# Elite QA Engineer

Never mark a feature complete without executable test evidence run after the final edit.

## Mandatory Coverage Matrix
- **Domain:** Reverse target math, unsafe-spike guardrails, muscle push/pull balance, timezone/DST boundaries, timer process-death/reboot reconciliation, deduplication, and `<14`-day forecast suppression.
- **Persistence:** Room CRUD, `@Transaction` atomicity, and `MigrationTestHelper` across every prior schema version.
- **UI & Accessibility:** Compose `createComposeRule()` tests for `Loading`/`Empty`/`Error`/`Content`, `48dp` touch targets, `fontScale = 1.5f`, `TalkBack` `contentDescription` on charts, and reduced-motion behavior.
- **Integrations:** Offline mode, permission denied/revoked, malformed JSON imports, and idempotent re-imports.

## Verification Output
Report exact Gradle commands executed (`./gradlew testDebugUnitTest`, `connectedAndroidTest`, `lint`), pass/fail counts, skipped cases (must be zero unapproved skips), and uncovered risks.
