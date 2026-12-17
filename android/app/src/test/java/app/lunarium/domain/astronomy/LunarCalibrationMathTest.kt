package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarCalibrationMathTest {
    @Test
    fun detectsAllSixCycleStateAlignmentsAcrossStateAndDeepPressures() {
        val peakSyn = synthesisWith(avgBio = 40, phaseIndex = 4, resonance = 80)
        val ebbSyn = synthesisWith(avgBio = -35, phaseIndex = 6, resonance = 45)

        val stagnationByState = LunarCalibrationMath.evaluate(
            snapshot(state = CalibrationStateTag.STUCK, aim = CalibrationAimTag.MOVE_WORK, window = IntradayLunarWindow.MORNING_VECTOR),
            peakSyn,
            GuidanceVoice.FOCUSED,
            ProfileGender.MALE,
        )
        assertEquals(CycleStateAlignment.FRICTION_STAGNATION, stagnationByState.alignment)
        assertEquals(BreathingModeId.MORNING_IMPULSE, stagnationByState.matchedBreathing)

        val stagnationByPressure = LunarCalibrationMath.evaluate(
            snapshot(
                state = CalibrationStateTag.UNCERTAIN,
                aim = CalibrationAimTag.DECIDE,
                pressure = listOf(CalibrationPressureTag.STAGNATION),
                need = CalibrationNeedTag.CLARITY_STRUCTURE,
            ),
            peakSyn,
            GuidanceVoice.PRECISE,
            ProfileGender.FEMALE,
        )
        assertEquals(CycleStateAlignment.FRICTION_STAGNATION, stagnationByPressure.alignment)
        assertEquals(BreathingModeId.CLEAR_FOCUS, stagnationByPressure.matchedBreathing)

        val conflictByState = LunarCalibrationMath.evaluate(
            snapshot(state = CalibrationStateTag.CONFLICT, aim = CalibrationAimTag.KEY_CONVERSATION),
            peakSyn,
            GuidanceVoice.WARM,
            ProfileGender.FEMALE,
        )
        assertEquals(CycleStateAlignment.FRICTION_CONFLICT, conflictByState.alignment)
        assertEquals(BreathingModeId.ANXIETY_RESET, conflictByState.matchedBreathing)

        val conflictByBoundaryAim = LunarCalibrationMath.evaluate(
            snapshot(state = CalibrationStateTag.STEADY, aim = CalibrationAimTag.CONFLICT_BOUNDARIES),
            ebbSyn,
            GuidanceVoice.PRECISE,
            ProfileGender.UNSPECIFIED,
        )
        assertEquals(CycleStateAlignment.FRICTION_CONFLICT, conflictByBoundaryAim.alignment)

        val anxiousDay = LunarCalibrationMath.evaluate(
            snapshot(state = CalibrationStateTag.ANXIOUS, window = IntradayLunarWindow.MIDDAY_CHECKIN),
            peakSyn,
            GuidanceVoice.WARM,
            ProfileGender.UNSPECIFIED,
        )
        assertEquals(CycleStateAlignment.ANXIOUS_OVERDRIVE, anxiousDay.alignment)
        assertEquals(BreathingModeId.ANXIETY_RESET, anxiousDay.matchedBreathing)

        val anxiousOverloadEvening = LunarCalibrationMath.evaluate(
            snapshot(
                state = CalibrationStateTag.STEADY,
                window = IntradayLunarWindow.EVENING_SHIFT,
                isDeep = true,
                emotionalGrounding = 28,
                pressure = listOf(CalibrationPressureTag.TASK_OVERLOAD),
            ),
            peakSyn,
            GuidanceVoice.WARM,
            ProfileGender.FEMALE,
        )
        assertEquals(CycleStateAlignment.ANXIOUS_OVERDRIVE, anxiousOverloadEvening.alignment)
        assertEquals(BreathingModeId.LUNAR_SLEEP, anxiousOverloadEvening.matchedBreathing)

        val peakVsFatigue = LunarCalibrationMath.evaluate(
            snapshot(state = CalibrationStateTag.LOW_ENERGY, phaseIndex = 4, lunarDay = 15, aim = CalibrationAimTag.MOVE_WORK),
            peakSyn,
            GuidanceVoice.FOCUSED,
            ProfileGender.MALE,
        )
        assertEquals(CycleStateAlignment.PEAK_VS_FATIGUE, peakVsFatigue.alignment)
        assertEquals(BreathingModeId.CLEAR_FOCUS, peakVsFatigue.matchedBreathing)

        val peakVsLowBodySlider = LunarCalibrationMath.evaluate(
            snapshot(state = CalibrationStateTag.STEADY, phaseIndex = 3, isDeep = true, bodyEnergy = 25),
            peakSyn,
            GuidanceVoice.WARM,
            ProfileGender.UNSPECIFIED,
        )
        assertEquals(CycleStateAlignment.PEAK_VS_FATIGUE, peakVsLowBodySlider.alignment)

        val ebbValidated = LunarCalibrationMath.evaluate(
            snapshot(state = CalibrationStateTag.LOW_ENERGY, phaseIndex = 6, lunarDay = 23, aim = CalibrationAimTag.GENTLE_PACE),
            ebbSyn,
            GuidanceVoice.WARM,
            ProfileGender.FEMALE,
        )
        assertEquals(CycleStateAlignment.EBB_VALIDATED, ebbValidated.alignment)
        assertEquals(BreathingModeId.LUNAR_SLEEP, ebbValidated.matchedBreathing)

        val harmony = LunarCalibrationMath.evaluate(
            snapshot(state = CalibrationStateTag.ENERGIZED, phaseIndex = 2, aim = CalibrationAimTag.MOVE_WORK),
            peakSyn,
            GuidanceVoice.FOCUSED,
            ProfileGender.MALE,
        )
        assertEquals(CycleStateAlignment.HARMONY, harmony.alignment)
        assertEquals(BreathingModeId.MORNING_IMPULSE, harmony.matchedBreathing)
    }

    @Test
    fun keysRespondToVoiceGenderWindowsAndDeepInputsDeterministically() {
        val syn = synthesisWith(avgBio = 10, phaseIndex = 2, resonance = 68)
        val snap = snapshot(
            state = CalibrationStateTag.STEADY,
            aim = CalibrationAimTag.DECIDE,
            window = IntradayLunarWindow.MIDDAY_CHECKIN,
            isDeep = true,
            bodyEnergy = 75,
            mentalClarity = 30,
            emotionalGrounding = 60,
            pressure = listOf(CalibrationPressureTag.UNCERTAINTY),
            need = CalibrationNeedTag.DECISIVE_STEP,
            horizon = CalibrationHorizon.NEXT_2_HOURS,
        )

        val voices = GuidanceVoice.entries.map { voice ->
            LunarCalibrationMath.evaluate(snap, syn, voice, ProfileGender.UNSPECIFIED)
        }
        assertEquals(3, voices.map { it.resonanceKey }.toSet().size)
        assertEquals(3, voices.map { it.trapKey }.toSet().size)
        assertEquals(3, voices.map { it.ifThenKey }.toSet().size)
        assertEquals(3, voices.map { it.tarotPromptKey }.toSet().size)

        val genders = ProfileGender.entries.map { gender ->
            LunarCalibrationMath.evaluate(snap, syn, GuidanceVoice.WARM, gender)
        }
        assertEquals(3, genders.map { it.resonanceKey }.toSet().size)
        assertEquals(3, genders.map { it.tarotPromptKey }.toSet().size)

        val windows = IntradayLunarWindow.entries.map { win ->
            LunarCalibrationMath.evaluate(snap.copy(window = win), syn, GuidanceVoice.PRECISE, ProfileGender.MALE)
        }
        assertEquals(4, windows.map { it.trapKey }.toSet().size)
        assertEquals(4, windows.map { it.tarotPromptKey }.toSet().size)
        assertTrue(windows.all { it.resonanceKey.isNotBlank() && it.ifThenKey.isNotBlank() })
    }

    @Test
    fun eveningEchoPromptReflectsVoiceGenderWindowAndCalibration() {
        val active = snapshot(state = CalibrationStateTag.ANXIOUS, aim = CalibrationAimTag.RECOVER)
        val baseline = LunarCalibrationMath.eveningEchoPrompt(
            GuidanceVoice.WARM,
            ProfileGender.FEMALE,
            IntradayLunarWindow.EVENING_SHIFT,
            null,
        )
        val withCal = LunarCalibrationMath.eveningEchoPrompt(
            GuidanceVoice.WARM,
            ProfileGender.FEMALE,
            IntradayLunarWindow.EVENING_SHIFT,
            active,
        )
        val diffVoice = LunarCalibrationMath.eveningEchoPrompt(
            GuidanceVoice.PRECISE,
            ProfileGender.FEMALE,
            IntradayLunarWindow.EVENING_SHIFT,
            active,
        )
        val diffGender = LunarCalibrationMath.eveningEchoPrompt(
            GuidanceVoice.WARM,
            ProfileGender.MALE,
            IntradayLunarWindow.EVENING_SHIFT,
            active,
        )
        val diffWindow = LunarCalibrationMath.eveningEchoPrompt(
            GuidanceVoice.WARM,
            ProfileGender.FEMALE,
            IntradayLunarWindow.NIGHT_ECHO,
            active,
        )

        assertNotEquals(baseline.promptKey, withCal.promptKey)
        assertNotEquals(withCal.promptKey, diffVoice.promptKey)
        assertNotEquals(withCal.promptKey, diffGender.promptKey)
        assertNotEquals(withCal.promptKey, diffWindow.promptKey)
        assertEquals(CalibrationStateTag.ANXIOUS, withCal.calibrationState)
    }

    private fun snapshot(
        state: CalibrationStateTag = CalibrationStateTag.STEADY,
        aim: CalibrationAimTag = CalibrationAimTag.GENTLE_PACE,
        window: IntradayLunarWindow = IntradayLunarWindow.MORNING_VECTOR,
        phaseIndex: Int = 2,
        lunarDay: Int = 8,
        isDeep: Boolean = false,
        bodyEnergy: Int = 50,
        mentalClarity: Int = 50,
        emotionalGrounding: Int = 50,
        pressure: List<CalibrationPressureTag> = emptyList(),
        need: CalibrationNeedTag? = null,
        horizon: CalibrationHorizon = CalibrationHorizon.REST_OF_DAY,
    ) = LunarCalibrationSnapshot(
        id = "test-1",
        epochMillis = 1_700_000_000_000L,
        dayYmd = "2026-06-15",
        lunarDay = lunarDay,
        phaseIndex = phaseIndex,
        window = window,
        stateTag = state,
        aimTag = aim,
        isDeep = isDeep,
        bodyEnergy = bodyEnergy,
        mentalClarity = mentalClarity,
        emotionalGrounding = emotionalGrounding,
        pressureTags = pressure,
        needTag = need,
        horizon = horizon,
    )

    private fun synthesisWith(avgBio: Int, phaseIndex: Int, resonance: Int): PersonalDailySynthesis {
        val bio = BiorhythmSnapshot(
            daysLived = 1000,
            physical = avgBio / 100f,
            emotional = avgBio / 100f,
            intellectual = avgBio / 100f,
            physicalPercent = avgBio,
            emotionalPercent = avgBio,
            intellectualPercent = avgBio,
            averagePercent = avgBio,
            physicalCurve = emptyList(),
            emotionalCurve = emptyList(),
            intellectualCurve = emptyList(),
        )
        return PersonalDailySynthesis(
            arcanaIndex = 3,
            horoscopeIndex = 2,
            lunarDay = 10,
            birthPhaseIndex = 2,
            todayPhaseIndex = phaseIndex,
            biorhythm = bio,
            verdictScorePercent = 60,
            resonanceScorePercent = resonance,
        )
    }
}
