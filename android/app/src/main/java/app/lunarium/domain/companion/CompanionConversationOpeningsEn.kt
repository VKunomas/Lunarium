package app.lunarium.domain.companion

/**
 * Literary English opening pool for 2–3-turn Companion conversations.
 * Warm vs lucid archetypes, zero ellipses, zero guilt, D-13 compliant.
 */
object CompanionConversationOpeningsEn {
    private fun h(id: String, w: CompanionDayWindow, a: CompanionArchetype, text: String, mystic: Boolean = false) =
        CompanionOpeningHook(id, w, a, text, mystic)

    private fun r(id: String, t: CompanionTopicKind, a: CompanionArchetype, tpl: String) =
        CompanionRecallTemplate(id, t, a, tpl)

    val POOL = CompanionOpeningPool(
        timeLabels = mapOf(
            CompanionDayWindow.MORNING to listOf("Quiet morning", "Early light", "Start of day", "First hours", "Fresh dawn"),
            CompanionDayWindow.DAY to listOf("Midday pause", "High light", "Middle of day", "Noon air", "Open afternoon"),
            CompanionDayWindow.EVENING to listOf("Quiet evening", "Day winding down", "Soft dusk", "Warm lamp hour", "Late light"),
            CompanionDayWindow.MIDNIGHT to listOf("Late hour", "Night stillness", "Past midnight", "Deep night", "Hushed hour"),
        ),
        phaseLabels = listOf(
            "New Moon", "Thin crescent", "First quarter", "Waxing Moon",
            "Full Moon", "Waning Moon", "Third quarter", "Darkening crescent",
        ),
        timeDistancePrefixes = listOf("Yesterday", "Two days ago", "A couple days ago", "Recently"),
        freshHooks = listOf(
            // MORNING — FLOWER
            h("en_o_m_fl_1", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Morning is still soft. How did you wake up today, light or a little heavy?"),
            h("en_o_m_fl_2", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "The first air feels cool and gentle. Do you crave quiet or movement first?"),
            h("en_o_m_fl_3", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Dew lingers on the leaves. What is asking for your warmth first today?"),
            h("en_o_m_fl_4", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Have you had one unhurried breath yet? Tell me how this morning feels."),
            h("en_o_m_fl_m1", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "A fresh lunar turn brushes the morning. What speaks quietest inside you?", mystic = true),
            // MORNING — CRYSTAL
            h("en_o_m_cr_1", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Morning clarity does not stay long. What tone arrived with the day?"),
            h("en_o_m_cr_2", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Before noon it is easier to see straight. Is your mind clear or already crowded?"),
            h("en_o_m_cr_3", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "The first facet of the day is clean. Is there one thing guarding your peace today?"),
            h("en_o_m_cr_4", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "An unhurried morning is rare. How much steady energy are you carrying in?"),
            h("en_o_m_cr_m1", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Dawn catches a faint sign in the glass. How balanced do you feel right now?", mystic = true),
            // DAY — FLOWER
            h("en_o_d_fl_1", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Midday is humming. Are you getting enough air in today's pace?"),
            h("en_o_d_fl_2", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "It is easy to forget yourself by noon. How are you truly feeling right now?"),
            h("en_o_d_fl_3", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Shade keeps the leaves steady. Does today feel gentle or pressing?"),
            h("en_o_d_fl_4", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Pause for a breath. What is pulling most at your warmth right now?"),
            h("en_o_d_fl_m1", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Daylight shifts tone as it moves. Did you feel a quiet turn in mood today?", mystic = true),
            // DAY — CRYSTAL
            h("en_o_d_cr_1", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Midday tells the truth about pace. Are you moving evenly or running thin?"),
            h("en_o_d_cr_2", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Clear noon dislikes extra noise. What is taking the most space in your head?"),
            h("en_o_d_cr_3", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "A quick check in motion. Do your energy and plans match today?"),
            h("en_o_d_cr_4", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Half the day is behind you. Is there room left for one quiet stop?"),
            h("en_o_d_cr_m1", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "High light reveals a subtler angle. Did something turn clearer on its own?", mystic = true),
            // EVENING — FLOWER
            h("en_o_e_fl_1", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "The day is softening now. What is sitting on your chest at this hour?"),
            h("en_o_e_fl_2", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Evening light rests lightly. Did today feel warm or tiring overall?"),
            h("en_o_e_fl_3", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "No hurry here. Has daytime rush loosened its grip yet?"),
            h("en_o_e_fl_4", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Evening invites rest. Do you feel like talking briefly or sitting in quiet?"),
            h("en_o_e_fl_m1", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Moonlight turns the leaves silver. What quiet feeling came with tonight?", mystic = true),
            // EVENING — CRYSTAL
            h("en_o_e_cr_1", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Evening cools the facets. In a few plain words, how did today land?"),
            h("en_o_e_cr_2", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Without harsh grading: what felt easier than expected, and what drained you?"),
            h("en_o_e_cr_3", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "The evening window is open. Is your head quiet or still sorting threads?"),
            h("en_o_e_cr_4", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Good to set stray weight down before rest. Is anything still lingering?"),
            h("en_o_e_cr_m1", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "A soft gleam rests inside the stone. Which note of today stands out cleanest?", mystic = true),
            // MIDNIGHT — FLOWER
            h("en_o_n_fl_1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Midnight asks no answers. If sleep waits, just tell me how you are right now."),
            h("en_o_n_fl_2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Night wraps the room softly. Do you feel calm or restless?"),
            h("en_o_n_fl_3", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Late hours are gentle for silence. What keeps you awake tonight?"),
            h("en_o_n_fl_4", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Nothing is urgent at this hour. Want quiet company or a few words?"),
            h("en_o_n_fl_m1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Night petals open only for stillness. Which thought feels kindest right now?", mystic = true),
            // MIDNIGHT — CRYSTAL
            h("en_o_n_cr_1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Darkness flattens the noise. Are you resting here or is a thought looping?"),
            h("en_o_n_cr_2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Late night prefers short lines. How steady is your breath and clarity?"),
            h("en_o_n_cr_3", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Heavy calls wait for morning light. Need silence or a plain word right now?"),
            h("en_o_n_cr_4", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Only moonlight stays on the facet. What makes it hard to close the day?"),
            h("en_o_n_cr_m1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Silver night light asks for quiet. Which single thread can wait until dawn?", mystic = true),
        ),
        recallTemplates = listOf(
            r("en_rec_tasks_fl", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.FLOWER, "{when} unfinished things sat heavy. Were you able to exhale and let some go?"),
            r("en_rec_tasks_cr", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.CRYSTAL, "{when} open tasks kept pulling at you. Did any clear, or do they still linger?"),
            r("en_rec_talk_fl", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.FLOWER, "{when} you carried a heavy conversation. Does your chest feel softer today?"),
            r("en_rec_talk_cr", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.CRYSTAL, "{when} a tense talk stayed with you. Has the dust settled or does it still echo?"),
            r("en_rec_low_fl", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.FLOWER, "{when} your energy ran low. Does your body feel any lighter today?"),
            r("en_rec_low_cr", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.CRYSTAL, "{when} you noted low energy. Is today's pace sitting steadier?"),
            r("en_rec_mind_fl", CompanionTopicKind.RACING_MIND, CompanionArchetype.FLOWER, "{when} your mind felt noisy. Is there a little more breathing room today?"),
            r("en_rec_mind_cr", CompanionTopicKind.RACING_MIND, CompanionArchetype.CRYSTAL, "{when} thoughts kept looping. Did any quiet order return?"),
            r("en_rec_calm_fl", CompanionTopicKind.QUIET_CALM, CompanionArchetype.FLOWER, "{when} things felt warm and steady. Is that quiet shore still close today?"),
            r("en_rec_calm_cr", CompanionTopicKind.QUIET_CALM, CompanionArchetype.CRYSTAL, "{when} the day felt clear and level. Did that tone carry forward?"),
            r("en_rec_lift_fl", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.FLOWER, "{when} a light lift surprised you. Does any of that warmth still linger?"),
            r("en_rec_lift_cr", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.CRYSTAL, "{when} an unexpected surge arrived. Are you still feeling that lift today?"),
            r("en_rec_choice_fl", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.FLOWER, "{when} a tough decision sat close. Does the way ahead feel gentler now?"),
            r("en_rec_choice_cr", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.CRYSTAL, "{when} you faced a hard choice. Has it turned clearer, or better to wait?"),
            r("en_rec_sil_fl", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.FLOWER, "{when} you needed pure quiet. Did you get enough space to rest?"),
            r("en_rec_sil_cr", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.CRYSTAL, "{when} you chose silence. Did that pause give you what you needed?"),
            r("en_rec_mix_fl", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.FLOWER, "{when} the day moved in waves. Does inside feel steadier today?"),
            r("en_rec_mix_cr", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.CRYSTAL, "{when} signals pulled both ways. Is the picture cleaner right now?"),
            r("en_rec_soc_fl", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.FLOWER, "{when} real warmth came from people close to you. Still glowing gently today?"),
            r("en_rec_soc_cr", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.CRYSTAL, "{when} a good moment with someone grounded you. Does it still hold steady?"),
        ),
        noteRecallFlower = "{when} you wrote: \"{note}\". Does that still tug at you today?",
        noteRecallCrystal = "{when} you noted: \"{note}\". How does it sit with you now?",
        turn1OptionsCalm = listOf(
            CompanionReplyOption("en_t1_calm", "Calm and steady", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            CompanionReplyOption("en_t1_tasks", "Unfinished things", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
            CompanionReplyOption("en_t1_low", "Low energy today", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            CompanionReplyOption("en_t1_sil", "Just sit in quiet", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
        ),
        turn1OptionsTense = listOf(
            CompanionReplyOption("en_t1_lift", "Surprisingly light", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.UNEXPECTED_LIFT, contrastWithForecast = true),
            CompanionReplyOption("en_t1_low", "Heavy, low energy", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            CompanionReplyOption("en_t1_mind", "Noisy mind", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
            CompanionReplyOption("en_t1_sil", "Just need quiet", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
        ),
        matchCheckPrompt = "Did this match your day?",
    )
}
