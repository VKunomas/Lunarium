package app.lunarium.domain.companion

/**
 * Models for the 2–3-turn branching Companion conversation engine and its RU/EN copy pools.
 */
data class CompanionReplyOption(
    val id: String,
    val label: String,
    val mood: CompanionMoodChip,
    val topic: CompanionTopicKind,
    val closesImmediately: Boolean = false,
    val contrastWithForecast: Boolean = false,
)

data class CompanionTurnStep(
    val turnIndex: Int,
    val promptId: String,
    val text: String,
    val options: List<CompanionReplyOption> = emptyList(),
    val allowFreeInput: Boolean = false,
    val recommendedAction: CompanionActionHint? = null,
    val bridgeTopic: CompanionTopicKind? = null,
    val showMatchBar: Boolean = false,
    val isTerminal: Boolean = false,
)

data class CompanionConversationSession(
    val sessionId: String,
    val archetype: CompanionArchetype,
    val window: CompanionDayWindow,
    val timeLabel: String,
    val phaseLabel: String,
    val recalledEpisode: CompanionEpisodeMemory?,
    val currentTurn: CompanionTurnStep,
    val userHistory: List<String> = emptyList(),
    val usedPromptIds: List<String> = emptyList(),
    val selectedMood: CompanionMoodChip? = null,
    val selectedTopic: CompanionTopicKind? = null,
    val customNote: String? = null,
    val forecastTense: Boolean = false,
)

data class CompanionOpeningHook(
    val id: String,
    val window: CompanionDayWindow,
    val archetype: CompanionArchetype,
    val text: String,
    val isMysticOnly: Boolean = false,
)

data class CompanionRecallTemplate(
    val id: String,
    val topic: CompanionTopicKind,
    val archetype: CompanionArchetype,
    val template: String,
)

data class CompanionTurn2Line(
    val id: String,
    val topic: CompanionTopicKind,
    val archetype: CompanionArchetype,
    val text: String,
    val isContrast: Boolean = false,
    val closesImmediately: Boolean = false,
)

data class CompanionTurn3Line(
    val id: String,
    val archetype: CompanionArchetype,
    val text: String,
    val bridgeTopic: CompanionTopicKind? = null,
    val recommendedAction: CompanionActionHint = CompanionActionHint.SILENCE,
)

data class CompanionOpeningPool(
    val timeLabels: Map<CompanionDayWindow, List<String>>,
    val phaseLabels: List<String>,
    val timeDistancePrefixes: List<String>,
    val freshHooks: List<CompanionOpeningHook>,
    val recallTemplates: List<CompanionRecallTemplate>,
    val noteRecallFlower: String,
    val noteRecallCrystal: String,
    val turn1OptionsCalm: List<CompanionReplyOption>,
    val turn1OptionsTense: List<CompanionReplyOption>,
    val matchCheckPrompt: String,
)

data class CompanionBranchPool(
    val turn2Reactions: List<CompanionTurn2Line>,
    val contrastFlower: String,
    val contrastCrystal: String,
    val silenceCloseFlower: String,
    val silenceCloseCrystal: String,
    val unknownFallbackFlower: String,
    val unknownFallbackCrystal: String,
    val turn2Options: List<CompanionReplyOption>,
    val unknownClarifyOptions: List<CompanionReplyOption>,
    val turn3Closures: List<CompanionTurn3Line>,
)
