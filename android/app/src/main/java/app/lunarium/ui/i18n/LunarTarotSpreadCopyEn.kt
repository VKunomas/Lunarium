package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.LunarTarotAntiRepeatDirector
import app.lunarium.domain.astronomy.LunarTarotCrossMethodology
import app.lunarium.domain.astronomy.TarotCardMeta
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotRefractionResult
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.astronomy.TarotSpreadReading
import app.lunarium.domain.astronomy.TarotSynodicAnalytics

internal object LunarTarotSpreadCopyEn {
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
        variants = LunarTarotSynthesisPoolsEnB.voiceFramingDailyVariants(voice, isTurned),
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
        variants = LunarTarotSynthesisPoolsEnB.voiceFramingDailyVariants(voice, isTurned),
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
            variants = LunarTarotSynthesisPoolsEnB.dailyMoonVoiceActionVariants(refraction.voice),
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
            variants = LunarTarotSynthesisPoolsEnB.dailyMoonVoiceActionVariants(refraction.voice),
            birthDayIndex = birthDayIndex,
            localDayIndex = localDayIndex,
            arcanaIndex = refraction.card.index,
        )
        return formatUnderTodaysMoon(refraction, voiceAction)
    }

    private fun formatUnderTodaysMoon(refraction: TarotRefractionResult, voiceAction: String): String {
        val waveEn = when (refraction.lunarWave) {
            TarotLunarWave.NEW_SEEDING -> "New Moon seeding"
            TarotLunarWave.WAXING_BUILDING -> "Waxing Moon"
            TarotLunarWave.FULL_ILLUMINATION -> "Full Moon"
            TarotLunarWave.WANING_RELEASE -> "Waning Moon"
        }
        val affinityCue = if (refraction.waveMatchesAffinity) {
            when (refraction.readingStyle) {
                TarotReadingStyle.ARCHETYPAL -> "the archetype matches today's phase"
                TarotReadingStyle.CLASSICAL -> "classical symbolism sits in tune with the Moon"
                TarotReadingStyle.MYSTIC -> "the card's omen and lunar tide move in the same breath"
            }
        } else {
            when (refraction.readingStyle) {
                TarotReadingStyle.ARCHETYPAL -> "the card balances the mood of the phase"
                TarotReadingStyle.CLASSICAL -> "the emblem acts as a counterweight to today's phase"
                TarotReadingStyle.MYSTIC -> "the card adds a quiet counter-tone to the lunar tide"
            }
        }
        val resonanceCue = when {
            refraction.resonancePercent >= 70 -> "strong resonance ${refraction.resonancePercent}%"
            refraction.resonancePercent >= 40 -> "steady resonance ${refraction.resonancePercent}%"
            else -> "quiet background ${refraction.resonancePercent}%"
        }
        return "$waveEn · Lunar day ${refraction.lunarDay} ($resonanceCue): $affinityCue. $voiceAction"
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
            variants = LunarTarotSynthesisPoolsEnB.stateLensVariants(voice, isTurned),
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
            variants = LunarTarotSynthesisPoolsEnB.stateLensVariants(voice, isTurned),
            birthDayIndex = birthDayIndex,
            localDayIndex = localDayIndex,
            arcanaIndex = card.index,
        )
        return "${stateOverlayCore(calibration, card)}. $lensTail"
    }

    private fun stateOverlayCore(calibration: LunarCalibrationSnapshot, card: TarotCardMeta): String {
        val elemEn = LunarTarotCopy.elementLabel(card.element, AppLanguage.EN)
        return when (calibration.stateTag) {
            CalibrationStateTag.ENERGIZED -> "While energized, $elemEn turns drive into clean results if you skip scattering"
            CalibrationStateTag.STEADY -> "In a steady state, $elemEn keeps progress even without swings"
            CalibrationStateTag.LOW_ENERGY -> "On low energy, $elemEn favors small steps and saving reserves"
            CalibrationStateTag.STUCK -> "When stuck, $elemEn says drop perfectionism and start a rough draft"
            CalibrationStateTag.ANXIOUS -> "Amid anxiety, $elemEn restores order through simple rules and a pause"
            CalibrationStateTag.CONFLICT -> "In conflict or hurt, $elemEn separates stung feelings from the issue itself"
            CalibrationStateTag.UNCERTAIN -> "In uncertainty, $elemEn offers one testable marker for today"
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
                reading, AppLanguage.EN, personSeed, localEpochDay, position, recentIds, replayIds,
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
                reading, AppLanguage.EN, birthDayIndex, sequenceIndex, recentIds,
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
        val meta = "${LunarTarotCrossCopy.waveParenLabel(reading, AppLanguage.EN)}, ${LunarTarotCrossCopy.elementPhrase(reading, AppLanguage.EN)}"
        val parts = mutableListOf(LunarTarotCrossCopy.appendLeadMeta(formatLead(reading), meta, AppLanguage.EN))
        parts += picker.pick(
            "spread_pattern",
            LunarTarotSynthesisPoolsEnB.patternVariants(reading.pattern),
        )
        parts += LunarTarotCrossCopy.threeCardDynamicsParts(reading, AppLanguage.EN, picker)
        parts += picker.pick(
            "spread_style",
            LunarTarotSynthesisPoolsEnB.styleSpreadVariants(reading.readingStyle),
        )
        reading.calibrationState?.let { state ->
            parts += picker.pick("state_note", LunarTarotCrossCopy.stateNoteVariants(state, AppLanguage.EN))
        }
        parts += picker.pick(
            "spread_voice",
            LunarTarotSynthesisPoolsEnB.voiceClosingSpreadVariants(reading.voice),
        )
        return TarotDirectedSpreadText(parts.joinToString(" "), picker.usedIds())
    }

    internal fun compactLead(reading: TarotSpreadReading): String = formatLead(reading, includeQuestion = false)

    fun synodicInsight(analytics: TarotSynodicAnalytics, voice: GuidanceVoice): String {
        if (analytics.totalEntries == 0) {
            return when (voice) {
                GuidanceVoice.PRECISE -> "No entries saved in this cycle yet—your first card sets the baseline."
                GuidanceVoice.WARM -> "Your cycle Mirror is still blank; save today's card to begin seeing the pattern."
                GuidanceVoice.FOCUSED -> "0 cycle entries—save a daily card or spread to start logging."
            }
        }
        val topText = if (analytics.topArcana.isNotEmpty()) {
            analytics.topArcana.joinToString(", ") { (idx, cnt) ->
                "${LunarTarotCopy.arcana(idx, AppLanguage.EN).title} (${cnt}×)"
            }
        } else "no repeats yet"
        val elemText = analytics.dominantElement?.let {
            LunarTarotCopy.elementLabel(it, AppLanguage.EN).lowercase()
        } ?: "balanced"
        val stateLink = analytics.stateTopArcana.entries.firstOrNull()?.let { (st, idx) ->
            " Under '${LunarTarotCopy.calibrationStateShortLabel(st, AppLanguage.EN)}', ${LunarTarotCopy.arcana(idx, AppLanguage.EN).title} appeared most."
        }.orEmpty()
        val split = "waxing ${analytics.waxingCount} / waning ${analytics.waningCount}"
        val resLine = "${analytics.resonatedCount} resonated, ${analytics.differentCount} different across ${analytics.totalEntries}"
        return when (voice) {
            GuidanceVoice.PRECISE -> "Cycle (${analytics.totalEntries} entries, $split): most frequent — $topText; element — $elemText; $resLine.$stateLink"
            GuidanceVoice.WARM -> "Cycle pattern ($split): $topText returned most often in $elemText energy ($resLine).$stateLink"
            GuidanceVoice.FOCUSED -> "Cycle summary ($split): top arcana $topText, leading element $elemText, $resLine.$stateLink"
        }
    }

    private fun formatLead(reading: TarotSpreadReading, includeQuestion: Boolean = true): String {
        val questionLead = if (includeQuestion) {
            reading.question.trim().takeIf { it.isNotEmpty() }?.let { "On \"$it\": " }.orEmpty()
        } else ""
        val cards = reading.cards
        val cardText = { idx: Int ->
            val drawn = cards[idx]
            val title = LunarTarotCopy.arcana(drawn.arcanaIndex, AppLanguage.EN).title
            "$title${if (drawn.isTurned) " (turned)" else ""}"
        }
        val positional = when {
            reading.spreadKind == TarotSpreadKind.MOMENT_PULSE && cards.isNotEmpty() -> {
                val s0 = LunarTarotCopy.slotLabel(cards[0].slotKey, AppLanguage.EN)
                "$s0 — ${cardText(0)} sets the tone of the moment"
            }
            reading.spreadKind == TarotSpreadKind.FORK_IN_PATH && cards.size >= 3 -> {
                val s0 = LunarTarotCopy.slotLabel(cards[0].slotKey, AppLanguage.EN)
                val s1 = LunarTarotCopy.slotLabel(cards[1].slotKey, AppLanguage.EN)
                val s2 = LunarTarotCopy.slotLabel(cards[2].slotKey, AppLanguage.EN)
                "$s0 opens through ${cardText(0)}, $s1 through ${cardText(1)}, and $s2 weighs them via ${cardText(2)}"
            }
            reading.spreadKind == TarotSpreadKind.POINT_OF_CLARITY && cards.size >= 3 -> {
                val s0 = LunarTarotCopy.slotLabel(cards[0].slotKey, AppLanguage.EN)
                val s1 = LunarTarotCopy.slotLabel(cards[1].slotKey, AppLanguage.EN)
                val s2 = LunarTarotCopy.slotLabel(cards[2].slotKey, AppLanguage.EN)
                "$s0 is ${cardText(0)}, $s1 hides the snag in ${cardText(1)}, and $s2 points to ${cardText(2)}"
            }
            reading.spreadKind == TarotSpreadKind.DIALOGUE_BOUNDARIES && cards.size >= 3 -> {
                val s0 = LunarTarotCopy.slotLabel(cards[0].slotKey, AppLanguage.EN)
                val s1 = LunarTarotCopy.slotLabel(cards[1].slotKey, AppLanguage.EN)
                val s2 = LunarTarotCopy.slotLabel(cards[2].slotKey, AppLanguage.EN)
                "$s0 speaks as ${cardText(0)}, $s1 answers as ${cardText(1)}, and the $s2 between you is ${cardText(2)}"
            }
            reading.spreadKind == TarotSpreadKind.LUNAR_THRESHOLD && cards.size >= 3 -> {
                val s0 = LunarTarotCopy.slotLabel(cards[0].slotKey, AppLanguage.EN)
                val s1 = LunarTarotCopy.slotLabel(cards[1].slotKey, AppLanguage.EN)
                val s2 = LunarTarotCopy.slotLabel(cards[2].slotKey, AppLanguage.EN)
                "Across the lunar threshold: $s0 — ${cardText(0)}, $s1 — ${cardText(1)}, $s2 — ${cardText(2)}"
            }
            else -> cards.joinToString(", ") { drawn ->
                "${LunarTarotCopy.slotLabel(drawn.slotKey, AppLanguage.EN)}: ${LunarTarotCopy.arcana(drawn.arcanaIndex, AppLanguage.EN).title}${if (drawn.isTurned) " (turned)" else ""}"
            }
        }
        return "$questionLead$positional"
    }
}
