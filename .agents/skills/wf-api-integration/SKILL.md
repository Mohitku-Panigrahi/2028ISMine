---
name: wf-api-integration
description: >-
  Use when building or reviewing companion-app importers (EliteEngineer, WHOAMI)
  or optional LAN sync endpoints to enforce the Server & Integration Quality Gate.
---

# Workflow: API & Companion Integration Quality Gate

1. Inspect the source application's actual data format before defining DTOs.
2. Document the versioned contract (`schemaVersion`, required fields, privacy exclusions).
3. Implement strict schema/size validation, connect/read timeouts (for LAN), and idempotent ingestion keys.
4. Verify offline resilience, malformed/corrupted payload handling, duplicate-import protection, and zero private journal leakage via unit tests.
