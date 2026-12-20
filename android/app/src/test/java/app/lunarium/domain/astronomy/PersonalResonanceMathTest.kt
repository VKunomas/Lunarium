package app.lunarium.domain.astronomy

import app.lunarium.domain.astronomy.MoonEphemerisTables.MS_PER_DAY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone
import kotlin.math.abs

class PersonalResonanceMathTest {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun perceptionModePropertiesAndLegacyMigration() {
        assertTrue(PerceptionMode.SCIENCE.isPureAstronomy)
        assertFalse(PerceptionMode.RHYTHM.isPureAstronomy)
        assertFalse(PerceptionMode.MYSTIC.isPureAstronomy)

        assertFalse(PerceptionMode.SCIENCE.showPersonalResonance)
        assertTrue(PerceptionMode.RHYTHM.showPersonalResonance)
        assertTrue(PerceptionMode.MYSTIC.showPersonalResonance)

        assertEquals(0f, PerceptionMode.SCIENCE.resonanceAuraGain, 1e-6f)
        assertEquals(1f, PerceptionMode.RHYTHM.resonanceAuraGain, 1e-6f)
        assertEquals(1.48f, PerceptionMode.MYSTIC.resonanceAuraGain, 1e-6f)

        assertEquals(PerceptionMode.SCIENCE, PerceptionMode.fromKey("science"))
        assertEquals(PerceptionMode.RHYTHM, PerceptionMode.fromKey("rhythm"))
        assertEquals(PerceptionMode.MYSTIC, PerceptionMode.fromKey("mystic"))
        assertEquals(PerceptionMode.SCIENCE, PerceptionMode.fromKey(null, legacyPureAstronomy = true))
        assertEquals(PerceptionMode.RHYTHM, PerceptionMode.fromKey(null, legacyPureAstronomy = false))
        assertEquals(PerceptionMode.SCIENCE, PerceptionMode.fromKey("  ", legacyPureAstronomy = true))
        assertEquals(PerceptionMode.RHYTHM, PerceptionMode.fromKey("unknown", legacyPureAstronomy = true))
    }

    @Test
    fun birthNoonMillisValidatesFormatRangeAndLeapDays() {
        assertNull(PersonalResonanceMath.birthNoonMillis(null))
        assertNull(PersonalResonanceMath.birthNoonMillis("   "))
        assertNull(PersonalResonanceMath.birthNoonMillis("1995/05/14"))
        assertNull(PersonalResonanceMath.birthNoonMillis("1899-12-31"))
        assertNull(PersonalResonanceMath.birthNoonMillis("2101-01-01"))
        assertNull(PersonalResonanceMath.birthNoonMillis("2024-13-01"))
        assertNull(PersonalResonanceMath.birthNoonMillis("2024-04-31"))
        assertNull(PersonalResonanceMath.birthNoonMillis("1900-02-29"))

        val leapDay = PersonalResonanceMath.birthNoonMillis("2000-02-29")
        assertNotNull(leapDay)
        assertEquals(LunarCalendarMath.birthNoonMillis(2000, 2, 29, utc), leapDay)

        val apollo = PersonalResonanceMath.birthNoonMillis("1969-07-20")
        assertEquals(LunarCalendarMath.birthNoonMillis(1969, 7, 20, utc), apollo)
    }

    @Test
    fun phaseDeltaDegHandlesWrapAroundAndBounds() {
        assertEquals(0.0, PersonalResonanceMath.phaseDeltaDeg(0.25, 0.25), 1e-9)
        assertEquals(180.0, PersonalResonanceMath.phaseDeltaDeg(0.0, 0.5), 1e-9)
        assertEquals(36.0, PersonalResonanceMath.phaseDeltaDeg(0.95, 0.05), 1e-9)
        assertEquals(36.0, PersonalResonanceMath.phaseDeltaDeg(0.05, 0.95), 1e-9)
        assertEquals(18.0, PersonalResonanceMath.phaseDeltaDeg(-0.025, 1.025), 1e-9)
    }

    @Test
    fun resonanceStrengthIsSmoothWithStrictZeroCutoffBeyondTwentyEightDeg() {
        assertEquals(1f, PersonalResonanceMath.resonanceStrengthForPhase(0.3, 0.3), 1e-6f)
        val halfPeak = PersonalResonanceMath.resonanceStrengthForPhase(0.0, 14.0 / 360.0)
        assertEquals(0.5f, halfPeak, 1e-4f)
        assertEquals(0f, PersonalResonanceMath.resonanceStrengthForPhase(0.0, 28.0 / 360.0), 1e-6f)
        assertEquals(0f, PersonalResonanceMath.resonanceStrengthForPhase(0.0, 28.1 / 360.0), 0f)
        // Opposition day must have strictly zero alarm/resonance glow
        assertEquals(0f, PersonalResonanceMath.resonanceStrengthForPhase(0.2, 0.7), 0f)
    }

    @Test
    fun rulerDensityFormsContinuousMonotonicWaveAcrossSynodicCycle() {
        val birthNoon = PersonalResonanceMath.birthNoonMillis("1992-08-11")!!
        val birthPhase = MoonCalculator.info(birthNoon).phase
        val exactMatch = MyMoonInsightsMath.findNextPhaseMatchMillis(birthPhase, birthNoon + 1_000_000_000L)

        val d0 = PersonalResonanceMath.rulerDensityAt(birthPhase, exactMatch)
        val d2 = PersonalResonanceMath.rulerDensityAt(birthPhase, exactMatch + (2.0 * MS_PER_DAY).toLong())
        val d5 = PersonalResonanceMath.rulerDensityAt(birthPhase, exactMatch + (5.0 * MS_PER_DAY).toLong())
        val d10 = PersonalResonanceMath.rulerDensityAt(birthPhase, exactMatch + (10.0 * MS_PER_DAY).toLong())
        val dOpp = PersonalResonanceMath.rulerDensityAt(birthPhase, exactMatch + (14.76 * MS_PER_DAY).toLong())

        assertEquals(1f, d0, 1e-3f)
        assertTrue("Expected continuous monotonic descent: $d0 > $d2 > $d5 > $d10 > $dOpp", d0 > d2 && d2 > d5 && d5 > d10 && d10 > dOpp)
        assertTrue("Expected positive approach density at +5d, got $d5", d5 > 0.15f)
        assertTrue("Expected warm non-zero density floor at opposition, got $dOpp", dOpp in 0.22f..0.28f)
    }

    @Test
    fun alignmentPercentAndFractionReflectLinearCycleResponsiveness() {
        assertEquals(1f, PersonalResonanceMath.alignmentFraction(0.0), 1e-6f)
        assertEquals(0.5f, PersonalResonanceMath.alignmentFraction(90.0), 1e-6f)
        assertEquals(0f, PersonalResonanceMath.alignmentFraction(180.0), 1e-6f)
        assertEquals(1f, PersonalResonanceMath.alignmentFraction(-15.0), 1e-6f)
        assertEquals(0f, PersonalResonanceMath.alignmentFraction(210.0), 1e-6f)

        assertEquals(100, PersonalResonanceMath.alignmentPercent(0.0))
        assertEquals(50, PersonalResonanceMath.alignmentPercent(90.0))
        assertEquals(0, PersonalResonanceMath.alignmentPercent(180.0))

        val oneDayDeg = 360.0 / 29.53
        val oneDayFromOpp = PersonalResonanceMath.alignmentPercent(180.0 - oneDayDeg)
        val twoDaysFromOpp = PersonalResonanceMath.alignmentPercent(180.0 - 2.0 * oneDayDeg)
        assertTrue("Expected ~6-7% daily responsiveness near opposition, got $oneDayFromOpp", oneDayFromOpp in 6..7)
        assertTrue("Expected ~13-14% at 2d from opposition, got $twoDaysFromOpp", twoDaysFromOpp in 13..14)
    }

    @Test
    fun nearestPeakDirectionTracksPeakWindowAndWrapAround() {
        // At peak or inside 14° peak window -> 0
        assertEquals(0, PersonalResonanceMath.nearestPeakDirection(0.5, 0.5))
        assertEquals(0, PersonalResonanceMath.nearestPeakDirection(0.5, 0.5 - 13.0 / 360.0))
        assertEquals(0, PersonalResonanceMath.nearestPeakDirection(0.5, 0.5 + 13.0 / 360.0))

        // Before peak (future peak, +days) -> +1; after peak (past peak, -days) -> -1
        assertEquals(1, PersonalResonanceMath.nearestPeakDirection(0.5, 0.35))
        assertEquals(-1, PersonalResonanceMath.nearestPeakDirection(0.5, 0.65))

        // Wrap-around across 0.0 / 1.0 boundary
        assertEquals(1, PersonalResonanceMath.nearestPeakDirection(0.05, 0.90))
        assertEquals(-1, PersonalResonanceMath.nearestPeakDirection(0.90, 0.05))
        assertEquals(0, PersonalResonanceMath.nearestPeakDirection(0.02, 0.99))
    }

    @Test
    fun computeSnapshotDetectsPeakAndCountdown() {
        val birthYmd = "1990-04-12"
        val birthNoon = PersonalResonanceMath.birthNoonMillis(birthYmd)!!
        val birthPhase = MoonCalculator.info(birthNoon).phase
        val anchor2025 = LunarCalendarMath.birthNoonMillis(2025, 6, 1, utc)!!
        val exactReturn = MyMoonInsightsMath.findNextPhaseMatchMillis(birthPhase, anchor2025)

        val peakSnap = PersonalResonanceMath.computeSnapshot(birthYmd, exactReturn - (0.5 * MS_PER_DAY).toLong())!!
        assertTrue(peakSnap.isPeakWindow)
        assertEquals(0, peakSnap.daysUntilNextReturn)
        assertTrue(peakSnap.resonanceStrength > 0.75f)
        assertTrue(peakSnap.nextReturnOffsetDays in 0.45..0.55)
        assertTrue(peakSnap.alignmentPercent in 95..100)
        assertEquals(0, peakSnap.nearestPeakDirection)

        val quietSnap = PersonalResonanceMath.computeSnapshot(birthYmd, exactReturn + (14.0 * MS_PER_DAY).toLong())!!
        assertFalse(quietSnap.isPeakWindow)
        assertEquals(0f, quietSnap.resonanceStrength, 0f)
        assertTrue(quietSnap.daysUntilNextReturn in 14..17)
        assertTrue(quietSnap.alignmentPercent in 0..10)
        assertEquals(1, PersonalResonanceMath.computeSnapshot(birthYmd, exactReturn - (3.0 * MS_PER_DAY).toLong())!!.nearestPeakDirection)
        assertEquals(-1, PersonalResonanceMath.computeSnapshot(birthYmd, exactReturn + (3.0 * MS_PER_DAY).toLong())!!.nearestPeakDirection)
        assertNull(PersonalResonanceMath.computeSnapshot("invalid", exactReturn))
    }

    @Test
    fun findPeakOffsetsInRangeReturnsAllReturnsInWindow() {
        val birthNoon = PersonalResonanceMath.birthNoonMillis("1988-11-03")!!
        val birthPhase = MoonCalculator.info(birthNoon).phase
        val anchor = LunarCalendarMath.birthNoonMillis(2025, 5, 1, utc)!!

        val offsets = PersonalResonanceMath.findPeakOffsetsInRange(birthPhase, anchor, -35.0, 65.0)
        assertTrue("Expected at least 3 returns in 100d window, got ${offsets.size}", offsets.size >= 3)
        for (i in offsets.indices) {
            assertTrue(offsets[i] in -35.0..65.0)
            val candidateMillis = anchor + (offsets[i] * MS_PER_DAY).toLong()
            val delta = PersonalResonanceMath.phaseDeltaDeg(birthPhase, MoonCalculator.info(candidateMillis).phase)
            assertTrue("Return delta too large: $delta", delta < 1.0)
            if (i > 0) {
                val gap = offsets[i] - offsets[i - 1]
                assertTrue("Expected ~29.5d synodic gap, got $gap", abs(gap - 29.53) < 1.2)
            }
        }
    }

    @Test
    fun monthResonanceStrengthsIncludesPeakDaysAndExcludesLowDays() {
        val birthYmd = "1995-05-14"
        val map = PersonalResonanceMath.monthResonanceStrengths(birthYmd, 2025, 7)
        assertTrue("Expected at least 3 highlighted days in July 2025", map.size >= 3)
        assertTrue(map.keys.all { it in 1..31 })
        assertTrue(map.values.all { it >= 0.22f && it <= 1f })
        assertTrue(PersonalResonanceMath.monthResonanceStrengths(null, 2025, 7).isEmpty())
        assertTrue(PersonalResonanceMath.monthResonanceStrengths(birthYmd, 2025, 13).isEmpty())
    }

    @Test
    fun calendarWaveStrengthsCoversEveryDayWithSmoothFiveToSevenDayBuild() {
        val birthYmd = "1995-05-14"
        val wave = PersonalResonanceMath.calendarWaveStrengths(birthYmd, 2025, 7)
        assertEquals((1..31).toSet(), wave.keys)
        assertTrue(wave.values.all { it in 0f..1f })
        val peakDay = wave.maxByOrNull { it.value }!!.key
        assertTrue("Expected strong peak day > 0.8f, got ${wave[peakDay]}", wave[peakDay]!! > 0.8f)
        val positiveDays = wave.count { it.value > 0.02f }
        assertTrue("Expected smooth multi-day wave (7..16 days), got $positiveDays", positiveDays in 7..16)
        assertTrue("Expected zero-strength opposition days", wave.values.any { it == 0f })
        assertTrue(PersonalResonanceMath.calendarWaveStrengths(null, 2025, 7).isEmpty())
        assertTrue(PersonalResonanceMath.calendarWaveStrengths(birthYmd, 2025, 13).isEmpty())
    }
}
