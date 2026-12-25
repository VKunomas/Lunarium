package app.lunarium.domain.companion

/**
 * Calm, grounded Russian Turn-2 semantic option families, 1-pill finale labels, and hypothesis labels.
 * Strictly lowercase polite «вы», gender-neutral, zero ellipses, every option <= 44 chars.
 */
object CompanionTurn2FamiliesRu {
    val POOL = CompanionTurn2FamilyPool(
        families = mapOf(
            Turn2ReplyFamily.LIGHT_SUPPORT to listOf(
                CompanionReplyOption("ru_f_light_1", "Оставить спокойный темп", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                CompanionReplyOption("ru_f_light_2", "Хороший настрой на вечер", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                CompanionReplyOption("ru_f_light_3", "На сегодня хватит", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM, closesImmediately = true),
            ),
            Turn2ReplyFamily.NOISE_TASKS to listOf(
                CompanionReplyOption("ru_f_noise_1", "Сделаю одно небольшое дело", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
                CompanionReplyOption("ru_f_noise_2", "Отложу остальное до утра", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE),
                CompanionReplyOption("ru_f_noise_3", "Сделаю короткий перерыв", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
            ),
            Turn2ReplyFamily.FATIGUE_RESIDUE to listOf(
                CompanionReplyOption("ru_f_fatig_1", "Просто немного отдохну", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
                CompanionReplyOption("ru_f_fatig_2", "Побуду без разговоров", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE),
                CompanionReplyOption("ru_f_fatig_3", "Закончу день пораньше", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
            ),
        ),
        quietFinaleLabels = mapOf(
            QuietFinaleKind.BREATHE_MINUTE to "Подышать минуту",
            QuietFinaleKind.STAY_IN_SILENCE to "Побыть в тишине",
            QuietFinaleKind.SAVE_WARMTH to "Сберечь настрой",
        ),
        hypothesisLabels = HypothesisPromptLabels(
            prompt = "Похоже на вас?",
            confirmLabel = "Да, точно",
            rejectLabel = "Сегодня иначе",
        ),
    )
}
