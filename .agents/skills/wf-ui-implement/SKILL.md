---
name: wf-ui-implement
description: >-
  Use when implementing a Jetpack Compose screen or component in Future Me to enforce
  design tokens, UDF state handling, accessibility semantics, and reduced-motion support.
---

# Workflow: UI Implementation

1. Read `elite-android-uiux` and [design-tokens.md](../../elite-android-uiux/references/design-tokens.md).
2. Define a sealed `UiState` (`Loading`, `Empty`, `Error`, `Content`) in the feature `ViewModel`.
3. Build stateless Composables using Future Me tokens (`Night`, `Panel`, `Paper`, `Signal`, `Promise`, `Rest`) and bundled `Fraunces`/`Inter` (`tnum`).
4. Add `48dp` touch targets, `semantics { contentDescription = ... }` on custom charts, and `LocalReducedMotion` guards.
5. Add `@Preview` functions for dark, light, empty, and `fontScale = 1.5f` states, then run `/wf-ui-review`.
