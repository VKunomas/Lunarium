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
import app.lunarium.domain.astronomy.ProfileGender

/**
 * Full RU/EN copy facade for K-10g.1 (3 voices, 4 intraday windows, 2-tier calibration,
 * classic biorhythms, 3-level breathing vibration, 1-2 daily impulses, and 60 lunar myths).
 */
object MyMoonK10gCopy {
    private fun pick(lang: AppLanguage, ru: String, en: String): String = if (lang == AppLanguage.RU) ru else en

    fun voiceSectionTitle(lang: AppLanguage): String = pick(lang, "Интонация советов", "Guidance tone")

    fun voiceTitle(voice: GuidanceVoice, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.voiceTitle(voice) else MyMoonK10gVoiceCopyEn.voiceTitle(voice)

    fun voiceDescription(voice: GuidanceVoice, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.voiceDescription(voice) else MyMoonK10gVoiceCopyEn.voiceDescription(voice)

    fun windowTitle(window: IntradayLunarWindow, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.windowTitle(window) else MyMoonK10gVoiceCopyEn.windowTitle(window)

    fun windowWidgetLine(window: IntradayLunarWindow, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gVoiceCopyRu.windowWidgetLine(window) else MyMoonK10gVoiceCopyEn.windowWidgetLine(window)

    fun heroTitle(lang: AppLanguage): String = pick(lang, "Моя Луна", "My Moon")

    fun heroHook(
        window: IntradayLunarWindow,
        voice: GuidanceVoice,
        gender: ProfileGender,
        phaseIndex: Int,
        lang: AppLanguage,
    ): String = if (lang == AppLanguage.RU) {
        MyMoonK10gVoiceCopyRu.heroHook(window, voice, gender, phaseIndex)
    } else {
        MyMoonK10gVoiceCopyEn.heroHook(window, voice, gender, phaseIndex)
    }

    fun settingsFooterHint(lang: AppLanguage): String =
        pick(lang, "Настроить голос, профиль и уведомления", "Adjust voice, profile & notifications")

    fun recalibrateButton(hasActive: Boolean, lang: AppLanguage): String = pick(
        lang,
        if (hasActive) "Перенастроить день" else "Настроить день",
        if (hasActive) "Recalibrate day" else "Calibrate day",
    )

    fun calibrationSheetTitle(lang: AppLanguage): String = pick(lang, "Калибровка дня", "Day calibration")
    fun quickPulseTitle(lang: AppLanguage): String = pick(lang, "Быстрый пульс", "Quick pulse")
    fun quickPulseHint(lang: AppLanguage): String = pick(lang, "Выберите состояние и главный фокус момента", "Pick your current state and focus")
    fun statePrompt(lang: AppLanguage): String = pick(lang, "Как вы себя чувствуете сейчас?", "How are you right now?")
    fun aimPrompt(lang: AppLanguage): String = pick(lang, "Какой главный фокус?", "What is your main aim?")

    fun stateLabel(tag: CalibrationStateTag, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.stateLabel(tag) else MyMoonK10gCalibrationCopyEn.stateLabel(tag)

    fun aimLabel(tag: CalibrationAimTag, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.aimLabel(tag) else MyMoonK10gCalibrationCopyEn.aimLabel(tag)

    fun deepToggleLabel(expanded: Boolean, lang: AppLanguage): String = pick(
        lang,
        if (expanded) "Свернуть уточнения" else "Уточнить глубже",
        if (expanded) "Hide deeper details" else "Refine deeper",
    )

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

    fun launchBreathingCta(mode: BreathingModeId, lang: AppLanguage): String {
        val modeTitle = myMoonK10cCopyFor(lang).breathingModes[mode]?.title ?: mode.key
        return pick(lang, "Дыхание · $modeTitle", "Breathe · $modeTitle")
    }

    fun launchTarotCta(lang: AppLanguage): String = pick(lang, "Открыть карту дня", "Open daily card")
    fun tarotCalibrationBannerTitle(lang: AppLanguage): String = pick(lang, "Учтена калибровка дня", "Active calibration")

    fun tarotCalibrationContext(model: CalibrationGuidanceModel, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) MyMoonK10gCalibrationCopyRu.tarotCalibrationContext(model) else MyMoonK10gCalibrationCopyEn.tarotCalibrationContext(model)

    fun criticalDayBadge(lang: AppLanguage): String = pick(lang, "Критический день", "Critical transition")

    fun criticalDayDetail(channelNames: List<String>, lang: AppLanguage): String {
        val joined = channelNames.joinToString(", ")
        return if (joined.isBlank()) {
            pick(lang, "Пересечение нулевой линии", "Zero-crossing transition")
        } else {
            pick(lang, "Смена полярности: $joined", "Zero-crossing: $joined")
        }
    }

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

    fun dailyImpulseText(
        voice: GuidanceVoice,
        window: IntradayLunarWindow,
        phaseIndex: Int,
        pureAstronomy: Boolean,
        gender: ProfileGender,
        lang: AppLanguage,
    ): String = if (lang == AppLanguage.RU) {
        MyMoonK10gVoiceCopyRu.dailyImpulseText(voice, window, phaseIndex, pureAstronomy, gender)
    } else {
        MyMoonK10gVoiceCopyEn.dailyImpulseText(voice, window, phaseIndex, pureAstronomy, gender)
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

    private val MARE_PREFIXES = listOf(
        "море ", "океан ", "залив ", "озеро ", "болото ", "горы ", "хребет ", "долина ", "уступ ",
        "mare ", "sea ", "oceanus ", "ocean ", "sinus ", "bay ", "lacus ", "lake ", "palus ",
        "montes ", "mons ", "mount ", "rupes ", "vallis ", "valley ",
    )

    fun formatLandmarkHeadline(
        feature: LunarFeature,
        exploreCopy: LunariumExploreCopy,
        isRu: Boolean,
    ): String {
        val rawName = exploreCopy.featureCopy(feature.id).name.trim()
        val lower = rawName.lowercase()
        val headlineName = when (feature.kind) {
            LunarFeatureKind.CRATER -> when {
                "кратер" in lower || "crater" in lower -> rawName
                isRu -> "${exploreCopy.craterLabel} $rawName"
                else -> "$rawName ${exploreCopy.craterLabel}"
            }
            LunarFeatureKind.MARE -> when {
                MARE_PREFIXES.any { lower.startsWith(it) } -> rawName
                else -> "${exploreCopy.mareLabel} $rawName"
            }
        }
        return "$headlineName · ${feature.diameterKm} ${exploreCopy.kmUnit}"
    }
}
