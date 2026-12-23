package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationGuidanceModel
import app.lunarium.domain.astronomy.CalibrationHorizon
import app.lunarium.domain.astronomy.CalibrationNeedTag
import app.lunarium.domain.astronomy.CalibrationPressureTag
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.CycleStateAlignment
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopyHash
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySelector
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.domain.copy.ToneRegister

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

    private fun buildPool(prefix: String, items: List<String>, axis: LifeAxis): List<TaggedCopyLine> =
        items.mapIndexed { i, text ->
            TaggedCopyLine(
                id = "${prefix}_${i.toString().padStart(2, '0')}",
                text = text,
                form = CopySpeechForm.entries[i % CopySpeechForm.entries.size],
                axis = axis,
                tone = ToneRegister.entries[i % ToneRegister.entries.size],
            )
        }

    // 6 alignments × 4 tagged resonance cues = 24 US-EN entries routed through CopySelector on CopySurface.CALIBRATION
    internal val resonancePools: Map<CycleStateAlignment, List<TaggedCopyLine>> = mapOf(
        CycleStateAlignment.HARMONY to buildPool("cal_hr", listOf(
            "Your current state aligns cleanly with today's lunar curve with minimal internal drag.",
            "There is quiet agreement inside you today — you can lean gently on your own rhythm.",
            "Energy and cycle line up: the window is open for direct progress without overthinking.",
            "An even stride today delivers strong output without forcing unnecessary strain.",
        ), LifeAxis.WORK_FOCUS),
        CycleStateAlignment.PEAK_VS_FATIGUE to buildPool("cal_pf", listOf(
            "Today's index scores high while your body signals fatigue — external potential is not raw stamina.",
            "The day looks bright on paper, yet caring for your real energy matters more than pushing hard.",
            "Strong lunar backdrop paired with low reserves: deploy your focus selectively, not everywhere.",
            "A favorable window still leaves room for rest — aim today's energy at one clear move.",
        ), LifeAxis.BODY_RHYTHM),
        CycleStateAlignment.EBB_VALIDATED to buildPool("cal_eb", listOf(
            "Lower energy mirrors a natural cycle trough — this is an expected ebb, not a personal failure.",
            "Needing a slower pace today makes full sense; both the Moon and your cycles support gentleness.",
            "Conservation cycle today: trim non-essential commitments and guard your core bandwidth.",
            "Moving slower right now matches your real state accurately rather than losing ground.",
        ), LifeAxis.BODY_RHYTHM),
        CycleStateAlignment.FRICTION_STAGNATION to buildPool("cal_fs", listOf(
            "Feeling stuck stems from friction between task scale and current tone, not laziness.",
            "Procrastination often guards against perfection pressure; give yourself permission for a tiny draft.",
            "Stagnation breaks through narrowing, not force — shrink the target to one 10-minute move.",
            "Lower the entry bar to one rough step — momentum usually catches up once you start.",
        ), LifeAxis.ORDER_CLOSURE),
        CycleStateAlignment.FRICTION_CONFLICT to buildPool("cal_fc", listOf(
            "Emotional charge is elevated: reactions right now carry echo from strain, not just the facts.",
            "After friction, steadying your own ground comes first — you do not owe anyone instant composure.",
            "Interpersonal drag is high: separate verifiable facts and firm boundaries from raw emotion.",
            "Steady your breath and take a brief pause before unpacking the core of the conversation.",
        ), LifeAxis.BOUNDARIES_SILENCE),
        CycleStateAlignment.ANXIOUS_OVERDRIVE to buildPool("cal_ao", listOf(
            "Anxious static is running thoughts faster than reality, splitting attention across too many branches.",
            "When the mind feels loud, the kindest step is slowing down and anchoring back in your breath.",
            "Cognitive overdrive: mute incoming noise and return authority to a single concrete action.",
            "One clear anchor for the next hour quiets restlessness faster than ten backup plans.",
        ), LifeAxis.PERSPECTIVE_TIME),
    )

    internal val trapPools: Map<CycleStateAlignment, List<TaggedCopyLine>> = mapOf(
        CycleStateAlignment.HARMONY to buildPool("cal_tr_hr", listOf(
            "Watch out for scattering a good window across twenty small errands instead of your main thread.",
            "Do not spend a sharp window on urgent favors that belong on someone else's list.",
        ), LifeAxis.WORK_FOCUS),
        CycleStateAlignment.PEAK_VS_FATIGUE to buildPool("cal_tr_pf", listOf(
            "Trap: overcommitting out of guilt that a high-scoring day must be maxed out.",
            "Do not confuse a strong forecast with an endless tank of stamina.",
        ), LifeAxis.BODY_RHYTHM),
        CycleStateAlignment.EBB_VALIDATED to buildPool("cal_tr_eb", listOf(
            "Trap: judging yourself for a quieter rhythm and trying to force yesterday's speed.",
            "Do not grade a low-energy day by the standard of a peak sprint.",
        ), LifeAxis.BODY_RHYTHM),
        CycleStateAlignment.FRICTION_STAGNATION to buildPool("cal_tr_fs", listOf(
            "Polishing the perfect starting plan instead of taking an imperfect first pass.",
            "Do not rewrite your plan a third time before finishing line one.",
        ), LifeAxis.ORDER_CLOSURE),
        CycleStateAlignment.FRICTION_CONFLICT to buildPool("cal_tr_fc", listOf(
            "Sending a sharp reply at the peak of sting that takes twice the energy to repair later.",
            "Do not reply inside the hottest minute when a calm pause solves half the friction.",
        ), LifeAxis.BOUNDARIES_SILENCE),
        CycleStateAlignment.ANXIOUS_OVERDRIVE to buildPool("cal_tr_ao", listOf(
            "Trying to soothe restlessness by compulsively checking messages, feeds, or other people's moods.",
            "Do not feed noise with another lap through incoming threads.",
        ), LifeAxis.PERSPECTIVE_TIME),
    )

    private fun seedFor(model: CalibrationGuidanceModel, salt: Long): Long {
        val day = CopyDay.civilEpochDay(model.snapshot.dayYmd) ?: 0
        val idHash = CopyHash.fnv1a64(model.snapshot.id)
        return CopySeed.surfaceSeed(idHash, CopySurface.CALIBRATION, day, salt + model.alignment.ordinal.toLong() * 8L + model.voice.ordinal.toLong())
    }

    fun guidanceResonance(model: CalibrationGuidanceModel): String {
        val pool = resonancePools[model.alignment] ?: return ""
        val day = CopyDay.civilEpochDay(model.snapshot.dayYmd) ?: 0
        val idx = CopySelector.select(
            candidates = pool,
            idOf = { it.id },
            formOf = { it.form },
            allowed = { true },
            seed = seedFor(model, 1L),
            position = day.toLong().coerceAtLeast(0L) + model.voice.ordinal.toLong(),
            recentIds = emptySet(),
            avoidForms = emptySet(),
        )
        val core = pool[idx].text
        val pressureTail = model.snapshot.pressureTags.firstOrNull()?.let { " Active load: ${pressureLabel(it).lowercase()}." }.orEmpty()
        return "$core$pressureTail"
    }

    fun guidanceTrap(model: CalibrationGuidanceModel): String {
        val pool = trapPools[model.alignment] ?: return ""
        val day = CopyDay.civilEpochDay(model.snapshot.dayYmd) ?: 0
        val idx = CopySelector.select(
            candidates = pool,
            idOf = { it.id },
            formOf = { it.form },
            allowed = { true },
            seed = seedFor(model, 2L),
            position = day.toLong().coerceAtLeast(0L),
            recentIds = emptySet(),
            avoidForms = emptySet(),
        )
        val aimTail = when (model.snapshot.aimTag) {
            CalibrationAimTag.KEY_CONVERSATION -> " Avoid assuming unspoken criticism before hearing plain words."
            CalibrationAimTag.DECIDE -> " Defer irreversible calls if they are driven by fatigue or urgency."
            CalibrationAimTag.CONFLICT_BOUNDARIES -> " Skip over-explaining where a calm, brief boundary suffices."
            else -> ""
        }
        return "${pool[idx].text}$aimTail"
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
