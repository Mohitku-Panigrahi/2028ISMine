package com.futureme.core.domain

import com.futureme.core.model.ProtocolExercise
import com.futureme.core.model.TrainingProtocolSpec
import kotlin.math.max
import kotlin.math.roundToInt

data class LadderRoundEntry(
    val roundNumber: Int,
    val countsByExercise: Map<String, Int>
)

data class ProtocolCalculationSummary(
    val rounds: List<LadderRoundEntry>,
    val totalRepsByExercise: Map<String, Int>,
    val grandTotalReps: Int,
    val estimatedMinutesRange: IntRange?,
    val restGuidance: String,
    val safetyNote: String
)

/**
 * Computes round-by-round totals, exercise distributions, and conservative duration estimates
 * for Ladder and structured Training Protocols. Never forces fixed prescriptions.
 */
class LadderWorkoutCalculator {

    fun calculate(
        protocol: TrainingProtocolSpec,
        customRounds: Int? = null,
        customRestSeconds: Int? = null,
        customExercises: List<ProtocolExercise>? = null
    ): ProtocolCalculationSummary {
        val roundsCount = (customRounds ?: protocol.rounds).coerceIn(1, 30)
        val restSec = (customRestSeconds ?: protocol.restSecondsBetweenRounds).coerceIn(0, 600)
        val exercises = (customExercises ?: protocol.exercises).filter { it.name.isNotBlank() }

        if (exercises.isEmpty()) {
            return ProtocolCalculationSummary(
                rounds = emptyList(),
                totalRepsByExercise = emptyMap(),
                grandTotalReps = 0,
                estimatedMinutesRange = null,
                restGuidance = protocol.restGuidance,
                safetyNote = protocol.safetyNote
            )
        }

        val roundEntries = mutableListOf<LadderRoundEntry>()
        val totals = LinkedHashMap<String, Int>()
        exercises.forEach { totals[it.name] = 0 }

        for (r in 1..roundsCount) {
            val map = LinkedHashMap<String, Int>()
            for (ex in exercises) {
                val count = if (roundsCount == 1 || !protocol.isLadder || ex.startReps == ex.endReps) {
                    max(0, ex.startReps)
                } else {
                    val progress = (r - 1).toDouble() / (roundsCount - 1).toDouble()
                    (ex.startReps + (ex.endReps - ex.startReps) * progress).roundToInt().coerceAtLeast(0)
                }
                map[ex.name] = count
                totals[ex.name] = (totals[ex.name] ?: 0) + count
            }
            roundEntries += LadderRoundEntry(roundNumber = r, countsByExercise = map)
        }

        val grandTotal = totals.values.sum()
        val estimatedRange = if (grandTotal > 0) {
            val workSecLow = grandTotal * 2.0
            val workSecHigh = grandTotal * 3.5
            val totalRestSec = max(0, roundsCount - 1) * restSec
            val minLow = max(1, ((workSecLow + totalRestSec) / 60.0).roundToInt())
            val minHigh = max(minLow + 1, ((workSecHigh + totalRestSec) / 60.0).roundToInt())
            minLow..minHigh
        } else {
            null
        }

        return ProtocolCalculationSummary(
            rounds = roundEntries,
            totalRepsByExercise = totals,
            grandTotalReps = grandTotal,
            estimatedMinutesRange = estimatedRange,
            restGuidance = "Rest ~${restSec}s between rounds (${protocol.restGuidance})",
            safetyNote = protocol.safetyNote
        )
    }
}
