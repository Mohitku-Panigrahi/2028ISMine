---
name: wf-release-check
description: >-
  Use before shipping a release APK/AAB of Future Me to validate zero fake data,
  migrations, export/import round-trip, accessibility, and R8 build integrity.
---

# Workflow: Release Readiness Gate

1. Confirm zero sample/fake progress data ships in `release` build variants.
2. Run `/wf-test-suite`, `/wf-ui-review`, `/wf-perf-audit`, and `/wf-security-review`.
3. Verify JSON export → wipe → import round-trip preserves challenges, events, and evidence accurately.
4. Build `./gradlew assembleRelease` (or `bundleRelease`) and test on a physical Android phone + emulator.
5. Verify intelligence `<14`-day baseline suppression and L4 ML toggle safety.
