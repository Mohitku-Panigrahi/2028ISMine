---
name: wf-health-connect
description: >-
  Use when implementing or modifying Health Connect integration in Future Me to enforce
  permission safety, incremental sync, and manual-vs-auto deduplication.
---

# Workflow: Health Connect Implementation

1. Query `google-health-developer` MCP (`search_health_docs` / `get_health_docs`) for current SDK signatures.
2. Verify `HealthConnectClient.getSdkStatus(context)` and granular just-in-time permission requests.
3. Implement `getChangesToken()` / `getChanges()` inside `WorkManager` with battery constraints.
4. Implement and unit-test interval deduplication against manual workout/activity logs across midnight and DST transitions.
5. Verify graceful manual-only operation when Health Connect is unavailable, denied, or revoked mid-run.
