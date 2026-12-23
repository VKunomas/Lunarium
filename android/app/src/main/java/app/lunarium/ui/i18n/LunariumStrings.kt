package app.lunarium.ui.i18n

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

fun stringsFor(lang: AppLanguage): LunariumStrings = when (lang) {
    AppLanguage.RU -> RU_STRINGS
    AppLanguage.EN -> EN_STRINGS
}

fun localeFor(lang: AppLanguage): Locale =
    if (lang == AppLanguage.RU) Locale.forLanguageTag("ru-RU") else Locale.forLanguageTag("en-GB")

fun formatEyebrowDate(epochMillis: Long, lang: AppLanguage): String {
    val pattern = if (lang == AppLanguage.RU) "EEEE, dd-MM-yyyy" else "EEEE, d MMMM yyyy"
    return SimpleDateFormat(pattern, localeFor(lang)).format(Date(epochMillis))
}

fun formatShortDate(epochMillis: Long, lang: AppLanguage): String {
    val pattern = if (lang == AppLanguage.RU) "dd-MM-yyyy" else "d MMMM yyyy"
    return SimpleDateFormat(pattern, localeFor(lang)).format(Date(epochMillis))
}

fun formatBirthInputDate(year: Int, month1Based: Int, day: Int, lang: AppLanguage): String =
    if (lang == AppLanguage.RU) {
        String.format(Locale.US, "%02d-%02d-%04d", day, month1Based, year)
    } else {
        String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, day)
    }

fun formatDateTime(
    epochMillis: Long,
    lang: AppLanguage,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val pattern = if (lang == AppLanguage.RU) "dd.MM.yyyy, HH:mm" else "d MMM, HH:mm"
    return SimpleDateFormat(pattern, localeFor(lang)).apply { this.timeZone = timeZone }.format(Date(epochMillis))
}

fun formatTimeOnly(
    epochMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
    return String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
}

fun formatNaturalDay(epochMillis: Long, lang: AppLanguage): String =
    formatNaturalDayMonth(epochMillis, lang)

private val RU_MONTHS_SHORT = arrayOf(
    "янв", "фев", "мар", "апр", "май", "июн",
    "июл", "авг", "сен", "окт", "ноя", "дек",
)
private val EN_MONTHS_SHORT = arrayOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

fun formatCompactDateTime(
    epochMillis: Long,
    lang: AppLanguage,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val month = cal.get(Calendar.MONTH).coerceIn(0, 11)
    val time = formatTimeOnly(epochMillis, timeZone)
    return if (lang == AppLanguage.RU) "$day ${RU_MONTHS_SHORT[month]} · $time" else "${EN_MONTHS_SHORT[month]} $day · $time"
}

fun formatNaturalDateTime(epochMillis: Long, lang: AppLanguage): String {
    val tz = TimeZone.getDefault()
    return "${formatNaturalDayMonth(epochMillis, lang, tz)} · ${formatLocalTime(epochMillis, tz)}"
}

fun formatNaturalEyebrowDate(epochMillis: Long, lang: AppLanguage): String {
    val loc = localeFor(lang)
    val weekday = SimpleDateFormat("EEEE", loc).format(Date(epochMillis))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(loc) else it.toString() }
    return "$weekday, ${formatNaturalDayMonth(epochMillis, lang)}"
}

fun formatMonthYear(year: Int, month1Based: Int, lang: AppLanguage): String {
    val cal = Calendar.getInstance().apply {
        clear()
        set(year, month1Based - 1, 1)
    }
    val pattern = if (lang == AppLanguage.RU) "LLLL yyyy" else "MMMM yyyy"
    val loc = localeFor(lang)
    val raw = SimpleDateFormat(pattern, loc).format(cal.time)
    return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(loc) else it.toString() }
}

fun formatPercent(illum: Double): String = "${(illum * 100.0).roundToInt()}%"

fun formatAgeDays(ageDays: Double, strings: LunariumStrings): String =
    String.format(localeFor(strings.lang), "%.1f %s", ageDays, strings.daysUnit)

fun formatCountdown(nowMillis: Long, fullMillis: Long, strings: LunariumStrings): String {
    val diff = fullMillis - nowMillis
    if (diff in 0L until 3_600_000L) return strings.countdownToday
    val sign = if (diff < 0L) "−" else ""
    val mins = abs(diff) / 60_000L
    val dd = mins / 1440L
    val hh = (mins % 1440L) / 60L
    val mm = mins % 60L
    return "${strings.countdownPrefix} $sign$dd ${strings.cdDay} $hh ${strings.cdHour} $mm ${strings.cdMin}"
}
