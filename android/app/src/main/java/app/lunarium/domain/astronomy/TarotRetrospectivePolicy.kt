package app.lunarium.domain.astronomy

/**
 * Pure-JVM offline policy for quiet 14-day retrospective outcome invitations in the Tarot Mirror.
 *
 * Eligible spreads match K-10l §1.3: non-daily New Moon, Full Moon, Lunar Threshold, or Small Cross
 * readings aged at least [MIN_AGE_DAYS] days with a blank `outcomeNote` and not dismissed.
 */
object TarotRetrospectivePolicy {
    const val MIN_AGE_DAYS = 14
    const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    const val MIN_AGE_MILLIS = MIN_AGE_DAYS * DAY_MILLIS

    fun isRetrospectiveSpread(entry: TarotMirrorEntry): Boolean =
        !entry.isDaily && (
            entry.spreadKind == TarotSpreadKind.SMALL_CROSS ||
                entry.spreadKind == TarotSpreadKind.LUNAR_THRESHOLD ||
                entry.lunarWave == TarotLunarWave.NEW_SEEDING ||
                entry.lunarWave == TarotLunarWave.FULL_ILLUMINATION
            )

    fun isEligible(entry: TarotMirrorEntry, nowEpochMillis: Long): Boolean =
        isRetrospectiveSpread(entry) &&
            entry.outcomeNote.isBlank() &&
            !entry.outcomeDismissed &&
            (nowEpochMillis - entry.epochMillis) >= MIN_AGE_MILLIS

    fun ageDays(entry: TarotMirrorEntry, nowEpochMillis: Long): Int =
        ((nowEpochMillis - entry.epochMillis).coerceAtLeast(0L) / DAY_MILLIS).toInt()

    fun selectPromptCandidate(
        entries: List<TarotMirrorEntry>,
        nowEpochMillis: Long,
    ): TarotMirrorEntry? = entries
        .asSequence()
        .filter { isEligible(it, nowEpochMillis) }
        .sortedWith(compareByDescending<TarotMirrorEntry> { it.epochMillis }.thenBy { it.id })
        .firstOrNull()
}
