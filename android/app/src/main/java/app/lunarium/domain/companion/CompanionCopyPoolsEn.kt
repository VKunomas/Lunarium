package app.lunarium.domain.companion

/**
 * Calm, grounded English copy pools for the adult Companion (48 full-day scenes + milestones + wake + UI).
 * Clear, natural register, zero guilt, zero baked ellipses, zero AI-therapist clichés, D-13 chip budgets <= 16 chars.
 */
object CompanionCopyPoolsEn {
    private fun sc(
        id: String,
        window: CompanionDayWindow,
        archetype: CompanionArchetype,
        text: String,
        mystic: Boolean = false,
    ) = CompanionSceneLine(id, text, window, archetype, mystic)

    val SCENES: List<CompanionSceneLine> = listOf(
        // MORNING — FLOWER (4 universal + 2 mystic)
        sc("en_m_fl_1", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Morning light is still soft. Before the day speeds up, your own rhythm is easier to hear."),
        sc("en_m_fl_2", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Dew lingers longest in quiet air. A morning without rush or news starts calmer."),
        sc("en_m_fl_3", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "A plant grows at the pace warmth allows. Pick a doable speed instead of chasing everything."),
        sc("en_m_fl_4", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Morning air feels fresh and cool. Quiet makes it easier to start the day calmly."),
        sc("en_m_fl_m1", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "Morning smells of damp earth and a new lunar turn. First impressions often beat long plans.", mystic = true),
        sc("en_m_fl_m2", CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, "The closed bud still holds night coolness. The day opens better without forcing it.", mystic = true),
        // MORNING — CRYSTAL (4 universal + 2 mystic)
        sc("en_m_cr_1", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Facets catch the first beam cleanly. Morning makes it easier to separate big from small."),
        sc("en_m_cr_2", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Cool stone keeps thought unhurried. One main task before noon is usually clearest."),
        sc("en_m_cr_3", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Morning light falls evenly. A good hour to line up the next few steps."),
        sc("en_m_cr_4", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "Morning clarity is brief. Easy right now to see where attention goes naturally."),
        sc("en_m_cr_m1", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "The morning facet keeps an echo of the night Moon. Calm thoughts ring clearer early.", mystic = true),
        sc("en_m_cr_m2", CompanionDayWindow.MORNING, CompanionArchetype.CRYSTAL, "In clean stone the day's sign shows without hurry. The picture builds when left alone.", mystic = true),
        // DAY — FLOWER (4 universal + 2 mystic)
        sc("en_d_fl_1", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Midday flowers need shade as much as sun. A short pause cuts fatigue right away."),
        sc("en_d_fl_2", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "When everything around speeds up, keeping your own pace is enough. You have done plenty."),
        sc("en_d_fl_3", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Noon is full of requests, yet energy returns in quiet. Fatigue mostly comes from rushing."),
        sc("en_d_fl_4", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Even sturdy leaves rest through midday heat. Non-essential things can wait till evening."),
        sc("en_d_fl_m1", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Daylight settles deep into the leaves. Easier in these hours to notice shifts in mood.", mystic = true),
        sc("en_d_fl_m2", CompanionDayWindow.DAY, CompanionArchetype.FLOWER, "Mood sometimes turns quietly at midday. Simple to watch it without arguing.", mystic = true),
        // DAY — CRYSTAL (4 universal + 2 mystic)
        sc("en_d_cr_1", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "High light shows weak spots in a plan quickly. Easy to adjust course without stress."),
        sc("en_d_cr_2", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Midday rewards steady measure. One finished thing beats ten half-started ones."),
        sc("en_d_cr_3", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Stone refuses to hold extra heat. An argument that changes nothing only drains clarity."),
        sc("en_d_cr_4", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "One step back restores order. Noon tells the truth about whether pace matches energy."),
        sc("en_d_cr_m1", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Daylight reveals a quieter angle of the situation. Conclusions sharpen with time.", mystic = true),
        sc("en_d_cr_m2", CompanionDayWindow.DAY, CompanionArchetype.CRYSTAL, "Clean facets need no noise. A calm look holds balance better than long debate.", mystic = true),
        // EVENING — FLOWER (4 universal + 2 mystic)
        sc("en_e_fl_1", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Petals fold naturally by evening. Daytime rush gradually loses its grip."),
        sc("en_e_fl_2", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "What stayed unfinished today is no longer urgent. Evening brings softer light and rest."),
        sc("en_e_fl_3", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "A quiet evening highlights small good moments. Even a brief pause shifts the day's end."),
        sc("en_e_fl_4", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "A garden quiets on its own. Your pace eases down the same natural way."),
        sc("en_e_fl_m1", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Evening air brings coolness and calm. Daytime concerns fade alongside the light.", mystic = true),
        sc("en_e_fl_m2", CompanionDayWindow.EVENING, CompanionArchetype.FLOWER, "Moonlight turns the leaves pale silver. Good hour to look back calmly on the day.", mystic = true),
        // EVENING — CRYSTAL (4 universal + 2 mystic)
        sc("en_e_cr_1", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "By evening the facets cool in soft lamplight. Wrap up the day without harsh grading."),
        sc("en_e_cr_2", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Fresh air and a few silent minutes clear a day faster than long analysis."),
        sc("en_e_cr_3", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Open questions look simpler in the morning. Sharp edges often fade overnight."),
        sc("en_e_cr_4", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Evening light is even and calm. After a long day fatigue often settles behind the eyes."),
        sc("en_e_cr_m1", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "At evening a soft gleam shows inside the stone. The day's tone is clearer in quiet.", mystic = true),
        sc("en_e_cr_m2", CompanionDayWindow.EVENING, CompanionArchetype.CRYSTAL, "Moonlight on a facet recalls the turning cycle. Tomorrow catches light from a new angle.", mystic = true),
        // MIDNIGHT — FLOWER (4 universal + 2 mystic)
        sc("en_n_fl_1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Midnight is quiet and asks no answers. If sleep waits, easy to just rest peacefully."),
        sc("en_n_fl_2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Everything feels bigger at night than in daylight. One calm exhale restores scale."),
        sc("en_n_fl_3", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Leaves rest in darkness. Late worries usually lose half their weight by morning."),
        sc("en_n_fl_4", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "No deadlines live at this hour. Only soft dim light and a quiet night rhythm."),
        sc("en_n_fl_m1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "Night dew holds the coolness of the sky. A quiet wish sounds clearest in stillness.", mystic = true),
        sc("en_n_fl_m2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.FLOWER, "A night bud opens only in quiet. Even thoughts benefit from resting at this hour.", mystic = true),
        // MIDNIGHT — CRYSTAL (4 universal + 2 mystic)
        sc("en_n_cr_1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "The night facet holds only pale moonlight. Late decisions are rarely the sharpest."),
        sc("en_n_cr_2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Darkness quiets extra rush. Let this brief visit be just a calm pause."),
        sc("en_n_cr_3", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Even clear stone rests without light. Thoughts cool down on their own at night."),
        sc("en_n_cr_4", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Late night suits quiet and short lines. Good night and steady rest."),
        sc("en_n_cr_m1", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "Under the night sky the facet glows silver. May sleep arrive easily and unhurried.", mystic = true),
        sc("en_n_cr_m2", CompanionDayWindow.MIDNIGHT, CompanionArchetype.CRYSTAL, "A faint night gleam shows only in full quiet. The day closes evenly and calmly.", mystic = true),
    )

    val BUNDLE = CompanionCopyBundle(
        scenes = SCENES,
        awakenFlower = "Warm and attentive. Notices fatigue, mood shifts, and moments when it is time to rest.",
        awakenCrystal = "Composed and clear. Notices dips in attention, overload, and moments worth slowing down.",
        milestonesFlower = mapOf(
            1 to "The first sprout saved the date you first met. A calm, unhurried start.",
            2 to "New leaves appeared. Paying steady attention already shows results.",
            3 to "The bud holds its own light now. Notice how your rhythm shifts across phases?",
            4 to "Petals open wide. Your notes form a clear map of your days.",
            5 to "Full bloom is reached. The flower stays in its mature cycle with all light kept.",
        ),
        milestonesCrystal = mapOf(
            1 to "Your first mineral seed is saved. One more calm anchor is in place.",
            2 to "A second facet settled in. Observations start forming a clear pattern.",
            3 to "Inner light runs steadier and deeper. Consistent pairings begin to show.",
            4 to "The crystal holds refraction cleanly. Notes help read your rhythm better.",
            5 to "Full cut is reached. The crystal stays in its mature cycle with memory intact.",
        ),
        wakeFromSleep = listOf(
            "Bright again in here. Glad you stopped by; easy to pick up right from today.",
            "Welcome back. Everything stayed right where it was, with no note lost.",
            "The pause lifted as soon as you opened the room. Let us start simply with today.",
        ),
        patternTemplates = mapOf(
            CompanionMoodChip.CLEAR_CALM to "Under a similar mix of phase and cycles, you often noted calm clarity.",
            CompanionMoodChip.LOW_ENERGY to "On days like this by phase and cycle, energy dipped more than once. Slowing down fits.",
            CompanionMoodChip.BUSY_MIND to "This combination often brought a lot of thoughts. A brief pause helps more than tasks.",
            CompanionMoodChip.NEED_QUIET to "Windows like this have asked for quiet and rest before. Worth checking today.",
        ),
        mirrorTemplate = "Recent notes mentioned {word}. Does that still echo today?",
        matchResponses = mapOf(
            MatchVerdict.HIT to "Thanks for marking that; it makes the rhythm clearer.",
            MatchVerdict.PARTIAL to "Thanks for being candid; that nuance helps.",
            MatchVerdict.MISS to "Good that you flagged it. Noted for next time.",
        ),
        moodChipLabels = mapOf(
            CompanionMoodChip.CLEAR_CALM to "Clear & calm",
            CompanionMoodChip.LOW_ENERGY to "Low energy",
            CompanionMoodChip.BUSY_MIND to "Lots on mind",
            CompanionMoodChip.NEED_QUIET to "Need quiet",
        ),
        matchVerdictLabels = mapOf(
            MatchVerdict.HIT to "Spot on",
            MatchVerdict.PARTIAL to "Partly",
            MatchVerdict.MISS to "Not really",
        ),
        matchAxisLabels = mapOf(
            MatchDetailAxis.ENERGY to "Energy level",
            MatchDetailAxis.EMOTION to "Mood",
            MatchDetailAxis.FOCUS to "Clarity",
            MatchDetailAxis.TONE to "Phrase tone",
        ),
        archetypeLabels = mapOf(
            CompanionArchetype.FLOWER to "Flower",
            CompanionArchetype.CRYSTAL to "Crystal",
        ),
    )
}
