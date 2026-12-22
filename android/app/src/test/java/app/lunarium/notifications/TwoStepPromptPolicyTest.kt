package app.lunarium.notifications

import app.lunarium.ui.components.InvitationCardKind
import app.lunarium.ui.components.NOTIFICATION_PROMPT_ACTIVE_USE_MS
import app.lunarium.ui.components.NOTIFICATION_PROMPT_ENTRY_GRACE_MS
import app.lunarium.ui.components.NOTIFICATION_PROMPT_MODAL_SETTLE_MS
import app.lunarium.ui.components.NotificationPromptSessionState
import app.lunarium.ui.components.NotificationPromptTimerState
import app.lunarium.ui.components.offlinePrivacyCaption
import app.lunarium.ui.components.selectInvitationCardKind
import app.lunarium.ui.components.stepNotificationPromptTimer
import app.lunarium.ui.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class TwoStepPromptPolicyTest {

    @Test
    fun dwellEntryGraceAndModalSettleMatchCalmTimings() {
        assertEquals(55_000L, NOTIFICATION_PROMPT_ACTIVE_USE_MS)
        assertEquals(7_000L, NOTIFICATION_PROMPT_ENTRY_GRACE_MS)
        assertEquals(3_500L, NOTIFICATION_PROMPT_MODAL_SETTLE_MS)
    }

    @Test
    fun visitOneShowsWidgetsCardWhenNoneInstalled() {
        val kind = selectInvitationCardKind(
            visitCount = 1,
            firstVisitYmd = "2026-12-21",
            todayYmd = "2026-12-21",
            widgetPromptShown = false,
            anyWidgetInstalled = false,
            notificationPromptShown = false,
            sdkInt = 34,
            permissionGranted = false,
            birthYmd = "1995-05-10",
            showWelcome = false,
            shownThisSession = false,
        )
        assertEquals(InvitationCardKind.WIDGETS, kind)
    }

    @Test
    fun visitOneSkipsWidgetsCardWhenAnyWidgetAlreadyInstalled() {
        val kind = selectInvitationCardKind(
            visitCount = 1,
            firstVisitYmd = "2026-12-21",
            todayYmd = "2026-12-21",
            widgetPromptShown = false,
            anyWidgetInstalled = true,
            notificationPromptShown = false,
            sdkInt = 34,
            permissionGranted = false,
            birthYmd = "1995-05-10",
            showWelcome = false,
            shownThisSession = false,
        )
        assertNull(kind)
    }

    @Test
    fun visitOneAllowsWidgetsCardBelowAndroid13() {
        val widgets = selectInvitationCardKind(
            visitCount = 1,
            firstVisitYmd = "2026-12-21",
            todayYmd = "2026-12-21",
            widgetPromptShown = false,
            anyWidgetInstalled = false,
            notificationPromptShown = false,
            sdkInt = 31,
            permissionGranted = true,
            birthYmd = "1995-05-10",
            showWelcome = false,
            shownThisSession = false,
        )
        assertEquals(InvitationCardKind.WIDGETS, widgets)

        val notifications = selectInvitationCardKind(
            visitCount = 4,
            firstVisitYmd = "2026-12-20",
            todayYmd = "2026-12-21",
            widgetPromptShown = true,
            anyWidgetInstalled = false,
            notificationPromptShown = false,
            sdkInt = 31,
            permissionGranted = false,
            birthYmd = "1995-05-10",
            showWelcome = false,
            shownThisSession = false,
        )
        assertNull(notifications)
    }

    @Test
    fun visitTwoSuppressesNotificationsEvenOnNextCalendarDay() {
        val kind = selectInvitationCardKind(
            visitCount = 2,
            firstVisitYmd = "2026-12-20",
            todayYmd = "2026-12-21",
            widgetPromptShown = true,
            anyWidgetInstalled = false,
            notificationPromptShown = false,
            sdkInt = 34,
            permissionGranted = false,
            birthYmd = "1995-05-10",
            showWelcome = false,
            shownThisSession = false,
        )
        assertNull(kind)
    }

    @Test
    fun visitThreeSameDaySuppressesNotifications() {
        val kind = selectInvitationCardKind(
            visitCount = 3,
            firstVisitYmd = "2026-12-21",
            todayYmd = "2026-12-21",
            widgetPromptShown = true,
            anyWidgetInstalled = false,
            notificationPromptShown = false,
            sdkInt = 34,
            permissionGranted = false,
            birthYmd = "1995-05-10",
            showWelcome = false,
            shownThisSession = false,
        )
        assertNull(kind)
    }

    @Test
    fun visitThreeNextDayShowsNotificationsCard() {
        val kind = selectInvitationCardKind(
            visitCount = 3,
            firstVisitYmd = "2026-12-20",
            todayYmd = "2026-12-21",
            widgetPromptShown = true,
            anyWidgetInstalled = false,
            notificationPromptShown = false,
            sdkInt = 34,
            permissionGranted = false,
            birthYmd = "1995-05-10",
            showWelcome = false,
            shownThisSession = false,
        )
        assertEquals(InvitationCardKind.NOTIFICATIONS, kind)
    }

    @Test
    fun neverShowsSecondCardInSameSessionAndResetClearsSessionFlag() {
        val suppressed = selectInvitationCardKind(
            visitCount = 4,
            firstVisitYmd = "2026-12-20",
            todayYmd = "2026-12-21",
            widgetPromptShown = true,
            anyWidgetInstalled = false,
            notificationPromptShown = false,
            sdkInt = 34,
            permissionGranted = false,
            birthYmd = "1995-05-10",
            showWelcome = false,
            shownThisSession = true,
        )
        assertNull(suppressed)

        NotificationPromptSessionState.timerState = NotificationPromptTimerState(accumulatedActiveMs = 15_000L)
        NotificationPromptSessionState.shownInCurrentSession = true
        NotificationPromptSessionState.reset()
        assertEquals(NotificationPromptTimerState(), NotificationPromptSessionState.timerState)
        assertFalse(NotificationPromptSessionState.shownInCurrentSession)
    }

    @Test
    fun offlinePrivacyCaptionMatchesExactRuAndEnCopy() {
        assertEquals(
            "Полностью офлайн · без сети, подписок и передачи данных — всё остаётся на вашем телефоне.",
            offlinePrivacyCaption(AppLanguage.RU),
        )
        assertEquals(
            "Fully offline · no internet, subscriptions, or data sharing — everything stays on your phone.",
            offlinePrivacyCaption(AppLanguage.EN),
        )
    }

    @Test
    fun replayPreviewOverrideShowsWidgetsCardEvenWhenInstalledAndTriggersAfter55sDwell() {
        val normalSuppressed = selectInvitationCardKind(
            visitCount = 2,
            firstVisitYmd = "2026-12-20",
            todayYmd = "2026-12-21",
            widgetPromptShown = false,
            anyWidgetInstalled = true,
            notificationPromptShown = false,
            sdkInt = 34,
            permissionGranted = false,
            birthYmd = "1995-05-10",
            showWelcome = false,
            shownThisSession = false,
            forceWidgetPreviewAfterReplay = false,
        )
        assertNull(normalSuppressed)

        val replayKind = selectInvitationCardKind(
            visitCount = 2,
            firstVisitYmd = "2026-12-20",
            todayYmd = "2026-12-21",
            widgetPromptShown = false,
            anyWidgetInstalled = true,
            notificationPromptShown = false,
            sdkInt = 34,
            permissionGranted = false,
            birthYmd = "1995-05-10",
            showWelcome = false,
            shownThisSession = false,
            forceWidgetPreviewAfterReplay = true,
        )
        assertEquals(InvitationCardKind.WIDGETS, replayKind)

        var state = NotificationPromptTimerState()
        repeat(219) {
            state = stepNotificationPromptTimer(
                state = state, elapsedMs = 250L, showWelcome = false, isWelcomeGlideActive = false,
                birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = (replayKind == null),
                isAppResumed = true, suppressForModal = false, isScrubbing = false,
            )
        }
        assertFalse(state.ready)
        state = stepNotificationPromptTimer(
            state = state, elapsedMs = 250L, showWelcome = false, isWelcomeGlideActive = false,
            birthYmd = "1995-05-10", permissionGranted = false, alreadyPrompted = (replayKind == null),
            isAppResumed = true, suppressForModal = false, isScrubbing = false,
        )
        assertEquals(55_000L, state.accumulatedActiveMs)
        assertEquals(7_000L, state.entryGraceMs)
        assertTrue(state.ready)

        NotificationPromptSessionState.forceWidgetPreviewAfterReplay = true
        NotificationPromptSessionState.shownInCurrentSession = true
        NotificationPromptSessionState.reset()
        assertFalse(NotificationPromptSessionState.forceWidgetPreviewAfterReplay)
        assertFalse(NotificationPromptSessionState.shownInCurrentSession)
    }

    @Test
    fun formatLocalYmdFormatsZeroPaddedComparableDates() {
        val utc = TimeZone.getTimeZone("UTC")
        val day1 = Calendar.getInstance(utc).apply { clear(); set(2026, Calendar.JANUARY, 5, 23, 59, 0) }.timeInMillis
        val day2 = Calendar.getInstance(utc).apply { clear(); set(2026, Calendar.JANUARY, 6, 0, 1, 0) }.timeInMillis
        val ymd1 = formatLocalYmd(day1, utc)
        val ymd2 = formatLocalYmd(day2, utc)
        assertEquals("2026-01-05", ymd1)
        assertEquals("2026-01-06", ymd2)
        assertTrue(ymd2 > ymd1)
    }
}
