package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationGuidanceModel
import app.lunarium.domain.astronomy.CalibrationHorizon
import app.lunarium.domain.astronomy.CalibrationNeedTag
import app.lunarium.domain.astronomy.CalibrationPressureTag
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.CycleStateAlignment
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopyHash
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySelector
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.domain.copy.ToneRegister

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

    private fun buildPool(prefix: String, items: List<String>, axis: LifeAxis): List<TaggedCopyLine> =
        items.mapIndexed { i, text ->
            TaggedCopyLine(
                id = "${prefix}_${i.toString().padStart(2, '0')}",
                text = text,
                form = CopySpeechForm.entries[i % CopySpeechForm.entries.size],
                axis = axis,
                tone = ToneRegister.entries[i % ToneRegister.entries.size],
            )
        }

    // 6 alignments × 4 tagged resonance cues = 24 RU entries routed through CopySelector on CopySurface.CALIBRATION
    internal val resonancePools: Map<CycleStateAlignment, List<TaggedCopyLine>> = mapOf(
        CycleStateAlignment.HARMONY to buildPool("cal_hr", listOf(
            "Ваше состояние и лунная кривая идут в фазе без скрытого сопротивления.",
            "Сейчас внутри есть мягкое согласие с ритмом Луны — можно опираться на себя.",
            "Ресурс и цикл дня совпадают: окно открыто для прямой работы без лишней раскачки.",
            "Ровный шаг сегодня даёт максимум результата без попыток пережать себя.",
        ), LifeAxis.WORK_FOCUS),
        CycleStateAlignment.PEAK_VS_FATIGUE to buildPool("cal_pf", listOf(
            "Индекс дня высокий, но тело сигналит усталостью — внешний пик не равен запасу прочности.",
            "День обещает многое, но сейчас важнее беречь реальный ресурс, чем гнаться за высокой планкой.",
            "Сильный лунный фон при просевшем ресурсе: используйте пик точечно, а не на износ.",
            "Внешнее окно не отменяет права на паузу — расходуйте силы на одно главное дело.",
        ), LifeAxis.BODY_RHYTHM),
        CycleStateAlignment.EBB_VALIDATED to buildPool("cal_eb", listOf(
            "Спад сил совпадает с естественным отливом цикла — это нормальная пауза, а не сбой.",
            "Усталость сегодня оправдана: Луна и биоритмы поддерживают тихий щадящий режим.",
            "Экономичный цикл дня: снимите второстепенные обязательства и сохраните ядро энергии.",
            "Более медленный ход сейчас — точная настройка на реальное самочувствие, а не потеря темпа.",
        ), LifeAxis.BODY_RHYTHM),
        CycleStateAlignment.FRICTION_STAGNATION to buildPool("cal_fs", listOf(
            "Внутреннее торможение связано не с ленью, а с трением между масштабом цели и текущим тонусом.",
            "Ступор часто возникает, когда хочется сделать идеально сразу; дайте себе право на крошечный шаг.",
            "Застой пробивается не давлением, а сужением задачи до одного 10-минутного действия.",
            "Снизьте порог старта до чернового движения — ясность подтянется уже в пути.",
        ), LifeAxis.ORDER_CLOSURE),
        CycleStateAlignment.FRICTION_CONFLICT to buildPool("cal_fc", listOf(
            "Эмоциональный заряд обострён: в словах сейчас больше отклика на напряжение, чем на суть спора.",
            "После трения особенно нужна внутренняя опора — не требуйте от себя холодной безупречности.",
            "Высокое трение в контактах: отделите факты и личные границы от эмоционального шлейфа.",
            "Сначала верните ровный выдох и паузу, и только потом разбирайте саму суть разговора.",
        ), LifeAxis.BOUNDARIES_SILENCE),
        CycleStateAlignment.ANXIOUS_OVERDRIVE to buildPool("cal_ao", listOf(
            "Тревожный шум разгоняет мысли быстрее реальной угрозы — фокус дробится на десятки сценариев.",
            "Когда внутри шумно, самое доброе решение — замедлить темп и вернуть внимание в тело.",
            "Перегруз внимания: остановите поток входящих задач и верните управление одному простому шагу.",
            "Один понятный ориентир в ближайшем часе гасит тревогу надёжнее десяти запасных планов.",
        ), LifeAxis.PERSPECTIVE_TIME),
    )

    internal val trapPools: Map<CycleStateAlignment, List<TaggedCopyLine>> = mapOf(
        CycleStateAlignment.HARMONY to buildPool("cal_tr_hr", listOf(
            "Ловушка дня — распылиться на десятки мелких дел вместо того, чтобы вложить ресурс в главное.",
            "Не разменивайте ясное окно на срочные чужие мелочи.",
        ), LifeAxis.WORK_FOCUS),
        CycleStateAlignment.PEAK_VS_FATIGUE to buildPool("cal_tr_pf", listOf(
            "Риск пережать себя из чувства «я должен успеть, пока день удачный».",
            "Не путайте высокий прогноз с безграничным запасом сил.",
        ), LifeAxis.BODY_RHYTHM),
        CycleStateAlignment.EBB_VALIDATED to buildPool("cal_tr_eb", listOf(
            "Ловушка самокритики за сниженный темп и попытки догнать вчерашнюю скорость.",
            "Не меряйте спокойный день мерками пикового рывка.",
        ), LifeAxis.BODY_RHYTHM),
        CycleStateAlignment.FRICTION_STAGNATION to buildPool("cal_tr_fs", listOf(
            "Бесконечное обдумывание идеального старта вместо простого чернового действия.",
            "Не переписывайте план в третий раз, пока не сделан первый шаг.",
        ), LifeAxis.ORDER_CLOSURE),
        CycleStateAlignment.FRICTION_CONFLICT to buildPool("cal_tr_fc", listOf(
            "Поспешный ответ на пике обиды, после которого придётся тратить силы на сглаживание.",
            "Не отвечайте в острый момент, когда пауза решает половину вопроса.",
        ), LifeAxis.BOUNDARIES_SILENCE),
        CycleStateAlignment.ANXIOUS_OVERDRIVE to buildPool("cal_tr_ao", listOf(
            "Попытка успокоиться через постоянную проверку лент, чатов и чужих реакций.",
            "Не кормите тревогу новым потоком входящих сообщений.",
        ), LifeAxis.PERSPECTIVE_TIME),
    )

    private fun seedFor(model: CalibrationGuidanceModel, salt: Long): Long {
        val day = CopyDay.civilEpochDay(model.snapshot.dayYmd) ?: 0
        val idHash = CopyHash.fnv1a64(model.snapshot.id)
        return CopySeed.surfaceSeed(idHash, CopySurface.CALIBRATION, day, salt + model.alignment.ordinal.toLong() * 8L + model.voice.ordinal.toLong())
    }

    fun guidanceResonance(model: CalibrationGuidanceModel): String {
        val pool = resonancePools[model.alignment] ?: return ""
        val day = CopyDay.civilEpochDay(model.snapshot.dayYmd) ?: 0
        val idx = CopySelector.select(
            candidates = pool,
            idOf = { it.id },
            formOf = { it.form },
            allowed = { true },
            seed = seedFor(model, 1L),
            position = day.toLong().coerceAtLeast(0L) + model.voice.ordinal.toLong(),
            recentIds = emptySet(),
            avoidForms = emptySet(),
        )
        val core = pool[idx].text
        val pressureTail = model.snapshot.pressureTags.firstOrNull()?.let { " Фактор давления: ${pressureLabel(it).lowercase()}." }.orEmpty()
        return "$core$pressureTail"
    }

    fun guidanceTrap(model: CalibrationGuidanceModel): String {
        val pool = trapPools[model.alignment] ?: return ""
        val day = CopyDay.civilEpochDay(model.snapshot.dayYmd) ?: 0
        val idx = CopySelector.select(
            candidates = pool,
            idOf = { it.id },
            formOf = { it.form },
            allowed = { true },
            seed = seedFor(model, 2L),
            position = day.toLong().coerceAtLeast(0L),
            recentIds = emptySet(),
            avoidForms = emptySet(),
        )
        val aimTail = when (model.snapshot.aimTag) {
            CalibrationAimTag.KEY_CONVERSATION -> " В разговоре не додумывайте скрытый упрёк раньше прямых слов."
            CalibrationAimTag.DECIDE -> " Не принимайте необратимых решений из усталости или спешки."
            CalibrationAimTag.CONFLICT_BOUNDARIES -> " Не оправдывайтесь там, где достаточно короткого спокойного «нет»."
            else -> ""
        }
        return "${pool[idx].text}$aimTail"
    }

    fun guidanceIfThen(model: CalibrationGuidanceModel): String {
        val horizonText = horizonLabel(model.snapshot.horizon).lowercase()
        val action = when (model.snapshot.aimTag) {
            CalibrationAimTag.MOVE_WORK -> "откройте один файл или шаг на 12 минут без переключений"
            CalibrationAimTag.KEY_CONVERSATION -> "сформулируйте одну главную мысль в двух фразах до начала диалога"
            CalibrationAimTag.DECIDE -> "зафиксируйте 2 критерия выбора на бумаге и отсеките остальные варианты"
            CalibrationAimTag.CONFLICT_BOUNDARIES -> "сделайте паузу на 3 выдоха и обозначьте свою границу спокойным тоном"
            CalibrationAimTag.RECOVER -> "уберите экран на 20 минут, выпейте воды и дайте телу короткий отдых или прогулку"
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
