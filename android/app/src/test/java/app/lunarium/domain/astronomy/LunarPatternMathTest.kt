package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarPatternMathTest {
    @Test
    fun belowMinimumEntriesReturnsNotReadyWithNullInsights() {
        val empty = LunarPatternMath.analyze(emptyList())
        assertFalse(empty.isReady)
        assertEquals(0, empty.totalEntries)
        assertEquals(LunarPatternMath.MIN_ENTRIES, empty.requiredEntries)
        assertNull(empty.highEnergyPhaseIndex)
        assertEquals(0, empty.highEnergySharePercent)
        assertNull(empty.calmPhaseIndex)
        assertEquals(0, empty.calmSharePercent)
        assertNull(empty.dominantMood)
        assertNull(empty.topPhaseIndex)

        val four = LunarPatternMath.analyze(
            List(4) { PatternObservation(phaseNameIndex = it, lunarDay = it + 1, mood = PatternMood.CALM) },
        )
        assertFalse(four.isReady)
        assertEquals(4, four.totalEntries)
        assertEquals(5, four.requiredEntries)
        assertNull(four.dominantMood)
    }

    @Test
    fun fiveOrMoreEntriesComputeEnergyCalmDominantMoodAndTopPhase() {
        val observations = listOf(
            PatternObservation(phaseNameIndex = 4, lunarDay = 15, mood = PatternMood.ENERGIZED),
            PatternObservation(phaseNameIndex = 4, lunarDay = 14, mood = PatternMood.ENERGIZED),
            PatternObservation(phaseNameIndex = 4, lunarDay = 15, mood = PatternMood.ENERGIZED),
            PatternObservation(phaseNameIndex = 2, lunarDay = 8, mood = PatternMood.INSPIRED),
            PatternObservation(phaseNameIndex = 7, lunarDay = 27, mood = PatternMood.CALM),
            PatternObservation(phaseNameIndex = 7, lunarDay = 28, mood = PatternMood.REFLECTIVE),
            PatternObservation(phaseNameIndex = 0, lunarDay = 1, mood = PatternMood.DREAMY),
        )
        val result = LunarPatternMath.analyze(observations)
        assertTrue(result.isReady)
        assertEquals(7, result.totalEntries)
        assertEquals(4, result.highEnergyPhaseIndex)
        assertEquals(75, result.highEnergySharePercent)
        assertEquals(7, result.calmPhaseIndex)
        assertEquals(67, result.calmSharePercent)
        assertEquals(PatternMood.ENERGIZED, result.dominantMood)
        assertEquals(4, result.topPhaseIndex)
    }

    @Test
    fun tieBreaksDeterministicallyAndHandlesMissingMoodCategory() {
        val allCalm = listOf(
            PatternObservation(phaseNameIndex = 5, lunarDay = 18, mood = PatternMood.DREAMY),
            PatternObservation(phaseNameIndex = 1, lunarDay = 4, mood = PatternMood.DREAMY),
            PatternObservation(phaseNameIndex = 1, lunarDay = 5, mood = PatternMood.CALM),
            PatternObservation(phaseNameIndex = 5, lunarDay = 19, mood = PatternMood.CALM),
            PatternObservation(phaseNameIndex = 3, lunarDay = 11, mood = PatternMood.REFLECTIVE),
        )
        val result = LunarPatternMath.analyze(allCalm)
        assertTrue(result.isReady)
        assertNull(result.highEnergyPhaseIndex)
        assertEquals(0, result.highEnergySharePercent)
        assertEquals(1, result.calmPhaseIndex)
        assertEquals(40, result.calmSharePercent)
        assertEquals(PatternMood.CALM, result.dominantMood)
        assertEquals(1, result.topPhaseIndex)
    }

    @Test
    fun outOfRangePhaseIndicesAreNormalizedModuloEight() {
        val observations = listOf(
            PatternObservation(phaseNameIndex = -1, lunarDay = 28, mood = PatternMood.CALM),
            PatternObservation(phaseNameIndex = 7, lunarDay = 28, mood = PatternMood.CALM),
            PatternObservation(phaseNameIndex = 15, lunarDay = 29, mood = PatternMood.DREAMY),
            PatternObservation(phaseNameIndex = 8, lunarDay = 1, mood = PatternMood.ENERGIZED),
            PatternObservation(phaseNameIndex = 0, lunarDay = 2, mood = PatternMood.ENERGIZED),
        )
        val result = LunarPatternMath.analyze(observations)
        assertTrue(result.isReady)
        assertEquals(7, result.calmPhaseIndex)
        assertEquals(100, result.calmSharePercent)
        assertEquals(0, result.highEnergyPhaseIndex)
        assertEquals(100, result.highEnergySharePercent)
        assertEquals(7, result.topPhaseIndex)
    }

    @Test
    fun observationsFromCalibrationsMapsAllStatesAndFeedsPatternAnalysis() {
        val snapshots = listOf(
            sampleCalibration("c1", 4, 15, CalibrationStateTag.ENERGIZED),
            sampleCalibration("c2", 4, 15, CalibrationStateTag.ENERGIZED),
            sampleCalibration("c3", 4, 14, CalibrationStateTag.STEADY),
            sampleCalibration("c4", 7, 27, CalibrationStateTag.LOW_ENERGY),
            sampleCalibration("c5", 7, 28, CalibrationStateTag.STUCK),
            sampleCalibration("c6", 6, 22, CalibrationStateTag.ANXIOUS),
            sampleCalibration("c7", 6, 23, CalibrationStateTag.CONFLICT),
            sampleCalibration("c8", 5, 19, CalibrationStateTag.UNCERTAIN),
        )
        val observations = LunarPatternMath.observationsFromCalibrations(snapshots)
        assertEquals(8, observations.size)
        assertEquals(PatternMood.ENERGIZED, observations[0].mood)
        assertEquals(PatternMood.CALM, observations[2].mood)
        assertEquals(PatternMood.DREAMY, observations[3].mood)
        assertEquals(PatternMood.REFLECTIVE, observations[4].mood)
        assertEquals(PatternMood.REFLECTIVE, observations[5].mood)
        assertEquals(PatternMood.REFLECTIVE, observations[6].mood)
        assertEquals(PatternMood.REFLECTIVE, observations[7].mood)

        val pattern = LunarPatternMath.analyze(observations)
        assertTrue(pattern.isReady)
        assertEquals(8, pattern.totalEntries)
        assertEquals(4, pattern.highEnergyPhaseIndex)
        assertEquals(100, pattern.highEnergySharePercent)
        assertEquals(PatternMood.REFLECTIVE, pattern.dominantMood)
    }

    private fun sampleCalibration(
        id: String,
        phaseIndex: Int,
        lunarDay: Int,
        stateTag: CalibrationStateTag,
    ): LunarCalibrationSnapshot = LunarCalibrationSnapshot(
        id = id,
        epochMillis = 1_700_000_000_000L,
        dayYmd = "2026-05-01",
        lunarDay = lunarDay,
        phaseIndex = phaseIndex,
        window = IntradayLunarWindow.MORNING_VECTOR,
        stateTag = stateTag,
        aimTag = CalibrationAimTag.GENTLE_PACE,
    )
}
