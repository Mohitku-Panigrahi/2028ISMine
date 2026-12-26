---
name: wf-perf-audit
description: >-
  Use when auditing Future Me for Compose recomposition churn, bitmap memory usage,
  WorkManager battery impact, or APK size growth.
---

# Workflow: Performance & Battery Audit

1. Check Compose state stability (`@Immutable`/`@Stable`, avoiding unstable lambdas/collections in LazyLists).
2. Verify character scene images are `1080x1920` WebP (not uncompressed PNGs) and loaded via Coil sized to viewport.
3. Audit `Canvas` animations to confirm zero ticker allocation when paused or when `LocalReducedMotion` is true.
4. Verify `WorkManager` jobs use appropriate intervals/constraints and zero polling loops exist.
5. Inspect debug/release APK size and R8 shrinking rules (`proguard-rules.pro`).
