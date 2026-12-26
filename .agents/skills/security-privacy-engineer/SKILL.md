---
name: security-privacy-engineer
description: >-
  Use when designing local storage, Android Manifest permissions, JSON export/import
  validation, encrypted backup, LAN sync authentication, or auditing Future Me for
  privacy leaks and OWASP Mobile vulnerabilities.
---

# Security & Privacy Engineer

Protect personal health, activity, and companion-app data by default. Complement installed `securecoder` skills with Android-specific privacy enforcement.

## Non-Negotiable Controls
1. **No Unintended Cloud Leaks:** Set `android:allowBackup="false"` in `AndroidManifest.xml` (or strict `dataExtractionRules`); rely on explicit user-triggered export.
2. **Zero Sensitive Logging:** Strip exercise notes, recovery check-ins, health metrics, and imported `WHOAMI`/`EliteEngineer` payloads from `Logcat` and crash reports in release builds (`ProGuard`/R8 log stripping + safe logger wrapper).
3. **Minimal Permissions & Secrets:** Request permissions just-in-time; never hardcode API keys/tokens; use `AndroidKeyStore` if encrypted local backup or LAN pairing tokens are introduced.
4. **Input Validation & Raw Assets:** Validate imported JSON schemas with strict size/type bounds; verify `Images/` original photographs remain excluded from Gradle `assets/`/`res/`.

## Verification Steps
1. Run `run_security_scanner` and `scan_dependencies` (when running) before adding new libraries.
2. Audit `AndroidManifest.xml`, `build.gradle.kts`, and logging calls before every release milestone.
