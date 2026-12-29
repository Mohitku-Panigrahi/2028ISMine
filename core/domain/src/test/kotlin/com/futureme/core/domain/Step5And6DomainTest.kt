package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.ActivityRecord
import com.futureme.core.model.BodyMeasurementRecord
import com.futureme.core.model.BodyZone
import com.futureme.core.model.BookReflectionRecord
import com.futureme.core.model.Challenge
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ChallengeStatus
import com.futureme.core.model.ComparableBenchmarkRecord
import com.futureme.core.model.DayResult
import com.futureme.core.model.EventEnvelope
import com.futureme.core.model.EventPayload
import com.futureme.core.model.EventSource
import com.futureme.core.model.EventType
import com.futureme.core.model.IndianBmiCategory
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.MuscleGroup
import com.futureme.core.model.MuscleSorenessRecord
import com.futureme.core.model.SorenessRestGuidance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class Step5And6DomainTest {

    private val sorenessEngine = BodySorenessAndStatsEngine()
    private val bookEngine = BookAndBenchmarksEngine()
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun epochAt(date: LocalDate, hour: Int = 10): Long =
        date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `indian bmi uses 23 overweight cutoff and retains prior height on weight update`() {
        val m1 = BodyMeasurementRecord("m1", "2026-12-01", weightKg = 72.0, heightCm = 175.0, recordedAtUtc = 100L)
        val m2 = BodyMeasurementRecord("m2", "2026-12-20", weightKg = 70.6, heightCm = null, recordedAtUtc = 200L)

        // 70.6 / 1.75^2 = 23.05 -> rounds to 23.1 -> Indian OVERWEIGHT (>= 23.0)!
        val stats = sorenessEngine.computeBodyStats(listOf(m1, m2))
        assertEquals(70.6, stats.latestWeightKg ?: 0.0, 0.01)
        assertEquals(175.0, stats.latestHeightCm ?: 0.0, 0.01)
        assertEquals(-1.4, stats.weightDeltaKg ?: 0.0, 0.01)
        assertEquals(23.1, stats.bmi ?: 0.0, 0.01)
        assertEquals(IndianBmiCategory.OVERWEIGHT, stats.bmiCategory)
        assertTrue(stats.disclaimer.contains("cannot separate muscle from fat"))
    }

    @Test
    fun `soreness 2 suggests strength rest without auto-applying, and dark urine triggers urgent medical care`() {
        val today = LocalDate.of(2026, 12, 27)
        val pushChallenge = Challenge(
            id = "ch-push",
            title = "1,000 Push-Ups",
            description = "Strength",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            unitLabel = "reps",
            targetQuantity = 1000.0,
            completedQuantity = 100.0,
            startDateIso = "2026-12-01",
            deadlineDateIso = "2027-02-01",
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.MODERATE,
            createdAtUtc = epochAt(LocalDate.of(2026, 12, 1))
        )
        val chestLog = ActivityRecord(
            id = "a1",
            sourceEventId = "e1",
            challengeId = pushChallenge.id,
            title = "Push-ups",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            quantity = 30.0,
            unitLabel = "reps",
            occurredAtUtc = epochAt(today.minusDays(1), 18),
            zoneId = zone.id,
            primaryMuscle = MuscleGroup.CHEST,
            source = EventSource.MANUAL
        )
        val moderateSore = MuscleSorenessRecord(
            dateIso = today.toString(),
            zoneScores = mapOf(BodyZone.CHEST to 2, BodyZone.ABS to 1),
            hasSharpOrJointPain = false,
            hasSwelling = false,
            hasDarkUrine = false,
            recordedAtUtc = epochAt(today, 8)
        )

        val summary = sorenessEngine.analyzeWorkedAndSore(
            activities = listOf(chestLog),
            challenges = listOf(pushChallenge),
            latestSoreness = moderateSore,
            today = today,
            zoneId = zone
        )
        assertTrue(BodyZone.CHEST in summary.workedZonesRecently)
        assertFalse(summary.requiresUrgentMedicalCare)
        assertNull(summary.urgentMedicalMessage)
        assertEquals(listOf("ch-push"), summary.suggestedRestMissionIds)
        assertEquals(SorenessRestGuidance.SUGGEST_REST, summary.zoneGuidance.first { it.zone == BodyZone.CHEST }.guidance)
        assertEquals(SorenessRestGuidance.LIGHTER_FINE, summary.zoneGuidance.first { it.zone == BodyZone.ABS }.guidance)

        val urgentSore = moderateSore.copy(hasDarkUrine = true)
        val urgentSummary = sorenessEngine.analyzeWorkedAndSore(
            activities = listOf(chestLog),
            challenges = listOf(pushChallenge),
            latestSoreness = urgentSore,
            today = today,
            zoneId = zone
        )
        assertTrue(urgentSummary.requiresUrgentMedicalCare)
        assertTrue(urgentSummary.urgentMedicalMessage?.contains("Dark urine", ignoreCase = true) == true)
    }

    @Test
    fun `comparable benchmark requires at least 2 checks and book labels auto-summary clearly`() {
        val baseDate = LocalDate.of(2026, 12, 1)
        val testDate = LocalDate.of(2026, 12, 22)
        val ch = Challenge(
            id = "ch-p",
            title = "1,000 Push-Ups",
            description = "",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            unitLabel = "reps",
            targetQuantity = 1000.0,
            completedQuantity = 200.0,
            startDateIso = baseDate.toString(),
            deadlineDateIso = "2027-02-01",
            status = ChallengeStatus.ACTIVE,
            difficulty = ChallengeDifficulty.MODERATE,
            createdAtUtc = epochAt(baseDate, 8),
            legendTarget = 50.0,
            legendLabel = "Strict single set"
        )
        val b1 = ComparableBenchmarkRecord(
            id = "b1",
            challengeId = ch.id,
            title = "Max Push-Ups Test",
            category = ActivityCategory.STRENGTH,
            scoreValue = 18.0,
            unitLabel = "reps",
            occurredAtUtc = epochAt(baseDate, 18),
            zoneId = zone.id
        )

        val singleOverview = bookEngine.buildEvolutionOverview(
            activities = emptyList(),
            challenges = listOf(ch),
            benchmarks = listOf(b1),
            events = emptyList(),
            today = testDate,
            zoneId = zone
        )
        assertFalse(singleOverview.hasComparableImprovementData)
        assertFalse(singleOverview.improvementComparisons.single().isComparable)

        val b2 = b1.copy(id = "b2", scoreValue = 26.0, occurredAtUtc = epochAt(testDate, 18))
        val pairOverview = bookEngine.buildEvolutionOverview(
            activities = emptyList(),
            challenges = listOf(ch),
            benchmarks = listOf(b1, b2),
            events = emptyList(),
            today = testDate,
            zoneId = zone
        )
        assertTrue(pairOverview.hasComparableImprovementData)
        val comp = pairOverview.improvementComparisons.single()
        assertEquals(8.0, comp.absoluteDelta ?: 0.0, 0.001)
        assertEquals(21L, comp.daysBetween)
        assertEquals(50.0, comp.legendTarget ?: 0.0, 0.001)

        val act = ActivityRecord(
            id = "a1",
            sourceEventId = "ev1",
            challengeId = ch.id,
            title = "Push-ups",
            category = ActivityCategory.STRENGTH,
            measurementType = MeasurementType.REPETITIONS,
            quantity = 25.0,
            unitLabel = "reps",
            occurredAtUtc = epochAt(testDate, 19),
            zoneId = zone.id,
            source = EventSource.HEALTH_CONNECT
        )
        val reflection = BookReflectionRecord(testDate.toString(), "Held form cleanly on final set.", epochAt(testDate, 21))
        val evs = listOf(
            EventEnvelope(
                id = "ev-ch",
                sequenceOrder = 1L,
                eventType = EventType.CHALLENGE_CREATED,
                occurredAtUtc = epochAt(baseDate, 8),
                recordedAtUtc = epochAt(baseDate, 8),
                zoneId = zone.id,
                source = EventSource.MANUAL,
                payload = EventPayload.ChallengeCreated(
                    challengeId = ch.id,
                    title = ch.title,
                    description = "",
                    category = ch.category,
                    measurementType = ch.measurementType,
                    unitLabel = ch.unitLabel,
                    targetQuantity = ch.targetQuantity,
                    startDateIso = baseDate.toString(),
                    deadlineDateIso = "2027-02-01",
                    difficulty = ChallengeDifficulty.MODERATE,
                    startingTarget = 20.0
                )
            ),
            EventEnvelope(
                id = "ev1",
                sequenceOrder = 2L,
                eventType = EventType.ACTIVITY_LOGGED,
                occurredAtUtc = epochAt(testDate, 19),
                recordedAtUtc = epochAt(testDate, 19),
                zoneId = zone.id,
                source = EventSource.HEALTH_CONNECT,
                payload = EventPayload.ActivityLogged(
                    activityId = "a1",
                    challengeId = ch.id,
                    title = "Push-ups",
                    category = ActivityCategory.STRENGTH,
                    measurementType = MeasurementType.REPETITIONS,
                    quantity = 25.0,
                    unitLabel = "reps"
                )
            )
        )
        val pages = bookEngine.buildBookPages(
            events = evs,
            activities = listOf(act),
            reflections = listOf(reflection),
            sorenessLogs = emptyList(),
            today = testDate,
            zoneId = zone
        )
        val todayPage = pages.first { it.dateIso == testDate.toString() }
        assertEquals(DayResult.WIN, todayPage.duelResult)
        assertTrue(todayPage.autoSummaryText.startsWith("[Auto-Summary]"))
        assertTrue(todayPage.autoSummaryText.contains("(Auto-synced)"))
        assertEquals("Held form cleanly on final set.", todayPage.userReflection?.reflectionText)
    }
}
