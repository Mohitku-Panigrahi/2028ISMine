---
name: wf-security-review
description: >-
  Use before closing a phase or release candidate to audit Future Me for privacy leaks,
  manifest permissions, logging hygiene, dependency safety, and asset isolation.
---

# Workflow: Security & Privacy Review

1. Run `run_security_scanner` and `scan_dependencies` (if active).
2. Verify `android:allowBackup="false"` in `AndroidManifest.xml` and audit declared permissions.
3. Search code for `Log.` / `println` calls to ensure zero journal/health/companion payload leakage.
4. Verify `Images/` raw reference photographs are excluded from Gradle source sets and `.gitignore`.
5. Audit JSON export/import validation and `AndroidKeyStore` usage (if encryption/LAN tokens exist).
