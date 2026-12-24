package app.lunarium.domain.companion

/**
 * Literary English Turn-2 reactions and 40 Turn-3 closures with tomorrow bridges.
 * Warm Flower vs lucid Crystal voice, zero ellipses, zero guilt, D-13 compliant.
 */
object CompanionConversationBranchesEn {
    private fun t2(id: String, t: CompanionTopicKind, a: CompanionArchetype, text: String) =
        CompanionTurn2Line(id, t, a, text)

    private fun t3(id: String, a: CompanionArchetype, text: String, bridge: CompanionTopicKind?, act: CompanionActionHint) =
        CompanionTurn3Line(id, a, text, bridge, act)

    val POOL = CompanionBranchPool(
        turn2Reactions = listOf(
            t2("en_t2_tasks_fl", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.FLOWER, "Open loops quietly weigh on the shoulders. Pick one gentle piece and let the rest wait."),
            t2("en_t2_tasks_cr", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.CRYSTAL, "Backlogs rarely hurt as much as the noise around them. One clear step is enough for now."),
            t2("en_t2_talk_fl", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.FLOWER, "Heavy conversations echo inside for a while. Give yourself quiet room before trying to fix anything."),
            t2("en_t2_talk_cr", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.CRYSTAL, "Sharp exchanges drain clarity quickly. Best to exhale and skip replaying the other side right now."),
            t2("en_t2_low_fl", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.FLOWER, "When energy dips, your body asks for warmth instead of heroics. You have every right to slow down."),
            t2("en_t2_low_cr", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.CRYSTAL, "Low energy is just honest weather. A steady pace beats pushing against the curve."),
            t2("en_t2_mind_fl", CompanionTopicKind.RACING_MIND, CompanionArchetype.FLOWER, "When thoughts loop fast, one slow exhale helps right away. The body remembers stillness first."),
            t2("en_t2_mind_cr", CompanionTopicKind.RACING_MIND, CompanionArchetype.CRYSTAL, "A crowded mind rarely clears with more debate. A short quiet pause cools things faster."),
            t2("en_t2_calm_fl", CompanionTopicKind.QUIET_CALM, CompanionArchetype.FLOWER, "Good to hear about steady calm. Stay inside that warmth a little longer without rushing."),
            t2("en_t2_calm_cr", CompanionTopicKind.QUIET_CALM, CompanionArchetype.CRYSTAL, "Level clarity is rare. Worth quietly noting what helped you hold it today."),
            t2("en_t2_lift_fl", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.FLOWER, "Lightness arrived right on time. Let yourself enjoy it without second-guessing."),
            t2("en_t2_lift_cr", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.CRYSTAL, "A genuine lift reads clearly. No need to over-explain it; just use it cleanly."),
            t2("en_t2_choice_fl", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.FLOWER, "Hard choices unsettle the chest. Often the honest answer shows up once you stop forcing it."),
            t2("en_t2_choice_cr", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.CRYSTAL, "Tough forks dislike haste. Notice which path leaves more quiet inside you."),
            t2("en_t2_sil_fl", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.FLOWER, "We can sit in silence. Nothing needs explaining here."),
            t2("en_t2_sil_cr", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.CRYSTAL, "Understood. Sometimes the cleanest conversation is quiet space."),
            t2("en_t2_mix_fl", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.FLOWER, "Days that pull both ways tire you fast. Lean into whichever part feels warmer."),
            t2("en_t2_mix_cr", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.CRYSTAL, "Uneven days rarely fit one label. Leave the mixed parts alone until morning."),
            t2("en_t2_soc_fl", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.FLOWER, "Real warmth from close people heals quieter than advice. Glad today had that."),
            t2("en_t2_soc_cr", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.CRYSTAL, "Steady support shows in how easily you breathe afterward. Good ground for the day."),
        ),
        contrastFlower = "Interesting: the rhythm looked quieter, yet you feel bright inside. Your own warmth beat the forecast.",
        contrastCrystal = "A clean mismatch with the forecast: you feel lighter than expected. Worth saving as a sharp note.",
        silenceCloseFlower = "Quiet company then. Safe to simply rest here.",
        silenceCloseCrystal = "Agreed. Leaving clean silence for you.",
        unknownFallbackFlower = "I may not have caught the exact shade, though I hear it matters to you. Want to point a bit closer?",
        unknownFallbackCrystal = "Honestly, that thought sits wider than my simple keywords. Which angle feels closest?",
        turn2Options = listOf(
            CompanionReplyOption("en_t2_opt_rest", "Feels a little lighter", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            CompanionReplyOption("en_t2_opt_breath", "Need a quiet pause", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE),
            CompanionReplyOption("en_t2_opt_close", "Enough for today", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM, closesImmediately = true),
        ),
        unknownClarifyOptions = listOf(
            CompanionReplyOption("en_u_low", "Mostly fatigue", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            CompanionReplyOption("en_u_mind", "Busy thoughts", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
            CompanionReplyOption("en_u_calm", "All steady", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            CompanionReplyOption("en_u_sil", "Leave it quiet", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
        ),
        turn3Closures = listOf(
            // 20 FLOWER closures
            t3("en_t3_fl_01", CompanionArchetype.FLOWER, "Let today's noise drift off. Tomorrow I will ask whether things feel lighter.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.BREATHING),
            t3("en_t3_fl_02", CompanionArchetype.FLOWER, "Drop your shoulders slightly. A few unhurried breaths will serve you well.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.BREATHING),
            t3("en_t3_fl_03", CompanionArchetype.FLOWER, "I will keep this gently. Tomorrow we pick up without haste.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.SILENCE),
            t3("en_t3_fl_04", CompanionArchetype.FLOWER, "Good that you took a minute for yourself. Check your rhythms if you want clarity.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_fl_05", CompanionArchetype.FLOWER, "That light stays close. Wishing you a soft, unhurried rest of the day.", CompanionTopicKind.UNEXPECTED_LIFT, CompanionActionHint.SILENCE),
            t3("en_t3_fl_06", CompanionArchetype.FLOWER, "Do not rush the answer tonight. We can look again gently tomorrow morning.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("en_t3_fl_07", CompanionArchetype.FLOWER, "Exhale what is extra. Rest matters more than one more task.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("en_t3_fl_08", CompanionArchetype.FLOWER, "Keep that warmth close. Tomorrow I will check how it carried forward.", CompanionTopicKind.SOCIAL_WARMTH, CompanionActionHint.SILENCE),
            t3("en_t3_fl_09", CompanionArchetype.FLOWER, "Living things do not grow on command. Being gentler today is plenty.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.SILENCE),
            t3("en_t3_fl_10", CompanionArchetype.FLOWER, "If the day still buzzes, two minutes of slow breathing can smooth the pace.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.BREATHING),
            t3("en_t3_fl_11", CompanionArchetype.FLOWER, "Leave the heavy words at the door. Tomorrow morning feels kinder.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.BREATHING),
            t3("en_t3_fl_12", CompanionArchetype.FLOWER, "Checking in softly already counts as care. Glance at your curves whenever you wish.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_fl_13", CompanionArchetype.FLOWER, "One small finished thing beats haste. I will check in on it tomorrow.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.SILENCE),
            t3("en_t3_fl_14", CompanionArchetype.FLOWER, "May the air around you stay quiet. I am here whenever you return.", CompanionTopicKind.NEED_SILENCE, CompanionActionHint.SILENCE),
            t3("en_t3_fl_15", CompanionArchetype.FLOWER, "If you feel drawn, open the daily card as a quiet hint without pressure.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("en_t3_fl_16", CompanionArchetype.FLOWER, "Worth keeping today's softness intact. Have a calm rest of the day.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            t3("en_t3_fl_17", CompanionArchetype.FLOWER, "A slow exhale lowers tension faster than words. Try it whenever you need.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("en_t3_fl_18", CompanionArchetype.FLOWER, "Tomorrow I will ask whether the wave settled. For now, simply rest.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.SILENCE),
            t3("en_t3_fl_19", CompanionArchetype.FLOWER, "Your rhythm curves show where to keep the pace soft.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_fl_20", CompanionArchetype.FLOWER, "Thank you for speaking honestly. Thoughts find softer ground in quiet.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            // 20 CRYSTAL closures
            t3("en_t3_cr_01", CompanionArchetype.CRYSTAL, "Clearer now. Tomorrow I will ask whether that open thread moved.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_cr_02", CompanionArchetype.CRYSTAL, "Enough for this hour. A few calm breaths will let the mind cool.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("en_t3_cr_03", CompanionArchetype.CRYSTAL, "Noted cleanly. Next time we can compare what shifted.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.SILENCE),
            t3("en_t3_cr_04", CompanionArchetype.CRYSTAL, "Fresh perspective restores precision. Take a look at your rhythm curve if helpful.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_cr_05", CompanionArchetype.CRYSTAL, "Decisions ripen faster without pressure. Let us revisit tomorrow.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("en_t3_cr_06", CompanionArchetype.CRYSTAL, "One clean pause saves more energy than an extra hour of rush.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.SILENCE),
            t3("en_t3_cr_07", CompanionArchetype.CRYSTAL, "Friction fades slowly. Tomorrow I will check whether it settled.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.SILENCE),
            t3("en_t3_cr_08", CompanionArchetype.CRYSTAL, "Clarity holds steady. A good point to close cleanly.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            t3("en_t3_cr_09", CompanionArchetype.CRYSTAL, "If your head stays warm, short breathing restores clean attention.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("en_t3_cr_10", CompanionArchetype.CRYSTAL, "Good to catch when lived experience beats the forecast. Saving that note.", CompanionTopicKind.UNEXPECTED_LIFT, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_cr_11", CompanionArchetype.CRYSTAL, "No need to solve everything today. One solid anchor beats a long list.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.SILENCE),
            t3("en_t3_cr_12", CompanionArchetype.CRYSTAL, "Real support steadies the whole day. Keeping that observation.", CompanionTopicKind.SOCIAL_WARMTH, CompanionActionHint.SILENCE),
            t3("en_t3_cr_13", CompanionArchetype.CRYSTAL, "If curious, check the daily symbol for a fresh angle.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("en_t3_cr_14", CompanionArchetype.CRYSTAL, "Low energy calls for rest, not harsh judgment. Take it seriously.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.SILENCE),
            t3("en_t3_cr_15", CompanionArchetype.CRYSTAL, "May the rest of the day stay even. Your rhythm check is always ready.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_cr_16", CompanionArchetype.CRYSTAL, "Closing this thread until tomorrow. Nothing left hanging here.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.SILENCE),
            t3("en_t3_cr_17", CompanionArchetype.CRYSTAL, "When noise builds up, silence outperforms analysis. Keep it close.", CompanionTopicKind.NEED_SILENCE, CompanionActionHint.BREATHING),
            t3("en_t3_cr_18", CompanionArchetype.CRYSTAL, "Mixed signals smooth out by morning. We can look again then.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.SILENCE),
            t3("en_t3_cr_19", CompanionArchetype.CRYSTAL, "Well put. Leaving that clarity untouched.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            t3("en_t3_cr_20", CompanionArchetype.CRYSTAL, "A clean place to stop. Tomorrow starts fresh.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.SILENCE),
        ),
    )
}
