---
name: wf-db-migration
description: >-
  Use whenever modifying Room entities, indices, or database version in Future Me
  to ensure safe schema export and tested migrations.
---

# Workflow: Room Database Migration

1. Ensure `exportSchema = true` on `FutureMeDatabase` and preserve previous schema JSON files in `schemas/`.
2. Increment the Room database version and author an explicit `Migration(old, new)` object—never use `fallbackToDestructiveMigration()` in release paths.
3. Write a `MigrationTestHelper` test seeding old-version rows and asserting zero data loss after migration.
4. Verify `@Transaction` atomicity between `events` appends and projection updates.
5. Run `./gradlew testDebugUnitTest connectedDebugAndroidTest` (or Robolectric migration test) and report exact pass/fail counts.
