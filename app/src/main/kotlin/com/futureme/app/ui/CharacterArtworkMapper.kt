package com.futureme.app.ui

import androidx.annotation.DrawableRes
import com.futureme.app.R
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.CharacterProfileState
import com.futureme.core.model.PersonaMode

/**
 * Resolves pure-Kotlin scene asset keys into bundled Android WebP drawables.
 * Falls back cleanly to matching Anime scenes if Photorealistic artwork is not yet bundled.
 */
object CharacterArtworkMapper {

    @DrawableRes
    fun resolve(profile: CharacterProfileState?): Int =
        when (profile?.sceneAssetKey) {
            "anime_ideal_planning", "photo_ideal_planning" -> R.drawable.anime_ideal_planning
            "anime_ideal_study", "photo_ideal_study" -> R.drawable.anime_ideal_study
            "anime_ideal_workout", "photo_ideal_workout" -> R.drawable.anime_ideal_workout
            "anime_ideal_recovery", "photo_ideal_recovery" -> R.drawable.anime_ideal_recovery
            "anime_ideal_comeback", "photo_ideal_comeback" -> R.drawable.anime_ideal_comeback
            "anime_dark_planning", "photo_dark_planning" -> R.drawable.anime_dark_planning
            "anime_dark_study", "photo_dark_study" -> R.drawable.anime_dark_study
            "anime_dark_workout", "photo_dark_workout" -> R.drawable.anime_dark_workout
            "anime_dark_recovery", "photo_dark_recovery" -> R.drawable.anime_dark_recovery
            "anime_dark_comeback", "photo_dark_comeback" -> R.drawable.anime_dark_comeback
            else -> if (profile?.activePersona == PersonaMode.DARK_ALTER_EGO) {
                R.drawable.anime_dark_planning
            } else {
                R.drawable.anime_ideal_planning
            }
        }

    @DrawableRes
    fun resolveForSession(category: ActivityCategory, isIntense: Boolean): Int =
        when {
            isIntense && category == ActivityCategory.STRENGTH -> R.drawable.anime_dark_workout
            isIntense && (category == ActivityCategory.DSA_CODING || category == ActivityCategory.COGNITIVE_CHESS) ->
                R.drawable.anime_dark_study
            isIntense -> R.drawable.anime_dark_planning
            category == ActivityCategory.STRENGTH -> R.drawable.anime_ideal_workout
            category == ActivityCategory.DSA_CODING || category == ActivityCategory.COGNITIVE_CHESS ->
                R.drawable.anime_ideal_study
            category == ActivityCategory.MOBILITY_FLEXIBILITY -> R.drawable.anime_ideal_recovery
            else -> R.drawable.anime_ideal_planning
        }
}
