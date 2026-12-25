package app.lunarium.domain.companion

/**
 * Calm, grounded English Turn-2 semantic option families, 1-pill finale labels, and hypothesis labels.
 * Clear and natural, zero ellipses, zero guilt, every option <= 44 chars.
 */
object CompanionTurn2FamiliesEn {
    val POOL = CompanionTurn2FamilyPool(
        families = mapOf(
            Turn2ReplyFamily.LIGHT_SUPPORT to listOf(
                CompanionReplyOption("en_f_light_1", "Keep the steady pace", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                CompanionReplyOption("en_f_light_2", "Good mood for tonight", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                CompanionReplyOption("en_f_light_3", "Enough for today", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM, closesImmediately = true),
            ),
            Turn2ReplyFamily.NOISE_TASKS to listOf(
                CompanionReplyOption("en_f_noise_1", "Do one small task", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
                CompanionReplyOption("en_f_noise_2", "Leave the rest till dawn", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE),
                CompanionReplyOption("en_f_noise_3", "Take a short break", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
            ),
            Turn2ReplyFamily.FATIGUE_RESIDUE to listOf(
                CompanionReplyOption("en_f_fatig_1", "Rest for a little while", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
                CompanionReplyOption("en_f_fatig_2", "Skip talking for now", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE),
                CompanionReplyOption("en_f_fatig_3", "Wrap up early today", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
            ),
        ),
        quietFinaleLabels = mapOf(
            QuietFinaleKind.BREATHE_MINUTE to "Breathe for a minute",
            QuietFinaleKind.STAY_IN_SILENCE to "Stay in quiet",
            QuietFinaleKind.SAVE_WARMTH to "Keep the mood",
        ),
        hypothesisLabels = HypothesisPromptLabels(
            prompt = "Sound like you?",
            confirmLabel = "Yes, that fits",
            rejectLabel = "Different today",
        ),
    )
}
