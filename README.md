# 2028ISMINE — Survey Corps Tactical OS

> **Offline-first Android personal discipline, workout, and study mission tracker** themed around the *Attack on Titan* Survey Corps HUD — minimal words, fast tactical logging, and zero server dependencies.

---

## Visual Showcase (Bundled AOT Scenes)

| Today · Command Stage | Focus · Sortie Mode |
| :---: | :---: |
| ![Command Stage](app/src/main/res/drawable-nodpi/aot_bg_command_levi.webp) | ![Sortie Focus Mode](app/src/main/res/drawable-nodpi/aot_bg_sortie_titan.webp) |
| **Hero HUD**, daily rank, Momentum & Rest Shields, quick steps | **Reboot-safe focus timer** with Horizon progression |

| Physical Missions · Rumbling Push | Chronicle · Dawn Victory | Barracks · Missions & Settings |
| :---: | :---: | :---: |
| ![Physical Missions](app/src/main/res/drawable-nodpi/aot_bg_rumbling_push.webp) | ![Chronicle Victory](app/src/main/res/drawable-nodpi/aot_bg_victory_dawn.webp) | ![Barracks Settings](app/src/main/res/drawable-nodpi/aot_bg_barracks_gear.webp) |
| Art-banner strength & rep cards | **28-Day Sector Map** & dawn morph | Mission editing & local privacy controls |

---

## What It Does (Simply Explained)

Most habit/fitness apps overwhelm you with dashboards, ads, cloud logins, and strict streaks that punish you for resting. **2028ISMINE** keeps everything clean, fast, and stored on your phone:

1. **Today (Tactical HUD):**
   - See your daily progress ring, **Momentum + Rest Shields** (earn `1` auto-shield every `7` conquered days, max `2`, zero guilt on rest days), Steps, and Readiness.
   - Log work in one tap (`+10`, `+25`, `+1`, `+5`, `Finish +X`, or `-` to step down) with haptic feedback and card animations.
   - Tap **Launch Sortie** to run a timestamp-backed focus timer that survives screen lock, process death, and reboots.

2. **Survey Corps Sidebar Navigation:**
   - Swipe from the left edge or tap the top-left menu icon to jump cleanly between **Today**, **Missions**, **Chronicle**, **Body & Training**, **Settings**, and **Rest Day** — no crowded footer bar.

3. **Missions (`+` / `−` / `Edit` / `Delete`):**
   - Create physical or study goals (`1,000 Push-Ups`, `300 DSA Problems`, `300k Steps`, habits).
   - Adjust total targets, daily targets, and deadlines with quick `-10 / -1 / +1 / +10` steppers or delete plans safely via append-only status events.

4. **Chronicle (28-Day Sector Map & Battle Log):**
   - Visual 28-day matrix colored by intensity & rest shields; tap any day tile to inspect logs or backfill past work.
   - Inspect your Battle Log and adjust or void individual entries (`0`) without corrupting history.

5. **Body & Training (2D Muscle Scanner & Evidence Protocols):**
   - Interactive pure-Compose front/back anatomy map showing worked & sore zones, plus curated, citation-backed workout/mobility protocols.

6. **Privacy & Step Tracking:**
   - **100% offline-first:** Room SQLite append-only event log + DataStore preferences (`android:allowBackup="false"`).
   - **Optional Health Connect:** Deduplicates synced daily steps against manual walking entries (`max(healthSteps, manualSteps)`) so steps are never double-counted.
   - **JSON Backup:** Export and restore your full event history locally at any time.

---

## Project Structure

```text
2028ISMINE/
├── app/                   # Jetpack Compose UI, MainActivity Sidebar, MainViewModel, AOT assets & tests
└── core/
    ├── model/             # Pure Kotlin event envelopes, challenges, duel & momentum models
    ├── domain/            # Append-only projection engine, Duel & Momentum math, Health Connect deduplication
    ├── data/              # Room database (events + projections), DataStore, WorkManager, Health Connect adapter
    ├── intelligence/      # Trajectory & consistency analytics (suppressed below 14 active days)
    └── ui/                # Material 3 Dark/Light Survey theme, AGSL shaders, skeleton loaders, 2D Body Map
```

---

## Build & Verification

Requires **JDK 21** and **Android SDK 35** (`minSdk = 26`).

```powershell
# Run all unit, Robolectric Compose UI, lint, and debug APK tasks
.\gradlew.bat :core:model:test :core:domain:test :core:intelligence:test :core:data:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug :app:assembleDebug

# Build R8-minified release APK
.\gradlew.bat :app:assembleRelease
```

---

## Asset & License Notices

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for 2D muscle vector SVG attribution (`Apache-2.0`), typography licenses (`OFL-1.1`), and bundled backdrop credits.
