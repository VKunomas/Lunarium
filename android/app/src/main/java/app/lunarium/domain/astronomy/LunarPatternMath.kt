package app.lunarium.domain.astronomy

import kotlin.math.roundToInt

enum class PatternMood {
    CALM,
    INSPIRED,
    DREAMY,
    REFLECTIVE,
    ENERGIZED,
}

data class PatternObservation(
    val phaseNameIndex: Int,
    val lunarDay: Int,
    val mood: PatternMood,
)

data class PersonalLunarPattern(
    val totalEntries: Int,
    val requiredEntries: Int,
    val isReady: Boolean,
    val highEnergyPhaseIndex: Int?,
    val highEnergySharePercent: Int,
    val calmPhaseIndex: Int?,
    val calmSharePercent: Int,
    val dominantMood: PatternMood?,
    val topPhaseIndex: Int?,
)

/**
 * Pure-JVM offline correlation over local lunar journal observations.
 */
object LunarPatternMath {
    const val MIN_ENTRIES = 5
    private const val PHASE_COUNT = 8

    private val HIGH_ENERGY_MOODS = setOf(PatternMood.ENERGIZED, PatternMood.INSPIRED)
    private val CALM_MOODS = setOf(PatternMood.CALM, PatternMood.DREAMY, PatternMood.REFLECTIVE)

    fun analyze(observations: List<PatternObservation>): PersonalLunarPattern {
        val total = observations.size
        if (total < MIN_ENTRIES) {
            return PersonalLunarPattern(
                totalEntries = total,
                requiredEntries = MIN_ENTRIES,
                isReady = false,
                highEnergyPhaseIndex = null,
                highEnergySharePercent = 0,
                calmPhaseIndex = null,
                calmSharePercent = 0,
                dominantMood = null,
                topPhaseIndex = null,
            )
        }

        val phaseCounts = IntArray(PHASE_COUNT)
        val highCounts = IntArray(PHASE_COUNT)
        val calmCounts = IntArray(PHASE_COUNT)
        val moodCounts = IntArray(PatternMood.entries.size)
        var highTotal = 0
        var calmTotal = 0

        for (obs in observations) {
            val phase = ((obs.phaseNameIndex % PHASE_COUNT) + PHASE_COUNT) % PHASE_COUNT
            phaseCounts[phase]++
            moodCounts[obs.mood.ordinal]++
            if (obs.mood in HIGH_ENERGY_MOODS) {
                highCounts[phase]++
                highTotal++
            }
            if (obs.mood in CALM_MOODS) {
                calmCounts[phase]++
                calmTotal++
            }
        }

        val topPhaseIndex = bestPhaseIndex(phaseCounts)
        val dominantMood = bestMood(moodCounts)

        val highPhase = if (highTotal > 0) bestPhaseIndex(highCounts) else null
        val highShare = if (highPhase != null && highTotal > 0) {
            (highCounts[highPhase] * 100.0 / highTotal).roundToInt().coerceIn(0, 100)
        } else {
            0
        }

        val calmPhase = if (calmTotal > 0) bestPhaseIndex(calmCounts) else null
        val calmShare = if (calmPhase != null && calmTotal > 0) {
            (calmCounts[calmPhase] * 100.0 / calmTotal).roundToInt().coerceIn(0, 100)
        } else {
            0
        }

        return PersonalLunarPattern(
            totalEntries = total,
            requiredEntries = MIN_ENTRIES,
            isReady = true,
            highEnergyPhaseIndex = highPhase,
            highEnergySharePercent = highShare,
            calmPhaseIndex = calmPhase,
            calmSharePercent = calmShare,
            dominantMood = dominantMood,
            topPhaseIndex = topPhaseIndex,
        )
    }

    fun observationsFromCalibrations(
        snapshots: List<LunarCalibrationSnapshot>,
    ): List<PatternObservation> = snapshots.map { snap ->
        val mood = when (snap.stateTag) {
            CalibrationStateTag.ENERGIZED -> PatternMood.ENERGIZED
            CalibrationStateTag.STEADY -> PatternMood.CALM
            CalibrationStateTag.LOW_ENERGY -> PatternMood.DREAMY
            CalibrationStateTag.STUCK,
            CalibrationStateTag.ANXIOUS,
            CalibrationStateTag.CONFLICT,
            CalibrationStateTag.UNCERTAIN -> PatternMood.REFLECTIVE
        }
        PatternObservation(
            phaseNameIndex = snap.phaseIndex,
            lunarDay = snap.lunarDay,
            mood = mood,
        )
    }

    private fun bestPhaseIndex(counts: IntArray): Int? {
        var bestIdx = -1
        var bestCount = 0
        for (i in counts.indices) {
            if (counts[i] > bestCount) {
                bestCount = counts[i]
                bestIdx = i
            }
        }
        return if (bestIdx >= 0) bestIdx else null
    }

    private fun bestMood(counts: IntArray): PatternMood? {
        var bestIdx = -1
        var bestCount = 0
        for (i in counts.indices) {
            if (counts[i] > bestCount) {
                bestCount = counts[i]
                bestIdx = i
            }
        }
        return if (bestIdx >= 0) PatternMood.entries[bestIdx] else null
    }
}
