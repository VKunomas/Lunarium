package app.lunarium.ui.i18n

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class AppLanguage(val code: String) {
    RU("ru"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage = if (code == "en") EN else RU
    }
}

data class LunariumStrings(
    val lang: AppLanguage,
    val brand: String,
    val tabMoon: String,
    val tabCalendar: String,
    val tabMyMoon: String,
    val tabWorld: String,
    val todayPill: String,
    val prevDayCd: String,
    val nextDayCd: String,
    val moonDiskCd: String,
    val swipeIdle: String,
    val swipeDragging: String,
    val swipeReturning: String,
    val illum: String,
    val age: String,
    val nextNew: String,
    val nextFull: String,
    val daysUnit: String,
    val countdownPrefix: String,
    val countdownToday: String,
    val cdDay: String,
    val cdHour: String,
    val cdMin: String,
    val phases: List<String>,
    val quarters: List<String>,
    val settingsTitle: String,
    val langLabel: String,
    val updatesTitle: String,
    val autoUpdate: String,
    val checkNow: String,
    val checking: String,
    val upToDate: String,
    val updateAvailable: String,
    val updateOffline: String,
    val downloadUpdate: String,
    val offlineNote: String,
    val credit: String,
    val close: String,
    val calendarTitle: String,
    val calendarSub: String,
    val calendarEmpty: String,
    val calendarMilestoneNote: String,
    val myMoonTitle: String,
    val myMoonSub: String,
    val myMoonCards: List<Pair<String, String>>,
    val worldTitle: String,
    val worldSub: String,
    val factTitle: String,
    val worldCards: List<Pair<String, String>>,
    val facts: List<String>,
)

fun stringsFor(lang: AppLanguage): LunariumStrings = when (lang) {
    AppLanguage.RU -> RU_STRINGS
    AppLanguage.EN -> EN_STRINGS
}

fun localeFor(lang: AppLanguage): Locale =
    if (lang == AppLanguage.RU) Locale.forLanguageTag("ru-RU") else Locale.forLanguageTag("en-GB")

fun formatEyebrowDate(epochMillis: Long, lang: AppLanguage): String {
    val loc = localeFor(lang)
    val pattern = if (lang == AppLanguage.RU) "EEEE, dd-MM-yyyy" else "EEEE, d MMMM yyyy"
    return SimpleDateFormat(pattern, loc).format(Date(epochMillis))
}

fun formatDateTime(epochMillis: Long, lang: AppLanguage): String {
    val loc = localeFor(lang)
    val pattern = if (lang == AppLanguage.RU) "dd-MM-yyyy, HH:mm" else "d MMM, HH:mm"
    return SimpleDateFormat(pattern, loc).format(Date(epochMillis))
}

fun formatMonthYear(year: Int, month1Based: Int, lang: AppLanguage): String {
    val cal = Calendar.getInstance().apply {
        clear()
        set(year, month1Based - 1, 1)
    }
    val pattern = if (lang == AppLanguage.RU) "LLLL yyyy" else "MMMM yyyy"
    val raw = SimpleDateFormat(pattern, localeFor(lang)).format(cal.time)
    return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(localeFor(lang)) else it.toString() }
}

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

private val RU_STRINGS = LunariumStrings(
    lang = AppLanguage.RU,
    brand = "Лунариум",
    tabMoon = "Луна",
    tabCalendar = "Календарь",
    tabMyMoon = "Моя Луна",
    tabWorld = "Мир Луны",
    todayPill = "Сегодня",
    prevDayCd = "Предыдущий день",
    nextDayCd = "Следующий день",
    moonDiskCd = "Интерактивная Луна. Потяните влево для будущего или вправо для прошлого.",
    swipeIdle = "← Потяните Луну влево или вправо →",
    swipeDragging = "Отпустите для возврата к сегодня",
    swipeReturning = "Возврат к сегодняшнему дню…",
    illum = "Освещённость",
    age = "Возраст Луны",
    nextNew = "Следующее новолуние",
    nextFull = "Следующее полнолуние",
    daysUnit = "дн.",
    countdownPrefix = "До полнолуния:",
    countdownToday = "Полнолуние сегодня!",
    cdDay = "д",
    cdHour = "ч",
    cdMin = "мин",
    phases = listOf(
        "Новолуние", "Растущий серп", "Первая четверть", "Растущая Луна",
        "Полнолуние", "Убывающая Луна", "Последняя четверть", "Убывающий серп",
    ),
    quarters = listOf("Новолуние", "Первая четверть", "Полнолуние", "Последняя четверть"),
    settingsTitle = "Настройки",
    langLabel = "Язык",
    updatesTitle = "Обновления",
    autoUpdate = "Проверять раз в неделю",
    checkNow = "Проверить сейчас",
    checking = "Проверяю…",
    upToDate = "У вас актуальная версия",
    updateAvailable = "Доступно обновление",
    updateOffline = "Нет связи для проверки",
    downloadUpdate = "Скачать обновление",
    offlineNote = "Все астрономические расчёты выполняются локально без интернета. Сеть используется только по желанию для проверки обновлений.",
    credit = "Фото Луны: NASA/JPL/USGS (Galileo, 1992)",
    close = "Закрыть",
    calendarTitle = "Календарь фаз",
    calendarSub = "Ключевые четверти текущего месяца",
    calendarEmpty = "В этом месяце нет четвертей",
    calendarMilestoneNote = "Полная сетка календаря на месяц появится на этапе K-03.",
    myMoonTitle = "Моя Луна",
    myMoonSub = "Персональные лунные инструменты v2.0",
    myMoonCards = listOf(
        "Луна в день рождения" to "Узнайте точную фазу и возраст Луны в любой день 1900–2100.",
        "Лунный паспорт" to "Экспорт карточки без даты рождения на изображении по умолчанию.",
        "Совместимость и дневник" to "Сравнение лунных фаз и личные заметки полностью офлайн.",
    ),
    worldTitle = "Мир Луны",
    worldSub = "Знания, мифы и наблюдения",
    factTitle = "Факт о Луне",
    worldCards = listOf(
        "Энциклопедия и моря" to "История наблюдений, кратеры у терминатора и мифы разных культур.",
        "Таро лунного дня" to "Символ 29–30 лунных суток с переключателем «Чистая астрономия».",
    ),
    facts = listOf(
        "Среднее расстояние от Земли до Луны — около 384 400 км. Свет проходит этот путь примерно за 1,3 секунды.",
        "Лунный месяц — от новолуния до новолуния — длится в среднем 29,53 суток. Его называют синодическим месяцем.",
        "Луна всегда повёрнута к Земле одной стороной: это называют приливным захватом.",
        "20 июля 1969 года астронавты «Аполлона-11» Нил Армстронг и Базз Олдрин впервые высадились на Луну.",
        "Диаметр Луны — около 3474 км, чуть больше четверти диаметра Земли.",
    ),
)

private val EN_STRINGS = LunariumStrings(
    lang = AppLanguage.EN,
    brand = "Lunarium",
    tabMoon = "Moon",
    tabCalendar = "Calendar",
    tabMyMoon = "My Moon",
    tabWorld = "Moon World",
    todayPill = "Today",
    prevDayCd = "Previous day",
    nextDayCd = "Next day",
    moonDiskCd = "Interactive Moon. Drag left to see the future or right for the past.",
    swipeIdle = "← Swipe the Moon left or right →",
    swipeDragging = "Release to return to today",
    swipeReturning = "Returning to today…",
    illum = "Illumination",
    age = "Moon age",
    nextNew = "Next new moon",
    nextFull = "Next full moon",
    daysUnit = "days",
    countdownPrefix = "Until full moon:",
    countdownToday = "Full moon today!",
    cdDay = "d",
    cdHour = "h",
    cdMin = "min",
    phases = listOf(
        "New Moon", "Waxing Crescent", "First Quarter", "Waxing Gibbous",
        "Full Moon", "Waning Gibbous", "Last Quarter", "Waning Crescent",
    ),
    quarters = listOf("New Moon", "First Quarter", "Full Moon", "Last Quarter"),
    settingsTitle = "Settings",
    langLabel = "Language",
    updatesTitle = "Updates",
    autoUpdate = "Check weekly",
    checkNow = "Check now",
    checking = "Checking…",
    upToDate = "You are up to date",
    updateAvailable = "Update available",
    updateOffline = "Offline — cannot check",
    downloadUpdate = "Download update",
    offlineNote = "All astronomical calculations run locally offline. Network access is optional and used only for update checks.",
    credit = "Moon photo: NASA/JPL/USGS (Galileo, 1992)",
    close = "Close",
    calendarTitle = "Phase calendar",
    calendarSub = "Primary lunar quarters this month",
    calendarEmpty = "No quarter events this month",
    calendarMilestoneNote = "Full monthly grid & day preview arrive in K-03.",
    myMoonTitle = "My Moon",
    myMoonSub = "Personal offline lunar tools v2.0",
    myMoonCards = listOf(
        "Birthday Moon" to "Inspect exact lunar phase and Moon age for any date in 1900–2100.",
        "Lunar Passport" to "Exportable phase card keeping your birthdate private by default.",
        "Compatibility & Journal" to "Two-birthday phase comparison and offline reflections.",
    ),
    worldTitle = "Moon World",
    worldSub = "Lore, astronomy & facts",
    factTitle = "Moon fact",
    worldCards = listOf(
        "Encyclopedia & Maria" to "Lunar seas, craters along the terminator, and world folklore.",
        "Lunar Day Tarot" to "29–30 lunar day reflections with an optional Pure Astronomy toggle.",
    ),
    facts = listOf(
        "The average distance from Earth to the Moon is about 384,400 km — roughly 1.3 light-seconds.",
        "A synodic lunar month from one new moon to the next averages 29.53 days.",
        "The Moon always shows the same face to Earth due to tidal locking.",
        "On 20 July 1969, Apollo 11 astronauts Neil Armstrong and Buzz Aldrin first walked on the Moon.",
        "The Moon's diameter is about 3,474 km, slightly more than a quarter of Earth's.",
    ),
)
