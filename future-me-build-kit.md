# Future Me: Antigravity build kit

## How to use
1. Make an empty project folder. Save section A as `AGENTS.md` in its root.
2. In Antigravity, choose **Planning** mode. Paste section B.
3. Read the implementation plan and comment on it before approving.
4. Build one phase at a time (section E). Run it on your phone and commit after each.

## A. AGENTS.md

```markdown
# Project: Future Me (personal growth app)
Stack: Android, Kotlin, Jetpack Compose, Room, Coroutines/Flow. Offline first. No backend or login in v1.

Architecture
- ui -> domain -> data. Domain is pure Kotlin with no Android imports.
- One append-only Event log (id, type, amount, unit, startUtc, endUtc, zoneId, source, goalId?).
  Corrections are new events. Progress, streaks and forecasts are derived, never stored as truth.
- Steps come from Health Connect. The app must work if permission is denied.

Rules
- Plan before editing. Small changes, one feature at a time.
- Unit tests for every domain calculation, including timezone and date edges.
- No new dependency without stating why. No secrets in the repo.
- Never fake data in release builds. Never invent an API; check official docs.
- After each task: list files changed, how to test, and what could break.
- Explain any non-obvious design choice in 3 lines so I learn it.
```

## B. Master prompt

```text
Build "Future Me", an Android app where I see the person I will be on 31 December 2027
if I keep my current pace, next to the person I said I wanted to be.

Core loop: set goal -> log activity (manual, timer, steps) -> app updates my trajectory
-> it gives me ONE next action for today.

Screens
1. Today: the trajectory view, one next action, quick log buttons.
2. Goals: target, unit, deadline, daily quota, forecast finish date.
3. Timer: gym, DSA, course, custom. Survives app restart and screen off.
4. Proof: history of finished work, notes, LeetCode problems, project links.
5. Review: weekly planned vs actual, one suggested change.

Future Me behaviour
- Messages are built from my real logs using templates, not an LLM.
- Honest and calm. No insults, guilt or streak panic.
- Rest and sick days are planned, and do not break progress.
- With under 14 days of data, say the forecast is not reliable yet.

Start with Phase 1 only. Show the plan, data model and test cases before writing code.
```

## C. Theme: two timelines

The memorable element is two lines from today to 31 December 2027. **Solid** is where you are heading. **Dashed** is where you promised to be. The gap between them is the message. Logging work visibly bends the solid line. Everything else stays quiet.

| Token | Value | Use |
|---|---|---|
| Night | `#14213D` | background |
| Panel | `#1F2F54` | cards |
| Paper | `#EEF1F7` | text |
| Signal | `#FFC857` | your current line |
| Promise | `#8EC5FF` | target line |
| Rest | `#B8A4E3` | planned rest |

- Type: Fraunces for Future Me's messages, Inter for controls and numbers.
- Today layout: timelines on top, next action below, log buttons at thumb height.
- Motion: only the line bending after a log. Respect reduced motion.
- Sample message: "At this pace you finish 620 of 1,000 problems. One more a day closes most of the gap." (The app must calculate these numbers.)

## D. Features worth adding

| Feature | Why |
|---|---|
| Letter on day one, unlocked 31 Dec | Gives the theme real meaning |
| "Why" line on every goal | Shown when you're slipping |
| Minimum day (1 problem, 10 push-ups) | Bad days don't become zero days |
| Spaced re-solve queue | Tests what you remember |
| Skill map built from proof | Shows weak DSA and data science topics |
| Burnout guard | Warns when targets are stacked too high |
| Export and import to JSON | A year of data must survive a lost phone |

Skip for now: social feed, chatbot, cloud sync, badges.

## E. Phases and done tests

| Phase | Build | Done when |
|---|---|---|
| 1 | Event log, goals, manual log, quota | Domain tests pass; data survives restart |
| 2 | Timer, Today screen, timelines | A 45-minute session is right after killing the app |
| 3 | Health Connect steps | Works with permission granted and denied |
| 4 | Review, rest days, re-solve queue, export | Export then import restores everything |
| 5 | ML forecast (optional) | Beats a 14-day average on held-out weeks |

## F. Review prompt, after every phase

```text
Review this phase as a strict senior Android engineer. Find bugs, data-loss risks,
timezone errors, battery problems and untested paths. Rank by severity. Don't edit yet.
```

## G. The Unwritten Book
The year is an autobiography with 365 blank pages. It reuses the Event log and replaces the plain Review screen.

- Each day becomes a page, written by templates from real events. A small forecast line sits at its foot.
- Rest and missed days are short and calm, never red.
- Each month is a chapter that I name after reading it.
- Firsts get their own page (first unaided medium problem, first 30 push-ups, first deployed model).
- The day-one letter is the foreword; the last chapter compares it with what happened.
- Today keeps the two timelines, with today's page underneath.

## H. Daily-use needs
| Need | Done when |
|---|---|
| 10-second logging | Home screen widget or one tap repeats a usual activity |
| Forgot to log | Past days can be added, marked "added later" |
| Exam mode | Targets shrink for chosen dates and the forecast updates |
| Comeback after a gap | One small action is offered, with no backlog pile |
| Quiet by default | At most one reminder a day, at a time I choose |

Phase order: 10-second logging and backfill in Phase 1-2; the book, exam mode and comeback in Phase 4.
