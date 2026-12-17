package app.lunarium.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.unit.ColorProvider
import app.lunarium.MainActivity
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.i18n.*
import java.util.Locale
import java.util.TimeZone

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
    val astroCopy: LunariumAstroCopy,
    val todayHeader: String,
    val weekHeader: String,
    val skyRadarHeader: String,
    val illumShort: String,
    val ageShort: String,
    val nextQuarterLabel: String,
    val todayLabel: String,
    val dayUnit: String,
    val hourUnit: String,
    val minUnit: String,
    private val compactPhases: List<String>,
) {
    fun phaseName(nameIndex: Int): String =
        appStrings.phases.getOrElse(nameIndex) { appStrings.phases.first() }

    fun compactPhaseName(nameIndex: Int): String =
        compactPhases.getOrElse(nameIndex) { phaseName(nameIndex) }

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

    fun formatShort(epochMillis: Long): String = formatNaturalDayMonth(epochMillis, lang)

    fun formatDaysBadge(days: Long): String = if (days <= 0L) todayLabel else "$days$dayUnit"

    fun diurnalLine(window: IntradayLunarWindow): String = MyMoonK10gCopy.windowWidgetLine(window, lang)

    fun skyEventTitle(ev: SkyEvent): String = when (ev.kind) {
        SkyEventKind.LUNAR_ECLIPSE -> astroCopy.lunarEclipse
        SkyEventKind.SOLAR_ECLIPSE -> astroCopy.solarEclipse
        SkyEventKind.SUPERMOON -> astroCopy.supermoonBadge
        SkyEventKind.MICROMOON -> astroCopy.micromoonBadge
        SkyEventKind.BLUE_MOON -> astroCopy.blueMoonBadge
        SkyEventKind.METEOR_SHOWER -> astroCopy.showerName(ev.detailKey)
        SkyEventKind.PLANET_CONJUNCTION -> {
            val planet = SkyPlanet.entries.firstOrNull { it.name == ev.detailKey } ?: SkyPlanet.JUPITER
            "${astroCopy.planetName(planet)} ${String.format(Locale.US, "%.1f°", ev.valueNumber)}"
        }
        SkyEventKind.FULL_MOON -> appStrings.phases[4]
        SkyEventKind.NEW_MOON -> appStrings.phases[0]
    }

    fun skyEventSub(ev: SkyEvent, city: OfflineCity?, schedule: SunMoonDaySchedule?): String {
        val cityText = if (city != null && schedule != null) {
            val tz = TimeZone.getTimeZone(city.timeZoneId)
            "${city.displayName(lang == AppLanguage.RU)} ↑${formatLocalTime(schedule.moonriseMillis, tz)} ↓${formatLocalTime(schedule.moonsetMillis, tz)}"
        } else null
        return when (ev.kind) {
            SkyEventKind.METEOR_SHOWER -> {
                val mq = MoonlightQuality.entries.firstOrNull { it.name == ev.extraTag }
                val qText = mq?.let { astroCopy.moonlightLabel(it) } ?: ""
                "${astroCopy.zhrPrefix} ${ev.valueNumber.toInt()} · $qText"
            }
            SkyEventKind.PLANET_CONJUNCTION -> {
                val hint = SkyDirectionHint.entries.firstOrNull { it.name == ev.extraTag }
                hint?.let { astroCopy.directionHint(it) } ?: (cityText ?: "")
            }
            SkyEventKind.LUNAR_ECLIPSE, SkyEventKind.SOLAR_ECLIPSE -> {
                val k = EclipseKind.entries.firstOrNull { it.name == ev.detailKey }
                k?.let { astroCopy.eclipseKindLabel(it) } ?: (cityText ?: "")
            }
            SkyEventKind.SUPERMOON, SkyEventKind.MICROMOON, SkyEventKind.BLUE_MOON ->
                cityText ?: formatKm(ev.valueNumber, astroCopy)
            else -> cityText ?: ""
        }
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
        val astroCopy = astroCopyFor(lang)
        return if (lang == AppLanguage.RU) {
            WidgetCopy(
                lang = lang, appStrings = appStrings, astroCopy = astroCopy,
                todayHeader = "ЛУНА СЕГОДНЯ", weekHeader = "НЕДЕЛЯ ЛУНЫ", skyRadarHeader = "НЕБЕСНЫЙ РАДАР",
                illumShort = "Свет", ageShort = "День", nextQuarterLabel = "Далее:", todayLabel = "Сегодня",
                dayUnit = "д", hourUnit = "ч", minUnit = "м",
                compactPhases = listOf("Новолуние", "Раст. серп", "1/4", "Раст. луна", "Полнолуние", "Убыв. луна", "3/4", "Убыв. серп"),
            )
        } else {
            WidgetCopy(
                lang = lang, appStrings = appStrings, astroCopy = astroCopy,
                todayHeader = "TODAY'S MOON", weekHeader = "WEEK AHEAD", skyRadarHeader = "SKY RADAR",
                illumShort = "Illum.", ageShort = "Day", nextQuarterLabel = "Next:", todayLabel = "Today",
                dayUnit = "d", hourUnit = "h", minUnit = "m",
                compactPhases = listOf("New Moon", "Wax. Cresc.", "1/4", "Wax. Gibb.", "Full Moon", "Wan. Gibb.", "3/4", "Wan. Cresc."),
            )
        }
    }

    fun openTabAction(tabName: String): Action =
        actionStartActivity<MainActivity>(parameters = actionParametersOf(OPEN_TAB_KEY to tabName))
}
