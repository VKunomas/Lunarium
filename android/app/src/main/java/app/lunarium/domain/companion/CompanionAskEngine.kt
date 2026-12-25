package app.lunarium.domain.companion

/**
 * Pure-Kotlin 21-question Ask Engine & contextual bridge picker for the Companion room.
 * Keeps every line <= 140 chars (question labels <= 34, bridge labels <= 28, prompts <= 72),
 * calm and grounded, free of clichés/digits/%/ellipses, lowercase polite «вы» in RU.
 */
enum class CompanionAskQuestion(val key: String, val isMysticOnly: Boolean = false) {
    HOW_ARE_YOU("how_are_you"),
    WHAT_TO_LEAN_ON("what_to_lean_on"),
    WHAT_YOU_NOTICED("what_you_noticed"),
    HOW_IS_TONIGHT("how_is_tonight"),
    BEST_FIRST_STEP("best_first_step"),
    WHAT_TO_SKIP("what_to_skip"),
    HOW_TO_REST("how_to_rest"),
    IS_IT_A_FAST_DAY("is_it_a_fast_day"),
    WHY_SO_TIRED("why_so_tired"),
    WHAT_HELPS_CLEAR_HEAD("what_helps_clear_head"),
    WHAT_ABOUT_MOON("what_about_moon"),
    WHAT_DO_RHYTHMS_SAY("what_do_rhythms_say"),
    WHEN_TO_PAUSE("when_to_pause"),
    HOW_TO_CLOSE_DAY("how_to_close_day"),
    WHAT_WENT_WELL("what_went_well"),
    NEED_QUIET_OR_ACTION("need_quiet_or_action"),
    HOW_TO_HANDLE_NOISE("how_to_handle_noise"),
    MORNING_OR_EVENING("morning_or_evening"),
    ANY_SIGN_TODAY("any_sign_today", isMysticOnly = true),
    MOON_MOOD_NOTE("moon_mood_note", isMysticOnly = true),
    ONE_SIMPLE_REMINDER("one_simple_reminder"),
}

enum class CompanionBridgeTarget(val key: String) {
    MY_MOON("my_moon"),
    SKY("sky"),
    BIORHYTHMS("biorhythms"),
    TAROT("tarot"),
}

data class CompanionBridgeSuggestion(
    val target: CompanionBridgeTarget,
    val label: String,
    val prompt: String = label,
)

object CompanionAskEngine {
    const val MAX_QUESTION_LABEL_CHARS = 34
    const val MAX_ANSWER_CHARS = 140
    const val MAX_BRIDGE_LABEL_CHARS = 28
    const val MAX_BRIDGE_PROMPT_CHARS = 72
    const val FRESH_QUESTION_COUNT = 3

    private val TENSE_PRIORITY = setOf(
        CompanionAskQuestion.WHAT_TO_SKIP,
        CompanionAskQuestion.HOW_TO_REST,
        CompanionAskQuestion.WHY_SO_TIRED,
        CompanionAskQuestion.WHEN_TO_PAUSE,
        CompanionAskQuestion.NEED_QUIET_OR_ACTION,
        CompanionAskQuestion.WHAT_TO_LEAN_ON,
    )
    private val FULL_MOON_PRIORITY = setOf(
        CompanionAskQuestion.WHAT_ABOUT_MOON,
        CompanionAskQuestion.HOW_IS_TONIGHT,
        CompanionAskQuestion.MOON_MOOD_NOTE,
        CompanionAskQuestion.WHAT_WENT_WELL,
    )

    fun askButtonLabel(isRu: Boolean): String = if (isRu) "Задать вопрос" else "Ask a question"

    fun quietExitLabel(isRu: Boolean): String =
        if (isRu) "Вернуться в Лунариум" else "Back to Lunarium"

    fun questionLabel(q: CompanionAskQuestion, isRu: Boolean): String =
        if (isRu) CompanionAskPoolRu.label(q) else CompanionAskPoolEn.label(q)

    fun answerQuestion(
        q: CompanionAskQuestion,
        snapshot: Wave8RoomSnapshot,
        forecastTense: Boolean,
        isFullMoon: Boolean,
        allowMystic: Boolean,
        isRu: Boolean,
    ): String = if (isRu) {
        CompanionAskPoolRu.answer(q, snapshot, forecastTense, isFullMoon, allowMystic)
    } else {
        CompanionAskPoolEn.answer(q, snapshot, forecastTense, isFullMoon, allowMystic)
    }

    /**
     * Picks exactly 3 distinct questions rotated deterministically by moment.
     * Excludes mystic-only questions when [allowMystic] is false and avoids [excludeKeys]
     * whenever at least 3 fresh eligible questions remain.
     */
    fun pickFreshQuestions(
        epochDay: Long,
        visitCount: Int,
        isFullMoon: Boolean,
        forecastTense: Boolean,
        allowMystic: Boolean,
        excludeKeys: Set<String> = emptySet(),
    ): List<CompanionAskQuestion> {
        val eligible = CompanionAskQuestion.entries.filter { allowMystic || !it.isMysticOnly }
        val nonExcluded = eligible.filter { it.key !in excludeKeys }
        val seed = mixSeed(
            epochDay,
            visitCount.toLong(),
            if (isFullMoon) 1L else 0L,
            if (forecastTense) 2L else 0L,
            if (allowMystic) 4L else 0L,
        )
        fun order(pool: List<CompanionAskQuestion>): List<CompanionAskQuestion> =
            pool.sortedBy { q ->
                val bonus = when {
                    isFullMoon && q in FULL_MOON_PRIORITY -> 0L
                    forecastTense && q in TENSE_PRIORITY -> 0L
                    else -> 1L
                }
                val hash = (mixSeed(seed, q.ordinal.toLong(), 31L, 17L, 7L) and 0x7FFF_FFFFL)
                bonus * 0x1_0000_0000L + hash
            }

        val orderedPrimary = order(nonExcluded)
        val picked = LinkedHashSet<CompanionAskQuestion>(FRESH_QUESTION_COUNT)
        for (q in orderedPrimary) {
            picked += q
            if (picked.size == FRESH_QUESTION_COUNT) return picked.toList()
        }
        for (q in order(eligible)) {
            picked += q
            if (picked.size == FRESH_QUESTION_COUNT) return picked.toList()
        }
        return picked.toList()
    }

    fun pickContextualBridge(
        epochDay: Long,
        visitCount: Int,
        forecastTense: Boolean,
        isFullMoon: Boolean,
        allowMystic: Boolean,
        isRu: Boolean,
    ): CompanionBridgeSuggestion {
        val target = when {
            isFullMoon -> CompanionBridgeTarget.SKY
            forecastTense -> CompanionBridgeTarget.BIORHYTHMS
            else -> {
                val pool = if (allowMystic) {
                    listOf(
                        CompanionBridgeTarget.MY_MOON,
                        CompanionBridgeTarget.SKY,
                        CompanionBridgeTarget.BIORHYTHMS,
                        CompanionBridgeTarget.TAROT,
                    )
                } else {
                    listOf(
                        CompanionBridgeTarget.MY_MOON,
                        CompanionBridgeTarget.SKY,
                        CompanionBridgeTarget.BIORHYTHMS,
                    )
                }
                val idx = (((epochDay + visitCount.toLong()) % pool.size) + pool.size) % pool.size
                pool[idx.toInt()]
            }
        }
        return CompanionBridgeSuggestion(
            target = target,
            label = bridgeLabel(target, isRu),
            prompt = bridgePrompt(target, isRu),
        )
    }

    fun bridgeLabel(target: CompanionBridgeTarget, isRu: Boolean): String =
        if (isRu) CompanionAskPoolRu.bridgeLabel(target) else CompanionAskPoolEn.bridgeLabel(target)

    fun bridgePrompt(target: CompanionBridgeTarget, isRu: Boolean): String =
        if (isRu) CompanionAskPoolRu.bridgePrompt(target) else CompanionAskPoolEn.bridgePrompt(target)

    private fun mixSeed(a: Long, b: Long, c: Long, d: Long, e: Long): Long {
        var h = a * -7046029254386353131L + 1140071481932319848L
        h = (h xor (b * -4417276706812531889L)) * 1099511628211L
        h = (h xor (c * 1609587929392839161L)) * -7046029254386353131L
        h = (h xor (d * 2862933555777941757L)) * 1140071481932319848L
        h = (h xor e) * -4417276706812531889L
        return h xor (h ushr 31)
    }
}
