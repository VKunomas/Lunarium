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

enum class CopyDayWindow {
    ANY,
    MORNING_ONLY,
    EVENING_ONLY,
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

enum class CycleTrigger { PHYSICAL, EMOTIONAL, INTELLECTUAL, NATAL_ANGLE, SKY_PHASE, CALIBRATION }

enum class EnergyPolarity { RISE, STEADY, RESTORE }

enum class FeedbackAccuracy { SPOT_ON, PARTIAL, DIFFERENT }

enum class FeedbackDetail { TONE, TOPIC, ENERGY }

enum class VerdictFeedback { RESONATES, NOT_ME }

/** One tagged copy variant for weighted selection across widget, push and My Moon surfaces. */
data class TaggedCopyLine(
    val id: String,
    val text: String,
    val form: CopySpeechForm,
    val axis: LifeAxis,
    val tone: ToneRegister,
    val trigger: CycleTrigger = CycleTrigger.SKY_PHASE,
    val polarity: EnergyPolarity = EnergyPolarity.STEADY,
    val valence: CopyValence = CopyValence.ANY,
    val cluster: Int = 0,
    val compact: Boolean = true,
    val dayWindow: CopyDayWindow = CopyDayWindow.ANY,
)

/**
 * Single per-day context shared by widget, pushes and My Moon so every surface speaks from the
 * same facts. [dailyArcanaIndex] is always `null` in Science/Rhythm modes (`perceptionModeKey == "science"`).
 */
data class DailyPersonalContext(
    val personSeed: Long,
    val birthEpochDay: Int?,
    val localEpochDay: Int,
    val phaseIndex: Int,
    val lunarDay: Int,
    val illumination: Double,
    val daysToReturn: Int?,
    val physicalPct: Int,
    val emotionalPct: Int,
    val intellectualPct: Int,
    val physicalRising: Boolean,
    val emotionalRising: Boolean,
    val intellectualRising: Boolean,
    val criticalChannels: Set<CycleTrigger>,
    val dominantTrigger: CycleTrigger,
    val polarity: EnergyPolarity,
    val windowKey: String,
    val perceptionModeKey: String,
    val voiceKey: String,
    val calibrationStateKey: String?,
    val dailyArcanaIndex: Int?,
    val dailyArcanaIsCrisis: Boolean,
    val softenVoice: Boolean = false,
    val dominantNoteStateKey: String? = null,
    val daysSinceLastActive: Int = 0,
    val consecutiveMisses: Int = 0,
    val isSundayEvening: Boolean = false,
) {
    init {
        require(!perceptionModeKey.equals(SCIENCE_MODE_KEY, ignoreCase = true) || dailyArcanaIndex == null) {
            "dailyArcanaIndex must be null in Science mode"
        }
    }

    fun toDailyCopyContext(): DailyCopyContext = DailyCopyContext(
        personSeed = personSeed,
        birthEpochDay = birthEpochDay,
        localEpochDay = localEpochDay,
        dailyArcanaIndex = dailyArcanaIndex,
        dailyArcanaIsCrisis = dailyArcanaIsCrisis,
    )

    fun toCopyMood(): CopyMood = CopyMood(hasCrisis = dailyArcanaIsCrisis, crisisInSupport = false)

    companion object {
        const val SCIENCE_MODE_KEY = "science"
    }
}

/** Human-readable "Lunar Pattern" summary; fields stay `null` until `totalSignals >= 5`. */
data class LearningSummary(
    val totalSignals: Int,
    val topAxis: LifeAxis?,
    val topForm: CopySpeechForm?,
    val topTrigger: CycleTrigger?,
)

/**
 * Learning-profile event (Tarot weight 0.5x, never affects card draw or crisis copy). Consumed by
 * `CopyLearningProfile.recordTarotResonance`; [resonanceKey] is `resonated` or `different`.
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
