package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.EveningEchoVoicePrompt
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.ProfileGender

internal object MyMoonK10gVoiceCopyRu {
    fun voiceTitle(voice: GuidanceVoice): String = when (voice) {
        GuidanceVoice.PRECISE -> "Точный"
        GuidanceVoice.WARM -> "Тёплый"
        GuidanceVoice.FOCUSED -> "Собранный"
    }

    fun voiceDescription(voice: GuidanceVoice): String = when (voice) {
        GuidanceVoice.PRECISE ->
            "Глубокий взгляд без лишних украшений. Показывает точные связи между ритмом Луны, вашими циклами и скрытыми мотивами момента."
        GuidanceVoice.WARM ->
            "Мягкий, дружественный тон без давления. Помогает выдохнуть, принять своё состояние под текущей Луной и выбрать посильный шаг."
        GuidanceVoice.FOCUSED ->
            "Ясный ритм для решений и дел. Отсекает лишний шум, опирается на сильное окно лунного дня и переводит смысл в конкретное действие."
    }

    fun windowTitle(window: IntradayLunarWindow): String = when (window) {
        IntradayLunarWindow.MORNING_VECTOR -> "Утренний вектор"
        IntradayLunarWindow.MIDDAY_CHECKIN -> "Дневная сверка"
        IntradayLunarWindow.EVENING_SHIFT -> "Вечерний переход"
        IntradayLunarWindow.NIGHT_ECHO -> "Ночное эхо"
    }

    fun windowWidgetLine(window: IntradayLunarWindow): String = when (window) {
        IntradayLunarWindow.MORNING_VECTOR -> "Утренний вектор"
        IntradayLunarWindow.MIDDAY_CHECKIN -> "Дневная сверка"
        IntradayLunarWindow.EVENING_SHIFT -> "Вечерний переход"
        IntradayLunarWindow.NIGHT_ECHO -> "Ночное эхо"
    }

    fun heroHook(
        window: IntradayLunarWindow,
        voice: GuidanceVoice,
        gender: ProfileGender,
        phaseIndex: Int,
    ): String {
        val phaseCue = phaseToneRu(phaseIndex)
        return when (voice) {
            GuidanceVoice.PRECISE -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Утро показывает, где ваша интуиция точнее спешки — проверьте главный приоритет до первых диалогов."
                    ProfileGender.MALE -> "$phaseCue Утро задаёт чистый ориентир: отделите ключевую задачу от фонового шума уже в первый час."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Утренний срез: сверьте реальный ресурс с планом дня, прежде чем включаться в суету."
                }
                IntradayLunarWindow.MIDDAY_CHECKIN -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Середина дня: заметьте, какая эмоция управляет темпом, и верните внимание к своему центру."
                    ProfileGender.MALE -> "$phaseCue Дневная сверка: проверьте, где вы держите курс, а где тратите силы на лишнее трение."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Дневная сверка: короткая пауза на 30 секунд покажет, нужно ли скорректировать темп."
                }
                IntradayLunarWindow.EVENING_SHIFT -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Вечер переводит фокус внутрь: отследите, какие разговоры забрали тепло, а какие его вернули."
                    ProfileGender.MALE -> "$phaseCue Вечерний рубеж: зафиксируйте результат дня и закройте рабочие контуры до отдыха."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Вечерний переход: самое время отделить завершённое от того, что спокойно ждёт утра."
                }
                IntradayLunarWindow.NIGHT_ECHO -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Ночная тишина обнажает подлинный фон дня — отпустите чужие ожидания перед сном."
                    ProfileGender.MALE -> "$phaseCue Ночное эхо: снимите внутреннее напряжение и оставьте анализ на ясную утреннюю голову."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Ночное эхо: день завершён, оставьте в мыслях только то, что приносит покой."
                }
            }
            GuidanceVoice.WARM -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Доброе утро: настройтесь на день бережно, прислушиваясь к тонкому отклику тела и сердца."
                    ProfileGender.MALE -> "$phaseCue Спокойное начало дня: дайте себе ясный старт без лишнего давления и суеты."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Мягкое утро: начните с одного посильного шага, не требуя от себя всего сразу."
                }
                IntradayLunarWindow.MIDDAY_CHECKIN -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue В середине дня позвольте себе короткий выдох — ваша чуткость сейчас важнее скорости."
                    ProfileGender.MALE -> "$phaseCue Полдень — хороший момент выровнять дыхание и не тащить на себе чужую спешку."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Дневная передышка: проверьте, комфортно ли вам в текущем темпе, и чуть смягчите нажим."
                }
                IntradayLunarWindow.EVENING_SHIFT -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Вечер приглашает к теплу и заботе о себе — пусть дела уступят место тихому восстановлению."
                    ProfileGender.MALE -> "$phaseCue Вечерний переход: переключитесь с режима задач на живое присутствие и отдых."
                    ProfileGender.UNSPECIFIED -> "$phaseCue К вечеру ритм замедляется: поблагодарите себя за сделанное и выдохните."
                }
                IntradayLunarWindow.NIGHT_ECHO -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Под ночной Луной не нужно ничего доказывать — укройтесь тишиной и берегите сон."
                    ProfileGender.MALE -> "$phaseCue Спокойной ночи: отложите незакрытые вопросы до утра, сейчас время восстановиться."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Ночная пауза: отпустите тревожные мысли и подарите себе тихое завершение дня."
                }
            }
            GuidanceVoice.FOCUSED -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Утренний вектор: соберите интуицию в чёткое решение и сделайте первый главный шаг."
                    ProfileGender.MALE -> "$phaseCue Утренний вектор: определите одну опорную задачу и войдите в неё без раскачки."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Утренний вектор: выберите ключевой фокус на ближайшие два часа и уберите всё лишнее."
                }
                IntradayLunarWindow.MIDDAY_CHECKIN -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Дневная сверка: удержите границы внимания и доведите начатое до ясной точки."
                    ProfileGender.MALE -> "$phaseCue Дневная сверка: отсеките второстепенное, проверьте сроки и закрепите прогресс."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Дневная сверка: что сейчас даёт максимальный эффект? Направьте энергию именно туда."
                }
                IntradayLunarWindow.EVENING_SHIFT -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Вечерний переход: подведите черту под делами и переключите внимание на личное пространство."
                    ProfileGender.MALE -> "$phaseCue Вечерний переход: зафиксируйте итоги дня и чётко закройте рабочий контур."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Вечерний переход: завершите последний цикл дня и освободите вечер для восстановления."
                }
                IntradayLunarWindow.NIGHT_ECHO -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Ночное эхо: наведите тихий порядок в мыслях, чтобы завтра проснуться с ясным компасом."
                    ProfileGender.MALE -> "$phaseCue Ночное эхо: выключите информационный шум — качественный сон сейчас работает на завтрашний результат."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Ночное эхо: отметьте одну главную мысль дня и закройте экран."
                }
            }
        }
    }

    fun breathingCardInvitation(voice: GuidanceVoice, gender: ProfileGender): String = when (voice) {
        GuidanceVoice.PRECISE -> when (gender) {
            ProfileGender.FEMALE -> "Выровняйте нервную систему за минуту — тактильный ритм вернёт ясную интуицию."
            ProfileGender.MALE -> "Короткая перезагрузка фокуса через дыхание без экрана и лишних слов."
            ProfileGender.UNSPECIFIED -> "Минутный тактильный цикл: снимите фоновое напряжение и верните точность внимания."
        }
        GuidanceVoice.WARM -> when (gender) {
            ProfileGender.FEMALE -> "Закройте глаза и позвольте мягкой вибрации бережно убаюкать внутреннюю спешку."
            ProfileGender.MALE -> "Небольшая пауза для тела: спокойный вдох и длинный выдох снимут груз дня."
            ProfileGender.UNSPECIFIED -> "Тихая минута заботы о себе — следуйте за мягким тактильным импульсом."
        }
        GuidanceVoice.FOCUSED -> when (gender) {
            ProfileGender.FEMALE -> "Соберите внутренний ритм за 60 секунд и вернитесь в момент с ясной опорой."
            ProfileGender.MALE -> "Быстрая калибровка состояния: ровный цикл дыхания стабилизирует решения."
            ProfileGender.UNSPECIFIED -> "Четыре цикла дыхания, чтобы отсечь шум и вернуть чёткий ритм."
        }
    }

    fun eveningEchoPromptText(prompt: EveningEchoVoicePrompt): String {
        val stateTail = if (prompt.calibrationState != null) " Сверьте это ощущение со своей дневной настройкой." else ""
        val base = when (prompt.voice) {
            GuidanceVoice.PRECISE -> when (prompt.gender) {
                ProfileGender.FEMALE -> "Что сегодня по-настоящему откликнулось интуиции, а где вы действовали по инерции?"
                ProfileGender.MALE -> "Какое решение дня дало реальную ясность, а где вы зря потратили ресурс?"
                ProfileGender.UNSPECIFIED -> "В какой момент дня ваш внутренний ритм совпал с происходящим точнее всего?"
            }
            GuidanceVoice.WARM -> when (prompt.gender) {
                ProfileGender.FEMALE -> "За что хочется бережно поблагодарить себя сегодня — даже если шаг был совсем тихим?"
                ProfileGender.MALE -> "Что помогло сегодня сохранить опору и не перегореть под нагрузкой?"
                ProfileGender.UNSPECIFIED -> "Какая деталь этого дня подарила вам чувство тепла или спокойного выдоха?"
            }
            GuidanceVoice.FOCUSED -> when (prompt.gender) {
                ProfileGender.FEMALE -> "Какой главный вывод вы забираете в завтрашнее утро, не перегружая себя лишним?"
                ProfileGender.MALE -> "Что сработало лучше всего сегодня и что стоит закрепить завтра с утра?"
                ProfileGender.UNSPECIFIED -> "Назовите один итог дня и одно дело, которое спокойно отпускаете на сегодня."
            }
        }
        return "$base$stateTail"
    }

    fun dailyImpulseText(
        voice: GuidanceVoice,
        window: IntradayLunarWindow,
        phaseIndex: Int,
        pureAstronomy: Boolean,
        gender: ProfileGender,
    ): String {
        if (pureAstronomy) {
            return when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> "${phaseToneRu(phaseIndex)} Хорошее окно для старта: выберите один приоритет и проверьте освещённость Луны."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "${phaseToneRu(phaseIndex)} Дневная точка контроля: короткая пауза помогает удержать ровный когнитивный ритм."
                IntradayLunarWindow.EVENING_SHIFT -> "${phaseToneRu(phaseIndex)} Вечерний переход: снижайте зрительную нагрузку и выходите взглянуть на лунный диск."
                IntradayLunarWindow.NIGHT_ECHO -> "${phaseToneRu(phaseIndex)} Ночное окно: завершите дела и оставьте нервной системе время на восстановление."
            }
        }
        return heroHook(window, voice, gender, phaseIndex)
    }

    private fun phaseToneRu(phaseIndex: Int): String = when (phaseIndex.mod(8)) {
        0 -> "Новолуние задаёт чистый лист."
        1 -> "Растущий серп поддерживает первые шаги."
        2 -> "Первая четверть проверяет намерение делом."
        3 -> "Растущая Луна усиливает накопленный импульс."
        4 -> "Полнолуние высвечивает главное без полутонов."
        5 -> "Убывающая Луна помогает отсеять лишнее."
        6 -> "Последняя четверть возвращает к внутренним границам."
        else -> "Старый серп зовёт к тишине и завершению."
    }
}
