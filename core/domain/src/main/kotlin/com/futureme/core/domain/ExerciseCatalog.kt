package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.BodyZone
import com.futureme.core.model.ChallengeDifficulty
import com.futureme.core.model.ExerciseDefinition
import com.futureme.core.model.WorkoutMetricType

/**
 * Local-first exercise library with explicit primary/secondary BodyZone mappings.
 * Maps resistance/calisthenics exercises accurately without counting passive steps as strength load.
 */
object ExerciseCatalog {

    val exercises: List<ExerciseDefinition> = listOf(
        ExerciseDefinition(
            id = "ex-pushups",
            name = "Push-ups",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.MODERATE,
            equipment = "Bodyweight",
            primaryZones = listOf(BodyZone.CHEST),
            secondaryZones = listOf(BodyZone.TRICEPS, BodyZone.SHOULDERS, BodyZone.ABS),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Rigid plank torso, elbows ~45 deg from ribs, full controlled lockout."
        ),
        ExerciseDefinition(
            id = "ex-incline-wall-pushups",
            name = "Wall / Incline Push-ups",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.GENTLE,
            equipment = "Bodyweight / Wall or Bench",
            primaryZones = listOf(BodyZone.CHEST),
            secondaryZones = listOf(BodyZone.TRICEPS, BodyZone.SHOULDERS),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Accessible leverage scaling while keeping shoulder blades controlled."
        ),
        ExerciseDefinition(
            id = "ex-dips",
            name = "Bench / Parallel Bar Dips",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.CHALLENGING,
            equipment = "Bars / Bench",
            primaryZones = listOf(BodyZone.TRICEPS, BodyZone.CHEST),
            secondaryZones = listOf(BodyZone.SHOULDERS),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Lower smoothly without shrugging shoulders; stop at comfortable depth."
        ),
        ExerciseDefinition(
            id = "ex-pike-pushups",
            name = "Pike / Overhead Shoulder Press",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.CHALLENGING,
            equipment = "Bodyweight or Dumbbells",
            primaryZones = listOf(BodyZone.SHOULDERS),
            secondaryZones = listOf(BodyZone.TRICEPS, BodyZone.UPPER_BACK),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Keep ribs stacked over pelvis and press overhead smoothly."
        ),
        ExerciseDefinition(
            id = "ex-pullups",
            name = "Pull-ups & Chin-ups",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.CHALLENGING,
            equipment = "Pull-up Bar",
            primaryZones = listOf(BodyZone.UPPER_BACK),
            secondaryZones = listOf(BodyZone.BICEPS, BodyZone.FOREARMS),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Initiate by depressing shoulder blades, pull chest toward bar cleanly."
        ),
        ExerciseDefinition(
            id = "ex-inverted-rows",
            name = "Inverted Rows / Dumbbell Rows",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.MODERATE,
            equipment = "Table / Bar / Dumbbells",
            primaryZones = listOf(BodyZone.UPPER_BACK),
            secondaryZones = listOf(BodyZone.BICEPS, BodyZone.FOREARMS, BodyZone.LOWER_BACK),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Pull elbows past torso while squeezing mid-back without lumbar arching."
        ),
        ExerciseDefinition(
            id = "ex-bicep-curls",
            name = "Bicep Curls",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.GENTLE,
            equipment = "Dumbbells / Resistance Band",
            primaryZones = listOf(BodyZone.BICEPS),
            secondaryZones = listOf(BodyZone.FOREARMS),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Keep elbows anchored close to sides; lower under 2-second control."
        ),
        ExerciseDefinition(
            id = "ex-tricep-extensions",
            name = "Triceps Extensions / Close-Grip Push-ups",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.MODERATE,
            equipment = "Bodyweight or Dumbbell",
            primaryZones = listOf(BodyZone.TRICEPS),
            secondaryZones = listOf(BodyZone.CHEST, BodyZone.SHOULDERS),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Keep upper arms stable and extend smoothly without flaring elbows."
        ),
        ExerciseDefinition(
            id = "ex-wrist-hang",
            name = "Dead Hang & Forearm Grip Holds",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.MODERATE,
            equipment = "Pull-up Bar / Dumbbells",
            primaryZones = listOf(BodyZone.FOREARMS),
            secondaryZones = listOf(BodyZone.UPPER_BACK, BodyZone.BICEPS),
            supportedMetrics = listOf(WorkoutMetricType.TIME_SECONDS, WorkoutMetricType.REPS_SETS),
            cueSummary = "Active shoulder pack while gripping firmly without swinging."
        ),
        ExerciseDefinition(
            id = "ex-planks-hollow",
            name = "Planks, Dead Bugs & Hanging Knee Raises",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.GENTLE,
            equipment = "Bodyweight",
            primaryZones = listOf(BodyZone.ABS),
            secondaryZones = listOf(BodyZone.LOWER_BACK, BodyZone.SHOULDERS),
            supportedMetrics = listOf(WorkoutMetricType.TIME_SECONDS, WorkoutMetricType.REPS_SETS),
            cueSummary = "Maintain neutral rib-to-pelvis alignment without breath holding."
        ),
        ExerciseDefinition(
            id = "ex-hinge-back-ext",
            name = "Romanian Deadlift / Back Extensions / Superman",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.MODERATE,
            equipment = "Bodyweight or Dumbbells",
            primaryZones = listOf(BodyZone.LOWER_BACK, BodyZone.HAMSTRINGS),
            secondaryZones = listOf(BodyZone.GLUTES),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Hinge at the hips with a braced neutral spine; avoid hyperextending lumbar spine."
        ),
        ExerciseDefinition(
            id = "ex-squats",
            name = "Squats (Bodyweight / Goblet / Assisted)",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.MODERATE,
            equipment = "Bodyweight or Dumbbell",
            primaryZones = listOf(BodyZone.QUADRICEPS, BodyZone.GLUTES),
            secondaryZones = listOf(BodyZone.HAMSTRINGS, BodyZone.ABS),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Keep feet flat, knees tracking over toes, smooth depth you control."
        ),
        ExerciseDefinition(
            id = "ex-lunges",
            name = "Lunges & Split Squats",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.MODERATE,
            equipment = "Bodyweight or Dumbbells",
            primaryZones = listOf(BodyZone.QUADRICEPS, BodyZone.GLUTES),
            secondaryZones = listOf(BodyZone.HAMSTRINGS, BodyZone.CALVES),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Control descent smoothly so front knee and hip stay stable."
        ),
        ExerciseDefinition(
            id = "ex-glute-bridges",
            name = "Glute Bridges & Hip Thrusts",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.GENTLE,
            equipment = "Bodyweight",
            primaryZones = listOf(BodyZone.GLUTES),
            secondaryZones = listOf(BodyZone.HAMSTRINGS, BodyZone.LOWER_BACK),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Drive through heels, pause cleanly at hip lockout without arching lower back."
        ),
        ExerciseDefinition(
            id = "ex-calf-raises",
            name = "Standing / Single-Leg Calf Raises",
            category = ActivityCategory.STRENGTH,
            difficulty = ChallengeDifficulty.GENTLE,
            equipment = "Bodyweight / Step",
            primaryZones = listOf(BodyZone.CALVES),
            secondaryZones = emptyList(),
            supportedMetrics = listOf(WorkoutMetricType.REPS_SETS),
            cueSummary = "Pause 1s at bottom stretch and top peak to avoid bouncing off the Achilles tendon."
        ),
        ExerciseDefinition(
            id = "ex-running-intervals",
            name = "Running / Tempo Intervals",
            category = ActivityCategory.WALKING_CARDIO,
            difficulty = ChallengeDifficulty.MODERATE,
            equipment = "None",
            primaryZones = listOf(BodyZone.CALVES, BodyZone.QUADRICEPS),
            secondaryZones = listOf(BodyZone.HAMSTRINGS, BodyZone.GLUTES),
            supportedMetrics = listOf(WorkoutMetricType.TIME_SECONDS, WorkoutMetricType.DISTANCE_METERS),
            cueSummary = "Build weekly running volume gradually; scale pace to aerobic recovery."
        ),
        ExerciseDefinition(
            id = "ex-hip-shoulder-mobility",
            name = "Thoracic & Hip Mobility Sequence",
            category = ActivityCategory.MOBILITY_FLEXIBILITY,
            difficulty = ChallengeDifficulty.GENTLE,
            equipment = "Mat / Bodyweight",
            primaryZones = listOf(BodyZone.SHOULDERS, BodyZone.LOWER_BACK),
            secondaryZones = listOf(BodyZone.GLUTES, BodyZone.HAMSTRINGS),
            supportedMetrics = listOf(WorkoutMetricType.TIME_SECONDS, WorkoutMetricType.REPS_SETS),
            cueSummary = "Smooth active control through pain-free joint end ranges."
        )
    )

    fun matchExercise(title: String, category: ActivityCategory): ExerciseDefinition? {
        val lower = title.lowercase()
        return when {
            "wall push" in lower || "incline push" in lower || "knee push" in lower ->
                exercises.first { it.id == "ex-incline-wall-pushups" }
            "push-up" in lower || "pushup" in lower || "bench" in lower ->
                exercises.first { it.id == "ex-pushups" }
            "dip" in lower ->
                exercises.first { it.id == "ex-dips" }
            "pike" in lower || "shoulder" in lower || "press" in lower ->
                exercises.first { it.id == "ex-pike-pushups" }
            "pull-up" in lower || "pullup" in lower || "chin" in lower ->
                exercises.first { it.id == "ex-pullups" }
            "row" in lower ->
                exercises.first { it.id == "ex-inverted-rows" }
            "curl" in lower || "bicep" in lower ->
                exercises.first { it.id == "ex-bicep-curls" }
            "tricep" in lower ->
                exercises.first { it.id == "ex-tricep-extensions" }
            "forearm" in lower || "grip" in lower || "hang" in lower ->
                exercises.first { it.id == "ex-wrist-hang" }
            "plank" in lower || "abs" in lower || "core" in lower || "crunch" in lower ->
                exercises.first { it.id == "ex-planks-hollow" }
            "deadlift" in lower || "hinge" in lower || "hamstring" in lower || "lower back" in lower ->
                exercises.first { it.id == "ex-hinge-back-ext" }
            "lunge" in lower || "split" in lower ->
                exercises.first { it.id == "ex-lunges" }
            "squat" in lower ->
                exercises.first { it.id == "ex-squats" }
            "glute" in lower || "bridge" in lower || "hip thrust" in lower ->
                exercises.first { it.id == "ex-glute-bridges" }
            "calf" in lower || "calves" in lower ->
                exercises.first { it.id == "ex-calf-raises" }
            category == ActivityCategory.WALKING_CARDIO && ("run" in lower || "sprint" in lower || "jog" in lower) ->
                exercises.first { it.id == "ex-running-intervals" }
            category == ActivityCategory.MOBILITY_FLEXIBILITY ->
                exercises.first { it.id == "ex-hip-shoulder-mobility" }
            else -> null
        }
    }

    fun recommendedForZone(zone: BodyZone): List<ExerciseDefinition> =
        exercises.filter { zone in it.primaryZones || zone in it.secondaryZones }
            .sortedByDescending { if (zone in it.primaryZones) 2 else 1 }
}
