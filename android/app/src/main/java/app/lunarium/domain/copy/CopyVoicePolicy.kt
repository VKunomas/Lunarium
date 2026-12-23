package app.lunarium.domain.copy

import app.lunarium.domain.astronomy.GuidanceVoice

/** Resolved voice, softening, and diurnal policy applied across all copy surfaces. */
data class VoicePolicySpec(
    val preferredTone: ToneRegister,
    val softenVoice: Boolean,
    val dominantNoteAxis: LifeAxis? = null,
    val preferredPolarity: EnergyPolarity? = null,
    val dayWindow: CopyDayWindow = CopyDayWindow.ANY,
    val forbidCoachingFocus: Boolean = false,
)

/**
 * Deterministic cross-surface voice policy integrating [GuidanceVoice] -> [ToneRegister],
 * hard `softenVoice` directive suppression, cold-start-active additive biases, and diurnal guards.
 */
object CopyVoicePolicy {
    const val VOICE_BIAS = 0.55
    const val SOFTEN_WARM_BIAS = 0.60
    const val NOTE_AXIS_BIAS = 0.35
    const val POLARITY_BIAS = 0.25
    const val VOICE_BIAS_TAPER_SIGNALS = 12.0

    /**
     * Smoothly tapers starter [VOICE_BIAS] as [totalSignals] grows when [softenVoice] is false,
     * keeping full `+0.55` at cold start (`0`) while letting proven learning take over.
     * Under fatigue/anxiety (`softenVoice == true`), [SOFTEN_WARM_BIAS] stays at full strength always.
     */
    fun effectiveVoiceBias(totalSignals: Int, softenVoice: Boolean): Double {
        if (softenVoice) return SOFTEN_WARM_BIAS
        val remaining = (VOICE_BIAS_TAPER_SIGNALS - totalSignals.coerceAtLeast(0)) / VOICE_BIAS_TAPER_SIGNALS
        return VOICE_BIAS * remaining.coerceIn(0.0, 1.0)
    }

    fun preferredToneFor(voice: GuidanceVoice): ToneRegister = when (voice) {
        GuidanceVoice.PRECISE -> ToneRegister.PRECISE
        GuidanceVoice.WARM -> ToneRegister.WARM
        GuidanceVoice.FOCUSED -> ToneRegister.FOCUSED
    }

    fun preferredToneForVoice(voiceKey: String?): ToneRegister =
        preferredToneFor(GuidanceVoice.fromKey(voiceKey?.trim()?.lowercase()))

    fun voiceSalt(voiceKey: String?): Long =
        CopyHash.fnv1a64(voiceKey?.trim()?.lowercase().orEmpty().ifEmpty { GuidanceVoice.WARM.key })

    fun dayWindowForSurface(surface: CopySurface): CopyDayWindow = when (surface) {
        CopySurface.PUSH_AM -> CopyDayWindow.MORNING_ONLY
        CopySurface.PUSH_PM -> CopyDayWindow.EVENING_ONLY
        else -> CopyDayWindow.ANY
    }

    fun dayWindowForKey(windowKey: String?): CopyDayWindow = when (windowKey?.trim()?.lowercase()) {
        "morning", "morning_vector" -> CopyDayWindow.MORNING_ONLY
        "evening", "evening_shift", "night", "night_echo" -> CopyDayWindow.EVENING_ONLY
        else -> CopyDayWindow.ANY
    }

    fun isAllowedDayWindow(itemWindow: CopyDayWindow, targetWindow: CopyDayWindow): Boolean =
        targetWindow == CopyDayWindow.ANY || itemWindow == CopyDayWindow.ANY || itemWindow == targetWindow

    /** Sharp directive lines suppressed under fatigue/anxiety (`softenVoice == true`). */
    fun isSharpDirective(
        form: CopySpeechForm,
        tone: ToneRegister?,
        polarity: EnergyPolarity?,
    ): Boolean = form == CopySpeechForm.MICRO_ACTION &&
        (tone == ToneRegister.FOCUSED || polarity == EnergyPolarity.RISE)

    /**
     * Additive cold-start-active policy score.
     * Under `softenVoice`, the preferred tone is overridden to [ToneRegister.WARM] (+0.60).
     */
    fun biasScore(
        axis: LifeAxis?,
        tone: ToneRegister?,
        polarity: EnergyPolarity?,
        preferredTone: ToneRegister?,
        softenVoice: Boolean,
        dominantNoteAxis: LifeAxis? = null,
        preferredPolarity: EnergyPolarity? = null,
        totalSignals: Int = 0,
    ): Double {
        val effectiveTone = if (softenVoice) ToneRegister.WARM else preferredTone
        val voiceBonus = if (effectiveTone != null && tone == effectiveTone) {
            effectiveVoiceBias(totalSignals, softenVoice)
        } else {
            0.0
        }
        val axisBonus = if (dominantNoteAxis != null && axis == dominantNoteAxis) NOTE_AXIS_BIAS else 0.0
        val polarityBonus = if (preferredPolarity != null && polarity == preferredPolarity) POLARITY_BIAS else 0.0
        return voiceBonus + axisBonus + polarityBonus
    }

    fun forContext(
        ctx: DailyPersonalContext,
        dayWindow: CopyDayWindow = dayWindowForKey(ctx.windowKey),
        dominantNoteAxis: LifeAxis? = null,
    ): VoicePolicySpec {
        val lens = LensManifest.forModeKey(ctx.perceptionModeKey)
        return VoicePolicySpec(
            preferredTone = preferredToneForVoice(ctx.voiceKey),
            softenVoice = ctx.softenVoice,
            dominantNoteAxis = dominantNoteAxis,
            preferredPolarity = ctx.polarity,
            dayWindow = dayWindow,
            forbidCoachingFocus = lens.forbidCoachingFocus,
        )
    }
}
