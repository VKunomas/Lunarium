package app.lunarium.domain.companion

/**
 * Calm, grounded English reactions and 40 concise closures with natural tomorrow bridges.
 * Warm Flower vs clear Crystal voice, zero ellipses, zero guilt, zero AI-therapist clichés.
 */
object CompanionConversationBranchesEn {
    private fun t2(id: String, t: CompanionTopicKind, a: CompanionArchetype, text: String) =
        CompanionTurn2Line(id, t, a, text)

    private fun t3(id: String, a: CompanionArchetype, text: String, bridge: CompanionTopicKind?, act: CompanionActionHint) =
        CompanionTurn3Line(id, a, text, bridge, act)

    val POOL = CompanionBranchPool(
        turn2Reactions = listOf(
            t2("en_t2_tasks_fl", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.FLOWER, "Open tasks pull at your attention. Pick one small piece and let the rest wait."),
            t2("en_t2_tasks_cr", CompanionTopicKind.UNFINISHED_TASKS, CompanionArchetype.CRYSTAL, "Backlogs rarely look as bad once started. One plain step is plenty for today."),
            t2("en_t2_talk_fl", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.FLOWER, "A tough conversation takes a little time to settle. No need to revisit it right away."),
            t2("en_t2_talk_cr", CompanionTopicKind.HEAVY_TALK, CompanionArchetype.CRYSTAL, "Tense talks drain energy fast. Better to switch gears than replay it now."),
            t2("en_t2_low_fl", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.FLOWER, "When energy dips, slowing down makes sense. Plain rest helps more than pushing."),
            t2("en_t2_low_cr", CompanionTopicKind.LOW_ENERGY, CompanionArchetype.CRYSTAL, "Low energy happens to everyone. Easing the pace beats fighting fatigue."),
            t2("en_t2_mind_fl", CompanionTopicKind.RACING_MIND, CompanionArchetype.FLOWER, "When thoughts pile up, a short walk or a slow exhale helps clear the air."),
            t2("en_t2_mind_cr", CompanionTopicKind.RACING_MIND, CompanionArchetype.CRYSTAL, "More thinking rarely quiets busy thoughts. A quick change of pace works faster."),
            t2("en_t2_calm_fl", CompanionTopicKind.QUIET_CALM, CompanionArchetype.FLOWER, "Good to hear the day feels steady. A calm rhythm saves energy on its own."),
            t2("en_t2_calm_cr", CompanionTopicKind.QUIET_CALM, CompanionArchetype.CRYSTAL, "An even, clear day is rare. Glad things are moving smoothly."),
            t2("en_t2_lift_fl", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.FLOWER, "A lighter mood showed up right on time. Nice to have an easier day."),
            t2("en_t2_lift_cr", CompanionTopicKind.UNEXPECTED_LIFT, CompanionArchetype.CRYSTAL, "That lift comes through clearly. Good moment to lean into what matters."),
            t2("en_t2_choice_fl", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.FLOWER, "Tough choices rarely click in a rush. Sleeping on it often helps."),
            t2("en_t2_choice_cr", CompanionTopicKind.HARD_CHOICE, CompanionArchetype.CRYSTAL, "Forks dislike haste. Morning light usually brings a cleaner view."),
            t2("en_t2_sil_fl", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.FLOWER, "Okay. Easy to sit quietly and take a breather."),
            t2("en_t2_sil_cr", CompanionTopicKind.NEED_SILENCE, CompanionArchetype.CRYSTAL, "Got it. Sometimes the best break is simply quiet."),
            t2("en_t2_mix_fl", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.FLOWER, "Uneven days wear you out quickly. Easy to leave it as is and rest."),
            t2("en_t2_mix_cr", CompanionTopicKind.MIXED_WAVES, CompanionArchetype.CRYSTAL, "Up-and-down days rarely fit one label. Morning usually smooths them out."),
            t2("en_t2_soc_fl", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.FLOWER, "A good meeting brightens the whole day. Glad you had one."),
            t2("en_t2_soc_cr", CompanionTopicKind.SOCIAL_WARMTH, CompanionArchetype.CRYSTAL, "Steady company makes a real difference. Worth remembering."),
        ),
        contrastFlower = "Interesting: rhythms looked quieter today, yet things feel light. Your own pace outweighed the forecast.",
        contrastCrystal = "Notable contrast with the forecast: today feels easier than expected. Useful note to keep.",
        silenceCloseFlower = "Okay, quiet time then. Rest well.",
        silenceCloseCrystal = "Agreed. Leaving quiet for you.",
        unknownFallbackFlower = "Thanks for sharing that. Glad you put it in your own words.",
        unknownFallbackCrystal = "Noted. Keeping that line simply as you wrote it.",
        turn2Options = listOf(
            CompanionReplyOption("en_t2_opt_rest", "Feels a bit easier", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            CompanionReplyOption("en_t2_opt_breath", "Need a quiet pause", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE),
            CompanionReplyOption("en_t2_opt_close", "Enough for today", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM, closesImmediately = true),
        ),
        unknownClarifyOptions = listOf(
            CompanionReplyOption("en_u_low", "Mostly tired", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            CompanionReplyOption("en_u_mind", "Lots on my mind", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
            CompanionReplyOption("en_u_calm", "All steady", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            CompanionReplyOption("en_u_sil", "Leave it quiet", CompanionMoodChip.NEED_QUIET, CompanionTopicKind.NEED_SILENCE, closesImmediately = true),
        ),
        turn3Closures = listOf(
            // 20 FLOWER closures
            t3("en_t3_fl_01", CompanionArchetype.FLOWER, "Plenty for today. Tomorrow we can check if things feel calmer.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.BREATHING),
            t3("en_t3_fl_02", CompanionArchetype.FLOWER, "Good that you paused. A few slow breaths help loosen things up.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.BREATHING),
            t3("en_t3_fl_03", CompanionArchetype.FLOWER, "Note saved. We can pick it back up tomorrow if you want.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.SILENCE),
            t3("en_t3_fl_04", CompanionArchetype.FLOWER, "Nice to check in during a calm hour. Your rhythms show the evening tone.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_fl_05", CompanionArchetype.FLOWER, "Good tone for the rest of today. Hope it stays easy.", CompanionTopicKind.UNEXPECTED_LIFT, CompanionActionHint.SILENCE),
            t3("en_t3_fl_06", CompanionArchetype.FLOWER, "No need to decide tonight. Morning usually feels clearer.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("en_t3_fl_07", CompanionArchetype.FLOWER, "Let the rest of the day stay unhurried. Rest matters more than tasks.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("en_t3_fl_08", CompanionArchetype.FLOWER, "Good company lifts the whole day. Tomorrow I will ask how it carried over.", CompanionTopicKind.SOCIAL_WARMTH, CompanionActionHint.SILENCE),
            t3("en_t3_fl_09", CompanionArchetype.FLOWER, "Nothing wrong with running low. Taking it slow is plenty.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.SILENCE),
            t3("en_t3_fl_10", CompanionArchetype.FLOWER, "If the day still feels busy, short breathing helps level it out.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.BREATHING),
            t3("en_t3_fl_11", CompanionArchetype.FLOWER, "Better to leave the rest until morning. Have a calm evening.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.BREATHING),
            t3("en_t3_fl_12", CompanionArchetype.FLOWER, "A quick look at your rhythm helps avoid overdoing it.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_fl_13", CompanionArchetype.FLOWER, "One finished thing beats a long list. Tomorrow we will see how it went.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.SILENCE),
            t3("en_t3_fl_14", CompanionArchetype.FLOWER, "Enjoy the breather. This room stays open whenever you want back in.", CompanionTopicKind.NEED_SILENCE, CompanionActionHint.SILENCE),
            t3("en_t3_fl_15", CompanionArchetype.FLOWER, "If you feel like it, the daily card is there as a quiet prompt.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("en_t3_fl_16", CompanionArchetype.FLOWER, "A calm, steady moment. Wishing you an easy rest of the day.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            t3("en_t3_fl_17", CompanionArchetype.FLOWER, "A slow exhale eases tension faster than overthinking.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("en_t3_fl_18", CompanionArchetype.FLOWER, "Tomorrow we can check whether the day smoothed out. Rest for now.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.SILENCE),
            t3("en_t3_fl_19", CompanionArchetype.FLOWER, "Your rhythm curves show where to save energy today.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_fl_20", CompanionArchetype.FLOWER, "Thanks for the quick check-in. Have a calm hour.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            // 20 CRYSTAL closures
            t3("en_t3_cr_01", CompanionArchetype.CRYSTAL, "Clear enough for now. Tomorrow we will check if those tasks moved.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_cr_02", CompanionArchetype.CRYSTAL, "Plenty for this hour. A few slow breaths help cool things down.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("en_t3_cr_03", CompanionArchetype.CRYSTAL, "Note kept. Next time we can see what shifted.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.SILENCE),
            t3("en_t3_cr_04", CompanionArchetype.CRYSTAL, "If curious, glance at your rhythm curve.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_cr_05", CompanionArchetype.CRYSTAL, "Decisions sort out faster without rushing. Easier to revisit in the morning.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("en_t3_cr_06", CompanionArchetype.CRYSTAL, "A short break saves more energy than pushing another hour.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.SILENCE),
            t3("en_t3_cr_07", CompanionArchetype.CRYSTAL, "Tough talks take time to fade. Tomorrow we will see if it calmed down.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.SILENCE),
            t3("en_t3_cr_08", CompanionArchetype.CRYSTAL, "Clear and steady. Good place to wrap up.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            t3("en_t3_cr_09", CompanionArchetype.CRYSTAL, "Short breathing clears the head fast when thoughts pile up.", CompanionTopicKind.RACING_MIND, CompanionActionHint.BREATHING),
            t3("en_t3_cr_10", CompanionArchetype.CRYSTAL, "Useful to note when a day turns easier than forecast.", CompanionTopicKind.UNEXPECTED_LIFT, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_cr_11", CompanionArchetype.CRYSTAL, "No need to solve everything at once. One simple step is enough.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.SILENCE),
            t3("en_t3_cr_12", CompanionArchetype.CRYSTAL, "Good support steadies the day. Worth remembering.", CompanionTopicKind.SOCIAL_WARMTH, CompanionActionHint.SILENCE),
            t3("en_t3_cr_13", CompanionArchetype.CRYSTAL, "If you want another angle, check the daily card.", CompanionTopicKind.HARD_CHOICE, CompanionActionHint.TAROT),
            t3("en_t3_cr_14", CompanionArchetype.CRYSTAL, "Low energy asks for rest, not self-criticism. Take care.", CompanionTopicKind.LOW_ENERGY, CompanionActionHint.SILENCE),
            t3("en_t3_cr_15", CompanionArchetype.CRYSTAL, "Steady rest of the day. Your rhythms are there whenever you want.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.BIORHYTHMS),
            t3("en_t3_cr_16", CompanionArchetype.CRYSTAL, "Good spot to pause until tomorrow. Nothing gets lost here.", CompanionTopicKind.UNFINISHED_TASKS, CompanionActionHint.SILENCE),
            t3("en_t3_cr_17", CompanionArchetype.CRYSTAL, "When tired of tasks, quiet helps more than analysis.", CompanionTopicKind.NEED_SILENCE, CompanionActionHint.BREATHING),
            t3("en_t3_cr_18", CompanionArchetype.CRYSTAL, "Uneven days tend to level out by morning. Back to it if needed.", CompanionTopicKind.MIXED_WAVES, CompanionActionHint.SILENCE),
            t3("en_t3_cr_19", CompanionArchetype.CRYSTAL, "Brief and clear. Have a good rest of the day.", CompanionTopicKind.QUIET_CALM, CompanionActionHint.SILENCE),
            t3("en_t3_cr_20", CompanionArchetype.CRYSTAL, "A calm stop for today. Tomorrow starts fresh.", CompanionTopicKind.HEAVY_TALK, CompanionActionHint.SILENCE),
        ),
    )
}
