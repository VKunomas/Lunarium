package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.LunarTarotAntiRepeatDirector
import app.lunarium.domain.astronomy.LunarTarotCrossMethodology
import app.lunarium.domain.astronomy.TarotCardMeta
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotRefractionResult
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.astronomy.TarotSpreadReading
import app.lunarium.domain.astronomy.TarotSynodicAnalytics

internal object LunarTarotSpreadCopyRu {
    fun voiceFramingLeadDirected(
        voice: GuidanceVoice,
        arcanaIndex: Int,
        isTurned: Boolean,
        personSeed: Long,
        localEpochDay: Int,
        position: Long = 0L,
        recentIds: Set<String> = emptySet(),
        replayIds: Set<String> = emptySet(),
    ): TarotDirectedSpreadText = LunarTarotCrossCopy.pickDailyDirected(
        blockKey = "daily_voice_lead",
        variants = LunarTarotSynthesisPoolsRuB.voiceFramingDailyVariants(voice, isTurned),
        personSeed = personSeed,
        localEpochDay = localEpochDay,
        arcanaIndex = arcanaIndex,
        isTurned = isTurned,
        recentIds = recentIds,
        position = position,
        replayIds = replayIds,
    )

    @Deprecated("Use voiceFramingLeadDirected with real arcanaIndex, personSeed, and localEpochDay.")
    fun voiceFramingLead(
        voice: GuidanceVoice,
        isTurned: Boolean,
        birthDayIndex: Int = 0,
        localDayIndex: Int = 0,
    ): String = LunarTarotCrossCopy.pickDaily(
        blockKey = "daily_voice_lead",
        variants = LunarTarotSynthesisPoolsRuB.voiceFramingDailyVariants(voice, isTurned),
        birthDayIndex = birthDayIndex,
        localDayIndex = localDayIndex,
        arcanaIndex = if (isTurned) 1 else 0,
    )

    fun underTodaysMoonDirected(
        refraction: TarotRefractionResult,
        personSeed: Long,
        localEpochDay: Int,
        position: Long = 0L,
        recentIds: Set<String> = emptySet(),
        replayIds: Set<String> = emptySet(),
    ): TarotDirectedSpreadText {
        val voiceAction = LunarTarotCrossCopy.pickDailyDirected(
            blockKey = "daily_moon_voice",
            variants = LunarTarotSynthesisPoolsRuB.dailyMoonVoiceActionVariants(refraction.voice),
            personSeed = personSeed,
            localEpochDay = localEpochDay,
            arcanaIndex = refraction.card.index,
            isTurned = refraction.isTurned,
            recentIds = recentIds,
            position = position,
            replayIds = replayIds,
        )
        return TarotDirectedSpreadText(
            text = formatUnderTodaysMoon(refraction, voiceAction.text),
            usedVariantIds = voiceAction.usedVariantIds,
        )
    }

    @Deprecated("Use underTodaysMoonDirected with personSeed and localEpochDay.")
    fun underTodaysMoon(
        refraction: TarotRefractionResult,
        birthDayIndex: Int = 0,
        localDayIndex: Int = 0,
    ): String {
        val voiceAction = LunarTarotCrossCopy.pickDaily(
            blockKey = "daily_moon_voice",
            variants = LunarTarotSynthesisPoolsRuB.dailyMoonVoiceActionVariants(refraction.voice),
            birthDayIndex = birthDayIndex,
            localDayIndex = localDayIndex,
            arcanaIndex = refraction.card.index,
        )
        return formatUnderTodaysMoon(refraction, voiceAction)
    }

    private fun formatUnderTodaysMoon(refraction: TarotRefractionResult, voiceAction: String): String {
        val waveRu = when (refraction.lunarWave) {
            TarotLunarWave.NEW_SEEDING -> "Волна посева"
            TarotLunarWave.WAXING_BUILDING -> "Волна роста"
            TarotLunarWave.FULL_ILLUMINATION -> "Полнолуние"
            TarotLunarWave.WANING_RELEASE -> "Волна завершения"
        }
        val affinityCue = if (refraction.waveMatchesAffinity) {
            when (refraction.readingStyle) {
                TarotReadingStyle.ARCHETYPAL -> "архетип карты совпадает с тоном фазы"
                TarotReadingStyle.CLASSICAL -> "традиционный образ карты ложится в лад с фазой"
                TarotReadingStyle.MYSTIC -> "знак карты и лунная волна звучат в одном ритме"
            }
        } else {
            when (refraction.readingStyle) {
                TarotReadingStyle.ARCHETYPAL -> "карта выравнивает внутреннее настроение дня"
                TarotReadingStyle.CLASSICAL -> "символ карты выступает противовесом текущей фазе"
                TarotReadingStyle.MYSTIC -> "образ карты вносит тихий встречный тон в фазу"
            }
        }
        val resonanceCue = when {
            refraction.resonancePercent >= 70 -> "сильный отклик ${refraction.resonancePercent}%"
            refraction.resonancePercent >= 40 -> "ровный отклик ${refraction.resonancePercent}%"
            else -> "тихий фон ${refraction.resonancePercent}%"
        }
        return "$waveRu · ${refraction.lunarDay}-й лунный день ($resonanceCue): $affinityCue. $voiceAction"
    }

    fun stateOverlayDirected(
        calibration: LunarCalibrationSnapshot,
        card: TarotCardMeta,
        voice: GuidanceVoice,
        isTurned: Boolean,
        personSeed: Long,
        localEpochDay: Int,
        position: Long = 0L,
        recentIds: Set<String> = emptySet(),
        replayIds: Set<String> = emptySet(),
    ): TarotDirectedSpreadText {
        val lensTail = LunarTarotCrossCopy.pickDailyDirected(
            blockKey = "state_lens",
            variants = LunarTarotSynthesisPoolsRuB.stateLensVariants(voice, isTurned),
            personSeed = personSeed,
            localEpochDay = localEpochDay,
            arcanaIndex = card.index,
            isTurned = isTurned,
            recentIds = recentIds,
            position = position,
            replayIds = replayIds,
        )
        return TarotDirectedSpreadText(
            text = "${stateOverlayCore(calibration, card)}. ${lensTail.text}",
            usedVariantIds = lensTail.usedVariantIds,
        )
    }

    @Deprecated("Use stateOverlayDirected with personSeed and localEpochDay.")
    fun stateOverlay(
        calibration: LunarCalibrationSnapshot,
        card: TarotCardMeta,
        voice: GuidanceVoice,
        isTurned: Boolean,
        birthDayIndex: Int = 0,
        localDayIndex: Int = 0,
    ): String {
        val lensTail = LunarTarotCrossCopy.pickDaily(
            blockKey = "state_lens",
            variants = LunarTarotSynthesisPoolsRuB.stateLensVariants(voice, isTurned),
            birthDayIndex = birthDayIndex,
            localDayIndex = localDayIndex,
            arcanaIndex = card.index,
        )
        return "${stateOverlayCore(calibration, card)}. $lensTail"
    }

    private fun stateOverlayCore(calibration: LunarCalibrationSnapshot, card: TarotCardMeta): String {
        val elemRu = elementPhraseRu(card.element)
        return when (calibration.stateTag) {
            CalibrationStateTag.ENERGIZED -> "На подъёме $elemRu быстро переводит замысел в дело, если не хвататься за всё сразу"
            CalibrationStateTag.STEADY -> "В ровном состоянии $elemRu помогает удержать устойчивый ход без рывков"
            CalibrationStateTag.LOW_ENERGY -> "При нехватке сил $elemRu советует действовать малыми шагами и беречь запас"
            CalibrationStateTag.STUCK -> "При застое $elemRu помогает ослабить перфекционизм и начать с простого наброска"
            CalibrationStateTag.ANXIOUS -> "На фоне тревоги $elemRu возвращает ясность через простые правила и паузу"
            CalibrationStateTag.CONFLICT -> "В разладе или обиде $elemRu помогает отделить задетые чувства от сути спора"
            CalibrationStateTag.UNCERTAIN -> "В неясности $elemRu задаёт один проверяемый ориентир на сегодняшний день"
        }
    }

    fun spreadSynthesisDirected(
        reading: TarotSpreadReading,
        personSeed: Long,
        localEpochDay: Int,
        position: Long = 0L,
        recentIds: Set<String> = emptySet(),
        replayIds: Set<String> = emptySet(),
    ): TarotDirectedSpreadText {
        if (reading.spreadKind == TarotSpreadKind.SMALL_CROSS && reading.cards.size >= 4) {
            return LunarTarotCrossCopy.smallCrossDirected(
                reading, AppLanguage.RU, personSeed, localEpochDay, position, recentIds, replayIds,
            )
        }
        val seed = LunarTarotAntiRepeatDirector.computeSpreadSeed(reading, personSeed, localEpochDay)
        val mood = LunarTarotCrossMethodology.moodOf(reading)
        val picker = LunarTarotCrossCopy.BlockPicker(seed, recentIds, mood, replayIds, position)
        return buildSpread(reading, picker)
    }

    @Deprecated("Use spreadSynthesisDirected with personSeed and localEpochDay.")
    fun spreadSynthesisDirected(
        reading: TarotSpreadReading,
        birthDayIndex: Int = 0,
        sequenceIndex: Int = 0,
        recentIds: Set<String> = emptySet(),
    ): TarotDirectedSpreadText {
        if (reading.spreadKind == TarotSpreadKind.SMALL_CROSS && reading.cards.size >= 4) {
            return LunarTarotCrossCopy.smallCrossDirected(
                reading, AppLanguage.RU, birthDayIndex, sequenceIndex, recentIds,
            )
        }
        val seed = LunarTarotAntiRepeatDirector.computeSpreadSeed(reading, birthDayIndex, sequenceIndex)
        val mood = LunarTarotCrossMethodology.moodOf(reading)
        val picker = LunarTarotCrossCopy.BlockPicker(seed, recentIds, mood)
        return buildSpread(reading, picker)
    }

    private fun buildSpread(
        reading: TarotSpreadReading,
        picker: LunarTarotCrossCopy.BlockPicker,
    ): TarotDirectedSpreadText {
        val meta = "${LunarTarotCrossCopy.waveParenLabel(reading, AppLanguage.RU)}, ${LunarTarotCrossCopy.elementPhrase(reading, AppLanguage.RU)}"
        val parts = mutableListOf(LunarTarotCrossCopy.appendLeadMeta(formatLead(reading), meta, AppLanguage.RU))
        parts += picker.pick(
            "spread_pattern",
            LunarTarotSynthesisPoolsRuB.patternVariants(reading.pattern),
        )
        parts += LunarTarotCrossCopy.threeCardDynamicsParts(reading, AppLanguage.RU, picker)
        parts += picker.pick(
            "spread_style",
            LunarTarotSynthesisPoolsRuB.styleSpreadVariants(reading.readingStyle),
        )
        reading.calibrationState?.let { state ->
            parts += picker.pick("state_note", LunarTarotCrossCopy.stateNoteVariants(state, AppLanguage.RU))
        }
        parts += picker.pick(
            "spread_voice",
            LunarTarotSynthesisPoolsRuB.voiceClosingSpreadVariants(reading.voice),
        )
        return TarotDirectedSpreadText(parts.joinToString(" "), picker.usedIds())
    }

    internal fun compactLead(reading: TarotSpreadReading): String = formatLead(reading, includeQuestion = false)

    fun synodicInsight(analytics: TarotSynodicAnalytics, voice: GuidanceVoice): String {
        if (analytics.totalEntries == 0) {
            return when (voice) {
                GuidanceVoice.PRECISE -> "В этом цикле записей пока нет — первая карта задаст точку отсчёта."
                GuidanceVoice.WARM -> "Зеркало цикла ещё пустое: сохраните первую карту дня, чтобы увидеть свой узор."
                GuidanceVoice.FOCUSED -> "За этот цикл записей пока нет — сохраните карту дня или расклад для наблюдений."
            }
        }
        val topText = if (analytics.topArcana.isNotEmpty()) {
            analytics.topArcana.joinToString(", ") { (idx, cnt) ->
                "${LunarTarotCopy.arcana(idx, AppLanguage.RU).title} ($cnt×)"
            }
        } else "без повторов"
        val elemText = analytics.dominantElement?.let {
            LunarTarotCopy.elementLabel(it, AppLanguage.RU).lowercase()
        } ?: "смешанная"
        val stateLink = analytics.stateTopArcana.entries.firstOrNull()?.let { (st, idx) ->
            " При отметке «${LunarTarotCopy.calibrationStateShortLabel(st, AppLanguage.RU)}» чаще приходил аркан «${LunarTarotCopy.arcana(idx, AppLanguage.RU).title}»."
        }.orEmpty()
        val split = "рост ${analytics.waxingCount} / убыль ${analytics.waningCount}"
        val resLine = "отклик: ${analytics.resonatedCount} «срезонировало», ${analytics.differentCount} «иначе» из ${analytics.totalEntries}"
        return when (voice) {
            GuidanceVoice.PRECISE -> "Цикл (записей: ${analytics.totalEntries}; $split): чаще других — $topText; стихия — $elemText; $resLine.$stateLink"
            GuidanceVoice.WARM -> "Узор цикла ($split): чаще других рядом оказывались $topText, ведущая стихия — $elemText ($resLine).$stateLink"
            GuidanceVoice.FOCUSED -> "Сводка цикла ($split): частые арканы — $topText, ведущая стихия — $elemText, $resLine.$stateLink"
        }
    }

    private fun elementPhraseRu(element: TarotElement): String = when (element) {
        TarotElement.FIRE -> "стихия Огня"
        TarotElement.WATER -> "стихия Воды"
        TarotElement.AIR -> "стихия Воздуха"
        TarotElement.EARTH -> "стихия Земли"
    }

    private fun formatLead(reading: TarotSpreadReading, includeQuestion: Boolean = true): String {
        val questionLead = if (includeQuestion) {
            reading.question.trim().takeIf { it.isNotEmpty() }?.let { "На вопрос «$it»: " }.orEmpty()
        } else ""
        val cards = reading.cards
        val cardText = { idx: Int ->
            val drawn = cards[idx]
            val title = LunarTarotCopy.arcana(drawn.arcanaIndex, AppLanguage.RU).title
            "«$title»${if (drawn.isTurned) " (обр.)" else ""}"
        }
        val positional = when {
            reading.spreadKind == TarotSpreadKind.MOMENT_PULSE && cards.isNotEmpty() -> {
                val s0 = LunarTarotCopy.slotLabel(cards[0].slotKey, AppLanguage.RU)
                "$s0 — ${cardText(0)} задаёт основной тон часа"
            }
            reading.spreadKind == TarotSpreadKind.LUNAR_THRESHOLD && cards.size >= 3 -> {
                val s0 = LunarTarotCopy.slotLabel(cards[0].slotKey, AppLanguage.RU)
                val s1 = LunarTarotCopy.slotLabel(cards[1].slotKey, AppLanguage.RU)
                val s2 = LunarTarotCopy.slotLabel(cards[2].slotKey, AppLanguage.RU)
                "На пороге фазы: $s0 — ${cardText(0)}; $s1 — ${cardText(1)}; $s2 — ${cardText(2)}"
            }
            else -> cards.joinToString("; ") { drawn ->
                "${LunarTarotCopy.slotLabel(drawn.slotKey, AppLanguage.RU)} — «${LunarTarotCopy.arcana(drawn.arcanaIndex, AppLanguage.RU).title}»${if (drawn.isTurned) " (обр.)" else ""}"
            }
        }
        return "$questionLead$positional"
    }
}
