package com.futureme.core.domain

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.PersonaMode
import com.futureme.core.model.PersonaPreference

class CharacterPolicyEngine {

    fun selectPersona(
        category: ActivityCategory,
        isIntenseSession: Boolean,
        preference: PersonaPreference
    ): PersonaMode = when (preference) {
        PersonaPreference.ALWAYS_IDEAL -> PersonaMode.IDEAL_FUTURE_SELF
        PersonaPreference.ALWAYS_DARK -> PersonaMode.DARK_ALTER_EGO
        PersonaPreference.AUTO -> when (category) {
            ActivityCategory.STRENGTH,
            ActivityCategory.DSA_CODING,
            ActivityCategory.COGNITIVE_CHESS -> if (isIntenseSession) PersonaMode.DARK_ALTER_EGO else PersonaMode.IDEAL_FUTURE_SELF
            ActivityCategory.WALKING_CARDIO,
            ActivityCategory.MOBILITY_FLEXIBILITY,
            ActivityCategory.FACIAL_EXERCISE,
            ActivityCategory.COORDINATION,
            ActivityCategory.DISCIPLINE,
            ActivityCategory.HABIT,
            ActivityCategory.OTHER -> PersonaMode.IDEAL_FUTURE_SELF
        }
    }
}
