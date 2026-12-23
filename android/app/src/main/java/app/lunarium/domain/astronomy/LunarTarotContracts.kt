package app.lunarium.domain.astronomy

enum class TarotArcanaSuit(val key: String) {
    MAJOR("major"),
    WANDS("wands"),
    CUPS("cups"),
    SWORDS("swords"),
    PENTACLES("pentacles"),
}

enum class TarotElement(val key: String) {
    FIRE("fire"),
    WATER("water"),
    AIR("air"),
    EARTH("earth");

    companion object {
        fun fromKey(raw: String?): TarotElement =
            entries.firstOrNull { it.key == raw } ?: FIRE
    }
}

enum class TarotReadingStyle(val key: String) {
    ARCHETYPAL("archetypal"),
    CLASSICAL("classical"),
    MYSTIC("mystic");

    companion object {
        fun fromKey(raw: String?): TarotReadingStyle = when (raw?.trim()?.lowercase()) {
            "psychology", "archetypal" -> ARCHETYPAL
            "symbolism", "classical" -> CLASSICAL
            "mystic" -> MYSTIC
            else -> ARCHETYPAL
        }
    }
}

enum class TarotLunarWave(val key: String) {
    NEW_SEEDING("new_seeding"),
    WAXING_BUILDING("waxing_building"),
    FULL_ILLUMINATION("full_illumination"),
    WANING_RELEASE("waning_release");

    companion object {
        fun fromKey(raw: String?): TarotLunarWave =
            entries.firstOrNull { it.key == raw } ?: NEW_SEEDING
    }
}

enum class TarotSanctuaryTab(val key: String) {
    DAILY("daily"),
    SPREADS("spreads"),
    MIRROR("mirror"),
    DECK("deck"),
}

enum class TarotSpreadKind(val key: String, val cardCount: Int) {
    MOMENT_PULSE("moment_pulse", 1),
    FORK_IN_PATH("fork_in_path", 3),
    POINT_OF_CLARITY("point_of_clarity", 3),
    DIALOGUE_BOUNDARIES("dialogue_boundaries", 3),
    LUNAR_THRESHOLD("lunar_threshold", 3),
    SMALL_CROSS("small_cross", 4);

    companion object {
        fun fromKey(raw: String?): TarotSpreadKind =
            entries.firstOrNull { it.key == raw } ?: MOMENT_PULSE
    }
}

enum class TarotSpreadPattern(val key: String) {
    SINGLE_ANCHOR("single_anchor"),
    ELEMENTAL_HARMONY("elemental_harmony"),
    CREATIVE_TENSION("creative_tension"),
    INWARD_REFLECTION("inward_reflection"),
    LUNAR_CONVERGENCE("lunar_convergence"),
}

enum class TarotResonanceTag(val key: String) {
    NONE("none"),
    RESONATED("resonated"),
    DIFFERENT("different");

    companion object {
        fun fromKey(raw: String?): TarotResonanceTag =
            entries.firstOrNull { it.key == raw } ?: NONE
    }
}

data class TarotCardMeta(
    val index: Int,
    val cardId: String,
    val romanNumeral: String,
    val suit: TarotArcanaSuit,
    val element: TarotElement,
    val lunarAffinity: TarotLunarWave,
    val planetaryKey: String,
)

data class TarotDrawnCard(
    val slotIndex: Int,
    val slotKey: String,
    val arcanaIndex: Int,
    val cardId: String,
    val isTurned: Boolean = false,
)

data class TarotRefractionResult(
    val card: TarotCardMeta,
    val lunarWave: TarotLunarWave,
    val lunarDay: Int,
    val resonancePercent: Int,
    val isTurned: Boolean,
    val readingStyle: TarotReadingStyle,
    val voice: GuidanceVoice,
    val gender: ProfileGender,
    val activeCalibration: LunarCalibrationSnapshot?,
    val lunarHarmonyScore: Int,
    val waveMatchesAffinity: Boolean,
)

data class TarotSpreadReading(
    val id: String,
    val spreadKind: TarotSpreadKind,
    val epochMillis: Long,
    val dayYmd: String,
    val lunarDay: Int,
    val phaseIndex: Int,
    val lunarWave: TarotLunarWave,
    val waxing: Boolean,
    val cards: List<TarotDrawnCard>,
    val dominantElement: TarotElement,
    val turnedCount: Int,
    val pattern: TarotSpreadPattern,
    val voice: GuidanceVoice,
    val readingStyle: TarotReadingStyle,
    val calibrationState: CalibrationStateTag? = null,
    val calibrationAim: CalibrationAimTag? = null,
    val question: String = "",
    val mixedElements: Boolean = false,
    val isPhysicalDeck: Boolean = false,
)

data class TarotMirrorEntry(
    val id: String,
    val epochMillis: Long,
    val dayYmd: String,
    val isDaily: Boolean,
    val spreadKind: TarotSpreadKind,
    val cardIndices: List<Int>,
    val turnedFlags: List<Boolean>,
    val lunarDay: Int,
    val phaseIndex: Int,
    val waxing: Boolean,
    val lunarWave: TarotLunarWave,
    val readingStyle: TarotReadingStyle,
    val resonance: TarotResonanceTag = TarotResonanceTag.NONE,
    val note: String = "",
    val calibrationState: CalibrationStateTag? = null,
    val question: String = "",
    val usedVariantIds: List<String> = emptyList(),
    val voiceKey: String? = null,
    val isPhysicalDeck: Boolean = false,
    val outcomeNote: String = "",
    val outcomeEpochMillis: Long? = null,
    val outcomeDismissed: Boolean = false,
)

data class TarotSynodicAnalytics(
    val cycleStartMillis: Long,
    val cycleEndMillis: Long,
    val totalEntries: Int,
    val resonatedCount: Int,
    val differentCount: Int,
    val topArcana: List<Pair<Int, Int>>,
    val elementCounts: Map<TarotElement, Int>,
    val dominantElement: TarotElement?,
    val waxingCount: Int,
    val waningCount: Int,
    val stateTopArcana: Map<CalibrationStateTag, Int>,
)

/**
 * Pure-JVM catalog and lunar wave / spread slot taxonomy for the 22 Major Arcana.
 */
object TarotDeckCatalog {
    const val MAJOR_ARCANA_COUNT = 22

    private val ROMAN_NUMERALS = listOf(
        "0", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X",
        "XI", "XII", "XIII", "XIV", "XV", "XVI", "XVII", "XVIII", "XIX", "XX", "XXI",
    )

    private fun major(
        index: Int,
        element: TarotElement,
        affinity: TarotLunarWave,
        planetaryKey: String,
    ): TarotCardMeta = TarotCardMeta(
        index = index,
        cardId = "major_${index.toString().padStart(2, '0')}",
        romanNumeral = ROMAN_NUMERALS[index],
        suit = TarotArcanaSuit.MAJOR,
        element = element,
        lunarAffinity = affinity,
        planetaryKey = planetaryKey,
    )

    val majorArcana: List<TarotCardMeta> = listOf(
        major(0, TarotElement.AIR, TarotLunarWave.NEW_SEEDING, "uranus"),
        major(1, TarotElement.AIR, TarotLunarWave.WAXING_BUILDING, "mercury"),
        major(2, TarotElement.WATER, TarotLunarWave.FULL_ILLUMINATION, "moon"),
        major(3, TarotElement.EARTH, TarotLunarWave.WAXING_BUILDING, "venus"),
        major(4, TarotElement.FIRE, TarotLunarWave.WAXING_BUILDING, "aries"),
        major(5, TarotElement.EARTH, TarotLunarWave.WAXING_BUILDING, "taurus"),
        major(6, TarotElement.AIR, TarotLunarWave.FULL_ILLUMINATION, "gemini"),
        major(7, TarotElement.WATER, TarotLunarWave.WAXING_BUILDING, "cancer"),
        major(8, TarotElement.FIRE, TarotLunarWave.FULL_ILLUMINATION, "leo"),
        major(9, TarotElement.EARTH, TarotLunarWave.WANING_RELEASE, "virgo"),
        major(10, TarotElement.FIRE, TarotLunarWave.WAXING_BUILDING, "jupiter"),
        major(11, TarotElement.AIR, TarotLunarWave.FULL_ILLUMINATION, "libra"),
        major(12, TarotElement.WATER, TarotLunarWave.WANING_RELEASE, "neptune"),
        major(13, TarotElement.WATER, TarotLunarWave.WANING_RELEASE, "scorpio"),
        major(14, TarotElement.FIRE, TarotLunarWave.FULL_ILLUMINATION, "sagittarius"),
        major(15, TarotElement.EARTH, TarotLunarWave.WANING_RELEASE, "capricorn"),
        major(16, TarotElement.FIRE, TarotLunarWave.FULL_ILLUMINATION, "mars"),
        major(17, TarotElement.AIR, TarotLunarWave.NEW_SEEDING, "aquarius"),
        major(18, TarotElement.WATER, TarotLunarWave.FULL_ILLUMINATION, "pisces"),
        major(19, TarotElement.FIRE, TarotLunarWave.FULL_ILLUMINATION, "sun"),
        major(20, TarotElement.FIRE, TarotLunarWave.NEW_SEEDING, "pluto"),
        major(21, TarotElement.EARTH, TarotLunarWave.WANING_RELEASE, "saturn"),
    )

    fun metaFor(index: Int): TarotCardMeta =
        majorArcana[index.mod(MAJOR_ARCANA_COUNT)]

    fun lunarWaveFor(phase: Double, phaseIndex: Int): TarotLunarWave = when {
        phase < 0.08 || phase >= 0.92 || phaseIndex == 0 -> TarotLunarWave.NEW_SEEDING
        phase in 0.44..0.56 || phaseIndex == 4 -> TarotLunarWave.FULL_ILLUMINATION
        phase < 0.5 -> TarotLunarWave.WAXING_BUILDING
        else -> TarotLunarWave.WANING_RELEASE
    }

    fun slotKeysFor(spreadKind: TarotSpreadKind, lunarWave: TarotLunarWave): List<String> = when (spreadKind) {
        TarotSpreadKind.MOMENT_PULSE -> listOf("moment_anchor")
        TarotSpreadKind.FORK_IN_PATH -> listOf("fork_path_a", "fork_path_b", "fork_criterion")
        TarotSpreadKind.POINT_OF_CLARITY -> listOf("clarity_essence", "clarity_shadow", "clarity_step")
        TarotSpreadKind.DIALOGUE_BOUNDARIES -> listOf("dialogue_self", "dialogue_other", "dialogue_bridge")
        TarotSpreadKind.SMALL_CROSS -> listOf("cross_essence", "cross_support", "cross_obstacle", "cross_outcome")
        TarotSpreadKind.LUNAR_THRESHOLD -> when (lunarWave) {
            TarotLunarWave.NEW_SEEDING, TarotLunarWave.WAXING_BUILDING ->
                listOf("threshold_seed", "threshold_support", "threshold_growth")
            TarotLunarWave.FULL_ILLUMINATION ->
                listOf("threshold_peak", "threshold_truth", "threshold_harvest")
            TarotLunarWave.WANING_RELEASE ->
                listOf("threshold_release", "threshold_keep", "threshold_rest")
        }
    }
}
