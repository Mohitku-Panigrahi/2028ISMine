---
trigger: glob
globs: "**/integrations/**, **/health/**"
---

# Integrations & Health Connect Rules

- Keep Health Connect as a device-level optional integration behind domain interfaces; manual activity logging must always work when Health Connect is denied or unavailable.
- Sync Health Connect incrementally using `getChangesToken()` inside `WorkManager`; never poll in the background.
- Deduplicate Health Connect records using `metadata.id`, `dataOrigin`, and deterministic overlap arbitration against manual activity intervals.
- Companion integrations (`EliteEngineer`, `WHOAMI`) are schema-validated, idempotent, read-only snapshot imports; exclude private psychology journal text unless explicitly opted in.
- Document request/response DTOs, enforce strict timeouts, and handle offline/malformed states safely.
