package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.EveningEchoVoicePrompt
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.ProfileGender

internal object MyMoonK10gVoiceCopyEn {
    fun voiceTitle(voice: GuidanceVoice): String = when (voice) {
        GuidanceVoice.PRECISE -> "Contemplative"
        GuidanceVoice.WARM -> "Warm Friend"
        GuidanceVoice.FOCUSED -> "Short & Clear"
    }

    fun voiceDescription(voice: GuidanceVoice): String = when (voice) {
        GuidanceVoice.PRECISE ->
            "Calm, reflective tone — subtle links between the Moon, your rhythm, and the moment."
        GuidanceVoice.WARM ->
            "Kind, unhurried tone with zero pressure — like a quiet friend right by your side."
        GuidanceVoice.FOCUSED ->
            "Brief and direct — what matters today and one clear step without the noise."
    }

    fun voicePreview(voice: GuidanceVoice): String = when (voice) {
        GuidanceVoice.PRECISE -> "\"Light returns slowly; in the quiet, what matters most grows clear.\""
        GuidanceVoice.WARM -> "\"Today feels steady for you — keep your own unhurried pace.\""
        GuidanceVoice.FOCUSED -> "\"One clear priority today. Everything else can wait.\""
    }

    fun windowTitle(window: IntradayLunarWindow): String = when (window) {
        IntradayLunarWindow.MORNING_VECTOR -> "Morning Vector"
        IntradayLunarWindow.MIDDAY_CHECKIN -> "Midday Check-In"
        IntradayLunarWindow.EVENING_SHIFT -> "Evening Shift"
        IntradayLunarWindow.NIGHT_ECHO -> "Night Echo"
    }

    fun windowWidgetLine(window: IntradayLunarWindow): String = windowTitle(window)

    @Suppress("UNUSED_PARAMETER")
    fun heroHook(
        window: IntradayLunarWindow,
        voice: GuidanceVoice,
        gender: ProfileGender,
        phaseIndex: Int,
    ): String {
        val phaseCue = phaseToneEn(phaseIndex)
        return when (voice) {
            GuidanceVoice.PRECISE -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> "$phaseCue Morning lens: align your actual energy with today's plan before momentum carries you away."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "$phaseCue Midday check: a thirty-second pause reveals whether your current pace still serves you."
                IntradayLunarWindow.EVENING_SHIFT -> "$phaseCue Evening shift: separate what is complete today from what can cleanly wait until morning."
                IntradayLunarWindow.NIGHT_ECHO -> "$phaseCue Night echo: the day is closed; keep only the thoughts that let your mind settle."
            }
            GuidanceVoice.WARM -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> "$phaseCue Gentle morning: begin with one manageable step rather than demanding everything at once."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "$phaseCue Midday breather: check how your pace feels in your body and soften any harsh pressure."
                IntradayLunarWindow.EVENING_SHIFT -> "$phaseCue Evening settles in: acknowledge what you carried today and let yourself exhale."
                IntradayLunarWindow.NIGHT_ECHO -> "$phaseCue Night pause: let anxious loops soften and give yourself a peaceful close to the day."
            }
            GuidanceVoice.FOCUSED -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> "$phaseCue Morning vector: choose one clear focus for the next two hours and strip out distractions."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "$phaseCue Midday check-in: ask what gives the highest return right now and aim directly there."
                IntradayLunarWindow.EVENING_SHIFT -> "$phaseCue Evening shift: wrap the final active loop and protect your evening recovery window."
                IntradayLunarWindow.NIGHT_ECHO -> "$phaseCue Night echo: note one takeaway from today and put the screen away."
            }
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun breathingCardInvitation(voice: GuidanceVoice, gender: ProfileGender): String = when (voice) {
        GuidanceVoice.PRECISE -> "One minute of tactile pacing to clear background tension and sharpen attention."
        GuidanceVoice.WARM -> "A quiet minute of care — follow the gentle vibration with your eyes closed."
        GuidanceVoice.FOCUSED -> "Four structured breath cycles to drop static and restore clear momentum."
    }

    fun eveningEchoPromptText(prompt: EveningEchoVoicePrompt): String {
        val stateTail = if (prompt.calibrationState != null) " Compare it gently with your earlier calibration." else ""
        val base = when (prompt.voice) {
            GuidanceVoice.PRECISE -> "At what point today did your inner rhythm match reality most closely?"
            GuidanceVoice.WARM -> "Which quiet moment today brought a sense of warmth or relief?"
            GuidanceVoice.FOCUSED -> "Name one clear win from today and one thread you are setting down tonight."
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
