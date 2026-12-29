package com.futureme.core.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.futureme.core.model.PersonaPreference
import com.futureme.core.model.PersonaVisualStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.futureMePrefs by preferencesDataStore(name = "future_me_preferences")

enum class ThemeSetting {
    DARK,
    LIGHT,
    SYSTEM
}

data class UserPreferences(
    val themeSetting: ThemeSetting = ThemeSetting.DARK,
    val reducedMotionOverride: Boolean = false,
    val personaPreference: PersonaPreference = PersonaPreference.AUTO,
    val personaVisualStyle: PersonaVisualStyle = PersonaVisualStyle.ANIME,
    val usePersonalPortraitInHero: Boolean = false,
    val gamificationHudEnabled: Boolean = true,
    val aotSurveyHudEnabled: Boolean = false,
    val healthConnectEnabled: Boolean = false,
    val restModeTodayDateIso: String? = null,
    val lastHealthSyncUtc: Long? = null,
    val lastHealthStepsToday: Long? = null,
    val lastHealthSleepHours: Double? = null,
    val lastHealthAvgHeartRateBpm: Long? = null,
    val lastHealthDistanceMeters: Double? = null,
    val lastHealthActiveCaloriesKcal: Double? = null,
    val healthExerciseChangesToken: String? = null,
    val dailyStepGoal: Long = 10_000L,
    val forecastMinDays: Int = 14,
    val onboardingCompleted: Boolean = false,
    val upgradeSetupCompleted: Boolean = false,
    val lastBriefingDateIso: String? = null,
    val harshLanguageDisabled: Boolean = false
)

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_setting")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion_override")
        val PERSONA_PREF = stringPreferencesKey("persona_preference")
        val PERSONA_STYLE = stringPreferencesKey("persona_visual_style")
        val USE_PERSONAL_PORTRAIT = booleanPreferencesKey("use_personal_portrait_in_hero")
        val GAMIFICATION_HUD = booleanPreferencesKey("gamification_hud_enabled")
        val AOT_SURVEY_HUD = booleanPreferencesKey("aot_survey_hud_enabled")
        val HEALTH_CONNECT = booleanPreferencesKey("health_connect_enabled")
        val REST_MODE_DATE = stringPreferencesKey("rest_mode_date_iso")
        val LAST_HC_SYNC_UTC = longPreferencesKey("last_hc_sync_utc")
        val LAST_HC_STEPS = longPreferencesKey("last_hc_steps_today")
        val LAST_HC_SLEEP = doublePreferencesKey("last_hc_sleep_hours")
        val LAST_HC_HR = longPreferencesKey("last_hc_hr_bpm")
        val LAST_HC_DISTANCE = doublePreferencesKey("last_hc_distance_meters")
        val LAST_HC_CALORIES = doublePreferencesKey("last_hc_active_calories_kcal")
        val HC_EXERCISE_TOKEN = stringPreferencesKey("hc_exercise_changes_token")
        val DAILY_STEP_GOAL = longPreferencesKey("daily_step_goal")
        val FORECAST_MIN_DAYS = intPreferencesKey("forecast_min_days")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val UPGRADE_SETUP_COMPLETED = booleanPreferencesKey("upgrade_setup_completed")
        val LAST_BRIEFING_DATE = stringPreferencesKey("last_briefing_date_iso")
        val HARSH_LANGUAGE_DISABLED = booleanPreferencesKey("harsh_language_disabled")
    }

    val preferences: Flow<UserPreferences> = context.futureMePrefs.data.map { prefs ->
        UserPreferences(
            themeSetting = prefs[Keys.THEME]?.let { runCatching { ThemeSetting.valueOf(it) }.getOrNull() }
                ?: ThemeSetting.DARK,
            reducedMotionOverride = prefs[Keys.REDUCED_MOTION] ?: false,
            personaPreference = prefs[Keys.PERSONA_PREF]?.let { runCatching { PersonaPreference.valueOf(it) }.getOrNull() }
                ?: PersonaPreference.AUTO,
            personaVisualStyle = prefs[Keys.PERSONA_STYLE]?.let { runCatching { PersonaVisualStyle.valueOf(it) }.getOrNull() }
                ?: PersonaVisualStyle.ANIME,
            usePersonalPortraitInHero = prefs[Keys.USE_PERSONAL_PORTRAIT] ?: false,
            gamificationHudEnabled = prefs[Keys.GAMIFICATION_HUD] ?: true,
            aotSurveyHudEnabled = prefs[Keys.AOT_SURVEY_HUD] ?: true,
            healthConnectEnabled = prefs[Keys.HEALTH_CONNECT] ?: false,
            restModeTodayDateIso = prefs[Keys.REST_MODE_DATE],
            lastHealthSyncUtc = prefs[Keys.LAST_HC_SYNC_UTC],
            lastHealthStepsToday = prefs[Keys.LAST_HC_STEPS],
            lastHealthSleepHours = prefs[Keys.LAST_HC_SLEEP],
            lastHealthAvgHeartRateBpm = prefs[Keys.LAST_HC_HR],
            lastHealthDistanceMeters = prefs[Keys.LAST_HC_DISTANCE],
            lastHealthActiveCaloriesKcal = prefs[Keys.LAST_HC_CALORIES],
            healthExerciseChangesToken = prefs[Keys.HC_EXERCISE_TOKEN],
            dailyStepGoal = (prefs[Keys.DAILY_STEP_GOAL] ?: 10_000L).coerceIn(1_000L, 100_000L),
            forecastMinDays = (prefs[Keys.FORECAST_MIN_DAYS] ?: 14).coerceIn(7, 60),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            upgradeSetupCompleted = prefs[Keys.UPGRADE_SETUP_COMPLETED] ?: false,
            lastBriefingDateIso = prefs[Keys.LAST_BRIEFING_DATE],
            harshLanguageDisabled = prefs[Keys.HARSH_LANGUAGE_DISABLED] ?: false
        )
    }

    suspend fun setTheme(theme: ThemeSetting) {
        context.futureMePrefs.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setReducedMotionOverride(enabled: Boolean) {
        context.futureMePrefs.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setPersonaPreference(preference: PersonaPreference) {
        context.futureMePrefs.edit { it[Keys.PERSONA_PREF] = preference.name }
    }

    suspend fun setPersonaVisualStyle(style: PersonaVisualStyle) {
        context.futureMePrefs.edit { it[Keys.PERSONA_STYLE] = style.name }
    }

    suspend fun setUsePersonalPortraitInHero(enabled: Boolean) {
        context.futureMePrefs.edit { it[Keys.USE_PERSONAL_PORTRAIT] = enabled }
    }

    suspend fun setGamificationHudEnabled(enabled: Boolean) {
        context.futureMePrefs.edit { it[Keys.GAMIFICATION_HUD] = enabled }
    }

    suspend fun setAotSurveyHudEnabled(enabled: Boolean) {
        context.futureMePrefs.edit { it[Keys.AOT_SURVEY_HUD] = enabled }
    }

    suspend fun setRestModeDate(dateIso: String?) {
        context.futureMePrefs.edit {
            if (dateIso == null) it.remove(Keys.REST_MODE_DATE) else it[Keys.REST_MODE_DATE] = dateIso
        }
    }

    suspend fun setHealthConnectEnabled(enabled: Boolean) {
        context.futureMePrefs.edit { it[Keys.HEALTH_CONNECT] = enabled }
    }

    suspend fun setDailyStepGoal(goal: Long) {
        context.futureMePrefs.edit { it[Keys.DAILY_STEP_GOAL] = goal.coerceIn(1_000L, 100_000L) }
    }

    suspend fun setForecastMinDays(days: Int) {
        context.futureMePrefs.edit { it[Keys.FORECAST_MIN_DAYS] = days.coerceIn(7, 60) }
    }

    suspend fun completeFirstLaunch(
        personaPreference: PersonaPreference,
        todayIso: String
    ) {
        context.futureMePrefs.edit { prefs ->
            prefs[Keys.PERSONA_PREF] = personaPreference.name
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.UPGRADE_SETUP_COMPLETED] = true
            // Briefing starts on the next eligible local day
            prefs[Keys.LAST_BRIEFING_DATE] = todayIso
        }
    }

    suspend fun completeUpgradeSetup(
        personaPreference: PersonaPreference,
        todayIso: String
    ) {
        context.futureMePrefs.edit { prefs ->
            prefs[Keys.PERSONA_PREF] = personaPreference.name
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.UPGRADE_SETUP_COMPLETED] = true
            // Briefing starts on the next eligible local day
            prefs[Keys.LAST_BRIEFING_DATE] = todayIso
        }
    }

    suspend fun markBriefingShown(dateIso: String) {
        context.futureMePrefs.edit { it[Keys.LAST_BRIEFING_DATE] = dateIso }
    }

    suspend fun setHarshLanguageDisabled(disabled: Boolean) {
        context.futureMePrefs.edit { it[Keys.HARSH_LANGUAGE_DISABLED] = disabled }
    }

    suspend fun saveHealthSyncState(
        syncedAtUtc: Long,
        todaySteps: Long?,
        sleepHours: Double?,
        avgHeartRateBpm: Long?,
        exerciseChangesToken: String?,
        todayDistanceMeters: Double? = null,
        todayActiveCaloriesKcal: Double? = null
    ) {
        context.futureMePrefs.edit { prefs ->
            prefs[Keys.LAST_HC_SYNC_UTC] = syncedAtUtc
            if (todaySteps != null) prefs[Keys.LAST_HC_STEPS] = todaySteps else prefs.remove(Keys.LAST_HC_STEPS)
            if (sleepHours != null) prefs[Keys.LAST_HC_SLEEP] = sleepHours else prefs.remove(Keys.LAST_HC_SLEEP)
            if (avgHeartRateBpm != null) prefs[Keys.LAST_HC_HR] = avgHeartRateBpm else prefs.remove(Keys.LAST_HC_HR)
            if (todayDistanceMeters != null) prefs[Keys.LAST_HC_DISTANCE] = todayDistanceMeters else prefs.remove(Keys.LAST_HC_DISTANCE)
            if (todayActiveCaloriesKcal != null) prefs[Keys.LAST_HC_CALORIES] = todayActiveCaloriesKcal else prefs.remove(Keys.LAST_HC_CALORIES)
            if (exerciseChangesToken != null) prefs[Keys.HC_EXERCISE_TOKEN] = exerciseChangesToken
        }
    }
}
