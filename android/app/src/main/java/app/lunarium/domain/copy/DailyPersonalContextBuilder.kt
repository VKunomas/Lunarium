package app.lunarium.domain.copy

import app.lunarium.domain.astronomy.BiorhythmChannel
import app.lunarium.domain.astronomy.BiorhythmClassicAnalyzer
import app.lunarium.domain.astronomy.BiorhythmSnapshot
import kotlin.math.abs

/**
 * Pure factory for the single per-day [DailyPersonalContext] shared by widget, pushes and My Moon.
 *
 * Biorhythm facts come exclusively from [BiorhythmClassicAnalyzer] so every surface uses the same
 * critical-day rule. Science mode never carries an arcana (`dailyArcanaIndex == null`).
 */
object DailyPersonalContextBuilder {
    /** Major arcana treated as crisis context: Death (13), Devil (15), Tower (16). */
    val CRISIS_ARCANA: Set<Int> = setOf(13, 15, 16)

    private const val POLARITY_BAND = 25

    @Suppress("LongParameterList")
    fun build(
        personSeed: Long,
        birthEpochDay: Int?,
        localEpochDay: Int,
        phaseIndex: Int,
        lunarDay: Int,
        illumination: Double,
        daysToReturn: Int?,
        biorhythmSnapshot: BiorhythmSnapshot?,
        windowKey: String,
        perceptionModeKey: String,
        voiceKey: String,
        calibrationStateKey: String?,
        dailyArcanaIndex: Int?,
        learning: CopyLearningProfile? = null,
        softenVoice: Boolean = false,
        dominantNoteStateKey: String? = null,
        daysSinceLastActive: Int = 0,
        consecutiveMisses: Int = 0,
        isSundayEvening: Boolean = false,
    ): DailyPersonalContext {
        val normWindow = windowKey.trim().lowercase()
        val normMode = perceptionModeKey.trim().lowercase()
        val normVoice = voiceKey.trim().lowercase()
        val lens = LensManifest.forModeKey(normMode)
        val effectiveArcana = if (lens.allowArcanaBridge) dailyArcanaIndex else null

        var physicalPct = 0
        var emotionalPct = 0
        var intellectualPct = 0
        var physicalRising = false
        var emotionalRising = false
        var intellectualRising = false
        var critical: Set<CycleTrigger> = emptySet()

        if (biorhythmSnapshot != null) {
            val analysis = BiorhythmClassicAnalyzer.analyze(biorhythmSnapshot)
            physicalPct = analysis.physical.percent
            emotionalPct = analysis.emotional.percent
            intellectualPct = analysis.intellectual.percent
            physicalRising = analysis.physical.rising
            emotionalRising = analysis.emotional.rising
            intellectualRising = analysis.intellectual.rising
            critical = analysis.todayCriticalChannels.mapTo(LinkedHashSet()) { it.toTrigger() }
        }

        val rising = listOf(physicalRising, emotionalRising, intellectualRising).count { it }
        val dominant = dominantTrigger(
            hasBiorhythm = biorhythmSnapshot != null,
            critical = critical,
            percents = listOf(
                CycleTrigger.PHYSICAL to physicalPct,
                CycleTrigger.EMOTIONAL to emotionalPct,
                CycleTrigger.INTELLECTUAL to intellectualPct,
            ),
            learning = learning,
        )
        val polarity = if (biorhythmSnapshot == null) {
            EnergyPolarity.STEADY
        } else {
            polarityOf((physicalPct + emotionalPct + intellectualPct) / 3, critical.size, rising)
        }

        return DailyPersonalContext(
            personSeed = personSeed,
            birthEpochDay = birthEpochDay,
            localEpochDay = localEpochDay,
            phaseIndex = phaseIndex,
            lunarDay = lunarDay,
            illumination = illumination,
            daysToReturn = daysToReturn,
            physicalPct = physicalPct,
            emotionalPct = emotionalPct,
            intellectualPct = intellectualPct,
            physicalRising = physicalRising,
            emotionalRising = emotionalRising,
            intellectualRising = intellectualRising,
            criticalChannels = critical,
            dominantTrigger = dominant,
            polarity = polarity,
            windowKey = normWindow,
            perceptionModeKey = normMode,
            voiceKey = normVoice,
            calibrationStateKey = calibrationStateKey,
            dailyArcanaIndex = effectiveArcana,
            dailyArcanaIsCrisis = effectiveArcana in CRISIS_ARCANA,
            softenVoice = softenVoice,
            dominantNoteStateKey = dominantNoteStateKey,
            daysSinceLastActive = daysSinceLastActive,
            consecutiveMisses = consecutiveMisses,
            isSundayEvening = isSundayEvening,
        )
    }

    private fun BiorhythmChannel.toTrigger(): CycleTrigger = when (this) {
        BiorhythmChannel.PHYSICAL -> CycleTrigger.PHYSICAL
        BiorhythmChannel.EMOTIONAL -> CycleTrigger.EMOTIONAL
        BiorhythmChannel.INTELLECTUAL -> CycleTrigger.INTELLECTUAL
    }

    private fun polarityOf(averagePct: Int, criticalCount: Int, risingCount: Int): EnergyPolarity = when {
        criticalCount >= 2 -> EnergyPolarity.RESTORE
        criticalCount == 1 -> if (averagePct < 0) EnergyPolarity.RESTORE else EnergyPolarity.STEADY
        averagePct <= -POLARITY_BAND -> EnergyPolarity.RESTORE
        averagePct >= POLARITY_BAND -> EnergyPolarity.RISE
        averagePct >= 0 && risingCount >= 2 -> EnergyPolarity.RISE
        else -> EnergyPolarity.STEADY
    }

    /**
     * Critical channels win; otherwise the strongest |pct| channel; no biorhythm -> [CycleTrigger.SKY_PHASE].
     * A learned profile only breaks ties between candidates, it never overrides critical days.
     */
    private fun dominantTrigger(
        hasBiorhythm: Boolean,
        critical: Set<CycleTrigger>,
        percents: List<Pair<CycleTrigger, Int>>,
        learning: CopyLearningProfile?,
    ): CycleTrigger {
        if (!hasBiorhythm) return CycleTrigger.SKY_PHASE
        if (critical.isNotEmpty()) {
            return learning?.dominantCycleTrigger(critical) ?: critical.first()
        }
        val strongest = percents.maxOf { abs(it.second) }
        val tied = percents.filter { abs(it.second) == strongest }.map { it.first }
        return if (tied.size == 1) tied.first() else learning?.dominantCycleTrigger(tied.toSet()) ?: tied.first()
    }
}
