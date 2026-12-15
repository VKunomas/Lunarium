package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class WidgetForecastMathTest {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun todayModelReflectsKnown2025LunationAndUpcomingQuarter() {
        // 2025-03-14 06:54:36 UTC is Full Moon; check 2025-03-10 12:00 UTC (waxing gibbous before full moon)
        val cal = Calendar.getInstance(utc).apply {
            clear()
            set(2025, Calendar.MARCH, 10, 12, 0, 0)
        }
        val nowMillis = cal.timeInMillis
        val model = WidgetForecastMath.buildTodayModel(nowMillis)

        assertTrue(model.waxing)
        assertTrue(model.illumPercent in 80..95)
        assertTrue(model.ageDays in 9.5..12.5)
        assertEquals(MoonQuarter.FULL, model.nextQuarter.quarter)
        assertTrue(model.nextQuarter.epochMillis > nowMillis)
    }

    @Test
    fun weekAheadModelSpansMonthBoundaryWithMondayFirstWeekdaysAndQuarters() {
        // 2026-05-28 (Thursday = 4) -> 2026-06-03 (Wednesday = 3), crossing May/June boundary.
        // May 31 2026 has a Full Moon in UTC+3 (2026-05-31 11:46 UTC+3).
        val tzPlus3 = TimeZone.getTimeZone("GMT+03:00")
        val cal = Calendar.getInstance(tzPlus3).apply {
            clear()
            set(2026, Calendar.MAY, 28, 9, 30, 0)
        }
        val model = WidgetForecastMath.buildWeekAheadModel(cal.timeInMillis, tzPlus3)

        assertEquals(7, model.days.size)
        assertTrue(model.days[0].isToday)
        assertFalse(model.days[1].isToday)

        assertEquals(listOf(4, 5, 6, 7, 1, 2, 3), model.days.map { it.weekdayIndex1Based })
        assertEquals(listOf(28, 29, 30, 31, 1, 2, 3), model.days.map { it.dayOfMonth })
        assertEquals(listOf(5, 5, 5, 5, 6, 6, 6), model.days.map { it.month1Based })

        val may31 = model.days[3]
        assertEquals(MoonQuarter.FULL, may31.quarter)

        val checkCal = Calendar.getInstance(tzPlus3).apply { timeInMillis = may31.noonMillis }
        assertEquals(12, checkCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, checkCal.get(Calendar.MINUTE))
    }

    @Test
    fun weekAheadRespectsTimezoneBoundaryForQuarterDayAssignment() {
        // Full Moon in May 2026: 1777656265679 ms = 2026-05-01 17:24:25 UTC = 2026-05-01 20:24:25 GMT+3
        // Check a quarter near midnight UTC: 2027-01-22 Full Moon
        val janFullUtc = MoonCalculator.nextPhase(
            Calendar.getInstance(utc).apply { clear(); set(2027, Calendar.JANUARY, 15, 0, 0, 0) }.timeInMillis,
            MoonQuarter.FULL,
        )
        assertNotNull(janFullUtc)
        val fullCalUtc = Calendar.getInstance(utc).apply { timeInMillis = janFullUtc!! }
        val startUtc = Calendar.getInstance(utc).apply {
            clear()
            set(fullCalUtc.get(Calendar.YEAR), fullCalUtc.get(Calendar.MONTH), fullCalUtc.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        }.timeInMillis

        val model = WidgetForecastMath.buildWeekAheadModel(startUtc, utc)
        assertEquals(MoonQuarter.FULL, model.days[0].quarter)
    }

    @Test
    fun fullMoonCountdownHandlesApproachPeakWindowAndRollover() {
        val exactFull = MoonCalculator.nextPhase(
            Calendar.getInstance(utc).apply { clear(); set(2026, Calendar.MAY, 1, 0, 0, 0) }.timeInMillis,
            MoonQuarter.FULL,
        )!!

        // 2 days 3 hours 15 minutes before exact full moon -> not in peak window
        val beforeMs = exactFull - ((2L * 24L + 3L) * 60L + 15L) * 60_000L
        val before = WidgetForecastMath.buildFullMoonCountdownModel(beforeMs)
        assertFalse(before.isFullWindow)
        assertEquals(exactFull, before.targetFullMillis)
        assertEquals(2L, before.remainingDays)
        assertEquals(3L, before.remainingHours)
        assertEquals(15L, before.remainingMinutes)
        assertTrue(before.followingFullMillis > exactFull)

        // 2 hours after exact full moon -> still in ±6h peak window
        val inPeak = WidgetForecastMath.buildFullMoonCountdownModel(exactFull + 2L * 3_600_000L)
        assertTrue(inPeak.isFullWindow)
        assertEquals(exactFull, inPeak.targetFullMillis)
        assertEquals(0L, inPeak.remainingMillis)
        assertTrue(inPeak.illumPercent >= 99)

        // 7 hours after exact full moon -> rolled over to following Full Moon
        val afterWindow = WidgetForecastMath.buildFullMoonCountdownModel(exactFull + 7L * 3_600_000L)
        assertFalse(afterWindow.isFullWindow)
        assertEquals(inPeak.followingFullMillis, afterWindow.targetFullMillis)
        assertTrue(afterWindow.remainingDays >= 27L)
    }
}
