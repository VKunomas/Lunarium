package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationGuidanceModel
import app.lunarium.domain.astronomy.CalibrationHorizon
import app.lunarium.domain.astronomy.CalibrationNeedTag
import app.lunarium.domain.astronomy.CalibrationPressureTag
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.CycleStateAlignment
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.ProfileGender

internal object MyMoonK10gCalibrationCopyRu {
    fun stateLabel(tag: CalibrationStateTag): String = when (tag) {
        CalibrationStateTag.ENERGIZED -> "На подъёме"
        CalibrationStateTag.STEADY -> "Ровно"
        CalibrationStateTag.LOW_ENERGY -> "Мало сил"
        CalibrationStateTag.STUCK -> "В ступоре / Откладываю"
        CalibrationStateTag.ANXIOUS -> "Тревожно / Шумно"
        CalibrationStateTag.CONFLICT -> "Конфликт / Обида"
        CalibrationStateTag.UNCERTAIN -> "Нет ясности"
    }

    fun aimLabel(tag: CalibrationAimTag): String = when (tag) {
        CalibrationAimTag.MOVE_WORK -> "Сдвинуть дела"
        CalibrationAimTag.KEY_CONVERSATION -> "Важный разговор"
        CalibrationAimTag.DECIDE -> "Принять решение"
        CalibrationAimTag.CONFLICT_BOUNDARIES -> "Границы и спор"
        CalibrationAimTag.RECOVER -> "Восстановиться"
        CalibrationAimTag.GENTLE_PACE -> "Бережный ритм"
    }

    fun sliderLabels(): Triple<String, String, String> =
        Triple("Телесный ресурс", "Ясность ума", "Эмоц. опора")

    fun pressureLabel(tag: CalibrationPressureTag): String = when (tag) {
        CalibrationPressureTag.POOR_SLEEP -> "Плохой сон"
        CalibrationPressureTag.TASK_OVERLOAD -> "Перегруз задачами"
        CalibrationPressureTag.STAGNATION -> "Застой"
        CalibrationPressureTag.UNCERTAINTY -> "Неопределённость"
        CalibrationPressureTag.CONFLICT_HURT -> "Боль от спора"
        CalibrationPressureTag.INNER_CRITIC -> "Внутренний критик"
        CalibrationPressureTag.PLAN_DISRUPTION -> "Срыв планов"
        CalibrationPressureTag.QUIET_DEPTH -> "Тихая глубина"
    }

    fun needLabel(tag: CalibrationNeedTag): String = when (tag) {
        CalibrationNeedTag.CLARITY_STRUCTURE -> "Ясность и структура"
        CalibrationNeedTag.SILENCE_BOUNDARIES -> "Тишина и границы"
        CalibrationNeedTag.WARMTH_ANCHOR -> "Тёплая опора"
        CalibrationNeedTag.DECISIVE_STEP -> "Решительный шаг"
        CalibrationNeedTag.REGAIN_CONTROL -> "Вернуть контроль"
        CalibrationNeedTag.RELEASE_EXCESS -> "Сбросить лишнее"
    }

    fun horizonLabel(horizon: CalibrationHorizon): String = when (horizon) {
        CalibrationHorizon.NEXT_2_HOURS -> "Ближайшие 2 часа"
        CalibrationHorizon.REST_OF_DAY -> "До конца дня"
    }

    fun guidanceResonance(model: CalibrationGuidanceModel): String {
        val core = when (model.alignment) {
            CycleStateAlignment.HARMONY -> when (model.voice) {
                GuidanceVoice.PRECISE -> "Ваше состояние и лунная кривая идут в фазе без скрытого сопротивления."
                GuidanceVoice.WARM -> "Сейчас внутри есть мягкое согласие с ритмом Луны — можно опираться на себя."
                GuidanceVoice.FOCUSED -> "Ресурс и цикл дня совпадают: окно открыто для прямой работы без лишней раскачки."
            }
            CycleStateAlignment.PEAK_VS_FATIGUE -> when (model.voice) {
                GuidanceVoice.PRECISE -> "Индекс дня высокий, но тело сигналит усталостью — внешний пик не равен запасу прочности."
                GuidanceVoice.WARM -> "День обещает многое, но сейчас важнее беречь себя, чем гнаться за чужой высокой планкой."
                GuidanceVoice.FOCUSED -> "Сильный лунный фон при просевшем ресурсе: используйте пик точечно, а не на износ."
            }
            CycleStateAlignment.EBB_VALIDATED -> when (model.voice) {
                GuidanceVoice.PRECISE -> "Спад сил совпадает с естественным отливом цикла — это нормальная пауза, а не сбой."
                GuidanceVoice.WARM -> "Усталость сегодня абсолютно оправдана: Луна и биоритмы поддерживают тихий щадящий режим."
                GuidanceVoice.FOCUSED -> "Экономичный цикл дня: снимите второстепенные обязательства и сохраните ядро энергии."
            }
            CycleStateAlignment.FRICTION_STAGNATION -> when (model.voice) {
                GuidanceVoice.PRECISE -> "Внутреннее торможение связано не с ленью, а с трением между масштабом цели и текущим тонусом."
                GuidanceVoice.WARM -> "Ступор часто возникает, когда хочется сделать идеально сразу; дайте себе право на крошечный шаг."
                GuidanceVoice.FOCUSED -> "Застой пробивается не давлением, а сужением задачи до одного 10-минутного действия."
            }
            CycleStateAlignment.FRICTION_CONFLICT -> when (model.voice) {
                GuidanceVoice.PRECISE -> "Эмоциональный заряд обострён: в словах сейчас больше отклика на старую боль, чем на суть спора."
                GuidanceVoice.WARM -> "После напряжения особенно нужна внутренняя опора — не требуйте от себя холодной безупречности."
                GuidanceVoice.FOCUSED -> "Высокое трение в контактах: отделите факты и личные границы от эмоционального шлейфа."
            }
            CycleStateAlignment.ANXIOUS_OVERDRIVE -> when (model.voice) {
                GuidanceVoice.PRECISE -> "Тревожный шум разгоняет мысли быстрее реальной угрозы — фокус дробится на десятки сценариев."
                GuidanceVoice.WARM -> "Когда внутри шумно, самое доброе решение — замедлить темп и вернуть внимание в тело."
                GuidanceVoice.FOCUSED -> "Перегруз внимания: остановите поток входящих задач и верните управление одному простому шагу."
            }
        }
        val genderTail = when (model.gender) {
            ProfileGender.FEMALE -> " Прислушайтесь к тонкому ощущению комфорта в контактах."
            ProfileGender.MALE -> " Держите внутренний компас на фактах и ясном ритме."
            ProfileGender.UNSPECIFIED -> ""
        }
        val pressureTail = model.snapshot.pressureTags.firstOrNull()?.let { " Фактор давления: ${pressureLabel(it).lowercase()}." }.orEmpty()
        return "$core$genderTail$pressureTail"
    }

    fun guidanceTrap(model: CalibrationGuidanceModel): String {
        val base = when (model.alignment) {
            CycleStateAlignment.HARMONY -> "Ловушка дня — распылиться на десятки мелких дел вместо того, чтобы вложить ресурс в главное."
            CycleStateAlignment.PEAK_VS_FATIGUE -> "Риск пережать себя из чувства «я должен успеть, пока день удачный»."
            CycleStateAlignment.EBB_VALIDATED -> "Ловушка самокритики за сниженный темп и попытки догнать вчерашнюю скорость."
            CycleStateAlignment.FRICTION_STAGNATION -> "Бесконечное обдумывание идеального старта вместо простого чернового действия."
            CycleStateAlignment.FRICTION_CONFLICT -> "Поспешный ответ на пике обиды, после которого придётся тратить силы на сглаживание."
            CycleStateAlignment.ANXIOUS_OVERDRIVE -> "Попытка успокоиться через постоянную проверку лент, чатов и чужих реакций."
        }
        val aimTail = when (model.snapshot.aimTag) {
            CalibrationAimTag.KEY_CONVERSATION -> " В разговоре не додумывайте скрытый упрёк раньше прямых слов."
            CalibrationAimTag.DECIDE -> " Не принимайте необратимых решений из усталости или спешки."
            CalibrationAimTag.CONFLICT_BOUNDARIES -> " Не оправдывайтесь там, где достаточно короткого спокойного «нет»."
            else -> ""
        }
        return "$base$aimTail"
    }

    fun guidanceIfThen(model: CalibrationGuidanceModel): String {
        val horizonText = horizonLabel(model.snapshot.horizon).lowercase()
        val action = when (model.snapshot.aimTag) {
            CalibrationAimTag.MOVE_WORK -> "откройте один файл или шаг на 12 минут без переключений"
            CalibrationAimTag.KEY_CONVERSATION -> "сформулируйте одну главную мысль в двух фразах до начала диалога"
            CalibrationAimTag.DECIDE -> "зафиксируйте 2 критерия выбора на бумаге и отсеките остальные варианты"
            CalibrationAimTag.CONFLICT_BOUNDARIES -> "сделайте паузу на 3 выдоха и обозначьте свою границу спокойным тоном"
            CalibrationAimTag.RECOVER -> "уберите экран на 20 минут, выпейте воды и дайте телу горизонталь или прогулку"
            CalibrationAimTag.GENTLE_PACE -> "оставьте в плане только 2 обязательных пункта и перенесите всё остальное"
        }
        val trigger = when (model.alignment) {
            CycleStateAlignment.FRICTION_STAGNATION -> "Если снова потянет отложить или уйти в прокрастинацию"
            CycleStateAlignment.FRICTION_CONFLICT -> "Если почувствуете укол раздражения или желание резко ответить"
            CycleStateAlignment.ANXIOUS_OVERDRIVE -> "Если мысли начнут скакать и сбивать дыхание"
            CycleStateAlignment.PEAK_VS_FATIGUE -> "Если почуете усталость на фоне высоких ожиданий"
            CycleStateAlignment.EBB_VALIDATED -> "Если накроет чувство вины за тихий темп"
            CycleStateAlignment.HARMONY -> "Если внимание начнёт уплывать в сторону на горизонте «$horizonText»"
        }
        val needSuffix = model.snapshot.needTag?.let { " Опора: ${needLabel(it).lowercase()}." }.orEmpty()
        return "$trigger → $action ($horizonText).$needSuffix"
    }

    fun tarotCalibrationContext(model: CalibrationGuidanceModel): String {
        val state = stateLabel(model.snapshot.stateTag)
        val aim = aimLabel(model.snapshot.aimTag)
        return when (model.voice) {
            GuidanceVoice.PRECISE -> "Контекст: «$state» · цель «$aim». Смотрите на символ карты как на зеркало вашего текущего мотива."
            GuidanceVoice.WARM -> "С учётом вашего состояния («$state») и запроса «$aim» карта мягко подсвечивает точку опоры."
            GuidanceVoice.FOCUSED -> "Настройка «$state» → «$aim». Выберите из смысла карты один практичный ориентир на день."
        }
    }
}
