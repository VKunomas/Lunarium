package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class LunarCalendarAndBirthdayTest {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun buildMonthGridComputesMondayFirstLeadingOffsetsAndTodayFlag() {
        // 2024-02-01 is Thursday -> Mon(0), Tue(1), Wed(2) -> 3 leading empty cells; 29 days (leap year)
        val febTodayNoon = LunarCalendarMath.birthNoonMillis(2024, 2, 16, utc)!!
        val febGrid = LunarCalendarMath.buildMonthGrid(2024, 2, febTodayNoon, utc)
        assertEquals(3, febGrid.leadingEmptyCount)
        assertEquals(29, febGrid.days.size)
        assertTrue(febGrid.days[15].isToday)
        assertFalse(febGrid.days[0].isToday)
        assertEquals(MoonQuarter.LAST_QUARTER, febGrid.days[1].quarter)
        assertEquals(MoonQuarter.NEW, febGrid.days[8].quarter)
        assertEquals(MoonQuarter.FIRST_QUARTER, febGrid.days[15].quarter)
        assertEquals(MoonQuarter.FULL, febGrid.days[23].quarter)

        // 2026-06-01 is Monday -> 0 leading empty cells; 2026-11-01 is Sunday -> 6 leading empty cells
        assertEquals(0, LunarCalendarMath.buildMonthGrid(2026, 6, febTodayNoon, utc).leadingEmptyCount)
        assertEquals(6, LunarCalendarMath.buildMonthGrid(2026, 11, febTodayNoon, utc).leadingEmptyCount)
    }

    @Test
    fun dayCellsEvaluateAtLocalNoon() {
        val grid = LunarCalendarMath.buildMonthGrid(2026, 5, 0L, TimeZone.getTimeZone("GMT+03:00"))
        val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00")).apply {
            timeInMillis = grid.days.first().noonMillis
        }
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.MAY, cal.get(Calendar.MONTH))
        assertEquals(1, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(12, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
        assertEquals(MoonQuarter.FULL, grid.days[0].quarter)
        assertEquals(MoonQuarter.FULL, grid.days[30].quarter)
        val marks = MoonCalculator.quarterMarksForMonth(2026, 5, TimeZone.getTimeZone("GMT+03:00")).associateBy { it.day }
        assertEquals(marks[1]!!.epochMillis, grid.days[0].quarterEpochMillis)
        assertEquals(marks[31]!!.epochMillis, grid.days[30].quarterEpochMillis)
        assertNull(grid.days[1].quarterEpochMillis)
    }

    @Test
    fun quarterEpochMillisMatchesQuarterMarksAcrossTimeZones() {
        val febGrid = LunarCalendarMath.buildMonthGrid(2024, 2, 0L, utc)
        val marks = MoonCalculator.quarterMarksForMonth(2024, 2, utc).associateBy { it.day }
        for (cell in febGrid.days) {
            val expected = marks[cell.dayOfMonth]
            assertEquals(expected?.quarter, cell.quarter)
            assertEquals(expected?.epochMillis, cell.quarterEpochMillis)
        }
        assertTrue(febGrid.days.count { it.quarterEpochMillis != null } == marks.size)
    }

    @Test
    fun parseAndValidateBirthDateStrictRangeAndLeapYears() {
        val apollo = LunarCalendarMath.parseAndValidateBirthDate("20-07-1969", isRussianFormat = true, timeZone = utc)
        val apolloIso = LunarCalendarMath.parseAndValidateBirthDate("1969-07-20", isRussianFormat = false, timeZone = utc)
        assertNotNull(apollo)
        assertEquals(apollo, apolloIso)

        val apolloDots = LunarCalendarMath.parseAndValidateBirthDate("20.07.1969", isRussianFormat = true, timeZone = utc)
        val apolloSlash = LunarCalendarMath.parseAndValidateBirthDate("20/07/1969", isRussianFormat = true, timeZone = utc)
        assertEquals(apollo, apolloDots)
        assertEquals(apollo, apolloSlash)

        assertNotNull(LunarCalendarMath.parseAndValidateBirthDate("2024-02-29", isRussianFormat = false, timeZone = utc))
        assertNull(LunarCalendarMath.parseAndValidateBirthDate("2023-02-29", isRussianFormat = false, timeZone = utc))
        assertNull(LunarCalendarMath.parseAndValidateBirthDate("31-04-2000", isRussianFormat = true, timeZone = utc))
        assertNull(LunarCalendarMath.parseAndValidateBirthDate("1899-12-31", isRussianFormat = false, timeZone = utc))
        assertNull(LunarCalendarMath.parseAndValidateBirthDate("2101-01-01", isRussianFormat = false, timeZone = utc))
        assertNull(LunarCalendarMath.parseAndValidateBirthDate("not-a-date", isRussianFormat = true, timeZone = utc))
    }

    @Test
    fun evaluateBirthDateMatchesApolloMoonInfoAndAutoHyphen() {
        val apolloNoon = LunarCalendarMath.parseAndValidateBirthDate("1969-07-20", isRussianFormat = false, timeZone = utc)!!
        val nextDayNoon = LunarCalendarMath.parseAndValidateBirthDate("1969-07-21", isRussianFormat = false, timeZone = utc)!!
        val eval = LunarCalendarMath.evaluateBirthDate(apolloNoon, todayMillis = nextDayNoon, timeZone = utc)
        assertEquals(1969, eval.year)
        assertEquals(7, eval.month1Based)
        assertEquals(20, eval.day)
        assertEquals("1969-07-20", eval.ymdStorage)
        assertEquals(MoonPhaseName.WAXING_CRESCENT, eval.moonInfo.phaseName)
        assertEquals(-1.0, eval.offsetDaysFromToday, 1e-9)

        assertEquals("20-", LunarCalendarMath.formatAutoHyphenRuInput("20", "2"))
        assertEquals("20-07", LunarCalendarMath.formatAutoHyphenRuInput("20-07", "20-0"))
        assertEquals("20-07-1969", LunarCalendarMath.formatAutoHyphenRuInput("20071969", "2007196"))
        assertEquals("20.07.1969", LunarCalendarMath.formatAutoHyphenRuInput("20.07.1969", "20.07.196"))
    }

    @Test
    fun mapFormattedCursorTracksEndTypingMidEditsAndBoundaries() {
        assertEquals(3, LunarCalendarMath.mapFormattedCursor("20", 2, "20-"))
        assertEquals(6, LunarCalendarMath.mapFormattedCursor("20-07", 5, "20-07-"))
        assertEquals(10, LunarCalendarMath.mapFormattedCursor("20071995", 8, "20-07-1995"))

        // Mid-string insertion & deletion
        assertEquals(2, LunarCalendarMath.mapFormattedCursor("25071995", 2, "25-07-1995"))
        assertEquals(4, LunarCalendarMath.mapFormattedCursor("25-107-1995", 4, "25-10-7199"))
        assertEquals(2, LunarCalendarMath.mapFormattedCursor("25-7-1995", 3, "25-7-1995"))
        assertEquals(1, LunarCalendarMath.mapFormattedCursor("2-07-1995", 1, "2-07-1995"))
        assertEquals(4, LunarCalendarMath.mapFormattedCursor("2507-1995", 3, "25-07-1995"))

        // Boundary values
        assertEquals(0, LunarCalendarMath.mapFormattedCursor("", 0, ""))
        assertEquals(0, LunarCalendarMath.mapFormattedCursor("20-07-1995", 0, "20-07-1995"))
        assertEquals(0, LunarCalendarMath.mapFormattedCursor("20-07-1995", -5, "20-07-1995"))
        assertEquals(10, LunarCalendarMath.mapFormattedCursor("20071995", 99, "20-07-1995"))
    }
}
