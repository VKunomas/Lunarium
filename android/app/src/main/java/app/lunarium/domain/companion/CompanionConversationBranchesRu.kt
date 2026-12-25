package app.lunarium.domain.companion

/**
 * Calm, grounded Russian reactions and 40 concise closures with natural tomorrow bridges.
 * Strictly lowercase polite «вы», gender-neutral, zero ellipses, zero AI-therapist clichés.
 */
object CompanionConversationBranchesRu {
    private fun t2(id: String, t: CompanionTopicKind, a: CompanionArchetype, text: String) =
        CompanionTurn2Line(id, t, a, text)

    private fun t3(id: String, a: CompanionArchetype, text: String, bridge: CompanionTopicKind?, act: CompanionActionHint) =
        CompanionTurn3Line(id, a, text, bridge, act)

    val POOL = CompanionBranchPool(
        turn2Reactions = listOf(
            t2("ru_t2_tasks_fl", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.FLOWER, "Незакрытые дела часто тянут внимание. Выберите одно небольшое, а остальное подождёт."),
            t2("ru_t2_tasks_cr", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.CRYSTAL, "Хвосты редко бывают страшнее, чем кажутся. Достаточно одного понятного шага на сегодня."),
            t2("ru_t2_talk_fl", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.FLOWER, "После непростого разговора нужно немного времени. Не спешите возвращаться к нему сразу."),
            t2("ru_t2_talk_cr", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.CRYSTAL, "Острый разговор отнимает много сил. Полезнее переключиться и не прокручивать его заново."),
            t2("ru_t2_low_fl", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.FLOWER, "Когда сил мало, лучше не торопиться. Обычный отдых сейчас полезнее любых усилий."),
            t2("ru_t2_low_cr", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.CRYSTAL, "Спад сил бывает у всех. Снизить темп сейчас разумнее, чем идти наперекор усталости."),
            t2("ru_t2_mind_fl", CompanionTopicKind.RACING_MIND, CompanionArchetype.FLOWER, "Когда мыслей слишком много, помогает короткая прогулка или медленный выдох."),
            t2("ru_t2_mind_cr", CompanionTopicKind.RACING_MIND, CompanionArchetype.CRYSTAL, "Поток мыслей редко утихает от новых споров. Проще на минуту сменить занятие и выдохнуть."),
            t2("ru_t2_calm_fl", CompanionTopicKind.QUIET_CALM, CompanionArchetype.FLOWER, "Хорошо, что день идёт ровно. Спокойный ритм сам помогает сберечь силы."),
            t2("ru_t2_calm_cr", CompanionTopicKind.QUIET_CALM, CompanionArchetype.CRYSTAL, "Ровный и ясный день — редкость. Приятно, что всё складывается без суеты."),
            t2("ru_t2_lift_fl", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.FLOWER, "Лёгкий настрой пришёл кстати. Хорошо, что сегодня дышится свободнее."),
            t2("ru_t2_lift_cr", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.CRYSTAL, "Заметный подъём слышится сразу. Можно спокойно опереться на него в делах."),
            t2("ru_t2_choice_fl", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.FLOWER, "Сложный выбор редко решается на бегу. Иногда полезнее отложить его до утра."),
            t2("ru_t2_choice_cr", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.CRYSTAL, "Развилки не любят спешки. Свежий взгляд завтра утром часто оказывается точнее."),
            t2("ru_t2_sil_fl", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.FLOWER, "Хорошо. Можно просто немного помолчать и передохнуть."),
            t2("ru_t2_sil_cr", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.CRYSTAL, "Принято. Иногда лучшая пауза — без лишних слов."),
            t2("ru_t2_mix_fl", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.FLOWER, "Неровный день быстро утомляет. Проще оставить его как есть и спокойно отдохнуть."),
            t2("ru_t2_mix_cr", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.CRYSTAL, "Дни с перепадами редко укладываются в одно слово. К утру картина обычно ровнее."),
            t2("ru_t2_soc_fl", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.FLOWER, "Хорошая встреча заметно улучшает день. Приятно, что она случилась."),
            t2("ru_t2_soc_cr", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.CRYSTAL, "Спокойная поддержка рядом всегда чувствуется. Хороший момент, чтобы запомнить."),
        ),
        contrastFlower = "Любопытно: по ритмам ожидался более тихий день, а у вас легко. Значит, личный настрой сильнее прогноза.",
        contrastCrystal = "Интересное расхождение с прогнозом: день идёт легче ожидаемого. Эта поправка пригодится в наблюдениях.",
        silenceCloseFlower = "Хорошо, побудем без слов. Отдыхайте спокойно.",
        silenceCloseCrystal = "Договорились. Оставляю вам тишину.",
        unknownFallbackFlower = "Спасибо, что поделились. Важно, что вы назвали это своими словами.",
        unknownFallbackCrystal = "Понятно. Эта заметка останется в памяти без лишних ярлыков.",
        turn2Options = listOf(
            CompanionReplyOption("ru_t2_opt_rest", "Стало немного легче", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            CompanionReplyOption("ru_t2_opt_breath", "Нужна тихая пауза", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE),
            CompanionReplyOption("ru_t2_opt_close", "Хватит на сегодня", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM, closesImmediately = true),
        ),
        unknownClarifyOptions = listOf(
            CompanionReplyOption("ru_u_low", "Скорее про усталость", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            CompanionReplyOption("ru_u_mind", "Много мыслей сразу", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
            CompanionReplyOption("ru_u_calm", "Всё спокойно", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            CompanionReplyOption("ru_u_sil", "Оставим без слов", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
        ),
        turn3Closures = listOf(
            // 20 FLOWER closures
            t3("ru_t3_fl_01", CompanionArchetype.FLOWER, "На сегодня достаточно. Завтра можно проверить, стало ли спокойнее.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.BREATHING),
            t3("ru_t3_fl_02", CompanionArchetype.FLOWER, "Хорошо, что получилось остановиться. Пара спокойных вдохов поможет расслабиться.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.BREATHING),
            t3("ru_t3_fl_03", CompanionArchetype.FLOWER, "Заметка сохранена. Завтра вернёмся к этому, если захочется.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_04", CompanionArchetype.FLOWER, "Приятно свериться с собой в спокойный час. Ритмы подскажут настрой на вечер.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_fl_05", CompanionArchetype.FLOWER, "Хороший настрой на остаток дня. Пусть всё складывается мягко и ровно.", CompanionTopicKind.UNEXPECTED_LIFT, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_06", CompanionArchetype.FLOWER, "Ответ не обязательно искать сегодня. Утром обычно виднее.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("ru_t3_fl_07", CompanionArchetype.FLOWER, "Пусть остаток дня пройдёт без спешки. Отдых сейчас важнее дел.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("ru_t3_fl_08", CompanionArchetype.FLOWER, "Тёплая встреча — хорошая опора дня. Завтра спрошу, как держится настрой.", CompanionTopicKind.SOCIAL_WARMTH, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_09", CompanionArchetype.FLOWER, "В усталости нет ничего страшного. Достаточно немного сбавить темп.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_10", CompanionArchetype.FLOWER, "Если день ещё не отпускает, короткое дыхание поможет выровняться.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.BREATHING),
            t3("ru_t3_fl_11", CompanionArchetype.FLOWER, "Всё лишнее лучше отложить до утра. Спокойного продолжения вечера.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.BREATHING),
            t3("ru_t3_fl_12", CompanionArchetype.FLOWER, "Короткая проверка ритма помогает не перегружаться. Можно заглянуть при желании.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_fl_13", CompanionArchetype.FLOWER, "Одно завершённое дело лучше долгого списка. Завтра посмотрим, как продвинулось.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_14", CompanionArchetype.FLOWER, "Хорошей передышки. Эта комната открыта, когда снова захочется заглянуть.", CompanionTopicKind.NEED_SILENCE, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_15", CompanionArchetype.FLOWER, "При желании можно открыть карту дня как спокойную подсказку.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("ru_t3_fl_16", CompanionArchetype.FLOWER, "Хороший и спокойный момент. Удачного продолжения дня.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_17", CompanionArchetype.FLOWER, "Медленный выдох снимает напряжение быстрее долгих разборов.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("ru_t3_fl_18", CompanionArchetype.FLOWER, "Завтра посмотрим, выровнялось ли самочувствие. Пока можно отдохнуть.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.SILENCE),
            t3("ru_t3_fl_19", CompanionArchetype.FLOWER, "Ритмы дня покажут, где лучше поберечь силы.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_fl_20", CompanionArchetype.FLOWER, "Спасибо за пару честных слов. Спокойного вам часа.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            // 20 CRYSTAL closures
            t3("ru_t3_cr_01", CompanionArchetype.CRYSTAL, "Картина понятная. Завтра уточним, сдвинулось ли то, что сегодня ждало.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_cr_02", CompanionArchetype.CRYSTAL, "Достаточно на этот час. Пара спокойных вдохов поможет остыть.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("ru_t3_cr_03", CompanionArchetype.CRYSTAL, "Отметка сохранена. В следующий раз сравним, что поменялось.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_04", CompanionArchetype.CRYSTAL, "Если любопытно, можно свериться с кривой биоритмов.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_cr_05", CompanionArchetype.CRYSTAL, "Решение созреет без лишней спешки. Утром к нему проще вернуться.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("ru_t3_cr_06", CompanionArchetype.CRYSTAL, "Короткая пауза экономит больше сил, чем лишний час суеты.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_07", CompanionArchetype.CRYSTAL, "Непростые слова забываются не сразу. Завтра проверим, стало ли спокойнее.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_08", CompanionArchetype.CRYSTAL, "Всё ясно и ровно. Хорошая точка, чтобы закрыть разговор.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_09", CompanionArchetype.CRYSTAL, "Короткое дыхание быстро возвращает ясность, когда мыслей слишком много.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("ru_t3_cr_10", CompanionArchetype.CRYSTAL, "Полезно отмечать, когда день идёт легче прогноза. Заметка сохранена.", CompanionTopicKind.UNEXPECTED_LIFT, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_cr_11", CompanionArchetype.CRYSTAL, "Не обязательно решать всё сразу. Один простой шаг сейчас важнее.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_12", CompanionArchetype.CRYSTAL, "Хорошая поддержка заметно выравнивает день. Это стоит отметить.", CompanionTopicKind.SOCIAL_WARMTH, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_13", CompanionArchetype.CRYSTAL, "Если хочется свежего взгляда, можно заглянуть в карту дня.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("ru_t3_cr_14", CompanionArchetype.CRYSTAL, "Спад сил просит отдыха, а не самокритики. Берегите себя.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_15", CompanionArchetype.CRYSTAL, "Ровного остатка дня. Ритмы всегда можно открыть, если интересно.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.BIORHYTHMS),
            t3("ru_t3_cr_16", CompanionArchetype.CRYSTAL, "На этом можно остановиться до завтра. Ничего не потеряется.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_17", CompanionArchetype.CRYSTAL, "Когда устаёшь от дел, тишина помогает лучше разборов.", CompanionTopicKind.NEED_SILENCE, CompanionActionHint.BREATHING),
            t3("ru_t3_cr_18", CompanionArchetype.CRYSTAL, "Перепады дня обычно выравниваются к утру. Вернёмся, если будет нужно.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_19", CompanionArchetype.CRYSTAL, "Коротко и точно. Хорошего продолжения дня.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            t3("ru_t3_cr_20", CompanionArchetype.CRYSTAL, "Спокойная точка на сегодня. Завтра продолжим с чистого листа.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.SILENCE),
        ),
    )
}
