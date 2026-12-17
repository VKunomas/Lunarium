package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationGuidanceModel
import app.lunarium.domain.astronomy.CalibrationHorizon
import app.lunarium.domain.astronomy.CalibrationNeedTag
import app.lunarium.domain.astronomy.CalibrationPressureTag
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.CycleStateAlignment
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.ProfileGender

internal object MyMoonK10gCalibrationCopyEn {
    fun stateLabel(tag: CalibrationStateTag): String = when (tag) {
        CalibrationStateTag.ENERGIZED -> "Energized"
        CalibrationStateTag.STEADY -> "Steady"
        CalibrationStateTag.LOW_ENERGY -> "Low energy"
        CalibrationStateTag.STUCK -> "Stuck / Procrastinating"
        CalibrationStateTag.ANXIOUS -> "Anxious / Noisy"
        CalibrationStateTag.CONFLICT -> "Conflict / Hurt"
        CalibrationStateTag.UNCERTAIN -> "Unclear"
    }

    fun aimLabel(tag: CalibrationAimTag): String = when (tag) {
        CalibrationAimTag.MOVE_WORK -> "Move work forward"
        CalibrationAimTag.KEY_CONVERSATION -> "Key conversation"
        CalibrationAimTag.DECIDE -> "Make a decision"
        CalibrationAimTag.CONFLICT_BOUNDARIES -> "Boundaries & friction"
        CalibrationAimTag.RECOVER -> "Recover energy"
        CalibrationAimTag.GENTLE_PACE -> "Gentle pace"
    }

    fun sliderLabels(): Triple<String, String, String> =
        Triple("Body energy", "Mental clarity", "Emotional grounding")

    fun pressureLabel(tag: CalibrationPressureTag): String = when (tag) {
        CalibrationPressureTag.POOR_SLEEP -> "Poor sleep"
        CalibrationPressureTag.TASK_OVERLOAD -> "Task overload"
        CalibrationPressureTag.STAGNATION -> "Stagnation"
        CalibrationPressureTag.UNCERTAINTY -> "Uncertainty"
        CalibrationPressureTag.CONFLICT_HURT -> "Conflict ache"
        CalibrationPressureTag.INNER_CRITIC -> "Inner critic"
        CalibrationPressureTag.PLAN_DISRUPTION -> "Plan disruption"
        CalibrationPressureTag.QUIET_DEPTH -> "Quiet depth"
    }

    fun needLabel(tag: CalibrationNeedTag): String = when (tag) {
        CalibrationNeedTag.CLARITY_STRUCTURE -> "Clarity & structure"
        CalibrationNeedTag.SILENCE_BOUNDARIES -> "Silence & boundaries"
        CalibrationNeedTag.WARMTH_ANCHOR -> "Warm anchor"
        CalibrationNeedTag.DECISIVE_STEP -> "Decisive step"
        CalibrationNeedTag.REGAIN_CONTROL -> "Regain control"
        CalibrationNeedTag.RELEASE_EXCESS -> "Release excess"
    }

    fun horizonLabel(horizon: CalibrationHorizon): String = when (horizon) {
        CalibrationHorizon.NEXT_2_HOURS -> "Next 2 hours"
        CalibrationHorizon.REST_OF_DAY -> "Rest of day"
    }

    fun guidanceResonance(model: CalibrationGuidanceModel): String {
        val core = when (model.alignment) {
            CycleStateAlignment.HARMONY -> when (model.voice) {
                GuidanceVoice.PRECISE -> "Your current state aligns cleanly with today's lunar curve with minimal internal drag."
                GuidanceVoice.WARM -> "There is quiet agreement inside you today — you can lean gently on your own rhythm."
                GuidanceVoice.FOCUSED -> "Energy and cycle line up: the window is open for direct progress without overthinking."
            }
            CycleStateAlignment.PEAK_VS_FATIGUE -> when (model.voice) {
                GuidanceVoice.PRECISE -> "Today's index scores high while your body signals fatigue — external potential is not raw stamina."
                GuidanceVoice.WARM -> "The day looks bright on paper, yet caring for your real energy matters more than pushing hard."
                GuidanceVoice.FOCUSED -> "Strong lunar backdrop paired with low reserves: deploy your focus selectively, not everywhere."
            }
            CycleStateAlignment.EBB_VALIDATED -> when (model.voice) {
                GuidanceVoice.PRECISE -> "Lower energy mirrors a natural cycle trough — this is an expected ebb, not a personal failure."
                GuidanceVoice.WARM -> "Needing a slower pace today makes full sense; both the Moon and your cycles support gentleness."
                GuidanceVoice.FOCUSED -> "Conservation cycle today: trim non-essential commitments and guard your core bandwidth."
            }
            CycleStateAlignment.FRICTION_STAGNATION -> when (model.voice) {
                GuidanceVoice.PRECISE -> "Feeling stuck stems from friction between task scale and current tone, not laziness."
                GuidanceVoice.WARM -> "Procrastination often guards against perfection pressure; give yourself permission for a tiny draft."
                GuidanceVoice.FOCUSED -> "Stagnation breaks through narrowing, not force — shrink the target to one 10-minute move."
            }
            CycleStateAlignment.FRICTION_CONFLICT -> when (model.voice) {
                GuidanceVoice.PRECISE -> "Emotional charge is elevated: reactions right now carry echo from strain, not just the facts."
                GuidanceVoice.WARM -> "After friction, steadying your own ground comes first — you do not owe anyone instant composure."
                GuidanceVoice.FOCUSED -> "Interpersonal drag is high: separate verifiable facts and firm boundaries from raw emotion."
            }
            CycleStateAlignment.ANXIOUS_OVERDRIVE -> when (model.voice) {
                GuidanceVoice.PRECISE -> "Anxious static is running thoughts faster than reality, splitting attention across too many branches."
                GuidanceVoice.WARM -> "When the mind feels loud, the kindest step is slowing down and anchoring back in your breath."
                GuidanceVoice.FOCUSED -> "Cognitive overdrive: mute incoming noise and return authority to a single concrete action."
            }
        }
        val genderTail = when (model.gender) {
            ProfileGender.FEMALE -> " Trust your subtle read on emotional comfort and timing."
            ProfileGender.MALE -> " Keep your inner compass anchored in clear facts and steady pacing."
            ProfileGender.UNSPECIFIED -> ""
        }
        val pressureTail = model.snapshot.pressureTags.firstOrNull()?.let { " Active load: ${pressureLabel(it).lowercase()}." }.orEmpty()
        return "$core$genderTail$pressureTail"
    }

    fun guidanceTrap(model: CalibrationGuidanceModel): String {
        val base = when (model.alignment) {
            CycleStateAlignment.HARMONY -> "Watch out for scattering a good window across twenty small errands instead of your main thread."
            CycleStateAlignment.PEAK_VS_FATIGUE -> "Trap: overcommitting out of guilt that a high-scoring day must be maxed out."
            CycleStateAlignment.EBB_VALIDATED -> "Trap: judging yourself for a quieter rhythm and trying to force yesterday's speed."
            CycleStateAlignment.FRICTION_STAGNATION -> "Polishing the perfect starting plan instead of taking an imperfect first pass."
            CycleStateAlignment.FRICTION_CONFLICT -> "Sending a sharp reply at the peak of sting that takes twice the energy to repair later."
            CycleStateAlignment.ANXIOUS_OVERDRIVE -> "Trying to soothe restlessness by compulsively checking messages, feeds, or other people's moods."
        }
        val aimTail = when (model.snapshot.aimTag) {
            CalibrationAimTag.KEY_CONVERSATION -> " Avoid assuming unspoken criticism before hearing plain words."
            CalibrationAimTag.DECIDE -> " Defer irreversible calls if they are driven by fatigue or urgency."
            CalibrationAimTag.CONFLICT_BOUNDARIES -> " Skip over-explaining where a calm, brief boundary suffices."
            else -> ""
        }
        return "$base$aimTail"
    }

    fun guidanceIfThen(model: CalibrationGuidanceModel): String {
        val horizonText = horizonLabel(model.snapshot.horizon).lowercase()
        val action = when (model.snapshot.aimTag) {
            CalibrationAimTag.MOVE_WORK -> "open one single file or sub-step for 12 uninterrupted minutes"
            CalibrationAimTag.KEY_CONVERSATION -> "write your core point in two calm sentences before stepping into the talk"
            CalibrationAimTag.DECIDE -> "list 2 clear decision criteria on paper and drop the extra noise"
            CalibrationAimTag.CONFLICT_BOUNDARIES -> "take 3 slow exhales and state your boundary plainly without defending it"
            CalibrationAimTag.RECOVER -> "step away from screens for 20 minutes, hydrate, and let your eyes rest"
            CalibrationAimTag.GENTLE_PACE -> "keep only 2 essential items for today and defer everything else cleanly"
        }
        val trigger = when (model.alignment) {
            CycleStateAlignment.FRICTION_STAGNATION -> "If you feel the urge to stall or switch tabs again"
            CycleStateAlignment.FRICTION_CONFLICT -> "If a sting of irritation tempts you to fire back"
            CycleStateAlignment.ANXIOUS_OVERDRIVE -> "If thoughts start racing and tightening your breath"
            CycleStateAlignment.PEAK_VS_FATIGUE -> "If fatigue shows up beneath high expectations"
            CycleStateAlignment.EBB_VALIDATED -> "If guilt creeps in over taking a slower pace"
            CycleStateAlignment.HARMONY -> "If attention starts drifting across $horizonText"
        }
        val needSuffix = model.snapshot.needTag?.let { " Anchor: ${needLabel(it).lowercase()}." }.orEmpty()
        return "$trigger -> $action ($horizonText).$needSuffix"
    }

    fun tarotCalibrationContext(model: CalibrationGuidanceModel): String {
        val state = stateLabel(model.snapshot.stateTag)
        val aim = aimLabel(model.snapshot.aimTag)
        return when (model.voice) {
            GuidanceVoice.PRECISE -> "Context: \"$state\" · aim \"$aim\". Read today's symbol as a mirror of your live motive."
            GuidanceVoice.WARM -> "Holding \"$state\" alongside \"$aim\", let this card gently point toward steady ground."
            GuidanceVoice.FOCUSED -> "Calibration \"$state\" -> \"$aim\". Distill one practical cue from the card for today."
        }
    }
}
