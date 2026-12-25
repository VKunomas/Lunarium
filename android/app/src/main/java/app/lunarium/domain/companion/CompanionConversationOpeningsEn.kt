package app.lunarium.domain.companion

/**
 * Calm, grounded English opening pool for 1–2-turn Companion conversations.
 * Warm Flower vs clear Crystal voice, zero ellipses, zero guilt, zero AI-therapist clichés.
 */
object CompanionConversationOpeningsEn {
    private fun h(id: String, w: CompanionDayWindow, a: CompanionArchetype, text: String, mystic: Boolean = false) =
        CompanionOpeningHook(id, w, a, text, mystic)

    private fun r(id: String, t: CompanionTopicKind, a: CompanionArchetype, tpl: String) =
        CompanionRecallTemplate(id, t, a, tpl)

    val SCENARIOS: List<CompanionOpeningScenario> = listOf(
        CompanionOpeningScenario(
            id = "morning_pace",
            question = "How is this morning shaping up — calm, or already rushed?",
            options = listOf(
                CompanionReplyOption("en_sc_mp_1", "Calm so far", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                CompanionReplyOption("en_sc_mp_2", "Already busy", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
                CompanionReplyOption("en_sc_mp_3", "Still warming up", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
                CompanionReplyOption("en_sc_mp_4", "Need some quiet", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
            ),
            windows = setOf(CompanionDayWindow.MORNING),
        ),
        CompanionOpeningScenario(
            id = "surroundings_check",
            question = "Is it hectic around you, or did you find a brief breather?",
            options = listOf(
                CompanionReplyOption("en_sc_sc_1", "Loud and busy here", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
                CompanionReplyOption("en_sc_sc_2", "Caught a breather", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                CompanionReplyOption("en_sc_sc_3", "On the move now", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.MIXED_WAVES),
                CompanionReplyOption("en_sc_sc_4", "Just stopping by", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
            ),
            windows = setOf(CompanionDayWindow.MORNING, CompanionDayWindow.DAY, CompanionDayWindow.EVENING),
        ),
        CompanionOpeningScenario(
            id = "energy_pacing",
            question = "How is your energy today — steady for plans, or time to slow down?",
            options = listOf(
                CompanionReplyOption("en_sc_ep_1", "Steady energy", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                CompanionReplyOption("en_sc_ep_2", "Want a slower pace", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
                CompanionReplyOption("en_sc_ep_3", "Tiredness built up", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
                CompanionReplyOption("en_sc_ep_4", "Surprisingly bright", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.UNEXPECTED_LIFT, contrastWithForecast = true),
            ),
            windows = setOf(CompanionDayWindow.MORNING, CompanionDayWindow.DAY, CompanionDayWindow.EVENING),
        ),
        CompanionOpeningScenario(
            id = "tense_focus",
            question = "Today looks packed — what is taking most of your attention?",
            options = listOf(
                CompanionReplyOption("en_sc_tf_1", "Work tasks", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
                CompanionReplyOption("en_sc_tf_2", "A tough conversation", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.HEAVY_TALK),
                CompanionReplyOption("en_sc_tf_3", "Too many small things", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
                CompanionReplyOption("en_sc_tf_4", "Taking it steady", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.UNEXPECTED_LIFT, contrastWithForecast = true),
            ),
            windows = setOf(CompanionDayWindow.MORNING, CompanionDayWindow.DAY, CompanionDayWindow.EVENING),
            tensePreferred = true,
        ),
        CompanionOpeningScenario(
            id = "evening_unwind",
            question = "How did today go — able to exhale, or are tasks still spinning?",
            options = listOf(
                CompanionReplyOption("en_sc_eu_1", "Starting to unwind", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                CompanionReplyOption("en_sc_eu_2", "Tasks still spinning", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
                CompanionReplyOption("en_sc_eu_3", "A tough day overall", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
                CompanionReplyOption("en_sc_eu_4", "Calm, even evening", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            ),
            windows = setOf(CompanionDayWindow.EVENING),
        ),
        CompanionOpeningScenario(
            id = "late_full_moon",
            question = "Late hour — are thoughts asking for pause, or turning clearer?",
            options = listOf(
                CompanionReplyOption("en_sc_lf_1", "Clearer and calmer", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
                CompanionReplyOption("en_sc_lf_2", "Thoughts still running", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
                CompanionReplyOption("en_sc_lf_3", "Just catching my breath", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
                CompanionReplyOption("en_sc_lf_4", "Time to turn in", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
            ),
            windows = setOf(CompanionDayWindow.MIDNIGHT, CompanionDayWindow.EVENING),
            fullMoonPreferred = true,
        ),
    )

    val POOL = CompanionOpeningPool(
        timeLabels = mapOf(
            CompanionDayWindow.MORNING to listOf("Good morning", "Quiet morning", "For this morning", "Into this morning"),
            CompanionDayWindow.DAY to listOf("For this moment", "Quiet pause", "Right now", "Midday pause"),
            CompanionDayWindow.EVENING to listOf("For this evening", "Quiet evening", "For this moment", "Day winding down"),
            CompanionDayWindow.MIDNIGHT to listOf("Before sleep", "For this night", "Night stillness", "Late moment"),
        ),
        phaseLabels = listOf(
            "New Moon", "Thin crescent", "First quarter", "Waxing Moon",
            "Full Moon", "Waning Moon", "Third quarter", "Darkening crescent",
        ),
        timeDistancePrefixes = listOf("Yesterday", "Two days ago", "A couple days ago", "Recently"),
        freshHooks = listOf(
            // MORNING — FLOWER
            h("en_o_m_fl_1", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Morning is still soft. How did you sleep and how does the day feel?"),
            h("en_o_m_fl_2", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "The air is cool this morning. Do you feel like starting slow or moving right in?"),
            h("en_o_m_fl_3", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "The day is just waking up. What do you feel like doing first?"),
            h("en_o_m_fl_4", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "A brief minute before things begin. How does this morning feel?"),
            h("en_o_m_fl_m1", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "A new lunar turn begins today. What tone arrived with this morning?", mystic = true),
            // MORNING — CRYSTAL
            h("en_o_m_cr_1", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Morning makes the main things easier to see. What tone are you starting with?"),
            h("en_o_m_cr_2", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Mornings are usually clearer. Do today's plans look steady or scattered?"),
            h("en_o_m_cr_3", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Early light is still even. Is there one thing that matters most today?"),
            h("en_o_m_cr_4", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "An unhurried start. How is your energy holding up right now?"),
            h("en_o_m_cr_m1", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "A new lunar day is taking shape. What feels worth keeping in view today?", mystic = true),
            // DAY — FLOWER
            h("en_o_d_fl_1", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Halfway through the day. Are you keeping a pace that fits you?"),
            h("en_o_d_fl_2", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "A short breather between tasks. How are you feeling right now?"),
            h("en_o_d_fl_3", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Midday can get busy. Is today flowing evenly or feeling tiring?"),
            h("en_o_d_fl_4", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "A brief stop. What is taking up most of your day right now?"),
            h("en_o_d_fl_m1", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Daylight shifts as the hours pass. Has your mood changed since morning?", mystic = true),
            // DAY — CRYSTAL
            h("en_o_d_cr_1", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Midday shows the real pace. Does your energy match what is on today?"),
            h("en_o_d_cr_2", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "A quick midday check. What is taking the most attention right now?"),
            h("en_o_d_cr_3", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Half the day is behind you. Are you managing without overloading?"),
            h("en_o_d_cr_4", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Five free minutes. Is there room for a short break today?"),
            h("en_o_d_cr_m1", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "By noon the picture looks sharper. Did anything turn out simpler than expected?", mystic = true),
            // EVENING — FLOWER
            h("en_o_e_fl_1", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "The day is winding down. How did it go for you?"),
            h("en_o_e_fl_2", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Evening light feels softer. Did you manage to get a bit of rest today?"),
            h("en_o_e_fl_3", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Time to ease off the pace. How is your mood this evening?"),
            h("en_o_e_fl_4", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Daytime tasks are wrapping up. Want a brief chat or just quiet rest?"),
            h("en_o_e_fl_m1", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "The evening sky brightens with moonlight. What stood out from today?", mystic = true),
            // EVENING — CRYSTAL
            h("en_o_e_cr_1", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "The day is wrapping up. In a few plain words, how did it go?"),
            h("en_o_e_cr_2", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "No harsh grading: what went well today, and what tired you out?"),
            h("en_o_e_cr_3", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Evening is here. Have you set tasks aside, or are they still lingering?"),
            h("en_o_e_cr_4", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Good to close with a simple note before rest. How was today?"),
            h("en_o_e_cr_m1", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "The Moon shows clearer toward evening. Which part of today stands out most?", mystic = true),
            // MIDNIGHT — FLOWER
            h("en_o_n_fl_1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Late hour. If you are still awake, a few words are plenty to check in."),
            h("en_o_n_fl_2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Late hour. Do you feel calm right now, or are thoughts still busy?"),
            h("en_o_n_fl_3", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Getting late tonight. What is keeping you from turning in?"),
            h("en_o_n_fl_4", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Nothing urgent at this hour. Want quiet rest or a quick line?"),
            h("en_o_n_fl_m1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Midnight has settled in. What feels good to leave until morning?", mystic = true),
            // MIDNIGHT — CRYSTAL
            h("en_o_n_cr_1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Late evening tonight. Stopping by briefly, or is something on your mind?"),
            h("en_o_n_cr_2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Late night suits short lines. How are you feeling right now?"),
            h("en_o_n_cr_3", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Tough calls are easier in daylight. Need a pause or a couple of words?"),
            h("en_o_n_cr_4", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "A late evening tonight. What makes it hard to close the day?"),
            h("en_o_n_cr_m1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Night light feels even and calm. Which one thought can wait until dawn?", mystic = true),
        ),
        recallTemplates = listOf(
            r("en_rec_tasks_fl", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.FLOWER, "{when} there were unfinished tasks. Did you clear them, or are they still waiting?"),
            r("en_rec_tasks_cr", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.CRYSTAL, "{when} a few tasks stayed open. Did any of them move forward?"),
            r("en_rec_talk_fl", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.FLOWER, "{when} you had a tough talk. Does today feel calmer?"),
            r("en_rec_talk_cr", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.CRYSTAL, "{when} a tense conversation took energy. Has that settled?"),
            r("en_rec_low_fl", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.FLOWER, "{when} your energy was low. Do you feel a bit brighter today?"),
            r("en_rec_low_cr", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.CRYSTAL, "{when} you noted a dip in energy. Is today's pace easier?"),
            r("en_rec_mind_fl", CompanionTopicKind.RACING_MIND, CompanionArchetype.FLOWER, "{when} there was a lot on your mind. Does today feel lighter?"),
            r("en_rec_mind_cr", CompanionTopicKind.RACING_MIND, CompanionArchetype.CRYSTAL, "{when} thoughts stayed busy. Did you get some time to switch off?"),
            r("en_rec_calm_fl", CompanionTopicKind.QUIET_CALM, CompanionArchetype.FLOWER, "{when} the day felt calm. Did that steady feeling stay with you?"),
            r("en_rec_calm_cr", CompanionTopicKind.QUIET_CALM, CompanionArchetype.CRYSTAL, "{when} things went smoothly and clearly. Same tone today?"),
            r("en_rec_lift_fl", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.FLOWER, "{when} things unexpectedly felt light. Is that lift still around?"),
            r("en_rec_lift_cr", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.CRYSTAL, "{when} a clear surge of energy arrived. Still feeling it today?"),
            r("en_rec_choice_fl", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.FLOWER, "{when} you faced a hard choice. Does the direction feel clearer now?"),
            r("en_rec_choice_cr", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.CRYSTAL, "{when} you were weighing a tough decision. Has the picture cleared?"),
            r("en_rec_sil_fl", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.FLOWER, "{when} you wanted quiet without talking. Did you get enough rest?"),
            r("en_rec_sil_cr", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.CRYSTAL, "{when} you chose silence. Did that pause help?"),
            r("en_rec_mix_fl", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.FLOWER, "{when} the day went in waves. Does today feel steadier?"),
            r("en_rec_mix_cr", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.CRYSTAL, "{when} the day was uneven. Is it calmer right now?"),
            r("en_rec_soc_fl", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.FLOWER, "{when} you had a good visit. Nice to carry that into today?"),
            r("en_rec_soc_cr", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.CRYSTAL, "{when} good company steadied the day. Does that feeling still hold?"),
        ),
        noteRecallFlower = "{when} you wrote: \"{note}\". How does that sit today?",
        noteRecallCrystal = "{when} you noted: \"{note}\". What changed since then?",
        turn1OptionsCalm = listOf(
            CompanionReplyOption("en_t1_calm", "Calm and steady", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            CompanionReplyOption("en_t1_tasks", "Unfinished tasks", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
            CompanionReplyOption("en_t1_low", "A bit low on energy", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            CompanionReplyOption("en_t1_sil", "Just rest in quiet", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
        ),
        turn1OptionsTense = listOf(
            CompanionReplyOption("en_t1_lift", "Surprisingly easy", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.UNEXPECTED_LIFT, contrastWithForecast = true),
            CompanionReplyOption("en_t1_low", "Tough, low energy", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            CompanionReplyOption("en_t1_mind", "A lot on my mind", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
            CompanionReplyOption("en_t1_sil", "Just want quiet", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
        ),
        matchCheckPrompt = "Did this match your day?",
    )
}
