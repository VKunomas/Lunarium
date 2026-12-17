package app.lunarium.ui.i18n

internal data class LunarMythLocalizedCopy(
    val titleRu: String,
    val titleEn: String,
    val cultureRu: String,
    val cultureEn: String,
    val teaserRu: String,
    val teaserEn: String,
    val fullStoryRu: String,
    val fullStoryEn: String,
    val reflectionRu: String,
    val reflectionEn: String,
)

internal object MyMoonK10gMythCopy {
    private val ENTRIES: Map<String, LunarMythLocalizedCopy> = mapOf(
        "myth_mare_tranquillitatis" to LunarMythLocalizedCopy(
            titleRu = "Тихая гавань без воды",
            titleEn = "The Waterless Harbor of Tranquillity",
            cultureRu = "Астрономия XVII в. · Риччоли и «Аполлон-11»",
            cultureEn = "17th-Century Selenography · Riccioli & Apollo 11",
            teaserRu = "Почему древнюю лавовую равнину назвали Морем Спокойствия — и как там искали тишину в эпоху штормов.",
            teaserEn = "Why an ancient basalt plain became the Sea of Tranquillity — and how observers named calm amid turmoil.",
            fullStoryRu = "В 1651 году астроном Джованни Риччоли назвал темные базальтовые равнины Луны морями погоды и покоя, надеясь отделить науку от земных бурь. Позже люди узнали, что в Море Спокойствия нет ни капли воды — только застывшая древняя лава возрастом более трёх миллиардов лет. Именно сюда в 1969 году опустился модуль «Аполлон-11»: миллионы людей впервые увидели тишину без ветра и атмосферы, где даже пыль ложится мгновенно.",
            fullStoryEn = "In 1651, astronomer Giovanni Riccioli named the dark lunar plains after weather and stillness, wishing to shelter the sky from earthly turmoil. Centuries later, explorers confirmed the Sea of Tranquillity holds no water at all — only ancient basalt lava cooled over three billion years ago. In 1969 Apollo 11 touched down on that quiet floor, showing humanity a silence without wind where every footprint stays undisturbed.",
            reflectionRu = "Где в вашей жизни сейчас важно создать такую же ровную «точку посадки» без лишнего информационного ветра?",
            reflectionEn = "Where in your week do you need a quiet landing ground free from constant mental noise?",
        ),
        "myth_aristarchus" to LunarMythLocalizedCopy(
            titleRu = "Маяк Аристарха Самосского",
            titleEn = "The Beacon of Aristarchus",
            cultureRu = "Древняя Греция · III век до н. э.",
            cultureEn = "Ancient Greece · 3rd Century BCE",
            teaserRu = "Как античный учёный измерил расстояние до Луны по одной тени Земли и получил имя самого яркого кратера.",
            teaserEn = "How an ancient astronomer measured the Moon from Earth's shadow and earned its brightest crater.",
            fullStoryRu = "Задолго до телескопов Аристарх Самосский наблюдал лунные затмения и заметил строгую геометрию: тень Земли на диске Луны позволяет вычислить её размер и дистанцию. Его идеи о Солнце в центре системы современники отвергли, но наблюдение осталось безупречным. Сегодня имя Аристарха носит самый ослепительный кратер на видимой стороне Луны — молодой выброс породы светится даже в пепельном свете.",
            fullStoryEn = "Long before telescopes, Aristarchus of Samos watched Earth's shadow cross the Moon during eclipses and used pure geometry to estimate lunar size and distance. Though contemporaries rejected his heliocentric model, his method endured. Today the Moon's brightest crater bears his name — a young impact basin so reflective it can glow faintly even in earthshine.",
            reflectionRu = "Какую ясную идею вы сейчас откладываете только потому, что она кажется непривычной для окружающих?",
            reflectionEn = "What clear observation are you hesitating to trust simply because it breaks with routine?",
        ),
        "myth_plato" to LunarMythLocalizedCopy(
            titleRu = "Тёмное зеркало Платона",
            titleEn = "Plato's Dark Mirror",
            cultureRu = "Античная философия и наблюдательная оптика",
            cultureEn = "Classical Philosophy & Lunar Optics",
            teaserRu = "Кратер с гладким чёрным дном, которое меняет оттенок от заката к полудню без единого движения.",
            teaserEn = "A flat lava-filled ring whose floor shifts tone from dawn to noon without moving an inch.",
            fullStoryRu = "В северной кромке Моря Дождей лежит идеально округлый кратер Платон, залитый гладкой тёмной лавой. Астрономы столетиями спорили, почему его дно кажется то угольным, то стальным, хотя поверхность неподвижна. Секрет оказался не в загадочных облаках, а в угле солнечных лучей и восприятии человеческого глаза на контрасте с ярким валом. В диалогах Платона пещера тоже обманывала тенями тех, кто забывал проверять источник света.",
            fullStoryEn = "Perched on the northern rim of Mare Imbrium sits Plato, a circular crater flooded with smooth dark basalt. For centuries observers debated why its floor appeared to shift from charcoal to slate even though nothing moved. The answer lay in solar incidence angles and how human vision reads contrast against bright walls — a fitting echo of Plato's allegory of shadows and light.",
            reflectionRu = "Не путаете ли вы сегодня смену своего угла зрения с реальным изменением ситуации?",
            reflectionEn = "Are you mistaking a shift in your own angle of perception for a change in the facts themselves?",
        ),
        "myth_copernicus" to LunarMythLocalizedCopy(
            titleRu = "Корона Коперника",
            titleEn = "The Rays of Copernicus",
            cultureRu = "Европейское Возрождение · XVI век",
            cultureEn = "European Renaissance · 16th Century",
            teaserRu = "Светлые лучи вокруг гигантского кратера напоминают карту смелой мысли, перевернувшей небо.",
            teaserEn = "Bright ejecta rays radiating from a giant crater like the map of a world-shifting thought.",
            fullStoryRu = "Николай Коперник десятилетиями собирал наблюдения, прежде чем решился опубликовать труд о движении планет вокруг Солнца. На Луне его именем назван один из самых выразительных молодых кратеров с системой светлых лучей выброса на сотни километров. Эти лучи — следы удара, который произошёл около 800 миллионов лет назад и навсегда изменил карту океана Бурь. Большие сдвиги в мышлении оставляют похожий рисунок: сначала вспышка вопроса, затем долгий след ясности.",
            fullStoryEn = "Nicolaus Copernicus refined decades of observations before publishing his heliocentric model. On the Moon, his name marks a textbook terraced crater surrounded by bright ejecta rays stretching hundreds of kilometers. Those rays preserve a single impact from 800 million years ago that permanently rewrote the local landscape — much like a single bold question reorganizes scattered facts.",
            reflectionRu = "Какой один честный вопрос сегодня способен упорядочить сразу несколько ваших разрозненных задач?",
            reflectionEn = "What single honest question could bring order to several scattered tasks today?",
        ),
        "myth_tycho" to LunarMythLocalizedCopy(
            titleRu = "Южная звезда Тихо Браге",
            titleEn = "The Southern Star of Tycho",
            cultureRu = "Скандинавия и обсерватория Ураниборг · XVI век",
            cultureEn = "Scandinavia & Uraniborg Observatory · 16th Century",
            teaserRu = "Молодой южный кратер в полнолуние сияет через весь диск — как напоминание о точности наблюдений.",
            teaserEn = "A young southern crater whose rays cross the Full Moon like a tribute to patient precision.",
            fullStoryRu = "Датский астроном Тихо Браге посвятил жизнь измерениям звёзд с беспрецедентной для дотелескопической эпохи точностью. Его данные позже позволили Кеплеру открыть законы орбит. На Луне кратер Тихо — самый яркий ориентир полнолуния: его белые лучи тянутся более чем на полторы тысячи километров, будто стягивая южное полушарие в единый узор. Точность никогда не бывает сухой — именно она превращает хаос в читаемую карту.",
            fullStoryEn = "Danish astronomer Tycho Brahe spent decades measuring stellar positions with unmatched pre-telescopic precision, leaving the dataset that allowed Kepler to uncover orbital laws. In Full Moon light, crater Tycho dominates the southern disk with bright rays spanning over 1,500 kilometers. Careful attention never dulls wonder — it turns raw sky into a readable map.",
            reflectionRu = "На какую деталь сейчас стоит посмотреть чуть точнее, вместо того чтобы делать быстрый общий вывод?",
            reflectionEn = "Which detail deserves a closer, calmer measurement before you jump to a broad conclusion?",
        ),
        "myth_mare_serenitatis" to LunarMythLocalizedCopy(
            titleRu = "Лунный мост Цукуёми",
            titleEn = "Tsukuyomi's Sea of Serenity",
            cultureRu = "Япония · Мифология «Кодзики» и традиция цукими",
            cultureEn = "Japan · Kojiki Lore & Tsukimi Moon-Viewing",
            teaserRu = "Японское любование Луной учит видеть красоту не в спешке к цели, а в спокойном ритме перемен.",
            teaserEn = "Japanese Moon-viewing celebrates calm attention to shifting cycles rather than rushing to completion.",
            fullStoryRu = "В японской традиции бог Луны Цукуёми символизирует тихий порядок времени и смены сезонов, а осенний обычай цукими приглашает остановиться и смотреть на отражение лунного света без громких слов. Море Ясности в северной полусфере Луны действительно выглядит как спокойная чаша ровного света. Для человеческой психики такая пауза работает как якорь: ритм внимания выравнивается, когда мы перестаём торопить каждый процесс.",
            fullStoryEn = "In Japanese lore, lunar deity Tsukuyomi governs quiet order and the measured turning of seasons, while the autumn custom of tsukimi invites unhurried stillness beneath moonlight. Mare Serenitatis in the Moon's northern hemisphere mirrors that calm basin of light. For a crowded mind, pausing to notice natural pacing acts as a grounding anchor when urgency runs too fast.",
            reflectionRu = "Какой процесс в вашей жизни сейчас выиграет, если вы дадите ему созреть в своём темпе, без подталкивания?",
            reflectionEn = "What part of your life would thrive if you let it mature at its own natural pace today?",
        ),
        "myth_clavius" to LunarMythLocalizedCopy(
            titleRu = "Календарь Нанны и вал Клавия",
            titleEn = "Nanna's Calendar & Clavius Basin",
            cultureRu = "Древний Шумер · Храмы Ура и реформа календаря",
            cultureEn = "Ancient Sumer · Ur & Calendar Reform",
            teaserRu = "Шумеры измеряли время по серпу Луны, а кратер Клавий хранит дугу малых колец внутри огромного вала.",
            teaserEn = "Sumerians counted months by the crescent, while Clavius shelters an arc of smaller craters inside its rim.",
            fullStoryRu = "В Месопотамии лунное божество Нанна считалось хранителем меры и календаря: каждый возвращающийся серп напоминал жителям Ура о договорённостях, жатве и отдыхе. Гигантский древний кратер Клавий на юге Луны носит имя математика Христофора Клавия, участвовавшего в создании григорианского календаря. Внутри его стокилометровых стен поместилась целая дуга меньших кратеров — как матрёшка из циклов внутри большего цикла.",
            fullStoryEn = "In ancient Mesopotamia, lunar deity Nanna guarded timekeeping and measure: each returning crescent anchored civic agreements, harvest schedules, and rest. On the lunar south sits colossal Clavius, named for the mathematician behind the Gregorian calendar reform, cradling an arc of smaller craters inside its vast rim — cycles nested cleanly inside a larger cycle.",
            reflectionRu = "Какой малый ежедневный ритм помогает вам удерживать большой жизненный план без надрыва?",
            reflectionEn = "What small daily rhythm keeps your larger long-term plan steady without burnout?",
        ),
        "myth_mare_imbrium" to LunarMythLocalizedCopy(
            titleRu = "Море Дождей и рисунки Галилея",
            titleEn = "Mare Imbrium & Galileo's Sketches",
            cultureRu = "Италия · Падуя, 1609 год",
            cultureEn = "Italy · Padua, 1609",
            teaserRu = "Когда Галилей направил трубу на Море Дождей, он увидел тени гор — и Луна перестала быть идеальным шаром.",
            teaserEn = "When Galileo aimed his spyglass at Mare Imbrium, mountain shadows proved the Moon was a real world.",
            fullStoryRu = "Осенью 1609 года Галилео Галилей навёл самодельную зрительную трубу на растущую Луну и впервые зарисовал зубчатую линию терминатора вдоль Моря Дождей и гор Апеннин. Он понял, что светлые точки в тени — это вершины реальных гор, освещённые восходящим солнцем. В один вечер рухнул тысячелетний миф о гладкой небесной сфере: Луна оказалась рельефной, живой и несовершенной, как сама Земля.",
            fullStoryEn = "In autumn 1609, Galileo Galilei turned a handmade spyglass toward the Moon and sketched the jagged terminator crossing Mare Imbrium and the Apennine peaks. Bright specks inside the shadow proved to be mountain summits catching dawn. Overnight, the old dogma of a flawless celestial sphere gave way to real terrain — textured, scarred, and deeply alive.",
            reflectionRu = "От какого представления о «безупречном идеале» вам сегодня легче отказаться в пользу живой реальности?",
            reflectionEn = "Where can you trade an exhausting ideal of perfection for honest, textured reality today?",
        ),
    )

    fun title(entryId: String, lang: AppLanguage): String =
        ENTRIES[entryId]?.let { if (lang == AppLanguage.RU) it.titleRu else it.titleEn } ?: entryId

    fun culture(entryId: String, lang: AppLanguage): String =
        ENTRIES[entryId]?.let { if (lang == AppLanguage.RU) it.cultureRu else it.cultureEn } ?: ""

    fun teaser(entryId: String, lang: AppLanguage): String =
        ENTRIES[entryId]?.let { if (lang == AppLanguage.RU) it.teaserRu else it.teaserEn } ?: ""

    fun fullStory(entryId: String, lang: AppLanguage): String =
        ENTRIES[entryId]?.let { if (lang == AppLanguage.RU) it.fullStoryRu else it.fullStoryEn } ?: ""

    fun reflectionPrompt(entryId: String, lang: AppLanguage): String =
        ENTRIES[entryId]?.let { if (lang == AppLanguage.RU) it.reflectionRu else it.reflectionEn } ?: ""
}
