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
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.LensManifest
import app.lunarium.domain.copy.RussianMorphology
import app.lunarium.domain.copy.WavePoolKind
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
            val sep = if (lang == AppLanguage.RU) "${RussianMorphology.formatDecimalRu(ev.valueNumber, 1)}°" else String.format(Locale.US, "%.1f°", ev.valueNumber)
            "${astroCopy.planetName(planet)} $sep"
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
                todayHeader = "ЛУНА СЕГОДНЯ", weekHeader = "ЛУННАЯ НЕДЕЛЯ", skyRadarHeader = "СОБЫТИЯ НА НЕБЕ",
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
        val useMystic = LensManifest.forMode(if (isMystic) PerceptionMode.MYSTIC else PerceptionMode.RHYTHM).wavePool == WavePoolKind.MYSTIC
        val table = when (lang) {
            AppLanguage.RU -> when {
                useMystic && isPeak -> RU_MYSTIC_PEAK
                useMystic -> RU_MYSTIC
                isPeak -> RU_RHYTHM_PEAK
                else -> RU_RHYTHM
            }
            AppLanguage.EN -> when {
                useMystic && isPeak -> EN_MYSTIC_PEAK
                useMystic -> EN_MYSTIC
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
        CopyDay.localEpochDay(nowMillis, timeZone).toLong()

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

    // Zero Arcana words (no сила, мир, луна, солнце, звезда, суд) in Rhythm tables.
    private val RU_RHYTHM = listOf(
        "Тихое начало. Поберегите силы",
        "Время первых шагов без лишней спешки",
        "Хороший день укрепить начатое дело",
        "Силы прибывают, мысли ложатся ясно",
        "Ясный день. Сохраняйте ровный шаг",
        "Время делиться опытом и завершать дела",
        "Отпустите лишнее, оставьте только суть",
        "Тихая передышка перед новым кругом",
    )
    private val RU_RHYTHM_PEAK = listOf(
        "Родная фаза: время тихого обновления",
        "Личный ритм совпадает с ростом фазы",
        "Своя фаза: ясный выбор и спокойный шаг",
        "Высокая волна: бодрость без спешки",
        "Личный пик ясности и собранности",
        "Ритм в ладу — легко делиться теплом",
        "Своя фаза: легко отсечь второстепенное",
        "Тихая заводь: время глубокого отдыха",
    )
    private val RU_MYSTIC = listOf(
        "Тёмное небо — время тихих замыслов",
        "Тонкий серп бережно ведёт к новому",
        "Свет и тень в равновесии — час выбора",
        "Растущий свет тихо высвечивает суть",
        "Полный свет проявляет то, что зрело",
        "Свет смягчается, унося лишнее прочь",
        "Пора расплести старые нити и выдохнуть",
        "Тихий ход неба зовёт к покою",
    )
    private val RU_MYSTIC_PEAK = listOf(
        "Родная фаза: круг тихо обновляется",
        "Созвучие неба: пора чистых замыслов",
        "Созвучный час: внутренний голос чист",
        "Высокий прилив: небо созвучно вам",
        "Личный зенит: ясность и тихий ритм",
        "Тихий дар дня: глубина без усилий",
        "Мягкий порог: старое уходит спокойно",
        "Завершение круга в глубокой тишине",
    )
    // Consistent US English; zero Arcana titles in Rhythm tables.
    private val EN_RHYTHM = listOf(
        "Quiet reset. Save energy for key work",
        "Room for first steps without rushing",
        "Good moment to steady your course",
        "Momentum builds — keep one clear aim",
        "Clarity peaks. Keep your pace measured",
        "Time to share results and close loops",
        "Release extra noise, keep what matters",
        "Gentle slowing down before a new cycle",
    )
    private val EN_RHYTHM_PEAK = listOf(
        "Cycle return: quiet personal renewal",
        "Personal rhythm aligns with growth",
        "Phase window: clear choice, calm step",
        "Rhythm peaks: steady momentum holds",
        "Personal peak of clarity and poise",
        "Rhythm flows — smooth follow-through",
        "Phase window: easy to clear clutter",
        "Quiet return: time for deep recovery",
    )
    private val EN_MYSTIC = listOf(
        "Dark sky holds quiet intention",
        "A slender crescent wakes new currents",
        "Light and shade balance cleanly",
        "The tide deepens, revealing your path",
        "Full glow brings hidden truths near",
        "Softening light carries excess away",
        "Unweave old threads and let them drift",
        "Quiet night draws focus back to calm",
    )
    private val EN_MYSTIC_PEAK = listOf(
        "Your return: stillness hums with signs",
        "Your spark: the rising arc answers you",
        "Resonance point: intuition rings clear",
        "Rising tide: quiet night answers back",
        "Personal zenith: radiant intuition",
        "Quiet gift: depth opens without effort",
        "Threshold hour: old forms fade cleanly",
        "Quiet return in soft, centered calm",
    )
}
