package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class LunarReminderMathTest {
    private val utc = TimeZone.getTimeZone("UTC")

    private fun utcMillis(year: Int, month1: Int, day: Int, hour: Int = 0, min: Int = 0): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month1 - 1, day, hour, min, 0)
        }.timeInMillis

    @Test
    fun disabledTogglesReturnNullReminder() {
        val now = utcMillis(2025, 3, 1)
        assertNull(LunarReminderMath.nextReminder(now, LunarReminderConfig()))
    }

    @Test
    fun detectsReal2025And2026LunarEclipsesWithoutFalsePositives() {
        val eclipseFulls = listOf(
            utcMillis(2025, 3, 14, 6, 55), // Total lunar eclipse
            utcMillis(2025, 9, 7, 18, 9),  // Total lunar eclipse
            utcMillis(2026, 3, 3, 11, 38), // Total lunar eclipse
            utcMillis(2026, 8, 28, 4, 18), // Partial lunar eclipse
        )
        for (ts in eclipseFulls) {
            val exactFull = MoonCalculator.phaseNear(ts, MoonQuarter.FULL)
            assertTrue("Expected lunar eclipse near $ts", LunarReminderMath.isLunarEclipseNearFull(exactFull))
        }

        val nonEclipseFulls = listOf(
            utcMillis(2025, 4, 13, 0, 22),
            utcMillis(2025, 5, 12, 16, 56),
            utcMillis(2026, 2, 1, 22, 9),
            utcMillis(2026, 5, 1, 17, 23),
        )
        for (ts in nonEclipseFulls) {
            val exactFull = MoonCalculator.phaseNear(ts, MoonQuarter.FULL)
            assertFalse("Did not expect lunar eclipse near $ts", LunarReminderMath.isLunarEclipseNearFull(exactFull))
        }
    }

    @Test
    fun eclipsePrefersSingleEclipseAlertOverDuplicateFullMoonAlert() {
        val now = utcMillis(2025, 3, 10, 12, 0)
        val cfg = LunarReminderConfig(
            fullMoonEnabled = true,
            newMoonEnabled = false,
            eclipseEnabled = true,
            leadHours = 12,
        )
        val reminder = LunarReminderMath.nextReminder(now, cfg)
        assertNotNull(reminder)
        assertEquals(LunarReminderCategory.LUNAR_ECLIPSE, reminder!!.category)
        assertEquals(reminder.eventEpochMillis - 12L * 3_600_000L, reminder.triggerAtMillis)
    }

    @Test
    fun leadOffsetsAndToggleCombinationsSelectEarliestUpcomingEvent() {
        val now = utcMillis(2025, 4, 1, 0, 0)
        // Next Full Moon is 2025-04-13 (~00:22 UTC); next New Moon is 2025-04-27 (~19:31 UTC).
        val both = LunarReminderMath.nextReminder(
            now,
            LunarReminderConfig(fullMoonEnabled = true, newMoonEnabled = true, leadHours = 24),
        )!!
        assertEquals(LunarReminderCategory.FULL_MOON, both.category)
        assertEquals(both.eventEpochMillis - 24L * 3_600_000L, both.triggerAtMillis)
        assertEquals(24, both.leadHours)

        val newOnly = LunarReminderMath.nextReminder(
            now,
            LunarReminderConfig(fullMoonEnabled = false, newMoonEnabled = true, leadHours = 0),
        )!!
        assertEquals(LunarReminderCategory.NEW_MOON, newOnly.category)
        assertEquals(newOnly.eventEpochMillis, newOnly.triggerAtMillis)
    }

    @Test
    fun deduplicationSkipsAlreadyFiredKeyAndFiresUpcomingPeakIfLeadWindowCrossed() {
        val exactFull = MoonCalculator.phaseNear(utcMillis(2025, 4, 13, 0, 22), MoonQuarter.FULL)
        // 6 hours before exact Full Moon with 24h lead: idealTrigger passed 18h ago, peak still upcoming
        val sixHoursBefore = exactFull - 6L * 3_600_000L
        val cfg = LunarReminderConfig(fullMoonEnabled = true, leadHours = 24)

        val first = LunarReminderMath.nextReminder(sixHoursBefore, cfg)!!
        assertEquals(exactFull, first.eventEpochMillis)
        assertEquals(sixHoursBefore, first.triggerAtMillis)

        // After firing, lastFiredEventKey prevents double-firing and advances to next Full Moon
        val afterFired = LunarReminderMath.nextReminder(
            sixHoursBefore + 1_000L,
            cfg.copy(lastFiredEventKey = first.eventKey),
        )!!
        assertTrue(afterFired.eventEpochMillis > exactFull)
    }

    @Test
    fun customEclipseHookSchedulesProvidedTimestamp() {
        val customEpoch = utcMillis(2026, 6, 15, 18, 0)
        val cfg = LunarReminderConfig(
            eclipseEnabled = true,
            leadHours = 12,
            customEclipseEpochsMillis = listOf(customEpoch),
        )
        val reminder = LunarReminderMath.nextReminder(utcMillis(2026, 6, 14, 0, 0), cfg)!!
        assertEquals(LunarReminderCategory.LUNAR_ECLIPSE, reminder.category)
        assertEquals(customEpoch, reminder.eventEpochMillis)
        assertEquals(customEpoch - 12L * 3_600_000L, reminder.triggerAtMillis)
    }

    @Test
    fun customSevenDayLeadTimeAndClampingWorkAcrossCycles() {
        val now = utcMillis(2025, 4, 1, 0, 0)
        // Next Full Moon is 2025-04-13 (~00:22 UTC); 168h (7d) prior is ~2025-04-06 00:22 UTC.
        val weekBefore = LunarReminderMath.nextReminder(
            now,
            LunarReminderConfig(
                fullMoonEnabled = true,
                newMoonEnabled = true,
                eclipseEnabled = true,
                leadHours = 168,
            ),
            horizonLunations = 1,
        )!!
        assertEquals(LunarReminderCategory.FULL_MOON, weekBefore.category)
        assertEquals(168, weekBefore.leadHours)
        assertEquals(weekBefore.eventEpochMillis - 168L * 3_600_000L, weekBefore.triggerAtMillis)
        assertTrue(weekBefore.triggerAtMillis > now)

        // Lead time clamps safely to 0..720 (30 days max).
        assertEquals(0, LunarReminderConfig(leadHours = -10).normalizedLeadHours)
        assertEquals(720, LunarReminderConfig(leadHours = 999).normalizedLeadHours)
    }
}
