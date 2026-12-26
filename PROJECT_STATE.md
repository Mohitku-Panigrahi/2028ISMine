# PROJECT_STATE.md — Future Me (PROJECT: ASCENSION)

**Workspace Identity:** `2028ISMINE` (`D:\Projects\2028ISMINE`)
**User-Facing Product Name:** `Future Me` (`PROJECT: ASCENSION · 2027`)
**Internal Package Namespace / DB:** `com.futureme.*` · `future_me.db` (Room schema **v5**)
**Last Verified:** 2026-12-26 (`55/55` unit + Room migration + Compose UI tests passing, `0` lint errors, debug + R8 unsigned release APKs built)

---

## Completed Phases (Phases 0–14)

- **Phases 0–8 (Baseline OS & Obsidian Square-Pixel HUD):**
  - Layered Clean Architecture (`:app` -> `:core:domain` -> `:core:data` / `:core:intelligence` / `:core:ui` -> `:core:model`).
  - Append-only `events` table (`EventEntity`) as single source of truth; pure-Kotlin `EventProjectionEngine`; UTC timestamps + `zoneId`; resilient Room-backed `TimerReconciler`.
  - Obsidian Square-Pixel HUD (`FutureMeColors`, `Space Grotesk` / `Inter` fonts, `SquarePixelBackdrop`, `SquareContributionMatrix`, `ShadowWarriorHero`, stylized `anime_*` drawables). `Images/` raw user photos are never bundled in APKs; `android:allowBackup="false"`.
- **Phase 9 (`The Forge` — Interactive 2D Anatomy Map & Muscle Load Visualization):**
  - `AnatomySvgData.kt`: 32 anterior + 49 posterior (81 total) vector paths adapted from `vulovix/body-muscles` (`https://github.com/vulovix/body-muscles`, commit `15c8085ee97cb94c51f92c75224416b15f955b5c`, Apache-2.0), preserving left/right `BodyLaterality` mapped to 12 `BodyZone` categories (`ZONE 01..12`).
  - `AvatarScannerCanvas.kt`: Compose `Canvas` interactive **2D** anatomical map (not 3D; modular seam preserved for future GLB/3D) with Front/Back view toggle, pinch-to-zoom (`1x..3.2x`), pan/drag, true `android.graphics.Path` + `Region` pointer hit-testing (with `8dp` tolerance pass for slender muscles), accessible direct `BodyZone` chips, and separate `TrainingLoadState` vs `MuscleReadinessState` color overlays.
  - `BodyAnatomyAnalyzer.kt` + `ExerciseCatalog.kt`: 17 exercises mapped to primary/secondary `BodyZone` weights (`v1-provisional-1.0x-0.5x` heuristic). Passive daily steps and cognitive/coordination/discipline/habit logs are excluded from muscular strength fatigue.
- **Phase 10 (`Technique Archive` & Ladder Workout Calculator):**
  - `CuratedTechniqueRepository.kt`: 14 evidence-graded techniques (`STRONG_EVIDENCE`, `MODERATE_EVIDENCE`, `PROMISING_LIMITED`, `EXPERIMENTAL_PERSONAL`) with structured `EvidenceReference` citations (authors, date, DOI/PMID, URL, evidence type, exact claim supported, limitations; zero unverified superiority claims).
  - `LadderWorkoutCalculator.kt`: Customizable round-by-round schedule & pacing estimator including the 10-round Descending Squat (`10->1`) + Ascending Push-Up (`1->10`) ladder (`55 Squats + 55 Push-ups = 110 total reps`).
- **Phase 11 (`Regeneration` — Transparent Per-Zone Recovery Estimator):**
  - `MuscleRecoveryEstimator.kt`: Evaluates each `BodyZone` independently using zone load, elapsed time, intensity, user check-ins, and optional Health Connect sleep/HR. Makes missing signals explicit, never claims direct biological tissue healing, and never auto-clears muscles on a fixed 48h timer.
- **Phase 12 (`Quest Board` & Room Schema `v4 -> v5`):**
  - Added `QuestClassification` (`MAIN_QUEST`, `SIDE_QUEST`, `DAILY_MISSION`, `BOSS_CHALLENGE`, `SECRET_QUEST`, `ENDURANCE_QUEST`) and `ActivityCategory.DISCIPLINE` / `HABIT` cleanly separated from The Forge.
  - `FutureMeDatabase` bumped to `version = 5` with `MIGRATION_4_5` (`ALTER TABLE challenges ADD COLUMN questClassification TEXT NOT NULL DEFAULT 'MAIN_QUEST'`) and exported `5.json`; verified with `Migration4To5Test`.
- **Phase 13 (`Synchronization` — Optional Health Connect Telemetry):**
  - Verified against `androidx.health.connect:connect-client:1.1.0-alpha11`: added `DistanceRecord.DISTANCE_TOTAL`, `ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL`, `READ_DISTANCE`, and `READ_ACTIVE_CALORIES_BURNED`, requested individually via `HealthPermission.getReadPermission(...)` in `Identity` settings.
  - `90 Days Elite Engineer` & `WHOAMI` remain cleanly standalone (manual count logging + local calm reminders).
- **Phase 14 (`Evolution`, `Battle Log`, `Identity`, & Third-Party Notices):**
  - Gamified navigation: **Command Center**, **Quest Board**, **The Forge**, **Battle Log**, **Evolution**, **Identity**.
  - `Evolution` enforces independent multi-dimensional domain stats (no cross-category Life Score).
  - Added `THIRD_PARTY_NOTICES.md` and in-app **Third-Party Notices & Asset Provenance** modal dialog.

---

## Verified Build & Test Matrix (Latest Run)

| Check / Artifact | Result |
|---|---|
| `:core:model:test` | `NO-SOURCE` (pure models verified via downstream suites) |
| `:core:domain:test` | `29` tests, `0` failed, `0` skipped |
| `:core:intelligence:test` | `6` tests, `0` failed, `0` skipped |
| `:core:data:testDebugUnitTest` | `7` tests (`Migration1To2Test`..`Migration4To5Test`, `EventRepositoryPersistenceTest`, `HealthSyncWorkerTest`, `Phase4TechniqueLibraryTest`), `0` failed, `0` skipped |
| `:app:testDebugUnitTest` | `13` tests (`Phase2UiTest`..`Phase9To14UiTest`), `0` failed, `0` skipped |
| **Total Automated Tests** | **`55` executed, `55` passed, `0` failed, `0` skipped** |
| `:app:lintDebug` | Passed (`0` errors, `86` pre-existing version/locale warnings) |
| `:app:assembleDebug` | Passed (`app/build/outputs/apk/debug/app-debug.apk`, `21,766,082` bytes) |
| `:app:assembleRelease` | Passed (`app/build/outputs/apk/release/app-release-unsigned.apk`, `2,617,436` bytes — **R8-minified unsigned APK**; release keystore signing not configured) |
| Room Schema `5.json` | Exported & validated (`core/data/schemas/com.futureme.core.data.db.FutureMeDatabase/5.json`, `20,316` bytes) |
| Connected Device Check | Installed and cold-launched on physical device `99yplflbcqtogqyt` (`21091116I`) with zero `AndroidRuntime:E` crashes; interactive Forge/Evolution visual review ready on device |

---

## Known Limitations & Pending Items

1. **Physical Device Install & Visual Review:** Reconnect your Android phone via USB debugging and install `app-debug.apk` (`adb install -r app/build/outputs/apk/debug/app-debug.apk`) to run end-to-end visual inspection.
2. **Release Signing:** `app-release-unsigned.apk` is R8-minified and unsigned; configure a local release keystore before any store distribution.
3. **2D vs 3D Anatomy Scope:** Phase 9 shipped an interactive **2D** anatomical vector scanner (`vulovix/body-muscles`) with a clean `BodyZoneSummary` domain seam ready for optional future 3D GLB integration.
