package app.lunarium.domain.astronomy

import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

data class NextQuarterEvent(
    val quarter: MoonQuarter,
    val epochMillis: Long,
)

data class TodayWidgetModel(
    val epochMillis: Long,
    val moonInfo: MoonInfo,
    val illumPercent: Int,
    val ageDays: Double,
    val waxing: Boolean,
    val nextQuarter: NextQuarterEvent,
)

data class WeekAheadDayModel(
    val year: Int,
    val month1Based: Int,
    val dayOfMonth: Int,
    val weekdayIndex1Based: Int,
    val noonMillis: Long,
    val moonInfo: MoonInfo,
    val quarter: MoonQuarter?,
    val isToday: Boolean,
)

data class WeekAheadWidgetModel(
    val days: List<WeekAheadDayModel>,
)

data class FullMoonCountdownModel(
    val nowMillis: Long,
    val isFullWindow: Boolean,
    val targetFullMillis: Long,
    val followingFullMillis: Long,
    val remainingMillis: Long,
    val remainingDays: Long,
    val remainingHours: Long,
    val remainingMinutes: Long,
    val moonInfo: MoonInfo,
    val illumPercent: Int,
)

/**
 * Pure-JVM deterministic forecast models for Lunarium homescreen widgets (API 24+ compatible).
 */
object WidgetForecastMath {
    const val FULL_WINDOW_HALF_MS: Long = 6L * 3_600_000L

    fun nextQuarter(nowMillis: Long, inclusive: Boolean = false): NextQuarterEvent =
        MoonQuarter.entries
            .mapNotNull { quarter ->
                MoonCalculator.nextPhase(nowMillis, quarter, inclusive = inclusive)
                    ?.let { NextQuarterEvent(quarter, it) }
            }
            .minByOrNull { it.epochMillis }
            ?: error("Unable to find next lunar quarter after $nowMillis")

    fun buildTodayModel(nowMillis: Long): TodayWidgetModel {
        val info = MoonCalculator.info(nowMillis)
        return TodayWidgetModel(
            epochMillis = nowMillis,
            moonInfo = info,
            illumPercent = (info.illum * 100.0).roundToInt().coerceIn(0, 100),
            ageDays = info.age,
            waxing = info.waxing,
            nextQuarter = nextQuarter(nowMillis, inclusive = false),
        )
    }

    fun buildWeekAheadModel(
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        firstDayOfWeek: Int = Calendar.getInstance(Locale.getDefault()).firstDayOfWeek,
    ): WeekAheadWidgetModel {
        val cal = newGregorianCalendar(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayY = cal.get(Calendar.YEAR)
        val todayM = cal.get(Calendar.MONTH) + 1
        val todayD = cal.get(Calendar.DAY_OF_MONTH)
        val deltaToWeekStart = (cal.get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + 7) % 7
        cal.add(Calendar.DAY_OF_MONTH, -deltaToWeekStart)
        cal.set(Calendar.HOUR_OF_DAY, 12)

        data class DaySlot(
            val year: Int,
            val month1Based: Int,
            val day: Int,
            val weekday1Based: Int,
            val noonMillis: Long,
        )

        val slots = ArrayList<DaySlot>(7)
        val months = LinkedHashSet<Pair<Int, Int>>(2)
        for (offset in 0 until 7) {
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            val w = ((cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7) + 1
            slots.add(DaySlot(y, m, d, w, cal.timeInMillis))
            months.add(y to m)
            cal.add(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, 12)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
        }

        val quarterByYmd = HashMap<String, MoonQuarter>()
        for ((y, m) in months) {
            for (mark in MoonCalculator.quarterMarksForMonth(y, m, timeZone)) {
                quarterByYmd["${mark.year}-${mark.month}-${mark.day}"] = mark.quarter
            }
        }

        val days = slots.map { slot ->
            WeekAheadDayModel(
                year = slot.year,
                month1Based = slot.month1Based,
                dayOfMonth = slot.day,
                weekdayIndex1Based = slot.weekday1Based,
                noonMillis = slot.noonMillis,
                moonInfo = MoonCalculator.info(slot.noonMillis),
                quarter = quarterByYmd["${slot.year}-${slot.month1Based}-${slot.day}"],
                isToday = slot.year == todayY && slot.month1Based == todayM && slot.day == todayD,
            )
        }
        return WeekAheadWidgetModel(days = days)
    }

    fun buildFullMoonCountdownModel(nowMillis: Long): FullMoonCountdownModel {
        val info = MoonCalculator.info(nowMillis)
        val nearestFull = MoonCalculator.phaseNear(nowMillis, MoonQuarter.FULL)
        val inPeakWindow = abs(nowMillis - nearestFull) <= FULL_WINDOW_HALF_MS

        val targetFull = if (inPeakWindow) {
            nearestFull
        } else {
            MoonCalculator.nextPhase(nowMillis, MoonQuarter.FULL, inclusive = true)
                ?: error("Unable to find next full moon for $nowMillis")
        }

        val followingFull = MoonCalculator.nextPhase(
            targetFull + 60_000L,
            MoonQuarter.FULL,
            inclusive = false,
        ) ?: error("Unable to find following full moon after $targetFull")

        val remainingMs = (targetFull - nowMillis).coerceAtLeast(0L)
        val totalMinutes = remainingMs / 60_000L
        val days = totalMinutes / 1440L
        val hours = (totalMinutes % 1440L) / 60L
        val minutes = totalMinutes % 60L

        return FullMoonCountdownModel(
            nowMillis = nowMillis,
            isFullWindow = inPeakWindow,
            targetFullMillis = targetFull,
            followingFullMillis = followingFull,
            remainingMillis = remainingMs,
            remainingDays = days,
            remainingHours = hours,
            remainingMinutes = minutes,
            moonInfo = info,
            illumPercent = (info.illum * 100.0).roundToInt().coerceIn(0, 100),
        )
    }

    private fun newGregorianCalendar(timeZone: TimeZone): GregorianCalendar =
        GregorianCalendar(timeZone).apply {
            clear()
            gregorianChange = Date(Long.MIN_VALUE)
        }
}
