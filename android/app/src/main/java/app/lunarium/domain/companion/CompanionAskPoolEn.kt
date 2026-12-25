package app.lunarium.domain.companion

import app.lunarium.domain.companion.memory.ClosenessTier
import app.lunarium.domain.companion.memory.LearnedTraitKey

/**
 * Calm, grounded English Ask pool (21 distinct questions + FLOWER/CRYSTAL answers).
 * Clear and adult, zero ellipses/digits/%, zero AI-therapist clichés.
 */
object CompanionAskPoolEn {
    fun label(q: CompanionAskQuestion): String = when (q) {
        CompanionAskQuestion.HOW_ARE_YOU -> "How are things right now?"
        CompanionAskQuestion.WHAT_TO_LEAN_ON -> "What to lean on today?"
        CompanionAskQuestion.WHAT_YOU_NOTICED -> "What have you noticed about me?"
        CompanionAskQuestion.HOW_IS_TONIGHT -> "How does this hour feel?"
        CompanionAskQuestion.BEST_FIRST_STEP -> "What is the easiest first step?"
        CompanionAskQuestion.WHAT_TO_SKIP -> "What can wait until tomorrow?"
        CompanionAskQuestion.HOW_TO_REST -> "What is a good way to rest?"
        CompanionAskQuestion.IS_IT_A_FAST_DAY -> "Should I rush today?"
        CompanionAskQuestion.WHY_SO_TIRED -> "Why is energy lower today?"
        CompanionAskQuestion.WHAT_HELPS_CLEAR_HEAD -> "How can I clear my head?"
        CompanionAskQuestion.WHAT_ABOUT_MOON -> "What is the Moon doing now?"
        CompanionAskQuestion.WHAT_DO_RHYTHMS_SAY -> "What do today's rhythms say?"
        CompanionAskQuestion.WHEN_TO_PAUSE -> "When is a good time to pause?"
        CompanionAskQuestion.HOW_TO_CLOSE_DAY -> "How to wrap up the day calmly?"
        CompanionAskQuestion.WHAT_WENT_WELL -> "What is worth noting as good?"
        CompanionAskQuestion.NEED_QUIET_OR_ACTION -> "Act now or rest first?"
        CompanionAskQuestion.HOW_TO_HANDLE_NOISE -> "How to avoid getting drained?"
        CompanionAskQuestion.MORNING_OR_EVENING -> "When do I think most clearly?"
        CompanionAskQuestion.ANY_SIGN_TODAY -> "Any quiet sign for today?"
        CompanionAskQuestion.MOON_MOOD_NOTE -> "What tone does this phase bring?"
        CompanionAskQuestion.ONE_SIMPLE_REMINDER -> "One simple reminder for today?"
    }

    fun bridgeLabel(t: CompanionBridgeTarget): String = when (t) {
        CompanionBridgeTarget.MY_MOON -> "My Moon"
        CompanionBridgeTarget.SKY -> "Moon in the sky"
        CompanionBridgeTarget.BIORHYTHMS -> "Today's rhythms"
        CompanionBridgeTarget.TAROT -> "Daily card"
    }

    fun bridgePrompt(t: CompanionBridgeTarget): String = when (t) {
        CompanionBridgeTarget.MY_MOON -> "Would you like to check what My Moon shows today?"
        CompanionBridgeTarget.SKY -> "Would you like to see how the Moon looks in the sky?"
        CompanionBridgeTarget.BIORHYTHMS -> "Would you like to look at your rhythms for today?"
        CompanionBridgeTarget.TAROT -> "Would you like to open the daily card as a quiet hint?"
    }

    fun answer(
        q: CompanionAskQuestion,
        snapshot: Wave8RoomSnapshot,
        forecastTense: Boolean,
        isFullMoon: Boolean,
        allowMystic: Boolean,
    ): String {
        val fl = snapshot.coreState.archetype == CompanionArchetype.FLOWER
        val warm = snapshot.microState.warmthAfterglowActive
        val close = snapshot.closenessTier == ClosenessTier.CLOSE_PRESENCE
        val support = snapshot.activeTraits.firstOrNull { it.traitKey == LearnedTraitKey.HARD_DAY_SUPPORT }?.traitValue
        val peak = snapshot.activeTraits.firstOrNull { it.traitKey == LearnedTraitKey.PEAK_CLARITY_WINDOW }?.traitValue
        return when (q) {
            CompanionAskQuestion.HOW_ARE_YOU -> howAreYou(fl, warm, isFullMoon, forecastTense, close)
            CompanionAskQuestion.WHAT_TO_LEAN_ON -> whatToLeanOn(fl, support, forecastTense, isFullMoon, allowMystic)
            CompanionAskQuestion.WHAT_YOU_NOTICED -> whatNoticed(fl, snapshot)
            CompanionAskQuestion.HOW_IS_TONIGHT -> when {
                isFullMoon -> if (fl) "Bright and calm. Full moon evenings often feel a little wider." else "Clear and even hour. Easy to see how today went."
                forecastTense -> if (fl) "This hour calls for a softer pace and a few quiet minutes." else "Load looks heavier than usual. Skip taking on extra."
                else -> if (fl) "A gentle, plain hour with no rush or extra demands." else "Even hour. Handy for a brief, simple wrap-up."
            }
            CompanionAskQuestion.BEST_FIRST_STEP -> if (fl) {
                if (forecastTense) "Start with one easy task for a couple minutes, then see how you feel." else "Begin with whatever feels easiest to pick up."
            } else {
                if (forecastTense) "Pick one short step and set the rest out of view." else "Choose one clear task and finish it cleanly."
            }
            CompanionAskQuestion.WHAT_TO_SKIP -> if (fl) {
                "Anything that does not need doing before tomorrow. Good rest beats a long list."
            } else {
                "Minor errands and debates that do not change the outcome."
            }
            CompanionAskQuestion.HOW_TO_REST -> when (support) {
                "silence_first" -> "Quiet time without screens and a few minutes alone help best."
                "grounding_steps" -> "A short walk or one simple home chore resets pace nicely."
                else -> if (fl) "Change rooms for a minute, drink some water, and exhale." else "Step away from screens briefly and give your eyes a break."
            }
            CompanionAskQuestion.IS_IT_A_FAST_DAY -> if (forecastTense) {
                "No, slower than usual with more short breaks fits today better."
            } else if (fl) {
                "An even pace works fine as long as you keep room for pauses."
            } else {
                "A steady pace beats sprints. Simple measure gets more done."
            }
            CompanionAskQuestion.WHY_SO_TIRED -> if (fl) {
                "Fatigue rarely has one single cause. It usually adds up from hurry and skipped breaks."
            } else {
                "Energy mostly drains from constant switching and tension, not from the tasks alone."
            }
            CompanionAskQuestion.WHAT_HELPS_CLEAR_HEAD -> if (fl) {
                "Fresh air, a glass of water, and a few slow breaths clear things quickly."
            } else {
                "A short list of two items and five quiet minutes restore order fast."
            }
            CompanionAskQuestion.WHAT_ABOUT_MOON -> if (isFullMoon) {
                if (fl) "Full moon today: the whole disk is lit and easy to spot on a clear sky." else "Full moon: peak illumination, useful for comparing days later."
            } else {
                if (fl) "The Moon shifts phase slowly. Check Moon in the sky for the exact view." else "The phase turns steadily. The live disk view is in the sky section."
            }
            CompanionAskQuestion.WHAT_DO_RHYTHMS_SAY -> if (forecastTense) {
                "Today's cycles point to saving energy and keeping the evening light."
            } else {
                "Rhythms look fairly steady. Comfortable day for your usual pace."
            }
            CompanionAskQuestion.WHEN_TO_PAUSE -> if (fl) {
                "Right when you notice shallow breathing or small things starting to irritate you."
            } else {
                "Before fatigue gets loud. A short midday break saves more energy."
            }
            CompanionAskQuestion.HOW_TO_CLOSE_DAY -> if (fl) {
                "Set work aside, air out the room, and note one small good thing from today."
            } else {
                "Jot down what waits for tomorrow and skip revisiting it tonight."
            }
            CompanionAskQuestion.WHAT_WENT_WELL -> if (fl) {
                "Even one calm minute or a timely break already counts as a good result."
            } else {
                "Any finished task or steady pace kept is worth a brief nod."
            }
            CompanionAskQuestion.NEED_QUIET_OR_ACTION -> if (forecastTense) {
                "Better to rest first today, then decide if anything really needs action."
            } else if (fl) {
                "If energy feels fine, take one step; otherwise resting is the smarter move."
            } else {
                "Check energy honestly: act on a steady day, save force on a dip."
            }
            CompanionAskQuestion.HOW_TO_HANDLE_NOISE -> if (fl) {
                "Split the day into short stretches and set aside what does not need an immediate reply."
            } else {
                "Mute extra alerts for an hour and take one thing at a time."
            }
            CompanionAskQuestion.MORNING_OR_EVENING -> when (peak) {
                CompanionDayWindow.MORNING.key -> "From your notes, mornings usually feel clearest for you."
                CompanionDayWindow.DAY.key -> "From past notes, your clearest stretch tends to be daytime."
                CompanionDayWindow.EVENING.key -> "From what I see, evenings usually feel clearest for you."
                CompanionDayWindow.MIDNIGHT.key -> "From earlier notes, late night tends to feel quietest and clearest."
                else -> "Few notes so far. Over time your clearest stretch will stand out."
            }
            CompanionAskQuestion.ANY_SIGN_TODAY -> if (fl) {
                "A good sign today is the simple feeling that you do not need to hurry."
            } else {
                "Small coincidences often point out where slowing down helps."
            }
            CompanionAskQuestion.MOON_MOOD_NOTE -> if (isFullMoon) {
                "Full moons make it easier to notice what is ready to wrap up or rest."
            } else {
                "Each phase highlights slightly different habits. Easy to watch with no pressure."
            }
            CompanionAskQuestion.ONE_SIMPLE_REMINDER -> if (fl) {
                "Not everything has to be perfect. A calm, doable step is plenty."
            } else {
                "Steady consistency works better than pushing hard."
            }
        }
    }

    private fun howAreYou(fl: Boolean, warm: Boolean, full: Boolean, tense: Boolean, close: Boolean): String =
        if (fl) {
            when {
                warm -> "Warm and steady. Your recent kindness still lingers gently."
                full -> "Bright and quiet. Full moon evenings feel softer."
                tense -> "Even and unhurried. Tough days call for a calmer pace."
                close -> "Comfortable and calm. Nice knowing your rhythm better."
                else -> "Steady. Quietly taking in the shape of today."
            }
        } else {
            when {
                warm -> "Clear and soft. Your recent warmth smoothed out the day."
                full -> "Calm and clean. Light sits evenly under the full moon."
                tense -> "Steady and composed. Simple quiet helps on busy days."
                close -> "Clear and even. Nice to recognize familiar ground."
                else -> "Quiet and plain. Good pause with no need to hurry."
            }
        }

    private fun whatToLeanOn(fl: Boolean, support: String?, tense: Boolean, full: Boolean, allowMystic: Boolean): String {
        if (tense) {
            return when (support) {
                "silence_first" -> "Lean on quiet first. Short pause now, everything else after."
                "grounding_steps" -> "Lean on one doable step. The rest can wait till morning."
                else -> if (fl) "Protect your energy and keep a gentle pace. Rest matters more today." else "Lean on simple order and short breaks. Extra tasks can wait."
            }
        }
        if (full && allowMystic) {
            return if (fl) "Lean on calm clarity. Full moons highlight what matters most." else "Lean on a clear view. Easier right now to spot what wants rest."
        }
        return if (fl) "Lean on simple good moments of the day and your own pace." else "Lean on a steady rhythm and one clear step."
    }

    private fun whatNoticed(fl: Boolean, snapshot: Wave8RoomSnapshot): String {
        val topTrait = snapshot.activeTraits.firstOrNull()
        if (topTrait != null) {
            val valLbl = CompanionTraitsCopy.traitValueLabel(topTrait.traitKey, topTrait.traitValue, false)
            val core = "What I notice most is this: $valLbl."
            return if (core.length <= CompanionAskEngine.MAX_ANSWER_CHARS) core else valLbl
        }
        return if (snapshot.recentEpisodes.isNotEmpty()) {
            if (fl) "I notice how you pause and check in with yourself. Clearer notes will form soon."
            else "Your recent days are saved. With a few more, patterns will stand out clearer."
        } else {
            if (fl) "We are just getting started. Accurate observations will gather over time."
            else "Only a few notes so far. Over time repeating patterns will show up."
        }
    }
}
