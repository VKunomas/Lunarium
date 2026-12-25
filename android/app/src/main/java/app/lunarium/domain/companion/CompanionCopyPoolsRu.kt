package app.lunarium.domain.companion

/**
 * Calm, grounded Russian copy pools for the adult Companion (48 full-day scenes + milestones + wake + UI).
 * Strictly lowercase polite «вы», gender-neutral phrasing, zero coaching/office/therapist clichés, zero ellipses.
 */
object CompanionCopyPoolsRu {
    private fun sc(
        id: String,
        window: CompanionDayWindow,
        archetype: CompanionArchetype,
        text: String,
        mystic: Boolean = false,
    ) = CompanionSceneLine(id, text, window, archetype, mystic)

    val SCENES: List<CompanionSceneLine> = listOf(
        // MORNING — FLOWER (4 universal + 2 mystic)
        sc("ru_m_fl_1", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Утренний свет ещё мягкий. Пока день не набрал скорость, проще услышать свой собственный ритм."),
        sc("ru_m_fl_2", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Роса дольше держится в тишине. Без спешки и ленты новостей утро начинается спокойнее."),
        sc("ru_m_fl_3", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Живое растёт ровно по теплу. С утра удобнее выбрать посильный темп, а не гнаться за всем сразу."),
        sc("ru_m_fl_4", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Утренний воздух свежий и прохладный. В такой тишине легче спокойно начать день."),
        sc("ru_m_fl_m1", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Утро пахнет влажной землёй и новым лунным витком. Первое тихое ощущение часто точнее долгих планов.", mystic = true),
        sc("ru_m_fl_m2", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Закрытый бутон ещё хранит ночную прохладу. День раскрывается сам, когда его не подгоняют.", mystic = true),
        // MORNING — CRYSTAL (4 universal + 2 mystic)
        sc("ru_m_cr_1", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Грани ловят первый свет ровно и без искажений. Утром проще отделить главное от мелочей."),
        sc("ru_m_cr_2", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Прохлада камня не торопит мысль. До полудня обычно яснее видна одна главная задача дня."),
        sc("ru_m_cr_3", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Утренний свет ложится ровно. Удобный час спокойно наметить ближайшие шаги."),
        sc("ru_m_cr_4", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Ясность утра держится недолго. Хорошо заметно, куда внимание идёт без лишнего усилия."),
        sc("ru_m_cr_m1", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Утренняя грань хранит отголосок ночной луны. Спокойная мысль утром звучит точнее.", mystic = true),
        sc("ru_m_cr_m2", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "В чистом камне знак дня виден без спешки. Картина складывается сама, если не торопить её.", mystic = true),
        // DAY — FLOWER (4 universal + 2 mystic)
        sc("ru_d_fl_1", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "В середине дня цветам нужна тень не меньше света. Короткая пауза сразу снижает усталость."),
        sc("ru_d_fl_2", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Когда вокруг много движения, достаточно держаться своего темпа. Вы уже сделали немало."),
        sc("ru_d_fl_3", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Полдень полон срочных дел, но силы восстанавливаются в тишине. Усталость чаще от спешки."),
        sc("ru_d_fl_4", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Даже крепкие листья отдыхают в полуденную жару. Необязательное спокойно подождёт вечера."),
        sc("ru_d_fl_m1", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Дневной свет ложится глубоко в листья. В такие часы легче заметить смену самочувствия.", mystic = true),
        sc("ru_d_fl_m2", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Днём настроение порой меняется незаметно. За этим удобно наблюдать спокойно и без спора.", mystic = true),
        // DAY — CRYSTAL (4 universal + 2 mystic)
        sc("ru_d_cr_1", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Высокий свет сразу показывает слабые места в планах. Сейчас легко поправить курс без нервов."),
        sc("ru_d_cr_2", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "В разгар дня важна ровная мера. Одно доведённое дело лучше десятка начатых."),
        sc("ru_d_cr_3", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Камень не держит лишнее тепло. Спор, который ничего не меняет, лишь отнимает ясность."),
        sc("ru_d_cr_4", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Короткий взгляд со стороны возвращает порядок. Полдень честно показывает, хватает ли сил на темп."),
        sc("ru_d_cr_m1", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Дневной луч открывает скрытый угол ситуации. Выводы точнее, когда им дают время.", mystic = true),
        sc("ru_d_cr_m2", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Чистой грани не нужен шум. Спокойный взгляд держит равновесие лучше долгих споров.", mystic = true),
        // EVENING — FLOWER (4 universal + 2 mystic)
        sc("ru_e_fl_1", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "К вечеру лепестки сами складываются. Дневная спешка под конец дня постепенно теряет силу."),
        sc("ru_e_fl_2", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "То, что не успелось днём, уже не горит. Вечер приносит мягкий свет и право отдохнуть."),
        sc("ru_e_fl_3", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "В тихом вечере лучше слышны хорошие мелочи. Даже короткая пауза меняет конец дня."),
        sc("ru_e_fl_4", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Сад затихает сам, без усилий. К вечеру шаг обычно замедляется так же естественно."),
        sc("ru_e_fl_m1", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Вечерний воздух приносит прохладу и покой. Вместе со светом стихают и дневные заботы.", mystic = true),
        sc("ru_e_fl_m2", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Лунный свет делает листья серебристыми. Хороший час спокойно вспомнить, как прошёл день.", mystic = true),
        // EVENING — CRYSTAL (4 universal + 2 mystic)
        sc("ru_e_cr_1", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "К вечеру грани остывают в мягком свете лампы. Подводить итог дня лучше без строгости."),
        sc("ru_e_cr_2", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Свежий воздух и пара тихих минут освежают день лучше долгих разборов."),
        sc("ru_e_cr_3", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Незакрытые вопросы утром выглядят проще. За ночь лишняя острота часто проходит сама."),
        sc("ru_e_cr_4", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Вечерний свет ровный и спокойный. После долгого дня усталость чаще всего оседает в глазах."),
        sc("ru_e_cr_m1", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Вечером внутри камня заметен мягкий отблеск. Настрой уходящего дня проще услышать в тишине.", mystic = true),
        sc("ru_e_cr_m2", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Лунный блик на грани напоминает о смене цикла. Завтра свет ляжет под другим углом.", mystic = true),
        // MIDNIGHT — FLOWER (4 universal + 2 mystic)
        sc("ru_n_fl_1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Полночь тиха и не требует ответов. Если не спится, можно просто немного побыть в покое."),
        sc("ru_n_fl_2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Ночью всё кажется крупнее, чем днём. Спокойный выдох помогает вернуть обычный масштаб."),
        sc("ru_n_fl_3", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Листья отдыхают в темноте. Ночные заботы к утру обычно теряют половину веса."),
        sc("ru_n_fl_4", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Здесь нет дел и сроков. Только мягкий полумрак и спокойный ритм ночи."),
        sc("ru_n_fl_m1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Ночная роса хранит прохладу неба. Тихое желание слышнее всего именно в покое.", mystic = true),
        sc("ru_n_fl_m2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Ночной бутон открывается лишь в тишине. В этот час даже мыслям полезно немного отдохнуть.", mystic = true),
        // MIDNIGHT — CRYSTAL (4 universal + 2 mystic)
        sc("ru_n_cr_1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Ночная грань хранит лишь отражение лунного света. Поздние решения редко бывают точными."),
        sc("ru_n_cr_2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Темнота гасит лишнюю суету. Пусть этот короткий визит останется спокойной паузой."),
        sc("ru_n_cr_3", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Даже прозрачный камень отдыхает без света. Ночью мысли остывают сами собой."),
        sc("ru_n_cr_4", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Поздний час любит тишину и короткие фразы. Спокойной ночи и хорошего отдыха."),
        sc("ru_n_cr_m1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Под ночным небом грань светится серебром. Пусть сон придёт легко и без спешки.", mystic = true),
        sc("ru_n_cr_m2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Тонкий ночной блик заметен лишь в полной тишине. День закрывается ровно и спокойно.", mystic = true),
    )

    val BUNDLE = CompanionCopyBundle(
        scenes = SCENES,
        awakenFlower = "Тёплый и чуткий. Замечает усталость, перемены настроения и моменты, когда пора отдохнуть.",
        awakenCrystal = "Собранный и ясный. Замечает спады внимания, перегруз и моменты, когда лучше не спешить.",
        milestonesFlower = mapOf(
            1 to "Первый росток сохранил дату первой встречи. Начало спокойное и без спешки.",
            2 to "Появились новые листья. Внимательность к себе уже даёт заметный отклик.",
            3 to "Бутон оформился и держит свой свет. Замечаете, как меняется ритм от фазы к фазе?",
            4 to "Лепестки широко раскрылись. Архив заметок становится понятной картой ваших дней.",
            5 to "Полное цветение достигнуто. Цветок остаётся в зрелом цикле и хранит весь накопленный свет.",
        ),
        milestonesCrystal = mapOf(
            1 to "Первое зерно породы сохранено. Появилась ещё одна спокойная точка опоры.",
            2 to "Сложилась вторая грань. Наблюдения начинают собираться в понятный рисунок.",
            3 to "Свет внутри стал ровнее и глубже. Постепенно видны устойчивые сочетания.",
            4 to "Кристалл чисто держит преломление. Заметки помогают читать ритм точнее.",
            5 to "Полная огранка достигнута. Кристалл остаётся в зрелом цикле и бережёт всю память.",
        ),
        wakeFromSleep = listOf(
            "Снова светло. Радует, что вы заглянули, можно спокойно продолжить с сегодняшнего дня.",
            "С возвращением. Всё осталось на своих местах, без единой потерянной заметки.",
            "Пауза закончилась, как только вы открыли комнату. Начнём просто с сегодняшнего дня.",
        ),
        patternTemplates = mapOf(
            CompanionMoodChip.CLEAR_CALM to "При похожем сочетании фазы и ритмов вы чаще отмечали спокойствие и ясность.",
            CompanionMoodChip.LOW_ENERGY to "В такие дни по фазе и циклам не раз бывал спад сил. Мягкий темп здесь естественен.",
            CompanionMoodChip.BUSY_MIND to "При этом сочетании чаще копилось много мыслей. Короткая пауза помогает лучше дел.",
            CompanionMoodChip.NEED_QUIET to "Подобное окно уже не раз просило тишины и отдыха. Прислушайтесь к себе сегодня.",
        ),
        mirrorTemplate = "В недавних записях прозвучало {word}. Отзывается ли это и сегодня?",
        matchResponses = mapOf(
            MatchVerdict.HIT to "Спасибо за отметку, так ритм виден точнее.",
            MatchVerdict.PARTIAL to "Спасибо за честность, этот оттенок пригодится.",
            MatchVerdict.MISS to "Хорошо, что вы это отметили. Учтём на будущее.",
        ),
        moodChipLabels = mapOf(
            CompanionMoodChip.CLEAR_CALM to "Ясно и ровно",
            CompanionMoodChip.LOW_ENERGY to "Мало сил",
            CompanionMoodChip.BUSY_MIND to "Много мыслей",
            CompanionMoodChip.NEED_QUIET to "Хочу тишины",
        ),
        matchVerdictLabels = mapOf(
            MatchVerdict.HIT to "В точку",
            MatchVerdict.PARTIAL to "Отчасти",
            MatchVerdict.MISS to "Не про меня",
        ),
        matchAxisLabels = mapOf(
            MatchDetailAxis.ENERGY to "Уровень сил",
            MatchDetailAxis.EMOTION to "Настроение",
            MatchDetailAxis.FOCUS to "Ясность ума",
            MatchDetailAxis.TONE to "Тон фразы",
        ),
        archetypeLabels = mapOf(
            CompanionArchetype.FLOWER to "Цветок",
            CompanionArchetype.CRYSTAL to "Кристалл",
        ),
    )
}
