# Future Me --- Updated Antigravity Build Kit

**Product direction:** Hybrid Personal Growth Operating System\
**Intelligence direction:** Advanced, privacy-first, progressively
introduced\
**Target:** Android mobile app (phone-first)\
**Build environment:** Google Antigravity

------------------------------------------------------------------------

## Product vision

Build **Future Me**, an Android mobile app that helps a person manage
their life, make measurable progress, understand their patterns, and
document who they become.

Future Me combines three experiences:

1.  **Personal OS** --- goals and commitments across career, academics,
    health, learning, relationships, finances, and personal growth.
2.  **Growth Engine** --- activity logging, routines, adaptive daily
    planning, reviews, recovery, and evidence-based progress.
3.  **Living Journal** --- *The Unwritten Book*: a private, evolving
    record of days, chapters, decisions, milestones, setbacks, and
    firsts.

An advanced **Intelligence Engine** connects these experiences. It
detects patterns, estimates trajectories, identifies overload, and
recommends useful next actions. It must be transparent about uncertainty
and must never invent activity or present a prediction as a promise.

### Product principles

-   Mobile-first, designed for one-handed use and quick capture.
-   Offline-first. Core features work without an account, backend, or
    internet connection.
-   Private by default. Personal data stays on-device in v1.
-   Evidence over vanity metrics: show what was done, not just streaks
    or scores.
-   Adaptive, not judgmental: missed days and rest are normal parts of
    life.
-   Explainable intelligence: show why a recommendation or forecast was
    produced.
-   User control: users can edit goals, correct logs, dismiss
    suggestions, export data, and disable intelligent features.
-   Calm design: no guilt, shame, streak panic, manipulative
    notifications, or noisy gamification.

------------------------------------------------------------------------

# A. `AGENTS.md`

Save this section as `AGENTS.md` in the project root.

``` markdown
# Project: Future Me — Android Personal Growth OS

## Product
A phone-first Android app combining personal life management, adaptive growth planning,
a private life journal, and an explainable intelligence engine.

## Stack
- Android
- Kotlin
- Jetpack Compose + Material 3
- Room
- Kotlin Coroutines + Flow
- WorkManager for deferrable background work
- Health Connect for optional health/step integration
- Android DataStore for app preferences
- Local files for export/import and optional encrypted backup

Use stable, compatible dependency versions. Do not add a dependency without explaining why.

## Architecture
Use a modular, testable architecture:
- presentation: Compose screens, UI state, navigation
- domain: pure Kotlin models, use cases, policies, calculations
- data: Room, repositories, import/export, platform integrations
- intelligence: feature extraction, baseline models, forecasting and recommendation policies

Domain and intelligence calculations must not depend on Android APIs.
Keep UI, persistence, business rules, and ML inference separate.

## Source of truth
Use an append-only event history as the source of truth.
A suggested event envelope:
- id
- eventType
- occurredAtUtc
- recordedAtUtc
- zoneId
- source
- goalId (optional)
- lifeAreaId (optional)
- payloadVersion
- typed payload / validated event-specific fields
- note (optional)

Corrections are new correction events or explicit superseding events; do not silently rewrite history.
Progress, streaks, summaries, forecasts, and journal pages are derived views, not authoritative facts.
Use database transactions for multi-record changes.

## Mobile and offline requirements
- The app must launch and provide core functionality offline.
- No login or backend is required in v1.
- Handle process death, device restart, timezone changes, daylight-saving changes, and app upgrades.
- Use persisted timestamps for timers; never rely on a counter that only increments while the app is open.
- Use WorkManager only for work that can be deferred; do not promise exact-time execution from it.
- Request permissions only when a user starts the related feature.
- If Health Connect permission is denied or unavailable, manual logging must still work.
- Avoid excessive battery use and background polling.

## Intelligence requirements
- Begin with transparent rules and statistical baselines.
- Introduce advanced forecasting only after reliable, sufficient user data exists.
- Prefer on-device inference and local models where practical.
- No cloud AI, paid API, or external data transfer in v1.
- Every insight must identify the evidence and time window behind it.
- Show confidence/uncertainty; suppress forecasts when data is insufficient.
- Never fabricate missing data, goals, achievements, or explanations.
- Allow users to disable intelligence features and delete derived model data.
- ML must be evaluated against simple baselines on held-out time periods before release.

## Privacy and security
- Local-first and private by default.
- No advertising SDKs, trackers, or analytics by default.
- Do not log sensitive journal content.
- Provide export, import, and clear-data controls.
- Design optional encrypted backup as a later capability; explain key recovery limitations.
- Use Android platform security practices and avoid storing secrets in source control.

## Engineering rules
- Plan before editing. Work one phase and one vertical slice at a time.
- Before implementation, show the plan, architecture impact, data model, UI states, and test cases.
- Do not silently change product requirements or existing data contracts.
- Write unit tests for domain calculations, date/time boundaries, forecast logic, and event handling.
- Add migration tests for Room schema changes.
- Add UI tests for critical flows and accessibility checks.
- Never ship fake/sample data in release builds.
- Check official Android and library documentation; never invent APIs.
- After each task, report files changed, how to test, test results, risks, and any follow-up work.
- Explain non-obvious design choices briefly so the developer learns.
- Do not implement future phases early without approval.
```

------------------------------------------------------------------------

# B. Master prompt for Antigravity Planning mode

Paste this into Antigravity with **Planning** mode selected.

``` text
You are the senior Android architect and product engineer for "Future Me".

PRODUCT VISION
Build a phone-first Android app that combines:
1. A Personal OS for managing life areas and goals.
2. A Growth Engine for logging, adaptive planning, routines, and reflection.
3. The Unwritten Book, a private journal generated from real activity and user reflections.
4. An advanced but explainable Intelligence Engine for pattern detection, forecasting,
   overload detection, and personalized recommendations.

The app should feel calm, thoughtful, premium, and personal—not like a generic habit tracker.
It should help the user understand their trajectory without guilt or pressure.

PLATFORM AND STACK
- Native Android mobile app.
- Kotlin, Jetpack Compose, Material 3.
- Room, Coroutines/Flow, WorkManager where appropriate.
- Health Connect as an optional integration.
- Offline-first, no account or backend in v1.
- Local data storage and on-device intelligence wherever practical.

CORE PRODUCT LOOP
Set an intention -> break it into measurable goals -> plan realistically ->
log activity or evidence -> update the current trajectory -> receive one useful next action ->
reflect on the day -> learn from patterns over time.

PRIMARY NAVIGATION
1. Today
   - Two-timeline trajectory: current pace vs intended commitment.
   - One recommended next action with a short explanation.
   - Quick log actions.
   - Today's plan, progress, and a gentle recovery option.
2. Life
   - Life areas: Career, Academics, Health, Learning, Personal Growth, and user-created areas.
   - Goals, deadlines, milestones, and relationships between goals and evidence.
   - A balanced view; do not reduce a person's life to one score.
3. Plan
   - Daily and weekly commitments.
   - Adaptive plan for normal, busy, exam, travel, and recovery days.
   - User can accept, edit, snooze, or dismiss recommendations.
4. Timer & Log
   - Focus, gym, study, reading, custom sessions.
   - Reliable across process death, screen-off, and device restart.
   - Manual activity logging and backfilling.
5. Proof
   - Evidence of completed work: notes, links, problem IDs, project URLs, workout details,
     course modules, and other user-defined proof.
   - Distinguish verified/imported evidence from user-entered claims.
6. Unwritten Book
   - Daily pages generated only from actual events and user reflections.
   - Monthly chapters named by the user.
   - Firsts, milestones, turning points, and year-end letter comparison.
7. Review
   - Weekly and monthly reflection.
   - Planned vs actual, patterns, overload signals, and one suggested adjustment.
   - User can add their own interpretation.
8. Settings & Data
   - Privacy, permissions, notifications, backup/export/import, accessibility,
     intelligence controls, and data deletion.

THE TWO-TIMELINE IDENTITY
The memorable visual is two lines from today to 31 December 2027:
- Solid line: estimated current trajectory based on actual evidence.
- Dashed line: intended trajectory based on the user's chosen commitments.
- The distance between them communicates the gap.
- Logging meaningful work visibly updates the solid line.
- The chart must explain its assumptions and avoid implying certainty.
- Support different goals and life areas; do not create a misleading single life score.

INTELLIGENCE ENGINE — ADVANCED DIRECTION
Build intelligence progressively:
Level 1: deterministic rules and transparent calculations.
Level 2: statistical trend analysis, moving averages, variability, and change detection.
Level 3: personalized forecasting and recommendation ranking.
Level 4: optional on-device ML models after evaluation proves they outperform simple baselines.

Intelligence capabilities:
- Estimate likely goal completion ranges, not guaranteed dates.
- Detect when goals are overcommitted or consistently under-planned.
- Identify sustainable activity patterns and likely schedule friction.
- Recommend one next action based on deadline, importance, recent activity, available time,
  user-selected priorities, and recovery needs.
- Detect meaningful changes in consistency without shaming the user.
- Suggest a smaller plan after a gap; never create a backlog pile.
- Surface skill/topic gaps only when there is real evidence to support them.
- Explain every recommendation: "Suggested because..." with relevant evidence and date range.
- Show "not enough data" when appropriate. Start with at least 14 days before basic forecasts;
  require more data for personalized ML.
- Allow users to inspect, dismiss, correct, and disable insights.
- Keep all personal inference on-device in v1.

Do not add a chatbot merely to make the app appear intelligent.
Do not use an LLM to invent journal entries or motivational messages.
Use deterministic templates for journal writing. Any future generative feature must be opt-in,
grounded in the user's own data, and clearly labelled as generated.

GOALS AND LIFE AREAS
Each goal should support:
- title, description, life area, reason/why, unit, target, baseline, deadline,
  daily/weekly quota, priority, schedule, minimum viable action, rest policy, and status.
- milestones and evidence links.
- forecast status and uncertainty, when enough data exists.
- pause, resume, archive, and edit history.

DAILY ADAPTATION
Support:
- normal days
- busy days
- exam/deadline periods
- travel days
- planned rest days
- sick/recovery days
- comeback after a gap

The user remains in control. Recommendations are suggestions, not automatic changes to commitments.

UNWRITTEN BOOK
- A daily page is derived from the event history and user-authored reflections.
- Show only facts supported by events or user input.
- Missing days are quiet, not red or shameful.
- Monthly chapters are named by the user.
- Milestones and firsts get dedicated pages.
- Day-one letter is the foreword; year-end review compares the letter with what happened.
- Provide editing controls for user-authored reflections and clear labels for generated summaries.

DESIGN DIRECTION
- Distinctive, calm, premium dark-first interface.
- Keep the original two-timeline visual identity.
- Suggested palette:
  Night #14213D, Panel #1F2F54, Paper #EEF1F7,
  Signal #FFC857, Promise #8EC5FF, Rest #B8A4E3.
- Fraunces for reflective/editorial moments; Inter for controls and numbers, if licensing
  and Android font integration are handled correctly.
- Large readable touch targets, thumb-friendly quick logging, responsive layouts,
  dark/light theme support, and reduced-motion support.
- Motion should be purposeful; the trajectory line may animate after a real log.
- Avoid clutter, excessive cards, badges, streak flames, and gamified pressure.
- Design for phone screens first; support larger screens gracefully.

IMPORTANT NON-FUNCTIONAL REQUIREMENTS
- Offline core functionality.
- Reliable event persistence and database migrations.
- Timezone-safe date calculations.
- Robust timer recovery after process death and reboot.
- Accessible labels, contrast, font scaling, and screen-reader support.
- Battery-conscious background work.
- Export/import with validation and schema versioning.
- No fake data in release builds.
- No network dependency for core features.

BUILD PROCESS
Do not start coding immediately.
First inspect the repository and report its current state.
Then produce:
1. Product scope and assumptions.
2. Screen map and navigation flow.
3. Architecture and module boundaries.
4. Room schema and event types.
5. Domain use cases.
6. Intelligence roadmap and data sufficiency rules.
7. Privacy and permission plan.
8. Phase-by-phase implementation plan.
9. Unit, integration, migration, UI, and accessibility test plan.
10. Risks, trade-offs, and unresolved questions.

Implement Phase 1 only after the plan is reviewed and approved.
Work in small vertical slices. Run tests after each slice. Do not skip phases or build
future features prematurely. At the end of each task, report changed files, test commands,
results, known risks, and what should be done next.
```

------------------------------------------------------------------------

# C. Product experience and screen specification

## 1. Today --- the trajectory

The home screen should answer three questions quickly: - Where am I
heading at my current pace? - What matters most today? - What is one
useful action I can take now?

Components: - Two-timeline chart. - Current trajectory summary with
confidence. - One next action and its reason. - Quick log controls. -
Today's plan and remaining capacity. - Quiet access to rest or a smaller
action.

## 2. Life --- the whole-person view

Initial life areas: - Career & Technology - Academics - Health &
Fitness - Learning - Personal Growth - Relationships & Community -
Finance (optional, user-created goals only; no bank integration in v1)

Allow users to add, rename, archive, and reorder areas. Avoid a
composite "life score".

## 3. Plan --- adaptive commitments

Plan around actual available time and user-defined constraints. A day
can be normal, busy, exam-focused, travel, rest, or recovery. The app
should scale commitments rather than label a day as a failure.

## 4. Timer & Log

Timer categories are configurable. Persist start time, pause intervals,
and completion state. Calculate elapsed time from timestamps. On
reopening, reconcile the session and ask the user to confirm unusual or
incomplete sessions rather than silently inventing duration.

## 5. Proof --- evidence of work

Evidence can include a note, URL, repository, commit hash,
course/module, problem reference, workout detail, or attachment
reference. Store source and timestamp. Never claim that a URL, commit,
or external achievement has been verified unless the app actually
verified it.

## 6. The Unwritten Book

Daily pages are generated from actual event records and optional user
reflections. Use templates in v1. The user can edit personal writing.
Generated summaries must be labelled and traceable to their source
events.

## 7. Review

Weekly review: - planned vs completed - time and activity by life area -
goals progressing, paused, or at risk - rest and recovery - one proposed
adjustment - user's own reflection

Monthly review adds chapter naming, firsts, milestones, and a comparison
with the previous month.

------------------------------------------------------------------------

# D. Features and priority

  -----------------------------------------------------------------------
  Feature                 Priority                Notes
  ----------------------- ----------------------- -----------------------
  Life areas and goals    Core                    No single life score

  Append-only event       Core                    Source of truth
  history                                         

  Manual logging and      Core                    Fast, low-friction
  backfill                                        capture

  Two-timeline trajectory Core                    Explain assumptions

  One next action         Core                    User-controlled

  Reliable timer          Core                    Timestamp-based
                                                  recovery

  Proof and evidence      Core                    Distinguish evidence
  links                                           types

  Rest, exam, busy and    Core                    No guilt or backlog
  recovery modes                                  

  Unwritten Book          Core experience         Template-generated from
                                                  real data

  Weekly/monthly review   Core                    Planned vs actual

  Milestones and firsts   Core                    Evidence-linked

  Decision journal        Next                    Record decision,
                                                  reason, expectation,
                                                  outcome

  Pattern and trend       Next                    Transparent statistics
  detection                                       

  Forecast ranges         Next                    Only with sufficient
                                                  data

  On-device ML            Later                   Must beat simple
                                                  baselines

  Health Connect          Later                   Optional permission

  Home-screen widget      Later                   Fast logging

  Encrypted backup        Later                   User-controlled
                                                  key/recovery design

  Cloud sync and social   Excluded from v1        Revisit only with a
  feed                                            clear need

  Chatbot                 Excluded from v1        Not required for
                                                  intelligence
  -----------------------------------------------------------------------

------------------------------------------------------------------------

# E. Data model and intelligence boundaries

## Event model

Use a stable event envelope with event-specific typed payloads. Initial
event types may include: - GoalCreated / GoalUpdated / GoalPaused /
GoalResumed / GoalArchived - ActivityLogged / ActivityCorrected -
TimerStarted / TimerPaused / TimerResumed / TimerCompleted - PlanCreated
/ PlanAdjusted / PlanAccepted / PlanDismissed - RestDayPlanned -
ReflectionAdded / ReflectionEdited - MilestoneReached - DecisionRecorded
/ DecisionReviewed - EvidenceAttached

Keep event schemas versioned. Do not store derived forecasts as truth.
If cached for performance, mark them as disposable, timestamped derived
data that can be recomputed.

## Intelligence data flow

Raw user events -\> validated domain facts -\> time-windowed features
-\> baseline/statistical analysis -\> optional local ML inference -\>
explanation and recommendation -\> user feedback.

Keep the following separate: - facts: what the user logged or explicitly
entered - derived metrics: calculations from facts - predictions:
uncertain estimates about future outcomes - recommendations: suggested
actions based on goals and constraints - generated prose: templates or
optional generated summaries

Never mix these categories in the UI.

## Forecasting rules

-   Under 14 days of usable history: no reliability claim; show
    "building your baseline".
-   Basic statistical forecasts require sufficient observations and
    reasonably consistent logging.
-   ML forecasts require more data, time-based train/test separation,
    and comparison against a simple baseline such as a moving average or
    quota-based estimate.
-   Show a range or confidence band where supportable.
-   Display data coverage, forecast horizon, and last-updated date.
-   If the model performs worse than the baseline, do not ship it.
-   Do not infer health diagnoses or make medical recommendations.

------------------------------------------------------------------------

# F. Updated implementation phases

  -------------------------------------------------------------------------
  Phase                   Scope                     Definition of done
  ----------------------- ------------------------- -----------------------
  0                       Repository inspection,    Plan, schema, screen
                          product plan,             flow, risks and tests
                          architecture, design      approved
                          system                    

  1                       Foundation: Room, event   Domain and migration
                          log, life areas, goals,   tests pass; data
                          manual logging, backfill  survives restart

  2                       Today, two timelines,     Timer recovers
                          timer, quick log, one     correctly after process
                          next action               death; core flow works
                                                    offline

  3                       Adaptive planning,        Recommendations respect
                          exam/busy/rest/recovery   constraints; no backlog
                          modes, notifications      pile after gaps

  4                       Proof, milestones,        Journal facts trace to
                          Unwritten Book,           events; user writing
                          weekly/monthly review,    remains editable
                          decision journal          

  5                       Reliability,              Export/import
                          accessibility,            round-trip succeeds;
                          export/import, privacy    migration and
                          controls                  accessibility checks
                                                    pass

  6                       Intelligence foundations: Every insight is
                          features, trends,         traceable;
                          baselines, explanations   insufficient-data
                                                    states tested

  7                       Advanced forecasting and  Time-based held-out
                          optional on-device ML     evaluation beats
                                                    baseline; model is
                                                    optional and local

  8                       Optional integrations:    Permission-denied path
                          Health Connect, widget,   works; battery and
                          encrypted backup          recovery tests pass
  -------------------------------------------------------------------------

Build only the current phase. Each phase should be split into reviewable
vertical slices.

------------------------------------------------------------------------

# G. Test strategy

## Domain tests

-   Goal progress and quota calculations.
-   Event ordering, duplicate handling, correction and superseding.
-   Daily/weekly boundaries, timezone changes, daylight-saving
    transitions.
-   Rest days, paused goals, exam periods, and backfilled logs.
-   Forecast sufficiency, uncertainty, missing data, and outlier
    handling.
-   Recommendation ranking and user-dismissed suggestions.

## Android and persistence tests

-   Room persistence across app restart and process death.
-   Database migration from every supported prior schema.
-   Timer recovery after process death and device reboot.
-   Offline launch and offline logging.
-   Permission denied, revoked, and unavailable paths.
-   WorkManager retry and duplicate-work behavior.

## UI and accessibility tests

-   Onboarding and first-goal creation.
-   Quick log in a few taps.
-   Today screen on small and large phones.
-   Font scaling, TalkBack labels, contrast, and reduced motion.
-   Empty, loading, error, insufficient-data, and offline states.

## Intelligence evaluation

-   Use chronological train/validation/test splits; never randomly mix
    future observations into training data.
-   Compare each model with simple baselines.
-   Evaluate forecast error, calibration, coverage, and stability.
-   Test sparse, inconsistent, and changed-routine data.
-   Do not release a model that cannot demonstrate useful improvement.

------------------------------------------------------------------------

# H. Antigravity operating workflow

1.  Create an empty Android project folder and save section A as
    `AGENTS.md`.
2.  Open the project in Antigravity and select Planning mode.
3.  Paste section B. Ask Antigravity to inspect the repository before
    proposing edits.
4.  Review the plan, architecture, schema, screen flow, and test cases.
5.  Approve Phase 0, then Phase 1 only.
6.  Build one small vertical slice at a time.
7.  Run unit tests, Android tests, lint, and build checks after each
    slice.
8.  Run the app on an Android emulator and a physical phone before
    closing a phase.
9.  Review the diff and data migrations; commit after each completed
    slice.
10. Before moving to the next phase, use the review prompt below.

Do not ask Antigravity to build the entire app in one prompt. Keep it in
Planning mode for planning and use its implementation workflow only
after approving a bounded task.

------------------------------------------------------------------------

# I. Review prompt after every phase

``` text
Review this phase as a strict senior Android engineer, product reviewer, and privacy reviewer.

Do not edit anything yet.

Inspect:
1. Functional correctness and acceptance criteria.
2. Event integrity, duplicate events, corrections, and data-loss risks.
3. Room schema and migration safety.
4. Timezone, date-boundary, timer, process-death, and reboot behavior.
5. Offline behavior, permission-denied paths, battery use, and background work.
6. Accessibility, small-screen layout, touch targets, and reduced motion.
7. Privacy, local data exposure, export/import, and sensitive logging.
8. Intelligence correctness, data sufficiency, uncertainty, and explanation quality.
9. Unit, integration, migration, UI, and regression test coverage.

Rank findings by severity:
- Critical: data loss, privacy breach, incorrect user-facing facts.
- High: broken core flow or materially misleading forecast.
- Medium: degraded usability or missing edge-case coverage.
- Low: polish or maintainability.

For every finding, provide the file, evidence, impact, and recommended fix.
Then state whether the phase meets its definition of done.
Do not claim a test passed unless you ran it and can show the result.
```

------------------------------------------------------------------------

# J. Release principles

Before a public release: - No fake/sample data in production. - No
account or backend required for core functionality. - Clear privacy and
data-retention explanation. - Export/import tested on real devices. -
Database migrations tested from supported versions. - Forecasts clearly
labelled as estimates. - ML can be disabled without breaking the app. -
App remains useful with no Health Connect permission. - Test on multiple
screen sizes and Android versions. - Provide a clear way to report bugs
and recover user data.

**North star:** Future Me should help someone see the distance between
their present reality and their chosen direction, understand why that
distance exists, and take one realistic step today.
