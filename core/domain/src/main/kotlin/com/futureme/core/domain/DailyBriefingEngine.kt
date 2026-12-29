package com.futureme.core.domain

import com.futureme.core.model.BriefingVariant
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.DailyBriefing
import com.futureme.core.model.DayResult
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.LaunchGateState
import com.futureme.core.model.MissionDayStatus
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.TimeOfDayBucket
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.ceil

/**
 * Pure-Kotlin gate and template generator for Daily Briefing, First Launch, and v0.1->v0.2 Upgrade.
 * Grounded strictly in persisted events and DuelEngine evaluations — never invents facts.
 */
class DailyBriefingEngine(
    private val duelEngine: DuelEngine = DuelEngine(),
    private val projectionEngine: EventProjectionEngine = EventProjectionEngine()
) {

    fun resolveLaunchGateState(
        hasExistingData: Boolean,
        onboardingCompleted: Boolean,
        upgradeSetupCompleted: Boolean,
        lastBriefingDateIso: String?,
        today: LocalDate
    ): LaunchGateState {
        if (!onboardingCompleted && !hasExistingData) {
            return LaunchGateState.FIRST_LAUNCH
        }
        if (hasExistingData && !upgradeSetupCompleted) {
            return LaunchGateState.UPGRADE_SETUP
        }
        val todayIso = today.toString()
        if (lastBriefingDateIso != todayIso) {
            return LaunchGateState.DAILY_BRIEFING
        }
        return LaunchGateState.READY
    }

    fun buildBriefing(
        events: List<EventEnvelope>,
        today: LocalDate,
        nowTime: LocalTime,
        zoneId: ZoneId = ZoneId.systemDefault(),
        personaMode: PersonaMode = PersonaMode.IDEAL_FUTURE_SELF,
        isRestModeToday: Boolean = false,
        harshLanguageDisabled: Boolean = false
    ): DailyBriefing {
        val bucket = resolveTimeBucket(nowTime)
        val greeting = when (bucket) {
            TimeOfDayBucket.MORNING -> "Good morning"
            TimeOfDayBucket.AFTERNOON -> "Good afternoon"
            TimeOfDayBucket.EVENING -> "Good evening"
        }

        val state = projectionEngine.project(events)
        val activeChallenges = state.challenges.filter { it.status == ChallengeStatus.ACTIVE }
        val completedCount = state.challenges.count { it.status == ChallengeStatus.COMPLETED }
        val todayDuel = duelEngine.evaluateDay(events, targetDate = today, today = today, zoneId = zoneId)
        val yesterday = today.minusDays(1L)
        val yesterdayDuel = duelEngine.evaluateDay(events, targetDate = yesterday, today = today, zoneId = zoneId)

        val validActivities = state.activities.filter { !it.isSuperseded }
        val lastActiveDate = validActivities
            .map { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
            .maxOrNull()
        val inactiveDays = if (lastActiveDate != null && !lastActiveDate.isAfter(today)) {
            java.time.temporal.ChronoUnit.DAYS.between(lastActiveDate, today).toInt()
        } else {
            0
        }

        val templateSeed = (today.dayOfYear + events.size).coerceAtLeast(0)

        // 1. No active missions -> invite creation without fabricating goals
        if (activeChallenges.isEmpty()) {
            val (headline, prompt) = when (personaMode) {
                PersonaMode.IDEAL_FUTURE_SELF ->
                    "Define Your Next Standard" to
                        "You have no active missions right now. Pick one measurable discipline target you actually want to pursue today."
                PersonaMode.DARK_ALTER_EGO ->
                    if (harshLanguageDisabled) {
                        "No Active Target Set" to
                            "Your arena is empty. Choose one concrete mission and set a realistic starting target to win today."
                    } else {
                        "An Empty Arena Cannot Forge You" to
                            "Zero active missions are running. Name one discipline you refuse to drift on and set your starting number."
                    }
            }
            return DailyBriefing(
                dateIso = today.toString(),
                timeBucket = bucket,
                greeting = greeting,
                personaMode = personaMode,
                variant = BriefingVariant.EMPTY_NO_MISSIONS,
                headline = headline,
                challengePrompt = prompt,
                factsSummary = if (completedCount > 0) {
                    "$completedCount completed mission${if (completedCount == 1) "" else "s"} on record; 0 active missions."
                } else {
                    "0 active missions currently tracked."
                }
            )
        }

        // Primary mission for today: prioritize open duel missions, else first active mission
        val openMissionState = todayDuel.missionStates
            .filter { it.status == MissionDayStatus.OPEN }
            .minByOrNull { it.actualQuantity / it.savedRivalTarget.coerceAtLeast(1.0) }
            ?: todayDuel.missionStates.firstOrNull { it.status != MissionDayStatus.EXCLUDED_STARTS_TOMORROW }
            ?: todayDuel.missionStates.firstOrNull()

        val primaryChallenge = openMissionState?.challenge ?: activeChallenges.first()
        val targetVal = openMissionState?.savedRivalTarget
            ?: EventProjectionEngine.deriveEffectiveStartingTarget(primaryChallenge)
        val targetQtyText = formatWholeOrOneDecimal(targetVal)
        val targetBanner = "$targetQtyText ${primaryChallenge.unitLabel} to win today"

        // 2. Rest day briefing
        if (isRestModeToday || todayDuel.result == DayResult.REST) {
            val (headline, prompt) = when (personaMode) {
                PersonaMode.IDEAL_FUTURE_SELF ->
                    "Recovery Day Brief" to
                        "Rest is active for today. Protect recovery intentionally and return with clean form when ready."
                PersonaMode.DARK_ALTER_EGO ->
                    if (harshLanguageDisabled) {
                        "Intentional Recovery Mode" to
                            "Today is marked for rest. Recover cleanly so tomorrow's standard stays sharp."
                    } else {
                        "Recover With Intent, Not Guilt" to
                            "Rest is logged today. True discipline knows when to hold the line and rebuild capacity for tomorrow."
                    }
            }
            return DailyBriefing(
                dateIso = today.toString(),
                timeBucket = bucket,
                greeting = greeting,
                personaMode = personaMode,
                variant = BriefingVariant.REST_DAY,
                headline = headline,
                challengePrompt = prompt,
                primaryMissionId = primaryChallenge.id,
                primaryMissionTitle = primaryChallenge.title,
                rivalTargetText = "Rest active · ${activeChallenges.size} active mission${if (activeChallenges.size == 1) "" else "s"}",
                factsSummary = "Rest mode active on ${today}; ${activeChallenges.size} active mission${if (activeChallenges.size == 1) "" else "s"} preserved without loss."
            )
        }

        // 3. Real milestone or yesterday duel win
        if (yesterdayDuel.result == DayResult.WIN || completedCount > 0 && inactiveDays <= 1) {
            val winVariantsIdeal = listOf(
                "Yesterday held. Keep the standard quiet and repeatable: hit $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win today.",
                "Momentum comes from unspectacular consistency. Match $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win today."
            )
            val winVariantsDark = if (harshLanguageDisabled) {
                listOf(
                    "Yesterday's duel held. Step up to $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win today.",
                    "Your baseline is climbing. Complete $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win today."
                )
            } else {
                listOf(
                    "You won yesterday's duel against your own record. Now clear $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win today.",
                    "Yesterday proved you could hold your line. Do not coast — hit $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win today."
                )
            }
            val headline = if (personaMode == PersonaMode.IDEAL_FUTURE_SELF) {
                if (yesterdayDuel.result == DayResult.WIN) "Yesterday's Standard Held" else "Milestone Carried Forward"
            } else {
                if (yesterdayDuel.result == DayResult.WIN) "Duel Won — Raise the Bar" else "Keep Pressure on the Standard"
            }
            val prompt = if (personaMode == PersonaMode.IDEAL_FUTURE_SELF) {
                winVariantsIdeal[templateSeed % winVariantsIdeal.size]
            } else {
                winVariantsDark[templateSeed % winVariantsDark.size]
            }
            return DailyBriefing(
                dateIso = today.toString(),
                timeBucket = bucket,
                greeting = greeting,
                personaMode = personaMode,
                variant = BriefingVariant.MILESTONE,
                headline = headline,
                challengePrompt = prompt,
                primaryMissionId = primaryChallenge.id,
                primaryMissionTitle = primaryChallenge.title,
                rivalTargetText = targetBanner,
                factsSummary = buildFactsSummary(
                    yesterdayDuelResult = yesterdayDuel.result,
                    yesterdayDateIso = yesterday.toString(),
                    completedMissions = completedCount,
                    inactiveDays = inactiveDays,
                    activeCount = activeChallenges.size
                )
            )
        }

        // 4. Real setback / missed yesterday / inactivity gap
        if (yesterdayDuel.result == DayResult.LOSS || inactiveDays >= 3) {
            val reasonFact = if (yesterdayDuel.result == DayResult.LOSS) {
                "Yesterday ($yesterday) closed short of target."
            } else {
                "$inactiveDays days since your last logged activity."
            }
            val idealSetbacks = listOf(
                "$reasonFact Reset cleanly without chasing lost numbers — focus on $targetQtyText ${primaryChallenge.unitLabel} for ${primaryChallenge.title} to win today.",
                "$reasonFact Rebuild rhythm one real session at a time: clear $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win today."
            )
            val darkSetbacks = if (harshLanguageDisabled) {
                listOf(
                    "$reasonFact Leave yesterday behind and hit $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win today.",
                    "$reasonFact Reclaim momentum today with $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title}."
                )
            } else {
                listOf(
                    "$reasonFact Drift stops when you draw a hard line today: match $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win.",
                    "$reasonFact No excuses and no reckless compensation — answer today with $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title}."
                )
            }
            val headline = if (personaMode == PersonaMode.IDEAL_FUTURE_SELF) {
                "Clean Return to Baseline"
            } else {
                "Answer the Setback Today"
            }
            val prompt = if (personaMode == PersonaMode.IDEAL_FUTURE_SELF) {
                idealSetbacks[templateSeed % idealSetbacks.size]
            } else {
                darkSetbacks[templateSeed % darkSetbacks.size]
            }
            return DailyBriefing(
                dateIso = today.toString(),
                timeBucket = bucket,
                greeting = greeting,
                personaMode = personaMode,
                variant = BriefingVariant.SETBACK_RECOVERY,
                headline = headline,
                challengePrompt = prompt,
                primaryMissionId = primaryChallenge.id,
                primaryMissionTitle = primaryChallenge.title,
                rivalTargetText = targetBanner,
                factsSummary = buildFactsSummary(
                    yesterdayDuelResult = yesterdayDuel.result,
                    yesterdayDateIso = yesterday.toString(),
                    completedMissions = completedCount,
                    inactiveDays = inactiveDays,
                    activeCount = activeChallenges.size
                )
            )
        }

        // 5. Default active duel briefing
        val idealPrompts = listOf(
            "Focus first on ${primaryChallenge.title}: log $targetQtyText ${primaryChallenge.unitLabel} to win today's duel.",
            "Steady execution beats sporadic intensity. Complete $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win today."
        )
        val darkPrompts = if (harshLanguageDisabled) {
            listOf(
                "Today's target is live: $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win.",
                "Lock in ${primaryChallenge.title} first — hit $targetQtyText ${primaryChallenge.unitLabel} to win today."
            )
        } else {
            listOf(
                "Your only rival today is My Best. Put $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win.",
                "The clock runs until midnight. Clear $targetQtyText ${primaryChallenge.unitLabel} on ${primaryChallenge.title} to win today."
            )
        }

        return DailyBriefing(
            dateIso = today.toString(),
            timeBucket = bucket,
            greeting = greeting,
            personaMode = personaMode,
            variant = BriefingVariant.PROGRESS_DUEL,
            headline = if (personaMode == PersonaMode.IDEAL_FUTURE_SELF) {
                "Today's Primary Focus"
            } else {
                "Duel Open Until Midnight"
            },
            challengePrompt = if (personaMode == PersonaMode.IDEAL_FUTURE_SELF) {
                idealPrompts[templateSeed % idealPrompts.size]
            } else {
                darkPrompts[templateSeed % darkPrompts.size]
            },
            primaryMissionId = primaryChallenge.id,
            primaryMissionTitle = primaryChallenge.title,
            rivalTargetText = targetBanner,
            factsSummary = buildFactsSummary(
                yesterdayDuelResult = yesterdayDuel.result,
                yesterdayDateIso = yesterday.toString(),
                completedMissions = completedCount,
                inactiveDays = inactiveDays,
                activeCount = activeChallenges.size
            )
        )
    }

    private fun resolveTimeBucket(time: LocalTime): TimeOfDayBucket = when {
        time.hour < 12 -> TimeOfDayBucket.MORNING
        time.hour < 17 -> TimeOfDayBucket.AFTERNOON
        else -> TimeOfDayBucket.EVENING
    }

    private fun buildFactsSummary(
        yesterdayDuelResult: DayResult,
        yesterdayDateIso: String,
        completedMissions: Int,
        inactiveDays: Int,
        activeCount: Int
    ): String {
        val parts = mutableListOf("$activeCount active mission${if (activeCount == 1) "" else "s"}")
        if (yesterdayDuelResult != DayResult.NO_RESULT) {
            parts += "$yesterdayDateIso: ${yesterdayDuelResult.name.lowercase().replace('_', ' ')}"
        }
        if (completedMissions > 0) {
            parts += "$completedMissions completed"
        }
        if (inactiveDays >= 2) {
            parts += "${inactiveDays}d since last log"
        }
        return parts.joinToString(" · ")
    }

    private fun formatWholeOrOneDecimal(v: Double): String {
        val c = ceil(v)
        return if (kotlin.math.abs(v - c) < 0.01) c.toInt().toString() else String.format("%.1f", v)
    }
}
