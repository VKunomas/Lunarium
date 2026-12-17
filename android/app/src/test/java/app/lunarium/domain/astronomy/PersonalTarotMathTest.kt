package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class PersonalTarotMathTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val dayMs = 86_400_000L

    @Test
    fun computeDailySynthesisIsDeterministicForSameDayPair() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1969, 7, 20, utc)!!
        val todayNoon = LunarCalendarMath.birthNoonMillis(2026, 5, 18, utc)!!

        val first = PersonalTarotMath.computeDailySynthesis(birthNoon, todayNoon)
        val second = PersonalTarotMath.computeDailySynthesis(birthNoon, todayNoon)
        assertEquals(first, second)

        // Same UTC day index (+1h) keeps arcanaIndex and horoscopeIndex deterministic
        val sameDayLater = PersonalTarotMath.computeDailySynthesis(birthNoon, todayNoon + 3_600_000L)
        assertEquals(first.arcanaIndex, sameDayLater.arcanaIndex)
        assertEquals(first.horoscopeIndex, sameDayLater.horoscopeIndex)
        assertNull(first.geomagneticIndex)
    }

    @Test
    fun indicesAndVerdictMetricsStayWithinStrictBoundsAcross60DaySweep() {
        val preEpochBirth = LunarCalendarMath.birthNoonMillis(1969, 7, 20, utc)!!
        val startToday = LunarCalendarMath.birthNoonMillis(2026, 1, 1, utc)!!

        val seenArcana = mutableSetOf<Int>()
        val seenHoroscopes = mutableSetOf<Int>()
        val seenTones = mutableSetOf<DailyVerdictTone>()

        for (day in 0 until 60) {
            val today = startToday + day * dayMs
            val syn = PersonalTarotMath.computeDailySynthesis(preEpochBirth, today)
            assertTrue("arcanaIndex out of bounds: ${syn.arcanaIndex}", syn.arcanaIndex in 0 until PersonalTarotMath.MAJOR_ARCANA_COUNT)
            assertTrue("horoscopeIndex out of bounds: ${syn.horoscopeIndex}", syn.horoscopeIndex in 0 until PersonalTarotMath.HOROSCOPE_THEME_COUNT)
            assertTrue("lunarDay out of bounds: ${syn.lunarDay}", syn.lunarDay in 1..30)
            assertTrue("birthPhaseIndex out of bounds: ${syn.birthPhaseIndex}", syn.birthPhaseIndex in 0..7)
            assertTrue("todayPhaseIndex out of bounds: ${syn.todayPhaseIndex}", syn.todayPhaseIndex in 0..7)
            assertTrue("verdictScorePercent out of bounds: ${syn.verdictScorePercent}", syn.verdictScorePercent in 0..100)
            assertTrue("resonanceScorePercent out of bounds: ${syn.resonanceScorePercent}", syn.resonanceScorePercent in 0..100)
            assertNotEquals(syn.dominantBioChannel, syn.lowBioChannel)
            assertEquals(15, syn.biorhythm.physicalCurve.size)
            seenArcana.add(syn.arcanaIndex)
            seenHoroscopes.add(syn.horoscopeIndex)
            seenTones.add(syn.verdictTone)
        }

        assertTrue("Expected varied arcana across 60 days, got $seenArcana", seenArcana.size >= 8)
        assertTrue("Expected varied horoscope themes across 60 days, got $seenHoroscopes", seenHoroscopes.size >= 4)
        assertTrue("Expected at least 3 verdict tones across 60 days, got $seenTones", seenTones.size >= 3)
    }

    @Test
    fun dominantAndLowBioChannelsMatchBiorhythmExtremes() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1992, 3, 14, utc)!!
        val startToday = LunarCalendarMath.birthNoonMillis(2026, 4, 1, utc)!!

        for (day in 0 until 35) {
            val syn = PersonalTarotMath.computeDailySynthesis(birthNoon, startToday + day * dayMs)
            val bio = syn.biorhythm
            val map = mapOf(
                BiorhythmChannel.PHYSICAL to bio.physicalPercent,
                BiorhythmChannel.EMOTIONAL to bio.emotionalPercent,
                BiorhythmChannel.INTELLECTUAL to bio.intellectualPercent,
            )
            val maxVal = map.values.max()
            val minVal = map.values.min()
            assertEquals(maxVal, map[syn.dominantBioChannel])
            assertEquals(minVal, map[syn.lowBioChannel])
        }
    }

    @Test
    fun sameLunarPhaseDateProducesHighResonanceAndConsistentToneThresholds() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1990, 6, 15, utc)!!
        val synSameDay = PersonalTarotMath.computeDailySynthesis(birthNoon, birthNoon)
        assertEquals(100, synSameDay.resonanceScorePercent)

        val expectedTone = when {
            synSameDay.verdictScorePercent >= 74 -> DailyVerdictTone.RADIANT_FLOW
            synSameDay.verdictScorePercent >= 58 -> DailyVerdictTone.FOCUSED_MOMENTUM
            synSameDay.verdictScorePercent >= 42 -> DailyVerdictTone.BALANCED_HARMONY
            else -> DailyVerdictTone.GENTLE_REFLECTION
        }
        assertEquals(expectedTone, synSameDay.verdictTone)
    }

    @Test
    fun futureBirthDateProducesValidBoundsAndZeroDaysLived() {
        val futureBirth = LunarCalendarMath.birthNoonMillis(2045, 9, 9, utc)!!
        val todayNoon = LunarCalendarMath.birthNoonMillis(2026, 2, 14, utc)!!

        val syn = PersonalTarotMath.computeDailySynthesis(futureBirth, todayNoon)
        assertEquals(0, syn.biorhythm.daysLived)
        assertTrue(syn.arcanaIndex in 0 until PersonalTarotMath.MAJOR_ARCANA_COUNT)
        assertTrue(syn.horoscopeIndex in 0 until PersonalTarotMath.HOROSCOPE_THEME_COUNT)
        assertTrue(syn.lunarDay in 1..30)
        assertTrue(syn.verdictScorePercent in 0..100)
        assertTrue(syn.resonanceScorePercent in 0..100)
        assertNotEquals(syn.dominantBioChannel, syn.lowBioChannel)
    }

    @Test
    fun signedNegativeBiorhythmDaysStillYieldNonNegativeBoundedVerdictScore() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1990, 6, 15, utc)!!
        val troughDay = PersonalTarotMath.computeDailySynthesis(birthNoon, birthNoon + 21L * dayMs)
        assertTrue(troughDay.biorhythm.emotionalPercent < 0)
        assertTrue(troughDay.biorhythm.averagePercent in -100..100)
        assertTrue(troughDay.verdictScorePercent in 0..100)
    }
}
