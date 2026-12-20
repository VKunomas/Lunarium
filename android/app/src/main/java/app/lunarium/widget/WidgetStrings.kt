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

internal enum class PersonalBioChannel {
    BODY, EMOTION, MIND;
    companion object {
        fun dominantOf(physical: Float, emotional: Float, intellectual: Float): PersonalBioChannel =
            if (physical >= emotional && physical >= intellectual) BODY else if (emotional >= intellectual) EMOTION else MIND
    }
}

internal object WidgetTheme {
    val Gold = ColorProvider(Color(0xFFF4E7C5))
    val PrimaryText = ColorProvider(Color(0xFFE8ECF4))
    val SecondaryText = ColorProvider(Color(0xFF9AA6BF))
    val CompanionText = ColorProvider(Color(0xFFE2E0D8))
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

    fun personalStateLine(phaseIndex: Int, isPeak: Boolean, isMystic: Boolean): String =
        WidgetStrings.personalStateLine(lang, phaseIndex, isPeak, isMystic)

    fun personalHeadline(
        isPeak: Boolean, isRising: Boolean, alignmentPct: Int, channel: PersonalBioChannel,
        birthDateKey: Int, localEpochDay: Long, isMystic: Boolean = false,
        daysToLunarReturn: Int = 14, criticalChannel: PersonalBioChannel? = null, dailyArcana: String? = null,
        birthPhase: Double = 0.0, todayPhase: Double = 0.0, todayPhaseIndex: Int = 0,
        bioPhysical: Float = 0f, bioEmotional: Float = 0f, bioIntellectual: Float = 0f,
    ): String = WidgetStrings.personalHeadline(
        lang, isPeak, isRising, alignmentPct, channel, birthDateKey, localEpochDay,
        isMystic, daysToLunarReturn, criticalChannel, dailyArcana,
        birthPhase, todayPhase, todayPhaseIndex, bioPhysical, bioEmotional, bioIntellectual,
    )

    fun personalCompanionLine(
        isPeak: Boolean, isRising: Boolean, alignmentPct: Int, channel: PersonalBioChannel,
        birthDateKey: Int, localEpochDay: Long, isMystic: Boolean = false,
        daysToLunarReturn: Int = 14, criticalChannel: PersonalBioChannel? = null, dailyArcana: String? = null,
        birthPhase: Double = 0.0, todayPhase: Double = 0.0, todayPhaseIndex: Int = 0,
        bioPhysical: Float = 0f, bioEmotional: Float = 0f, bioIntellectual: Float = 0f,
    ): String = WidgetStrings.personalCompanionLine(
        lang, isPeak, isRising, alignmentPct, channel, birthDateKey, localEpochDay,
        isMystic, daysToLunarReturn, criticalChannel, dailyArcana,
        birthPhase, todayPhase, todayPhaseIndex, bioPhysical, bioEmotional, bioIntellectual,
    )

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

    fun personalStateLine(lang: AppLanguage, phaseIndex: Int, isPeak: Boolean, isMystic: Boolean): String {
        val idx = ((phaseIndex % 8) + 8) % 8
        val table = when (lang) {
            AppLanguage.RU -> when {
                isMystic && isPeak -> RU_MYSTIC_PEAK
                isMystic -> RU_MYSTIC
                isPeak -> RU_RHYTHM_PEAK
                else -> RU_RHYTHM
            }
            AppLanguage.EN -> when {
                isMystic && isPeak -> EN_MYSTIC_PEAK
                isMystic -> EN_MYSTIC
                isPeak -> EN_RHYTHM_PEAK
                else -> EN_RHYTHM
            }
        }
        return table[idx]
    }

    fun birthDateKey(birthYmd: String?): Int {
        val clean = birthYmd?.trim().orEmpty()
        if (clean.isEmpty()) return 0
        var hash = 17L
        for (ch in clean) {
            hash = (hash * 31L + ch.code.toLong()) and 0x7FFFFFFFL
        }
        return hash.toInt()
    }

    fun localEpochDay(nowMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long =
        Math.floorDiv(nowMillis + timeZone.getOffset(nowMillis).toLong(), 86_400_000L)

    fun personalHeadline(
        lang: AppLanguage, isPeak: Boolean, isRising: Boolean, alignmentPct: Int,
        channel: PersonalBioChannel, birthDateKey: Int, localEpochDay: Long, isMystic: Boolean = false,
        daysToLunarReturn: Int = 14, criticalChannel: PersonalBioChannel? = null, dailyArcana: String? = null,
        birthPhase: Double = 0.0, todayPhase: Double = 0.0, todayPhaseIndex: Int = 0,
        bioPhysical: Float = 0f, bioEmotional: Float = 0f, bioIntellectual: Float = 0f,
    ): String = WidgetPersonalCopy.pick(
        lang,
        WidgetPersonalSignal(
            isPeak = isPeak, isRising = isRising, alignmentPct = alignmentPct, channel = channel,
            birthDateKey = birthDateKey, localEpochDay = localEpochDay, isMystic = isMystic,
            daysToLunarReturn = daysToLunarReturn, criticalChannel = criticalChannel, dailyArcana = dailyArcana,
            birthPhase = birthPhase, todayPhase = todayPhase, todayPhaseIndex = todayPhaseIndex,
            bioPhysical = bioPhysical, bioEmotional = bioEmotional, bioIntellectual = bioIntellectual,
        ),
    ).first

    fun personalCompanionLine(
        lang: AppLanguage, isPeak: Boolean, isRising: Boolean, alignmentPct: Int,
        channel: PersonalBioChannel, birthDateKey: Int, localEpochDay: Long, isMystic: Boolean = false,
        daysToLunarReturn: Int = 14, criticalChannel: PersonalBioChannel? = null, dailyArcana: String? = null,
        birthPhase: Double = 0.0, todayPhase: Double = 0.0, todayPhaseIndex: Int = 0,
        bioPhysical: Float = 0f, bioEmotional: Float = 0f, bioIntellectual: Float = 0f,
    ): String = WidgetPersonalCopy.pick(
        lang,
        WidgetPersonalSignal(
            isPeak = isPeak, isRising = isRising, alignmentPct = alignmentPct, channel = channel,
            birthDateKey = birthDateKey, localEpochDay = localEpochDay, isMystic = isMystic,
            daysToLunarReturn = daysToLunarReturn, criticalChannel = criticalChannel, dailyArcana = dailyArcana,
            birthPhase = birthPhase, todayPhase = todayPhase, todayPhaseIndex = todayPhaseIndex,
            bioPhysical = bioPhysical, bioEmotional = bioEmotional, bioIntellectual = bioIntellectual,
        ),
    ).second

    fun openTabAction(tabName: String): Action =
        actionStartActivity<MainActivity>(parameters = actionParametersOf(OPEN_TAB_KEY to tabName))

    private val RU_RHYTHM = listOf(
        "Тихий старт. Берегите силы для главного",
        "Время первых шагов без лишней спешки",
        "Хороший момент закрепить начатый курс",
        "Силы прибывают — ровный фокус на деле",
        "Ясность на пике. Темп лучше держать ровным",
        "Время делиться опытом и завершать дела",
        "Отпустите лишнее, оставьте только суть",
        "Мягкое замедление перед новым циклом",
    )
    private val RU_RHYTHM_PEAK = listOf(
        "Ваш лунный возврат: тихое обновление",
        "Ваш ритм совпадает с ростом фазы",
        "Ваша фаза: ясный выбор и спокойный шаг",
        "Пик вашего ритма: хороший запас сил",
        "Ваш личный пик ясности и собранности",
        "Ваш ритм в гармонии — время мягкой отдачи",
        "Ваша фаза: легко отсечь второстепенное",
        "Ваш личный покой: время глубокого отдыха",
    )
    private val RU_MYSTIC = listOf(
        "Тёмная гладь неба — время тихих замыслов",
        "Тонкий серп задаёт начало новым шагам",
        "Свет и тень в равновесии — время выбора",
        "Луна набирает силу — виднее суть планов",
        "Полный свет проявляет то, что давно зрело",
        "Свет смягчается, унося лишнее в сторону",
        "Пора расплести старые нити и выдохнуть",
        "Тихий ход Луны зовёт к внутренней тишине",
    )
    private val RU_MYSTIC_PEAK = listOf(
        "Лунный возврат: ваша фаза обновляется",
        "Ваш лунный знак: время ясных намерений",
        "Точка вашего отклика: чутьё звучит точно",
        "Ваш лунный прилив: опора на свою фазу",
        "Ваш лунный зенит: ясность и интуиция",
        "Ваш тихий дар: глубина даётся без усилий",
        "Ваш порог: старое уходит спокойно",
        "Ваш лунный возврат в мягкой тишине",
    )
    private val EN_RHYTHM = listOf(
        "Quiet reset. Save energy for what matters",
        "Room for first steps without rushing",
        "Good moment to steady your course",
        "Momentum builds — stay focused on one aim",
        "Clarity peaks. Keep your pace measured",
        "Time to share results and close open loops",
        "Release extra noise, keep what is essential",
        "Gentle slowing down before a new cycle",
    )
    private val EN_RHYTHM_PEAK = listOf(
        "Your lunar return: quiet personal renewal",
        "Your rhythm aligns with growth — begin",
        "Your phase window: clear choice, calm step",
        "Your rhythm peaks: momentum is on your side",
        "Your personal peak of clarity and steadiness",
        "Your rhythm flows — effortless follow-through",
        "Your phase window: easy to clear clutter",
        "Your quiet return: time for deep rest",
    )
    private val EN_MYSTIC = listOf(
        "Dark sky holds quiet seeds of intention",
        "A slender crescent wakes new currents",
        "Light and shadow balance — choose gently",
        "The tide deepens, revealing your path",
        "Full moonlight brings hidden truths near",
        "Softening light carries excess away",
        "Unweave old threads and let them drift",
        "Moonlight whispers you back to stillness",
    )
    private val EN_MYSTIC_PEAK = listOf(
        "Your lunar return: stillness hums with signs",
        "Your natal spark: the rising arc answers you",
        "Your resonance point: intuition rings clear",
        "Your rising tide: the night answers in kind",
        "Your lunar zenith: radiant intuition",
        "Your quiet gift: depth opens without effort",
        "Your threshold: old forms fade cleanly away",
        "Your lunar return in soft, sacred calm",
    )
}
