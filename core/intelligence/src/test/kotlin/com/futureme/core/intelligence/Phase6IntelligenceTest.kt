package com.futureme.core.intelligence

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.EventSource
import com.futureme.core.model.EvidenceTier
import com.futureme.core.model.ExperienceLevel
import com.futureme.core.model.ForecastConfidence
import com.futureme.core.model.InsightCategory
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MovementPattern
import com.futureme.core.model.MuscleBalanceSummary
import com.futureme.core.model.MuscleExposure
import com.futureme.core.model.MuscleGroup
import com.futureme.core.model.ReadinessAssessment
import com.futureme.core.model.ReadinessLevel
import com.futureme.core.model.TechniqueItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class Phase6IntelligenceTest {

    private val forecastEngine = GoalForecastEngine()
    private val patternEngine = PatternInsightEngine()
    private val ranker = PersonalizedTechniqueRanker()
    private val evaluator = ForecastEvaluator()

    private fun challenge(asOf: LocalDate): Challenge = Challenge(
        id = "ch-push",
        title = "1000 Push-ups",
        description = "Strength endurance",
        category = ActivityCategory.STRENGTH,
        measurementType = MeasurementType.REPETITIONS,
        unitLabel = "reps",
        targetQuantity = 1000.0,
        completedQuantity = 350.0,
        startDateIso = asOf.minusDays(20).toString(),
        deadlineDateIso = asOf.plusDays(39).toString(),
        status = ChallengeStatus.ACTIVE,
        difficulty = ChallengeDifficulty.MODERATE,
        createdAtUtc = 0L
    )

    private fun recordOn(
        id: String,
        date: LocalDate,
        qty: Double,
        zoneId: String = "Asia/Kolkata",
        challengeId: String = "ch-push"
    ): ActivityRecord {
        val instant = date.atTime(18, 0).atZone(ZoneId.of(zoneId)).toInstant().toEpochMilli()
        return ActivityRecord(
            id = id,
            sourceEventId = "ev-$id",
            challengeId = challengeId,
            title = "Push-ups",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            quantity = qty,
            unitLabel = "reps",
            occurredAtUtc = instant,
            zoneId = zoneId,
            primaryMuscle = MuscleGroup.CHEST,
            movementPattern = MovementPattern.PUSH,
            source = EventSource.MANUAL
        )
    }

    @Test
    fun `forecast strictly suppressed below 14 active days`() {
        val today = LocalDate.of(2026, 6, 20)
        val logs = (0..9).map { offset -> recordOn("r-$offset", today.minusDays(offset.toLong()), 20.0) }

        val band = forecastEngine.forecastChallenge(challenge(today), logs, usableHistoryDays = 10, asOfDate = today)

        assertFalse(band.isSufficient)
        assertEquals(ForecastConfidence.SUPPRESSED, band.confidence)
        assertNull(band.likelyDateIso)
        assertTrue(band.suppressionReason!!.contains("14"))
    }

    @Test
    fun `forecast unlocks at 14 days with ordered optimistic likely conservative dates`() {
        val today = LocalDate.of(2026, 6, 20)
        val logs = (0..13).map { offset ->
            val qty = 15.0 + (offset % 4) * 5.0
            recordOn("r-$offset", today.minusDays(offset.toLong()), qty)
        }

        val band = forecastEngine.forecastChallenge(challenge(today), logs, usableHistoryDays = 14, asOfDate = today)

        assertTrue(band.isSufficient)
        assertNotNull(band.optimisticDateIso)
        assertNotNull(band.likelyDateIso)
        assertNotNull(band.conservativeDateIso)

        val opt = LocalDate.parse(band.optimisticDateIso)
        val likely = LocalDate.parse(band.likelyDateIso)
        val cons = LocalDate.parse(band.conservativeDateIso)
        assertFalse(opt.isAfter(likely))
        assertFalse(likely.isAfter(cons))
    }

    @Test
    fun `forecast handles zero trailing pace safely without NaN or infinite dates`() {
        val today = LocalDate.of(2026, 6, 20)
        val oldLogs = (20..33).map { offset -> recordOn("old-$offset", today.minusDays(offset.toLong()), 20.0) }

        val band = forecastEngine.forecastChallenge(challenge(today), oldLogs, usableHistoryDays = 14, asOfDate = today)

        assertTrue(band.isSufficient)
        assertNull(band.likelyDateIso)
        assertEquals(0.0, band.trailing14DayMean, 1e-6)
    }

    @Test
    fun `pattern engine detects 7d volume surge with traceable record IDs`() {
        val today = LocalDate.of(2026, 6, 20)
        val prior7 = (7..13).map { offset -> recordOn("p-$offset", today.minusDays(offset.toLong()), 10.0) }
        val recent7 = (0..6).map { offset -> recordOn("c-$offset", today.minusDays(offset.toLong()), 25.0) }

        val insights = patternEngine.analyze(
            challenges = listOf(challenge(today)),
            activities = prior7 + recent7,
            muscleBalance = null,
            readiness = null,
            usableHistoryDays = 14,
            asOfDate = today
        )

        val surge = insights.firstOrNull { it.category == InsightCategory.MOMENTUM_SHIFT }
        assertNotNull(surge)
        assertEquals(14, surge!!.traceableRecordIds.size)
        assertTrue(surge.title.contains("+150%"))
    }

    @Test
    fun `technique ranker elevates pulling and mobility under push imbalance and light readiness`() {
        val pushTech = TechniqueItem(
            id = "tech-push",
            title = "Progressive Push-up Pyramid",
            category = ActivityCategory.STRENGTH,
            evidenceTier = EvidenceTier.STRONG_EVIDENCE,
            experienceLevel = ExperienceLevel.ALL_LEVELS,
            summary = "Push training",
            expectedBenefit = "Chest/triceps",
            safeInstructions = "Controlled reps",
            suggestedFrequency = "3x/week",
            limitations = "Stop on shoulder pain",
            citation = "ACSM 2009",
            defaultTargetQuantity = 500.0,
            defaultDurationDays = 30,
            defaultUnitLabel = "reps",
            defaultMeasurementType = MeasurementType.REPETITIONS
        )
        val pullTech = TechniqueItem(
            id = "tech-pull-row",
            title = "Inverted Row & Pull Progression",
            category = ActivityCategory.STRENGTH,
            evidenceTier = EvidenceTier.STRONG_EVIDENCE,
            experienceLevel = ExperienceLevel.ALL_LEVELS,
            summary = "Pull balance",
            expectedBenefit = "Posterior shoulder health",
            safeInstructions = "Scapular retraction",
            suggestedFrequency = "2-3x/week",
            limitations = "Use stable bar",
            citation = "ACSM 2009",
            defaultTargetQuantity = 300.0,
            defaultDurationDays = 30,
            defaultUnitLabel = "reps",
            defaultMeasurementType = MeasurementType.REPETITIONS
        )
        val mobilityTech = TechniqueItem(
            id = "tech-mobility",
            title = "Joint Mobility Flow",
            category = ActivityCategory.MOBILITY_FLEXIBILITY,
            evidenceTier = EvidenceTier.STRONG_EVIDENCE,
            experienceLevel = ExperienceLevel.ALL_LEVELS,
            summary = "Gentle ROM",
            expectedBenefit = "Recovery",
            safeInstructions = "No bouncing",
            suggestedFrequency = "Daily",
            limitations = "Pain-free range",
            citation = "WHO 2020",
            defaultTargetQuantity = 20.0,
            defaultDurationDays = 30,
            defaultUnitLabel = "sessions",
            defaultMeasurementType = MeasurementType.SESSIONS
        )

        val imbalance = MuscleBalanceSummary(
            windowDays = 14,
            exposures = listOf(MuscleExposure(MuscleGroup.CHEST, 12.0)),
            pushScore = 12.0,
            pullScore = 0.0,
            lowerBodyScore = 2.0,
            imbalanceNotice = "Push-dominant last 14 days"
        )
        val lightReadiness = ReadinessAssessment(
            level = ReadinessLevel.LIGHTER_SESSION,
            headline = "Consider lighter session",
            guidance = "Elevated soreness reported",
            confidenceLabel = "Moderate",
            signalsUsed = listOf("Soreness"),
            missingSignals = emptyList(),
            disclaimer = "Not medical advice"
        )

        val ranked = ranker.rank(
            techniques = listOf(pushTech, pullTech, mobilityTech),
            challenges = listOf(challenge(LocalDate.of(2026, 6, 20))),
            muscleBalance = imbalance,
            readiness = lightReadiness
        )

        assertEquals("tech-pull-row", ranked.first().technique.id)
        assertTrue(ranked[1].technique.id == "tech-mobility")
    }

    @Test
    fun `chronological evaluator splits strictly forward and gates L4 ML under 30 days`() {
        val today = LocalDate.of(2026, 6, 20)
        val logs20 = (0..19).map { offset ->
            recordOn("e-$offset", today.minusDays(offset.toLong()), 20.0 + (19 - offset))
        }

        val report = evaluator.evaluate(logs20)
        assertNotNull(report)
        assertEquals(6, report!!.evaluatedSamples)
        assertFalse(report.mlEligible)
        assertTrue(report.statisticalMae.isFinite())
        assertTrue(report.naiveBaselineMae.isFinite())
    }
}
