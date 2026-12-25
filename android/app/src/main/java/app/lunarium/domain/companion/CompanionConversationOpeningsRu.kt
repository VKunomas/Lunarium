package app.lunarium.domain.companion

/** Linked opening scenario where the closing question and its 4 reply chips directly match. */
data class CompanionOpeningScenario(
    val id: String,
    val question: String,
    val options: List<CompanionReplyOption>,
    val windows: Set<CompanionDayWindow>,
    val tensePreferred: Boolean = false,
    val fullMoonPreferred: Boolean = false,
)

object CompanionOpeningScenarios {
    fun all(isRu: Boolean): List<CompanionOpeningScenario> =
        if (isRu) CompanionConversationOpeningsRu.SCENARIOS else CompanionConversationOpeningsEn.SCENARIOS

    fun pick(window: CompanionDayWindow, forecastTense: Boolean, isFullMoon: Boolean, seed: Int, isRu: Boolean): CompanionOpeningScenario {
        val byId = all(isRu).associateBy { it.id }
        val keys = when (window) {
            CompanionDayWindow.MORNING -> if (forecastTense) listOf("tense_focus", "energy_pacing", "morning_pace", "surroundings_check")
                else listOf("morning_pace", "surroundings_check", "energy_pacing")
            CompanionDayWindow.DAY -> if (forecastTense) listOf("tense_focus", "surroundings_check", "energy_pacing")
                else listOf("surroundings_check", "energy_pacing")
            CompanionDayWindow.EVENING -> when {
                isFullMoon -> listOf("late_full_moon", "evening_unwind", "surroundings_check")
                forecastTense -> listOf("tense_focus", "evening_unwind", "energy_pacing", "surroundings_check")
                else -> listOf("evening_unwind", "surroundings_check", "energy_pacing")
            }
            CompanionDayWindow.MIDNIGHT -> when {
                isFullMoon -> listOf("late_full_moon")
                forecastTense -> listOf("late_full_moon", "energy_pacing", "tense_focus")
                else -> listOf("late_full_moon", "evening_unwind", "energy_pacing")
            }
        }
        return byId.getValue(keys[((seed % keys.size) + keys.size) % keys.size])
    }

    fun combineLeadWithQuestion(baseText: String, question: String, maxChars: Int = CompanionBeatLimits.MAX_COMPOSED_CHARS): String {
        val t = baseText.trim()
        if (t.isEmpty() || t == question) return question
        val lead = when {
            t.endsWith("?") && t.contains(". ") -> t.substringBeforeLast(". ").trim() + "."
            t.endsWith(".") && !t.contains("?") -> t
            else -> ""
        }
        if (lead.isEmpty()) return question
        return "$lead $question".takeIf { it.length <= maxChars } ?: question
    }

    fun composeOpeningText(pair: ComposedBeatPair, scenario: CompanionOpeningScenario, anchorQuote: String?, userName: String?, isRu: Boolean): String {
        val slotA = CompanionBeatComposer.poolsFor(if (isRu) "ru" else "en").firstOrNull { it.id == pair.slotAId } ?: return scenario.question
        if (slotA.toneTag == BeatToneTag.BRIGHT_LIFT && scenario.tensePreferred) return scenario.question
        val lead = CompanionBeatComposer.renderBeatText(slotA, quote = CompanionBeatComposer.sanitizeQuote(anchorQuote), name = CompanionBeatComposer.sanitizeName(userName))
        return combineLeadWithQuestion(lead, scenario.question, CompanionBeatLimits.MAX_COMPOSED_CHARS)
    }
}

/**
 * Calm, grounded Russian opening pool for 1–2-turn Companion conversations.
 * Strictly lowercase polite «вы», gender-neutral, zero ellipses, zero AI-therapist clichés.
 */
object CompanionConversationOpeningsRu {
    private fun h(id: String, w: CompanionDayWindow, a: CompanionArchetype, text: String, mystic: Boolean = false) =
        CompanionOpeningHook(id, w, a, text, mystic)
    private fun r(id: String, t: CompanionTopicKind, a: CompanionArchetype, tpl: String) =
        CompanionRecallTemplate(id, t, a, tpl)
    private fun opt(id: String, label: String, mood: CompanionMoodChip, topic: CompanionTopicKind, close: Boolean = false, contrast: Boolean = false) =
        CompanionReplyOption(id, label, mood, topic, close, contrast)

    val SCENARIOS: List<CompanionOpeningScenario> = listOf(
        CompanionOpeningScenario(
            "morning_pace", "Как складывается это утро — спокойно или уже в бегах?",
            listOf(
                opt("ru_sc_mp_1", "Пока спокойно", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                opt("ru_sc_mp_2", "Уже в делах", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
                opt("ru_sc_mp_3", "Ещё раскачиваюсь", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
                opt("ru_sc_mp_4", "Хочется тишины", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, close = true),
            ), setOf(CompanionDayWindow.MORNING),
        ),
        CompanionOpeningScenario(
            "surroundings_check", "Вокруг сейчас суета или нашлась минута передышки?",
            listOf(
                opt("ru_sc_sc_1", "Вокруг шумно и плотно", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
                opt("ru_sc_sc_2", "Удалось выдохнуть", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                opt("ru_sc_sc_3", "В дороге, переключаюсь", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.MIXED_WAVES),
                opt("ru_sc_sc_4", "Просто зайти на минуту", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, close = true),
            ), setOf(CompanionDayWindow.MORNING, CompanionDayWindow.DAY, CompanionDayWindow.EVENING),
        ),
        CompanionOpeningScenario(
            "energy_pacing", "Как сегодня с силами — хватает на планы или тянет сбавить темп?",
            listOf(
                opt("ru_sc_ep_1", "Сил хватает", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                opt("ru_sc_ep_2", "Хочется сбавить темп", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
                opt("ru_sc_ep_3", "Усталость накопилась", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
                opt("ru_sc_ep_4", "На удивление бодро", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.UNEXPECTED_LIFT, contrast = true),
            ), setOf(CompanionDayWindow.MORNING, CompanionDayWindow.DAY, CompanionDayWindow.EVENING),
        ),
        CompanionOpeningScenario(
            "tense_focus", "День выглядит плотным — что сейчас занимает больше внимания?",
            listOf(
                opt("ru_sc_tf_1", "Рабочие задачи", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
                opt("ru_sc_tf_2", "Непростой разговор", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.HEAVY_TALK),
                opt("ru_sc_tf_3", "Слишком много мелочей", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
                opt("ru_sc_tf_4", "Иду спокойно, без спешки", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.UNEXPECTED_LIFT, contrast = true),
            ), setOf(CompanionDayWindow.MORNING, CompanionDayWindow.DAY, CompanionDayWindow.EVENING), tensePreferred = true,
        ),
        CompanionOpeningScenario(
            "evening_unwind", "Как прошёл день — удалось выдохнуть или дела ещё крутятся?",
            listOf(
                opt("ru_sc_eu_1", "Уже выдыхаю", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                opt("ru_sc_eu_2", "Дела ещё крутятся", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
                opt("ru_sc_eu_3", "День дался непросто", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
                opt("ru_sc_eu_4", "Спокойный, ровный вечер", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            ), setOf(CompanionDayWindow.EVENING),
        ),
        CompanionOpeningScenario(
            "late_full_moon", "Поздний час — мысли просят паузы или наоборот стало яснее?",
            listOf(
                opt("ru_sc_lf_1", "Стало яснее и тише", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                opt("ru_sc_lf_2", "Мысли не отпускают", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
                opt("ru_sc_lf_3", "Просто перевести дух", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, close = true),
                opt("ru_sc_lf_4", "Пора отдыхать", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, close = true),
            ), setOf(CompanionDayWindow.MIDNIGHT, CompanionDayWindow.EVENING), fullMoonPreferred = true,
        ),
    )

    val POOL = CompanionOpeningPool(
        timeLabels = mapOf(
            CompanionDayWindow.MORNING to listOf("Доброе утро", "Тихое утро", "На это утро", "Для этого утра"),
            CompanionDayWindow.DAY to listOf("Для этого момента", "Тихая пауза", "Сейчас", "На паузе дня"),
            CompanionDayWindow.EVENING to listOf("На этот вечер", "Тихий вечер", "Для этого момента", "К концу дня"),
            CompanionDayWindow.MIDNIGHT to listOf("Перед сном", "Для этой ночи", "Тишина ночи", "Поздний момент"),
        ),
        phaseLabels = listOf(
            "Новолуние", "Тонкий серп", "Первая четверть", "Растущая луна",
            "Полнолуние", "Убывающая луна", "Третья четверть", "Перед новолунием",
        ),
        timeDistancePrefixes = listOf("Вчера", "Позавчера", "Пару дней назад", "На днях"),
        freshHooks = listOf(
            // MORNING — FLOWER
            h("ru_o_m_fl_1", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Утро ещё мягкое. Как спалось и как ощущается начало дня?"),
            h("ru_o_m_fl_2", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Воздух с утра прохладный. С чего приятнее начать: со спокойного темпа или движения?"),
            h("ru_o_m_fl_3", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "День только просыпается. Что сегодня хочется сделать первым делом?"),
            h("ru_o_m_fl_4", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Есть пара свободных минут до дел. Каким ощущается это утро?"),
            h("ru_o_m_fl_m1", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Начался новый лунный виток. Какой настрой пришёл вместе с утром?", mystic = true),
            // MORNING — CRYSTAL
            h("ru_o_m_cr_1", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Утром легче заметить главное. С каким настроем вы начинаете день?"),
            h("ru_o_m_cr_2", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "До полудня голова обычно свежее. Планы на сегодня понятные или пока разбросаны?"),
            h("ru_o_m_cr_3", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Утренний свет ещё ровный. Есть одна вещь, которая сегодня важнее остальных?"),
            h("ru_o_m_cr_4", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Начало дня без спешки. Как сейчас по силам?"),
            h("ru_o_m_cr_m1", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Новый лунный день только набирает свет. Что сегодня стоит держать в виду?", mystic = true),
            // DAY — FLOWER
            h("ru_o_d_fl_1", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Середина дня. Удаётся идти в своём темпе?"),
            h("ru_o_d_fl_2", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Небольшая передышка среди дел. Как сейчас самочувствие?"),
            h("ru_o_d_fl_3", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Полдень бывает плотным. День складывается ровно или уже утомляет?"),
            h("ru_o_d_fl_4", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Короткая остановка. Что сейчас больше всего занимает день?"),
            h("ru_o_d_fl_m1", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Дневной свет заметно меняется. Поменялся ли настрой с утра?", mystic = true),
            // DAY — CRYSTAL
            h("ru_o_d_cr_1", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Полдень хорошо показывает реальный темп. Сил хватает на намеченное?"),
            h("ru_o_d_cr_2", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Короткая сверка в середине дня. Что сегодня занимает больше всего внимания?"),
            h("ru_o_d_cr_3", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Половина дня уже позади. Получается не перегружаться?"),
            h("ru_o_d_cr_4", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Пять минут без спешки. Есть время на короткую паузу?"),
            h("ru_o_d_cr_m1", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "К середине дня картина стала чётче. Что сегодня оказалось проще ожидаемого?", mystic = true),
            // EVENING — FLOWER
            h("ru_o_e_fl_1", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "День подходит к концу. Как он прошёл для вас?"),
            h("ru_o_e_fl_2", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Вечерний свет мягкий. Удалось ли сегодня немного отдохнуть?"),
            h("ru_o_e_fl_3", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "К вечеру можно сбавить скорость. Как сейчас настроение?"),
            h("ru_o_e_fl_4", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Пора сворачивать дневные дела. Хочется коротко поговорить или просто отдохнуть?"),
            h("ru_o_e_fl_m1", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Вечернее небо светлеет от луны. Чем запомнился сегодняшний день?", mystic = true),
            // EVENING — CRYSTAL
            h("ru_o_e_cr_1", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "День завершается. Если коротко, каким он вышел?"),
            h("ru_o_e_cr_2", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Без строгого разбора: что сегодня порадовало, а что утомило?"),
            h("ru_o_e_cr_3", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Вечер уже здесь. Дела отпущены или мысли ещё заняты ими?"),
            h("ru_o_e_cr_4", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Перед отдыхом полезно подвести простой итог. Как прошёл день?"),
            h("ru_o_e_cr_m1", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Под вечер луна видна отчётливее. Какой момент дня запомнился точнее?", mystic = true),
            // MIDNIGHT — FLOWER
            h("ru_o_n_fl_1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Поздний час. Если ещё не спится, можно коротко сказать, как вы сейчас."),
            h("ru_o_n_fl_2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Поздний час. Сейчас спокойно или мысли не отпускают?"),
            h("ru_o_n_fl_3", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Уже совсем поздно. Что пока не даёт лечь спать?"),
            h("ru_o_n_fl_4", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Здесь нет срочных дел. Побудем без лишних слов или запишем пару мыслей?"),
            h("ru_o_n_fl_m1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Полночь вступает в силу. Что хочется оставить позади до утра?", mystic = true),
            // MIDNIGHT — CRYSTAL
            h("ru_o_n_cr_1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Поздний вечер затянулся. Зашли просто на минуту или что-то не отпускает?"),
            h("ru_o_n_cr_2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "В такой час лучше коротко. Как сейчас самочувствие?"),
            h("ru_o_n_cr_3", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Сложные вопросы проще решать утром. Нужна пауза или пара слов?"),
            h("ru_o_n_cr_4", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Поздний вечер затянулся. Что мешает спокойно закрыть день?"),
            h("ru_o_n_cr_m1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Ночной свет ровный и спокойный. Какую одну мысль удобно отложить до утра?", mystic = true),
        ),
        recallTemplates = listOf(
            r("ru_rec_tasks_fl", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.FLOWER, "{when} оставались незакрытые дела. Удалось с ними разобраться или пока ждут?"),
            r("ru_rec_tasks_cr", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.CRYSTAL, "{when} висело несколько задач. Что-то из них сдвинулось?"),
            r("ru_rec_talk_fl", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.FLOWER, "{when} был непростой разговор. Сегодня стало спокойнее?"),
            r("ru_rec_talk_cr", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.CRYSTAL, "{when} пришлось непросто в общении. Осадок уже сошёл?"),
            r("ru_rec_low_fl", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.FLOWER, "{when} сил было немного. Сегодня чувствуете себя бодрее?"),
            r("ru_rec_low_cr", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.CRYSTAL, "{when} был спад сил. Сегодня темп даётся легче?"),
            r("ru_rec_mind_fl", CompanionTopicKind.RACING_MIND, CompanionArchetype.FLOWER, "{when} было много разных мыслей. Сегодня дышится свободнее?"),
            r("ru_rec_mind_cr", CompanionTopicKind.RACING_MIND, CompanionArchetype.CRYSTAL, "{when} мысли не отпускали. Удалось немного отвлечься и отдохнуть?"),
            r("ru_rec_calm_fl", CompanionTopicKind.QUIET_CALM, CompanionArchetype.FLOWER, "{when} день прошёл спокойно. Сохранилось ли это ощущение сегодня?"),
            r("ru_rec_calm_cr", CompanionTopicKind.QUIET_CALM, CompanionArchetype.CRYSTAL, "{when} всё шло ровно и ясно. Сегодня такой же настрой?"),
            r("ru_rec_lift_fl", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.FLOWER, "{when} внезапно стало легче и светлее. Держится ли этот подъём?"),
            r("ru_rec_lift_cr", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.CRYSTAL, "{when} пришёл заметный прилив сил. Сегодня он ещё с вами?"),
            r("ru_rec_choice_fl", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.FLOWER, "{when} был непростой выбор. Стало ли понятнее, куда двигаться?"),
            r("ru_rec_choice_cr", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.CRYSTAL, "{when} вы обдумывали сложное решение. Картина прояснилась?"),
            r("ru_rec_sil_fl", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.FLOWER, "{when} хотелось побыть без разговоров. Удалось нормально отдохнуть?"),
            r("ru_rec_sil_cr", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.CRYSTAL, "{when} вы выбрали тишину. Хватило ли этой паузы?"),
            r("ru_rec_mix_fl", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.FLOWER, "{when} день шёл волнами. Сегодня настроение ровнее?"),
            r("ru_rec_mix_cr", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.CRYSTAL, "{when} день получился неровным. Сейчас спокойнее?"),
            r("ru_rec_soc_fl", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.FLOWER, "{when} была приятная встреча. Приятно вспоминать её сегодня?"),
            r("ru_rec_soc_cr", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.CRYSTAL, "{when} хорошее общение поддержало вас. Сохранился ли этот настрой?"),
        ),
        noteRecallFlower = "{when} вы записали: «{note}». Как это ощущается сегодня?",
        noteRecallCrystal = "{when} вы отметили: «{note}». Что изменилось с тех пор?",
        turn1OptionsCalm = listOf(
            CompanionReplyOption("ru_t1_calm", "Спокойно и ровно", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            CompanionReplyOption("ru_t1_tasks", "Есть незакрытые дела", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
            CompanionReplyOption("ru_t1_low", "Немного не хватает сил", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            CompanionReplyOption("ru_t1_sil", "Просто отдохну молча", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
        ),
        turn1OptionsTense = listOf(
            CompanionReplyOption("ru_t1_lift", "На удивление легко", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.UNEXPECTED_LIFT, contrastWithForecast = true),
            CompanionReplyOption("ru_t1_low", "День даётся тяжело", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            CompanionReplyOption("ru_t1_mind", "Много мыслей сразу", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
            CompanionReplyOption("ru_t1_sil", "Хочется просто помолчать", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
        ),
        matchCheckPrompt = "Попало ли в ваш день?",
    )
}
