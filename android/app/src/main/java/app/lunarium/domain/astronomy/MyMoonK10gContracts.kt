package app.lunarium.domain.astronomy

import kotlin.math.abs

enum class GuidanceVoice(val key: String) {
    PRECISE("precise"),
    WARM("warm"),
    FOCUSED("focused");

    companion object {
        fun fromKey(raw: String?): GuidanceVoice =
            entries.firstOrNull { it.key == raw } ?: WARM
    }
}

enum class BreathingVibrationLevel(val key: String, val amplitudeScale: Float) {
    OFF("off", 0f),
    SOFT("soft", 0.45f),
    STRONG("strong", 1.0f);

    companion object {
        fun fromKey(raw: String?): BreathingVibrationLevel =
            entries.firstOrNull { it.key == raw } ?: SOFT
    }
}

enum class IntradayLunarWindow(val key: String) {
    MORNING_VECTOR("morning"),
    MIDDAY_CHECKIN("midday"),
    EVENING_SHIFT("evening"),
    NIGHT_ECHO("night");

    companion object {
        fun forHour(hourOfDay: Int): IntradayLunarWindow = when (hourOfDay) {
            in 5..11 -> MORNING_VECTOR
            in 12..16 -> MIDDAY_CHECKIN
            in 17..21 -> EVENING_SHIFT
            else -> NIGHT_ECHO
        }
    }
}

enum class CalibrationStateTag(val key: String) {
    ENERGIZED("energized"),
    STEADY("steady"),
    LOW_ENERGY("low_energy"),
    STUCK("stuck"),
    ANXIOUS("anxious"),
    CONFLICT("conflict"),
    UNCERTAIN("uncertain");

    companion object {
        fun fromKey(raw: String?): CalibrationStateTag =
            entries.firstOrNull { it.key == raw } ?: STEADY
    }
}

enum class CalibrationAimTag(val key: String) {
    MOVE_WORK("move_work"),
    KEY_CONVERSATION("key_conversation"),
    DECIDE("decide"),
    CONFLICT_BOUNDARIES("conflict_boundaries"),
    RECOVER("recover"),
    GENTLE_PACE("gentle_pace");

    companion object {
        fun fromKey(raw: String?): CalibrationAimTag =
            entries.firstOrNull { it.key == raw } ?: GENTLE_PACE
    }
}

enum class CalibrationPressureTag(val key: String) {
    POOR_SLEEP("poor_sleep"),
    TASK_OVERLOAD("task_overload"),
    STAGNATION("stagnation"),
    UNCERTAINTY("uncertainty"),
    CONFLICT_HURT("conflict_hurt"),
    INNER_CRITIC("inner_critic"),
    PLAN_DISRUPTION("plan_disruption"),
    QUIET_DEPTH("quiet_depth");

    companion object {
        fun fromKey(raw: String?): CalibrationPressureTag? =
            entries.firstOrNull { it.key == raw }
    }
}

enum class CalibrationNeedTag(val key: String) {
    CLARITY_STRUCTURE("clarity_structure"),
    SILENCE_BOUNDARIES("silence_boundaries"),
    WARMTH_ANCHOR("warmth_anchor"),
    DECISIVE_STEP("decisive_step"),
    REGAIN_CONTROL("regain_control"),
    RELEASE_EXCESS("release_excess");

    companion object {
        fun fromKey(raw: String?): CalibrationNeedTag? =
            entries.firstOrNull { it.key == raw }
    }
}

enum class CalibrationHorizon(val key: String) {
    NEXT_2_HOURS("2h"),
    REST_OF_DAY("today");

    companion object {
        fun fromKey(raw: String?): CalibrationHorizon =
            entries.firstOrNull { it.key == raw } ?: REST_OF_DAY
    }
}

enum class CycleStateAlignment(val key: String) {
    HARMONY("harmony"),
    PEAK_VS_FATIGUE("peak_vs_fatigue"),
    EBB_VALIDATED("ebb_validated"),
    FRICTION_STAGNATION("friction_stagnation"),
    FRICTION_CONFLICT("friction_conflict"),
    ANXIOUS_OVERDRIVE("anxious_overdrive"),
}

data class LunarCalibrationSnapshot(
    val id: String,
    val epochMillis: Long,
    val dayYmd: String,
    val lunarDay: Int,
    val phaseIndex: Int,
    val window: IntradayLunarWindow,
    val stateTag: CalibrationStateTag,
    val aimTag: CalibrationAimTag,
    val isDeep: Boolean = false,
    val bodyEnergy: Int = 50,
    val mentalClarity: Int = 50,
    val emotionalGrounding: Int = 50,
    val pressureTags: List<CalibrationPressureTag> = emptyList(),
    val needTag: CalibrationNeedTag? = null,
    val horizon: CalibrationHorizon = CalibrationHorizon.REST_OF_DAY,
)

data class CalibrationGuidanceModel(
    val snapshot: LunarCalibrationSnapshot,
    val alignment: CycleStateAlignment,
    val voice: GuidanceVoice,
    val gender: ProfileGender,
    val matchedBreathing: BreathingModeId,
    val resonanceKey: String,
    val trapKey: String,
    val ifThenKey: String,
    val tarotPromptKey: String,
)

data class BiorhythmChannelTrend(
    val channel: BiorhythmChannel,
    val percent: Int,
    val rising: Boolean,
    val isCritical: Boolean,
)

data class BiorhythmCriticalDay(
    val dayOffset: Int,
    val channels: List<BiorhythmChannel>,
)

data class BiorhythmClassicAnalysis(
    val physical: BiorhythmChannelTrend,
    val emotional: BiorhythmChannelTrend,
    val intellectual: BiorhythmChannelTrend,
    val todayCriticalChannels: List<BiorhythmChannel>,
    val upcomingCriticals: List<BiorhythmCriticalDay>,
)

data class EveningEchoVoicePrompt(
    val voice: GuidanceVoice,
    val gender: ProfileGender,
    val window: IntradayLunarWindow,
    val calibrationState: CalibrationStateTag?,
    val promptKey: String,
)

data class LunarMythEntry(
    val id: String,
    val phaseIndex: Int,
    val featureId: String,
)

object LunarCalibrationMath {
    fun evaluate(
        snapshot: LunarCalibrationSnapshot,
        synthesis: PersonalDailySynthesis?,
        voice: GuidanceVoice,
        gender: ProfileGender,
    ): CalibrationGuidanceModel =
        LunarCalibrationEngine.evaluate(snapshot, synthesis, voice, gender)

    fun eveningEchoPrompt(
        voice: GuidanceVoice,
        gender: ProfileGender,
        window: IntradayLunarWindow,
        activeCalibration: LunarCalibrationSnapshot?,
    ): EveningEchoVoicePrompt =
        LunarCalibrationEngine.eveningEchoPrompt(voice, gender, window, activeCalibration)
}

object BiorhythmClassicAnalyzer {
    private const val CRITICAL_NEAR_ZERO = 0.085f
    private const val TIE_EPSILON = 1e-5f

    fun analyze(snapshot: BiorhythmSnapshot): BiorhythmClassicAnalysis {
        val p = analyzeChannel(BiorhythmChannel.PHYSICAL, snapshot.physical, snapshot.physicalPercent, snapshot.physicalCurve)
        val e = analyzeChannel(BiorhythmChannel.EMOTIONAL, snapshot.emotional, snapshot.emotionalPercent, snapshot.emotionalCurve)
        val i = analyzeChannel(BiorhythmChannel.INTELLECTUAL, snapshot.intellectual, snapshot.intellectualPercent, snapshot.intellectualCurve)
        val todayCrit = listOf(p, e, i).filter { it.isCritical }.map { it.channel }
        return BiorhythmClassicAnalysis(p, e, i, todayCrit, collectUpcomingCriticals(snapshot))
    }

    private fun analyzeChannel(
        channel: BiorhythmChannel,
        value: Float,
        percent: Int,
        curve: List<Float>,
    ): BiorhythmChannelTrend {
        val mid = curve.size / 2
        val today = curve.getOrNull(mid) ?: value
        val prev = curve.getOrNull(mid - 1)
        val next = curve.getOrNull(mid + 1)
        val rising = (next ?: today) >= (prev ?: today)
        val isCritical = isCriticalPoint(prev, today, next)
        return BiorhythmChannelTrend(channel, percent, rising, isCritical)
    }

    private fun collectUpcomingCriticals(snapshot: BiorhythmSnapshot): List<BiorhythmCriticalDay> {
        val pMid = snapshot.physicalCurve.size / 2
        val eMid = snapshot.emotionalCurve.size / 2
        val iMid = snapshot.intellectualCurve.size / 2
        val maxOffset = maxOf(
            (snapshot.physicalCurve.size - 1 - pMid).coerceAtLeast(0),
            (snapshot.emotionalCurve.size - 1 - eMid).coerceAtLeast(0),
            (snapshot.intellectualCurve.size - 1 - iMid).coerceAtLeast(0),
        )
        if (maxOffset <= 0) return emptyList()
        val result = ArrayList<BiorhythmCriticalDay>()
        for (offset in 1..maxOffset) {
            val channels = ArrayList<BiorhythmChannel>(3)
            if (isCurveCriticalAt(snapshot.physicalCurve, pMid + offset)) channels.add(BiorhythmChannel.PHYSICAL)
            if (isCurveCriticalAt(snapshot.emotionalCurve, eMid + offset)) channels.add(BiorhythmChannel.EMOTIONAL)
            if (isCurveCriticalAt(snapshot.intellectualCurve, iMid + offset)) channels.add(BiorhythmChannel.INTELLECTUAL)
            if (channels.isNotEmpty()) {
                result.add(BiorhythmCriticalDay(dayOffset = offset, channels = channels))
            }
        }
        return result
    }

    private fun isCurveCriticalAt(curve: List<Float>, idx: Int): Boolean {
        if (idx !in curve.indices) return false
        return isCriticalPoint(curve.getOrNull(idx - 1), curve[idx], curve.getOrNull(idx + 1))
    }

    private fun isCriticalPoint(prev: Float?, curr: Float, next: Float?): Boolean {
        if (abs(curr) <= CRITICAL_NEAR_ZERO) return true
        val fromPrev = prev != null && prev * curr <= 0f && abs(curr) < abs(prev) - TIE_EPSILON
        val toNext = next != null && curr * next <= 0f && abs(curr) <= abs(next) + TIE_EPSILON
        return fromPrev || toNext
    }
}

object LunarMythCatalog {
    val ENTRIES: List<LunarMythEntry> = listOf(
        LunarMythEntry("myth_mare_tranquillitatis", 0, "mare_tranquillitatis"),
        LunarMythEntry("myth_aristarchus", 1, "aristarchus"),
        LunarMythEntry("myth_plato", 2, "plato"),
        LunarMythEntry("myth_copernicus", 3, "copernicus"),
        LunarMythEntry("myth_tycho", 4, "tycho"),
        LunarMythEntry("myth_mare_serenitatis", 5, "mare_serenitatis"),
        LunarMythEntry("myth_clavius", 6, "clavius"),
        LunarMythEntry("myth_mare_imbrium", 7, "mare_imbrium"),
    )

    fun forDay(epochMillis: Long, phaseIndex: Int): LunarMythEntry {
        val exact = ENTRIES.filter { it.phaseIndex == phaseIndex.mod(8) }
        val pool = if (exact.isNotEmpty()) exact else ENTRIES
        val dayIndex = (epochMillis / 86_400_000L).toInt()
        return pool[dayIndex.mod(pool.size)]
    }

    fun featuredLandmark(epochMillis: Long): LunarFeature {
        val dayIndex = (epochMillis / 86_400_000L).toInt()
        val entry = ENTRIES[dayIndex.mod(ENTRIES.size)]
        return LunarFeaturesCatalog.byId(entry.featureId) ?: LunarFeaturesCatalog.ALL.first()
    }
}
