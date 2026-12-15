package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.min

class MyMoonInsightsMathTest {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun nextLunarBirthdayMatchesBirthPhaseWithinTenMinutes() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1969, 7, 20, utc)!!
        val now = Calendar.getInstance(utc).apply {
            clear()
            set(2025, Calendar.MARCH, 10, 12, 0, 0)
        }.timeInMillis

        val insights = MyMoonInsightsMath.compute(birthNoon, now)
        val birthPhase = MoonCalculator.info(birthNoon).phase
        val matchPhase = MoonCalculator.info(insights.nextLunarBirthdayMillis).phase
        val rawDist = abs(matchPhase - birthPhase)
        val circularDist = min(rawDist, 1.0 - rawDist)
        val minutesError = circularDist * MoonEphemerisTables.SYN * 1440.0

        assertTrue(insights.nextLunarBirthdayMillis > now)
        assertTrue(insights.daysUntilLunarBirthday in 0.0..30.0)
        assertTrue("Expected < 10 min phase match error, got $minutesError min", minutesError < 10.0)
        assertTrue(insights.lunarCyclesLived > 680.0)
    }

    @Test
    fun phaseSimilarityIsOneHundredAtExactMatchAndZeroAtOppositePhase() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1995, 5, 14, utc)!!
        val birthPhase = MoonCalculator.info(birthNoon).phase

        val exactMatch = MyMoonInsightsMath.findNextPhaseMatchMillis(birthPhase, birthNoon + 86_400_000L)
        val sameInsights = MyMoonInsightsMath.compute(birthNoon, exactMatch)
        assertEquals(100, sameInsights.phaseSimilarityPercent)
        assertEquals(0, sameInsights.illuminationDiffPercent)

        val oppositeMatch = MyMoonInsightsMath.findNextPhaseMatchMillis((birthPhase + 0.5) % 1.0, birthNoon + 86_400_000L)
        val oppInsights = MyMoonInsightsMath.compute(birthNoon, oppositeMatch)
        assertEquals(0, oppInsights.phaseSimilarityPercent)
    }

    @Test
    fun futureBirthDateClampsCyclesLivedToZero() {
        val futureBirth = LunarCalendarMath.birthNoonMillis(2040, 1, 15, utc)!!
        val now = LunarCalendarMath.birthNoonMillis(2025, 1, 15, utc)!!
        val insights = MyMoonInsightsMath.compute(futureBirth, now)
        assertEquals(0.0, insights.lunarCyclesLived, 1e-9)
    }
}
