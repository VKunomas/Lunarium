package app.lunarium.domain.copy

import kotlin.math.abs

/** Result of a multi-condition [SalienceRuleEngine] match that overrides the default 6x6 matrix. */
data class SalienceMatch(
    val ruleId: String,
    val text: String,
    val priority: Int,
    val softened: Boolean,
)

private data class SalienceRule(
    val id: String,
    val priority: Int,
    val softened: Boolean,
    val predicate: (DailyPersonalContext) -> Boolean,
)

/**
 * Multi-condition priority layer sitting above [CopySelector].
 *
 * Evaluates 36 native-RU-first rules across 9 high-salience life situations (3-4 simultaneous
 * conditions). Under `ctx.softenVoice == true`, directive/non-softened lines are strictly
 * suppressed. Returns `null` when no salient cluster fires so callers fall back cleanly.
 */
object SalienceRuleEngine {
    private const val LOW_PCT = -25
    private const val HIGH_PCT = 25
    private const val PAUSE_RETURN_DAYS = 7
    private const val CONSECUTIVE_MISS_THRESHOLD = 3
    private const val ARCANA_PEAK_PCT = 55

    private val FATIGUE_KEYS = setOf(NoteEmotionalState.FATIGUE.name)
    private val ANXIETY_KEYS = setOf(NoteEmotionalState.ANXIETY.name)
    private val TENSION_KEYS = setOf(NoteEmotionalState.TENSION.name)
    private val CLARITY_KEYS = setOf(NoteEmotionalState.CLARITY.name, NoteEmotionalState.UPLIFT_BOUNDARIES.name)

    private val RULES: List<SalienceRule> = buildRules()

    fun ruleCount(): Int = RULES.size

    fun evaluate(
        ctx: DailyPersonalContext,
        isRu: Boolean,
        recentRuleIds: Set<String> = emptySet(),
        surface: CopySurface = CopySurface.HERO_HOOK,
    ): SalienceMatch? {
        val eligible = RULES.filter { rule ->
            (!ctx.softenVoice || rule.softened) && rule.predicate(ctx)
        }
        if (eligible.isEmpty()) return null

        val topPriority = eligible.maxOf { it.priority }
        val band = eligible.filter { it.priority == topPriority }
        val pool = band.filterNot { it.id in recentRuleIds }.ifEmpty { band }

        val seed = CopySeed.surfaceSeed(ctx.personSeed, surface, ctx.localEpochDay, extra = 0x5A11L)
        val idx = CopyPermutation.bijectiveIndex(ctx.localEpochDay.toLong().and(Long.MAX_VALUE), pool.size, seed)
        val chosen = pool[idx]
        val lineMap = if (isRu) SalienceLinesRu.lines else SalienceLinesEn.lines
        val text = lineMap[chosen.id] ?: return null
        return SalienceMatch(
            ruleId = chosen.id,
            text = text,
            priority = chosen.priority,
            softened = chosen.softened,
        )
    }

    private fun buildRules(): List<SalienceRule> = buildList {
        addCluster("anx_emo_crisis", priority = 97, softened = true) { ctx ->
            val anxiety = ctx.dominantNoteStateKey in ANXIETY_KEYS || (ctx.softenVoice && ctx.dailyArcanaIsCrisis)
            anxiety && (ctx.emotionalPct <= LOW_PCT || ctx.dailyArcanaIsCrisis)
        }
        addCluster("fat_phys_wane", priority = 96, softened = true) { ctx ->
            val fatigue = ctx.dominantNoteStateKey in FATIGUE_KEYS || ctx.polarity == EnergyPolarity.RESTORE
            fatigue && ctx.physicalPct <= LOW_PCT && isWaning(ctx.phaseIndex)
        }
        addCluster("misses_3", priority = 93, softened = true) { ctx ->
            ctx.consecutiveMisses >= CONSECUTIVE_MISS_THRESHOLD
        }
        addCluster("soft_ground", priority = 91, softened = true) { ctx ->
            ctx.softenVoice && (ctx.criticalChannels.isNotEmpty() || isWaningOrDark(ctx.phaseIndex) || ctx.polarity == EnergyPolarity.RESTORE)
        }
        addCluster("return_7d", priority = 88, softened = false) { ctx ->
            ctx.daysSinceLastActive >= PAUSE_RETURN_DAYS
        }
        addCluster("sun_eve", priority = 86, softened = false) { ctx ->
            ctx.isSundayEvening
        }
        addCluster("tens_mind_body", priority = 85, softened = true) { ctx ->
            val tense = ctx.dominantNoteStateKey in TENSION_KEYS || ctx.softenVoice
            tense && ctx.intellectualPct >= HIGH_PCT && ctx.physicalPct <= LOW_PCT
        }
        addCluster("arc_peak", priority = 82, softened = false) { ctx ->
            val spec = LensManifest.forModeKey(ctx.perceptionModeKey)
            spec.allowArcanaBridge && ctx.dailyArcanaIndex != null && !ctx.dailyArcanaIsCrisis &&
                maxAbsChannel(ctx) >= ARCANA_PEAK_PCT
        }
        addCluster("clar_wax_up", priority = 80, softened = false) { ctx ->
            ctx.dominantNoteStateKey in CLARITY_KEYS && isWaxing(ctx.phaseIndex) &&
                ctx.polarity == EnergyPolarity.RISE && !ctx.dailyArcanaIsCrisis
        }
    }

    private fun MutableList<SalienceRule>.addCluster(
        prefix: String,
        priority: Int,
        softened: Boolean,
        predicate: (DailyPersonalContext) -> Boolean,
    ) {
        for (i in 1..4) {
            add(SalienceRule("${prefix}_$i", priority, softened, predicate))
        }
    }

    private fun normPhase(phaseIndex: Int): Int = ((phaseIndex % 8) + 8) % 8
    private fun isWaxing(phaseIndex: Int): Boolean = normPhase(phaseIndex) in 1..3
    private fun isWaning(phaseIndex: Int): Boolean = normPhase(phaseIndex) in 5..7
    private fun isWaningOrDark(phaseIndex: Int): Boolean = normPhase(phaseIndex).let { it == 0 || it in 5..7 }
    private fun maxAbsChannel(ctx: DailyPersonalContext): Int =
        maxOf(abs(ctx.physicalPct), abs(ctx.emotionalPct), abs(ctx.intellectualPct))
}
