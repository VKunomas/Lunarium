package app.lunarium.data

enum class LunarStoryCategory(val glyph: String, val labelRu: String, val labelEn: String) {
    SCIENCE("◎", "Наука", "Science"),
    MYTH("☾", "Миф", "Myth"),
    MYSTERY("✦", "Гипотеза", "Mystery");

    fun label(isRu: Boolean): String = if (isRu) labelRu else labelEn
}

enum class QuizKind { TRUE_OR_MYTH, GUESS }

data class LunarQuizItem(
    val id: String,
    val kind: QuizKind,
    val category: LunarStoryCategory,
    val promptRu: String,
    val promptEn: String,
    val optionsRu: List<String>,
    val optionsEn: List<String>,
    val correctIndex: Int,
    val explanationRu: String,
    val explanationEn: String,
)

object MoonWorldQuizRepository {
    private val SCIENCE_OVERRIDE = listOf(
        "galileo galilei", "галилео галилей", "babylonian astronomers",
        "вавилонские астрономы", "mary blagg", "мэри блэгг", "riccioli", "риччоли",
    )
    private val STRONG_MYSTERY_RE = Regex(
        "(?:^|[^a-zа-яё])(?:" +
            "hollow moon|hollow, alien|rings? like a|ufo|aliens?|unexplained|hypothes\\w*|theor(?:y|ies)|anomal\\w*|" +
            "hoax\\w*|speculat\\w*|transient|two moons|cavorite|selenite\\w*|paradox\\w*|coincidence\\w*|illusion\\w*|" +
            "moonbow\\w*|spawning|mascons?|kreep|synestia|kozyrev|lunar rust|ghost craters?|nwa 032|telephoto|" +
            "perspective compression|retroreflective|space weathering|callanish|standstill\\w*|pink floyd|" +
            "moonlight sonata|starry night|beethoven|van gogh|verne|blue moon|black moon|antikythera|ishango|" +
            "harriot|van eyck|17th-century thinkers|полая луна|полой лун[а-яё]*|полом искусствен[а-яё]*|" +
            "звенит как|звенела как|звон[а-я]*\\s+колокол[а-яё]*|нло|пришельц[а-яё]*|инопланет[а-яё]*|" +
            "необъясн[а-яё]*|гипотез[а-яё]*|теори[яией]+|аномал[а-яё]*|мистификац[а-яё]*|умозрител[а-яё]*|" +
            "две луны|кейворит[а-яё]*|селенит[а-яё]*|кратковременн[а-яё]*|парадокс[а-яё]*|совпаден[а-яё]*|" +
            "иллюзи[а-яё]*|лунн[а-я]*\\s+радуг[а-яё]*|нерест[а-яё]*|маскон[а-яё]*|синести[а-яё]*|козырев[а-яё]*|" +
            "ржавчин[а-яё]*|кратеры-призраки|телеобъектив[а-яё]*|обратного рассеяния|космическое выветривание|" +
            "калланиш[а-яё]*|луностоян[а-яё]*|лунн[а-я]*\\s+сонат[а-яё]*|звёздн[а-я]*\\s+ноч[а-яё]*|" +
            "бетховен[а-яё]*|ван гог[а-яё]*|жюл[ья]\\s+верн[а-яё]*|голубой лун[а-яё]*|голубая луна|" +
            "чёрной луной|антикитер[а-яё]*|ишанго|хэрриот[а-яё]*|ван эйк[а-яё]*|лунная радуга|кратковременных|мыслители xvii" +
            ")(?:$|[^a-zа-яё])",
        RegexOption.IGNORE_CASE,
    )
    private val MYTH_RE = Regex(
        "(?:^|[^a-zа-яё])(?:" +
            "myth\\w*|legend\\w*|folklore|folk\\b|goddess\\w*|gods?|werewol\\w*|deit\\w*|fable\\w*|proverb\\w*|" +
            "superstition\\w*|omens?|charms?|folktale\\w*|lore|rhyme\\w*|alchemist\\w*|tsukimi|mid-autumn|mooncake\\w*|" +
            "fair(?:y|ies)|tale of|poet\\w*|poems?|haiku|divine comedy|lullab\\w*|goodnight moon|lunar society|" +
            "columbus|nicias|anaxagoras|pareidolia|lunatic\\w*|mensis|almanac\\w*|moon-glade|hilal|ramadan|" +
            "daeboreum|priests?|oracl\\w*|sacred|ritual\\w*|tradition\\w*|thousand and one nights|satire|romans?|" +
            "shakespeare|ox bones|riddles?|pindar|olympic|wilde|salomé|grimm|arab star|caravans|chuseok|purnama|" +
            "karwa|sharad|kupala|kalevala|mahina|sina|yemoja|māh|lusin|mtvare|zuhra|buganda|dante|calvino|" +
            "lorca|pushkin|bulgakov|li bai|bashō|verlaine|kepler|lucian|cyrano|méliès|sailors|wooden-ship|" +
            "woodcutters|babylonian royal|celtic|slavic|norse|aztec|maya|inca|inuit|polynesi\\w*|maori|māori|" +
            "yolngu|egyptian\\w*|hindu|baltic|welsh|korean|mexican|navajo|lakota|ojibwe|cherokee|scottish|irish|" +
            "african|moon-blindness|garden folklore|tibetan|farmers|frost moon|миф[а-яё]*|легенд[а-яё]*|фольклор[а-яё]*|" +
            "бог[аиу]?|богин[яиюей]*|оборотн[яейи]*|поверь[яей]*|предан[ияей]*|сказк[аиуе]*|поговорк[аиуе]*|" +
            "пословиц[аы]*|примет[аыу]*|проклят[а-яё]*|алхим[а-яё]*|цукими|середины осени|лунные пряник[иа]*|" +
            "поэт(?!ому)[а-яё]*|стих[аиоув]*|хайку|божественной комеди[ия]|колыбельн[а-яё]*|баюшки-луна|" +
            "лунное общество|колумб[а-яё]*|никий|анаксагор[а-яё]*|парейдол[а-яё]*|лунатик[а-яё]*|альманах[а-яё]*|" +
            "хиляль|рамадан|тэборым|жрец[а-яё]*|оракул[а-яё]*|священ[а-яё]*|обряд[а-яё]*|традиц[а-яё]*|" +
            "тысячи и одной ночи|сатир[аеы]*|римлян[а-яё]*|шекспир[а-яё]*|гадательных костях|мастер и маргарит[ае]|" +
            "праздник[а-яё]*|подношен[ияей]*|подставного царя|загадках|пинда[рл]|олимпийск[а-яё]*|уайльд[а-яё]*|" +
            "саломе[яи]|гримм|стоянки|чусок|пурнама|карва|шарад|купальск[а-яё]*|калевал[ае]|махина|" +
            "сине и угре|йоруба|мах|лусин|мтваре|зухра|буганда|данте|кальвино|лорк[аи]|пушкин[а-яё]*|" +
            "ли бо|басё|верлен[а]*|кеплер|лукиан|сирано|мельес[а-яё]*|моряк[а-яё]*|парусник[а-яё]*|" +
            "садовод[а-яё]*|садовый календарь|лесоруб[а-яё]*|вавилонск[а-яё]*|кельт[а-яё]*|славян[а-яё]*|" +
            "скандинав[а-яё]*|ацтек[а-яё]*|майя|инк(?:ов|и|ам|ах|ами)?|инуит[а-яё]*|полинези[а-яё]*|маори|" +
            "йолнгу|егип[а-яё]*|индуист[а-яё]*|балтийск[а-яё]*|валлийск[а-яё]*|корейск[а-яё]*|мексикан[а-яё]*|" +
            "навахо|лакота|оджибве|шотланд[а-яё]*|ирланд[а-яё]*|африкан[а-яё]*|якутск[а-яё]*|татарск[а-яё]*|" +
            "башкирск[а-яё]*|карпатск[а-яё]*|перси[а-яё]*|анатоли[а-яё]*|балийск[а-яё]*|волшебн[а-яё]*|" +
            "народов сан|народн[а-яё]*|серебряную монету|монетк[ау]|небесного ягуара|запрещали|детский стишок|" +
            "травниках|су ши|мароккан[а-яё]*|лунную слепоту|лунный просвет|воображен[а-яё]*|повести о старике такэтори|тибетск[а-яё]*" +
            ")(?:$|[^a-zа-яё])",
        RegexOption.IGNORE_CASE,
    )
    private val SOFT_MYSTERY_RE = Regex(
        "(?:^|[^a-zа-яё])(?:" +
            "myster\\w*|puzzl\\w*|enigma\\w*|eerie|uncann\\w*|prophetic|unsolved|levitat\\w*|cosmic-ray|heinlein|" +
            "mistook|misread\\w*|misconception|missing slow-scan|late veneer|cold traps|horizon glow|lava tubes|" +
            "magma ocean|round instead|orbit tilts|sink endlessly|swallow landers|rewinding|dark side|" +
            "hidden atmosphere|lush valleys|wet.? and .?dry|occultations|owls and nightjars|curved shadow|" +
            "fleeting atmosphere|doughnut|century later|flat:|stabilize earth|swarms of lunar insects|sixty-second|" +
            "echo\\w* for nearly|acoustic|center of mass offset|lunar clocks?|daytime surprise|surprise called|" +
            "plasma wake|opposition surge|titanium|creak|javelin|blaze like|curiously|тайн[а-яё]*|загад[а-яё]*|" +
            "головолом[а-яё]*|неразгадан[а-яё]*|пророческ[а-яё]*|жутковат[а-яё]*|парящ[а-яё]*|парить|" +
            "космических лучей|хайнлайн[а-яё]*|ошибоч[а-яё]*|ошибка в журнале|приняли тёмные|исчезнувш[а-яё]*|" +
            "поздней бомбардиров[а-яё]*|холодные ловушки|пылевая дымка|пылевую дымку|лавовые туннели|" +
            "лавовые трубки|океан[а-яё]*\\s+магмы|круглой формы|наклонена примерно|утонут|всосёт модуль|" +
            "сближение луны|тёмной стороны|скрытую атмосферу|цветущие долины|сухого.? и .?мокрого|покрытия планет|" +
            "сов и козодоев|по тени затмения|древней атмосферы|бублика|разделяет целый век|плоским диском|" +
            "стабилизировать наклон|пугающе|озадач[а-яё]*|удивительн[а-яё]*|лунных насекомых|" +
            "цент[а-яё]* масс луны смещён|дрожали в сухом резонансе|потрескивает|видимости|скрытую подземную|" +
            "магнитный хвост|титана|обратного пика|лунных молний|шорти|клавий|аномалия декарта|как копьё|" +
            "морщинистые гряды|груйтуйзен[а-яё]*|черви палоло" +
            ")(?:$|[^a-zа-яё])",
        RegexOption.IGNORE_CASE,
    )

    fun classifyFactCategory(factText: String): LunarStoryCategory {
        val lower = factText.lowercase()
        if (SCIENCE_OVERRIDE.any { it in lower }) return LunarStoryCategory.SCIENCE
        if (STRONG_MYSTERY_RE.containsMatchIn(factText)) return LunarStoryCategory.MYSTERY
        if (MYTH_RE.containsMatchIn(factText)) return LunarStoryCategory.MYTH
        if (SOFT_MYSTERY_RE.containsMatchIn(factText)) return LunarStoryCategory.MYSTERY
        return LunarStoryCategory.SCIENCE
    }

    private val TM_RU = listOf("Правда", "Миф")
    private val TM_EN = listOf("Fact", "Myth")

    private fun tm(
        id: String,
        cat: LunarStoryCategory,
        pRu: String,
        pEn: String,
        isFact: Boolean,
        eRu: String,
        eEn: String,
    ) = LunarQuizItem(id, QuizKind.TRUE_OR_MYTH, cat, pRu, pEn, TM_RU, TM_EN, if (isFact) 0 else 1, eRu, eEn)

    private fun guess(
        id: String,
        cat: LunarStoryCategory,
        pRu: String,
        pEn: String,
        oRu: List<String>,
        oEn: List<String>,
        ans: Int,
        eRu: String,
        eEn: String,
    ) = LunarQuizItem(id, QuizKind.GUESS, cat, pRu, pEn, oRu, oEn, ans, eRu, eEn)

    val items: List<LunarQuizItem> = listOf(
        tm("q01_far_side_light", LunarStoryCategory.MYTH,
            "Обратная сторона Луны всегда погружена в вечную тьму и не видит Солнца.",
            "The far side of the Moon stays in permanent darkness and never sees the Sun.", false,
            "Обратная сторона получает столько же солнечного света, сколько и видимая; она «тёмная» лишь для земного взгляда.",
            "The far side gets just as much sunlight as the near side; it is only hidden from Earth's view."),
        tm("q02_moon_illusion", LunarStoryCategory.SCIENCE,
            "У самого горизонта диск полной Луны физически не больше, чем высоко в зените.",
            "Near the horizon, the full Moon is no wider on a camera sensor than high overhead.", true,
            "Огромный размер у горизонта — оптическая иллюзия мозга; угловой диаметр всегда около полградуса.",
            "The giant horizon Moon is an optical illusion; its angular width stays close to half a degree."),
        tm("q03_apollo_footprints", LunarStoryCategory.SCIENCE,
            "Следы астронавтов «Аполлона» в лунном реголите могут сохраняться миллионы лет.",
            "Apollo astronauts' bootprints in lunar regolith can last for millions of years.", true,
            "Без ветра, дождя и тектоники плит пыль стирают лишь редкие микрометеориты.",
            "With no wind, rain, or plate tectonics, only slow micrometeorite impacts gradually blur them."),
        tm("q04_two_tidal_bulges", LunarStoryCategory.SCIENCE,
            "Океанские приливы поднимаются сразу с двух сторон Земли — под Луной и на противоположном боку планеты.",
            "Lunar gravity raises ocean tidal bulges on both the Moon-facing and opposite sides of Earth.", true,
            "Разница сил притяжения вытягивает водную оболочку в две стороны, поэтому приливы приходят примерно дважды в сутки.",
            "Differential gravity stretches Earth's oceans along the Earth-Moon line, creating two high tides each day."),
        tm("q05_moonquakes_duration", LunarStoryCategory.SCIENCE,
            "Неглубокие лунотрясения могут длиться до десяти минут и дольше.",
            "Shallow moonquakes can rumble for ten minutes or even longer.", true,
            "Сухая, трещиноватая порода без воды почти не гасит упругие волны, поэтому эхо затихает очень медленно.",
            "Dry, fractured lunar rock lacks water to dampen seismic waves, letting vibrations echo far longer than on Earth."),
        tm("q06_blue_moon_color", LunarStoryCategory.MYTH,
            "Во время «голубой луны» ночной диск становится заметно синим без пыли и дыма в воздухе.",
            "During a 'blue moon,' the lunar disk visibly turns bright blue in clear skies.", false,
            "Это календарный термин для второго полнолуния в месяце (или третьего из четырёх в сезоне), а не цвет светила.",
            "It is a calendar label for a second full moon in one month (or third of four in a season), not a color change."),
        tm("q07_hollow_moon_bell", LunarStoryCategory.MYSTERY,
            "Долгий сейсмический отклик после ударов по Луне доказывает, что она полая внутри.",
            "Long seismic ringing after impacts proves the Moon is hollow inside.", false,
            "Сейсмографы и гравиметрия подтвердили плотные недра; «звон» возникает из-за сухой безводной породы коры.",
            "Seismic and gravity data confirm a solid interior; dry, waterless rock scatters vibrations without damping."),
        tm("q08_drifting_away", LunarStoryCategory.SCIENCE,
            "Луна каждый год удаляется от Земли примерно на 3,8 сантиметра.",
            "The Moon drifts away from Earth by roughly 3.8 centimeters every year.", true,
            "Это подтверждает миллиметровая лазерная локация по уголковым отражателям «Аполлонов» и «Луноходов».",
            "Laser ranging off Apollo and Lunokhod retroreflectors measures this steady outward drift down to millimeters."),
        tm("q09_full_moon_sleep", LunarStoryCategory.MYTH,
            "Современная наука подтвердила, что полнолуние массово вызывает лунатизм и помешательство.",
            "Modern clinical studies confirm full moons trigger widespread sleepwalking and madness.", false,
            "Слово «лунатик» пришло из древних поверий, но крупные исследования не находят всплеска кризисов в полнолуние.",
            "The word 'lunatic' echoes ancient folklore, yet large clinical studies find no reliable surge in crises."),
        tm("q10_helmet_sound", LunarStoryCategory.SCIENCE,
            "Двое астронавтов на Луне могут услышать друг друга без рации, прислонив шлемы.",
            "Two astronauts on the Moon can hear each other without radios by touching helmets.", true,
            "Звуковые колебания не летят через вакуум, но свободно проходят через твёрдый контакт стенок скафандров.",
            "Sound cannot cross vacuum, yet vibrations travel directly from one solid helmet shell into the other."),
        tm("q11_green_cheese_origin", LunarStoryCategory.MYTH,
            "В старинной английской поговорке «зелёный сыр» означал молодой невыдержанный сыр, а не зелёный цвет.",
            "In the 1546 proverb 'green cheese,' 'green' meant fresh, unaged cheese rather than the color green.", true,
            "Так в XVI веке подшучивали над доверчивыми людьми, а со временем буквальный смысл слова забылся.",
            "It was a 16th-century joke about gullibility whose original meaning of 'fresh' faded over the centuries."),
        tm("q12_two_moons_hypothesis", LunarStoryCategory.MYSTERY,
            "Учёные выдвигали гипотезу, что в ранней истории у Земли ненадолго было две луны, которые мягко слились.",
            "Planetary scientists have proposed that early Earth briefly had two moons that gently merged.", true,
            "Эта модель помогает объяснить, почему кора на обратной стороне Луны заметно толще, чем на видимой.",
            "A slow low-speed merger could explain why the Moon's far-side crust is significantly thicker."),
        guess("q13_dust_scent", LunarStoryCategory.SCIENCE,
            "Чем пахла свежая лунная пыль по воспоминаниям астронавтов в кабине модуля?",
            "What did fresh lunar dust smell like to Apollo astronauts inside the lander cabin?",
            listOf("Отработанным порохом", "Сосновой смолой", "Свежим озоном"),
            listOf("Spent gunpowder", "Pine resin", "Fresh ozone"), 0,
            "Реактивные разорванные связи кремнезёма в пыли, вступая в контакт с кислородом модуля, напоминали запах пороха.",
            "Freshly fractured silicate dust reacted with cabin air and moisture, smelling strikingly like spent gunpowder."),
        guess("q14_libration_percent", LunarStoryCategory.SCIENCE,
            "Какую долю лунной поверхности удаётся увидеть с Земли со временем благодаря либрациям?",
            "Roughly how much of the Moon's surface becomes visible from Earth over time thanks to libration?",
            listOf("Около 41%", "Около 59%", "Около 78%"),
            listOf("About 41%", "About 59%", "About 78%"), 1,
            "Лёгкое «покачивание» Луны по широте и долготе позволяет заглянуть чуть за край привычного видимого диска.",
            "Gentle geometric rocking lets observers peek slightly beyond the average eastern, western, and polar limbs."),
        guess("q15_earthshine_source", LunarStoryCategory.SCIENCE,
            "Откуда берётся мягкий «пепельный свет» на ночной стороне тонкого серпа Луны?",
            "What creates the soft 'earthshine' glow on the dark part of a slender crescent Moon?",
            listOf("Свет Солнца, отражённый Землёй", "Свечение лунных вулканов", "Магнитное полярное сияние"),
            listOf("Sunlight reflected by Earth", "Glowing lunar lava vents", "Lunar auroral glow"), 0,
            "Облака и океаны Земли отражают солнечный свет в космос, подсвечивая лунную ночь почти как полная Земля.",
            "Earth's bright clouds and oceans bounce sunlight back onto the Moon's night side like a giant mirror."),
        guess("q16_lunar_ice", LunarStoryCategory.SCIENCE,
            "Где на Луне сохраняются заметные запасы водяного льда?",
            "Where on the Moon do significant deposits of water ice survive?",
            listOf("На вершинах гор у экватора", "В вечно затенённых полярных кратерах", "Под поверхностью Моря Ясности"),
            listOf("On equatorial peaks", "In shadowed polar craters", "Under Mare Serenitatis"), 1,
            "На дно глубоких полярных кратеров никогда не заглядывает Солнце, и температура там держится ниже −180 °C.",
            "Sunlight never reaches the floors of deep polar craters, keeping ice trapped below −180 °C for eons."),
        guess("q17_theia_impact", LunarStoryCategory.MYSTERY,
            "Как назвали гипотетическую протопланету размером с Марс, столкновение с которой породило Луну?",
            "What name is given to the Mars-sized protoplanet hypothesized to have struck Earth and formed the Moon?",
            listOf("Тейя", "Рея", "Веста"),
            listOf("Theia", "Rhea", "Vesta"), 0,
            "В греческом мифе титанида Тейя — мать богини Луны Селены, что сделало имя идеальным для космической гипотезы.",
            "Named after the Greek Titaness who mothered moon goddess Selene, Theia's debris coalesced into our Moon."),
        guess("q18_moon_gravity", LunarStoryCategory.SCIENCE,
            "Во сколько раз сила тяжести на поверхности Луны меньше земной?",
            "How does surface gravity on the Moon compare to gravity on Earth?",
            listOf("Примерно в 3 раза меньше", "Примерно в 6 раз меньше", "Примерно в 12 раз меньше"),
            listOf("About 1/3 of Earth's", "About 1/6 of Earth's", "About 1/12 of Earth's"), 1,
            "Лунное ускорение 1,62 м/с² составляет около 16,5% земного, позволяя астронавтам двигаться лёгкими прыжками.",
            "At 1.62 m/s², lunar gravity is roughly one-sixth of Earth's, turning heavy suits into springy hops."),
        guess("q19_daytime_sky", LunarStoryCategory.SCIENCE,
            "Какого цвета небо над головой у наблюдателя в разгар лунного дня?",
            "What color is the sky overhead during bright midday on the Moon?",
            listOf("Тёмно-синего", "Абсолютно чёрного", "Бледно-серебристого"),
            listOf("Deep cobalt blue", "Pitch black", "Pale silver"), 1,
            "У Луны нет плотной атмосферы, способной рассеивать синие волны света, поэтому даже днём там видны звёзды.",
            "Without a thick atmosphere to scatter sunlight, the lunar sky remains pitch black even at noon."),
        guess("q20_luna3_probe", LunarStoryCategory.SCIENCE,
            "Какой аппарат впервые в истории сфотографировал обратную сторону Луны в 1959 году?",
            "Which spacecraft captured the very first photographs of the Moon's far side in 1959?",
            listOf("«Луна-3»", "«Вояджер-1»", "«Аполлон-8»"),
            listOf("Luna 3", "Voyager 1", "Apollo 8"), 0,
            "В октябре 1959 года советская станция «Луна-3» облетела Луну и передала первые снимки скрытого полушария.",
            "In October 1959, the Soviet Luna 3 probe looped behind the Moon and revealed its cratered highlands."),
        guess("q21_quarter_brightness", LunarStoryCategory.SCIENCE,
            "Во сколько раз Луна в первой четверти тусклее полнолуния?",
            "When half-lit at first quarter, how bright is the Moon compared to full moon?",
            listOf("Вдвое тусклее", "Примерно в 10 раз тусклее", "Примерно в 4 раза тусклее"),
            listOf("Half as bright", "About 1/10 as bright", "About 1/4 as bright"), 1,
            "В полнолуние исчезают длинные тени кратеров и работает эффект обратного рассеяния, резко усиливающий блеск.",
            "Shadows vanish at full moon and opposition surge boosts reflection, making full moon ~10x brighter than quarter."),
        guess("q22_lunar_swirls", LunarStoryCategory.MYSTERY,
            "Что, по мнению учёных, создаёт загадочные светлые узоры — лунные вихри вроде Рейнер Гаммы?",
            "What do scientists believe shields bright 'lunar swirls' like Reiner Gamma from darkening over time?",
            listOf("Локальные магнитные аномалии", "Подземные ледяные реки", "Свежие ветры атмосферы"),
            listOf("Local magnetic anomalies", "Underground ice rivers", "Atmospheric trade winds"), 0,
            "Магнитные «зонтики» в коре отклоняют поток солнечного ветра, не давая заряженным частицам состарить светлую пыль.",
            "Pocket magnetic fields in the crust deflect solar wind particles, keeping the pale dust beneath unweathered."),
        guess("q23_albedo_comparison", LunarStoryCategory.SCIENCE,
            "На какой земной материал больше всего похожа Луна по способности отражать солнечный свет (альбедо ~12%)?",
            "Reflecting only ~12% of sunlight, the Moon's surface brightness matches which everyday material?",
            listOf("Свежий снег", "Старый тёмный асфальт", "Морской песок"),
            listOf("Fresh snow", "Worn dark asphalt", "White beach sand"), 1,
            "На фоне чёрного космоса Луна кажется ослепительно белой, но на деле она темна почти как старый асфальт.",
            "Against pitch-black space the Moon looks dazzling white, yet its rock is roughly as dark as worn asphalt."),
        guess("q24_maria_naming", LunarStoryCategory.MYTH,
            "Чем ранние астрономы ошибочно считали тёмные равнины Луны — отчего и назвали их «морями»?",
            "What did early astronomers mistake the Moon's dark basaltic plains for, naming them 'maria'?",
            listOf("Настоящими водными морями", "Густыми лесами", "Полями снега и льда"),
            listOf("Real bodies of water", "Dense dark forests", "Fields of snow and ice"), 0,
            "Латинские имена Море Спокойствия и Океан Бурь остались на картах в память о мечтах XVII века о лунных водах.",
            "Poetic Latin names like Sea of Tranquility remain from 17th-century astronomers imagining distant lunar seas."),
    )

    fun allQuestions(): List<LunarQuizItem> = items
}
