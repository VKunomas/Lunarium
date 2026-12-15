package app.lunarium.domain.astronomy

import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.formatNaturalDayMonth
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
    fun weekAheadModelAlignsToMondayOrSundayAndMarksActualToday() {
        // 2026-05-28 is Thursday; May 31 2026 is Sunday with Full Moon in UTC+3.
        val tzPlus3 = TimeZone.getTimeZone("GMT+03:00")
        val thursdayMs = Calendar.getInstance(tzPlus3).apply {
            clear()
            set(2026, Calendar.MAY, 28, 9, 30, 0)
        }.timeInMillis

        val monStart = WidgetForecastMath.buildWeekAheadModel(thursdayMs, tzPlus3, Calendar.MONDAY)
        assertEquals(7, monStart.days.size)
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), monStart.days.map { it.weekdayIndex1Based })
        assertEquals(listOf(25, 26, 27, 28, 29, 30, 31), monStart.days.map { it.dayOfMonth })
        assertEquals(3, monStart.days.indexOfFirst { it.isToday })
        assertEquals(1, monStart.days.count { it.isToday })
        assertEquals(MoonQuarter.FULL, monStart.days[6].quarter)

        val sunStart = WidgetForecastMath.buildWeekAheadModel(thursdayMs, tzPlus3, Calendar.SUNDAY)
        assertEquals(listOf(7, 1, 2, 3, 4, 5, 6), sunStart.days.map { it.weekdayIndex1Based })
        assertEquals(listOf(24, 25, 26, 27, 28, 29, 30), sunStart.days.map { it.dayOfMonth })
        assertEquals(4, sunStart.days.indexOfFirst { it.isToday })

        // Crosses May/June boundary when today is Monday 2026-06-01 with Sunday-first week
        val monJune1 = Calendar.getInstance(tzPlus3).apply {
            clear()
            set(2026, Calendar.JUNE, 1, 10, 0, 0)
        }.timeInMillis
        val crossMonth = WidgetForecastMath.buildWeekAheadModel(monJune1, tzPlus3, Calendar.SUNDAY)
        assertEquals(listOf(31, 1, 2, 3, 4, 5, 6), crossMonth.days.map { it.dayOfMonth })
        assertEquals(listOf(5, 6, 6, 6, 6, 6, 6), crossMonth.days.map { it.month1Based })
        assertEquals(MoonQuarter.FULL, crossMonth.days[0].quarter)
        assertTrue(crossMonth.days[1].isToday)
    }

    @Test
    fun weekAheadRespectsTimezoneBoundaryForQuarterDayAssignment() {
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

        val model = WidgetForecastMath.buildWeekAheadModel(startUtc, utc, Calendar.MONDAY)
        val todayCell = model.days.first { it.isToday }
        assertEquals(MoonQuarter.FULL, todayCell.quarter)
    }

    @Test
    fun fullMoonCountdownHandlesApproachPeakWindowAndRollover() {
        val exactFull = MoonCalculator.nextPhase(
            Calendar.getInstance(utc).apply { clear(); set(2026, Calendar.MAY, 1, 0, 0, 0) }.timeInMillis,
            MoonQuarter.FULL,
        )!!

        val beforeMs = exactFull - ((2L * 24L + 3L) * 60L + 15L) * 60_000L
        val before = WidgetForecastMath.buildFullMoonCountdownModel(beforeMs)
        assertFalse(before.isFullWindow)
        assertEquals(exactFull, before.targetFullMillis)
        assertEquals(2L, before.remainingDays)
        assertEquals(3L, before.remainingHours)
        assertEquals(15L, before.remainingMinutes)
        assertTrue(before.followingFullMillis > exactFull)

        val inPeak = WidgetForecastMath.buildFullMoonCountdownModel(exactFull + 2L * 3_600_000L)
        assertTrue(inPeak.isFullWindow)
        assertEquals(exactFull, inPeak.targetFullMillis)
        assertEquals(0L, inPeak.remainingMillis)
        assertTrue(inPeak.illumPercent >= 99)

        val afterWindow = WidgetForecastMath.buildFullMoonCountdownModel(exactFull + 7L * 3_600_000L)
        assertFalse(afterWindow.isFullWindow)
        assertEquals(inPeak.followingFullMillis, afterWindow.targetFullMillis)
        assertTrue(afterWindow.remainingDays >= 27L)
    }

    @Test
    fun naturalShortDateHasNoYearAndMatchesRuAndEnFormats() {
        val dec17 = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.DECEMBER, 17, 12, 0, 0)
        }.timeInMillis
        assertEquals("17 декабря", formatNaturalDayMonth(dec17, AppLanguage.RU, utc))
        assertEquals("Dec 17", formatNaturalDayMonth(dec17, AppLanguage.EN, utc))
    }
}
