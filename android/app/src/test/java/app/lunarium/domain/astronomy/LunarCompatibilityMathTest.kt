package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class LunarCompatibilityMathTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val dayMs = 86_400_000L

    @Test
    fun identicalBirthDatesYieldPerfectScoreAndConjunction() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1991, 4, 14, utc)!!
        val todayNoon = LunarCalendarMath.birthNoonMillis(2026, 3, 20, utc)!!

        val result = LunarCompatibilityMath.evaluate(birthNoon, birthNoon, todayNoon)
        assertEquals(100, result.scorePercent)
        assertEquals(100, result.phaseResonancePercent)
        assertEquals(100, result.illuminationBalancePercent)
        assertEquals(100, result.biorhythmSyncPercent)
        assertEquals(0, result.phaseAngleDeg)
        assertEquals(CompatibilityArchetype.CONJUNCTION, result.archetype)
    }

    @Test
    fun evaluateIsStrictlySymmetricInAAndB() {
        val birthA = LunarCalendarMath.birthNoonMillis(1969, 7, 20, utc)!!
        val birthB = LunarCalendarMath.birthNoonMillis(1995, 11, 3, utc)!!
        val todayNoon = LunarCalendarMath.birthNoonMillis(2026, 5, 1, utc)!!

        val ab = LunarCompatibilityMath.evaluate(birthA, birthB, todayNoon)
        val ba = LunarCompatibilityMath.evaluate(birthB, birthA, todayNoon)

        assertEquals(ab.scorePercent, ba.scorePercent)
        assertEquals(ab.phaseResonancePercent, ba.phaseResonancePercent)
        assertEquals(ab.illuminationBalancePercent, ba.illuminationBalancePercent)
        assertEquals(ab.biorhythmSyncPercent, ba.biorhythmSyncPercent)
        assertEquals(ab.phaseAngleDeg, ba.phaseAngleDeg)
        assertEquals(ab.archetype, ba.archetype)
        assertEquals(ab.moonA, ba.moonB)
        assertEquals(ab.moonB, ba.moonA)
    }

    @Test
    fun archetypesCoverAllPhaseAngleBucketsAndWrapAroundNewMoon() {
        // 2024-02-09 UTC noon is New Moon day (quarter mark verified in LunarCalendarAndBirthdayTest)
        val newMoonNoon = LunarCalendarMath.birthNoonMillis(2024, 2, 9, utc)!!
        val todayNoon = LunarCalendarMath.birthNoonMillis(2026, 6, 1, utc)!!

        // 0d -> Conjunction (~0 deg)
        val conj = LunarCompatibilityMath.evaluate(newMoonNoon, newMoonNoon + dayMs, todayNoon)
        assertEquals(CompatibilityArchetype.CONJUNCTION, conj.archetype)
        assertTrue(conj.phaseAngleDeg <= 22)

        // +4d -> Crescent Bridge (~49 deg)
        val crescent = LunarCompatibilityMath.evaluate(newMoonNoon, newMoonNoon + 4L * dayMs, todayNoon)
        assertEquals(CompatibilityArchetype.CRESCENT_BRIDGE, crescent.archetype)

        // +7d -> Quarter Spark (~85 deg)
        val quarter = LunarCompatibilityMath.evaluate(newMoonNoon, newMoonNoon + 7L * dayMs, todayNoon)
        assertEquals(CompatibilityArchetype.QUARTER_SPARK, quarter.archetype)

        // +10d -> Harmonic Trine (~122 deg)
        val trine = LunarCompatibilityMath.evaluate(newMoonNoon, newMoonNoon + 10L * dayMs, todayNoon)
        assertEquals(CompatibilityArchetype.HARMONIC_TRINE, trine.archetype)

        // +15d -> Complementary Opposition (~180 deg)
        val opposition = LunarCompatibilityMath.evaluate(newMoonNoon, newMoonNoon + 15L * dayMs, todayNoon)
        assertEquals(CompatibilityArchetype.COMPLEMENTARY_OPPOSITION, opposition.archetype)
        assertTrue(opposition.phaseAngleDeg in 155..180)

        // Wrap-around: 1 day before New Moon vs 1 day after New Moon (~24 deg, NOT ~336 deg)
        val wrap = LunarCompatibilityMath.evaluate(newMoonNoon - dayMs, newMoonNoon + dayMs, todayNoon)
        assertTrue("Expected wrap-around angle <= 35, got ${wrap.phaseAngleDeg}", wrap.phaseAngleDeg in 0..35)
    }

    @Test
    fun allMetricsRemainBoundedAcrossSynodicSweep() {
        val baseA = LunarCalendarMath.birthNoonMillis(1988, 1, 10, utc)!!
        val todayNoon = LunarCalendarMath.birthNoonMillis(2026, 7, 15, utc)!!

        for (offsetDays in -30..30) {
            val birthB = baseA + offsetDays * dayMs
            val res = LunarCompatibilityMath.evaluate(baseA, birthB, todayNoon)
            assertTrue(res.scorePercent in 0..100)
            assertTrue(res.phaseResonancePercent in 0..100)
            assertTrue(res.illuminationBalancePercent in 0..100)
            assertTrue(res.biorhythmSyncPercent in 0..100)
            assertTrue(res.phaseAngleDeg in 0..180)
        }
    }
}
