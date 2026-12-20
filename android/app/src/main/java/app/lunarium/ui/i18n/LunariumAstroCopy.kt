package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.EclipseBody
import app.lunarium.domain.astronomy.EclipseKind
import app.lunarium.domain.astronomy.MoonDistanceClass
import app.lunarium.domain.astronomy.MoonlightQuality
import app.lunarium.domain.astronomy.SkyDirectionHint
import app.lunarium.domain.astronomy.SkyPlanet
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class LunariumAstroCopy(
    val profileSectionTitle: String,
    val profilePrivacyNote: String,
    val nameLabel: String,
    val namePlaceholder: String,
    val birthDateLabel: String,
    val notSetLabel: String,
    val notSetMasculineLabel: String,
    val setBirthDateLabel: String,
    val incompleteProfileHint: String,
    val missingNameCue: String,
    val missingBirthDateCue: String,
    val missingCityCue: String,
    val missingGenderCue: String,
    val profileProgressSummaryTemplate: String,
    val cityLabel: String,
    val pickCityLabel: String,
    val changeCityLabel: String,
    val clearLabel: String,
    val cityPickerTitle: String,
    val citySearchHint: String,
    val cityNoMatches: String,
    val skyEventsTitle: String,
    val skyEventsButton: String,
    val distanceLabel: String,
    val kmUnit: String,
    val arcminUnit: String,
    val supermoonBadge: String,
    val micromoonBadge: String,
    val blueMoonBadge: String,
    val sunMoonSection: String,
    val sunriseLabel: String,
    val sunsetLabel: String,
    val moonriseLabel: String,
    val moonsetLabel: String,
    val goldenHourLabel: String,
    val blueHourLabel: String,
    val morningShort: String,
    val eveningShort: String,
    val pickCityForTimes: String,
    val eclipsesSection: String,
    val lunarEclipse: String,
    val solarEclipse: String,
    val showersSection: String,
    val conjunctionsSection: String,
    val supermoonsSection: String,
    val noneInWindow: String,
    val zhrPrefix: String,
    val closeLabel: String,
    val personalForPrefix: String,
    val skyCompassLabel: String,
    val skyConstellationsLabel: String,
    private val eclipseKinds: Map<EclipseKind, String>,
    private val showerNames: Map<String, String>,
    private val moonlightLabels: Map<MoonlightQuality, String>,
    private val planetNames: Map<SkyPlanet, String>,
    private val directionHints: Map<SkyDirectionHint, String>,
) {
    fun eclipseKindLabel(kind: EclipseKind): String = eclipseKinds[kind] ?: kind.name
    fun showerName(id: String): String = showerNames[id] ?: id
    fun moonlightLabel(q: MoonlightQuality): String = moonlightLabels[q] ?: q.name
    fun planetName(p: SkyPlanet): String = planetNames[p] ?: p.name
    fun directionHint(h: SkyDirectionHint): String = directionHints[h] ?: h.name
    fun distanceClassBadge(cls: MoonDistanceClass): String? = when (cls) {
        MoonDistanceClass.SUPERMOON -> supermoonBadge
        MoonDistanceClass.MICROMOON -> micromoonBadge
        MoonDistanceClass.NORMAL -> null
    }
    fun eclipseTitle(body: EclipseBody, kind: EclipseKind): String {
        val b = if (body == EclipseBody.LUNAR) lunarEclipse else solarEclipse
        return "$b (${eclipseKindLabel(kind)})"
    }
}

private val RU_ASTRO_COPY = LunariumAstroCopy(
    profileSectionTitle = "ПЕРСОНАЛЬНАЯ ИНФОРМАЦИЯ",
    profilePrivacyNote = "Хранится только на устройстве",
    nameLabel = "Имя",
    namePlaceholder = "Ваше имя",
    birthDateLabel = "Дата рождения",
    notSetLabel = "Не указана",
    notSetMasculineLabel = "Не указан",
    setBirthDateLabel = "Указать",
    incompleteProfileHint = "Заполните имя, дату, город и пол — подсказки станут точнее для вас.",
    missingNameCue = "Добавьте имя для личных подсказок",
    missingBirthDateCue = "Укажите дату рождения",
    missingCityCue = "Укажите город для точного неба",
    missingGenderCue = "Укажите пол для точного обращения",
    profileProgressSummaryTemplate = "Заполнено %d из 4 · для точных подсказок",
    cityLabel = "Город",
    pickCityLabel = "Выбрать город",
    changeCityLabel = "Сменить",
    clearLabel = "Сбросить",
    cityPickerTitle = "Выбор города",
    citySearchHint = "Поиск города (RU / EN)…",
    cityNoMatches = "Ничего не найдено",
    skyEventsTitle = "Небо и события",
    skyEventsButton = "Небо и события",
    distanceLabel = "До Луны",
    kmUnit = "км",
    arcminUnit = "′",
    supermoonBadge = "Суперлуние",
    micromoonBadge = "Микролуние",
    blueMoonBadge = "Голубая Луна",
    sunMoonSection = "ВОСХОД, ЗАХОД И СВЕТ",
    sunriseLabel = "Восход Солнца",
    sunsetLabel = "Заход Солнца",
    moonriseLabel = "Восход Луны",
    moonsetLabel = "Заход Луны",
    goldenHourLabel = "Золотой час",
    blueHourLabel = "Синий час",
    morningShort = "утром",
    eveningShort = "вечером",
    pickCityForTimes = "Выберите город для расчёта восходов и сумерек",
    eclipsesSection = "БЛИЖАЙШИЕ ЗАТМЕНИЯ",
    lunarEclipse = "Лунное затмение",
    solarEclipse = "Солнечное затмение",
    showersSection = "МЕТЕОРНЫЕ ПОТОКИ",
    conjunctionsSection = "СБЛИЖЕНИЯ С ПЛАНЕТАМИ",
    supermoonsSection = "СУПЕРЛУНИЯ И ГОЛУБАЯ ЛУНА",
    noneInWindow = "Нет в ближайшем периоде",
    zhrPrefix = "ZHR",
    closeLabel = "Закрыть",
    personalForPrefix = "Для вас,",
    skyCompassLabel = "Компас",
    skyConstellationsLabel = "Созвездия",
    eclipseKinds = mapOf(
        EclipseKind.TOTAL to "полное",
        EclipseKind.PARTIAL to "частное",
        EclipseKind.PENUMBRAL to "полутеневое",
        EclipseKind.ANNULAR to "кольцеобразное",
        EclipseKind.HYBRID to "гибридное",
    ),
    showerNames = mapOf(
        "quadrantids" to "Квадрантиды",
        "lyrids" to "Лириды",
        "eta_aquariids" to "Эта-Аквариды",
        "delta_aquariids" to "Дельта-Аквариды",
        "perseids" to "Персеиды",
        "orionids" to "Ориониды",
        "leonids" to "Леониды",
        "geminids" to "Геминиды",
        "ursids" to "Урсиды",
    ),
    moonlightLabels = mapOf(
        MoonlightQuality.EXCELLENT to "тёмное небо",
        MoonlightQuality.GOOD to "хорошие условия",
        MoonlightQuality.FAIR to "лунная засветка",
        MoonlightQuality.POOR to "яркая Луна",
    ),
    planetNames = mapOf(
        SkyPlanet.MERCURY to "Меркурий",
        SkyPlanet.VENUS to "Венера",
        SkyPlanet.MARS to "Марс",
        SkyPlanet.JUPITER to "Юпитер",
        SkyPlanet.SATURN to "Сатурн",
    ),
    directionHints = mapOf(
        SkyDirectionHint.EVENING_WEST to "вечером на западе",
        SkyDirectionHint.NIGHT_HIGH to "высоко ночью",
        SkyDirectionHint.PREDAWN_EAST to "перед рассветом на востоке",
        SkyDirectionHint.NEAR_SUN_HARD to "близко к Солнцу",
    ),
)

private val EN_ASTRO_COPY = LunariumAstroCopy(
    profileSectionTitle = "PERSONAL INFO",
    profilePrivacyNote = "Stored only on your device",
    nameLabel = "Name",
    namePlaceholder = "Your name",
    birthDateLabel = "Birth date",
    notSetLabel = "Not set",
    notSetMasculineLabel = "Not set",
    setBirthDateLabel = "Set",
    incompleteProfileHint = "Add your name, birth date, city, and gender for personal cues.",
    missingNameCue = "Add your name for personal cues",
    missingBirthDateCue = "Add your birth date",
    missingCityCue = "Add your city for your sky",
    missingGenderCue = "Add your gender for tailored phrasing",
    profileProgressSummaryTemplate = "%d of 4 filled · for deeper cues",
    cityLabel = "City",
    pickCityLabel = "Pick city",
    changeCityLabel = "Change",
    clearLabel = "Clear",
    cityPickerTitle = "Pick City",
    citySearchHint = "Search city (EN / RU)…",
    cityNoMatches = "No matching cities",
    skyEventsTitle = "Sky Events",
    skyEventsButton = "Sky Events",
    distanceLabel = "Distance",
    kmUnit = "km",
    arcminUnit = "′",
    supermoonBadge = "Supermoon",
    micromoonBadge = "Micromoon",
    blueMoonBadge = "Blue Moon",
    sunMoonSection = "RISE, SET & LIGHT HOURS",
    sunriseLabel = "Sunrise",
    sunsetLabel = "Sunset",
    moonriseLabel = "Moonrise",
    moonsetLabel = "Moonset",
    goldenHourLabel = "Golden hour",
    blueHourLabel = "Blue hour",
    morningShort = "AM",
    eveningShort = "PM",
    pickCityForTimes = "Pick an offline city for rise/set & golden hour",
    eclipsesSection = "UPCOMING ECLIPSES",
    lunarEclipse = "Lunar eclipse",
    solarEclipse = "Solar eclipse",
    showersSection = "METEOR SHOWERS",
    conjunctionsSection = "PLANET CONJUNCTIONS",
    supermoonsSection = "SUPERMOONS & BLUE MOONS",
    noneInWindow = "None in upcoming window",
    zhrPrefix = "ZHR",
    closeLabel = "Close",
    personalForPrefix = "For",
    skyCompassLabel = "Compass",
    skyConstellationsLabel = "Constellations",
    eclipseKinds = mapOf(
        EclipseKind.TOTAL to "total",
        EclipseKind.PARTIAL to "partial",
        EclipseKind.PENUMBRAL to "penumbral",
        EclipseKind.ANNULAR to "annular",
        EclipseKind.HYBRID to "hybrid",
    ),
    showerNames = mapOf(
        "quadrantids" to "Quadrantids",
        "lyrids" to "Lyrids",
        "eta_aquariids" to "Eta Aquariids",
        "delta_aquariids" to "Delta Aquariids",
        "perseids" to "Perseids",
        "orionids" to "Orionids",
        "leonids" to "Leonids",
        "geminids" to "Geminids",
        "ursids" to "Ursids",
    ),
    moonlightLabels = mapOf(
        MoonlightQuality.EXCELLENT to "dark sky",
        MoonlightQuality.GOOD to "good sky",
        MoonlightQuality.FAIR to "some moonlight",
        MoonlightQuality.POOR to "bright Moon",
    ),
    planetNames = mapOf(
        SkyPlanet.MERCURY to "Mercury",
        SkyPlanet.VENUS to "Venus",
        SkyPlanet.MARS to "Mars",
        SkyPlanet.JUPITER to "Jupiter",
        SkyPlanet.SATURN to "Saturn",
    ),
    directionHints = mapOf(
        SkyDirectionHint.EVENING_WEST to "evening west",
        SkyDirectionHint.NIGHT_HIGH to "high at night",
        SkyDirectionHint.PREDAWN_EAST to "pre-dawn east",
        SkyDirectionHint.NEAR_SUN_HARD to "near Sun (hard)",
    ),
)

private val RU_MONTHS_GEN = arrayOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)
private val EN_MONTHS_SHORT = arrayOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

fun astroCopyFor(lang: AppLanguage): LunariumAstroCopy =
    if (lang == AppLanguage.RU) RU_ASTRO_COPY else EN_ASTRO_COPY

fun formatNaturalDayMonth(
    epochMillis: Long,
    lang: AppLanguage,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
    val d = cal.get(Calendar.DAY_OF_MONTH)
    val m = cal.get(Calendar.MONTH).coerceIn(0, 11)
    return if (lang == AppLanguage.RU) "$d ${RU_MONTHS_GEN[m]}" else "${EN_MONTHS_SHORT[m]} $d"
}

fun formatLocalTime(epochMillis: Long?, timeZone: TimeZone): String {
    if (epochMillis == null) return "—"
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
    return String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
}

fun formatKm(distanceKm: Double, copy: LunariumAstroCopy): String {
    val rounded = kotlin.math.round(distanceKm).toLong()
    val s = rounded.toString()
    val grouped = if (s.length > 3) "${s.substring(0, s.length - 3)} ${s.substring(s.length - 3)}" else s
    return "$grouped ${copy.kmUnit}"
}
