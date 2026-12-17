package app.lunarium.domain.astronomy

/**
 * Pure-JVM 6-factor cycle-vs-state calibration synthesizer.
 *
 * Combines astronomical Moon phase/day, birth-Moon resonance, diurnal window,
 * classical biorhythms, user state/deep inputs, and guidance voice + gender.
 */
object LunarCalibrationEngine {
    fun evaluate(
        snapshot: LunarCalibrationSnapshot,
        synthesis: PersonalDailySynthesis?,
        voice: GuidanceVoice,
        gender: ProfileGender,
    ): CalibrationGuidanceModel {
        val phaseIndex = ((snapshot.phaseIndex % 8) + 8) % 8
        val bio = synthesis?.biorhythm
        val bioAvg = bio?.averagePercent
        val alignment = detectAlignment(snapshot, phaseIndex, bioAvg)
        val matchedBreathing = matchBreathing(snapshot, alignment)

        val phaseBucket = phaseBucketKey(phaseIndex)
        val bioBand = when {
            bioAvg == null -> "none"
            bioAvg >= 25 -> "peak"
            bioAvg <= -15 -> "ebb"
            else -> "neutral"
        }
        val resonanceBand = when (val res = synthesis?.resonanceScorePercent) {
            null -> "none"
            in 65..100 -> "high"
            in 40..64 -> "mid"
            else -> "low"
        }
        val primaryPressure = snapshot.pressureTags.firstOrNull()?.key ?: "none"
        val needKey = snapshot.needTag?.key ?: "none"
        val sliderProfile = sliderProfileKey(snapshot)

        return CalibrationGuidanceModel(
            snapshot = snapshot,
            alignment = alignment,
            voice = voice,
            gender = gender,
            matchedBreathing = matchedBreathing,
            resonanceKey = "${alignment.key}.$phaseBucket.$bioBand.$resonanceBand.${voice.key}.${gender.key}",
            trapKey = "${alignment.key}.${snapshot.aimTag.key}.$primaryPressure.${snapshot.window.key}.${voice.key}",
            ifThenKey = "${snapshot.aimTag.key}.$needKey.${snapshot.horizon.key}.$sliderProfile.${voice.key}.${gender.key}",
            tarotPromptKey = "${voice.key}.${gender.key}.${alignment.key}.${snapshot.stateTag.key}.${snapshot.window.key}",
        )
    }

    fun eveningEchoPrompt(
        voice: GuidanceVoice,
        gender: ProfileGender,
        window: IntradayLunarWindow,
        activeCalibration: LunarCalibrationSnapshot?,
    ): EveningEchoVoicePrompt {
        val stateKey = activeCalibration?.stateTag?.key ?: "none"
        val aimKey = activeCalibration?.aimTag?.key ?: "none"
        return EveningEchoVoicePrompt(
            voice = voice,
            gender = gender,
            window = window,
            calibrationState = activeCalibration?.stateTag,
            promptKey = "${voice.key}.${gender.key}.${window.key}.$stateKey.$aimKey",
        )
    }

    private fun detectAlignment(
        snapshot: LunarCalibrationSnapshot,
        phaseIndex: Int,
        bioAvg: Int?,
    ): CycleStateAlignment {
        when (snapshot.stateTag) {
            CalibrationStateTag.CONFLICT -> return CycleStateAlignment.FRICTION_CONFLICT
            CalibrationStateTag.ANXIOUS -> return CycleStateAlignment.ANXIOUS_OVERDRIVE
            CalibrationStateTag.STUCK -> return CycleStateAlignment.FRICTION_STAGNATION
            else -> Unit
        }
        if (
            CalibrationPressureTag.CONFLICT_HURT in snapshot.pressureTags ||
            snapshot.aimTag == CalibrationAimTag.CONFLICT_BOUNDARIES
        ) {
            return CycleStateAlignment.FRICTION_CONFLICT
        }
        if (
            CalibrationPressureTag.TASK_OVERLOAD in snapshot.pressureTags &&
            snapshot.emotionalGrounding < 45
        ) {
            return CycleStateAlignment.ANXIOUS_OVERDRIVE
        }
        if (CalibrationPressureTag.STAGNATION in snapshot.pressureTags) {
            return CycleStateAlignment.FRICTION_STAGNATION
        }

        val hasCyclePeak = (bioAvg != null && bioAvg >= 25) ||
            (phaseIndex in 2..4 && (bioAvg == null || bioAvg > -15))
        val hasFatigue = snapshot.stateTag == CalibrationStateTag.LOW_ENERGY ||
            snapshot.bodyEnergy < 35
        if (hasCyclePeak && hasFatigue) {
            return CycleStateAlignment.PEAK_VS_FATIGUE
        }

        val hasCycleEbb = phaseIndex == 0 || phaseIndex in 5..7 ||
            (bioAvg != null && bioAvg <= -15) ||
            snapshot.lunarDay <= 3 || snapshot.lunarDay >= 21
        val hasGentleIntent = snapshot.stateTag == CalibrationStateTag.LOW_ENERGY ||
            snapshot.aimTag == CalibrationAimTag.RECOVER ||
            snapshot.aimTag == CalibrationAimTag.GENTLE_PACE
        if (hasCycleEbb && hasGentleIntent) {
            return CycleStateAlignment.EBB_VALIDATED
        }

        return CycleStateAlignment.HARMONY
    }

    private fun matchBreathing(
        snapshot: LunarCalibrationSnapshot,
        alignment: CycleStateAlignment,
    ): BreathingModeId = when (alignment) {
        CycleStateAlignment.FRICTION_CONFLICT ->
            if (snapshot.window == IntradayLunarWindow.NIGHT_ECHO) {
                BreathingModeId.LUNAR_SLEEP
            } else {
                BreathingModeId.ANXIETY_RESET
            }

        CycleStateAlignment.ANXIOUS_OVERDRIVE ->
            if (
                snapshot.window == IntradayLunarWindow.NIGHT_ECHO ||
                snapshot.window == IntradayLunarWindow.EVENING_SHIFT
            ) {
                BreathingModeId.LUNAR_SLEEP
            } else {
                BreathingModeId.ANXIETY_RESET
            }

        CycleStateAlignment.FRICTION_STAGNATION -> when {
            snapshot.window == IntradayLunarWindow.NIGHT_ECHO -> BreathingModeId.LUNAR_SLEEP
            snapshot.needTag == CalibrationNeedTag.CLARITY_STRUCTURE || snapshot.mentalClarity < 40 ->
                BreathingModeId.CLEAR_FOCUS
            snapshot.window == IntradayLunarWindow.EVENING_SHIFT -> BreathingModeId.CLEAR_FOCUS
            else -> BreathingModeId.MORNING_IMPULSE
        }

        CycleStateAlignment.PEAK_VS_FATIGUE ->
            if (
                snapshot.window == IntradayLunarWindow.NIGHT_ECHO ||
                snapshot.aimTag == CalibrationAimTag.RECOVER ||
                snapshot.needTag == CalibrationNeedTag.RELEASE_EXCESS
            ) {
                BreathingModeId.LUNAR_SLEEP
            } else {
                BreathingModeId.CLEAR_FOCUS
            }

        CycleStateAlignment.EBB_VALIDATED ->
            if (
                snapshot.window == IntradayLunarWindow.MORNING_VECTOR &&
                snapshot.aimTag == CalibrationAimTag.MOVE_WORK
            ) {
                BreathingModeId.CLEAR_FOCUS
            } else {
                BreathingModeId.LUNAR_SLEEP
            }

        CycleStateAlignment.HARMONY -> when {
            snapshot.window == IntradayLunarWindow.NIGHT_ECHO -> BreathingModeId.LUNAR_SLEEP
            snapshot.emotionalGrounding < 35 -> BreathingModeId.ANXIETY_RESET
            snapshot.window == IntradayLunarWindow.MORNING_VECTOR && (
                snapshot.stateTag == CalibrationStateTag.ENERGIZED ||
                    snapshot.aimTag == CalibrationAimTag.MOVE_WORK ||
                    snapshot.needTag == CalibrationNeedTag.DECISIVE_STEP
                ) -> BreathingModeId.MORNING_IMPULSE
            snapshot.window == IntradayLunarWindow.EVENING_SHIFT && (
                snapshot.aimTag == CalibrationAimTag.RECOVER ||
                    snapshot.needTag == CalibrationNeedTag.RELEASE_EXCESS
                ) -> BreathingModeId.LUNAR_SLEEP
            else -> BreathingModeId.CLEAR_FOCUS
        }
    }

    private fun phaseBucketKey(phaseIndex: Int): String = when (phaseIndex) {
        0 -> "new"
        in 1..3 -> "waxing"
        4 -> "full"
        else -> "waning"
    }

    private fun sliderProfileKey(snapshot: LunarCalibrationSnapshot): String {
        if (!snapshot.isDeep &&
            snapshot.bodyEnergy == 50 &&
            snapshot.mentalClarity == 50 &&
            snapshot.emotionalGrounding == 50
        ) {
            return "balanced"
        }
        return "b${band(snapshot.bodyEnergy)}_m${band(snapshot.mentalClarity)}_e${band(snapshot.emotionalGrounding)}"
    }

    private fun band(value: Int): String = when {
        value < 35 -> "low"
        value >= 70 -> "high"
        else -> "mid"
    }
}
