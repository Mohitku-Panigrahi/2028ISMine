---
name: wf-feature-plan
description: >-
  Use when starting a new Future Me feature or vertical slice to plan architecture,
  domain contracts, Room schema impact, edge cases, and test cases before writing code.
---

# Workflow: Feature Planning

1. Confirm which Phase and vertical slice this feature belongs to.
2. Check companion-app boundaries (`EliteEngineer`, `WHOAMI`) so no existing tool is duplicated.
3. Define `:core:model` types, append-only `EventType` + `payloadVersion`, and pure-Kotlin `:core:domain` use cases.
4. Identify Room table/migration impact, UI states (`Loading`/`Empty`/`Error`/`Content`), timezone/DST edges, and required unit + UI tests.
5. Wait for slice alignment before modifying files.
