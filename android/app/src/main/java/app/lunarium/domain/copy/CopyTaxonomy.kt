package app.lunarium.domain.copy

enum class CopySpeechForm {
    OBSERVATION,
    QUESTION,
    MICRO_ACTION,
    ANTI_ADVICE,
    CONCRETE_IMAGE,
    CONTRAST,
    ;

    companion object {
        fun fromLegacyKey(key: String): CopySpeechForm = when (key) {
            "OBSERVATION" -> OBSERVATION
            "CONCRETE_IMAGE" -> CONCRETE_IMAGE
            "ANTI_ADVICE" -> ANTI_ADVICE
            "CONCRETE_STEP" -> MICRO_ACTION
            "QUESTION" -> QUESTION
            "MICRO_ACTION" -> MICRO_ACTION
            "CONTRAST" -> CONTRAST
            else -> throw IllegalArgumentException("Unknown CopySpeechForm legacy key: $key")
        }
    }
}

enum class LifeAxis {
    WORK_FOCUS,
    BODY_RHYTHM,
    BONDS_WARMTH,
    BOUNDARIES_SILENCE,
    ORDER_CLOSURE,
    PERSPECTIVE_TIME,
}

enum class ToneRegister {
    PRECISE,
    WARM,
    FOCUSED,
}

enum class CopyValence {
    CALM_ONLY,
    ANY,
    CRISIS_ONLY,
}

enum class MetaphorDomain {
    NONE,
    WATER,
    CRAFT,
    ROAD,
    BATTLE,
    ARCHITECTURE,
    NATURE,
    LIGHT,
    MUSIC,
}

data class CopyMood(
    val hasCrisis: Boolean,
    val crisisInSupport: Boolean,
) {
    companion object {
        val CALM = CopyMood(hasCrisis = false, crisisInSupport = false)
    }
}

data class CopyTags(
    val form: CopySpeechForm,
    val valence: CopyValence = CopyValence.ANY,
    val metaphor: MetaphorDomain = MetaphorDomain.NONE,
    val axis: LifeAxis? = null,
    val leansOnSupport: Boolean = false,
) {
    fun allowedIn(mood: CopyMood): Boolean {
        if (valence == CopyValence.CALM_ONLY && mood.hasCrisis) return false
        if (valence == CopyValence.CRISIS_ONLY && !mood.hasCrisis) return false
        if (leansOnSupport && mood.crisisInSupport) return false
        return true
    }
}

/**
 * Shared daily copy context for pure-JVM copy generation.
 *
 * [dailyArcanaIndex] MUST be `null` in Science mode; enforcing that boundary is the caller's
 * responsibility.
 */
data class DailyCopyContext(
    val personSeed: Long,
    val birthEpochDay: Int?,
    val localEpochDay: Int,
    val dailyArcanaIndex: Int?,
    val dailyArcanaIsCrisis: Boolean,
)

/**
 * Future K-10k learning-profile event (data only; Tarot weight 0.5x, never affects card draw or
 * crisis copy).
 */
data class TarotResonanceEvent(
    val entryId: String,
    val localEpochDay: Int,
    val spreadKindKey: String,
    val arcanaIndices: List<Int>,
    val readingStyleKey: String,
    val voiceKey: String?,
    val calibrationStateKey: String?,
    val resonanceKey: String,
    val usedVariantIds: List<String>,
)
