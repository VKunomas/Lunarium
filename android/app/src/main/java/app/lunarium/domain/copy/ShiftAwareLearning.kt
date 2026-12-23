package app.lunarium.domain.copy

/** One active feedback signal retained inside the short shift-detection window. */
data class ShiftSignalEntry(
    val day: Int,
    val positive: Boolean,
    val axisKey: String? = null,
)

/** Persistent second-layer memory tracking drift, misses, and idle gaps without calendar decay. */
data class ShiftState(
    val window: List<ShiftSignalEntry> = emptyList(),
    val consecutiveMisses: Int = 0,
    val lastActiveDay: Int = LearningBank.NEVER,
    val shiftCount: Int = 0,
) {
    fun daysSinceLastActive(today: Int): Int =
        if (lastActiveDay == LearningBank.NEVER || today <= lastActiveDay) 0 else today - lastActiveDay

    fun hasShiftedRecently(): Boolean = shiftCount > 0
}

/** Result of evaluating an active signal against the historical anchor state. */
data class ShiftEvaluation(
    val state: ShiftState,
    val shouldDampenAnchor: Boolean,
)

/**
 * Shift-aware two-layer learning policy (0% calendar-time decay during pauses).
 *
 * Weights stay intact across 30-day or 180-day pauses. Soft reweighting (`* 0.65`) triggers only
 * when at least [MIN_DRIFT_SIGNALS] active signals accumulate and show either a high miss ratio
 * (`>= 0.45`) or a sustained recent axis shift away from the anchor top axis.
 */
object ShiftAwareLearning {
    const val WINDOW_SIZE = 12
    const val MIN_DRIFT_SIGNALS = 4
    const val MISS_RATIO_THRESHOLD = 0.45
    const val ANCHOR_DAMP_FACTOR = 0.65
    private const val TAIL_WINDOW = 6

    fun recordSignal(
        current: ShiftState,
        today: Int,
        positive: Boolean,
        axisKey: String?,
        previousTopAxisKey: String?,
    ): ShiftEvaluation {
        val cleanAxis = axisKey?.let { CopyLearningProfile.sanitize(it).uppercase() }
        val nextWindow = (current.window + ShiftSignalEntry(today, positive, cleanAxis))
            .takeLast(WINDOW_SIZE)
        val nextMisses = if (positive) 0 else current.consecutiveMisses + 1
        val nextLastDay = if (current.lastActiveDay == LearningBank.NEVER) {
            today
        } else {
            maxOf(current.lastActiveDay, today)
        }
        val drifted = hasRealDrift(nextWindow, previousTopAxisKey)
        val nextState = ShiftState(
            window = nextWindow,
            consecutiveMisses = nextMisses,
            lastActiveDay = nextLastDay,
            shiftCount = if (drifted) minOf(current.shiftCount + 1, MAX_SHIFT_COUNT) else current.shiftCount,
        )
        return ShiftEvaluation(nextState, shouldDampenAnchor = drifted)
    }

    /** Marks activity day (e.g. calibration) without altering the miss/axis drift window. */
    fun touchActiveDay(current: ShiftState, today: Int): ShiftState {
        val nextLastDay = if (current.lastActiveDay == LearningBank.NEVER) {
            today
        } else {
            maxOf(current.lastActiveDay, today)
        }
        return if (nextLastDay == current.lastActiveDay) current else current.copy(lastActiveDay = nextLastDay)
    }

    private fun hasRealDrift(window: List<ShiftSignalEntry>, previousTopAxisKey: String?): Boolean {
        if (window.size < MIN_DRIFT_SIGNALS) return false
        val misses = window.count { !it.positive }
        if (misses.toDouble() / window.size.toDouble() >= MISS_RATIO_THRESHOLD) return true
        if (previousTopAxisKey == null) return false
        val prev = previousTopAxisKey.uppercase()
        if (isAxisShifted(window, prev)) return true
        return isAxisShifted(window.takeLast(TAIL_WINDOW), prev)
    }

    private fun isAxisShifted(slice: List<ShiftSignalEntry>, previousTopAxisKey: String): Boolean {
        val counts = HashMap<String, Int>()
        for (entry in slice) {
            val k = entry.axisKey ?: continue
            counts[k] = (counts[k] ?: 0) + 1
        }
        val top = counts.maxByOrNull { it.value } ?: return false
        return top.key != previousTopAxisKey && top.value >= MIN_DRIFT_SIGNALS
    }

    /** Encodes [ShiftState] into a compact codec segment (`misses;lastDay;shifts;day:p:axis,...`). */
    fun encode(state: ShiftState): String {
        val entries = state.window.joinToString(",") { e ->
            val flag = if (e.positive) "1" else "0"
            val axis = e.axisKey ?: ""
            "${e.day}:$flag:$axis"
        }
        return "${state.consecutiveMisses};${state.lastActiveDay};${state.shiftCount};$entries"
    }

    fun decode(raw: String, validAxes: Set<String>): ShiftState {
        val fields = raw.split(";")
        if (fields.size != 4) return ShiftState()
        val misses = fields[0].toIntOrNull()?.coerceAtLeast(0) ?: return ShiftState()
        val lastDay = fields[1].toIntOrNull() ?: return ShiftState()
        val shifts = fields[2].toIntOrNull()?.coerceIn(0, MAX_SHIFT_COUNT) ?: return ShiftState()
        val entries = if (fields[3].isEmpty()) {
            emptyList()
        } else {
            fields[3].split(",").mapNotNull { token ->
                val parts = token.split(":")
                if (parts.size != 3) return@mapNotNull null
                val day = parts[0].toIntOrNull() ?: return@mapNotNull null
                val positive = when (parts[1]) {
                    "1" -> true
                    "0" -> false
                    else -> return@mapNotNull null
                }
                val axis = parts[2].takeIf { it.isNotEmpty() && it in validAxes }
                ShiftSignalEntry(day, positive, axis)
            }.takeLast(WINDOW_SIZE)
        }
        return ShiftState(entries, misses, lastDay, shifts)
    }

    private const val MAX_SHIFT_COUNT = 9_999
}
