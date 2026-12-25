package app.lunarium.domain.companion.memory

import app.lunarium.domain.companion.CompanionDayWindow
import app.lunarium.domain.companion.CompanionEngine
import app.lunarium.domain.companion.CompanionMoodChip
import app.lunarium.domain.companion.CompanionRoomMicroState
import app.lunarium.domain.companion.CompanionTopicKind

/**
 * Pure-Kotlin asynchronous Quiet Finds evaluator and room micro-state projector.
 * Respects a 3-day cadence, never duplicates an unread find, and keeps RU/EN copy
 * concise (<= 140 chars), free of clichés, ellipses, guilt, and return-gap digits.
 */
object CompanionQuietFindsEngine {
    const val MAX_NOTE_CHARS = 140
    const val MIN_DAYS_BETWEEN_FINDS = 3L
    const val SAME_TRIGGER_COOLDOWN_DAYS = 14L

    const val TRIGGER_WARM_VISITS = "warm_visits"
    const val TRIGGER_MIDNIGHT_VISIT = "midnight_visit"
    const val TRIGGER_FULL_MOON = "full_moon"
    const val TRIGGER_RESOLVED_ARC = "resolved_arc"
    const val TRIGGER_GENTLE_RETURN = "gentle_return"

    val ALL_TRIGGERS = listOf(
        TRIGGER_GENTLE_RETURN,
        TRIGGER_RESOLVED_ARC,
        TRIGGER_FULL_MOON,
        TRIGGER_MIDNIGHT_VISIT,
        TRIGGER_WARM_VISITS,
    )

    private val NOTES_RU: Map<String, String> = mapOf(
        TRIGGER_WARM_VISITS to "Последние дни складываются ровно — без резких перепадов и лишней спешки.",
        TRIGGER_MIDNIGHT_VISIT to "Поздним вечером мысли часто крутятся активнее, чем днём — похоже, для вас это привычное время.",
        TRIGGER_FULL_MOON to "В полнолуние ритм дня часто ощущается острее — и подъём, и усталость заметнее обычного.",
        TRIGGER_RESOLVED_ARC to "То, что недавно занимало мысли, похоже, уже отпустило и стало спокойнее.",
        TRIGGER_GENTLE_RETURN to "После паузы бывает легче взглянуть на привычные дела спокойнее и со стороны.",
    )

    private val NOTES_EN: Map<String, String> = mapOf(
        TRIGGER_WARM_VISITS to "The last few days have felt steady — without sharp swings or extra rush.",
        TRIGGER_MIDNIGHT_VISIT to "Late in the evening thoughts often run sharper than during the day — that seems to be your natural hour.",
        TRIGGER_FULL_MOON to "Around the full moon the day's pace often feels sharper — both lift and tiredness stand out more.",
        TRIGGER_RESOLVED_ARC to "What weighed on your mind recently seems to have eased and settled down.",
        TRIGGER_GENTLE_RETURN to "After a pause it is often easier to look at familiar routines more calmly from the side.",
    )

    fun noteForTrigger(triggerKey: String, languageTag: String): String {
        val table = if (languageTag.lowercase().startsWith("en")) NOTES_EN else NOTES_RU
        return table.getValue(triggerKey)
    }

    fun evaluateAndCreate(
        repository: CompanionMemoryRepository,
        todayEpochDay: Long,
        ymd: String,
        lunarDay: Int,
        phaseIndex: Int,
        window: CompanionDayWindow,
        isFullMoon: Boolean,
        languageTag: String = "ru",
    ): SharedMilestone? {
        val microLife = repository.loadMicroLifeState()
        val existingFinds = repository.listMilestones(kind = SharedMilestoneKind.QUIET_FIND)

        val hasUnread = microLife.unreadQuietFindId?.let { id ->
            repository.getMilestone(id)?.acknowledged == false
        } == true || existingFinds.any { !it.acknowledged }
        if (hasUnread) return null

        val lastFindDay = existingFinds.maxOfOrNull { it.epochDay }
        if (lastFindDay != null && todayEpochDay - lastFindDay < MIN_DAYS_BETWEEN_FINDS) return null

        val coreState = repository.loadCoreState()
        val recent7 = repository.listEpisodesInRange(todayEpochDay - 6L, todayEpochDay)
        val trigger = pickTrigger(
            todayEpochDay = todayEpochDay,
            lastContactDay = coreState.lastContactEpochDay,
            recent7 = recent7,
            microLife = microLife,
            window = window,
            isFullMoon = isFullMoon,
            existingFinds = existingFinds,
            repository = repository,
        ) ?: return null

        val milestoneId = "qf_${trigger}_$todayEpochDay"
        if (repository.getMilestone(milestoneId) != null) return null

        val sourceEp = if (trigger == TRIGGER_RESOLVED_ARC) {
            recent7.lastOrNull { it.resolvedAtEpochDay != null && it.resolvedAtEpochDay in (todayEpochDay - 3L)..todayEpochDay }
        } else {
            recent7.lastOrNull()
        }

        val milestone = SharedMilestone(
            milestoneId = milestoneId,
            kind = SharedMilestoneKind.QUIET_FIND,
            stage = null,
            epochDay = todayEpochDay,
            ymd = ymd,
            lunarDay = lunarDay.coerceIn(1, 30),
            phaseIndex = ((phaseIndex % 8) + 8) % 8,
            topicKey = trigger,
            sourceEpisodeId = sourceEp?.episodeId,
            summaryNote = noteForTrigger(trigger, languageTag),
            timesRecalled = 0,
            lastRecalledDay = -1L,
            acknowledged = false,
        )
        repository.upsertMilestone(milestone)
        repository.saveMicroLifeState(microLife.copy(unreadQuietFindId = milestoneId))
        return milestone
    }

    fun acknowledgeQuietFind(repository: CompanionMemoryRepository, milestoneId: String) {
        repository.markMilestoneAcknowledged(milestoneId)
        val microLife = repository.loadMicroLifeState()
        if (microLife.unreadQuietFindId == milestoneId) {
            repository.saveMicroLifeState(microLife.copy(unreadQuietFindId = null))
        }
    }

    fun computeRoomMicroState(
        repository: CompanionMemoryRepository,
        todayEpochDay: Long,
        window: CompanionDayWindow,
        forecastTense: Boolean,
        isFullMoon: Boolean,
        isPeakWindow: Boolean,
    ): CompanionRoomMicroState {
        val microLife = repository.loadMicroLifeState()
        val unreadId = microLife.unreadQuietFindId?.takeIf { id ->
            repository.getMilestone(id)?.acknowledged == false
        } ?: repository.listMilestones(SharedMilestoneKind.QUIET_FIND)
            .firstOrNull { !it.acknowledged }?.milestoneId

        val warmthAfterglow = microLife.lastWarmthEpochDay >= 0L &&
            todayEpochDay - microLife.lastWarmthEpochDay in 0L..1L
        val isRestoreHalfClose = forecastTense || window == CompanionDayWindow.MIDNIGHT
        val breathCycle = when {
            isRestoreHalfClose -> 6.8f
            warmthAfterglow -> 6.2f
            isPeakWindow || isFullMoon -> 5.3f
            else -> 5.9f
        }
        val episodeCount = maxOf(repository.countEpisodes(), microLife.totalEpisodesRecorded)
        return CompanionRoomMicroState(
            warmthAfterglowActive = warmthAfterglow,
            showMorningDewOrRay = window == CompanionDayWindow.MORNING,
            isFullMoonGlow = isFullMoon,
            isPeakWindowGlow = isPeakWindow,
            isRestoreHalfClose = isRestoreHalfClose,
            breathCycleSeconds = breathCycle,
            hasUnreadQuietFind = unreadId != null,
            unreadQuietFindId = unreadId,
            closenessTier = ClosenessTier.fromEpisodeCount(episodeCount),
        )
    }

    private fun pickTrigger(
        todayEpochDay: Long,
        lastContactDay: Int,
        recent7: List<MemoryEpisode>,
        microLife: CompanionMicroLifeState,
        window: CompanionDayWindow,
        isFullMoon: Boolean,
        existingFinds: List<SharedMilestone>,
        repository: CompanionMemoryRepository,
    ): String? {
        fun canUse(trigger: String): Boolean =
            existingFinds.none { it.topicKey == trigger && todayEpochDay - it.epochDay < SAME_TRIGGER_COOLDOWN_DAYS }

        if (lastContactDay >= 0 && todayEpochDay - lastContactDay.toLong() >= CompanionEngine.SLEEP_THRESHOLD_DAYS.toLong() &&
            canUse(TRIGGER_GENTLE_RETURN)
        ) {
            return TRIGGER_GENTLE_RETURN
        }

        val resolvedExists = recent7.any { it.resolvedAtEpochDay != null && it.resolvedAtEpochDay in (todayEpochDay - 3L)..todayEpochDay } ||
            repository.listEpisodesInRange(todayEpochDay - 10L, todayEpochDay).any {
                it.resolvedAtEpochDay != null && it.resolvedAtEpochDay in (todayEpochDay - 3L)..todayEpochDay
            }
        if (resolvedExists && canUse(TRIGGER_RESOLVED_ARC)) return TRIGGER_RESOLVED_ARC

        if (isFullMoon && canUse(TRIGGER_FULL_MOON)) return TRIGGER_FULL_MOON

        val midnightVisited = window == CompanionDayWindow.MIDNIGHT ||
            recent7.any { it.epochDay >= todayEpochDay - 1L && it.windowKey == CompanionDayWindow.MIDNIGHT.key }
        if (midnightVisited && canUse(TRIGGER_MIDNIGHT_VISIT)) return TRIGGER_MIDNIGHT_VISIT

        val warmCount = recent7.count {
            it.moodChip == CompanionMoodChip.CLEAR_CALM.key || it.topicKind == CompanionTopicKind.SOCIAL_WARMTH.key
        }
        val hasWarmGlow = microLife.lastWarmthEpochDay >= 0L && todayEpochDay - microLife.lastWarmthEpochDay <= 6L
        if ((warmCount >= 3 || (warmCount >= 2 && hasWarmGlow)) && canUse(TRIGGER_WARM_VISITS)) {
            return TRIGGER_WARM_VISITS
        }

        return null
    }
}
