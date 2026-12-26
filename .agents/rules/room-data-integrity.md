---
trigger: glob
globs: "**/data/**, **/database/**, **/model/**"
---

# Room & Data Integrity Rules

- The `events` table is strictly append-only; corrections create new events referencing `supersedesEventId`.
- Wrap multi-table event + projection writes inside a single Room `@Transaction`.
- Persist `occurredAtUtc` (`Long` epoch millis), `recordedAtUtc`, and `zoneId` (`String` IANA ID) on every time-sensitive record.
- Set `exportSchema = true` on `RoomDatabase`, commit schema JSONs under `schemas/`, and implement + test a `Migration` for every version bump (never use `fallbackToDestructiveMigration` in release).
- Never log personal notes, check-in feelings, health values, or imported companion-app payloads via `Log` or crash reporters.
- Never seed fake user progress in release builds.
