package app.lunarium.ui.i18n

import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.domain.copy.ToneRegister

/**
 * Tagged "My Moon" whispers: 48 lines per language, 8 per [LifeAxis]. Per axis, slots 0..5 cover
 * the six speech forms and are phase-neutral (`cluster == ANY_BAND`); slots 6..7 speak to the
 * distance between the birth Moon and today's sky (`cluster` = band 0 far, 1 midway, 2 close).
 * Ids are shared by RU and EN, so anti-repeat history survives a language switch.
 */
internal object MyMoonDailyWhisperPools {
    const val ANY_BAND = 3
    private const val PER_AXIS = 8
    private val FORMS = listOf(
        CopySpeechForm.OBSERVATION, CopySpeechForm.QUESTION, CopySpeechForm.MICRO_ACTION,
        CopySpeechForm.ANTI_ADVICE, CopySpeechForm.CONCRETE_IMAGE, CopySpeechForm.CONTRAST,
        CopySpeechForm.OBSERVATION, CopySpeechForm.CONTRAST,
    )

    /** Bands of the two phase-aware slots, per axis (every band gets four lines). */
    private val BAND_SLOTS = listOf(0 to 1, 1 to 2, 2 to 0, 0 to 1, 1 to 2, 2 to 0)

    fun linesFor(lang: AppLanguage): List<TaggedCopyLine> = if (lang == AppLanguage.RU) RU else EN

    private fun build(texts: List<String>): List<TaggedCopyLine> {
        require(texts.size == PER_AXIS * LifeAxis.entries.size) { "Expected 48 whispers, got ${texts.size}" }
        return texts.mapIndexed { i, text ->
            val axisIndex = i / PER_AXIS
            val slot = i % PER_AXIS
            TaggedCopyLine(
                id = "wh_" + i.toString().padStart(2, '0'),
                text = text,
                form = FORMS[slot],
                axis = LifeAxis.entries[axisIndex],
                tone = ToneRegister.entries[(axisIndex + slot) % ToneRegister.entries.size],
                cluster = when (slot) {
                    6 -> BAND_SLOTS[axisIndex].first
                    7 -> BAND_SLOTS[axisIndex].second
                    else -> ANY_BAND
                },
            )
        }
    }

    private val EN = build(
        listOf(
            // WORK_FOCUS
            "One task has been quietly asking for you all week. Today it may finally get a straight answer.",
            "Which single thing, finished today, would make everything else lighter?",
            "Pick the smallest visible piece of your main task and do it before opening anything else.",
            "Do not reorganize the list again. The list is fine; its first line is simply not done.",
            "A desk half cleared, one lamp on. That is already enough room to begin.",
            "Busy is loud and finished is quiet. Today, aim for the quiet one.",
            "Today's Moon is far from your birth phase. Your usual order of work may bend, so let it.",
            "Your birth Moon and today's sky meet halfway: not a day for sprinting, not a day for stalling.",
            // BODY_RHYTHM
            "Your body keeps a quieter schedule than your calendar. Today it is worth checking one against the other.",
            "When did you last eat, drink water, or stand up without being reminded?",
            "Stand up, loosen your shoulders, and take five slow breaths before the next message.",
            "Do not push through tiredness on credit. It collects interest by evening.",
            "A tide halfway in, neither full nor out. Move at the pace of wading, not running.",
            "A fast mind and a slow body disagree about the day. Let the body set the pace.",
            "Today's sky sits midway from your birth Moon, so your energy should run even. Spend it evenly.",
            "Today's Moon mirrors your birth phase, and the body usually notices. Rest comes easily, and so does effort.",
            // BONDS_WARMTH
            "Warmth is usually smaller than we plan: a message, a shared cup, a name said kindly.",
            "Who would be glad to hear from you today, with no reason attached?",
            "Send one unprompted line to someone you have been meaning to reach.",
            "Do not rehearse the perfect words. A plain sentence sent today warms more than a polished one sent later.",
            "Two lamps in two windows, close enough to see each other. Company today needs no occasion.",
            "A grand gesture is easy to admire and hard to repeat; a small one can be repeated daily.",
            "Today's sky echoes your birth Moon, and conversations tend to land softly. Say what you mean.",
            "Your birth Moon and today's sky stand far apart, like neighbors on different schedules. Patience beats persuasion.",
            // BOUNDARIES_SILENCE
            "Not every request deserves a reply today. Some are only asking whether you are available.",
            "Which obligation would you decline today if declining were easy?",
            "Turn off notifications for one hour and notice what you do with the quiet.",
            "Do not explain a no at length. A short, kind refusal is complete as it stands.",
            "A door left ajar: some of the world comes in, most of it stays in the hall.",
            "Availability is not the same as generosity. Today, notice which one you are offering.",
            "Today's sky is far from your birth Moon, and the world may sound louder than usual. Keep one quiet corner.",
            "Halfway between your phases, the day is neither crowded nor empty. Set its edges yourself.",
            // ORDER_CLOSURE
            "One unfinished thing is costing more attention than finishing it would. Today it is worth doing the sum.",
            "What would feel lighter by tonight if you simply marked it done or let it go?",
            "Close one open loop today: reply, file, cancel, or write the last line.",
            "Do not start something new to avoid ending something old.",
            "A drawer half sorted, the label already written. One more pass and it closes cleanly.",
            "Starting is loud and finishing is quiet. Most of the relief lives in the quiet part.",
            "Your birth Moon and today's sky are midway apart: a day for sorting, not for finishing everything.",
            "Today's Moon is close to your own, so endings feel familiar rather than final. What you close now tends to stay closed.",
            // PERSPECTIVE_TIME
            "A problem that looks large from inside the hour often looks ordinary from next month.",
            "A year from now, will today read as a chapter heading or a footnote?",
            "Write one sentence about what you want from today and keep it where you can see it.",
            "Do not judge the whole season by one gray evening.",
            "Halfway up a staircase you can see both floors. Today offers a view like that.",
            "Up close, the day is a list; from further off, it is a shape. Look at both.",
            "Today's Moon is nearly the one you were born under: a good day to notice how much has changed since.",
            "Far from your birth phase, today's Moon shows your habits from the outside. Distance is useful.",
        ),
    )

    private val RU = build(
        listOf(
            // WORK_FOCUS
            "Одно дело всю неделю тихо ждёт вас. Сегодня оно может наконец получить прямой ответ.",
            "Что одно, завершённое сегодня, облегчит всё остальное?",
            "Возьмите самый маленький видимый кусок главной задачи и сделайте его раньше, чем откроете что-то ещё.",
            "Не перестраивайте список заново. Список в порядке; просто его первая строка ещё не выполнена.",
            "Стол разобран наполовину, горит одна лампа. Места для начала уже достаточно.",
            "Занятость звучит громко, завершённость — тихо. Сегодня стремитесь к тихой.",
            "Сегодняшняя Луна далека от вашей фазы рождения. Привычный порядок работы может уступить; позвольте ему.",
            "Ваша Луна рождения и сегодняшнее небо сошлись на полпути: день не для рывков и не для простоя.",
            // BODY_RHYTHM
            "Тело живёт по более тихому расписанию, чем календарь. Сегодня стоит сверить одно с другим.",
            "Когда вы в последний раз ели, пили воду или вставали, не дожидаясь напоминания?",
            "Встаньте, расслабьте плечи и сделайте пять медленных вдохов, прежде чем ответить на следующее сообщение.",
            "Не тяните усталость в долг. К вечеру она вернётся с процентами.",
            "Прилив на полпути: ещё не полный и уже не отлив. Двигайтесь шагом по воде, а не бегом.",
            "Быстрый ум и медленное тело спорят о дне. Пусть темп задаёт тело.",
            "Сегодняшнее небо на середине пути от вашей Луны рождения, энергия должна идти ровно. Расходуйте её ровно.",
            "Сегодняшняя Луна повторяет вашу фазу рождения, и тело обычно это замечает. Отдых и усилие даются легко.",
            // BONDS_WARMTH
            "Тепло обычно меньше, чем мы планируем: сообщение, общая чашка, имя, произнесённое мягко.",
            "Кто был бы рад услышать вас сегодня без всякого повода?",
            "Отправьте одну строчку тому, кому давно собирались написать.",
            "Не репетируйте идеальные слова. Простая фраза, сказанная сегодня, согревает больше отшлифованной, сказанной потом.",
            "Две лампы в двух окнах, достаточно близко, чтобы видеть друг друга. Для общения сегодня не нужен повод.",
            "Широким жестом легко восхищаться, но трудно его повторять; малый можно повторять каждый день.",
            "Небо сегодня откликается вашей Луне рождения, и разговоры ложатся мягко. Говорите то, что имеете в виду.",
            "Ваша Луна рождения и сегодняшнее небо далеки друг от друга, как соседи с разным распорядком. Терпение помогает лучше уговоров.",
            // BOUNDARIES_SILENCE
            "Не каждый запрос заслуживает ответа сегодня. Иные лишь проверяют, доступны ли вы.",
            "От какого обязательства вы отказались бы сегодня, если бы отказ давался легко?",
            "Отключите уведомления на час и заметьте, что вы делаете с тишиной.",
            "Не объясняйте отказ подробно. Короткое доброжелательное «нет» самодостаточно.",
            "Дверь приоткрыта: часть мира входит, большая часть остаётся в коридоре.",
            "Доступность и щедрость — не одно и то же. Сегодня заметьте, что именно вы предлагаете.",
            "Небо сегодня далеко от вашей Луны рождения, и мир может звучать громче обычного. Сохраните один тихий угол.",
            "На полпути между вашими фазами день не переполнен и не пуст. Границы его задаёте вы.",
            // ORDER_CLOSURE
            "Одно незавершённое дело отнимает больше внимания, чем отняло бы его завершение. Сегодня стоит посчитать.",
            "Что станет легче к вечеру, если просто отметить это сделанным или отпустить?",
            "Закройте сегодня одну открытую петлю: ответьте, подшейте, отмените или допишите последнюю строку.",
            "Не начинайте новое, чтобы не заканчивать старое.",
            "Ящик разобран наполовину, ярлык уже подписан. Ещё один проход, и он закроется чисто.",
            "Начало звучит громко, окончание — тихо. Большая часть облегчения живёт в тихой части.",
            "Ваша Луна рождения и сегодняшнее небо на полпути друг к другу: день для разбора, а не для завершения всего.",
            "Сегодняшняя Луна близка к вашей, и завершения кажутся знакомыми, а не окончательными. Закрытое сейчас обычно остаётся закрытым.",
            // PERSPECTIVE_TIME
            "Задача, которая изнутри часа кажется огромной, из следующего месяца выглядит обычной.",
            "Как сегодняшний день будет читаться через год: заголовком главы или сноской?",
            "Напишите одно предложение о том, чего вы хотите от сегодняшнего дня, и оставьте его на виду.",
            "Не судите о целом сезоне по одному серому вечеру.",
            "На полпути лестницы видны оба этажа. Сегодняшний день даёт такой вид.",
            "Вблизи день — это список, издали — форма. Посмотрите и так, и так.",
            "Сегодня Луна почти та, под которой вы родились: хороший день заметить, сколько изменилось с тех пор.",
            "Вдали от вашей фазы рождения сегодняшняя Луна показывает привычки со стороны. Расстояние полезно.",
        ),
    )
}
