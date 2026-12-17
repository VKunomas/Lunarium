package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.EveningEchoVoicePrompt
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.ProfileGender

internal object MyMoonK10gVoiceCopyEn {
    fun voiceTitle(voice: GuidanceVoice): String = when (voice) {
        GuidanceVoice.PRECISE -> "Precise"
        GuidanceVoice.WARM -> "Warm"
        GuidanceVoice.FOCUSED -> "Focused"
    }

    fun voiceDescription(voice: GuidanceVoice): String = when (voice) {
        GuidanceVoice.PRECISE ->
            "Unvarnished psychological clarity. Connects today's Moon, your personal cycles, and subtle inner patterns without fluff."
        GuidanceVoice.WARM ->
            "Empathetic, unhurried guidance. Honors your current state under today's Moon, eases pressure, and offers one kind step forward."
        GuidanceVoice.FOCUSED ->
            "Grounded clarity for decisions and action. Cuts through noise, leans on your strongest lunar window, and sets a clear next move."
    }

    fun windowTitle(window: IntradayLunarWindow): String = when (window) {
        IntradayLunarWindow.MORNING_VECTOR -> "Morning Vector"
        IntradayLunarWindow.MIDDAY_CHECKIN -> "Midday Check-In"
        IntradayLunarWindow.EVENING_SHIFT -> "Evening Shift"
        IntradayLunarWindow.NIGHT_ECHO -> "Night Echo"
    }

    fun windowWidgetLine(window: IntradayLunarWindow): String = when (window) {
        IntradayLunarWindow.MORNING_VECTOR -> "Morning Vector"
        IntradayLunarWindow.MIDDAY_CHECKIN -> "Midday Check-In"
        IntradayLunarWindow.EVENING_SHIFT -> "Evening Shift"
        IntradayLunarWindow.NIGHT_ECHO -> "Night Echo"
    }

    fun heroHook(
        window: IntradayLunarWindow,
        voice: GuidanceVoice,
        gender: ProfileGender,
        phaseIndex: Int,
    ): String {
        val phaseCue = phaseToneEn(phaseIndex)
        return when (voice) {
            GuidanceVoice.PRECISE -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Morning shows where your intuition outpaces urgency — verify your real priority before answering others."
                    ProfileGender.MALE -> "$phaseCue Morning sets a clean baseline: separate your decisive task from background noise in the first hour."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Morning lens: align your actual energy with today's plan before momentum carries you away."
                }
                IntradayLunarWindow.MIDDAY_CHECKIN -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Midday check: notice which emotion is steering your pace and bring attention back to your center."
                    ProfileGender.MALE -> "$phaseCue Midday check: spot where traction is real and where you are burning energy on friction."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Midday check: a thirty-second pause reveals whether your current pace still serves you."
                }
                IntradayLunarWindow.EVENING_SHIFT -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Evening turns inward: notice which conversations drained warmth and which restored it."
                    ProfileGender.MALE -> "$phaseCue Evening shift: log what actually moved forward today and close open work loops before rest."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Evening shift: separate what is complete today from what can cleanly wait until morning."
                }
                IntradayLunarWindow.NIGHT_ECHO -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Night stillness strips away surface noise — release borrowed expectations before sleep."
                    ProfileGender.MALE -> "$phaseCue Night echo: step down mental tension now and save sharp analysis for a rested morning."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Night echo: the day is closed; keep only the thoughts that let your mind settle."
                }
            }
            GuidanceVoice.WARM -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Good morning: ease into today gently, honoring both your emotional nuance and quiet intuition."
                    ProfileGender.MALE -> "$phaseCue Steady morning start: give yourself clear footing today without forcing unnecessary pressure."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Gentle morning: begin with one manageable step rather than demanding everything at once."
                }
                IntradayLunarWindow.MIDDAY_CHECKIN -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Take a slow midday breath — your sensitivity is a steadying compass, not a flaw to rush past."
                    ProfileGender.MALE -> "$phaseCue Midday check-in: reset your shoulders and decline to carry someone else's urgency."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Midday breather: check how your pace feels in your body and soften any harsh pressure."
                }
                IntradayLunarWindow.EVENING_SHIFT -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Evening invites warmth and self-care — let lingering tasks yield to unhurried recovery."
                    ProfileGender.MALE -> "$phaseCue Evening shift: transition smoothly from problem-solving mode into genuine rest and presence."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Evening settles in: acknowledge what you carried today and let yourself exhale."
                }
                IntradayLunarWindow.NIGHT_ECHO -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Under the night Moon nothing else needs proving — wrap up in quiet and guard your sleep."
                    ProfileGender.MALE -> "$phaseCue Quiet night: leave unfinished threads until morning; real recovery is tonight's only job."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Night pause: let anxious loops soften and give yourself a peaceful close to the day."
                }
            }
            GuidanceVoice.FOCUSED -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Morning vector: turn clear intuition into one firm choice and take the opening step."
                    ProfileGender.MALE -> "$phaseCue Morning vector: lock in your single anchor task and move on it without hesitation."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Morning vector: choose one clear focus for the next two hours and strip out distractions."
                }
                IntradayLunarWindow.MIDDAY_CHECKIN -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Midday check-in: hold your boundaries steady and bring your main thread to a crisp finish."
                    ProfileGender.MALE -> "$phaseCue Midday check-in: cut non-essential noise, check your bearings, and lock in progress."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Midday check-in: ask what gives the highest return right now and aim directly there."
                }
                IntradayLunarWindow.EVENING_SHIFT -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Evening shift: draw a clean line under today's duties and reclaim your personal space."
                    ProfileGender.MALE -> "$phaseCue Evening shift: capture today's outcome in one line and shut down the work loop."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Evening shift: wrap the final active loop and protect your evening recovery window."
                }
                IntradayLunarWindow.NIGHT_ECHO -> when (gender) {
                    ProfileGender.FEMALE -> "$phaseCue Night echo: clear mental clutter tonight so tomorrow starts with an unmistakable inner compass."
                    ProfileGender.MALE -> "$phaseCue Night echo: power down the feed — deep sleep now directly sharpens tomorrow's execution."
                    ProfileGender.UNSPECIFIED -> "$phaseCue Night echo: note one takeaway from today and put the screen away."
                }
            }
        }
    }

    fun breathingCardInvitation(voice: GuidanceVoice, gender: ProfileGender): String = when (voice) {
        GuidanceVoice.PRECISE -> when (gender) {
            ProfileGender.FEMALE -> "Steady your nervous system in sixty seconds — tactile pacing restores sharp intuition."
            ProfileGender.MALE -> "A quick breath-led reset for focus — zero audio, zero screen clutter."
            ProfileGender.UNSPECIFIED -> "One minute of tactile pacing to clear background tension and sharpen attention."
        }
        GuidanceVoice.WARM -> when (gender) {
            ProfileGender.FEMALE -> "Close your eyes and let the soft pulse gently quiet any lingering inner rush."
            ProfileGender.MALE -> "A brief pause for the body: a steady inhale and long exhale ease the day's weight."
            ProfileGender.UNSPECIFIED -> "A quiet minute of care — follow the gentle vibration with your eyes closed."
        }
        GuidanceVoice.FOCUSED -> when (gender) {
            ProfileGender.FEMALE -> "Gather your rhythm in sixty seconds and step back in with calm authority."
            ProfileGender.MALE -> "Rapid state calibration: a clean breathing cycle steadies judgment under load."
            ProfileGender.UNSPECIFIED -> "Four structured breath cycles to drop static and restore clear momentum."
        }
    }

    fun eveningEchoPromptText(prompt: EveningEchoVoicePrompt): String {
        val stateTail = if (prompt.calibrationState != null) " Compare it gently with your earlier calibration." else ""
        val base = when (prompt.voice) {
            GuidanceVoice.PRECISE -> when (prompt.gender) {
                ProfileGender.FEMALE -> "Where did your intuition read the day accurately, and where did autopilot take over?"
                ProfileGender.MALE -> "Which choice today brought genuine clarity, and where did effort leak into friction?"
                ProfileGender.UNSPECIFIED -> "At what point today did your inner rhythm match reality most closely?"
            }
            GuidanceVoice.WARM -> when (prompt.gender) {
                ProfileGender.FEMALE -> "What can you gently thank yourself for today — even if the step felt small?"
                ProfileGender.MALE -> "What helped you stay grounded today without burning past your limits?"
                ProfileGender.UNSPECIFIED -> "Which quiet moment today brought a sense of warmth or relief?"
            }
            GuidanceVoice.FOCUSED -> when (prompt.gender) {
                ProfileGender.FEMALE -> "What single insight will you carry into tomorrow morning while leaving the rest behind?"
                ProfileGender.MALE -> "What worked cleanly today that deserves to be locked in first thing tomorrow?"
                ProfileGender.UNSPECIFIED -> "Name one clear win from today and one thread you are setting down tonight."
            }
        }
        return "$base$stateTail"
    }

    fun dailyImpulseText(
        voice: GuidanceVoice,
        window: IntradayLunarWindow,
        phaseIndex: Int,
        pureAstronomy: Boolean,
        gender: ProfileGender,
    ): String {
        if (pureAstronomy) {
            return when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> "${phaseToneEn(phaseIndex)} Clean morning window: pick one priority and check today's lunar illumination."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "${phaseToneEn(phaseIndex)} Midday checkpoint: a short pause helps keep cognitive rhythm steady."
                IntradayLunarWindow.EVENING_SHIFT -> "${phaseToneEn(phaseIndex)} Evening shift: ease screen glare and step outside to spot the Moon."
                IntradayLunarWindow.NIGHT_ECHO -> "${phaseToneEn(phaseIndex)} Night window: close active tasks and give your nervous system quiet rest."
            }
        }
        return heroHook(window, voice, gender, phaseIndex)
    }

    private fun phaseToneEn(phaseIndex: Int): String = when (phaseIndex.mod(8)) {
        0 -> "New Moon sets a clean slate."
        1 -> "Waxing Crescent favors small beginnings."
        2 -> "First Quarter tests intent through action."
        3 -> "Waxing Gibbous builds steady momentum."
        4 -> "Full Moon brings hidden contrast into light."
        5 -> "Waning Gibbous helps trim excess effort."
        6 -> "Last Quarter restores clear boundaries."
        else -> "Waning Crescent invites quiet closure."
    }
}
