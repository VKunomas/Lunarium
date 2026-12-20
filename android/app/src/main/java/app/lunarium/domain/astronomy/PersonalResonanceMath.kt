package app.lunarium.domain.astronomy

import app.lunarium.domain.astronomy.MoonEphemerisTables.MS_PER_DAY
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt

data class PersonalResonanceSnapshot(
    val birthPhase: Double,
    val birthNoonMillis: Long,
    val phaseDeltaDeg: Double,
    val resonanceStrength: Float,
    val isPeakWindow: Boolean,
    val daysUntilNextReturn: Int,
    val nextReturnOffsetDays: Double,
    val alignmentFraction: Float = PersonalResonanceMath.alignmentFraction(phaseDeltaDeg),
    val alignmentPercent: Int = PersonalResonanceMath.alignmentPercent(phaseDeltaDeg),
    val nearestPeakDirection: Int = 0,
)

/**
 * Pure-JVM math for personal lunar phase return windows, smooth resonance glow,
 * ruler density curves, and monthly calendar resonance highlights.
 */
object PersonalResonanceMath {
    private const val RESONANCE_CUTOFF_DEG = 28.0
    private const val PEAK_WINDOW_DEG = 14.0
    private const val CALENDAR_WAVE_CUTOFF_DEG = 75.0
    private const val MONTH_STRENGTH_THRESHOLD = 0.22f
    private val ISO_YMD_REGEX = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")
    private val UTC_TIME_ZONE: TimeZone = TimeZone.getTimeZone("UTC")

    fun birthNoonMillis(birthYmd: String?): Long? {
        if (birthYmd.isNullOrBlank()) return null
        val match = ISO_YMD_REGEX.matchEntire(birthYmd.trim()) ?: return null
        val (yStr, mStr, dStr) = match.destructured
        val year = yStr.toIntOrNull() ?: return null
        val month = mStr.toIntOrNull() ?: return null
        val day = dStr.toIntOrNull() ?: return null
        return LunarCalendarMath.birthNoonMillis(year, month, day, UTC_TIME_ZONE)
    }

    fun phaseDeltaDeg(phaseA: Double, phaseB: Double): Double {
        val normA = ((phaseA % 1.0) + 1.0) % 1.0
        val normB = ((phaseB % 1.0) + 1.0) % 1.0
        val raw = abs(normA - normB)
        val circular = min(raw, 1.0 - raw)
        return (circular * 360.0).coerceIn(0.0, 180.0)
    }

    fun alignmentFraction(phaseDeltaDeg: Double): Float =
        (1.0 - phaseDeltaDeg.coerceIn(0.0, 180.0) / 180.0).toFloat().coerceIn(0f, 1f)

    fun alignmentPercent(phaseDeltaDeg: Double): Int =
        (alignmentFraction(phaseDeltaDeg) * 100f).roundToInt().coerceIn(0, 100)

    fun nearestPeakDirection(birthPhase: Double, targetPhase: Double): Int {
        if (phaseDeltaDeg(birthPhase, targetPhase) <= PEAK_WINDOW_DEG) return 0
        val forward = ((birthPhase - targetPhase) % 1.0 + 1.0) % 1.0
        return if (forward <= 0.5) 1 else -1
    }

    fun resonanceStrengthForPhase(birthPhase: Double, targetPhase: Double): Float {
        val deltaDeg = phaseDeltaDeg(birthPhase, targetPhase)
        if (deltaDeg > RESONANCE_CUTOFF_DEG) return 0f
        return (0.5 * (1.0 + cos(PI * deltaDeg / RESONANCE_CUTOFF_DEG)))
            .toFloat()
            .coerceIn(0f, 1f)
    }

    fun rulerDensityAt(birthPhase: Double, dayMillis: Long): Float {
        val dayPhase = MoonCalculator.info(dayMillis).phase
        val deltaDeg = phaseDeltaDeg(birthPhase, dayPhase)
        val linear = alignmentFraction(deltaDeg)
        val peakCore = resonanceStrengthForPhase(birthPhase, dayPhase)
        return (0.24f + linear * 0.48f + peakCore * 0.28f).coerceIn(0.24f, 1f)
    }

    fun computeSnapshot(birthYmd: String?, shownMillis: Long): PersonalResonanceSnapshot? {
        val birthNoon = birthNoonMillis(birthYmd) ?: return null
        val birthPhase = MoonCalculator.info(birthNoon).phase
        val shownPhase = MoonCalculator.info(shownMillis).phase
        val deltaDeg = phaseDeltaDeg(birthPhase, shownPhase)
        val strength = resonanceStrengthForPhase(birthPhase, shownPhase)
        val isPeak = deltaDeg <= PEAK_WINDOW_DEG

        val nextMatchMillis = MyMoonInsightsMath.findNextPhaseMatchMillis(birthPhase, shownMillis)
        val nextOffsetDays = ((nextMatchMillis - shownMillis).toDouble() / MS_PER_DAY).coerceAtLeast(0.0)
        val daysUntilNext = if (isPeak) {
            0
        } else {
            ceil(nextOffsetDays).toInt().coerceAtLeast(1)
        }

        return PersonalResonanceSnapshot(
            birthPhase = birthPhase,
            birthNoonMillis = birthNoon,
            phaseDeltaDeg = deltaDeg,
            resonanceStrength = strength,
            isPeakWindow = isPeak,
            daysUntilNextReturn = daysUntilNext,
            nextReturnOffsetDays = nextOffsetDays,
            alignmentFraction = alignmentFraction(deltaDeg),
            alignmentPercent = alignmentPercent(deltaDeg),
            nearestPeakDirection = nearestPeakDirection(birthPhase, shownPhase),
        )
    }

    fun findPeakOffsetsInRange(
        birthPhase: Double,
        anchorMillis: Long,
        minDays: Double,
        maxDays: Double,
    ): List<Double> {
        if (!minDays.isFinite() || !maxDays.isFinite() || minDays > maxDays) return emptyList()
        var cursor = anchorMillis + ((minDays - 32.0) * MS_PER_DAY).toLong()
        val offsets = mutableListOf<Double>()

        while (true) {
            val matchMillis = MyMoonInsightsMath.findNextPhaseMatchMillis(birthPhase, cursor)
            if (matchMillis <= cursor) break
            val offsetDays = (matchMillis - anchorMillis).toDouble() / MS_PER_DAY
            if (offsetDays > maxDays) break
            if (offsetDays >= minDays) {
                offsets.add(offsetDays)
            }
            cursor = matchMillis + 1L
        }
        return offsets
    }

    fun monthResonanceStrengths(birthYmd: String?, year: Int, month: Int): Map<Int, Float> {
        val result = LinkedHashMap<Int, Float>()
        forEachMonthDayPhase(birthYmd, year, month) { day, birthPhase, dayPhase ->
            val strength = resonanceStrengthForPhase(birthPhase, dayPhase)
            if (strength >= MONTH_STRENGTH_THRESHOLD) {
                result[day] = strength
            }
        }
        return result
    }

    fun calendarWaveStrengths(birthYmd: String?, year: Int, month: Int): Map<Int, Float> {
        val result = LinkedHashMap<Int, Float>()
        forEachMonthDayPhase(birthYmd, year, month) { day, birthPhase, dayPhase ->
            val deltaDeg = phaseDeltaDeg(birthPhase, dayPhase)
            val approach = if (deltaDeg >= CALENDAR_WAVE_CUTOFF_DEG) {
                0f
            } else {
                (0.5 * (1.0 + cos(PI * deltaDeg / CALENDAR_WAVE_CUTOFF_DEG))).toFloat()
            }
            val core = resonanceStrengthForPhase(birthPhase, dayPhase)
            result[day] = (approach * 0.52f + core * 0.48f).coerceIn(0f, 1f)
        }
        return result
    }

    private inline fun forEachMonthDayPhase(
        birthYmd: String?,
        year: Int,
        month: Int,
        block: (day: Int, birthPhase: Double, dayPhase: Double) -> Unit,
    ) {
        if (month !in 1..12) return
        val birthNoon = birthNoonMillis(birthYmd) ?: return
        val birthPhase = MoonCalculator.info(birthNoon).phase
        val cal = GregorianCalendar(UTC_TIME_ZONE).apply {
            clear()
            gregorianChange = Date(Long.MIN_VALUE)
            set(year, month - 1, 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        for (day in 1..daysInMonth) {
            cal.set(year, month - 1, day, 12, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            block(day, birthPhase, MoonCalculator.info(cal.timeInMillis).phase)
        }
    }
}
