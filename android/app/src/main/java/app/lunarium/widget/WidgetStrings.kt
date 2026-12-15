package app.lunarium.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.unit.ColorProvider
import app.lunarium.MainActivity
import app.lunarium.domain.astronomy.MoonQuarter
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.formatAgeDays
import app.lunarium.ui.i18n.formatDateTime
import app.lunarium.ui.i18n.formatShortDate
import app.lunarium.ui.i18n.stringsFor

internal object WidgetTheme {
    val Gold = ColorProvider(Color(0xFFF4E7C5))
    val PrimaryText = ColorProvider(Color(0xFFE8ECF4))
    val SecondaryText = ColorProvider(Color(0xFF9AA6BF))
    val TodayHighlight = ColorProvider(Color(0x28F4E7C5))
    val DividerTint = ColorProvider(Color(0x3396AADC))
}

internal data class WidgetCopy(
    val lang: AppLanguage,
    val appStrings: LunariumStrings,
    val todayHeader: String,
    val weekHeader: String,
    val countdownHeader: String,
    val illumShort: String,
    val ageShort: String,
    val nextQuarterLabel: String,
    val fullPeakHeadline: String,
    val fullPeakSub: String,
    val peakDateLabel: String,
    val nextFullLabel: String,
    val dayUnit: String,
    val hourUnit: String,
    val minUnit: String,
) {
    fun phaseName(nameIndex: Int): String =
        appStrings.phases.getOrElse(nameIndex) { appStrings.phases.first() }

    fun quarterName(quarter: MoonQuarter): String =
        appStrings.quarters.getOrElse(quarter.index) { appStrings.quarters.first() }

    fun weekdayShort(weekdayIndex1Based: Int): String =
        appStrings.weekdays.getOrElse(weekdayIndex1Based - 1) { "" }

    fun quarterSymbol(quarter: MoonQuarter): String = when (quarter) {
        MoonQuarter.NEW -> "●"
        MoonQuarter.FIRST_QUARTER -> "◐"
        MoonQuarter.FULL -> "○"
        MoonQuarter.LAST_QUARTER -> "◑"
    }

    fun formatAge(ageDays: Double): String = formatAgeDays(ageDays, appStrings)

    fun formatPeakDateTime(epochMillis: Long): String = formatDateTime(epochMillis, lang)

    fun formatShort(epochMillis: Long): String = formatShortDate(epochMillis, lang)

    fun formatCountdownCompact(days: Long, hours: Long, minutes: Long): String = when {
        days > 0L -> "$days$dayUnit $hours$hourUnit"
        hours > 0L -> "$hours$hourUnit $minutes$minUnit"
        else -> "$minutes$minUnit"
    }
}

internal object WidgetStrings {
    private const val PREFS_NAME = "lunarium_prefs"
    private const val KEY_LANG = "lang"
    private val OPEN_TAB_KEY = ActionParameters.Key<String>(MainActivity.EXTRA_OPEN_TAB)

    fun load(context: Context): WidgetCopy {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lang = AppLanguage.fromCode(prefs.getString(KEY_LANG, "ru"))
        val appStrings = stringsFor(lang)
        return if (lang == AppLanguage.RU) {
            WidgetCopy(
                lang = lang,
                appStrings = appStrings,
                todayHeader = "ЛУНА СЕГОДНЯ",
                weekHeader = "НЕДЕЛЯ ЛУНЫ",
                countdownHeader = "ДО ПОЛНОЛУНИЯ",
                illumShort = "Свет",
                ageShort = "Возраст",
                nextQuarterLabel = "Далее:",
                fullPeakHeadline = "Полнолуние сейчас!",
                fullPeakSub = "Пик полной фазы",
                peakDateLabel = "Пик:",
                nextFullLabel = "Следующее:",
                dayUnit = "д",
                hourUnit = "ч",
                minUnit = "м",
            )
        } else {
            WidgetCopy(
                lang = lang,
                appStrings = appStrings,
                todayHeader = "TODAY'S MOON",
                weekHeader = "WEEK AHEAD",
                countdownHeader = "FULL MOON",
                illumShort = "Illum.",
                ageShort = "Age",
                nextQuarterLabel = "Next:",
                fullPeakHeadline = "Full Moon peak!",
                fullPeakSub = "Peak illumination",
                peakDateLabel = "Peak:",
                nextFullLabel = "Next:",
                dayUnit = "d",
                hourUnit = "h",
                minUnit = "m",
            )
        }
    }

    fun openTabAction(tabName: String): Action =
        actionStartActivity<MainActivity>(
            parameters = actionParametersOf(OPEN_TAB_KEY to tabName),
        )
}
