package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.TarotCardMeta
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotRefractionResult
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.astronomy.TarotSpreadReading
import app.lunarium.domain.astronomy.TarotSynodicAnalytics

data class TarotArcanaProfileCopy(
    val index: Int,
    val romanNumeral: String,
    val title: String,
    val archetypeKeywords: String,
    val directResource: String,
    val shadowTrap: String,
    val reflectionQuestion: String,
    val relationships: String,
    val workAndDecisions: String,
    val innerGuidance: String,
    val classicalSymbolism: String,
    val turnedAspectHint: String,
    val planetaryLabel: String,
)

data class TarotSpreadMetaCopy(
    val kind: TarotSpreadKind,
    val title: String,
    val subtitle: String,
    val durationTag: String,
    val promptLine: String,
)

data class TarotSanctuaryUiCopy(
    val sanctuaryTitle: String,
    val feedCardTitle: String,
    val feedHoldPrompt: String,
    val footerToolTitle: String,
    val footerToolBadge: String,
    val tabDaily: String,
    val tabSpreads: String,
    val tabMirror: String,
    val tabDeck: String,
    val styleLabel: String,
    val styleArchetypal: String,
    val styleClassical: String,
    val styleMystic: String,
    val turnedToggleTitle: String,
    val turnedToggleSubtitle: String,
    val turnedBadge: String,
    val uprightBadge: String,
    val sectionResource: String,
    val sectionShadow: String,
    val sectionQuestion: String,
    val sectionDomains: String,
    val domainRelationships: String,
    val domainWork: String,
    val domainInner: String,
    val sectionUnderMoon: String,
    val sectionCurrentState: String,
    val detachCalibrationPill: String,
    val saveToMirrorCta: String,
    val savedToMirrorLabel: String,
    val shareCardCta: String,
    val saveImageCta: String,
    val exportedToast: String,
    val savedToast: String,
    val fanPromptPrefix: String,
    val fanSelectedLabel: String,
    val questionHint: String,
    val questionLabel: String,
    val drawAgainCta: String,
    val revealAllCta: String,
    val spreadSynthesisTitle: String,
    val mirrorEmptyTitle: String,
    val mirrorEmptyBody: String,
    val mirrorCycleTitle: String,
    val mirrorRecurringLabel: String,
    val mirrorElementsLabel: String,
    val mirrorWaveLabel: String,
    val mirrorStateLinkLabel: String,
    val resonancePrompt: String,
    val resonanceYes: String,
    val resonanceDifferent: String,
    val resonanceNoteHint: String,
    val resonanceSaveNote: String,
    val deckSearchPlaceholder: String,
    val deckAllElements: String,
    val deckEmptySearch: String,
    val deckCardCountSuffix: String,
    val openInDailyHint: String,
    val closeContentDesc: String,
)

/**
 * Bilingual RU+EN copy facade for Lunar Tarot Sanctuary.
 */
object LunarTarotCopy {
    private fun pick(lang: AppLanguage, ru: String, en: String): String =
        if (lang == AppLanguage.RU) ru else en

    fun ui(lang: AppLanguage): TarotSanctuaryUiCopy = TarotSanctuaryUiCopy(
        sanctuaryTitle = pick(lang, "Зал Таро", "Tarot Sanctuary"),
        feedCardTitle = pick(lang, "Ваш Аркан дня", "Your Daily Arcana"),
        feedHoldPrompt = pick(lang, "Удерживайте, чтобы открыть карту Таро", "Hold to reveal your Tarot card"),
        footerToolTitle = pick(lang, "Зал Таро", "Tarot Sanctuary"),
        footerToolBadge = pick(lang, "22 Аркана", "22 Arcana"),
        tabDaily = pick(lang, "Сегодня", "Daily"),
        tabSpreads = pick(lang, "Расклады", "Spreads"),
        tabMirror = pick(lang, "Зеркало", "Mirror"),
        tabDeck = pick(lang, "Колода", "Deck"),
        styleLabel = pick(lang, "Стиль чтения", "Reading style"),
        styleArchetypal = pick(lang, "Психология", "Psychology"),
        styleClassical = pick(lang, "Символика", "Symbolism"),
        styleMystic = pick(lang, "Мистика", "Mystic"),
        turnedToggleTitle = pick(lang, "Случайные перевёрнутые карты", "Random reversed cards"),
        turnedToggleSubtitle = pick(lang, "В раскладах приложения и карте дня (развернуть 180° вручную можно всегда)", "In digital draws and daily card (manual 180° flip stays available)"),
        turnedBadge = pick(lang, "Перевёрнутая", "Reversed"),
        uprightBadge = pick(lang, "Прямая", "Upright"),
        sectionResource = pick(lang, "Прямой ресурс", "Direct Resource"),
        sectionShadow = pick(lang, "Теневая ловушка", "Shadow Trap"),
        sectionQuestion = pick(lang, "Вопрос для сверки", "Reflection Question"),
        sectionDomains = pick(lang, "Проявление в сферах", "Life Domains"),
        domainRelationships = pick(lang, "Отношения", "Relationships"),
        domainWork = pick(lang, "Дела и решения", "Work & Decisions"),
        domainInner = pick(lang, "Внутренний вектор", "Inner Guidance"),
        sectionUnderMoon = pick(lang, "Под сегодняшней Луной", "Under Today's Moon"),
        sectionCurrentState = pick(lang, "Через ваше состояние", "Through Your Current State"),
        detachCalibrationPill = pick(lang, "Снять привязку", "Detach state"),
        saveToMirrorCta = pick(lang, "Сохранить в Зеркало", "Save to Mirror"),
        savedToMirrorLabel = pick(lang, "В Зеркале", "Saved in Mirror"),
        shareCardCta = pick(lang, "Поделиться", "Share"),
        saveImageCta = pick(lang, "Сохранить карту", "Save image"),
        exportedToast = pick(lang, "Карта сохранена в галерею", "Card image saved"),
        savedToast = pick(lang, "Сохранено в Зеркало", "Saved to Mirror"),
        fanPromptPrefix = pick(lang, "Выберите карты:", "Draw cards:"),
        fanSelectedLabel = pick(lang, "Выбрано", "Selected"),
        questionHint = pick(lang, "Вопрос для расклада (необязательно)…", "Question for the spread (optional)…"),
        questionLabel = pick(lang, "Вопрос", "Question"),
        drawAgainCta = pick(lang, "Новый расклад", "Draw again"),
        revealAllCta = pick(lang, "Открыть все", "Reveal all"),
        spreadSynthesisTitle = pick(lang, "Синтез расклада", "Spread Synthesis"),
        mirrorEmptyTitle = pick(lang, "Зеркало пока чистое", "Your Mirror is clear"),
        mirrorEmptyBody = pick(lang, "Сохраняйте Аркан дня и расклады, чтобы видеть узор лунного цикла.", "Save daily cards and spreads to trace repeating patterns across your lunar cycle."),
        mirrorCycleTitle = pick(lang, "Узор лунного цикла", "Current Cycle Pattern"),
        mirrorRecurringLabel = pick(lang, "Частые арканы", "Recurring arcana"),
        mirrorElementsLabel = pick(lang, "Стихии цикла", "Elements"),
        mirrorWaveLabel = pick(lang, "Волны цикла", "Lunar wave"),
        mirrorStateLinkLabel = pick(lang, "Связь с состоянием", "State link"),
        resonancePrompt = pick(lang, "Как отозвалась карта?", "How did this resonate?"),
        resonanceYes = pick(lang, "Срезонировало", "Resonated"),
        resonanceDifferent = pick(lang, "Проявилось иначе", "Showed Up Differently"),
        resonanceNoteHint = pick(lang, "Короткая заметка…", "Short reflection note…"),
        resonanceSaveNote = pick(lang, "Сохранить", "Save"),
        deckSearchPlaceholder = pick(lang, "Поиск: имя, номер, стихия…", "Search name, numeral, element…"),
        deckAllElements = pick(lang, "Все", "All"),
        deckEmptySearch = pick(lang, "Арканы не найдены", "No arcana found"),
        deckCardCountSuffix = pick(lang, "арк.", "cards"),
        openInDailyHint = pick(lang, "Открыть в карте дня", "Open in Daily"),
        closeContentDesc = pick(lang, "Закрыть", "Close"),
    )

    fun arcana(index: Int, lang: AppLanguage): TarotArcanaProfileCopy {
        val norm = index.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT)
        return if (lang == AppLanguage.RU) {
            if (norm <= 10) LunarTarotArcanaCopyRuA.profile(norm) else LunarTarotArcanaCopyRuB.profile(norm)
        } else {
            if (norm <= 10) LunarTarotArcanaCopyEnA.profile(norm) else LunarTarotArcanaCopyEnB.profile(norm)
        }
    }

    fun allArcana(lang: AppLanguage): List<TarotArcanaProfileCopy> =
        TarotDeckCatalog.majorArcana.map { arcana(it.index, lang) }

    fun elementLabel(element: TarotElement, lang: AppLanguage): String = when (element) {
        TarotElement.FIRE -> pick(lang, "Огонь", "Fire")
        TarotElement.WATER -> pick(lang, "Вода", "Water")
        TarotElement.AIR -> pick(lang, "Воздух", "Air")
        TarotElement.EARTH -> pick(lang, "Земля", "Earth")
    }

    fun lunarDayLabel(lunarDay: Int, lang: AppLanguage): String =
        pick(lang, "$lunarDay-й лунный день", "Lunar day $lunarDay")

    fun lunarWaveLabel(wave: TarotLunarWave, lang: AppLanguage): String = when (wave) {
        TarotLunarWave.NEW_SEEDING -> pick(lang, "Посев", "New Moon seeding")
        TarotLunarWave.WAXING_BUILDING -> pick(lang, "Рост", "Waxing")
        TarotLunarWave.FULL_ILLUMINATION -> pick(lang, "Полнолуние", "Full Moon")
        TarotLunarWave.WANING_RELEASE -> pick(lang, "Убывание", "Waning")
    }

    fun underTodaysMoonDirected(
        refraction: TarotRefractionResult,
        lang: AppLanguage,
        personSeed: Long,
        localEpochDay: Int,
        position: Long = 0L,
        recentIds: Set<String> = emptySet(),
        replayIds: Set<String> = emptySet(),
    ): TarotDirectedSpreadText =
        if (lang == AppLanguage.RU) LunarTarotSpreadCopyRu.underTodaysMoonDirected(refraction, personSeed, localEpochDay, position, recentIds, replayIds)
        else LunarTarotSpreadCopyEn.underTodaysMoonDirected(refraction, personSeed, localEpochDay, position, recentIds, replayIds)

    @Deprecated("Use underTodaysMoonDirected with personSeed and localEpochDay.")
    fun underTodaysMoon(refraction: TarotRefractionResult, lang: AppLanguage, birthDayIndex: Int = 0, localDayIndex: Int = 0): String =
        if (lang == AppLanguage.RU) LunarTarotSpreadCopyRu.underTodaysMoon(refraction, birthDayIndex, localDayIndex)
        else LunarTarotSpreadCopyEn.underTodaysMoon(refraction, birthDayIndex, localDayIndex)

    fun stateOverlayDirected(
        refraction: TarotRefractionResult,
        lang: AppLanguage,
        personSeed: Long,
        localEpochDay: Int,
        position: Long = 0L,
        recentIds: Set<String> = emptySet(),
        replayIds: Set<String> = emptySet(),
    ): TarotDirectedSpreadText {
        val cal = refraction.activeCalibration ?: return TarotDirectedSpreadText("", emptyList())
        return if (lang == AppLanguage.RU) {
            LunarTarotSpreadCopyRu.stateOverlayDirected(cal, refraction.card, refraction.voice, refraction.isTurned, personSeed, localEpochDay, position, recentIds, replayIds)
        } else {
            LunarTarotSpreadCopyEn.stateOverlayDirected(cal, refraction.card, refraction.voice, refraction.isTurned, personSeed, localEpochDay, position, recentIds, replayIds)
        }
    }

    @Deprecated("Use stateOverlayDirected with refraction, personSeed, and localEpochDay.")
    fun stateOverlay(calibration: LunarCalibrationSnapshot, card: TarotCardMeta, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) LunarTarotSpreadCopyRu.stateOverlay(calibration, card, GuidanceVoice.WARM, false)
        else LunarTarotSpreadCopyEn.stateOverlay(calibration, card, GuidanceVoice.WARM, false)

    @Deprecated("Use stateOverlayDirected with personSeed and localEpochDay.")
    fun stateOverlay(refraction: TarotRefractionResult, lang: AppLanguage, birthDayIndex: Int = 0, localDayIndex: Int = 0): String {
        val cal = refraction.activeCalibration ?: return ""
        return if (lang == AppLanguage.RU) LunarTarotSpreadCopyRu.stateOverlay(cal, refraction.card, refraction.voice, refraction.isTurned, birthDayIndex, localDayIndex)
        else LunarTarotSpreadCopyEn.stateOverlay(cal, refraction.card, refraction.voice, refraction.isTurned, birthDayIndex, localDayIndex)
    }

    fun voiceFramingLeadDirected(
        voice: GuidanceVoice,
        arcanaIndex: Int,
        isTurned: Boolean,
        lang: AppLanguage,
        personSeed: Long,
        localEpochDay: Int,
        position: Long = 0L,
        recentIds: Set<String> = emptySet(),
        replayIds: Set<String> = emptySet(),
    ): TarotDirectedSpreadText =
        if (lang == AppLanguage.RU) LunarTarotSpreadCopyRu.voiceFramingLeadDirected(voice, arcanaIndex, isTurned, personSeed, localEpochDay, position, recentIds, replayIds)
        else LunarTarotSpreadCopyEn.voiceFramingLeadDirected(voice, arcanaIndex, isTurned, personSeed, localEpochDay, position, recentIds, replayIds)

    @Deprecated("Use voiceFramingLeadDirected with real arcanaIndex, personSeed, and localEpochDay (no gender).")
    fun voiceFramingLead(voice: GuidanceVoice, gender: ProfileGender, isTurned: Boolean, lang: AppLanguage, birthDayIndex: Int = 0, localDayIndex: Int = 0): String =
        if (lang == AppLanguage.RU) LunarTarotSpreadCopyRu.voiceFramingLead(voice, isTurned, birthDayIndex, localDayIndex)
        else LunarTarotSpreadCopyEn.voiceFramingLead(voice, isTurned, birthDayIndex, localDayIndex)

    fun spreadMeta(kind: TarotSpreadKind, lang: AppLanguage): TarotSpreadMetaCopy = when (kind) {
        TarotSpreadKind.MOMENT_PULSE -> TarotSpreadMetaCopy(kind, pick(lang, "Импульс момента", "Moment Pulse"), pick(lang, "Одна карта на здесь и сейчас", "One card for right now"), pick(lang, "1 карта", "1 card"), pick(lang, "Что главное прямо сейчас?", "What matters most right now?"))
        TarotSpreadKind.FORK_IN_PATH -> TarotSpreadMetaCopy(kind, pick(lang, "Развилка пути", "Fork in the Path"), pick(lang, "Сравнение двух направлений", "Comparing two directions"), pick(lang, "3 карты", "3 cards"), pick(lang, "Путь А, путь Б и критерий выбора", "Path A, Path B, and criterion"))
        TarotSpreadKind.POINT_OF_CLARITY -> TarotSpreadMetaCopy(kind, pick(lang, "Точка ясности", "Point of Clarity"), pick(lang, "Суть, тень и первый шаг", "Essence, shadow, and next step"), pick(lang, "3 карты", "3 cards"), pick(lang, "Увидеть ситуацию целиком", "See the situation clearly"))
        TarotSpreadKind.DIALOGUE_BOUNDARIES -> TarotSpreadMetaCopy(kind, pick(lang, "Диалог и границы", "Dialogue & Boundaries"), pick(lang, "Вы, другой человек и мост", "You, the other, and the bridge"), pick(lang, "3 карты", "3 cards"), pick(lang, "Увидеть позиции сторон в разговоре", "See both sides of the conversation"))
        TarotSpreadKind.LUNAR_THRESHOLD -> TarotSpreadMetaCopy(kind, pick(lang, "Лунный порог", "Lunar Threshold"), pick(lang, "Расклад по текущей фазе Луны", "Adapted to current lunar phase"), pick(lang, "3 карты", "3 cards"), pick(lang, "Сверить свой шаг с течением фазы", "Align with today's lunar wave"))
        TarotSpreadKind.SMALL_CROSS -> TarotSpreadMetaCopy(kind, pick(lang, "Малый крест", "Small Cross"), pick(lang, "Классический крест из четырёх карт", "Classical four-card cross"), pick(lang, "4 карты", "4 cards"), pick(lang, "Суть, опора, помеха и вероятный вектор итога", "Core, support, challenge, and probable trajectory"))
    }

    fun allSpreads(lang: AppLanguage): List<TarotSpreadMetaCopy> =
        TarotSpreadKind.entries.map { spreadMeta(it, lang) }

    private val SLOT_LABELS = mapOf(
        "moment_anchor" to ("Якорь момента" to "Moment Anchor"),
        "fork_path_a" to ("Путь А" to "Path A"),
        "fork_path_b" to ("Путь Б" to "Path B"),
        "fork_criterion" to ("Критерий" to "Criterion"),
        "clarity_essence" to ("Суть" to "Essence"),
        "clarity_shadow" to ("Тень" to "Shadow"),
        "clarity_step" to ("Шаг" to "Next Step"),
        "dialogue_self" to ("Ваша позиция" to "Your Stance"),
        "dialogue_other" to ("Другая сторона" to "Other Side"),
        "dialogue_bridge" to ("Мост" to "Bridge"),
        "threshold_seed" to ("Семя" to "Seed"),
        "threshold_support" to ("Опора" to "Support"),
        "threshold_growth" to ("Рост" to "Growth"),
        "threshold_peak" to ("Пик" to "Peak"),
        "threshold_truth" to ("Ясность" to "Truth"),
        "threshold_harvest" to ("Урожай" to "Harvest"),
        "threshold_release" to ("Отпустить" to "Release"),
        "threshold_keep" to ("Сохранить" to "Keep"),
        "threshold_rest" to ("Покой" to "Rest"),
        "cross_essence" to ("Суть" to "Core"),
        "cross_support" to ("Опора" to "Support"),
        "cross_obstacle" to ("Помеха" to "Challenge"),
        "cross_outcome" to ("Итог" to "Outcome"),
    )

    fun slotLabel(slotKey: String, lang: AppLanguage): String =
        SLOT_LABELS[slotKey]?.let { (ru, en) -> pick(lang, ru, en) } ?: slotKey

    fun spreadSynthesisDirected(
        reading: TarotSpreadReading,
        lang: AppLanguage,
        personSeed: Long,
        localEpochDay: Int,
        position: Long = 0L,
        recentIds: Set<String> = emptySet(),
        replayIds: Set<String> = emptySet(),
    ): TarotDirectedSpreadText =
        if (lang == AppLanguage.RU) LunarTarotSpreadCopyRu.spreadSynthesisDirected(reading, personSeed, localEpochDay, position, recentIds, replayIds)
        else LunarTarotSpreadCopyEn.spreadSynthesisDirected(reading, personSeed, localEpochDay, position, recentIds, replayIds)

    @Deprecated("Use spreadSynthesisDirected with personSeed and localEpochDay.")
    fun spreadSynthesisDirected(reading: TarotSpreadReading, lang: AppLanguage, birthDayIndex: Int = 0, sequenceIndex: Int = 0, recentIds: Set<String> = emptySet()): TarotDirectedSpreadText =
        if (lang == AppLanguage.RU) LunarTarotSpreadCopyRu.spreadSynthesisDirected(reading, birthDayIndex, sequenceIndex, recentIds)
        else LunarTarotSpreadCopyEn.spreadSynthesisDirected(reading, birthDayIndex, sequenceIndex, recentIds)

    fun spreadSynthesisReplay(
        reading: TarotSpreadReading,
        lang: AppLanguage,
        voice: GuidanceVoice = reading.voice,
        usedVariantIds: List<String>,
    ): String = spreadSynthesisDirected(
        reading = reading.copy(voice = voice),
        lang = lang,
        personSeed = 0L,
        localEpochDay = 0,
        position = 0L,
        recentIds = emptySet(),
        replayIds = usedVariantIds.toSet(),
    ).text

    fun compactCrossExportText(
        reading: TarotSpreadReading,
        lang: AppLanguage,
        usedVariantIds: List<String> = emptyList(),
        question: String? = reading.question,
    ): String = LunarTarotCrossCopy.compactCrossText(reading, lang, usedVariantIds, question)

    fun compactSpreadExportText(
        reading: TarotSpreadReading,
        lang: AppLanguage,
        usedVariantIds: List<String> = emptyList(),
        question: String? = reading.question,
    ): String {
        if (reading.spreadKind == TarotSpreadKind.SMALL_CROSS && reading.cards.size >= 4) {
            return LunarTarotCrossCopy.compactCrossText(reading, lang, usedVariantIds, question)
        }
        val leadSlotList = if (lang == AppLanguage.RU) LunarTarotSpreadCopyRu.compactLead(reading)
        else LunarTarotSpreadCopyEn.compactLead(reading)
        return LunarTarotCrossCopy.compactThreeCardText(reading, lang, leadSlotList, usedVariantIds, question)
    }

    @Deprecated("Use spreadSynthesisDirected or spreadSynthesisReplay.")
    fun spreadSynthesis(reading: TarotSpreadReading, lang: AppLanguage): String =
        spreadSynthesisDirected(reading, lang, personSeed = 0L, localEpochDay = 0).text

    @Deprecated("Use spreadSynthesisDirected or spreadSynthesisReplay (gender does not affect Tarot text).")
    fun spreadSynthesis(reading: TarotSpreadReading, gender: ProfileGender, lang: AppLanguage): String =
        spreadSynthesisDirected(reading, lang, personSeed = 0L, localEpochDay = 0).text

    fun synodicInsight(analytics: TarotSynodicAnalytics, lang: AppLanguage): String =
        synodicInsight(analytics, GuidanceVoice.WARM, lang)

    fun synodicInsight(analytics: TarotSynodicAnalytics, voice: GuidanceVoice, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) LunarTarotSpreadCopyRu.synodicInsight(analytics, voice)
        else LunarTarotSpreadCopyEn.synodicInsight(analytics, voice)

    fun calibrationStateShortLabel(tag: CalibrationStateTag, lang: AppLanguage): String = when (tag) {
        CalibrationStateTag.ENERGIZED -> pick(lang, "Подъём", "Energized")
        CalibrationStateTag.STEADY -> pick(lang, "Ровный фон", "Steady")
        CalibrationStateTag.LOW_ENERGY -> pick(lang, "Нехватка сил", "Low energy")
        CalibrationStateTag.STUCK -> pick(lang, "Застой", "Stuck / Procrastination")
        CalibrationStateTag.ANXIOUS -> pick(lang, "Тревога", "Anxious")
        CalibrationStateTag.CONFLICT -> pick(lang, "Разлад", "Conflict / Hurt")
        CalibrationStateTag.UNCERTAIN -> pick(lang, "Неясность", "Uncertain")
    }

    fun searchableText(index: Int, lang: AppLanguage): String {
        val copy = arcana(index, lang)
        val meta = TarotDeckCatalog.metaFor(index)
        return "${copy.romanNumeral} ${meta.index} ${copy.title} ${copy.archetypeKeywords} ${elementLabel(meta.element, lang)} ${copy.planetaryLabel}"
    }
}
