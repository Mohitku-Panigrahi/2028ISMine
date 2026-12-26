---
trigger: always_on
---

# Testing & Quality Gates

- Do not mark any vertical slice or phase complete until relevant unit, migration, Compose UI, and lint checks have been executed and observed passing after the final edit.
- Every UI screen must pass the Design Quality Gate (`/wf-ui-review`) across `Loading`, `Empty`, `Error`, `Content`, `fontScale = 1.5f`, and dark/light themes.
- Every integration must pass the Integration Quality Gate (`/wf-api-integration`) including malformed inputs, duplicates, and offline/denied states.
