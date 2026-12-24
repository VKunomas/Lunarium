package app.lunarium.domain.companion

import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.copy.CopyPermutation
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.EnergyPolarity
import app.lunarium.domain.copy.LensManifest

/**
 * Pure-Kotlin 2–3-turn branching conversation engine for the adult Companion.
 * Guarantees varied time labels, multi-day episodic recall, honest RU/EN free-input fallback,
 * respectful 2-turn silence closure, 14-day Turn-1 non-repetition, and strict lens gating.
 */
object CompanionConversationEngine {
    fun pickTimeLabel(window: CompanionDayWindow, epochDay: Int, visitSeed: Int, isRu: Boolean): String {
        val openings = if (isRu) CompanionConversationOpeningsRu.POOL else CompanionConversationOpeningsEn.POOL
        val labels = openings.timeLabels[window].orEmpty()
        if (labels.isEmpty()) return if (isRu) "Сейчас" else "Now"
        val idx = ((epochDay * 31 + visitSeed * 7 + window.ordinal * 3) % labels.size + labels.size) % labels.size
        return labels[idx]
    }

    @Suppress("LongParameterList")
    fun startConversation(
        state: CompanionState,
        ctx: DailyPersonalContext,
        moon: MoonInfo,
        window: CompanionDayWindow,
        isRu: Boolean,
        yesterdayMirrorWord: String?,
        wakingFromSleep: Boolean,
        newStageMilestone: Int?,
        baseSelection: CompanionDialogueSelection,
    ): CompanionConversationSession {
        val openings = if (isRu) CompanionConversationOpeningsRu.POOL else CompanionConversationOpeningsEn.POOL
        val allowMystic = LensManifest.forModeKey(ctx.perceptionModeKey).allowArcanaBridge
        val visitSeed = state.activeDays.size + state.recentDialogueIds.size + state.recentEpisodes.size
        val timeLabel = pickTimeLabel(window, ctx.localEpochDay, visitSeed, isRu)
        val phaseBucket = lunarPhaseBucket(moon.nameIndex)
        val phaseLabel = openings.phaseLabels.getOrElse(((moon.nameIndex % 8) + 8) % 8) { "" }
        val forecastTense = ctx.criticalChannels.isNotEmpty() ||
            ctx.polarity == EnergyPolarity.RESTORE ||
            ctx.physicalPct <= -20 ||
            ctx.emotionalPct <= -20
        val options = if (forecastTense) openings.turn1OptionsTense else openings.turn1OptionsCalm
        val sessionId = "conv_${ctx.localEpochDay}_${window.key}_${state.archetype.key}_${visitSeed}"
        val recentSet = state.recentDialogueIds.toSet()

        // Priority 0/1: Awakening, stage milestone, or wake from lunar sleep reuse baseSelection text.
        if (baseSelection.tier <= 1 || wakingFromSleep || newStageMilestone != null) {
            val step = CompanionTurnStep(
                turnIndex = 0, promptId = baseSelection.id, text = baseSelection.text,
                options = options, allowFreeInput = true,
            )
            return CompanionConversationSession(
                sessionId = sessionId, archetype = state.archetype, window = window,
                timeLabel = timeLabel, phaseLabel = phaseLabel, recalledEpisode = null,
                currentTurn = step, usedPromptIds = listOf(baseSelection.id), forecastTense = forecastTense,
            )
        }

        // Priority 2: Multi-day episodic recall (open bridges preferred, quote-weaving when userNote present).
        val recallEp = CompanionTopicMatcher.findBestRecallEpisode(
            episodes = state.recentEpisodes, todayEpochDay = ctx.localEpochDay,
            lunarPhaseBucket = phaseBucket, window = window,
            recentDialogueIds = state.recentDialogueIds, topicAffinityScores = state.topicAffinityScores,
        )
        if (recallEp != null) {
            val recStep = buildRecallStep(recallEp, ctx.localEpochDay, state.archetype, openings, options, recentSet)
            if (recStep != null) {
                return CompanionConversationSession(
                    sessionId = sessionId, archetype = state.archetype, window = window,
                    timeLabel = timeLabel, phaseLabel = phaseLabel, recalledEpisode = recallEp,
                    currentTurn = recStep, usedPromptIds = listOf(recStep.promptId), forecastTense = forecastTense,
                )
            }
        }

        // Priority 3: Fresh non-repeating Turn-1 hook (with fallback across pools for 14-day same-window safety).
        val chosen = pickFreshHook(openings, isRu, window, state.archetype, allowMystic, recentSet, ctx)
        val step = CompanionTurnStep(
            turnIndex = 0, promptId = chosen.first, text = chosen.second,
            options = options, allowFreeInput = true,
        )
        return CompanionConversationSession(
            sessionId = sessionId, archetype = state.archetype, window = window,
            timeLabel = timeLabel, phaseLabel = phaseLabel, recalledEpisode = null,
            currentTurn = step, usedPromptIds = listOf(chosen.first), forecastTense = forecastTense,
        )
    }

    @Suppress("LongParameterList")
    fun advanceWithOption(
        session: CompanionConversationSession,
        option: CompanionReplyOption,
        state: CompanionState,
        ctx: DailyPersonalContext,
        moon: MoonInfo,
        isRu: Boolean,
    ): CompanionConversationSession {
        val branches = if (isRu) CompanionConversationBranchesRu.POOL else CompanionConversationBranchesEn.POOL
        val keepPrimaryTopic = session.currentTurn.turnIndex > 0 &&
            session.selectedTopic != null &&
            session.selectedTopic != CompanionTopicKind.UNKNOWN
        val updated = session.copy(
            userHistory = session.userHistory + option.label,
            selectedMood = if (keepPrimaryTopic) session.selectedMood ?: option.mood else option.mood,
            selectedTopic = if (keepPrimaryTopic) session.selectedTopic else option.topic,
        )
        if (session.currentTurn.turnIndex == 0) {
            if (option.closesImmediately || option.topic == CompanionTopicKind.NEED_SILENCE) {
                return buildSilenceClose(updated, branches, "t2_sil_${session.archetype.key}")
            }
            val isContrast = option.contrastWithForecast ||
                (session.forecastTense && (option.topic == CompanionTopicKind.QUIET_CALM || option.topic == CompanionTopicKind.UNEXPECTED_LIFT))
            val step = buildTurn2Step(updated, option.topic, branches, isContrast, customExcerpt = null, isRu = isRu)
            return updated.copy(currentTurn = step, usedPromptIds = updated.usedPromptIds + step.promptId)
        }
        return buildTurn3Session(updated, option.topic, branches, state, ctx, moon)
    }

    @Suppress("LongParameterList")
    fun advanceWithFreeInput(
        session: CompanionConversationSession,
        rawText: String,
        state: CompanionState,
        ctx: DailyPersonalContext,
        moon: MoonInfo,
        isRu: Boolean,
    ): CompanionConversationSession {
        val branches = if (isRu) CompanionConversationBranchesRu.POOL else CompanionConversationBranchesEn.POOL
        val excerpt = CompanionTopicMatcher.sanitizeUserExcerpt(rawText)
        val matchedTopic = CompanionTopicMatcher.matchTopic(rawText)
        val mood = CompanionTopicMatcher.inferMoodForTopic(matchedTopic)
        val updated = session.copy(
            userHistory = if (excerpt != null) session.userHistory + excerpt else session.userHistory,
            selectedMood = if (matchedTopic != CompanionTopicKind.UNKNOWN) mood else (session.selectedMood ?: mood),
            selectedTopic = if (matchedTopic != CompanionTopicKind.UNKNOWN) matchedTopic else (session.selectedTopic ?: CompanionTopicKind.UNKNOWN),
            customNote = excerpt ?: session.customNote,
        )
        if (session.currentTurn.turnIndex == 0) {
            if (matchedTopic == CompanionTopicKind.NEED_SILENCE) {
                return buildSilenceClose(updated, branches, "t2_sil_free_${session.archetype.key}")
            }
            if (matchedTopic == CompanionTopicKind.UNKNOWN) {
                val promptId = "t2_unk_${session.archetype.key}"
                val text = if (session.archetype == CompanionArchetype.FLOWER) branches.unknownFallbackFlower else branches.unknownFallbackCrystal
                val step = CompanionTurnStep(
                    turnIndex = 1, promptId = promptId, text = text,
                    options = branches.unknownClarifyOptions, allowFreeInput = false,
                )
                return updated.copy(currentTurn = step, usedPromptIds = updated.usedPromptIds + promptId)
            }
            val isContrast = session.forecastTense &&
                (matchedTopic == CompanionTopicKind.QUIET_CALM || matchedTopic == CompanionTopicKind.UNEXPECTED_LIFT)
            val step = buildTurn2Step(updated, matchedTopic, branches, isContrast, excerpt, isRu)
            return updated.copy(currentTurn = step, usedPromptIds = updated.usedPromptIds + step.promptId)
        }
        val finalTopic = if (matchedTopic != CompanionTopicKind.UNKNOWN) matchedTopic else (session.selectedTopic ?: CompanionTopicKind.QUIET_CALM)
        return buildTurn3Session(updated, finalTopic, branches, state, ctx, moon)
    }

    fun buildEpisodeToPersist(
        session: CompanionConversationSession,
        todayEpochDay: Int,
        lunarPhaseBucket: Int,
        dayYmd: String,
    ): CompanionEpisodeMemory {
        val idHash = (session.sessionId.hashCode() and 0xFFFF).toString(16)
        val normBucket = ((lunarPhaseBucket % 4) + 4) % 4
        return CompanionEpisodeMemory(
            id = "ep_${todayEpochDay}_${session.window.key}_$idHash",
            epochDay = todayEpochDay,
            ymd = dayYmd,
            windowKey = session.window.key,
            lunarPhaseBucket = normBucket,
            topicKey = (session.selectedTopic ?: CompanionTopicKind.UNKNOWN).key,
            moodKey = (session.selectedMood ?: CompanionMoodChip.CLEAR_CALM).key,
            archetypeKey = session.archetype.key,
            userNote = session.customNote,
            bridgePromptKey = session.currentTurn.bridgeTopic?.key ?: session.currentTurn.promptId,
            closed = session.currentTurn.isTerminal && session.currentTurn.bridgeTopic == null,
        )
    }

    fun lunarPhaseBucket(phaseIndex: Int): Int = when (((phaseIndex % 8) + 8) % 8) {
        0 -> 0; in 1..3 -> 1; 4 -> 2; else -> 3
    }

    private fun buildRecallStep(
        ep: CompanionEpisodeMemory,
        todayEpochDay: Int,
        archetype: CompanionArchetype,
        openings: CompanionOpeningPool,
        options: List<CompanionReplyOption>,
        recentSet: Set<String>,
    ): CompanionTurnStep? {
        val age = (todayEpochDay - ep.epochDay).coerceAtLeast(1)
        val prefixIdx = when (age) { 1 -> 0; 2 -> 1; in 3..4 -> 2; else -> 3 }
        val whenLabel = openings.timeDistancePrefixes.getOrElse(prefixIdx) { openings.timeDistancePrefixes.last() }
        val safeNote = CompanionTopicMatcher.sanitizeUserExcerpt(ep.userNote)
        val promptId = "rec_${ep.id}"
        if (promptId in recentSet) return null
        val text = if (safeNote != null) {
            val tpl = if (archetype == CompanionArchetype.FLOWER) openings.noteRecallFlower else openings.noteRecallCrystal
            tpl.replace("{when}", whenLabel).replace("{note}", safeNote)
        } else {
            val topic = CompanionTopicKind.fromKey(ep.topicKey)
            val tpl = openings.recallTemplates.firstOrNull { it.topic == topic && it.archetype == archetype }
                ?: openings.recallTemplates.firstOrNull { it.topic == topic }
                ?: return null
            tpl.template.replace("{when}", whenLabel)
        }
        return CompanionTurnStep(turnIndex = 0, promptId = promptId, text = text, options = options, allowFreeInput = true)
    }

    private fun pickFreshHook(
        openings: CompanionOpeningPool,
        isRu: Boolean,
        window: CompanionDayWindow,
        archetype: CompanionArchetype,
        allowMystic: Boolean,
        recentSet: Set<String>,
        ctx: DailyPersonalContext,
    ): Pair<String, String> {
        val allowed = openings.freshHooks.filter { allowMystic || !it.isMysticOnly }
        val sameWinArch = allowed.filter { it.window == window && it.archetype == archetype }
        val freshSameWinArch = sameWinArch.filterNot { it.id in recentSet }
        if (freshSameWinArch.isNotEmpty()) {
            val pick = pickBySeed(freshSameWinArch.size, ctx, window, 0x2201L)
            return freshSameWinArch[pick].let { it.id to it.text }
        }
        // Fallback 1: unused CompanionCopyPools scenes matching window & archetype (keeps 14-day pinned-window runs unique).
        val baseScenes = (if (isRu) CompanionCopyPoolsRu.SCENES else CompanionCopyPoolsEn.SCENES)
            .filter { (allowMystic || !it.isMysticOnly) && it.window == window && it.archetype == archetype }
            .filterNot { it.id in recentSet }
        if (baseScenes.isNotEmpty()) {
            val pick = pickBySeed(baseScenes.size, ctx, window, 0x2202L)
            return baseScenes[pick].let { it.id to it.text }
        }
        // Fallback 2: other unused hooks of the same archetype, then any unused allowed hook.
        val sameArchAny = allowed.filter { it.archetype == archetype && it.id !in recentSet }
        if (sameArchAny.isNotEmpty()) {
            val pick = pickBySeed(sameArchAny.size, ctx, window, 0x2203L)
            return sameArchAny[pick].let { it.id to it.text }
        }
        val baseArchAny = (if (isRu) CompanionCopyPoolsRu.SCENES else CompanionCopyPoolsEn.SCENES)
            .filter { (allowMystic || !it.isMysticOnly) && it.archetype == archetype && it.id !in recentSet }
        if (baseArchAny.isNotEmpty()) {
            val pick = pickBySeed(baseArchAny.size, ctx, window, 0x2204L)
            return baseArchAny[pick].let { it.id to it.text }
        }
        val fallbackPool = sameWinArch.ifEmpty { allowed }
        val pick = pickBySeed(fallbackPool.size, ctx, window, 0x2205L)
        return fallbackPool[pick].let { it.id to it.text }
    }

    private fun buildSilenceClose(
        session: CompanionConversationSession,
        branches: CompanionBranchPool,
        promptId: String,
    ): CompanionConversationSession {
        val text = if (session.archetype == CompanionArchetype.FLOWER) branches.silenceCloseFlower else branches.silenceCloseCrystal
        val step = CompanionTurnStep(
            turnIndex = 1, promptId = promptId, text = text,
            recommendedAction = CompanionActionHint.SILENCE, showMatchBar = true, isTerminal = true,
        )
        return session.copy(currentTurn = step, usedPromptIds = session.usedPromptIds + promptId)
    }

    private fun buildTurn2Step(
        session: CompanionConversationSession,
        topic: CompanionTopicKind,
        branches: CompanionBranchPool,
        isContrast: Boolean,
        customExcerpt: String?,
        isRu: Boolean,
    ): CompanionTurnStep {
        if (isContrast) {
            val text = if (session.archetype == CompanionArchetype.FLOWER) branches.contrastFlower else branches.contrastCrystal
            return CompanionTurnStep(
                turnIndex = 1, promptId = "t2_contrast_${session.archetype.key}", text = text,
                options = branches.turn2Options, allowFreeInput = true,
            )
        }
        val line = branches.turn2Reactions.firstOrNull { it.topic == topic && it.archetype == session.archetype }
            ?: branches.turn2Reactions.firstOrNull { it.topic == topic }
            ?: branches.turn2Reactions.first()
        val text = if (customExcerpt != null && customExcerpt.length <= 24 && line.text.length <= 102) {
            val quoted = if (isRu) "«$customExcerpt». " else "\"$customExcerpt\". "
            val merged = quoted + line.text
            if (merged.length <= 140) merged else line.text
        } else line.text
        return CompanionTurnStep(
            turnIndex = 1, promptId = line.id, text = text,
            options = branches.turn2Options, allowFreeInput = true,
        )
    }

    private fun buildTurn3Session(
        session: CompanionConversationSession,
        topic: CompanionTopicKind,
        branches: CompanionBranchPool,
        state: CompanionState,
        ctx: DailyPersonalContext,
        moon: MoonInfo,
    ): CompanionConversationSession {
        val allowTarot = LensManifest.forModeKey(ctx.perceptionModeKey).allowArcanaBridge
        val used = (state.recentDialogueIds + session.usedPromptIds).toSet()
        val archPool = branches.turn3Closures.filter { it.archetype == session.archetype }
        val topicMatch = archPool.filter { it.bridgeTopic == topic && it.id !in used }
        val freshArch = archPool.filterNot { it.id in used }
        val candidates = topicMatch.ifEmpty { freshArch.ifEmpty { archPool } }
        val idx = pickBySeed(candidates.size, ctx, session.window, 0x3301L + moon.nameIndex)
        val picked = candidates[idx]
        val gatedAction = if (picked.recommendedAction == CompanionActionHint.TAROT && !allowTarot) {
            if (session.archetype == CompanionArchetype.CRYSTAL || topic == CompanionTopicKind.HARD_CHOICE || topic == CompanionTopicKind.UNFINISHED_TASKS) {
                CompanionActionHint.BIORHYTHMS
            } else {
                CompanionActionHint.BREATHING
            }
        } else {
            picked.recommendedAction
        }
        val step = CompanionTurnStep(
            turnIndex = 2, promptId = picked.id, text = picked.text,
            recommendedAction = gatedAction, bridgeTopic = picked.bridgeTopic,
            showMatchBar = true, isTerminal = true,
        )
        return session.copy(currentTurn = step, usedPromptIds = session.usedPromptIds + picked.id)
    }

    private fun pickBySeed(size: Int, ctx: DailyPersonalContext, window: CompanionDayWindow, salt: Long): Int {
        if (size <= 1) return 0
        val seed = CopySeed.surfaceSeed(ctx.personSeed, CopySurface.COMPANION, ctx.localEpochDay, extra = window.ordinal.toLong() + salt)
        return CopyPermutation.bijectiveIndex(ctx.localEpochDay.toLong().and(Long.MAX_VALUE), size, seed)
    }
}
