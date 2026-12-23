package app.lunarium.ui.discovery

internal const val DISCOVERY_NORMAL_DWELL_MS = 38_000L
internal const val DISCOVERY_EXPLORING_DWELL_MS = 28_000L
internal const val DISCOVERY_EXPLORING_THRESHOLD = 5
internal const val DISCOVERY_MEANINGFUL_VISIT_DWELL_MS = 25_000L
internal const val DISCOVERY_TARGET_HORIZON_VISITS = 26
internal const val DISCOVERY_BIRTH_DEFER_DWELL_MS = 28_000L
internal const val DISCOVERY_MODAL_SETTLE_MS = 3_500L
internal const val DISCOVERY_ENTRY_GRACE_MS = 6_000L
internal const val DISCOVERY_READ_BASE_MS = 4_500L
internal const val DISCOVERY_READ_PER_WORD_MS = 250L
internal const val DISCOVERY_READ_MIN_MS = 7_000L
internal const val DISCOVERY_READ_MAX_MS = 11_000L

private val WHITESPACE_REGEX = Regex("\\s+")
private val YMD_REGEX = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")

internal data class DiscoveryStoreSnapshot(
    val lastShownYmd: String? = null,
    val dismissStreak: Int = 0,
    val shownIds: Set<DiscoveryTipId> = emptySet(),
    val birthSkipAtMs: Long = 0L,
    val birthTipShown: Boolean = false,
    val meaningfulVisitCount: Int = 0,
    val lastShownVisitCount: Int = -1,
)

internal data class DiscoveryTimerState(
    val activeDwellMs: Long = 0L,
    val modalCooldownMs: Long = 0L,
    val entryGraceMs: Long = 0L,
    val wasAppResumed: Boolean = false,
)

/**
 * Dynamic reading time for the melting golden rim:
 * `(4500ms + 250ms * wordCount)` clamped to `[7000ms, 11000ms]`.
 */
internal fun readingTimeMs(text: String): Long {
    val trimmed = text.trim()
    val wordCount = if (trimmed.isEmpty()) 0 else trimmed.split(WHITESPACE_REGEX).count { it.isNotEmpty() }
    return (DISCOVERY_READ_BASE_MS + DISCOVERY_READ_PER_WORD_MS * wordCount)
        .coerceIn(DISCOVERY_READ_MIN_MS, DISCOVERY_READ_MAX_MS)
}

/**
 * Meaningful-visit gap between discovery tips:
 * - `baseGap = (26 / remainingUnmasteredCount).coerceIn(2, 14)` scales naturally with unexplored features.
 * - `politeBrake = dismissStreak.coerceIn(0, 3)` adds +1/+2/+3 visits after explicit `X` dismissals.
 */
internal fun requiredVisitGap(remainingUnmasteredCount: Int, dismissStreak: Int): Int {
    if (remainingUnmasteredCount <= 0) return Int.MAX_VALUE
    val baseGap = (DISCOVERY_TARGET_HORIZON_VISITS / remainingUnmasteredCount).coerceIn(2, 14)
    val politeBrake = dismissStreak.coerceIn(0, 3)
    return baseGap + politeBrake
}

internal fun requiredDwellMs(remainingUnmasteredCount: Int): Long =
    if (remainingUnmasteredCount >= DISCOVERY_EXPLORING_THRESHOLD) DISCOVERY_EXPLORING_DWELL_MS
    else DISCOVERY_NORMAL_DWELL_MS

/**
 * Pure JVM day difference between two `YYYY-MM-DD` dates using integer Gregorian math (minSdk 24 safe).
 * Returns `null` if either date string is malformed.
 */
internal fun daysBetweenYmd(fromYmd: String?, toYmd: String?): Int? {
    val fromDays = ymdToEpochDay(fromYmd) ?: return null
    val toDays = ymdToEpochDay(toYmd) ?: return null
    return (toDays - fromDays).toInt()
}

private fun ymdToEpochDay(ymd: String?): Long? {
    if (ymd.isNullOrBlank()) return null
    val match = YMD_REGEX.matchEntire(ymd.trim()) ?: return null
    val year = match.groupValues[1].toLong()
    val month = match.groupValues[2].toInt()
    val day = match.groupValues[3].toInt()
    if (month !in 1..12 || day !in 1..31) return null
    val y = year - if (month <= 2) 1L else 0L
    val era = if (y >= 0L) y / 400L else (y - 399L) / 400L
    val yoe = y - era * 400L
    val mp = month + if (month > 2) -3 else 9
    val doy = (153L * mp + 2L) / 5L + day - 1L
    val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
    return era * 146_097L + doe - 719_468L
}

internal fun isInDiscoveryQuietZone(
    showWelcome: Boolean,
    isWelcomeGlideActive: Boolean,
    isScrubbing: Boolean,
    suppressForModal: Boolean,
    isAppResumed: Boolean,
    isOnMainTabs: Boolean,
): Boolean =
    showWelcome || isWelcomeGlideActive || isScrubbing || suppressForModal || !isAppResumed || !isOnMainTabs

internal fun stepDiscoveryTimer(
    state: DiscoveryTimerState,
    elapsedMs: Long,
    showWelcome: Boolean,
    isWelcomeGlideActive: Boolean,
    isScrubbing: Boolean,
    suppressForModal: Boolean,
    isAppResumed: Boolean,
    isOnMainTabs: Boolean,
): DiscoveryTimerState {
    if (showWelcome) return DiscoveryTimerState()
    if (!isAppResumed) {
        return state.copy(entryGraceMs = 0L, wasAppResumed = false)
    }
    val safeElapsed = elapsedMs.coerceAtLeast(0L)
    val baseEntryGrace = if (!state.wasAppResumed) 0L else state.entryGraceMs
    val nextEntryGrace = (baseEntryGrace + safeElapsed).coerceAtMost(DISCOVERY_ENTRY_GRACE_MS)
    if (isWelcomeGlideActive || suppressForModal || isScrubbing || !isOnMainTabs) {
        return DiscoveryTimerState(
            activeDwellMs = state.activeDwellMs,
            modalCooldownMs = DISCOVERY_MODAL_SETTLE_MS,
            entryGraceMs = nextEntryGrace,
            wasAppResumed = true,
        )
    }
    val nextCooldown = (state.modalCooldownMs - safeElapsed).coerceAtLeast(0L)
    val nextDwell = (state.activeDwellMs + safeElapsed).coerceAtMost(DISCOVERY_NORMAL_DWELL_MS)
    return DiscoveryTimerState(
        activeDwellMs = nextDwell,
        modalCooldownMs = nextCooldown,
        entryGraceMs = nextEntryGrace,
        wasAppResumed = true,
    )
}

internal fun decideDiscoveryTip(
    todayYmd: String,
    lastShownYmd: String?,
    dismissStreak: Int,
    shownIds: Set<DiscoveryTipId>,
    masteredIds: Set<DiscoveryTipId>,
    shownInSession: Boolean,
    notificationPromptShownInSession: Boolean,
    showWelcome: Boolean,
    isWelcomeGlideActive: Boolean,
    isScrubbing: Boolean,
    suppressForModal: Boolean,
    isAppResumed: Boolean,
    isOnMainTabs: Boolean,
    activeDwellMs: Long,
    birthYmd: String?,
    birthSkipAtMs: Long,
    birthTipShown: Boolean,
    modalCooldownMs: Long = 0L,
    entryGraceMs: Long = DISCOVERY_ENTRY_GRACE_MS,
    meaningfulVisitCount: Int = 1,
    lastShownVisitCount: Int = -1,
    catalog: List<DiscoveryTip> = DISCOVERY_TIPS,
): DiscoveryTip? {
    if (shownInSession || notificationPromptShownInSession) return null
    if (isInDiscoveryQuietZone(showWelcome, isWelcomeGlideActive, isScrubbing, suppressForModal, isAppResumed, isOnMainTabs)) {
        return null
    }
    if (modalCooldownMs > 0L || entryGraceMs < DISCOVERY_ENTRY_GRACE_MS) return null

    val birthBenefitEligible = birthSkipAtMs > 0L &&
        birthYmd.isNullOrBlank() &&
        !birthTipShown &&
        DiscoveryTipId.BIRTH_DATE_BENEFIT !in shownIds &&
        DiscoveryTipId.BIRTH_DATE_BENEFIT !in masteredIds
    val remainingNormalTips = catalog.filter { tip ->
        tip.id != DiscoveryTipId.BIRTH_DATE_BENEFIT &&
            tip.id !in shownIds &&
            tip.id !in masteredIds
    }
    val remainingCount = remainingNormalTips.size + if (birthBenefitEligible) 1 else 0
    if (remainingCount <= 0) return null

    if (lastShownVisitCount >= 0) {
        val visitsElapsed = meaningfulVisitCount - lastShownVisitCount
        if (visitsElapsed < requiredVisitGap(remainingCount, dismissStreak)) return null
    } else if (meaningfulVisitCount < 1) {
        return null
    }

    if (birthBenefitEligible && activeDwellMs >= DISCOVERY_BIRTH_DEFER_DWELL_MS) {
        return catalog.firstOrNull { it.id == DiscoveryTipId.BIRTH_DATE_BENEFIT }
    }

    if (activeDwellMs < requiredDwellMs(remainingCount)) return null
    return remainingNormalTips.firstOrNull()
}
