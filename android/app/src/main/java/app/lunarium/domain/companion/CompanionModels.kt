package app.lunarium.domain.companion

import app.lunarium.domain.astronomy.IntradayLunarWindow

enum class CompanionArchetype(val key: String) {
    FLOWER("flower"),
    CRYSTAL("crystal");

    companion object {
        fun fromKey(raw: String?): CompanionArchetype =
            entries.firstOrNull { it.key == raw } ?: FLOWER
    }
}

enum class CompanionResonanceState(val key: String) {
    RADIANT("radiant"),
    LUNAR_SLEEP("lunar_sleep"),
}

enum class CompanionDayWindow(val key: String) {
    MORNING("morning"),
    DAY("day"),
    EVENING("evening"),
    MIDNIGHT("midnight");

    companion object {
        fun forHour(hourOfDay: Int): CompanionDayWindow = when (hourOfDay) {
            in 5..11 -> MORNING
            in 12..16 -> DAY
            in 17..21 -> EVENING
            else -> MIDNIGHT
        }

        fun fromIntraday(window: IntradayLunarWindow): CompanionDayWindow = when (window) {
            IntradayLunarWindow.MORNING_VECTOR -> MORNING
            IntradayLunarWindow.MIDDAY_CHECKIN -> DAY
            IntradayLunarWindow.EVENING_SHIFT -> EVENING
            IntradayLunarWindow.NIGHT_ECHO -> MIDNIGHT
        }

        fun fromKey(raw: String?): CompanionDayWindow =
            entries.firstOrNull { it.key == raw } ?: MORNING
    }
}

enum class MatchVerdict(val key: String) {
    HIT("hit"),
    PARTIAL("partial"),
    MISS("miss");

    companion object {
        fun fromKey(raw: String?): MatchVerdict? =
            entries.firstOrNull { it.key == raw }
    }
}

enum class MatchDetailAxis(val key: String) {
    ENERGY("energy"),
    EMOTION("emotion"),
    FOCUS("focus"),
    TONE("tone");

    companion object {
        fun fromKey(raw: String?): MatchDetailAxis? =
            entries.firstOrNull { it.key == raw }
    }
}

enum class CompanionMoodChip(val key: String) {
    CLEAR_CALM("clear_calm"),
    LOW_ENERGY("low_energy"),
    BUSY_MIND("busy_mind"),
    NEED_QUIET("need_quiet");

    companion object {
        fun fromKey(raw: String?): CompanionMoodChip? =
            entries.firstOrNull { it.key == raw }
    }
}

enum class CompanionHapticMoment(val key: String) {
    SILENT("silent"),
    EXACT_MATCH("exact_match"),
    WAKE_FROM_SLEEP("wake_from_sleep"),
    BREATH_HOLD("breath_hold"),
    GLIDE_TICK("glide_tick"),
    MATCH_HIT("match_hit"),
    MATCH_NEUTRAL("match_neutral"),
    RITUAL_MILESTONE("ritual_milestone"),
}

enum class CompanionAffinity(val key: String) {
    SKY_HUNTER("sky_hunter"),
    KNOWLEDGE_SEEKER("knowledge_seeker"),
    NIGHT_KEEPER("night_keeper"),
    QUIET_CONTEMPLATOR("quiet_contemplator");

    companion object {
        fun fromKey(raw: String?): CompanionAffinity? =
            entries.firstOrNull { it.key == raw }
    }
}

enum class CompanionTopicKind(val key: String) {
    UNFINISHED_TASKS("unfinished_tasks"),
    HEAVY_TALK("heavy_talk"),
    LOW_ENERGY("low_energy"),
    RACING_MIND("racing_mind"),
    QUIET_CALM("quiet_calm"),
    UNEXPECTED_LIFT("unexpected_lift"),
    HARD_CHOICE("hard_choice"),
    NEED_SILENCE("need_silence"),
    MIXED_WAVES("mixed_waves"),
    SOCIAL_WARMTH("social_warmth"),
    UNKNOWN("unknown");

    companion object {
        fun fromKey(raw: String?): CompanionTopicKind =
            entries.firstOrNull { it.key == raw } ?: UNKNOWN
    }
}

enum class CompanionActionHint(val key: String) {
    BIORHYTHMS("biorhythms"),
    TAROT("tarot"),
    BREATHING("breathing"),
    SILENCE("silence");

    companion object {
        fun fromKey(raw: String?): CompanionActionHint? =
            entries.firstOrNull { it.key == raw }
    }
}

data class CompanionEpisodeMemory(
    val id: String,
    val epochDay: Int,
    val ymd: String,
    val windowKey: String,
    val lunarPhaseBucket: Int,
    val topicKey: String,
    val moodKey: String,
    val archetypeKey: String,
    val userNote: String? = null,
    val bridgePromptKey: String? = null,
    val closed: Boolean = false,
)

data class CompanionMilestone(
    val stage: Int,
    val ymd: String,
    val epochDay: Int,
    val lunarDay: Int,
    val phaseIndex: Int,
    val moodKey: String?,
    val physPct: Int?,
    val emoPct: Int?,
    val intelPct: Int?,
    val summaryNote: String? = null,
)

data class CombinatoricsBucket(
    val signatureKey: String,
    val observedMoodKey: String,
    val count: Int,
    val hitCount: Int,
    val lastEpochDay: Int,
)

data class MatchRecord(
    val epochDay: Int,
    val windowKey: String,
    val verdictKey: String,
    val detailAxisKey: String?,
    val ruleId: String,
)

data class CompanionState(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val awakened: Boolean = false,
    val archetype: CompanionArchetype = CompanionArchetype.FLOWER,
    val stage: Int = 1,
    val carePoints: Int = 0,
    val activeDays: Set<Int> = emptySet(),
    val lastContactEpochDay: Int = -1,
    val lastCareEpochDay: Int = -1,
    val milestones: List<CompanionMilestone> = emptyList(),
    val combinatorics: List<CombinatoricsBucket> = emptyList(),
    val recentMatches: List<MatchRecord> = emptyList(),
    val seenPlayOnceIds: Set<String> = emptySet(),
    val recentDialogueIds: List<String> = emptyList(),
    val lastDialogueDay: Int = -1,
    val lastDialogueWindowKey: String = "",
    val lastDialogueId: String = "",
    val lastDialogueText: String = "",
    val affinityScores: Map<CompanionAffinity, Int> = emptyMap(),
    val midnightWhispersCount: Int = 0,
    val lastArchetypeSwitchEpochDay: Int = -1,
    val energyShareCount: Int = 0,
    val recentEpisodes: List<CompanionEpisodeMemory> = emptyList(),
    val topicAffinityScores: Map<String, Int> = emptyMap(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val MAX_RECENT_EPISODES = 60
        const val MAX_USED_PROMPT_IDS = 24
    }
}

data class CompanionCareResult(
    val state: CompanionState,
    val advancedToStage: Int?,
    val wokeFromSleep: Boolean,
    val signatureKey: String,
)

data class CompanionDialogueSelection(
    val id: String,
    val tier: Int,
    val text: String,
    val hapticMoment: CompanionHapticMoment,
    val isPlayOnce: Boolean,
    val signatureKey: String?,
    val matchedSignalCount: Int,
    val canShowMatchBar: Boolean,
)

data class CompanionSceneLine(
    val id: String,
    val text: String,
    val window: CompanionDayWindow,
    val archetype: CompanionArchetype?,
    val isMysticOnly: Boolean = false,
)

data class CompanionCopyBundle(
    val scenes: List<CompanionSceneLine>,
    val awakenFlower: String,
    val awakenCrystal: String,
    val milestonesFlower: Map<Int, String>,
    val milestonesCrystal: Map<Int, String>,
    val wakeFromSleep: List<String>,
    val patternTemplates: Map<CompanionMoodChip, String>,
    val mirrorTemplate: String,
    val matchResponses: Map<MatchVerdict, String>,
    val moodChipLabels: Map<CompanionMoodChip, String>,
    val matchVerdictLabels: Map<MatchVerdict, String>,
    val matchAxisLabels: Map<MatchDetailAxis, String>,
    val archetypeLabels: Map<CompanionArchetype, String>,
)
