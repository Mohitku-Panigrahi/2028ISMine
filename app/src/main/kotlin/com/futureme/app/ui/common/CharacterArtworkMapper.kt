package com.futureme.app.ui

import androidx.annotation.DrawableRes
import com.futureme.app.R
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.CharacterProfileState
import com.futureme.core.model.PersonaMode

/**
 * Maps pure-Kotlin scene keys and activity contexts to the 5 bundled Survey Corps AOT backdrops.
 */
object CharacterArtworkMapper {

    @DrawableRes
    fun resolve(profile: CharacterProfileState?): Int =
        when (profile?.sceneAssetKey) {
            "anime_ideal_study", "photo_ideal_study", "anime_dark_study", "photo_dark_study" ->
                R.drawable.aot_bg_sortie_titan
            "anime_ideal_workout", "photo_ideal_workout", "anime_dark_workout", "photo_dark_workout" ->
                R.drawable.aot_bg_rumbling_push
            "anime_ideal_recovery", "photo_ideal_recovery", "anime_dark_recovery", "photo_dark_recovery",
            "anime_ideal_comeback", "photo_ideal_comeback", "anime_dark_comeback", "photo_dark_comeback" ->
                R.drawable.aot_bg_victory_dawn
            else -> if (profile?.activePersona == PersonaMode.DARK_ALTER_EGO) {
                R.drawable.aot_bg_command_levi
            } else {
                R.drawable.aot_bg_barracks_gear
            }
        }

    @DrawableRes
    fun resolveForSession(category: ActivityCategory, isIntense: Boolean): Int =
        when {
            category == ActivityCategory.STRENGTH -> R.drawable.aot_bg_rumbling_push
            category == ActivityCategory.DSA_CODING || category == ActivityCategory.COGNITIVE_CHESS ->
                R.drawable.aot_bg_sortie_titan
            category == ActivityCategory.MOBILITY_FLEXIBILITY -> R.drawable.aot_bg_victory_dawn
            isIntense -> R.drawable.aot_bg_command_levi
            else -> R.drawable.aot_bg_barracks_gear
        }
}
