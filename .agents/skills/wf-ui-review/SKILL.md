---
name: wf-ui-review
description: >-
  Use to run the Future Me Design Quality Gate on any implemented Compose screen
  before marking UI work complete.
---

# Workflow: UI Visual & Design Quality Gate

Inspect the screen implementation and previews/screenshots against every gate item:
1. Visual hierarchy & whitespace (no overloaded dashboards or stacked nested cards).
2. Exact palette & typography compliance (`Fraunces` editorial, `Inter` `tnum` metrics; zero guilt/shame red on missed days).
3. Explicit `Loading`, `Empty`, `Error`, and `Content` state handling.
4. Smooth, lifecycle-aware motion respecting `LocalReducedMotion`.
5. Responsive sizing (`360dp` compact phone to tablet) and `fontScale = 1.5f` without text clipping.
6. TalkBack labels, contrast ratios, and `48dp` touch targets verified by Compose UI tests.
