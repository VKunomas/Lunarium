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
}
