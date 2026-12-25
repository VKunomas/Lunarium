package app.lunarium.domain.companion

import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.companion.memory.*
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.EnergyPolarity
import app.lunarium.domain.copy.LensManifest
import kotlin.math.floor

data class Wave8RoomSnapshot(
    val coreState: CompanionState, val microState: CompanionRoomMicroState, val closenessTier: ClosenessTier,
    val activeTraits: List<LearnedTrait>, val allTraits: List<LearnedTrait>, val quietFinds: List<SharedMilestone>,
    val recentEpisodes: List<MemoryEpisode>, val userName: String?,
    val stageProgressFraction: Float = 0f, val daysLeftForNextStage: Int = 0,
)

data class Wave8SessionState(
    val baseSession: CompanionConversationSession, val activeRecall: RecallCandidate? = null,
    val showHypothesisCheck: Boolean = false, val hypothesisResolved: Boolean = false,
    val quietFinaleAction: CompanionQuietFinaleAction? = null, val quietFinaleLabel: String? = null,
    val hypothesisLabels: HypothesisPromptLabels? = null, val turn2Family: Turn2ReplyFamily? = null,
    val activeTopic: CompanionTopicKind? = null, val isNewPatternHypothesis: Boolean = false,
)

/**
 * Pure-Kotlin Wave 8 runtime bridge unifying RecallRanker, BeatComposer, PatternMiner,
 * TraitLearner, and QuietFindsEngine behind one API. 1–2 light turns; free input closes in 1 reply.
 */
object CompanionWave8Bridge {
    private val OPEN_BRIDGE_TOPICS = setOf(
        CompanionTopicKind.UNFINISHED_TASKS, CompanionTopicKind.HEAVY_TALK, CompanionTopicKind.LOW_ENERGY,
        CompanionTopicKind.RACING_MIND, CompanionTopicKind.HARD_CHOICE, CompanionTopicKind.MIXED_WAVES,
    )
    private val QUICK_CLOSE_TOPICS = setOf(
        CompanionTopicKind.NEED_SILENCE, CompanionTopicKind.QUIET_CALM,
        CompanionTopicKind.UNEXPECTED_LIFT, CompanionTopicKind.SOCIAL_WARMTH,
    )
    private val CONTRAST_TOPICS = setOf(CompanionTopicKind.QUIET_CALM, CompanionTopicKind.UNEXPECTED_LIFT)

    @Suppress("LongParameterList")
    fun buildRoomSnapshot(
        repository: CompanionMemoryRepository, todayEpochDay: Long, window: CompanionDayWindow,
        forecastTense: Boolean, isFullMoon: Boolean, isPeakWindow: Boolean,
        userName: String? = null, recentEpisodesLimit: Int = 12,
    ): Wave8RoomSnapshot {
        val coreState = repository.loadCoreState()
        val allTraits = repository.listTraits()
        val microState = CompanionQuietFindsEngine.computeRoomMicroState(repository, todayEpochDay, window, forecastTense, isFullMoon, isPeakWindow)
        return Wave8RoomSnapshot(
            coreState, microState, microState.closenessTier,
            allTraits.filter { it.isActiveForSpeech(todayEpochDay) }, allTraits,
            repository.listMilestones(SharedMilestoneKind.QUIET_FIND), repository.listRecentEpisodes(recentEpisodesLimit),
            CompanionBeatComposer.sanitizeName(userName), CompanionEngine.stageProgressFraction(coreState),
            CompanionEngine.daysLeftForNextStageHint(coreState),
        )
    }

    @Suppress("LongParameterList")
    fun startWave8Conversation(
        repository: CompanionMemoryRepository, ctx: DailyPersonalContext, moon: MoonInfo,
        window: CompanionDayWindow, isRu: Boolean, userName: String? = null,
        yesterdayMirrorWord: String? = null, wakingFromSleep: Boolean = false,
        newStageMilestone: Int? = null, baseSelection: CompanionDialogueSelection? = null,
        recordCooldowns: Boolean = true,
    ): Wave8SessionState {
        val today = ctx.localEpochDay.toLong()
        val core = repository.loadCoreState()
        val openings = if (isRu) CompanionConversationOpeningsRu.POOL else CompanionConversationOpeningsEn.POOL
        val forecastTense = isForecastTense(ctx)
        val visitSeed = core.activeDays.size + core.recentDialogueIds.size + repository.countEpisodes()
        val scenario = CompanionOpeningScenarios.pick(window, forecastTense, moon.nameIndex == 4, ctx.localEpochDay + visitSeed, isRu)
        val options = scenario.options
        val timeLabel = CompanionConversationEngine.pickTimeLabel(window, ctx.localEpochDay, visitSeed, isRu)
        val phaseLabel = openings.phaseLabels.getOrElse(((moon.nameIndex % 8) + 8) % 8) { "" }
        val sessionId = "w8_${ctx.localEpochDay}_${window.key}_${core.archetype.key}_$visitSeed"
        if (baseSelection != null && (baseSelection.tier <= 1 || wakingFromSleep || newStageMilestone != null)) {
            val step = CompanionTurnStep(0, baseSelection.id, baseSelection.text, options, allowFreeInput = true, showMatchBar = false)
            return Wave8SessionState(CompanionConversationSession(sessionId, core.archetype, window, timeLabel, phaseLabel, null, step, usedPromptIds = listOf(baseSelection.id), forecastTense = forecastTense))
        }
        val ranking = CompanionRecallRanker.rankTopRecall(repository, today, CompanionConversationEngine.lunarPhaseBucket(moon.nameIndex), window)
        val mirror = CompanionBeatComposer.sanitizeMirrorWord(yesterdayMirrorWord)
        val recall = ranking.candidate?.let { if (it.anchorQuote == null && mirror != null) it.copy(anchorQuote = mirror) else it }
            ?: mirror?.let { RecallCandidate(RecallSourceKind.OPEN_BRIDGE, "mirror_$today", 1.0, today - 1L, anchorQuote = it) }
        val pair = CompanionBeatComposer.composeTurn1(buildTurnContext(repository, core, ctx, moon, window, isRu, userName, recall), repository, recordCooldowns)
        if (recordCooldowns && ranking.candidate != null) CompanionRecallRanker.recordRecallSurfaced(repository, ranking, today, window.key)
        val recalledEp = ranking.candidate?.takeIf { it.sourceKind == RecallSourceKind.OPEN_BRIDGE || it.sourceKind == RecallSourceKind.SYNODIC_PARALLEL }
            ?.let { repository.getEpisode(it.sourceId)?.toLegacyEpisode() }
        val openingText = CompanionOpeningScenarios.composeOpeningText(pair, scenario, recall?.anchorQuote, userName, isRu)
        val step = CompanionTurnStep(0, pair.pairHash, openingText, options, allowFreeInput = true, showMatchBar = false)
        val base = CompanionConversationSession(sessionId, core.archetype, window, timeLabel, phaseLabel, recalledEp, step, usedPromptIds = listOf(pair.pairHash), forecastTense = forecastTense)
        return Wave8SessionState(base, activeRecall = ranking.candidate, isNewPatternHypothesis = ranking.isNewPatternHypothesis && ranking.candidate != null)
    }

    @Suppress("LongParameterList")
    fun advanceWave8WithOption(
        sessionState: Wave8SessionState, option: CompanionReplyOption, repository: CompanionMemoryRepository,
        ctx: DailyPersonalContext, moon: MoonInfo, isRu: Boolean,
        userName: String? = null, mirrorWord: String? = null, recordCooldowns: Boolean = true,
    ): Wave8SessionState {
        val base = sessionState.baseSession
        val keepTopic = base.currentTurn.turnIndex > 0 && sessionState.activeTopic != null && sessionState.activeTopic != CompanionTopicKind.UNKNOWN
        val nextTopic = if (keepTopic) sessionState.activeTopic!! else option.topic
        val updated = base.copy(userHistory = base.userHistory + option.label, selectedMood = if (keepTopic) base.selectedMood ?: option.mood else option.mood, selectedTopic = nextTopic)
        val turnCtx = buildTurnContext(repository, repository.loadCoreState(), ctx, moon, base.window, isRu, userName, sessionState.activeRecall)
        return if (base.currentTurn.turnIndex == 0) {
            when {
                option.closesImmediately || option.topic == CompanionTopicKind.NEED_SILENCE ->
                    buildFinale(sessionState, updated, CompanionTopicKind.NEED_SILENCE, turnCtx, repository, isRu, recordCooldowns, silence = true, turnIndex = 1)
                option.topic in QUICK_CLOSE_TOPICS ->
                    buildFinale(sessionState, updated, option.topic, turnCtx, repository, isRu, recordCooldowns, silence = false, turnIndex = 1)
                else -> buildTurn2State(sessionState, updated, option.topic, turnCtx, repository, isRu, mirrorWord, option.contrastWithForecast || (base.forecastTense && option.topic in CONTRAST_TOPICS), recordCooldowns)
            }
        } else buildFinale(sessionState, updated, nextTopic, turnCtx, repository, isRu, recordCooldowns, silence = false, turnIndex = 2)
    }

    @Suppress("LongParameterList")
    fun advanceWave8WithFreeInput(
        sessionState: Wave8SessionState, rawText: String, repository: CompanionMemoryRepository,
        ctx: DailyPersonalContext, moon: MoonInfo, isRu: Boolean,
        userName: String? = null, recordCooldowns: Boolean = true,
    ): Wave8SessionState {
        val base = sessionState.baseSession
        val excerpt = CompanionTopicMatcher.sanitizeUserExcerpt(rawText)
        val mirror = CompanionBeatComposer.sanitizeMirrorWord(excerpt ?: rawText)
        val matched = CompanionTopicMatcher.matchTopic(rawText)
        val mood = CompanionTopicMatcher.inferMoodForTopic(matched)
        val updated = base.copy(
            userHistory = if (excerpt != null) base.userHistory + excerpt else base.userHistory,
            selectedMood = if (matched != CompanionTopicKind.UNKNOWN) mood else (base.selectedMood ?: mood),
            selectedTopic = if (matched != CompanionTopicKind.UNKNOWN) matched else (base.selectedTopic ?: CompanionTopicKind.UNKNOWN),
            customNote = excerpt ?: base.customNote,
        )
        val turnCtx = buildTurnContext(repository, repository.loadCoreState(), ctx, moon, base.window, isRu, userName, sessionState.activeRecall)
        val finalTurnIdx = if (base.currentTurn.turnIndex == 0) 1 else 2
        if (matched == CompanionTopicKind.NEED_SILENCE) {
            return buildFinale(sessionState, updated, CompanionTopicKind.NEED_SILENCE, turnCtx, repository, isRu, recordCooldowns, silence = true, turnIndex = finalTurnIdx)
        }
        val finalTopic = if (matched != CompanionTopicKind.UNKNOWN) matched else (sessionState.activeTopic ?: CompanionTopicKind.QUIET_CALM)
        val replyOverride = if (matched == CompanionTopicKind.UNKNOWN) buildUnknownLivingReply(base.archetype, mirror, isRu)
        else mirror?.let { buildEchoWithClosure(base.archetype, it, CompanionBeatComposer.composeTurn3(turnCtx, finalTopic, repository, recordCooldowns).text, isRu) }
        return buildFinale(sessionState, updated, finalTopic, turnCtx, repository, isRu, recordCooldowns, silence = false, turnIndex = finalTurnIdx, overrideText = replyOverride)
    }

    @Suppress("LongParameterList")
    fun recordWave8Episode(
        repository: CompanionMemoryRepository, sessionState: Wave8SessionState, dayYmd: String, moon: MoonInfo,
        todayEpochDay: Long, window: CompanionDayWindow, physPct: Int?, emoPct: Int?, intelPct: Int?,
        isRu: Boolean = true, nowMillis: Long = System.currentTimeMillis(), preSyncedCoreState: CompanionState? = null,
    ): CompanionCareResult {
        val base = sessionState.baseSession
        val lunarDay = floor(moon.age).toInt().coerceIn(0, 29) + 1
        val phaseIndex = ((moon.nameIndex % 8) + 8) % 8
        val phaseBucket = CompanionConversationEngine.lunarPhaseBucket(phaseIndex)
        val mood = base.selectedMood ?: CompanionMoodChip.CLEAR_CALM
        val topic = sessionState.activeTopic ?: base.selectedTopic ?: CompanionTopicKind.UNKNOWN
        val careRes = preSyncedCoreState?.let {
            CompanionCareResult(it, null, false, CompanionEngine.buildCombinatoricsSignature(phaseIndex, physPct, emoPct, intelPct, window))
        } ?: CompanionEngine.recordCareAndCheckIn(repository.loadCoreState(), todayEpochDay.toInt(), dayYmd, window, mood, lunarDay, phaseIndex, physPct, emoPct, intelPct)
        val legacyEp = CompanionConversationEngine.buildEpisodeToPersist(base, todayEpochDay.toInt(), phaseBucket, dayYmd)
        val kws = CompanionPatternMiner.extractEpisodeKeywords(base.customNote, legacyEp.id, todayEpochDay)
        val silenceReq = topic == CompanionTopicKind.NEED_SILENCE || mood == CompanionMoodChip.NEED_QUIET
        val memEp = MemoryEpisode(
            legacyEp.id, todayEpochDay, dayYmd, isoDayOfWeek(todayEpochDay), window.key, lunarDay, phaseIndex, phaseBucket,
            careRes.signatureKey, physPct, emoPct, intelPct, base.forecastTense, topic.key,
            base.selectedTopic?.takeIf { it != topic }?.key, mood.key, base.customNote?.take(CompanionMemoryLimits.MAX_USER_NOTE_CHARS),
            kws.map { it.stem }, if (!silenceReq && topic in OPEN_BRIDGE_TOPICS) topic.key else null,
            archetypeKey = base.archetype.key, silenceRequested = silenceReq, createdMillis = nowMillis,
        )
        repository.upsertEpisode(memEp, kws)
        val resolvedId = sessionState.activeRecall?.takeIf { it.sourceKind == RecallSourceKind.OPEN_BRIDGE }?.sourceId
        if (resolvedId != null) repository.markEpisodeResolved(resolvedId, todayEpochDay, memEp.episodeId)
        val micro = repository.loadMicroLifeState()
        repository.saveMicroLifeState(micro.copy(totalEpisodesRecorded = maxOf(micro.totalEpisodesRecorded + 1, repository.countEpisodes())))
        CompanionPatternMiner.rebuildThreads(repository, todayEpochDay)
        CompanionTraitLearner.recomputeTraits(repository, todayEpochDay)
        CompanionQuietFindsEngine.evaluateAndCreate(repository, todayEpochDay, dayYmd, lunarDay, phaseIndex, window, moon.nameIndex == 4, if (isRu) "ru" else "en")
        repository.pruneEpisodesOverCap(CompanionMemoryLimits.MAX_EPISODES)
        repository.pruneOldCooldowns(todayEpochDay - CompanionMemoryLimits.COOLDOWN_RETENTION_DAYS)
        val nextEps = (careRes.state.recentEpisodes.filterNot { it.id == legacyEp.id }.map { if (it.id == resolvedId) it.copy(closed = true) else it } + legacyEp).takeLast(CompanionState.MAX_RECENT_EPISODES)
        val nextIds = (careRes.state.recentDialogueIds.filterNot { it in base.usedPromptIds } + base.usedPromptIds).takeLast(CompanionState.MAX_USED_PROMPT_IDS)
        val synced = careRes.state.copy(recentEpisodes = nextEps, recentDialogueIds = nextIds)
        repository.saveCoreState(synced)
        return careRes.copy(state = synced)
    }

    @Suppress("LongParameterList")
    fun recordWave8WarmthAfterglow(
        repository: CompanionMemoryRepository, todayEpochDay: Long, ymd: String, lunarDay: Int,
        phaseIndex: Int, window: CompanionDayWindow, isFullMoon: Boolean, isRu: Boolean = true,
    ): CompanionState {
        val core = repository.loadCoreState()
        val micro = repository.loadMicroLifeState()
        val boosted = if (micro.lastWarmthEpochDay != todayEpochDay) {
            val pts = (core.carePoints + 1).coerceAtLeast(0)
            val nextDays = core.activeDays + todayEpochDay.toInt()
            core.copy(carePoints = pts, stage = maxOf(core.stage.coerceIn(CompanionEngine.MIN_STAGE, CompanionEngine.MAX_STAGE), CompanionEngine.stageForProgress(pts, nextDays.size)))
        } else core
        val next = CompanionEngine.recordEnergyShare(boosted, todayEpochDay.toInt())
        repository.saveCoreState(next)
        repository.saveMicroLifeState(micro.copy(lastWarmthEpochDay = todayEpochDay))
        CompanionQuietFindsEngine.evaluateAndCreate(repository, todayEpochDay, ymd, lunarDay, phaseIndex, window, isFullMoon, if (isRu) "ru" else "en")
        return next
    }

    fun recordHypothesisFeedback(repository: CompanionMemoryRepository, sessionState: Wave8SessionState, verdict: MatchVerdict, todayEpochDay: Long): Wave8SessionState {
        sessionState.activeRecall?.let { recall ->
            when (recall.sourceKind) {
                RecallSourceKind.RECURRING_THREAD -> CompanionPatternMiner.applyThreadFeedback(repository, recall.sourceId, verdict, todayEpochDay)
                RecallSourceKind.LEARNED_TRAIT -> LearnedTraitKey.fromKey(recall.sourceId)?.let { CompanionTraitLearner.applyMatchFeedback(repository, it, verdict, todayEpochDay) }
                RecallSourceKind.OPEN_BRIDGE, RecallSourceKind.SYNODIC_PARALLEL -> repository.updateEpisodeMatch(recall.sourceId, verdict, null)
                RecallSourceKind.MILESTONE -> Unit
            }
        }
        repository.saveMicroLifeState(repository.loadMicroLifeState().copy(lastHypothesisPromptDay = todayEpochDay))
        return sessionState.copy(hypothesisResolved = true)
    }

    fun recordQuietFindFeedback(repository: CompanionMemoryRepository, milestoneId: String, resonates: Boolean, todayEpochDay: Long) {
        val ms = repository.getMilestone(milestoneId)
        CompanionQuietFindsEngine.acknowledgeQuietFind(repository, milestoneId)
        val verdict = if (resonates) MatchVerdict.HIT else MatchVerdict.MISS
        ms?.sourceEpisodeId?.let { repository.updateEpisodeMatch(it, verdict, null) }
        val keys = when (ms?.topicKey) {
            CompanionQuietFindsEngine.TRIGGER_WARM_VISITS -> listOf(LearnedTraitKey.DIALOGUE_PACE, LearnedTraitKey.FORECAST_RESILIENCE)
            CompanionQuietFindsEngine.TRIGGER_MIDNIGHT_VISIT -> listOf(LearnedTraitKey.PEAK_CLARITY_WINDOW)
            CompanionQuietFindsEngine.TRIGGER_FULL_MOON -> listOf(LearnedTraitKey.DOMINANT_SENSITIVITY)
            CompanionQuietFindsEngine.TRIGGER_RESOLVED_ARC -> listOf(LearnedTraitKey.HARD_DAY_SUPPORT)
            CompanionQuietFindsEngine.TRIGGER_GENTLE_RETURN -> listOf(LearnedTraitKey.DIALOGUE_PACE)
            else -> emptyList()
        }
        keys.forEach { CompanionTraitLearner.applyMatchFeedback(repository, it, verdict, todayEpochDay) }
        repository.listThreads(limit = 1).firstOrNull()?.let { CompanionPatternMiner.applyThreadFeedback(repository, it.threadId, verdict, todayEpochDay) }
    }

    fun confirmTrait(repository: CompanionMemoryRepository, traitKey: LearnedTraitKey, todayEpochDay: Long) = CompanionTraitLearner.pinTrait(repository, traitKey, todayEpochDay)
    fun overrideTraitValue(repository: CompanionMemoryRepository, traitKey: LearnedTraitKey, newValue: String, todayEpochDay: Long) = CompanionTraitLearner.overrideTraitValue(repository, traitKey, newValue, todayEpochDay)
    fun hideTrait(repository: CompanionMemoryRepository, traitKey: LearnedTraitKey, todayEpochDay: Long, permanent: Boolean = true) = CompanionTraitLearner.muteTrait(repository, traitKey, todayEpochDay, permanent)
    fun resetTrait(repository: CompanionMemoryRepository, traitKey: LearnedTraitKey) = CompanionTraitLearner.resetTrait(repository, traitKey)
    fun resetAllTraits(repository: CompanionMemoryRepository) = CompanionTraitLearner.resetAllTraits(repository)
    fun acknowledgeQuietFind(repository: CompanionMemoryRepository, milestoneId: String) = CompanionQuietFindsEngine.acknowledgeQuietFind(repository, milestoneId)

    private fun buildTurn2State(ss: Wave8SessionState, updated: CompanionConversationSession, topic: CompanionTopicKind, ctx: CompanionTurnContext, repo: CompanionMemoryRepository, isRu: Boolean, mirror: String?, contrast: Boolean, recordCooldowns: Boolean): Wave8SessionState {
        val family = Turn2ReplyFamily.forTopic(topic)
        val pair = CompanionBeatComposer.composeTurn2(ctx, topic, mirror, contrast, repo, recordCooldowns)
        val step = CompanionTurnStep(1, pair.pairHash, pair.text, CompanionBeatComposer.turn2OptionsForFamily(family, if (isRu) "ru" else "en"), allowFreeInput = true, showMatchBar = false)
        return ss.copy(baseSession = updated.copy(currentTurn = step, usedPromptIds = updated.usedPromptIds + pair.pairHash), turn2Family = family, activeTopic = topic)
    }

    private fun buildFinale(ss: Wave8SessionState, updated: CompanionConversationSession, topic: CompanionTopicKind, ctx: CompanionTurnContext, repo: CompanionMemoryRepository, isRu: Boolean, recordCooldowns: Boolean, silence: Boolean, turnIndex: Int, overrideText: String? = null): Wave8SessionState {
        val lang = if (isRu) "ru" else "en"
        val traitVal = if (silence) null else repo.getTrait(LearnedTraitKey.HARD_DAY_SUPPORT)?.takeIf { it.isActiveForSpeech(ctx.epochDay) }?.traitValue
        val pair = if (overrideText == null) CompanionBeatComposer.composeTurn3(ctx, topic, repo, recordCooldowns) else null
        val pid = pair?.pairHash ?: "w8_free_${updated.archetype.key}_$turnIndex"
        val finale = CompanionBeatComposer.chooseQuietFinaleAction(if (silence) CompanionTopicKind.NEED_SILENCE else topic, traitVal, lang)
        val showHyp = !silence && ss.isNewPatternHypothesis && ss.activeRecall != null
        val step = CompanionTurnStep(turnIndex, pid, overrideText ?: pair!!.text, emptyList(), allowFreeInput = false, recommendedAction = finale.action, bridgeTopic = if (silence) null else topic, showMatchBar = false, isTerminal = true)
        return ss.copy(baseSession = updated.copy(currentTurn = step, usedPromptIds = updated.usedPromptIds + pid), showHypothesisCheck = showHyp, hypothesisResolved = false, quietFinaleAction = finale, quietFinaleLabel = finale.label, hypothesisLabels = if (showHyp) CompanionBeatComposer.hypothesisLabelsFor(lang) else null, activeTopic = topic)
    }

    private fun buildUnknownLivingReply(arch: CompanionArchetype, mirror: String?, isRu: Boolean): String {
        val br = if (isRu) CompanionConversationBranchesRu.POOL else CompanionConversationBranchesEn.POOL
        if (mirror == null) return if (arch == CompanionArchetype.FLOWER) br.unknownFallbackFlower else br.unknownFallbackCrystal
        return if (isRu) {
            if (arch == CompanionArchetype.FLOWER) "Заметка «$mirror» сохранена. Спасибо, что написали своими словами."
            else "Сохранено: «$mirror». Эта отметка останется без лишних ярлыков."
        } else if (arch == CompanionArchetype.FLOWER) "Noted \"$mirror\". Thanks for putting that in your own words."
        else "Saved \"$mirror\". Keeping it plainly as you wrote it."
    }

    private fun buildEchoWithClosure(arch: CompanionArchetype, mirror: String, closure: String, isRu: Boolean): String {
        val lead = if (isRu) (if (arch == CompanionArchetype.FLOWER) "Записано: «$mirror»." else "Принято: «$mirror».")
        else (if (arch == CompanionArchetype.FLOWER) "Noted \"$mirror\"." else "Saved \"$mirror\".")
        return "$lead $closure".takeIf { it.length <= CompanionBeatLimits.MAX_COMPOSED_CHARS } ?: closure
    }

    private fun buildTurnContext(
        repo: CompanionMemoryRepository, core: CompanionState, ctx: DailyPersonalContext, moon: MoonInfo,
        window: CompanionDayWindow, isRu: Boolean, userName: String?, recall: RecallCandidate?,
    ) = CompanionTurnContext(
        ctx.localEpochDay.toLong(), window, core.archetype, isForecastTense(ctx),
        ClosenessTier.fromEpisodeCount(maxOf(repo.countEpisodes(), repo.loadMicroLifeState().totalEpisodesRecorded)),
        userName, LensManifest.forModeKey(ctx.perceptionModeKey).allowArcanaBridge,
        ctx.polarity == EnergyPolarity.RISE || (ctx.physicalPct >= 25 && ctx.emotionalPct >= 25) || ctx.intellectualPct >= 35,
        moon.nameIndex == 4, recall, CompanionTraitLearner.activeTraitsForSpeech(repo, ctx.localEpochDay.toLong()).mapTo(HashSet()) { it.traitKey },
        if (isRu) "ru" else "en", ctx.personSeed + core.activeDays.size.toLong(),
    )

    private fun isForecastTense(ctx: DailyPersonalContext) =
        ctx.criticalChannels.isNotEmpty() || ctx.polarity == EnergyPolarity.RESTORE || ctx.physicalPct <= -20 || ctx.emotionalPct <= -20
    private fun isoDayOfWeek(epochDay: Long) = (((epochDay + 3L) % 7L + 7L) % 7L).toInt() + 1
    private fun MemoryEpisode.toLegacyEpisode() = CompanionEpisodeMemory(
        episodeId, epochDay.toInt(), ymd, windowKey, lunarPhaseBucket, topicKind, moodChip, archetypeKey, userNote, openBridge, resolvedAtEpochDay != null,
    )
}
