package app.lunarium.domain.companion

import app.lunarium.domain.companion.memory.ClosenessTier
import app.lunarium.domain.companion.memory.LearnedTraitKey

/**
 * Calm, grounded Russian Ask pool (21 distinct questions + FLOWER/CRYSTAL answers).
 * Strictly lowercase polite «вы», gender-neutral, zero ellipses/digits/%, zero AI-therapist clichés.
 */
object CompanionAskPoolRu {
    fun label(q: CompanionAskQuestion): String = when (q) {
        CompanionAskQuestion.HOW_ARE_YOU -> "Как дела сейчас?"
        CompanionAskQuestion.WHAT_TO_LEAN_ON -> "На что опереться сегодня?"
        CompanionAskQuestion.WHAT_YOU_NOTICED -> "Что удалось обо мне заметить?"
        CompanionAskQuestion.HOW_IS_TONIGHT -> "Каким ощущается этот час?"
        CompanionAskQuestion.BEST_FIRST_STEP -> "С чего проще начать?"
        CompanionAskQuestion.WHAT_TO_SKIP -> "Что сегодня можно отложить?"
        CompanionAskQuestion.HOW_TO_REST -> "Как лучше передохнуть?"
        CompanionAskQuestion.IS_IT_A_FAST_DAY -> "Спешить ли сегодня?"
        CompanionAskQuestion.WHY_SO_TIRED -> "Почему сил сегодня меньше?"
        CompanionAskQuestion.WHAT_HELPS_CLEAR_HEAD -> "Как освежить голову?"
        CompanionAskQuestion.WHAT_ABOUT_MOON -> "Что сейчас с луной?"
        CompanionAskQuestion.WHAT_DO_RHYTHMS_SAY -> "Что говорят ритмы дня?"
        CompanionAskQuestion.WHEN_TO_PAUSE -> "Когда удобнее сделать паузу?"
        CompanionAskQuestion.HOW_TO_CLOSE_DAY -> "Как спокойно закончить день?"
        CompanionAskQuestion.WHAT_WENT_WELL -> "Что стоит отметить хорошего?"
        CompanionAskQuestion.NEED_QUIET_OR_ACTION -> "Лучше действовать или отдыхать?"
        CompanionAskQuestion.HOW_TO_HANDLE_NOISE -> "Как не устать от суеты?"
        CompanionAskQuestion.MORNING_OR_EVENING -> "Когда обычно легче думается?"
        CompanionAskQuestion.ANY_SIGN_TODAY -> "Есть ли тихий знак на сегодня?"
        CompanionAskQuestion.MOON_MOOD_NOTE -> "Какой след даёт эта фаза?"
        CompanionAskQuestion.ONE_SIMPLE_REMINDER -> "Какая мысль пригодится сегодня?"
    }

    fun bridgeLabel(t: CompanionBridgeTarget): String = when (t) {
        CompanionBridgeTarget.MY_MOON -> "Моя Луна"
        CompanionBridgeTarget.SKY -> "Луна на небе"
        CompanionBridgeTarget.BIORHYTHMS -> "Ритмы дня"
        CompanionBridgeTarget.TAROT -> "Карта дня"
    }

    fun bridgePrompt(t: CompanionBridgeTarget): String = when (t) {
        CompanionBridgeTarget.MY_MOON -> "Хотите посмотреть, что сегодня показывает «Моя Луна»?"
        CompanionBridgeTarget.SKY -> "Хотите посмотреть, как сейчас выглядит луна на небе?"
        CompanionBridgeTarget.BIORHYTHMS -> "Хотите заглянуть в ваши ритмы на сегодня?"
        CompanionBridgeTarget.TAROT -> "Хотите открыть карту дня как спокойный ориентир?"
    }

    fun answer(
        q: CompanionAskQuestion,
        snapshot: Wave8RoomSnapshot,
        forecastTense: Boolean,
        isFullMoon: Boolean,
        allowMystic: Boolean,
    ): String {
        val fl = snapshot.coreState.archetype == CompanionArchetype.FLOWER
        val warm = snapshot.microState.warmthAfterglowActive
        val close = snapshot.closenessTier == ClosenessTier.CLOSE_PRESENCE
        val support = snapshot.activeTraits.firstOrNull { it.traitKey == LearnedTraitKey.HARD_DAY_SUPPORT }?.traitValue
        val peak = snapshot.activeTraits.firstOrNull { it.traitKey == LearnedTraitKey.PEAK_CLARITY_WINDOW }?.traitValue
        return when (q) {
            CompanionAskQuestion.HOW_ARE_YOU -> howAreYou(fl, warm, isFullMoon, forecastTense, close)
            CompanionAskQuestion.WHAT_TO_LEAN_ON -> whatToLeanOn(fl, support, forecastTense, isFullMoon, allowMystic)
            CompanionAskQuestion.WHAT_YOU_NOTICED -> whatNoticed(fl, snapshot)
            CompanionAskQuestion.HOW_IS_TONIGHT -> when {
                isFullMoon -> if (fl) "Светло и спокойно. В полнолуние вечер обычно кажется чуть шире." else "Ясный и ровный час. Хорошо виден общий ход дня."
                forecastTense -> if (fl) "Час просит бережного темпа и пары спокойных минут без дел." else "Нагрузка выше обычной. Полезнее не брать лишнее."
                else -> if (fl) "Мягкое и простое время, без спешки и лишних требований." else "Ровный час. Удобно спокойно подвести короткий итог."
            }
            CompanionAskQuestion.BEST_FIRST_STEP -> if (fl) {
                if (forecastTense) "Начните с самого лёгкого дела на пару минут, потом оцените силы." else "Начните с того, что не вызывает сопротивления."
            } else {
                if (forecastTense) "Выберите один короткий шаг и уберите остальное из поля зрения." else "Возьмите одно понятное дело и доведите его до конца."
            }
            CompanionAskQuestion.WHAT_TO_SKIP -> if (fl) {
                "Всё, что не горит до завтра. Хороший отдых важнее длинного списка."
            } else {
                "Второстепенные мелочи и споры, которые не меняют сути дела."
            }
            CompanionAskQuestion.HOW_TO_REST -> when (support) {
                "silence_first" -> "Поможет тишина без экрана и пара спокойных минут наедине с собой."
                "grounding_steps" -> "Хорошо переключает короткая прогулка или одно простое домашнее дело."
                else -> if (fl) "Смените обстановку на несколько минут, выпейте воды и выдохните." else "Отойдите от экранов на десять минут и дайте глазам отдохнуть."
            }
            CompanionAskQuestion.IS_IT_A_FAST_DAY -> if (forecastTense) {
                "Нет, сегодня лучше идти медленнее обычного и чаще делать передышки."
            } else if (fl) {
                "Можно идти в ровном темпе, но оставлять место для коротких пауз."
            } else {
                "Средний темп сработает лучше рывков. Спокойная мера даёт больше результата."
            }
            CompanionAskQuestion.WHY_SO_TIRED -> if (fl) {
                "Усталость редко приходит от одной причины. Обычно она копится из мелкой спешки и нехватки пауз."
            } else {
                "Чаще всего силы уходят на переключения и лишнее напряжение, а не на сами дела."
            }
            CompanionAskQuestion.WHAT_HELPS_CLEAR_HEAD -> if (fl) {
                "Свежий воздух, немного воды и несколько медленных выдохов быстро возвращают ясность."
            } else {
                "Короткий список из двух пунктов и пять минут тишины хорошо наводят порядок."
            }
            CompanionAskQuestion.WHAT_ABOUT_MOON -> if (isFullMoon) {
                if (fl) "Сегодня полнолуние: диск освещён целиком и ярко виден на чистом небе." else "Полнолуние: максимум освещённости диска, хорошая точка для сравнения дней."
            } else {
                if (fl) "Луна сейчас меняет фазу неспешно. В разделе «Луна на небе» видно точную картину." else "Фаза меняется плавно. Актуальный вид диска доступен в разделе неба."
            }
            CompanionAskQuestion.WHAT_DO_RHYTHMS_SAY -> if (forecastTense) {
                "Сегодня циклы подсказывают беречь силы и не перегружать вечер."
            } else {
                "Ритмы идут достаточно ровно. Удобно спокойно держать привычный темп."
            }
            CompanionAskQuestion.WHEN_TO_PAUSE -> if (fl) {
                "Сразу, как только почувствуете, что дышите поверхностно или всё начинает раздражать."
            } else {
                "До того, как усталость станет заметной. Короткий перерыв в середине дня экономит силы."
            }
            CompanionAskQuestion.HOW_TO_CLOSE_DAY -> if (fl) {
                "Отложите рабочие дела, проветрите комнату и отметьте одну хорошую мелочь дня."
            } else {
                "Коротко запишите, что осталось на завтра, и больше не возвращайтесь к этому вечером."
            }
            CompanionAskQuestion.WHAT_WENT_WELL -> if (fl) {
                "Даже одна спокойная минута или вовремя сделанный перерыв уже хороший итог."
            } else {
                "Любое завершённое дело и сохранение спокойного темпа заслуживают короткой отметки."
            }
            CompanionAskQuestion.NEED_QUIET_OR_ACTION -> if (forecastTense) {
                "Сегодня полезнее сначала отдохнуть, а потом решать, нужно ли действовать."
            } else if (fl) {
                "Если есть силы, сделайте один шаг; если нет, спокойный отдых будет точнее."
            } else {
                "Сверьтесь с запасом сил: при ровном настрое можно действовать, при спаде — беречь себя."
            }
            CompanionAskQuestion.HOW_TO_HANDLE_NOISE -> if (fl) {
                "Разделите день на короткие отрезки и откладывайте всё, что не требует ответа прямо сейчас."
            } else {
                "Уберите лишние уведомления на час и делайте по одной вещи за раз."
            }
            CompanionAskQuestion.MORNING_OR_EVENING -> when (peak) {
                CompanionDayWindow.MORNING.key -> "По заметкам, вам чаще всего яснее всего думается утром."
                CompanionDayWindow.DAY.key -> "По прошлым отметкам, самые ясные часы у вас приходятся на день."
                CompanionDayWindow.EVENING.key -> "По наблюдениям, вам обычно легче думается к вечеру."
                CompanionDayWindow.MIDNIGHT.key -> "По прошлым записям, тише и яснее всего вам бывает поздно ночью."
                else -> "Пока наблюдений немного. Со временем станет виднее, какой час для вас самый ясный."
            }
            CompanionAskQuestion.ANY_SIGN_TODAY -> if (fl) {
                "Хороший знак дня — тихое ощущение, что никуда не нужно бежать."
            } else {
                "Если присмотреться, простая случайность часто подсказывает, где стоит замедлиться."
            }
            CompanionAskQuestion.MOON_MOOD_NOTE -> if (isFullMoon) {
                "В полнолуние проще заметить то, что давно просит завершения или отдыха."
            } else {
                "Каждая фаза по-своему подсвечивает привычки. Удобно просто наблюдать без ожиданий."
            }
            CompanionAskQuestion.ONE_SIMPLE_REMINDER -> if (fl) {
                "Не обязательно делать всё идеально. Достаточно бережного и посильного шага."
            } else {
                "Спокойная последовательность работает надёжнее любого рывка."
            }
        }
    }

    private fun howAreYou(fl: Boolean, warm: Boolean, full: Boolean, tense: Boolean, close: Boolean): String =
        if (fl) {
            when {
                warm -> "Всё тепло и спокойно. Недавнее участие ещё согревает."
                full -> "Светло и тихо. В полнолуние вечер ощущается особенно мягко."
                tense -> "Ровно и без спешки. В непростой день полезно просто сбавить темп."
                close -> "Уютно и спокойно. Хорошо, когда ритм уже знаком."
                else -> "Всё ровно. Спокойно прислушиваюсь к сегодняшнему дню."
            }
        } else {
            when {
                warm -> "Ясно и мягко. Ваше недавнее тепло заметно выровняло день."
                full -> "Спокойно и чисто. В полнолуние свет ложится ровно."
                tense -> "Спокойно и собрано. В плотный день помогает простая тишина."
                close -> "Ясно и ровно. Приятно видеть знакомый порядок."
                else -> "Тихо и понятно. Хорошая пауза без лишней спешки."
            }
        }

    private fun whatToLeanOn(fl: Boolean, support: String?, tense: Boolean, full: Boolean, allowMystic: Boolean): String {
        if (tense) {
            return when (support) {
                "silence_first" -> "Опирайтесь на тишину. Сначала короткая пауза, потом всё остальное."
                "grounding_steps" -> "Опирайтесь на одно посильное дело. Остальное подождёт утра."
                else -> if (fl) "Берегите силы и мягкий темп. Сегодня отдых важнее скорости." else "Опирайтесь на порядок и короткие паузы. Лишнее можно отложить."
            }
        }
        if (full && allowMystic) {
            return if (fl) "Опирайтесь на спокойную ясность. В полнолуние проще понять, что важно." else "Опирайтесь на трезвый взгляд. Сейчас хорошо видно, что просит отдыха."
        }
        return if (fl) "Опирайтесь на простые приятные мелочи дня и свой темп." else "Опирайтесь на спокойный ритм и один ясный шаг."
    }

    private fun whatNoticed(fl: Boolean, snapshot: Wave8RoomSnapshot): String {
        val topTrait = snapshot.activeTraits.firstOrNull()
        if (topTrait != null) {
            val valLbl = CompanionTraitsCopy.traitValueLabel(topTrait.traitKey, topTrait.traitValue, true)
            val core = "По заметкам, вам ближе такое: $valLbl."
            return if (core.length <= CompanionAskEngine.MAX_ANSWER_CHARS) core else valLbl
        }
        return if (snapshot.recentEpisodes.isNotEmpty()) {
            if (fl) "Видно, как вы периодически останавливаетесь и сверяетесь с собой. Скоро появятся первые выводы."
            else "Недавние дни уже сохранены. Когда их станет больше, наблюдения оформятся точнее."
        } else {
            if (fl) "Знакомство только началось. Постепенно здесь соберутся точные наблюдения."
            else "Наблюдений пока немного. Со временем здесь появятся повторяющиеся закономерности."
        }
    }
}
