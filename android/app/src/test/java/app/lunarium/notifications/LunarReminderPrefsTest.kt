package app.lunarium.notifications

import app.lunarium.domain.astronomy.LunarReminderCategory
import app.lunarium.domain.astronomy.LunarReminderMath
import app.lunarium.ui.components.shouldShowNotificationPermissionPrompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class LunarReminderPrefsTest {

    private fun utcMillis(year: Int, month1: Int, day: Int, hour: Int = 0, min: Int = 0): Long =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month1 - 1, day, hour, min, 0)
        }.timeInMillis

    @Test
    fun optionOneCleanInstallDefaultsEnableCoreFiveAndKeepSecondImpulseOff() {
        assertTrue(LunarReminderPrefs.DEFAULT_FULL_MOON_ENABLED)
        assertTrue(LunarReminderPrefs.DEFAULT_NEW_MOON_ENABLED)
        assertTrue(LunarReminderPrefs.DEFAULT_ECLIPSE_ENABLED)
        assertTrue(LunarReminderPrefs.DEFAULT_LUNAR_RETURN_ENABLED)
        assertTrue(LunarReminderPrefs.DEFAULT_DAILY_PERSONAL_ENABLED)
        assertEquals(9, LunarReminderPrefs.DEFAULT_DAILY_PERSONAL_HOUR)
        assertFalse(LunarReminderPrefs.DEFAULT_DAILY_SECOND_IMPULSE_ENABLED)
        assertEquals(18, LunarReminderPrefs.DEFAULT_DAILY_SECOND_IMPULSE_HOUR)

        val cfg = LunarReminderPrefs.defaultConfig()
        assertTrue(cfg.fullMoonEnabled)
        assertTrue(cfg.newMoonEnabled)
        assertTrue(cfg.eclipseEnabled)
        assertTrue(cfg.lunarReturnEnabled)
        assertTrue(cfg.dailyPersonalEnabled)
        assertEquals(9, cfg.dailyPersonalHour)
        assertFalse(cfg.dailySecondImpulseEnabled)
        assertEquals(18, cfg.dailySecondImpulseHour)
        assertEquals(0, cfg.leadHours)
    }

    @Test
    fun optionOneDefaultsWithBirthDateNeverScheduleSecondImpulse() {
        val birthNoon = utcMillis(1994, 7, 14, 12, 0)
        val cfg = LunarReminderPrefs.defaultConfig(
            birthNoonMillis = birthNoon,
            utcOffsetMillis = 3L * 3_600_000L,
        )
        assertTrue(cfg.anyEnabled)
        val morning = LunarReminderMath.nextReminder(utcMillis(2025, 3, 1, 5, 0), cfg)
        assertNotNull(morning)
        assertEquals(LunarReminderCategory.DAILY_PERSONAL, morning!!.category)

        val afterMorning = LunarReminderMath.nextReminder(
            utcMillis(2025, 3, 1, 6, 1),
            cfg.copy(lastFiredEventKey = morning.eventKey),
        )
        assertNotNull(afterMorning)
        assertNotEquals(LunarReminderCategory.DAILY_IMPULSE_SECOND, afterMorning!!.category)
    }

    @Test
    fun postBirthNotificationPermissionGateRespectsApiBirthDateWelcomeAndFlags() {
        // Below Android 13 (API 33) -> never show prompt
        assertFalse(shouldShowNotificationPermissionPrompt(32, "1995-05-10", false, false, false))
        // Before birth date entry -> never show on cold start
        assertFalse(shouldShowNotificationPermissionPrompt(33, null, false, false, false))
        assertFalse(shouldShowNotificationPermissionPrompt(33, "   ", false, false, false))
        // While Welcome is still open -> wait until dismissed
        assertFalse(shouldShowNotificationPermissionPrompt(33, "1995-05-10", true, false, false))
        // Already granted or already prompted -> never nag again
        assertFalse(shouldShowNotificationPermissionPrompt(33, "1995-05-10", false, true, false))
        assertFalse(shouldShowNotificationPermissionPrompt(33, "1995-05-10", false, false, true))
        // All gates satisfied -> show once
        assertTrue(shouldShowNotificationPermissionPrompt(33, "1995-05-10", false, false, false))
    }
}
