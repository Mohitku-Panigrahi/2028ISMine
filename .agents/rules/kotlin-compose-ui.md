---
trigger: glob
globs: "**/*.kt"
---

# Kotlin & Jetpack Compose Conventions

- Follow unidirectional data flow: `ViewModel` exposes an immutable `StateFlow<UiState>` covering `Loading`, `Empty`, `Error`, and `Content`.
- Keep Composables stateless where possible; hoist callbacks and pass immutable UI models.
- Never run business calculations, database queries, or date math inside `@Composable` bodies.
- Use Future Me design tokens: Night `#14213D`, Obsidian `#07090C` (Dark Alter Ego only), Panel `#1F2F54`, Paper `#EEF1F7`, Signal `#FFC857`, Promise `#8EC5FF`, Rest `#B8A4E3`, Crimson `#B3263E` (Dark Alter Ego active focus only—never missed-day error badges).
- Use bundled `Fraunces` for editorial/trajectory statements and `Inter` (`fontFeatureSettings = "tnum"`) for numbers, timers, and metrics.
- Enforce `48dp` minimum touch targets, `semantics { contentDescription = ... }` on custom `Canvas` charts, `LocalReducedMotion` compliance, and zero excessive nested cards or gratuitous gradients.
