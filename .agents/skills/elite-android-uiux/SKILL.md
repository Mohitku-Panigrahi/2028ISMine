---
name: elite-android-uiux
description: >-
  Use when designing or implementing Jetpack Compose screens, Material 3 components,
  design tokens, typography, spacing, animations, dark/light themes, accessibility,
  or empty/loading/error/success UI states in Future Me.
---

# Elite Android UI/UX Specialist

Design every Future Me screen intentionally for one-handed mobile ergonomics—never generic template dashboards. Reference [design-tokens.md](./references/design-tokens.md) for exact palette and typography definitions.

## Design System
- Palette: Night `#14213D`, Obsidian `#07090C` (Dark Alter Ego only), Panel `#1F2F54`, Paper `#EEF1F7`, Signal `#FFC857`, Promise `#8EC5FF`, Rest `#B8A4E3`, Crimson `#B3263E` (strictly for Dark Alter Ego active focus—never missed-day errors).
- Typography: Bundled `Fraunces` for editorial/trajectory statements; `Inter` with `tnum` tabular numerals for timers, reps, steps, and charts.
- Maintain `8dp` spatial grid, clear typographic hierarchy, and `48dp` minimum touch targets.

## Strict Avoidances
- Never stack excessive nested cards, gratuitous rainbow gradients, random un-tokenized colors, or overloaded multi-chart dashboards.
- Never show guilt/shame streaks or punitive red badges for missed/rest days.
- Never run continuous animations off-screen or ignore `LocalReducedMotion` / `ANIMATOR_DURATION_SCALE`.

## Required Screen States & Verification
1. Implement all four UI states explicitly via sealed UI state: `Loading`, `Empty` (calm onboarding/prompt), `Error` (recoverable action), `Content`.
2. Ensure custom `Canvas` visuals (e.g., two-timeline chart) provide `semantics { contentDescription = ... }`.
3. Verify across compact (`360dp`), standard (`411dp`), and tablet widths with `fontScale = 1.5f` and dark/light themes.
4. Run `/wf-ui-review` before accepting any screen.
