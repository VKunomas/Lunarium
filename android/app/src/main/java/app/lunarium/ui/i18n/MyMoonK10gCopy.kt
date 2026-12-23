package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.BreathingModeId
import app.lunarium.domain.astronomy.BreathingVibrationLevel
import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationGuidanceModel
import app.lunarium.domain.astronomy.CalibrationHorizon
import app.lunarium.domain.astronomy.CalibrationNeedTag
import app.lunarium.domain.astronomy.CalibrationPressureTag
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.EveningEchoVoicePrompt
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarFeature
import app.lunarium.domain.astronomy.LunarFeatureKind
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.copy.CopyLearningProfile
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySelector
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.CopyVoicePolicy
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.FeedbackDetail
import app.lunarium.domain.copy.LearningSummary
import app.lunarium.domain.copy.LensManifest
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.SalienceRuleEngine
import app.lunarium.domain.copy.ToneRegister
import app.lunarium.domain.copy.VerdictFeedback
import app.lunarium.domain.copy.WavePoolKind

/** One selected voice-surface line plus tags for exposure logging and offline learning. */
data class VoiceCopySelection(
    val id: String,
    val text: String,
    val form: CopySpeechForm,
    val axis: LifeAxis,
    val tone: ToneRegister,
)

/**
 * Full RU/US-EN copy facade for K-10g.1 & Wave 3A (core-backed HERO_HOOK, BREATHING, ECHO,
 * gender-free CALIBRATION pools, Wave 3B feedback/learning/reset labels, and 60 lunar myths).
 */
object MyMoonK10gCopy {
    private fun pick(lang: AppLanguage, ru: String, en: String): String = if (lang == AppLanguage.RU) ru else en
    fun voiceSectionTitle(lang: AppLanguage): String = pick(lang, "Интонация советов", "Guidance tone")
    fun voiceTitle(voice: GuidanceVoice, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.voiceTitle(voice) else MyMoonK10gVoiceCopyEn.voiceTitle(voice)
    fun voiceDescription(voice: GuidanceVoice, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.voiceDescription(voice) else MyMoonK10gVoiceCopyEn.voiceDescription(voice)
    fun voicePreview(voice: GuidanceVoice, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.voicePreview(voice) else MyMoonK10gVoiceCopyEn.voicePreview(voice)
    fun windowTitle(window: IntradayLunarWindow, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.windowTitle(window) else MyMoonK10gVoiceCopyEn.windowTitle(window)
    fun windowWidgetLine(window: IntradayLunarWindow, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.windowWidgetLine(window) else MyMoonK10gVoiceCopyEn.windowWidgetLine(window)
    fun heroTitle(lang: AppLanguage): String = pick(lang, "Моя Луна", "My Moon")
    fun heroHook(window: IntradayLunarWindow, voice: GuidanceVoice, gender: ProfileGender, phaseIndex: Int, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.heroHook(window, voice, gender, phaseIndex)
        else MyMoonK10gVoiceCopyEn.heroHook(window, voice, gender, phaseIndex)

    @Suppress("LongParameterList")
    fun selectHeroHook(
        context: DailyPersonalContext, voice: GuidanceVoice, perceptionMode: PerceptionMode, lang: AppLanguage,
        recentIds: Set<String> = emptySet(), excludeIds: Set<String> = emptySet(), avoidForms: Set<CopySpeechForm> = emptySet(),
        learning: CopyLearningProfile? = null, recentForms14d: Map<CopySpeechForm, Int> = emptyMap(),
        recentAxes14d: Map<LifeAxis, Int> = emptyMap(), total14d: Int = 0,
        enableSalience: Boolean = false,
    ): VoiceCopySelection {
        val lens = LensManifest.forMode(perceptionMode)
        val isScience = lens.wavePool == WavePoolKind.SCIENCE
        val hasSalienceSignal = context.softenVoice || context.dominantNoteStateKey != null ||
            context.daysSinceLastActive >= 7 || context.consecutiveMisses >= 3 || context.isSundayEvening
        if (!isScience && (enableSalience || hasSalienceSignal)) {
            val match = SalienceRuleEngine.evaluate(context, lang == AppLanguage.RU, recentIds + excludeIds, CopySurface.HERO_HOOK)
            if (match != null && match.ruleId !in excludeIds) {
                return VoiceCopySelection(match.ruleId, match.text, CopySpeechForm.OBSERVATION, LifeAxis.BODY_RHYTHM, lens.defaultToneRegister)
            }
        }
        val pool = if (lang == AppLanguage.RU) {
            if (isScience) MyMoonHookAndBreathingPoolsRu.scienceHeroHooks else MyMoonHookAndBreathingPoolsRu.personalHeroHooks
        } else {
            if (isScience) MyMoonHookAndBreathingPoolsEn.scienceHeroHooks else MyMoonHookAndBreathingPoolsEn.personalHeroHooks
        }
        val idx = CopySelector.selectWeighted(
            candidates = pool, idOf = { it.id }, formOf = { it.form }, allowed = { it.id !in excludeIds },
            seed = CopySeed.surfaceSeed(context.personSeed, CopySurface.HERO_HOOK, context.localEpochDay, CopyVoicePolicy.voiceSalt(voice.key)),
            position = context.localEpochDay.toLong().coerceAtLeast(0L), recentIds = recentIds, avoidForms = avoidForms,
            axisOf = { it.axis }, toneOf = { it.tone }, triggerOf = { it.trigger },
            learning = if (isScience) null else learning, recentForms14d = recentForms14d,
            recentAxes14d = recentAxes14d, total14d = total14d, isCrisisContext = !isScience && context.dailyArcanaIsCrisis,
            polarityOf = { it.polarity },
            preferredTone = if (isScience) null else CopyVoicePolicy.preferredToneFor(voice),
            softenVoice = !isScience && context.softenVoice,
            preferredPolarity = if (isScience) null else context.polarity,
        )
        return pool[idx].let { VoiceCopySelection(it.id, it.text, it.form, it.axis, it.tone) }
    }

    @Suppress("LongParameterList")
    fun selectBreathingInvitation(
        mode: BreathingModeId, window: IntradayLunarWindow, context: DailyPersonalContext, voice: GuidanceVoice,
        lang: AppLanguage, recentIds: Set<String> = emptySet(), avoidForms: Set<CopySpeechForm> = emptySet(),
        learning: CopyLearningProfile? = null,
    ): VoiceCopySelection {
        val all = if (lang == AppLanguage.RU) MyMoonHookAndBreathingPoolsRu.breathingInvitations else MyMoonHookAndBreathingPoolsEn.breathingInvitations
        val isMorning = window == IntradayLunarWindow.MORNING_VECTOR
        val pool = all.filter { it.mode == mode && (!isMorning || it.morningSafe) }.ifEmpty { all.filter { it.morningSafe } }
        val extra = mode.ordinal.toLong() * 16L + window.ordinal.toLong() * 4L + voice.ordinal.toLong()
        val idx = CopySelector.selectWeighted(
            candidates = pool, idOf = { it.id }, formOf = { it.form },
            allowed = { it.window == null || it.window == window },
            seed = CopySeed.surfaceSeed(context.personSeed, CopySurface.BREATHING, context.localEpochDay, extra),
            position = context.localEpochDay.toLong().coerceAtLeast(0L), recentIds = recentIds, avoidForms = avoidForms,
            axisOf = { it.axis }, toneOf = { it.tone }, learning = learning,
            preferredTone = CopyVoicePolicy.preferredToneFor(voice),
            softenVoice = context.softenVoice,
            preferredPolarity = context.polarity,
        )
        return pool[idx].let { VoiceCopySelection(it.id, it.text, it.form, it.axis, it.tone) }
    }

    @Suppress("LongParameterList")
    fun selectEveningEchoPrompt(
        context: DailyPersonalContext, voice: GuidanceVoice, lang: AppLanguage,
        recentIds: Set<String> = emptySet(), avoidForms: Set<CopySpeechForm> = emptySet(),
        learning: CopyLearningProfile? = null,
    ): VoiceCopySelection {
        val pool = if (lang == AppLanguage.RU) MyMoonHookAndBreathingPoolsRu.eveningEchoPrompts else MyMoonHookAndBreathingPoolsEn.eveningEchoPrompts
        val idx = CopySelector.selectWeighted(
            candidates = pool, idOf = { it.id }, formOf = { it.form }, allowed = { true },
            seed = CopySeed.surfaceSeed(context.personSeed, CopySurface.ECHO, context.localEpochDay, CopyVoicePolicy.voiceSalt(voice.key)),
            position = context.localEpochDay.toLong().coerceAtLeast(0L), recentIds = recentIds, avoidForms = avoidForms,
            axisOf = { it.axis }, toneOf = { it.tone }, learning = learning, isCrisisContext = context.dailyArcanaIsCrisis,
            preferredTone = CopyVoicePolicy.preferredToneFor(voice),
            softenVoice = context.softenVoice,
            preferredPolarity = context.polarity,
        )
        return pool[idx].let { VoiceCopySelection(it.id, it.text, it.form, it.axis, it.tone) }
    }

    fun settingsFooterHint(lang: AppLanguage): String = pick(lang, "Настроить голос, профиль и уведомления", "Adjust voice, profile & notifications")
    fun recalibrateButton(hasActive: Boolean, lang: AppLanguage): String =
        pick(lang, if (hasActive) "Перенастроить день" else "Настроить день", if (hasActive) "Recalibrate day" else "Calibrate day")
    fun calibrationSheetTitle(lang: AppLanguage): String = pick(lang, "Калибровка дня", "Day calibration")
    fun quickPulseTitle(lang: AppLanguage): String = pick(lang, "Быстрый пульс", "Quick pulse")
    fun quickPulseHint(lang: AppLanguage): String = pick(lang, "Выберите состояние и главный фокус момента", "Pick your current state and focus")
    fun statePrompt(lang: AppLanguage): String = pick(lang, "Как вы себя чувствуете сейчас?", "How are you right now?")
    fun aimPrompt(lang: AppLanguage): String = pick(lang, "Какой главный фокус?", "What is your main aim?")
    fun stateLabel(tag: CalibrationStateTag, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.stateLabel(tag) else MyMoonK10gCalibrationCopyEn.stateLabel(tag)
    fun aimLabel(tag: CalibrationAimTag, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.aimLabel(tag) else MyMoonK10gCalibrationCopyEn.aimLabel(tag)
    fun deepToggleLabel(expanded: Boolean, lang: AppLanguage): String =
        pick(lang, if (expanded) "Свернуть уточнения" else "Уточнить глубже", if (expanded) "Hide deeper details" else "Refine deeper")
    fun sliderLabels(lang: AppLanguage): Triple<String, String, String> =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.sliderLabels() else MyMoonK10gCalibrationCopyEn.sliderLabels()
    fun pressurePrompt(lang: AppLanguage): String = pick(lang, "Что давит сильнее всего? (до 2)", "What weighs on you most? (up to 2)")
    fun pressureLabel(tag: CalibrationPressureTag, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.pressureLabel(tag) else MyMoonK10gCalibrationCopyEn.pressureLabel(tag)
    fun needPrompt(lang: AppLanguage): String = pick(lang, "Что сейчас станет лучшей опорой?", "What support helps most now?")
    fun needLabel(tag: CalibrationNeedTag, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.needLabel(tag) else MyMoonK10gCalibrationCopyEn.needLabel(tag)
    fun horizonPrompt(lang: AppLanguage): String = pick(lang, "На какой горизонт настраиваемся?", "Planning horizon")
    fun horizonLabel(horizon: CalibrationHorizon, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.horizonLabel(horizon) else MyMoonK10gCalibrationCopyEn.horizonLabel(horizon)
    fun applyButton(lang: AppLanguage): String = pick(lang, "Применить настройку", "Apply calibration")
    fun resetButton(lang: AppLanguage): String = pick(lang, "Сбросить", "Reset")
    fun resonanceSectionTitle(lang: AppLanguage): String = pick(lang, "Лунный резонанс", "Lunar resonance")
    fun trapSectionTitle(lang: AppLanguage): String = pick(lang, "Ловушка внимания", "Attention trap")
    fun ifThenSectionTitle(lang: AppLanguage): String = pick(lang, "Протокол «Если → То»", "If → Then protocol")
    fun guidanceResonance(model: CalibrationGuidanceModel, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.guidanceResonance(model) else MyMoonK10gCalibrationCopyEn.guidanceResonance(model)
    fun guidanceTrap(model: CalibrationGuidanceModel, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.guidanceTrap(model) else MyMoonK10gCalibrationCopyEn.guidanceTrap(model)
    fun guidanceIfThen(model: CalibrationGuidanceModel, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.guidanceIfThen(model) else MyMoonK10gCalibrationCopyEn.guidanceIfThen(model)
    fun launchBreathingCta(mode: BreathingModeId, lang: AppLanguage): String =
        pick(lang, "Дыхание · ${myMoonK10cCopyFor(lang).breathingModes[mode]?.title ?: mode.key}", "Breathe · ${myMoonK10cCopyFor(lang).breathingModes[mode]?.title ?: mode.key}")
    fun launchTarotCta(lang: AppLanguage): String = pick(lang, "Открыть карту дня", "Open daily card")
    fun tarotCalibrationBannerTitle(lang: AppLanguage): String = pick(lang, "Учтена калибровка дня", "Active calibration")
    fun tarotCalibrationContext(model: CalibrationGuidanceModel, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.tarotCalibrationContext(model) else MyMoonK10gCalibrationCopyEn.tarotCalibrationContext(model)
    fun criticalDayBadge(lang: AppLanguage): String = pick(lang, "Критический день", "Critical transition")
    fun criticalDayDetail(channelNames: List<String>, lang: AppLanguage): String =
        if (channelNames.isEmpty()) pick(lang, "Пересечение нулевой линии", "Zero-crossing transition")
        else pick(lang, "Смена полярности: ${channelNames.joinToString(", ")}", "Zero-crossing: ${channelNames.joinToString(", ")}")
    fun biorhythmTodayLabel(lang: AppLanguage): String = pick(lang, "Сегодня", "Today")
    fun formatSignedPercent(percent: Int): String = if (percent > 0) "+$percent%" else "$percent%"
    fun vibrationSectionLabel(lang: AppLanguage): String = pick(lang, "Тактильный отклик", "Tactile vibration")
    fun vibrationLevelLabel(level: BreathingVibrationLevel, lang: AppLanguage): String = when (level) {
        BreathingVibrationLevel.OFF -> pick(lang, "Выкл", "Off")
        BreathingVibrationLevel.SOFT -> pick(lang, "Мягко", "Soft")
        BreathingVibrationLevel.STRONG -> pick(lang, "Уверенно", "Strong")
    }
    fun breathingCardInvitation(voice: GuidanceVoice, gender: ProfileGender, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.breathingCardInvitation(voice, gender) else MyMoonK10gVoiceCopyEn.breathingCardInvitation(voice, gender)
    fun eveningEchoPromptText(prompt: EveningEchoVoicePrompt, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.eveningEchoPromptText(prompt) else MyMoonK10gVoiceCopyEn.eveningEchoPromptText(prompt)
    fun dailyImpulseText(voice: GuidanceVoice, window: IntradayLunarWindow, phaseIndex: Int, pureAstronomy: Boolean, gender: ProfileGender, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.dailyImpulseText(voice, window, phaseIndex, pureAstronomy, gender)
        else MyMoonK10gVoiceCopyEn.dailyImpulseText(voice, window, phaseIndex, pureAstronomy, gender)

    // Wave 3B UI labels: Evening Echo accuracy + detail chips, Verdict feedback, Lunar Pattern insight, Settings reset
    fun eveningEchoAccuracyQuestion(lang: AppLanguage): String = pick(lang, "Совпал ли ориентир с вашим днём?", "Did today's guidance match your day?")
    fun eveningEchoDetailPrompt(lang: AppLanguage): String = pick(lang, "Что уточнить? (необязательно)", "What stood out? (optional)")
    fun feedbackDetailLabel(detail: FeedbackDetail, lang: AppLanguage): String = when (detail) {
        FeedbackDetail.TONE -> pick(lang, "Тон", "Tone")
        FeedbackDetail.TOPIC -> pick(lang, "Тема", "Topic")
        FeedbackDetail.ENERGY -> pick(lang, "Уровень сил", "Energy")
    }
    fun verdictFeedbackLabel(feedback: VerdictFeedback, lang: AppLanguage): String = when (feedback) {
        VerdictFeedback.RESONATES -> pick(lang, "Откликается", "Resonates")
        VerdictFeedback.NOT_ME -> pick(lang, "Не про меня", "Not quite")
    }
    fun verdictAnotherAngleLabel(lang: AppLanguage): String = pick(lang, "Другой ракурс", "Another angle")
    fun learningResetTitle(lang: AppLanguage): String = pick(lang, "Сбросить обучение текстов", "Reset guidance learning")
    fun learningResetSubtitle(lang: AppLanguage): String = pick(
        lang,
        "Очищает только личные предпочтения подачи. Дневник, калибровка и Зеркало Таро останутся нетронутыми.",
        "Clears only personal phrasing preferences. Your journal, calibration, and Tarot Mirror stay untouched.",
    )
    fun learningResetButton(lang: AppLanguage): String = pick(lang, "Сбросить обучение", "Reset learning")
    fun learningResetConfirmed(lang: AppLanguage): String = pick(lang, "Предпочтения подачи сброшены", "Phrasing preferences reset")
    fun lifeAxisLabel(axis: LifeAxis, lang: AppLanguage): String = when (axis) {
        LifeAxis.WORK_FOCUS -> pick(lang, "фокус и дела", "work focus")
        LifeAxis.BODY_RHYTHM -> pick(lang, "ритм тела", "body rhythm")
        LifeAxis.BONDS_WARMTH -> pick(lang, "близкие и тепло", "relationships")
        LifeAxis.BOUNDARIES_SILENCE -> pick(lang, "границы и тишина", "boundaries & quiet")
        LifeAxis.ORDER_CLOSURE -> pick(lang, "порядок и завершение", "order & closure")
        LifeAxis.PERSPECTIVE_TIME -> pick(lang, "взгляд со стороны", "perspective")
    }
    fun speechFormLabel(form: CopySpeechForm, lang: AppLanguage): String = when (form) {
        CopySpeechForm.OBSERVATION -> pick(lang, "наблюдение", "observation")
        CopySpeechForm.QUESTION -> pick(lang, "вопрос", "question")
        CopySpeechForm.MICRO_ACTION -> pick(lang, "малый шаг", "micro-step")
        CopySpeechForm.ANTI_ADVICE -> pick(lang, "антисовет", "anti-advice")
        CopySpeechForm.CONCRETE_IMAGE -> pick(lang, "образ", "concrete image")
        CopySpeechForm.CONTRAST -> pick(lang, "контраст", "contrast")
    }
    fun cycleTriggerLabel(trigger: CycleTrigger, lang: AppLanguage): String = when (trigger) {
        CycleTrigger.PHYSICAL -> pick(lang, "физический цикл", "physical cycle")
        CycleTrigger.EMOTIONAL -> pick(lang, "эмоциональный цикл", "emotional cycle")
        CycleTrigger.INTELLECTUAL -> pick(lang, "интеллектуальный цикл", "intellectual cycle")
        CycleTrigger.NATAL_ANGLE -> pick(lang, "натальный угол", "birth-Moon angle")
        CycleTrigger.SKY_PHASE -> pick(lang, "фаза Луны", "lunar phase")
        CycleTrigger.CALIBRATION -> pick(lang, "калибровка дня", "daily calibration")
    }
    fun formatLearningInsight(summary: LearningSummary, lang: AppLanguage): String? {
        if (summary.totalSignals < CopyLearningProfile.MIN_SUMMARY_SIGNALS) return null
        val parts = buildList {
            summary.topAxis?.let { add(pick(lang, "тема «${lifeAxisLabel(it, lang)}»", "topic: ${lifeAxisLabel(it, lang)}")) }
            summary.topForm?.let { add(pick(lang, "подача «${speechFormLabel(it, lang)}»", "style: ${speechFormLabel(it, lang)}")) }
            summary.topTrigger?.let { add(pick(lang, "ориентир — ${cycleTriggerLabel(it, lang)}", "strongest cue: ${cycleTriggerLabel(it, lang)}")) }
        }
        if (parts.isEmpty()) return null
        return pick(lang, "По ${summary.totalSignals} откликам ближе всего: ${parts.joinToString(", ")}.", "Across ${summary.totalSignals} signals, what fits best: ${parts.joinToString(", ")}.")
    }

    fun secondImpulseToggleTitle(lang: AppLanguage): String = pick(lang, "Второй импульс дня", "Second daily impulse")
    fun secondImpulseHourLabel(lang: AppLanguage): String = pick(lang, "Окно 2-го импульса", "2nd impulse window")
    fun mythSectionKicker(lang: AppLanguage): String = pick(lang, "Миф и мысль дня", "Myth & Thought of the Day")
    fun mythTitle(entryId: String, lang: AppLanguage): String = MyMoonK10gMythCopy.title(entryId, lang)
    fun mythCulture(entryId: String, lang: AppLanguage): String = MyMoonK10gMythCopy.culture(entryId, lang)
    fun mythTeaser(entryId: String, lang: AppLanguage): String = MyMoonK10gMythCopy.teaser(entryId, lang)
    fun mythFullStory(entryId: String, lang: AppLanguage): String = MyMoonK10gMythCopy.fullStory(entryId, lang)
    fun mythReflectionPrompt(entryId: String, lang: AppLanguage): String = MyMoonK10gMythCopy.reflectionPrompt(entryId, lang)
    fun mythBrowseAllTitle(lang: AppLanguage): String = pick(lang, "Коллекция мифов Луны", "Lunar Myths Collection")
    fun telescopeBridgeKicker(lang: AppLanguage): String = pick(lang, "Ориентир дня на Луне", "Featured Lunar Landmark")
    fun telescopeBridgeCta(lang: AppLanguage): String = pick(lang, "Показать в телескопе", "Show in Telescope")

    private val MARE_PREFIXES = listOf("море ", "океан ", "залив ", "озеро ", "болото ", "горы ", "хребет ", "долина ", "уступ ", "mare ", "sea ", "oceanus ", "ocean ", "sinus ", "bay ", "lacus ", "lake ", "palus ", "montes ", "mons ", "mount ", "rupes ", "vallis ", "valley ")
    fun formatLandmarkHeadline(feature: LunarFeature, exploreCopy: LunariumExploreCopy, isRu: Boolean): String {
        val rawName = exploreCopy.featureCopy(feature.id).name.trim()
        val lower = rawName.lowercase()
        val headlineName = when (feature.kind) {
            LunarFeatureKind.CRATER -> when {
                "кратер" in lower || "crater" in lower -> rawName
                isRu -> "${exploreCopy.craterLabel} $rawName"
                else -> "$rawName ${exploreCopy.craterLabel}"
            }
            LunarFeatureKind.MARE -> if (MARE_PREFIXES.any { lower.startsWith(it) }) rawName else "${exploreCopy.mareLabel} $rawName"
        }
        return "$headlineName · ${feature.diameterKm} ${exploreCopy.kmUnit}"
    }
}
