package app.lunarium.ui.sky

import kotlin.math.pow

const val BIRTH_GLIDE_DURATION_MS = 5300.0
const val BIRTH_GLIDE_EXTRA_SYNODIC_DAYS = 29.530588

/** Pause between the Moon landing (end of the birth glide) and the Sputnik-1 premiere start. */
internal const val POST_GLIDE_SPUTNIK_PAUSE_SEC = 5.75f

internal const val COMET_FIRST_START_MIN_SEC = 13.0f
internal const val COMET_FIRST_START_MAX_SEC = 15.0f
internal const val COMET_CYCLE_SEC = 75.0f
internal const val COMET_CALM_CYCLE_SEC = 185.0f
internal const val COMET_LIVELY_CYCLE_COUNT = 2
internal const val COMET_REPEAT_START_OFFSET_MIN_SEC = 12.0f
internal const val COMET_DURATION_MIN_SEC = 20.0f
internal const val COMET_DURATION_MAX_SEC = 24.0f
internal const val COMET_SPUTNIK_SAFETY_GAP_SEC = 2.0f

internal fun cometCycleWindowSec(cycleIdx: Int): Float =
    if (cycleIdx < COMET_LIVELY_CYCLE_COUNT) COMET_CYCLE_SEC else COMET_CALM_CYCLE_SEC

internal fun cometCycleStartSec(cycleIdx: Int): Float {
    val idx = cycleIdx.coerceAtLeast(0)
    val lively = idx.coerceAtMost(COMET_LIVELY_CYCLE_COUNT)
    val calm = (idx - COMET_LIVELY_CYCLE_COUNT).coerceAtLeast(0)
    return STARTUP_SPUTNIK_MORATORIUM_SEC + lively * COMET_CYCLE_SEC + calm * COMET_CALM_CYCLE_SEC
}

internal fun cometCycleIndexAt(sessionSec: Float): Int {
    val rel = (sessionSec - STARTUP_SPUTNIK_MORATORIUM_SEC).coerceAtLeast(0f)
    val livelySpan = COMET_LIVELY_CYCLE_COUNT * COMET_CYCLE_SEC
    return if (rel < livelySpan) (rel / COMET_CYCLE_SEC).toInt()
    else COMET_LIVELY_CYCLE_COUNT + ((rel - livelySpan) / COMET_CALM_CYCLE_SEC).toInt()
}

internal data class ScheduledPassWindow(
    val startSec: Float,
    val endSec: Float,
)

/**
 * Punchy asymmetric S-curve for the welcome birth-to-today Moon glide:
 * smooth launch, brisk cosmic surge through the middle (~3.0x peak velocity),
 * and crisp, silky deceleration (f'(1) = 0).
 */
fun birthGlideAsymmetricEase(t: Double): Double {
    val p = t.coerceIn(0.0, 1.0)
    if (p <= 0.0) return 0.0
    if (p >= 1.0) return 1.0
    val u = p.pow(1.03)
    val a = u.pow(3.0)
    val b = (1.0 - u).pow(3.0)
    return a / (a + b)
}

/**
 * Pass-clock offset applied at Moon landing so that `passSec = (activeSec - offset).coerceAtLeast(0)`
 * stays 0 until the Sputnik premiere moratorium is reached exactly [POST_GLIDE_SPUTNIK_PAUSE_SEC] after landing.
 */
internal fun computePostGlidePassClockOffsetSec(
    activeSec: Float,
    sputnikMoratoriumSec: Float = STARTUP_SPUTNIK_MORATORIUM_SEC,
): Float = activeSec + (POST_GLIDE_SPUTNIK_PAUSE_SEC - sputnikMoratoriumSec)

internal fun collectSputnikWindowsInRange(
    rangeStartSec: Float,
    rangeEndSec: Float,
    sessionSalt: Int,
    firstLaunchToday: Boolean,
    maxPasses: Int = 200,
): List<ScheduledPassWindow> {
    val safeSalt = sessionSalt and 0x7FFF_FFFF
    val out = ArrayList<ScheduledPassWindow>(8)
    for (passIndex in 0 until maxPasses) {
        val start = sputnikPassStartSec(passIndex, safeSalt, firstLaunchToday)
        if (start > rangeEndSec) break
        val end = start + sputnikPassDurationSec(passIndex, safeSalt)
        if (end >= rangeStartSec) out.add(ScheduledPassWindow(start, end))
    }
    return out
}

internal fun resolveNonOverlappingCometWindow(
    nominalStartSec: Float,
    durSec: Float,
    cycleEndSec: Float,
    sputnikWindows: List<ScheduledPassWindow>,
    safetyGapSec: Float = COMET_SPUTNIK_SAFETY_GAP_SEC,
): ScheduledPassWindow? {
    var start = nominalStartSec
    val maxStart = cycleEndSec - durSec
    var changed = true
    var guard = 0
    while (changed && guard < 24) {
        changed = false
        guard += 1
        val end = start + durSec
        for (s in sputnikWindows) {
            if (start < s.endSec + safetyGapSec && end > s.startSec - safetyGapSec) {
                start = s.endSec + safetyGapSec
                changed = true
                break
            }
        }
        if (start > maxStart) return null
    }
    return if (start <= maxStart) ScheduledPassWindow(start, start + durSec) else null
}
