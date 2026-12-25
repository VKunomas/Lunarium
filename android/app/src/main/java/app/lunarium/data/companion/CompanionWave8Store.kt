package app.lunarium.data.companion

import android.content.Context
import app.lunarium.data.CompanionStore
import app.lunarium.data.LoadedCopyContext
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.companion.CompanionArchetype
import app.lunarium.domain.companion.CompanionCareResult
import app.lunarium.domain.companion.CompanionConversationEngine
import app.lunarium.domain.companion.CompanionDayWindow
import app.lunarium.domain.companion.CompanionDialogueSelection
import app.lunarium.domain.companion.CompanionEngine
import app.lunarium.domain.companion.CompanionMoodChip
import app.lunarium.domain.companion.CompanionReplyOption
import app.lunarium.domain.companion.CompanionState
import app.lunarium.domain.companion.CompanionWave8Bridge
import app.lunarium.domain.companion.MatchDetailAxis
import app.lunarium.domain.companion.MatchVerdict
import app.lunarium.domain.companion.Wave8RoomSnapshot
import app.lunarium.domain.companion.Wave8SessionState
import app.lunarium.domain.companion.memory.LearnedTrait
import app.lunarium.domain.companion.memory.LearnedTraitKey
import app.lunarium.domain.companion.memory.RecallSourceKind

/**
 * Unified Android facade wrapping [CompanionSqliteMemoryStore] and legacy [CompanionStore]
 * single-bus hooks so Room & Memory screens share one clean API without breaking v1 tests.
 */
class CompanionWave8Store(
    context: Context,
    val repository: CompanionSqliteMemoryStore = CompanionSqliteMemoryStore.getInstance(context),
    val legacyStore: CompanionStore = CompanionStore(context),
) {
    fun loadCoreState(): CompanionState = repository.loadCoreState()

    fun saveCoreState(state: CompanionState) {
        repository.saveCoreState(state)
        legacyStore.save(state)
    }

    @Suppress("LongParameterList")
    fun loadRoomSnapshot(
        todayEpochDay: Long,
        window: CompanionDayWindow,
        forecastTense: Boolean,
        isFullMoon: Boolean,
        isPeakWindow: Boolean,
        userName: String? = null,
        recentEpisodesLimit: Int = 12,
    ): Wave8RoomSnapshot = CompanionWave8Bridge.buildRoomSnapshot(
        repository = repository,
        todayEpochDay = todayEpochDay,
        window = window,
        forecastTense = forecastTense,
        isFullMoon = isFullMoon,
        isPeakWindow = isPeakWindow,
        userName = userName,
        recentEpisodesLimit = recentEpisodesLimit,
    )

    @Suppress("LongParameterList")
    fun startConversation(
        loadedCopy: LoadedCopyContext,
        moon: MoonInfo,
        window: CompanionDayWindow,
        isRu: Boolean,
        yesterdayMirrorWord: String? = null,
        wakingFromSleep: Boolean = false,
        newStageMilestone: Int? = null,
        baseSelection: CompanionDialogueSelection? = null,
    ): Wave8SessionState = CompanionWave8Bridge.startWave8Conversation(
        repository = repository,
        ctx = loadedCopy.context,
        moon = moon,
        window = window,
        isRu = isRu,
        userName = loadedCopy.profile.name.takeIf { it.isNotBlank() },
        yesterdayMirrorWord = yesterdayMirrorWord,
        wakingFromSleep = wakingFromSleep,
        newStageMilestone = newStageMilestone,
        baseSelection = baseSelection,
    )

    fun advanceWithOption(
        sessionState: Wave8SessionState,
        option: CompanionReplyOption,
        loadedCopy: LoadedCopyContext,
        moon: MoonInfo,
        isRu: Boolean,
        mirrorWord: String? = null,
    ): Wave8SessionState = CompanionWave8Bridge.advanceWave8WithOption(
        sessionState = sessionState,
        option = option,
        repository = repository,
        ctx = loadedCopy.context,
        moon = moon,
        isRu = isRu,
        userName = loadedCopy.profile.name.takeIf { it.isNotBlank() },
        mirrorWord = mirrorWord,
    )

    fun advanceWithFreeInput(
        sessionState: Wave8SessionState,
        rawText: String,
        loadedCopy: LoadedCopyContext,
        moon: MoonInfo,
        isRu: Boolean,
    ): Wave8SessionState = CompanionWave8Bridge.advanceWave8WithFreeInput(
        sessionState = sessionState,
        rawText = rawText,
        repository = repository,
        ctx = loadedCopy.context,
        moon = moon,
        isRu = isRu,
        userName = loadedCopy.profile.name.takeIf { it.isNotBlank() },
    )

    @Suppress("LongParameterList")
    fun recordConversationEpisode(
        sessionState: Wave8SessionState,
        dayYmd: String,
        moon: MoonInfo,
        window: CompanionDayWindow,
        loadedCopy: LoadedCopyContext,
        isRu: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
    ): CompanionCareResult {
        val today = loadedCopy.context.localEpochDay
        val phaseBucket = CompanionConversationEngine.lunarPhaseBucket(moon.nameIndex)
        val base = sessionState.baseSession
        val legacyEp = CompanionConversationEngine.buildEpisodeToPersist(base, today, phaseBucket, dayYmd)
        val mood = base.selectedMood ?: CompanionMoodChip.CLEAR_CALM
        val resolvedId = sessionState.activeRecall
            ?.takeIf { it.sourceKind == RecallSourceKind.OPEN_BRIDGE }
            ?.sourceId
        val busResult = legacyStore.recordConversationEpisode(
            state = repository.loadCoreState(),
            episode = legacyEp,
            mood = mood,
            dayYmd = dayYmd,
            moon = moon,
            window = window,
            loadedCopyContext = loadedCopy,
            usedPromptIds = base.usedPromptIds,
            resolvedEpisodeId = resolvedId,
            nowMillis = nowMillis,
        )
        val bio = loadedCopy.biorhythm
        val w8Result = CompanionWave8Bridge.recordWave8Episode(
            repository = repository,
            sessionState = sessionState,
            dayYmd = dayYmd,
            moon = moon,
            todayEpochDay = today.toLong(),
            window = window,
            physPct = bio?.physicalPercent,
            emoPct = bio?.emotionalPercent,
            intelPct = bio?.intellectualPercent,
            isRu = isRu,
            nowMillis = nowMillis,
            preSyncedCoreState = busResult.state,
        )
        legacyStore.save(w8Result.state)
        return busResult.copy(state = w8Result.state)
    }

    @Suppress("LongParameterList")
    fun recordCheckInToSingleBus(
        mood: CompanionMoodChip,
        dayYmd: String,
        moon: MoonInfo,
        window: CompanionDayWindow,
        loadedCopy: LoadedCopyContext,
        nowMillis: Long = System.currentTimeMillis(),
    ): CompanionCareResult {
        val res = legacyStore.recordCheckInToSingleBus(repository.loadCoreState(), mood, dayYmd, moon, window, loadedCopy, nowMillis)
        repository.saveCoreState(res.state)
        return res
    }

    @Suppress("LongParameterList")
    fun recordMatchToSingleBus(
        verdict: MatchVerdict,
        detailAxis: MatchDetailAxis?,
        selection: CompanionDialogueSelection,
        window: CompanionDayWindow,
        loadedCopy: LoadedCopyContext,
        topicKey: String? = null,
    ): CompanionState {
        val next = legacyStore.recordMatchToSingleBus(repository.loadCoreState(), verdict, detailAxis, selection, window, loadedCopy, topicKey)
        repository.saveCoreState(next)
        return next
    }

    @Suppress("LongParameterList")
    fun recordWarmthAfterglow(
        todayEpochDay: Long,
        ymd: String,
        lunarDay: Int,
        phaseIndex: Int,
        window: CompanionDayWindow,
        isFullMoon: Boolean,
        isRu: Boolean,
    ): CompanionState {
        val next = CompanionWave8Bridge.recordWave8WarmthAfterglow(
            repository, todayEpochDay, ymd, lunarDay, phaseIndex, window, isFullMoon, isRu,
        )
        legacyStore.save(next)
        return next
    }

    fun recordHypothesisFeedback(
        sessionState: Wave8SessionState,
        verdict: MatchVerdict,
        todayEpochDay: Long,
    ): Wave8SessionState = CompanionWave8Bridge.recordHypothesisFeedback(repository, sessionState, verdict, todayEpochDay)

    fun confirmTrait(traitKey: LearnedTraitKey, todayEpochDay: Long): LearnedTrait? =
        CompanionWave8Bridge.confirmTrait(repository, traitKey, todayEpochDay)

    fun overrideTraitValue(traitKey: LearnedTraitKey, newValue: String, todayEpochDay: Long): LearnedTrait =
        CompanionWave8Bridge.overrideTraitValue(repository, traitKey, newValue, todayEpochDay)

    fun switchArchetype(next: CompanionArchetype, todayEpochDay: Long): CompanionState {
        val updated = CompanionEngine.switchArchetype(loadCoreState(), next, todayEpochDay.toInt())
        saveCoreState(updated)
        return updated
    }

    fun hideTrait(traitKey: LearnedTraitKey, todayEpochDay: Long, permanent: Boolean = true): LearnedTrait? =
        CompanionWave8Bridge.hideTrait(repository, traitKey, todayEpochDay, permanent)

    fun resetTrait(traitKey: LearnedTraitKey) = CompanionWave8Bridge.resetTrait(repository, traitKey)
    fun resetAllTraits() = CompanionWave8Bridge.resetAllTraits(repository)
    fun acknowledgeQuietFind(milestoneId: String) = CompanionWave8Bridge.acknowledgeQuietFind(repository, milestoneId)

    fun recordQuietFindFeedback(milestoneId: String, resonates: Boolean, todayEpochDay: Long) =
        CompanionWave8Bridge.recordQuietFindFeedback(repository, milestoneId, resonates, todayEpochDay)
}
