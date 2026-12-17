package app.lunarium.ui.i18n

data class LunariumPolishCopy(
    val monthlyFullMoons: List<Pair<String, String>>,
    val showcaseEyebrow: String,
    val peakLabel: String,
    val remindersBtn: String,
    val closeBtn: String,
    val calendarViewOnMoon: String,
    val insightsTitle: String,
    val insightsEmptyBody: String,
    val nextLunarBdayLabel: String,
    val cyclesLivedLabel: String,
    val similarityLabel: String,
    val illumDiffLabel: String,
    val inDaysPrefix: String,
    val swipePrefix: String,
    val swipeLeftWord: String,
    val swipeMiddle: String,
    val swipeRightWord: String,
    val danceSameSideCd: String,
    val danceSpeed1x: String,
    val danceSpeedHalf: String,
    val danceSpeedCd: String,
)

private val RU_FULL_MOONS = listOf(
    "Волчья Луна" to "Январское полнолуние среди ясных зимних ночей и долгой тишины.",
    "Снежная Луна" to "Февральский яркий диск над глубокими снегами конца зимы.",
    "Луна пробуждения" to "Мартовское полнолуние на пороге весеннего равноденствия и тепла.",
    "Розовая Луна" to "Апрельское полнолуние первых весенних цветов и чистого неба.",
    "Цветочная Луна" to "Майский полный свет в разгар цветения и коротких тёплых ночей.",
    "Клубничная Луна" to "Июньское низкое золотистое полнолуние у летнего солнцестояния.",
    "Оленья Луна" to "Июльский яркий свет среди тёплого воздуха летней середины.",
    "Осетровая Луна" to "Августовское полнолуние под звездопадами конца лета.",
    "Урожайная Луна" to "Сентябрьское полнолуние у равноденствия — мягкий свет вечерами.",
    "Луна Охотника" to "Октябрьское высоко восходящее полнолуние прозрачной осени.",
    "Бобровая Луна" to "Ноябрьское полнолуние перед первыми зимними заморозками.",
    "Холодная Луна" to "Декабрьское высокое полнолуние самых длинных ночей года.",
)

private val EN_FULL_MOONS = listOf(
    "Wolf Moon" to "January's bright full disk shining through crisp midwinter nights.",
    "Snow Moon" to "February's luminous full moon over the deepest snows of late winter.",
    "Worm Moon" to "March's full moon heralding the spring equinox and thawing earth.",
    "Pink Moon" to "April's full moon rising alongside the first spring blossoms.",
    "Flower Moon" to "May's radiant full phase at the peak of spring bloom.",
    "Strawberry Moon" to "June's warm, low-arcing golden full moon near the summer solstice.",
    "Buck Moon" to "July's high summer glow shining across warm midnight skies.",
    "Sturgeon Moon" to "August's late-summer full moon framed by Perseid meteor nights.",
    "Harvest Moon" to "September's equinox full moon lingering brightly at dusk.",
    "Hunter's Moon" to "October's crisp autumn full moon rising swiftly after sunset.",
    "Beaver Moon" to "November's late-autumn full light before the first hard frost.",
    "Cold Moon" to "December's high-arcing full moon of the longest nights of the year.",
)

private val RU_POLISH_COPY = LunariumPolishCopy(
    monthlyFullMoons = RU_FULL_MOONS,
    showcaseEyebrow = "ПОЛНОЛУНИЕ",
    peakLabel = "Точный пик",
    remindersBtn = "Напомнить",
    closeBtn = "Закрыть",
    calendarViewOnMoon = "На Луну",
    insightsTitle = "Ваш лунный ритм",
    insightsEmptyBody = "Выберите дату рождения выше, чтобы увидеть следующий лунный день рождения, прожитые циклы и совпадение с сегодняшней фазой.",
    nextLunarBdayLabel = "Лунный день рождения",
    cyclesLivedLabel = "Прожито лунных циклов",
    similarityLabel = "Сходство с Луной сегодня",
    illumDiffLabel = "Разница освещённости",
    inDaysPrefix = "через",
    swipePrefix = "Потяните Луну ",
    swipeLeftWord = "влево",
    swipeMiddle = " и ",
    swipeRightWord = "вправо",
    danceSameSideCd = "Показать приливный захват Луны",
    danceSpeed1x = "1×",
    danceSpeedHalf = "0,5×",
    danceSpeedCd = "Переключить скорость цикла",
)

private val EN_POLISH_COPY = LunariumPolishCopy(
    monthlyFullMoons = EN_FULL_MOONS,
    showcaseEyebrow = "FULL MOON",
    peakLabel = "Exact peak",
    remindersBtn = "Reminders",
    closeBtn = "Close",
    calendarViewOnMoon = "View on Moon",
    insightsTitle = "Your Lunar Rhythm",
    insightsEmptyBody = "Select your birth date above to see your next lunar birthday, cycles lived, and phase match with today's Moon.",
    nextLunarBdayLabel = "Next Lunar Birthday",
    cyclesLivedLabel = "Lunar cycles lived",
    similarityLabel = "Match with today's Moon",
    illumDiffLabel = "Illumination diff",
    inDaysPrefix = "in",
    swipePrefix = "Drag the Moon ",
    swipeLeftWord = "left",
    swipeMiddle = " and ",
    swipeRightWord = "right",
    danceSameSideCd = "Toggle Moon tidal-lock view",
    danceSpeed1x = "1×",
    danceSpeedHalf = "0.5×",
    danceSpeedCd = "Toggle cycle speed",
)

fun polishCopyFor(lang: AppLanguage): LunariumPolishCopy = when (lang) {
    AppLanguage.RU -> RU_POLISH_COPY
    AppLanguage.EN -> EN_POLISH_COPY
}
