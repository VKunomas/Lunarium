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
        CalibrationStateTag.STUCK -> "Трудно начать"
        CalibrationStateTag.ANXIOUS -> "Тревожно на душе"
        CalibrationStateTag.CONFLICT -> "Спор или обида"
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
        Triple("Силы тела", "Ясность ума", "Душевный покой")

    fun pressureLabel(tag: CalibrationPressureTag): String = when (tag) {
        CalibrationPressureTag.POOR_SLEEP -> "Плохой сон"
        CalibrationPressureTag.TASK_OVERLOAD -> "Слишком много дел"
        CalibrationPressureTag.STAGNATION -> "Застой"
        CalibrationPressureTag.UNCERTAINTY -> "Неопределённость"
        CalibrationPressureTag.CONFLICT_HURT -> "Тяжёлый разговор"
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
            "Ваше самочувствие и ритм Луны сегодня в добром согласии — день складывается легко.",
            "Сейчас внутри есть мягкое согласие с ритмом Луны — можно опираться на себя.",
            "Сил достаточно, и день этому созвучен — можно спокойно браться за главное без долгой раскачки.",
            "Спокойный ровный шаг сегодня принесёт больше плодов, чем любая спешка и нажим.",
        ), LifeAxis.WORK_FOCUS),
        CycleStateAlignment.PEAK_VS_FATIGUE to buildPool("cal_pf", listOf(
            "По ритмам день активный, но тело просит передышки — прислушайтесь к себе, а не к ожиданиям.",
            "День располагает к делам, но сейчас важнее поберечь силы, чем тянуться к высокой планке.",
            "Луна на подъёме, а сил немного: выберите одно посильное дело и не работайте на износ.",
            "Даже в бодрую фазу Луны у вас есть право на тишину — направьте силы только на самое нужное.",
        ), LifeAxis.BODY_RHYTHM),
        CycleStateAlignment.EBB_VALIDATED to buildPool("cal_eb", listOf(
            "Спад сил совпадает с естественным отливом цикла — это нормальная пауза, а не сбой.",
            "Усталость сегодня вполне естественна: и Луна, и ваши ритмы склоняют к тихому, бережному дню.",
            "Сейчас время беречь силы: отложите второстепенные дела и оставьте вечер для покоя.",
            "Более медленный ход сейчас — точная настройка на реальное самочувствие, а не потеря темпа.",
        ), LifeAxis.BODY_RHYTHM),
        CycleStateAlignment.FRICTION_STAGNATION to buildPool("cal_fs", listOf(
            "Дело стоит на месте не из-за лени — просто задача кажется слишком большой для сегодняшних сил.",
            "Ступор часто возникает, когда хочется сделать идеально сразу; дайте себе право на крошечный шаг.",
            "Сдвинуться с места поможет не нажим, а один простой шаг минут на десять.",
            "Начните с самого простого наброска без оглядки на красоту — ясность придёт уже в деле.",
        ), LifeAxis.ORDER_CLOSURE),
        CycleStateAlignment.FRICTION_CONFLICT to buildPool("cal_fc", listOf(
            "Чувства сейчас обострены: в разговоре легко откликнуться на общее напряжение, а не на саму суть слов.",
            "После трения особенно нужна внутренняя опора — не требуйте от себя холодной безупречности.",
            "В общении сегодня легко вспыхнуть: спокойно отделите суть дела от случайных обид.",
            "Сначала верните ровный выдох и паузу, и только потом разбирайте саму суть разговора.",
        ), LifeAxis.BOUNDARIES_SILENCE),
        CycleStateAlignment.ANXIOUS_OVERDRIVE to buildPool("cal_ao", listOf(
            "Тревога разгоняет мысли быстрее любого реального повода — внимание рассыпается на десятки «а вдруг».",
            "Когда внутри шумно, самое доброе решение — замедлить темп и вернуть внимание в тело.",
            "Внимание сейчас перегружено: прикройте лишние дела и сосредоточьтесь на одном простом шаге.",
            "Один понятный ориентир в ближайшем часе гасит тревогу надёжнее десяти запасных планов.",
        ), LifeAxis.PERSPECTIVE_TIME),
    )

    internal val trapPools: Map<CycleStateAlignment, List<TaggedCopyLine>> = mapOf(
        CycleStateAlignment.HARMONY to buildPool("cal_tr_hr", listOf(
            "Ловушка дня — распылиться на десятки мелочей вместо того, чтобы отдать силы одному главному делу.",
            "Берегите ясные часы для главного, не растрачивая их на чужую спешку.",
        ), LifeAxis.WORK_FOCUS),
        CycleStateAlignment.PEAK_VS_FATIGUE to buildPool("cal_tr_pf", listOf(
            "Риск пережать себя из чувства «надо всё успеть, пока день удачный».",
            "Активная фаза дня ещё не означает, что силы сегодня безграничны.",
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
        val pressureTail = model.snapshot.pressureTags.firstOrNull()?.let { " Давит сейчас: ${pressureLabel(it).lowercase()}." }.orEmpty()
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
            CalibrationAimTag.MOVE_WORK -> "займитесь одним простым делом хотя бы 10–15 минут, не отвлекаясь ни на что другое"
            CalibrationAimTag.KEY_CONVERSATION -> "сформулируйте одну главную мысль в двух фразах до начала диалога"
            CalibrationAimTag.DECIDE -> "выпишите на лист две главные опоры для выбора и отложите лишние варианты"
            CalibrationAimTag.CONFLICT_BOUNDARIES -> "сделайте паузу на 3 выдоха и обозначьте свою границу спокойным тоном"
            CalibrationAimTag.RECOVER -> "уберите экран на 20 минут, выпейте воды и дайте телу короткий отдых или прогулку"
            CalibrationAimTag.GENTLE_PACE -> "оставьте в плане только 2 обязательных пункта и перенесите всё остальное"
        }
        val trigger = when (model.alignment) {
            CycleStateAlignment.FRICTION_STAGNATION -> "Если снова захочется отложить дело на потом"
            CycleStateAlignment.FRICTION_CONFLICT -> "Если почувствуете укол раздражения или желание резко ответить"
            CycleStateAlignment.ANXIOUS_OVERDRIVE -> "Если мысли начнут скакать и сбивать дыхание"
            CycleStateAlignment.PEAK_VS_FATIGUE -> "Если почувствуете усталость на фоне высоких ожиданий"
            CycleStateAlignment.EBB_VALIDATED -> "Если накроет чувство вины за тихий темп"
            CycleStateAlignment.HARMONY -> "Если внимание вдруг начнёт рассеиваться"
        }
        val needSuffix = model.snapshot.needTag?.let { " Сейчас вам поможет: ${needLabel(it).lowercase()}." }.orEmpty()
        return "$trigger → $action ($horizonText).$needSuffix"
    }

    fun tarotCalibrationContext(model: CalibrationGuidanceModel): String {
        val state = stateLabel(model.snapshot.stateTag)
        val aim = aimLabel(model.snapshot.aimTag)
        return when (model.voice) {
            GuidanceVoice.PRECISE -> "Состояние: «$state» · ориентир «$aim». Вглядитесь в образ карты как в тихое зеркало сегодняшнего дня."
            GuidanceVoice.WARM -> "Когда внутри «${state.lowercase()}», а хочется «${aim.lowercase()}», карта мягко подсказывает, на что сегодня опереться."
            GuidanceVoice.FOCUSED -> "Настройка «$state» → «$aim». Выберите из смысла карты один практичный ориентир на день."
        }
    }
}
