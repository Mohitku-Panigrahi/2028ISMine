---
name: wf-test-suite
description: >-
  Use before completing any vertical slice or phase in Future Me to execute unit,
  database, Compose UI, and lint checks with verified output.
---

# Workflow: Automated Testing Gate

1. Verify `:core:model`, `:core:domain`, and `:core:intelligence` pure-Kotlin unit tests pass (`./gradlew :core:domain:test :core:intelligence:test`).
2. Run Android unit & Room tests (`./gradlew testDebugUnitTest`).
3. Run Android Lint (`./gradlew lintDebug`).
4. When emulator/device is connected, run Compose UI & migration instrumented tests (`./gradlew connectedDebugAndroidTest`).
5. Report exact commands, pass/fail totals, zero skipped assertions, and any uncovered edge cases.
