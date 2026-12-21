package app.lunarium.ui.sky

import app.lunarium.ui.components.buildTelescopeStars
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DailyStarfieldSeedTest {
    private fun localTimestamp(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(year, monthZeroBased, day, hour, minute, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    @Test
    fun dayKeyStableWithinLocalDayAndChangesAcrossDays() {
        val morning = localTimestamp(2026, Calendar.DECEMBER, 21, 0, 5)
        val night = localTimestamp(2026, Calendar.DECEMBER, 21, 23, 55)
        val nextDay = localTimestamp(2026, Calendar.DECEMBER, 22, 0, 5)

        val keyMorning = dailyStarfieldDayKey(morning)
        assertEquals(keyMorning, dailyStarfieldDayKey(night))
        assertNotEquals(keyMorning, dailyStarfieldDayKey(nextDay))
        assertEquals(keyMorning, currentStarfieldDayKey(morning))
        assertEquals(keyMorning, currentStarfieldDayKey(night))
        assertEquals(dailyStarfieldDayKey(nextDay), currentStarfieldDayKey(nextDay))

        val yearEnd = localTimestamp(2026, Calendar.DECEMBER, 31, 23, 30)
        val newYear = localTimestamp(2027, Calendar.JANUARY, 1, 0, 30)
        assertNotEquals(dailyStarfieldDayKey(yearEnd), dailyStarfieldDayKey(newYear))
    }

    @Test
    fun dailySeedIsDeterministicAndWellSeparated() {
        val day = 2026355L
        val sameA = dailyStarfieldSeed(4409, day)
        val sameB = dailyStarfieldSeed(4409, day)
        val next = dailyStarfieldSeed(4409, day + 1)
        val otherBase = dailyStarfieldSeed(1097, day)

        assertEquals(sameA, sameB)
        assertNotEquals(sameA, next)
        assertNotEquals(sameA, otherBase)
        assertNotEquals(0, dailyStarfieldSeed(0, 0))
    }

    @Test
    fun dailyShiftOffsetStaysWithinTileBoundsAndChangesDaily() {
        val tileDp = 340f
        val day = 2026355L
        val offA = dailyStarfieldShiftOffset(7919, 2, day, tileDp)
        val offRepeat = dailyStarfieldShiftOffset(7919, 2, day, tileDp)
        val offNext = dailyStarfieldShiftOffset(7919, 2, day + 1, tileDp)

        assertEquals(offA, offRepeat, 0f)
        assertTrue(offA >= 0f && offA < tileDp)
        assertTrue(offNext >= 0f && offNext < tileDp)
        assertNotEquals(offA, offNext)
    }

    @Test
    fun telescopeStarsAreStableSameDayShiftDailyAndStayValid() {
        val day = 2026355L
        val starsA = buildTelescopeStars(day)
        val starsRepeat = buildTelescopeStars(day)
        val starsNext = buildTelescopeStars(day + 1)

        assertEquals(136, starsA.size)
        assertEquals(starsA, starsRepeat)
        assertNotEquals(starsA, starsNext)

        for (s in starsA) {
            assertTrue(s.nx.isFinite() && s.nx in 0f..1f)
            assertTrue(s.ny.isFinite() && s.ny in 0f..1f)
            assertTrue(s.rDp.isFinite() && s.rDp in 0.38f..1.55f)
            assertTrue(s.alpha.isFinite() && s.alpha in 0.18f..0.86f)
            assertTrue(s.phase.isFinite() && s.speed.isFinite() && s.speed > 0f)
        }
    }

    @Test
    fun deepStarFieldBundlePreservesCountsIsStableSameDayAndShiftsDaily() {
        val day = 2026355L
        val fieldA = StarDustField.buildDailyField(day)
        val fieldRepeat = StarDustField.buildDailyField(day)
        val fieldNext = StarDustField.buildDailyField(day + 1)

        assertEquals(96, fieldA.farStars.size)
        assertEquals(52, fieldA.midStars.size)
        assertEquals(24, fieldA.galacticClouds.size)
        assertEquals(14, fieldA.dustRifts.size)
        assertEquals(1350, fieldA.galacticStars.size)

        assertTrue(fieldA.farStars.contentEquals(fieldRepeat.farStars))
        assertTrue(fieldA.midStars.contentEquals(fieldRepeat.midStars))
        assertTrue(fieldA.galacticClouds.contentEquals(fieldRepeat.galacticClouds))
        assertTrue(fieldA.dustRifts.contentEquals(fieldRepeat.dustRifts))
        assertTrue(fieldA.galacticStars.contentEquals(fieldRepeat.galacticStars))

        assertFalse(fieldA.farStars.contentEquals(fieldNext.farStars))
        assertFalse(fieldA.midStars.contentEquals(fieldNext.midStars))
        assertFalse(fieldA.galacticClouds.contentEquals(fieldNext.galacticClouds))
        assertFalse(fieldA.dustRifts.contentEquals(fieldNext.dustRifts))
        assertFalse(fieldA.galacticStars.contentEquals(fieldNext.galacticStars))
    }
}
