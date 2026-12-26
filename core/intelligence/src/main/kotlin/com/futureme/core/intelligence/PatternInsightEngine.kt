package com.futureme.core.intelligence

import com.futureme.core.domain.TimezoneDateRange
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.InsightCategory
import com.futureme.core.model.InsightSeverity
import com.futureme.core.model.IntelligenceInsight
import com.futureme.core.model.MuscleBalanceSummary
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.ReadinessAssessment
import com.futureme.core.model.ReadinessLevel
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * Generates traceable L2/L3 behavioral & training pattern insights from persisted records.
 * Never fabricates activity, never uses shame/guilt, and suppresses statistical shift claims < 14 days.
 */
class PatternInsightEngine {

    fun analyze(
        challenges: List<Challenge>,
        activities: List<ActivityRecord>,
        muscleBalance: MuscleBalanceSummary?,
        readiness: ReadinessAssessment?,
        usableHistoryDays: Int,
        asOfDate: LocalDate,
        minHistoryDays: Int = GoalForecastEngine.MIN_USABLE_HISTORY_DAYS
    ): List<IntelligenceInsight> {
        val valid = activities.filter { !it.isSuperseded }
        if (valid.isEmpty()) return emptyList()

        val insights = mutableListOf<IntelligenceInsight>()

        // 1. Recovery & Readiness Load (always helpful when objective fatigue signals exist)
        if (readiness != null &&
            (readiness.level == ReadinessLevel.INSUFFICIENT_RECOVERY || readiness.level == ReadinessLevel.REST_AND_REASSESS)
        ) {
            val recentIds = valid.filter {
                !TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId).isBefore(asOfDate.minusDays(6))
            }.map { it.id }
            insights += IntelligenceInsight(
                id = "insight-recovery-load",
                category = InsightCategory.RECOVERY_LOAD,
                severity = InsightSeverity.ATTENTION,
                title = "Elevated recovery demand",
                summary = readiness.headline,
                explanation = readiness.guidance,
                evidenceWindow = "${asOfDate.minusDays(6)} to $asOfDate",
                traceableRecordIds = recentIds,
                recommendedPersona = PersonaMode.IDEAL_FUTURE_SELF
            )
        }

        // 2. Comeback / Inactivity Window (supportive, zero guilt, factual dates)
        val latestRecord = valid.maxByOrNull { it.occurredAtUtc }
        if (latestRecord != null) {
            val lastDate = TimezoneDateRange.toLocalDate(latestRecord.occurredAtUtc, latestRecord.zoneId)
            val gapDays = ChronoUnit.DAYS.between(lastDate, asOfDate)
            if (gapDays >= 4L) {
                insights += IntelligenceInsight(
                    id = "insight-comeback-gap",
                    category = InsightCategory.COMEBACK_SUPPORT,
                    severity = InsightSeverity.NEUTRAL,
                    title = "Calm restart ready",
                    summary = "Last recorded activity was $gapDays days ago ($lastDate).",
                    explanation = "A pause does not erase prior capacity. Restart with a lighter session and rebuild sustainably without catch-up spikes.",
                    evidenceWindow = "$lastDate to $asOfDate",
                    traceableRecordIds = listOf(latestRecord.id),
                    recommendedPersona = PersonaMode.IDEAL_FUTURE_SELF
                )
            }
        }

        // Gate multi-week statistical shift and consistency insights behind >= configured usable days
        val requiredDays = minHistoryDays.coerceIn(7, 60)
        if (usableHistoryDays >= requiredDays) {
            val recent7Start = asOfDate.minusDays(6)
            val prior7Start = asOfDate.minusDays(13)
            val prior7End = asOfDate.minusDays(7)

            val activeChallenges = challenges.filter { it.status == ChallengeStatus.ACTIVE }
            for (ch in activeChallenges) {
                val chRecords = valid.filter { it.challengeId == ch.id }
                val recent7Records = chRecords.filter {
                    val d = TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId)
                    !d.isBefore(recent7Start) && !d.isAfter(asOfDate)
                }
                val prior7Records = chRecords.filter {
                    val d = TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId)
                    !d.isBefore(prior7Start) && !d.isAfter(prior7End)
                }
                val recentSum = recent7Records.sumOf { it.quantity }
                val priorSum = prior7Records.sumOf { it.quantity }

                if (priorSum > 0.0) {
                    val changePct = (((recentSum - priorSum) / priorSum) * 100.0).roundToInt()
                    if (changePct >= 25) {
                        insights += IntelligenceInsight(
                            id = "insight-surge-${ch.id}",
                            category = InsightCategory.MOMENTUM_SHIFT,
                            severity = InsightSeverity.POSITIVE,
                            title = "${ch.title}: +$changePct% output shift",
                            summary = "${formatNum(recentSum)} ${ch.unitLabel} in the last 7 days vs ${formatNum(priorSum)} in the prior 7 days.",
                            explanation = "Triggered by comparing logged ${ch.title} totals across consecutive 7-day windows.",
                            evidenceWindow = "$prior7Start to $asOfDate",
                            traceableRecordIds = (recent7Records + prior7Records).map { it.id },
                            recommendedPersona = PersonaMode.DARK_ALTER_EGO
                        )
                    } else if (changePct <= -30) {
                        insights += IntelligenceInsight(
                            id = "insight-dip-${ch.id}",
                            category = InsightCategory.MOMENTUM_SHIFT,
                            severity = InsightSeverity.ATTENTION,
                            title = "${ch.title}: pace slowed (${changePct}%)",
                            summary = "${formatNum(recentSum)} ${ch.unitLabel} over 7 days vs ${formatNum(priorSum)} previously.",
                            explanation = "Detected a 7-day volume drop across your logs. Consider adjusting daily expectations or taking deliberate recovery rather than forcing unsafe volume.",
                            evidenceWindow = "$prior7Start to $asOfDate",
                            traceableRecordIds = (recent7Records + prior7Records).map { it.id },
                            recommendedPersona = PersonaMode.IDEAL_FUTURE_SELF
                        )
                    }
                }
            }

            // Sustained consistency pattern over trailing 14 days
            val records14 = valid.filter {
                val d = TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId)
                !d.isBefore(prior7Start) && !d.isAfter(asOfDate)
            }
            val activeDays14 = records14
                .map { TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId) }
                .distinct()
                .size
            if (activeDays14 >= 8) {
                insights += IntelligenceInsight(
                    id = "insight-consistency-14d",
                    category = InsightCategory.CONSISTENCY_PATTERN,
                    severity = InsightSeverity.POSITIVE,
                    title = "Sustainable rhythm ($activeDays14/14 days active)",
                    summary = "Recorded ${records14.size} sessions across $activeDays14 distinct days in the last 2 weeks.",
                    explanation = "Consistent moderate adherence builds long-term trajectory more reliably than isolated bursts.",
                    evidenceWindow = "$prior7Start to $asOfDate",
                    traceableRecordIds = records14.takeLast(12).map { it.id },
                    recommendedPersona = PersonaMode.IDEAL_FUTURE_SELF
                )
            }
        }

        // 3. Training balance insight from 14d strength exposures
        if (muscleBalance?.imbalanceNotice != null) {
            val strengthIds = valid.filter {
                !TimezoneDateRange.toLocalDate(it.occurredAtUtc, it.zoneId).isBefore(asOfDate.minusDays(13)) &&
                    (it.primaryMuscle != com.futureme.core.model.MuscleGroup.NONE)
            }.map { it.id }
            insights += IntelligenceInsight(
                id = "insight-muscle-balance",
                category = InsightCategory.TRAINING_BALANCE,
                severity = InsightSeverity.NEUTRAL,
                title = "Movement balance check",
                summary = muscleBalance.imbalanceNotice ?: "",
                explanation = "Based on 14-day primary/secondary muscle exposures (Push ${muscleBalance.pushScore.toInt()} vs Pull ${muscleBalance.pullScore.toInt()} weighted sets).",
                evidenceWindow = "${asOfDate.minusDays(13)} to $asOfDate",
                traceableRecordIds = strengthIds,
                recommendedPersona = PersonaMode.IDEAL_FUTURE_SELF
            )
        }

        return insights
    }

    private fun formatNum(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format("%.1f", value)
}
