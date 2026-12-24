package app.lunarium.domain.companion

/**
 * Literary Russian Turn-2 reactions and 40 Turn-3 closures with tomorrow bridges.
 * Strictly lowercase polite «вы», gender-neutral, zero ellipses, zero AI/esoteric clichés.
 */
object CompanionConversationBranchesRu {
    private fun t2(id: String, t: CompanionTopicKind, a: CompanionArchetype, text: String) =
        CompanionTurn2Line(id, t, a, text)

    private fun t3(id: String, a: CompanionArchetype, text: String, bridge: CompanionTopicKind?, act: CompanionActionHint) =
        CompanionTurn3Line(id, a, text, bridge, act)

    val POOL = CompanionBranchPool(
        turn2Reactions = listOf(
            t2("ru_t2_tasks_fl", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.FLOWER, "Незакрытые дела умеют тихо давить на плечи. Выберите одно самое мягкое, а остальное пусть подождёт."),
            t2("ru_t2_tasks_cr", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.CRYSTAL, "Хвосты редко бывают страшнее шума вокруг них. Достаточно одного понятного шага, остальное подождёт утра."),
            t2("ru_t2_talk_fl", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.FLOWER, "После тяжёлого разговора внутри долго дрожит эхо. Дайте себе немного тишины, не нужно сразу всё чинить."),
            t2("ru_t2_talk_cr", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.CRYSTAL, "Острый разговор забирает много ясности. Сейчас полезнее выдохнуть и не додумывать чужие мотивы."),
            t2("ru_t2_low_fl", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.FLOWER, "Когда сил мало, тело просит не подвигов, а бережного тепла. Вы имеете полное право замедлиться."),
            t2("ru_t2_low_cr", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.CRYSTAL, "Спад сил похож на простой факт погоды. Спокойный темп сейчас разумнее любого нажима."),
            t2("ru_t2_mind_fl", CompanionTopicKind.RACING_MIND, CompanionArchetype.FLOWER, "Когда мысли крутятся без конца, помогает один медленный выдох. Тело быстрее головы вспоминает тишину."),
            t2("ru_t2_mind_cr", CompanionTopicKind.RACING_MIND, CompanionArchetype.CRYSTAL, "Лишний шум в голове редко решается новыми доводами. Короткая пауза остудит мысль быстрее споров."),
            t2("ru_t2_calm_fl", CompanionTopicKind.QUIET_CALM, CompanionArchetype.FLOWER, "Как приятно слышать про ровный покой. Побудьте в этом тепле чуть дольше, без спешки."),
            t2("ru_t2_calm_cr", CompanionTopicKind.QUIET_CALM, CompanionArchetype.CRYSTAL, "Ровное и ясное состояние большая редкость. Стоит просто запомнить, что сегодня помогло его удержать."),
            t2("ru_t2_lift_fl", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.FLOWER, "Живая лёгкость пришла вовремя. Позвольте себе порадоваться ей без лишних сомнений."),
            t2("ru_t2_lift_cr", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.CRYSTAL, "Хороший подъём слышится сразу. Не обязательно искать причину, можно просто опереться на него."),
            t2("ru_t2_choice_fl", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.FLOWER, "В непростом выборе легко потерять покой. Иногда честный ответ проступает сам, когда перестаёшь торопить себя."),
            t2("ru_t2_choice_cr", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.CRYSTAL, "Сложная развилка не любит спешки. Посмотрите, какой вариант оставляет больше тишины внутри."),
            t2("ru_t2_sil_fl", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.FLOWER, "Побудем в тишине. Здесь не нужно ничего объяснять."),
            t2("ru_t2_sil_cr", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.CRYSTAL, "Понимаю. Иногда лучший разговор это спокойная пауза."),
            t2("ru_t2_mix_fl", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.FLOWER, "Когда день качает то туда, то сюда, легко выдохнуться. Можно просто опереться на ту часть, где теплее."),
            t2("ru_t2_mix_cr", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.CRYSTAL, "Неровные дни редко укладываются в одно слово. Оставим противоречия как есть, к утру они прояснятся."),
            t2("ru_t2_soc_fl", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.FLOWER, "Живое тепло рядом с близкими лечит тише любых советов. Хорошо, что оно сегодня было."),
            t2("ru_t2_soc_cr", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.CRYSTAL, "Настоящая поддержка слышится по тому, как ровно после неё дышится. Ценная опора для дня."),
        ),
        contrastFlower = "Любопытно: ритмы обещали тише, а у вас внутри светло. Значит, сегодня своё тепло сильнее прогноза.",
        contrastCrystal = "Интересное расхождение с прогнозом: вы чувствуете себя легче ожидаемого. Сохраним это как важную поправку.",
        silenceCloseFlower = "Побудем молча. Здесь безопасно просто отдохнуть.",
        silenceCloseCrystal = "Договорились. Оставляю вам чистую тишину.",
        unknownFallbackFlower = "Не уверен, что точно уловил оттенок, но слышу, что это важно для вас. Хотите уточнить парой слов?",
        unknownFallbackCrystal = "Честно скажу, эта мысль шире моих коротких ключей. Подскажите, к чему она ближе по ощущению?",
        turn2Options = listOf(
            CompanionReplyOption("ru_t2_opt_rest", "Стало немного легче", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            CompanionReplyOption("ru_t2_opt_breath", "Нужна тихая пауза", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE),
            CompanionReplyOption("ru_t2_opt_close", "Хватит на сегодня", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM, closesImmediately = true),
        ),
        unknownClarifyOptions = listOf(
            CompanionReplyOption("ru_u_low", "Скорее про усталость", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            CompanionReplyOption("ru_u_mind", "Много мыслей внутри", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
            CompanionReplyOption("ru_u_calm", "Всё спокойно", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            CompanionReplyOption("ru_u_sil", "Оставим в тишине", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
        ),
        turn3Closures = listOf(
            // 20 FLOWER closures
            t3("ru_t3_fl_01", CompanionArchetype.FLOWER, "Отпустим сегодняшний шум. Завтра загляну спросить, стало ли легче.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.BREATHING),
            t3("ru_t3_fl_02", CompanionArchetype.FLOWER, "Пусть плечи чуть опустятся. Несколько тихих вдохов сейчас пойдут на пользу.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.BREATHING),
            t3("ru_t3_fl_03", CompanionArchetype.FLOWER, "Я сохраню этот момент бережно. Завтра продолжим с того же места, без спешки.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_04", CompanionArchetype.FLOWER, "Хорошо, что вы нашли минуту для себя. Загляните в ритмы, если захочется ясности.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_fl_05", CompanionArchetype.FLOWER, "Свет внутри никуда не девается. Пусть остаток дня будет мягким и ровным.", CompanionTopicKind.UNEXPECTED_LIFT, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_06", CompanionArchetype.FLOWER, "Не торопите ответ сегодня. Завтра утром мы к нему спокойно вернёмся.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("ru_t3_fl_07", CompanionArchetype.FLOWER, "Выдохните всё лишнее. Покой сейчас важнее любых дел.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("ru_t3_fl_08", CompanionArchetype.FLOWER, "Пусть эта встреча останется тёплым отголоском. Завтра спрошу, как держится настрой.", CompanionTopicKind.SOCIAL_WARMTH, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_09", CompanionArchetype.FLOWER, "Живое растёт не по команде. Достаточно быть бережнее к себе сегодня.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_10", CompanionArchetype.FLOWER, "Если день всё ещё волнует, дыхание выровняет шаг за пару минут.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.BREATHING),
            t3("ru_t3_fl_11", CompanionArchetype.FLOWER, "Оставьте тяжёлое за порогом вечера. К следующему разу станет светлее.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.BREATHING),
            t3("ru_t3_fl_12", CompanionArchetype.FLOWER, "Сверяться с собой мягко уже большая забота. Заглянем в ваши волны при желании.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_fl_13", CompanionArchetype.FLOWER, "Одна законченная мелочь важнее спешки. Завтра узнаю, как продвинулось.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_14", CompanionArchetype.FLOWER, "Пусть воздух вокруг станет тише. Я рядом, когда захочется снова заглянуть.", CompanionTopicKind.NEED_SILENCE, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_15", CompanionArchetype.FLOWER, "При желании откройте карту дня как тихий намёк, без ожиданий.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("ru_t3_fl_16", CompanionArchetype.FLOWER, "Тепло сегодняшнего дня стоит сберечь. Хорошего и спокойного продолжения.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_17", CompanionArchetype.FLOWER, "Медленный выдох снимет напряжение быстрее слов. Попробуйте, если захочется.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("ru_t3_fl_18", CompanionArchetype.FLOWER, "Завтра я проверю, улеглась ли эта волна. А пока можно просто отдохнуть.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_19", CompanionArchetype.FLOWER, "Ваши ритмы подскажут, где сегодня беречь силы. Посмотрите без суеты.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_fl_20", CompanionArchetype.FLOWER, "Спасибо за честный разговор. В тишине мысли сами находят мягкий берег.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            // 20 CRYSTAL closures
            t3("ru_t3_cr_01", CompanionArchetype.CRYSTAL, "Картина стала яснее. Завтра уточню, сдвинулось ли то, что сегодня тянуло.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_cr_02", CompanionArchetype.CRYSTAL, "Достаточно на этот час. Пару спокойных вдохов, и пусть мысли остынут.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("ru_t3_cr_03", CompanionArchetype.CRYSTAL, "Запомнил этот оттенок. В следующую встречу сравним, что изменилось.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_04", CompanionArchetype.CRYSTAL, "Свежий взгляд вернёт точность. Если любопытно, посмотрите кривую ритмов.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_cr_05", CompanionArchetype.CRYSTAL, "Выбор созреет сам, если не давить. Завтра спокойно вернёмся к нему.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("ru_t3_cr_06", CompanionArchetype.CRYSTAL, "Хорошая пауза экономит больше сил, чем лишний час суеты. Берегите темп.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_07", CompanionArchetype.CRYSTAL, "Осадок после спора сходит не сразу. Завтра проверю, стало ли спокойнее.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_08", CompanionArchetype.CRYSTAL, "Ясность держится ровно. Отличная точка, чтобы закрыть диалог без лишнего.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_09", CompanionArchetype.CRYSTAL, "Если голова ещё перегрета, короткое дыхание вернёт чистоту внимания.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("ru_t3_cr_10", CompanionArchetype.CRYSTAL, "Полезно видеть, когда живой опыт расходится с прогнозом. Запомню это.", CompanionTopicKind.UNEXPECTED_LIFT, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_cr_11", CompanionArchetype.CRYSTAL, "Не нужно решать всё в один день. Одна точная опора важнее списка.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_12", CompanionArchetype.CRYSTAL, "Поддержка рядом заметно выравнивает день. Сохраним это наблюдение.", CompanionTopicKind.SOCIAL_WARMTH, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_13", CompanionArchetype.CRYSTAL, "При желании загляните в символ дня за свежим углом зрения.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("ru_t3_cr_14", CompanionArchetype.CRYSTAL, "Спад сил просит тишины, а не самокритики. Отдохните по-настоящему.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_15", CompanionArchetype.CRYSTAL, "Пусть остаток дня пройдёт ровно. Короткая сверка биоритмов всегда под рукой.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_cr_16", CompanionArchetype.CRYSTAL, "Я закрываю эту ветку до завтра. Ничего лишнего не останется висеть.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_17", CompanionArchetype.CRYSTAL, "Когда внутри шумно, тишина работает надёжнее анализа. Побудьте в ней.", CompanionTopicKind.NEED_SILENCE, CompanionActionHint.BREATHING),
            t3("ru_t3_cr_18", CompanionArchetype.CRYSTAL, "Неровность дня сама сгладится к утру. Вернёмся, если будет нужно.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_19", CompanionArchetype.CRYSTAL, "Хорошо сказано. Оставим эту ясность нетронутой.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_20", CompanionArchetype.CRYSTAL, "На этом можно поставить спокойную точку. Завтра продолжим с чистого листа.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.SILENCE),
        ),
    )
}
