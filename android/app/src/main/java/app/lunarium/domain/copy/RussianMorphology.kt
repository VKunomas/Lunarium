package app.lunarium.domain.copy

import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Pure-Kotlin Russian morphology and locale-safe formatting helpers.
 * Ensures proper pluralia tantum endings («3-и лунные сутки»), decimal commas,
 * event vs. UI lead phrasing, and natural genitive dates without `java.time`.
 */
object RussianMorphology {
    private val MONTHS_GENITIVE_RU = arrayOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря",
    )

    /** Ordinal for «сутки» (pluralia tantum): `3-и`, `23-и`, otherwise `1-е`, `2-е`, ..., `30-е`. */
    fun lunarDayOrdinalRu(day: Int): String {
        val absDay = abs(day)
        val mod100 = absDay % 100
        val suffix = if (absDay % 10 == 3 && mod100 != 13) "-и" else "-е"
        return "$day$suffix"
    }

    /** Full lunar day phrase: `"3-и лунные сутки"`, `"23-и лунные сутки"`, `"1-е лунные сутки"`. */
    fun lunarDayLabelRu(day: Int): String = "${lunarDayOrdinalRu(day)} лунные сутки"

    /** Standard Russian 3-form plural selector (`1 день`, `2 дня`, `5 дней`). */
    fun pluralRu(count: Int, one: String, few: String, many: String): String {
        val mod100 = abs(count) % 100
        val mod10 = mod100 % 10
        return when {
            mod100 in 11..19 -> many
            mod10 == 1 -> one
            mod10 in 2..4 -> few
            else -> many
        }
    }

    /** Decimal formatter that always uses a Russian comma `,` (never `.`). */
    fun formatDecimalRu(value: Double, decimals: Int = 1): String {
        val places = decimals.coerceIn(0, 6)
        if (!value.isFinite()) return "0"
        val scale = 10.0.pow(places)
        val scaled = (value * scale).roundToLong()
        val normalized = if (scaled == 0L) 0.0 else scaled / scale
        return String.format(Locale.ROOT, "%.${places}f", normalized).replace('.', ',')
    }

    /** Signed decimal formatter with Russian comma `,`: `"+1,5"`, `"-0,8"`, `"0,0"`. */
    fun formatSignedDecimalRu(value: Double, decimals: Int = 1): String {
        val places = decimals.coerceIn(0, 6)
        if (!value.isFinite()) return formatDecimalRu(0.0, places)
        val scale = 10.0.pow(places)
        val scaled = (value * scale).roundToLong()
        if (scaled == 0L) return formatDecimalRu(0.0, places)
        val body = formatDecimalRu(abs(value), places)
        return if (scaled > 0L) "+$body" else "-$body"
    }

    /** Reminder lead label for settings UI: `за 12 ч` / `за сутки` / `за 2 дн.` / `в момент события`. */
    fun formatLeadUiRu(hours: Int): String = when {
        hours <= 0 -> "в момент события"
        hours == 24 -> "за сутки"
        hours < 24 -> "за $hours ч"
        hours % 24 == 0 -> "за ${hours / 24} дн."
        else -> "за $hours ч"
    }

    /** Event countdown for notification body: `через 12 ч` / `через сутки` / `через 2 дн.` / `уже сейчас`. */
    fun formatEventCountdownRu(hours: Int): String = when {
        hours <= 0 -> "уже сейчас"
        hours == 24 -> "через сутки"
        hours < 24 -> "через $hours ч"
        hours % 24 == 0 -> "через ${hours / 24} дн."
        else -> "через $hours ч"
    }

    /** Natural Russian date-time without numeric hyphens: `"24 декабря, 18:30"`. */
    fun formatEventDateRu(day: Int, month1Based: Int, hour: Int, minute: Int): String {
        val monthName = MONTHS_GENITIVE_RU[(month1Based - 1).coerceIn(0, 11)]
        val hh = hour.coerceIn(0, 23).toString().padStart(2, '0')
        val mm = minute.coerceIn(0, 59).toString().padStart(2, '0')
        return "$day $monthName, $hh:$mm"
    }
}
