package app.lunarium.notifications

import app.lunarium.domain.astronomy.LunarReminderCategory
import app.lunarium.domain.astronomy.LunarReminderMath
import app.lunarium.ui.components.NOTIFICATION_PROMPT_ACTIVE_USE_MS
import app.lunarium.ui.components.NOTIFICATION_PROMPT_ENTRY_GRACE_MS
import app.lunarium.ui.components.NOTIFICATION_PROMPT_MODAL_SETTLE_MS
import app.lunarium.ui.components.NOTIFICATION_PROMPT_POST_GLIDE_MIN_MS
import app.lunarium.ui.components.NotificationPromptSessionState
import app.lunarium.ui.components.NotificationPromptTimerState
import app.lunarium.ui.components.shouldShowNotificationPermissionPrompt
import app.lunarium.ui.components.stepNotificationPromptTimer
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

    @Test
    fun notificationPromptTimerResetsDuringWelcomeAndTicksActiveTimeDuringGlide() {
        val partial = NotificationPromptTimerState(
            accumulatedActiveMs = 9_500L,
            postGlideMs = 3_000L,
            modalCooldownMs = 500L,
            ready = false,
        )

        val duringWelcome = stepNotificationPromptTimer(
            state = partial,
            elapsedMs = 250L,
            showWelcome = true,
            isWelcomeGlideActive = false,
            birthYmd = "1995-05-10",
            permissionGranted = false,
            alreadyPrompted = false,
            isAppResumed = true,
            suppressForModal = false,
            isScrubbing = false,
        )
        assertEquals(0L, duringWelcome.accumulatedActiveMs)
        assertEquals(0L, duringWelcome.postGlideMs)
        assertEquals(0L, duringWelcome.modalCooldownMs)
        assertFalse(duringWelcome.ready)

        // (a) Active time advances during glide while postGlideMs stays 0
        val duringGlide = stepNotificationPromptTimer(
            state = NotificationPromptTimerState(accumulatedActiveMs = 1_000L, postGlideMs = 2_000L, modalCooldownMs = 500L),
            elapsedMs = 4_000L,
            showWelcome = false,
            isWelcomeGlideActive = true,
            birthYmd = "1995-05-10",
            permissionGranted = false,
            alreadyPrompted = false,
            isAppResumed = true,
            suppressForModal = false,
            isScrubbing = false,
        )
        assertEquals(5_000L, duringGlide.accumulatedActiveMs)
        assertEquals(0L, duringGlide.postGlideMs)
        assertEquals(0L, duringGlide.modalCooldownMs)
        assertFalse(duringGlide.ready)

        // Session state reset clears persisted timer state
        NotificationPromptSessionState.timerState = duringGlide
        NotificationPromptSessionState.reset()
        assertEquals(NotificationPromptTimerState(), NotificationPromptSessionState.timerState)
    }

    @Test
    fun notificationPromptTimerPausesWhileBackgroundedAndEnforcesResumeGrace() {
        assertEquals(7_000L, NOTIFICATION_PROMPT_ENTRY_GRACE_MS)
        // Backgrounding pauses active/post-glide progress and resets entry grace
        var state = NotificationPromptTimerState(
            accumulatedActiveMs = 55_000L, postGlideMs = 12_500L, entryGraceMs = 7_000L, wasAppResumed = true,
        )
        state = stepNotificationPromptTimer(
            state = state, elapsedMs = 5_000L, showWelcome = false, isWelcomeGlideActive = false,
            birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = false,
            isAppResumed = false, suppressForModal = false, isScrubbing = false,
        )
        assertEquals(55_000L, state.accumulatedActiveMs)
        assertEquals(12_500L, state.postGlideMs)
        assertEquals(0L, state.entryGraceMs)
        assertFalse(state.wasAppResumed)
        assertFalse(state.ready)

        // Resuming requires a full 7s calm foreground grace even when active/post-glide already satisfied
        state = stepNotificationPromptTimer(
            state = state, elapsedMs = 6_750L, showWelcome = false, isWelcomeGlideActive = false,
            birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = false,
            isAppResumed = true, suppressForModal = false, isScrubbing = false,
        )
        assertEquals(6_750L, state.entryGraceMs)
        assertFalse(state.ready)

        state = stepNotificationPromptTimer(
            state = state, elapsedMs = 250L, showWelcome = false, isWelcomeGlideActive = false,
            birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = false,
            isAppResumed = true, suppressForModal = false, isScrubbing = false,
        )
        assertEquals(7_000L, state.entryGraceMs)
        assertTrue(state.ready)
    }

    @Test
    fun notificationPromptTimerTriggersStrictlyAt55000MsAndEnforcesPostGlideGuard() {
        assertEquals(55_000L, NOTIFICATION_PROMPT_ACTIVE_USE_MS)
        assertEquals(12_500L, NOTIFICATION_PROMPT_POST_GLIDE_MIN_MS)
        assertEquals(7_000L, NOTIFICATION_PROMPT_ENTRY_GRACE_MS)
        var state = NotificationPromptTimerState()
        repeat(219) {
            state = stepNotificationPromptTimer(
                state = state, elapsedMs = 250L, showWelcome = false, isWelcomeGlideActive = false,
                birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = false,
                isAppResumed = true, suppressForModal = false, isScrubbing = false,
            )
        }
        assertEquals(54_750L, state.accumulatedActiveMs)
        assertEquals(12_500L, state.postGlideMs)
        assertEquals(7_000L, state.entryGraceMs)
        assertFalse(state.ready)

        state = stepNotificationPromptTimer(
            state = state, elapsedMs = 250L, showWelcome = false, isWelcomeGlideActive = false,
            birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = false,
            isAppResumed = true, suppressForModal = false, isScrubbing = false,
        )
        assertEquals(55_000L, state.accumulatedActiveMs)
        assertEquals(12_500L, state.postGlideMs)
        assertEquals(7_000L, state.entryGraceMs)
        assertEquals(0L, state.modalCooldownMs)
        assertTrue(state.ready)

        // Post-glide minimum 12.5s guard prevents premature popup even if active time reached 55s
        var afterLongGlide = NotificationPromptTimerState(
            accumulatedActiveMs = 53_000L, postGlideMs = 0L, entryGraceMs = 7_000L, wasAppResumed = true,
        )
        afterLongGlide = stepNotificationPromptTimer(
            state = afterLongGlide, elapsedMs = 12_250L, showWelcome = false, isWelcomeGlideActive = false,
            birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = false,
            isAppResumed = true, suppressForModal = false, isScrubbing = false,
        )
        assertEquals(55_000L, afterLongGlide.accumulatedActiveMs)
        assertEquals(12_250L, afterLongGlide.postGlideMs)
        assertFalse(afterLongGlide.ready)

        afterLongGlide = stepNotificationPromptTimer(
            state = afterLongGlide, elapsedMs = 250L, showWelcome = false, isWelcomeGlideActive = false,
            birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = false,
            isAppResumed = true, suppressForModal = false, isScrubbing = false,
        )
        assertEquals(12_500L, afterLongGlide.postGlideMs)
        assertTrue(afterLongGlide.ready)
    }

    @Test
    fun notificationPromptTimerAdvancesActiveDuringModalAndSettlesAfter3500Ms() {
        assertEquals(3_500L, NOTIFICATION_PROMPT_MODAL_SETTLE_MS)
        // Opening a modal during the first 55s does NOT stall accumulatedActiveMs
        var state = NotificationPromptTimerState(
            accumulatedActiveMs = 50_000L, postGlideMs = 10_000L, entryGraceMs = 7_000L, wasAppResumed = true,
        )
        state = stepNotificationPromptTimer(
            state = state, elapsedMs = 5_000L, showWelcome = false, isWelcomeGlideActive = false,
            birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = false,
            isAppResumed = true, suppressForModal = true, isScrubbing = false,
        )
        assertEquals(55_000L, state.accumulatedActiveMs)
        assertEquals(12_500L, state.postGlideMs)
        assertEquals(3_500L, state.modalCooldownMs)
        assertFalse(state.ready)

        // 3250 ms after closing modal -> still settling
        state = stepNotificationPromptTimer(
            state = state, elapsedMs = 3_250L, showWelcome = false, isWelcomeGlideActive = false,
            birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = false,
            isAppResumed = true, suppressForModal = false, isScrubbing = false,
        )
        assertEquals(250L, state.modalCooldownMs)
        assertFalse(state.ready)

        // Remaining 250 ms completes 3.5s settle -> presents
        state = stepNotificationPromptTimer(
            state = state, elapsedMs = 250L, showWelcome = false, isWelcomeGlideActive = false,
            birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = false,
            isAppResumed = true, suppressForModal = false, isScrubbing = false,
        )
        assertEquals(0L, state.modalCooldownMs)
        assertTrue(state.ready)

        // Scrubbing also arms the 3.5s settle cooldown without stalling active time
        var scrubState = NotificationPromptTimerState(
            accumulatedActiveMs = 54_000L, postGlideMs = 11_500L, entryGraceMs = 7_000L, wasAppResumed = true,
        )
        scrubState = stepNotificationPromptTimer(
            state = scrubState, elapsedMs = 1_000L, showWelcome = false, isWelcomeGlideActive = false,
            birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = false,
            isAppResumed = true, suppressForModal = false, isScrubbing = true,
        )
        assertEquals(55_000L, scrubState.accumulatedActiveMs)
        assertEquals(12_500L, scrubState.postGlideMs)
        assertEquals(3_500L, scrubState.modalCooldownMs)
        assertFalse(scrubState.ready)

        scrubState = stepNotificationPromptTimer(
            state = scrubState, elapsedMs = 3_500L, showWelcome = false, isWelcomeGlideActive = false,
            birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = false,
            isAppResumed = true, suppressForModal = false, isScrubbing = false,
        )
        assertEquals(0L, scrubState.modalCooldownMs)
        assertTrue(scrubState.ready)
    }
}
