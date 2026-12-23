package app.lunarium.domain.astronomy

import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone

data class CalendarDayCell(
    val dayOfMonth: Int,
    val noonMillis: Long,
    val moonInfo: MoonInfo,
    val quarter: MoonQuarter?,
    val isToday: Boolean,
    val quarterEpochMillis: Long? = null,
)

data class MonthGridData(
    val year: Int,
    val month1Based: Int,
    val leadingEmptyCount: Int,
    val days: List<CalendarDayCell>,
)

data class BirthDateEvaluation(
    val year: Int,
    val month1Based: Int,
    val day: Int,
    val noonMillis: Long,
    val ymdStorage: String,
    val moonInfo: MoonInfo,
    val offsetDaysFromToday: Double,
)

/**
 * Pure-JVM monthly calendar grid and strict birthdate evaluation (API 24+ compatible).
 */
object LunarCalendarMath {
    private val ISO_REGEX = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")
    private val DMY_REGEX = Regex("""^(\d{1,2})[-./](\d{1,2})[-./](\d{4})$""")

    fun buildMonthGrid(
        year: Int,
        month1Based: Int,
        todayMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): MonthGridData {
        require(month1Based in 1..12) { "month1Based must be 1..12, got $month1Based" }
        val cal = newGregorianCalendar(timeZone)
        cal.set(year, month1Based - 1, 1, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val leadingEmptyCount = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val todayCal = newGregorianCalendar(timeZone).apply { timeInMillis = todayMillis }
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayMonth1 = todayCal.get(Calendar.MONTH) + 1
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

        val quarterByDay = MoonCalculator.quarterMarksForMonth(year, month1Based, timeZone)
            .associateBy { it.day }

        val cells = ArrayList<CalendarDayCell>(daysInMonth)
        for (day in 1..daysInMonth) {
            cal.set(year, month1Based - 1, day, 12, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val noonMillis = cal.timeInMillis
            val quarterMark = quarterByDay[day]
            cells.add(
                CalendarDayCell(
                    dayOfMonth = day,
                    noonMillis = noonMillis,
                    moonInfo = MoonCalculator.info(noonMillis),
                    quarter = quarterMark?.quarter,
                    isToday = (year == todayYear && month1Based == todayMonth1 && day == todayDay),
                    quarterEpochMillis = quarterMark?.epochMillis,
                ),
            )
        }
        return MonthGridData(year, month1Based, leadingEmptyCount, cells)
    }

    fun birthNoonMillis(
        year: Int,
        month1Based: Int,
        day: Int,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long? {
        if (year !in 1900..2100 || month1Based !in 1..12 || day !in 1..31) return null
        val cal = newGregorianCalendar(timeZone)
        cal.isLenient = false
        cal.set(year, month1Based - 1, day, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return try {
            val actualYear = cal.get(Calendar.YEAR)
            val actualMonth = cal.get(Calendar.MONTH) + 1
            val actualDay = cal.get(Calendar.DAY_OF_MONTH)
            if (actualYear == year && actualMonth == month1Based && actualDay == day) {
                cal.timeInMillis
            } else null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun parseAndValidateBirthDate(
        input: String,
        isRussianFormat: Boolean,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val iso = ISO_REGEX.matchEntire(trimmed)
        if (iso != null) {
            val (y, m, d) = iso.destructured
            return birthNoonMillis(y.toInt(), m.toInt(), d.toInt(), timeZone)
        }
        val dmy = DMY_REGEX.matchEntire(trimmed)
        if (dmy != null) {
            val (a, b, y) = dmy.destructured
            val first = a.toInt()
            val second = b.toInt()
            val year = y.toInt()
            // Match app.js: dd-MM-yyyy for RU and DMY inputs; fallback MM-dd-yyyy only if EN & day > 12 invalidates DMY
            val asDmy = birthNoonMillis(year, second, first, timeZone)
            if (asDmy != null || isRussianFormat) return asDmy
        }
        return null
    }

    fun evaluateBirthDate(
        noonMillis: Long,
        todayMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): BirthDateEvaluation {
        val cal = newGregorianCalendar(timeZone).apply { timeInMillis = noonMillis }
        val year = cal.get(Calendar.YEAR)
        val month1Based = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val ymd = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month1Based, day)
        return BirthDateEvaluation(
            year = year,
            month1Based = month1Based,
            day = day,
            noonMillis = noonMillis,
            ymdStorage = ymd,
            moonInfo = MoonCalculator.info(noonMillis),
            offsetDaysFromToday = (noonMillis - todayMillis).toDouble() / MoonEphemerisTables.MS_PER_DAY,
        )
    }

    fun formatAutoHyphenRuInput(raw: String, previousRaw: String): String {
        if (raw.contains('.') || raw.contains('/')) return raw.take(10)
        if (raw.length < previousRaw.length) return raw.take(10)
        val digits = raw.filter { it.isDigit() }.take(8)
        return when {
            digits.length > 4 -> "${digits.substring(0, 2)}-${digits.substring(2, 4)}-${digits.substring(4)}"
            digits.length > 2 -> "${digits.substring(0, 2)}-${digits.substring(2)}"
            digits.length == 2 && raw == digits -> "$digits-"
            else -> digits
        }
    }

    fun mapFormattedCursor(rawText: String, rawCursor: Int, formattedText: String): Int {
        val clamped = rawCursor.coerceIn(0, rawText.length)
        if (clamped == rawText.length) return formattedText.length
        var digitsBefore = 0
        for (i in 0 until clamped) {
            if (rawText[i].isDigit()) digitsBefore++
        }
        if (digitsBefore == 0) return 0
        var seen = 0
        for (i in formattedText.indices) {
            if (formattedText[i].isDigit()) {
                seen++
                if (seen == digitsBefore) return i + 1
            }
        }
        return formattedText.length
    }

    private fun newGregorianCalendar(timeZone: TimeZone): GregorianCalendar =
        GregorianCalendar(timeZone).apply {
            clear()
            gregorianChange = Date(Long.MIN_VALUE)
        }
}
