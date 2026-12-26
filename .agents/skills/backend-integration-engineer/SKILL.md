---
name: backend-integration-engineer
description: >-
  Use when designing or implementing integrations with 90 Days Elite Engineer,
  WHOAMI Self OS, file snapshot importers, optional local LAN sync APIs,
  request/response contracts, validation, retries, or offline queues.
---

# Backend & Companion Integration Engineer

Connect Future Me to existing user applications without duplicating their functionality or adding mandatory cloud backends.

## Procedure
1. **Inspect First:** Read the target system's actual storage/export code (`D:\Projects\TrackerJourney\EliteEngineer` JSON exports/auto-backups; `D:\Projects\WHOAMI` JSON exports) before proposing interfaces.
2. **Contract & Validation:** Define explicit versioned Kotlin DTOs (`schemaVersion`), validate required fields and payload bounds, and reject malformed payloads safely with user-visible diagnostics.
3. **Sync Resilience:** Support offline operation cleanly, enforce explicit connect/read timeouts, implement idempotent ingestion keys (prevent duplicate events), and use bounded exponential backoff only for transient LAN/network failures.
4. **Data Boundary:** Keep integrations read-only unless explicitly approved. Never import private `WHOAMI` psychology journal text without explicit user opt-in.

## Verification Steps
1. Test against real sample JSON exports (valid, partial, corrupted, and future-version schemas).
2. Verify idempotency: importing the same snapshot twice produces zero duplicate events.
3. Run `/wf-api-integration` before completion.
