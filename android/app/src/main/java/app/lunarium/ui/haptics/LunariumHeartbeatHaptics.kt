package app.lunarium.ui.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.pow

enum class HeartbeatStrength {
    LAUNCH,
    SUBTLE,
}

data class HeartbeatWaveformSpec(
    val timingsMs: LongArray,
    val amplitudes: IntArray,
    val fallbackTimingsMs: LongArray,
    val interBeatGapMs: Int,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HeartbeatWaveformSpec) return false
        return timingsMs.contentEquals(other.timingsMs) &&
            amplitudes.contentEquals(other.amplitudes) &&
            fallbackTimingsMs.contentEquals(other.fallbackTimingsMs) &&
            interBeatGapMs == other.interBeatGapMs
    }

    override fun hashCode(): Int {
        var result = timingsMs.contentHashCode()
        result = 31 * result + amplitudes.contentHashCode()
        result = 31 * result + fallbackTimingsMs.contentHashCode()
        result = 31 * result + interBeatGapMs
        return result
    }
}

/**
 * Decoupled signal emitted when the launch heartbeat fires so visuals stay
 * millisecond-synced with the tactile lub-dub pulse.
 */
object WelcomeHeartbeatBridge {
    private val _pulseSeq = MutableStateFlow(0)
    val pulseSeq: StateFlow<Int> = _pulseSeq.asStateFlow()

    fun notifyLaunchHeartbeat() {
        _pulseSeq.update { it + 1 }
    }
}

/**
 * Pure-Kotlin crisp amplitude-waveform lub-dub heartbeat specs, single-peak
 * planetary Moon breath math, OS haptic-setting check, and tiered playback.
 */
object LunariumHeartbeatHaptics {
    const val INTER_BEAT_GAP_MS = 115
    const val REDUCED_MOTION_DURATION_MS = 20L
    const val REDUCED_MOTION_AMPLITUDE = 95
    const val REDUCED_MOTION_SCALE = 0.40f
    const val LAUNCH_BREATH_DURATION_MS = 1_650f
    const val LAUNCH_BREATH_RISE_MS = 520f
    const val LAUNCH_BREATH_WINDOW_MS = 1_700f

    val LAUNCH_SPEC = HeartbeatWaveformSpec(
        timingsMs = longArrayOf(0L, 32L, INTER_BEAT_GAP_MS.toLong(), 22L),
        amplitudes = intArrayOf(0, 235, 0, 165),
        fallbackTimingsMs = longArrayOf(0L, 24L, INTER_BEAT_GAP_MS.toLong(), 18L),
        interBeatGapMs = INTER_BEAT_GAP_MS,
    )

    val SUBTLE_SPEC = HeartbeatWaveformSpec(
        timingsMs = longArrayOf(0L, 24L, INTER_BEAT_GAP_MS.toLong(), 16L),
        amplitudes = intArrayOf(0, 135, 0, 95),
        fallbackTimingsMs = longArrayOf(0L, 18L, INTER_BEAT_GAP_MS.toLong(), 14L),
        interBeatGapMs = INTER_BEAT_GAP_MS,
    )

    fun specFor(strength: HeartbeatStrength): HeartbeatWaveformSpec =
        if (strength == HeartbeatStrength.LAUNCH) LAUNCH_SPEC else SUBTLE_SPEC

    /** Checks Android's system touch-feedback toggle (defaults to true if absent/throws). */
    fun isSystemHapticEnabled(context: Context): Boolean = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
    }.getOrDefault(true)

    /**
     * Single slow, velvety planetary dimmer breath synced with the launch heartbeat:
     * smoothstep inhale 0 -> 1f over 0..520ms, velvety exhale to 0f by 1650ms.
     */
    fun launchBreathIntensity(elapsedMs: Float, reducedMotion: Boolean): Float {
        if (reducedMotion || elapsedMs.isNaN() || elapsedMs < 0f || elapsedMs >= LAUNCH_BREATH_DURATION_MS) {
            return 0f
        }
        return if (elapsedMs <= LAUNCH_BREATH_RISE_MS) {
            smoothstep01(elapsedMs / LAUNCH_BREATH_RISE_MS)
        } else {
            val u = (elapsedMs - LAUNCH_BREATH_RISE_MS) / (LAUNCH_BREATH_DURATION_MS - LAUNCH_BREATH_RISE_MS)
            (1f - smoothstep01(u)).coerceAtLeast(0f).pow(1.4f)
        }
    }

    suspend fun playHeartbeat(
        view: View,
        strength: HeartbeatStrength,
        reducedMotion: Boolean,
    ) {
        val context = view.context
        if (!LunariumHaptics.canVibrate(context)) return

        if (reducedMotion) {
            playReducedMotionTap(view, context)
            return
        }

        val spec = specFor(strength)
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) LunariumHaptics.resolveVibrator(context) else null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vib != null) {
            val effect = if (vib.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(spec.timingsMs, spec.amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(spec.fallbackTimingsMs, -1)
            }
            if (runCatching { LunariumHaptics.vibrateTouch(vib, effect) }.getOrDefault(false)) return
        }
        playCoroutineFallback(view, context, spec)
    }

    private fun playReducedMotionTap(view: View, context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vib = LunariumHaptics.resolveVibrator(context)
            if (vib != null && runCatching {
                    if (!vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) {
                        return@runCatching false
                    }
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, REDUCED_MOTION_SCALE)
                        .compose()
                    LunariumHaptics.vibrateTouch(vib, effect)
                }.getOrDefault(false)
            ) {
                return
            }
        }
        val confirmCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        if (!LunariumHaptics.vibrateOneShot(context, REDUCED_MOTION_DURATION_MS, REDUCED_MOTION_AMPLITUDE)) {
            LunariumHaptics.performTick(view, confirmCode, REDUCED_MOTION_DURATION_MS, REDUCED_MOTION_AMPLITUDE)
        }
    }

    private suspend fun playCoroutineFallback(
        view: View,
        context: Context,
        spec: HeartbeatWaveformSpec,
    ) {
        val lubCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_START
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        val dubCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        val lubMs = spec.timingsMs[1]
        val lubAmp = spec.amplitudes[1]
        if (!LunariumHaptics.vibrateOneShot(context, lubMs, lubAmp)) {
            LunariumHaptics.performTick(view, lubCode, lubMs, lubAmp)
        }
        delay(spec.interBeatGapMs.toLong())
        if (!LunariumHaptics.canVibrate(context)) return
        val dubMs = spec.timingsMs[3]
        val dubAmp = spec.amplitudes[3]
        if (!LunariumHaptics.vibrateOneShot(context, dubMs, dubAmp)) {
            LunariumHaptics.performTick(view, dubCode, dubMs, dubAmp)
        }
    }

    private fun smoothstep01(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }
}
