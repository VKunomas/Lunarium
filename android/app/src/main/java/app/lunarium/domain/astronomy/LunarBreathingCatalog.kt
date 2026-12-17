package app.lunarium.domain.astronomy

enum class BreathingVisualTheme(
    val key: String,
    val titleRu: String,
    val titleEn: String,
) {
    LUNAR_LOTUS("lunar_lotus", "Лунный лотос", "Lunar Lotus"),
    STAR_POLLEN("star_pollen", "Звёздная пыльца", "Star Pollen"),
    TIDAL_ORBITS("tidal_orbits", "Орбиты прилива", "Tidal Orbits");

    fun title(isRu: Boolean): String = if (isRu) titleRu else titleEn

    companion object {
        fun fromKey(raw: String?): BreathingVisualTheme =
            entries.firstOrNull { it.key == raw } ?: LUNAR_LOTUS
    }
}

enum class BreathPhaseKind {
    INHALE,
    INHALE_TOP_UP,
    HOLD_FULL,
    EXHALE,
    HOLD_EMPTY,
}

data class BreathSegment(
    val kind: BreathPhaseKind,
    val durationMs: Long,
)

data class BreathingProtocol(
    val id: BreathingModeId,
    val segments: List<BreathSegment>,
    val defaultCycles: Int,
    val ultraDimOled: Boolean,
    val quarterBeam: Boolean,
) {
    val cycleDurationMs: Long get() = segments.sumOf { it.durationMs }
    val totalDurationMs: Long get() = cycleDurationMs * defaultCycles.coerceAtLeast(1)
}

data class BreathFrame(
    val segmentIndex: Int,
    val kind: BreathPhaseKind,
    val segmentFraction: Float,
    val breathLevel: Float,
    val cycleIndex: Int,
    val totalCycles: Int,
    val remainingSecInSegment: Int,
    val isCompleted: Boolean,
)

/**
 * Pure-JVM 4-mode lunar breathing protocols and smooth-sigmoid frame evaluator.
 */
object LunarBreathingEngine {
    fun protocolFor(id: BreathingModeId): BreathingProtocol = when (id) {
        BreathingModeId.LUNAR_SLEEP -> BreathingProtocol(
            id = id,
            segments = listOf(
                BreathSegment(BreathPhaseKind.INHALE, 4_000L),
                BreathSegment(BreathPhaseKind.HOLD_FULL, 7_000L),
                BreathSegment(BreathPhaseKind.EXHALE, 8_000L),
            ),
            defaultCycles = 4,
            ultraDimOled = true,
            quarterBeam = false,
        )

        BreathingModeId.ANXIETY_RESET -> BreathingProtocol(
            id = id,
            segments = listOf(
                BreathSegment(BreathPhaseKind.INHALE, 2_600L),
                BreathSegment(BreathPhaseKind.INHALE_TOP_UP, 1_100L),
                BreathSegment(BreathPhaseKind.EXHALE, 6_300L),
            ),
            defaultCycles = 6,
            ultraDimOled = false,
            quarterBeam = false,
        )

        BreathingModeId.CLEAR_FOCUS -> BreathingProtocol(
            id = id,
            segments = listOf(
                BreathSegment(BreathPhaseKind.INHALE, 4_000L),
                BreathSegment(BreathPhaseKind.HOLD_FULL, 4_000L),
                BreathSegment(BreathPhaseKind.EXHALE, 4_000L),
                BreathSegment(BreathPhaseKind.HOLD_EMPTY, 4_000L),
            ),
            defaultCycles = 4,
            ultraDimOled = false,
            quarterBeam = true,
        )

        BreathingModeId.MORNING_IMPULSE -> BreathingProtocol(
            id = id,
            segments = listOf(
                BreathSegment(BreathPhaseKind.INHALE, 3_000L),
                BreathSegment(BreathPhaseKind.HOLD_FULL, 1_000L),
                BreathSegment(BreathPhaseKind.EXHALE, 2_000L),
            ),
            defaultCycles = 8,
            ultraDimOled = false,
            quarterBeam = false,
        )
    }

    fun smoothSigmoid(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    fun evaluateFrame(protocol: BreathingProtocol, elapsedMs: Long): BreathFrame {
        val segments = protocol.segments
        val cycles = protocol.defaultCycles.coerceAtLeast(1)
        if (segments.isEmpty()) {
            return BreathFrame(0, BreathPhaseKind.HOLD_EMPTY, 1f, 0f, 0, cycles, 0, true)
        }
        val cycleMs = segments.sumOf { it.durationMs.coerceAtLeast(1L) }
        val totalMs = cycleMs * cycles
        val clampedElapsed = elapsedMs.coerceAtLeast(0L)
        if (clampedElapsed >= totalMs) {
            return BreathFrame(
                segmentIndex = segments.lastIndex,
                kind = segments.last().kind,
                segmentFraction = 1f,
                breathLevel = 0f,
                cycleIndex = cycles - 1,
                totalCycles = cycles,
                remainingSecInSegment = 0,
                isCompleted = true,
            )
        }

        val cycleIndex = (clampedElapsed / cycleMs).toInt().coerceIn(0, cycles - 1)
        var inCycleMs = clampedElapsed % cycleMs
        var segIdx = segments.lastIndex
        var segFrac = 1f
        var remainingMs = 0L

        for (i in segments.indices) {
            val dur = segments[i].durationMs.coerceAtLeast(1L)
            if (inCycleMs < dur || i == segments.lastIndex) {
                segIdx = i
                segFrac = (inCycleMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                remainingMs = (dur - inCycleMs).coerceAtLeast(0L)
                break
            }
            inCycleMs -= dur
        }

        val kind = segments[segIdx].kind
        val hasTopUp = segments.any { it.kind == BreathPhaseKind.INHALE_TOP_UP }
        val eased = smoothSigmoid(segFrac)
        val breathLevel = when (kind) {
            BreathPhaseKind.INHALE -> if (hasTopUp) 0.80f * eased else eased
            BreathPhaseKind.INHALE_TOP_UP -> 0.80f + 0.20f * eased
            BreathPhaseKind.HOLD_FULL -> 1f
            BreathPhaseKind.EXHALE -> 1f - eased
            BreathPhaseKind.HOLD_EMPTY -> 0f
        }.coerceIn(0f, 1f)

        val remainingSec = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
        return BreathFrame(
            segmentIndex = segIdx,
            kind = kind,
            segmentFraction = segFrac,
            breathLevel = breathLevel,
            cycleIndex = cycleIndex,
            totalCycles = cycles,
            remainingSecInSegment = remainingSec,
            isCompleted = false,
        )
    }
}
