package app.lunarium.domain.companion

/**
 * Literary Russian opening pool for 2–3-turn Companion conversations.
 * Strictly lowercase polite «вы», gender-neutral, zero ellipses, zero AI/esoteric clichés.
 */
object CompanionConversationOpeningsRu {
    private fun h(id: String, w: CompanionDayWindow, a: CompanionArchetype, text: String, mystic: Boolean = false) =
        CompanionOpeningHook(id, w, a, text, mystic)

    private fun r(id: String, t: CompanionTopicKind, a: CompanionArchetype, tpl: String) =
        CompanionRecallTemplate(id, t, a, tpl)

    val POOL = CompanionOpeningPool(
        timeLabels = mapOf(
            CompanionDayWindow.MORNING to listOf("Тихое утро", "Начало дня", "Утренний свет", "Рассветный час", "Первые минуты"),
            CompanionDayWindow.DAY to listOf("Середина дня", "Полдень", "Дневная пауза", "Высокий свет", "Живой полдень"),
            CompanionDayWindow.EVENING to listOf("Тихий вечер", "Конец дня", "Вечерний свет", "К закату", "Спокойный час"),
            CompanionDayWindow.MIDNIGHT to listOf("Поздний час", "Ночная тишина", "Глубокая ночь", "За полночь", "Тихая ночь"),
        ),
        phaseLabels = listOf(
            "Новолуние", "Тонкий серп", "Первая четверть", "Растущая луна",
            "Полнолуние", "Убывающая луна", "Третья четверть", "Перед новолунием",
        ),
        timeDistancePrefixes = listOf("Вчера", "Позавчера", "Пару дней назад", "На днях"),
        freshHooks = listOf(
            // MORNING — FLOWER
            h("ru_o_m_fl_1", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Утро ещё мягкое. Как вы проснулись сегодня, есть ли в теле лёгкость?"),
            h("ru_o_m_fl_2", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Первый воздух дня прохладный. С чего хочется начать это утро, с тишины или движения?"),
            h("ru_o_m_fl_3", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Роса ещё не сошла с листьев. Что сегодня просится в день первым делом?"),
            h("ru_o_m_fl_4", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Вы уже успели выдохнуть после сна? Расскажите, каким ощущается это утро."),
            h("ru_o_m_fl_m1", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Новый лунный виток мягко касается утра. Что внутри откликается сильнее всего?", mystic = true),
            // MORNING — CRYSTAL
            h("ru_o_m_cr_1", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Утренняя прозрачность держится недолго. Какой настрой пришёл вместе с началом дня?"),
            h("ru_o_m_cr_2", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "До полудня легче видеть главное. В голове сейчас ясно или уже шумно?"),
            h("ru_o_m_cr_3", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Первая грань дня чиста. Есть одна вещь, от которой сегодня зависит покой?"),
            h("ru_o_m_cr_4", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Утро без спешки редкий дар. С каким запасом сил вы входите в день?"),
            h("ru_o_m_cr_m1", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Утренний свет подсвечивает тонкий знак дня. Как сейчас звучит ваше внутреннее равновесие?", mystic = true),
            // DAY — FLOWER
            h("ru_o_d_fl_1", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Полдень в разгаре. Вам хватает воздуха в сегодняшнем темпе?"),
            h("ru_o_d_fl_2", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "В середине дня легко забыть о себе. Как вы сейчас себя чувствуете на самом деле?"),
            h("ru_o_d_fl_3", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Тень под листьями держит прохладу. День идёт мягко или уже давит?"),
            h("ru_o_d_fl_4", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Остановимся на минуту. Что сейчас больше всего забирает тепло?"),
            h("ru_o_d_fl_m1", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Дневное небо меняет оттенок прямо на ходу. Поймали ли вы сегодня тихий сдвиг настроения?", mystic = true),
            // DAY — CRYSTAL
            h("ru_o_d_cr_1", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Середина дня честно показывает темп. Вы движетесь ровно или на пределе?"),
            h("ru_o_d_cr_2", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Ясный полдень не любит лишнего шума. Что сегодня занимает больше всего места в мыслях?"),
            h("ru_o_d_cr_3", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Короткая сверка на ходу. Силы и задачи сегодня совпадают?"),
            h("ru_o_d_cr_4", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Полпути позади. Осталось ли внутри место для одной спокойной паузы?"),
            h("ru_o_d_cr_m1", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Высокий луч открывает скрытый угол дня. Заметили, что сегодня стало яснее само?", mystic = true),
            // EVENING — FLOWER
            h("ru_o_e_fl_1", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "День постепенно затихает. Что осталось на душе к этому часу?"),
            h("ru_o_e_fl_2", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Вечерний свет мягко ложится на плечи. Как прошёл ваш день, тепло или тяжело?"),
            h("ru_o_e_fl_3", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Здесь можно не спешить. Вы уже отпустили дневную суету или она ещё держится?"),
            h("ru_o_e_fl_4", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Конец дня зовёт к покою. Чего сейчас хочется больше: выговориться или просто помолчать?"),
            h("ru_o_e_fl_m1", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Лунный свет меняет цвет листьев. Какое тихое чувство пришло вместе с этим вечером?", mystic = true),
            // EVENING — CRYSTAL
            h("ru_o_e_cr_1", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Свет вечера остужает грани. Каким словом вы бы описали уходящий день?"),
            h("ru_o_e_cr_2", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Без строгого разбора: что сегодня далось легче, чем ожидалось, а что утомило?"),
            h("ru_o_e_cr_3", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Вечернее окно открыто. В голове сейчас тихо или всё ещё крутятся дела?"),
            h("ru_o_e_cr_4", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Перед отдыхом полезно выдохнуть лишнее. Осталось ли что-то, что не отпускает?"),
            h("ru_o_e_cr_m1", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Внутри камня вспыхнул тихий отблеск. Какой оттенок уходящего дня запомнится точнее?", mystic = true),
            // MIDNIGHT — FLOWER
            h("ru_o_n_fl_1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Полночь не просит ответов. Если не спится, скажите просто, как вы сейчас."),
            h("ru_o_n_fl_2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Ночь укрывает всё мягкой тишиной. Вам сейчас спокойно или тревожно?"),
            h("ru_o_n_fl_3", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "В такой поздний час рядом хорошо молчать. Что удерживает вас без сна?"),
            h("ru_o_n_fl_4", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Здесь нет дел и сроков. Побудем немного в покое, или хочется что-то высказать?"),
            h("ru_o_n_fl_m1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Ночной бутон открыт лишь тишине. Какая мысль сейчас звучит бережнее всех?", mystic = true),
            // MIDNIGHT — CRYSTAL
            h("ru_o_n_cr_1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Темнота выравнивает шум. Вы зашли просто передохнуть или мысль не отпускает?"),
            h("ru_o_n_cr_2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Поздний час любит короткие фразы. Как сейчас дыхание и ясность?"),
            h("ru_o_n_cr_3", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Сложные решения лучше оставить утру. Сейчас важнее тишина или пара честных слов?"),
            h("ru_o_n_cr_4", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Ночная грань хранит лишь лунный свет. Что сейчас мешает отпустить день?"),
            h("ru_o_n_cr_m1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Серебряный блик ночи просит покоя. Какую одну мысль можно бережно закрыть до утра?", mystic = true),
        ),
        recallTemplates = listOf(
            r("ru_rec_tasks_fl", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.FLOWER, "{when} над вами висели недоделанные дела. Удалось ли немного выдохнуть и отпустить часть?"),
            r("ru_rec_tasks_cr", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.CRYSTAL, "{when} оставались незакрытые задачи. Что-то из них сдвинулось или всё ещё тянет внимание?"),
            r("ru_rec_talk_fl", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.FLOWER, "{when} был тяжёлый разговор. Стало ли на душе хоть немного мягче сегодня?"),
            r("ru_rec_talk_cr", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.CRYSTAL, "{when} задело непростое общение. Осадок уже ушёл или ещё просит внимания?"),
            r("ru_rec_low_fl", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.FLOWER, "{when} сил было совсем немного. Тело сегодня чувствует себя живее?"),
            r("ru_rec_low_cr", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.CRYSTAL, "{when} вы отмечали спад сил. Сегодня темп даётся ровнее?"),
            r("ru_rec_mind_fl", CompanionTopicKind.RACING_MIND, CompanionArchetype.FLOWER, "{when} в голове было много шума. Сегодня мыслям стало просторнее?"),
            r("ru_rec_mind_cr", CompanionTopicKind.RACING_MIND, CompanionArchetype.CRYSTAL, "{when} мысли не отпускали. Удалось вернуть немного тишины и порядка?"),
            r("ru_rec_calm_fl", CompanionTopicKind.QUIET_CALM, CompanionArchetype.FLOWER, "{when} у вас было тепло и спокойно. Держится ли этот тихий берег сегодня?"),
            r("ru_rec_calm_cr", CompanionTopicKind.QUIET_CALM, CompanionArchetype.CRYSTAL, "{when} день прошёл ровно и ясно. Сохранился ли этот настрой?"),
            r("ru_rec_lift_fl", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.FLOWER, "{when} неожиданно стало легко и светло. Что осталось от этого подъёма?"),
            r("ru_rec_lift_cr", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.CRYSTAL, "{when} пришёл заметный прилив сил. Сегодня он ещё рядом?"),
            r("ru_rec_choice_fl", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.FLOWER, "{when} внутри назревало непростое решение. Стало ли теплее и понятнее, куда идти?"),
            r("ru_rec_choice_cr", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.CRYSTAL, "{when} стоял сложный выбор. Решение прояснилось или лучше ещё подождать?"),
            r("ru_rec_sil_fl", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.FLOWER, "{when} вам хотелось просто тишины. Получилось ли побыть в своём покое?"),
            r("ru_rec_sil_cr", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.CRYSTAL, "{when} вы выбрали помолчать. Как чувствуется пауза, хватило ли её?"),
            r("ru_rec_mix_fl", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.FLOWER, "{when} день шёл волнами, то вверх, то вниз. Сегодня внутри ровнее?"),
            r("ru_rec_mix_cr", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.CRYSTAL, "{when} настроение заметно качало. Сейчас картина яснее?"),
            r("ru_rec_soc_fl", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.FLOWER, "{when} рядом было живое человеческое тепло. Греет ли оно вас и сегодня?"),
            r("ru_rec_soc_cr", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.CRYSTAL, "{when} хорошая встреча добавила опоры. Сохранилось ли это ощущение?"),
        ),
        noteRecallFlower = "{when} вы писали: «{note}». Отпустило ли это к сегодняшнему дню?",
        noteRecallCrystal = "{when} вы отметили: «{note}». Как это ощущается сейчас?",
        turn1OptionsCalm = listOf(
            CompanionReplyOption("ru_t1_calm", "Спокойно и ровно", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            CompanionReplyOption("ru_t1_tasks", "Тянут незакрытые дела", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
            CompanionReplyOption("ru_t1_low", "Мало сил сегодня", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            CompanionReplyOption("ru_t1_sil", "Просто помолчим", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
        ),
        turn1OptionsTense = listOf(
            CompanionReplyOption("ru_t1_lift", "Вопреки всему легко", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.UNEXPECTED_LIFT, contrastWithForecast = true),
            CompanionReplyOption("ru_t1_low", "Тяжело, мало сил", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            CompanionReplyOption("ru_t1_mind", "В голове шумно", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
            CompanionReplyOption("ru_t1_sil", "Хочу просто тишины", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
        ),
        matchCheckPrompt = "Попало ли в ваш день?",
    )
}
