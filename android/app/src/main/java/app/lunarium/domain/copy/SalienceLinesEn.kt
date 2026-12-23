package app.lunarium.domain.copy

/** English counterpart lines for [SalienceRuleEngine] (36 rules matching [SalienceLinesRu]). */
internal object SalienceLinesEn {
    val lines: Map<String, String> = mapOf(
        // 1. Fatigue + low physical + waning Moon (softened)
        "fat_phys_wane_1" to "Both your body and the Moon are waning today: drop the usual pace and keep only what feels gentle.",
        "fat_phys_wane_2" to "Your physical rhythm is low while the light fades. One simple task and an early night are plenty.",
        "fat_phys_wane_3" to "Tiredness meeting a waning phase is not laziness — it is a clear cue to ease off the throttle.",
        "fat_phys_wane_4" to "Today is not built for records. Low charge and dimmer light ask for a quiet evening and warm water.",

        // 2. Anxiety + low emotional / crisis Arcana (softened)
        "anx_emo_crisis_1" to "The air feels edgy today: skip the big verdicts while tense, and steady your breathing first.",
        "anx_emo_crisis_2" to "When feelings run sharp, shrink the frame to the next hour. Everything extra can wait until morning.",
        "anx_emo_crisis_3" to "A hard day does not owe you bold decisions. Let yourself move through this wave softly.",
        "anx_emo_crisis_4" to "Anxiety feeds on noise and hurry. Cut both in half and feel the ground come back under you.",

        // 3. Soften-voice grounding
        "soft_ground_1" to "Gentle mode today: fewer demands on yourself, more breathing room between tasks.",
        "soft_ground_2" to "You do not have to handle everything neatly. A couple of calm steps and real rest are enough.",
        "soft_ground_3" to "Keep today small in expectations. What matters right now is not pushing past your reserve.",
        "soft_ground_4" to "It sounds heavy right now. Slow down where you can and leave yourself a pocket of quiet.",

        // 4. Three or more consecutive misses (softened)
        "misses_3_1" to "Recent notes missed your rhythm. That means shifting the tone here, not squeezing you into a template.",
        "misses_3_2" to "A few misses in a row is fine. We can look from a fresher angle instead of repeating old lines.",
        "misses_3_3" to "When words stop landing, they step back. Shorter and simpler today, with no extra framing.",
        "misses_3_4" to "Your rhythm has shifted and older weights no longer fit. Listening fresh without stale assumptions.",

        // 5. Return after >= 7 days pause
        "return_7d_1" to "Welcome back. There is no debt for the pause — just look at where the Moon sits tonight.",
        "return_7d_2" to "It has been a while, and that is fine. Your history stayed right where you left it.",
        "return_7d_3" to "Good to have you back at your own pace. Nothing to catch up on — start straight from today.",
        "return_7d_4" to "Breaks make noticing more honest. Here is a fresh snapshot: what feels different now?",

        // 6. Sunday evening
        "sun_eve_1" to "Sunday evening is not for heavy planning. Let the week close quietly without a backlog.",
        "sun_eve_2" to "You do not have to assemble Monday tonight. Notice what actually gave you warmth this week.",
        "sun_eve_3" to "As the week winds down, leave the rush outside. Tea, soft light, and quiet beat another checklist.",
        "sun_eve_4" to "Late Sunday asks for an exhale more than a schedule. Tomorrow will show you the first step.",

        // 7. Arcana + dominant axis/channel peak (non-Science only)
        "arc_peak_1" to "A strong inner cycle meets today's card image: pour that focus into one thing, not ten.",
        "arc_peak_2" to "A crisp pairing — a peak channel alongside an expressive daily symbol. Jot down the thought worth keeping.",
        "arc_peak_3" to "You carry clear momentum today, and the card only sharpens it. Pick what has waited longest.",
        "arc_peak_4" to "Today's energy lines up cleanly. A good moment to name plainly what you actually want next.",

        // 8. Tension + high mind / low body (softened)
        "tens_mind_body_1" to "Your head is running ahead of your body. Drop your shoulders and get fresh air before the next problem.",
        "tens_mind_body_2" to "High mental speed on a low physical tank breeds friction. Take a short break away from screens.",
        "tens_mind_body_3" to "Thoughts are moving faster than your body can hold. Turn down arguments and claim ten quiet minutes.",
        "tens_mind_body_4" to "Tension builds when you overthink while tired. Bring attention back to your step and breath.",

        // 9. Clarity + waxing Moon + uplift
        "clar_wax_up_1" to "Clear mind and waxing light make a rare window. Take one clean step toward what pulls you.",
        "clar_wax_up_2" to "The Moon is growing and the air feels clearer. Pick what matters most and set it in motion.",
        "clar_wax_up_3" to "When thoughts stay steady and energy rises, skip the extra layers. Start with what clicks right now.",
        "clar_wax_up_4" to "Focused mind and warm lift work well together. Anchor the feeling with one concrete move.",
    )
}
