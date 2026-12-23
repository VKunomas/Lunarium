package app.lunarium.ui.discovery

import app.lunarium.data.UserProfileState
import app.lunarium.ui.components.SecretsDiscoveryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryPolicyTest {

    @Test
    fun readingTimeMs_clampsBetween7And11Seconds() {
        assertEquals(7_000L, readingTimeMs(""))
        assertEquals(7_000L, readingTimeMs("Short calm tip"))
        assertEquals(7_500L, readingTimeMs("one two three four five six seven eight nine ten eleven twelve"))
        assertEquals(11_000L, readingTimeMs(List(40) { "word" }.joinToString(" ")))
    }

    @Test
    fun daysBetweenYmd_handlesMonthYearAndLeapBoundaries() {
        assertEquals(0, daysBetweenYmd("2026-05-10", "2026-05-10"))
        assertEquals(1, daysBetweenYmd("2026-05-10", "2026-05-11"))
        assertEquals(1, daysBetweenYmd("2024-02-28", "2024-02-29"))
        assertEquals(2, daysBetweenYmd("2024-02-28", "2024-03-01"))
        assertEquals(1, daysBetweenYmd("2025-12-31", "2026-01-01"))
        assertNull(daysBetweenYmd("bad-date", "2026-01-01"))
    }

    @Test
    fun requiredVisitGap_scalesWithRemainingAndAppliesPoliteBrake() {
        assertEquals(2, requiredVisitGap(remainingUnmasteredCount = 10, dismissStreak = 0))
        assertEquals(5, requiredVisitGap(remainingUnmasteredCount = 5, dismissStreak = 0))
        assertEquals(13, requiredVisitGap(remainingUnmasteredCount = 2, dismissStreak = 0))
        assertEquals(14, requiredVisitGap(remainingUnmasteredCount = 1, dismissStreak = 0))
        assertEquals(Int.MAX_VALUE, requiredVisitGap(remainingUnmasteredCount = 0, dismissStreak = 0))

        // Polite X dismiss brake adds +1/+2/+3 capped at +3
        assertEquals(3, requiredVisitGap(remainingUnmasteredCount = 10, dismissStreak = 1))
        assertEquals(4, requiredVisitGap(remainingUnmasteredCount = 10, dismissStreak = 2))
        assertEquals(5, requiredVisitGap(remainingUnmasteredCount = 10, dismissStreak = 3))
        assertEquals(5, requiredVisitGap(remainingUnmasteredCount = 10, dismissStreak = 7))
        assertEquals(17, requiredVisitGap(remainingUnmasteredCount = 1, dismissStreak = 3))
    }

    @Test
    fun decideDiscoveryTip_enforcesSessionCapsAndMeaningfulVisitGate() {
        assertNull(baseDecision(shownInSession = true))
        assertNull(baseDecision(notificationPromptShownInSession = true))
        // Never shown before: requires first meaningful visit
        assertNull(baseDecision(meaningfulVisitCount = 0, lastShownVisitCount = -1))
        assertNotNull(baseDecision(meaningfulVisitCount = 1, lastShownVisitCount = -1))

        // 11 remaining, streak 0 -> gap is 2 meaningful visits (regardless of same calendar day!)
        assertNull(baseDecision(lastShownYmd = "2026-05-10", todayYmd = "2026-05-10", meaningfulVisitCount = 1, lastShownVisitCount = 1))
        assertNull(baseDecision(lastShownYmd = "2026-05-10", todayYmd = "2026-05-10", meaningfulVisitCount = 2, lastShownVisitCount = 1))
        assertNotNull(baseDecision(lastShownYmd = "2026-05-10", todayYmd = "2026-05-10", meaningfulVisitCount = 3, lastShownVisitCount = 1))

        // Polite dismiss brake (+1/+2/+3) and reset on accept (streak -> 0)
        assertNull(baseDecision(dismissStreak = 2, meaningfulVisitCount = 4, lastShownVisitCount = 1))
        assertNotNull(baseDecision(dismissStreak = 2, meaningfulVisitCount = 5, lastShownVisitCount = 1))
        assertNotNull(baseDecision(dismissStreak = 0, meaningfulVisitCount = 3, lastShownVisitCount = 1))
    }

    @Test
    fun decideDiscoveryTip_calmsVisitGapAndDwellAsAppIsMastered() {
        val midMastered = DISCOVERY_TIPS
            .map { it.id }
            .filter { it != DiscoveryTipId.BIRTH_DATE_BENEFIT }
            .drop(5)
            .toSet() // 5 remaining normal tips -> gap 5, dwell 28s
        assertNull(baseDecision(masteredIds = midMastered, meaningfulVisitCount = 5, lastShownVisitCount = 1))
        assertNotNull(baseDecision(masteredIds = midMastered, meaningfulVisitCount = 6, lastShownVisitCount = 1, activeDwellMs = DISCOVERY_EXPLORING_DWELL_MS))

        val mostlyMastered = DISCOVERY_TIPS
            .map { it.id }
            .filter { it != DiscoveryTipId.BIRTH_DATE_BENEFIT }
            .drop(2)
            .toSet() // 2 remaining normal tips -> gap 13, dwell 38s
        assertNull(baseDecision(masteredIds = mostlyMastered, meaningfulVisitCount = 13, lastShownVisitCount = 1))
        assertNull(baseDecision(masteredIds = mostlyMastered, meaningfulVisitCount = 14, lastShownVisitCount = 1, activeDwellMs = DISCOVERY_EXPLORING_DWELL_MS))
        assertNotNull(baseDecision(masteredIds = mostlyMastered, meaningfulVisitCount = 14, lastShownVisitCount = 1, activeDwellMs = DISCOVERY_NORMAL_DWELL_MS))

        // High unmastered count (11 remaining) uses shorter 28s dwell
        assertNotNull(baseDecision(activeDwellMs = DISCOVERY_EXPLORING_DWELL_MS))
        assertNull(baseDecision(activeDwellMs = DISCOVERY_EXPLORING_DWELL_MS - 1L))
    }

    @Test
    fun decideDiscoveryTip_respectsAllQuietZones() {
        assertNull(baseDecision(showWelcome = true))
        assertNull(baseDecision(isWelcomeGlideActive = true))
        assertNull(baseDecision(isScrubbing = true))
        assertNull(baseDecision(suppressForModal = true))
        assertNull(baseDecision(isAppResumed = false))
        assertNull(baseDecision(isOnMainTabs = false))
        assertNull(baseDecision(modalCooldownMs = 500L))
        assertNull(baseDecision(entryGraceMs = 2_000L))
    }

    @Test
    fun decideDiscoveryTip_deferredBirthDateTipOnlyFiresAfterSkipWithoutBirthDate() {
        val deferred = baseDecision(
            activeDwellMs = DISCOVERY_BIRTH_DEFER_DWELL_MS,
            birthYmd = null, birthSkipAtMs = 1_000L, birthTipShown = false,
        )
        assertEquals(DiscoveryTipId.BIRTH_DATE_BENEFIT, deferred?.id)
        assertNull(baseDecision(activeDwellMs = DISCOVERY_BIRTH_DEFER_DWELL_MS - 1L, birthYmd = null, birthSkipAtMs = 1_000L))
        assertEquals(DiscoveryTipId.WIDGETS, baseDecision(birthYmd = "1994-03-12", birthSkipAtMs = 1_000L)?.id)
        assertEquals(DiscoveryTipId.WIDGETS, baseDecision(birthYmd = null, birthSkipAtMs = 1_000L, birthTipShown = true)?.id)
        assertEquals(DiscoveryTipId.WIDGETS, baseDecision(birthYmd = null, birthSkipAtMs = 0L)?.id)
    }

    @Test
    fun decideDiscoveryTip_skipsMasteredAndAlreadyShownTips() {
        val mastered = computeMasteredDiscoveryIds(
            secretsState = SecretsDiscoveryState(scrubMastered = true, observatoryMastered = true, widgetsMastered = true),
            profile = UserProfileState(name = "Alex", birthYmd = "1990-01-01", cityId = "moscow"),
            notificationsEnabled = true,
        )
        assertTrue(DiscoveryTipId.WIDGETS in mastered)
        assertTrue(DiscoveryTipId.NOTIFICATIONS in mastered)
        assertTrue(DiscoveryTipId.PERSONAL_PROFILE in mastered)
        assertTrue(DiscoveryTipId.MOON_SCRUB in mastered)
        assertTrue(DiscoveryTipId.OBSERVATORY_HALLS in mastered)
        assertTrue(DiscoveryTipId.BIRTH_DATE_BENEFIT in mastered)
        assertEquals(DiscoveryTipId.LUNAR_BREATHING, baseDecision(masteredIds = mastered, shownIds = setOf(DiscoveryTipId.SPUTNIK_SIGHTING))?.id)
        assertNull(baseDecision(shownIds = DiscoveryTipId.values().toSet()))
    }

    @Test
    fun discoveryCatalog_includesSecretsGuideAndCoreTips() {
        val catalogIds = DISCOVERY_TIPS.map { it.id }.toSet()
        assertEquals(DiscoveryTipId.values().toSet(), catalogIds)
        assertTrue(DiscoveryTipId.SECRETS_GUIDE in catalogIds)
        assertTrue(DISCOVERY_TIPS.any { it.id == DiscoveryTipId.SECRETS_GUIDE && it.target == DiscoveryTarget.SECRETS })
        assertTrue(DiscoveryTipId.WIDGETS in catalogIds)
        assertTrue(DiscoveryTipId.MOON_SCRUB in catalogIds)
        assertTrue(DiscoveryTipId.SPUTNIK_SIGHTING in catalogIds)
        assertTrue(DiscoveryTipId.OBSERVATORY_HALLS in catalogIds)
    }

    @Test
    fun stepDiscoveryTimer_setsAndDrainsModalCooldown() {
        var timer = stepDiscoveryTimer(DiscoveryTimerState(), 10_000L, false, false, false, false, true, true)
        assertEquals(10_000L, timer.activeDwellMs)
        assertEquals(0L, timer.modalCooldownMs)
        timer = stepDiscoveryTimer(timer, 2_000L, false, false, false, true, true, true)
        assertEquals(10_000L, timer.activeDwellMs)
        assertEquals(DISCOVERY_MODAL_SETTLE_MS, timer.modalCooldownMs)
        timer = stepDiscoveryTimer(timer, DISCOVERY_MODAL_SETTLE_MS, false, false, false, false, true, true)
        assertEquals(0L, timer.modalCooldownMs)
        assertEquals(10_000L + DISCOVERY_MODAL_SETTLE_MS, timer.activeDwellMs)
    }

    private fun baseDecision(
        todayYmd: String = "2026-05-10",
        lastShownYmd: String? = null,
        dismissStreak: Int = 0,
        shownIds: Set<DiscoveryTipId> = emptySet(),
        masteredIds: Set<DiscoveryTipId> = emptySet(),
        shownInSession: Boolean = false,
        notificationPromptShownInSession: Boolean = false,
        showWelcome: Boolean = false,
        isWelcomeGlideActive: Boolean = false,
        isScrubbing: Boolean = false,
        suppressForModal: Boolean = false,
        isAppResumed: Boolean = true,
        isOnMainTabs: Boolean = true,
        activeDwellMs: Long = DISCOVERY_NORMAL_DWELL_MS,
        birthYmd: String? = "1992-07-01",
        birthSkipAtMs: Long = 0L,
        birthTipShown: Boolean = false,
        modalCooldownMs: Long = 0L,
        entryGraceMs: Long = DISCOVERY_ENTRY_GRACE_MS,
        meaningfulVisitCount: Int = 1,
        lastShownVisitCount: Int = -1,
    ): DiscoveryTip? = decideDiscoveryTip(
        todayYmd, lastShownYmd, dismissStreak, shownIds, masteredIds, shownInSession,
        notificationPromptShownInSession, showWelcome, isWelcomeGlideActive, isScrubbing,
        suppressForModal, isAppResumed, isOnMainTabs, activeDwellMs, birthYmd, birthSkipAtMs,
        birthTipShown, modalCooldownMs, entryGraceMs, meaningfulVisitCount, lastShownVisitCount,
    )
}
