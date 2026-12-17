package app.lunarium.ui.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresApi
import app.lunarium.domain.astronomy.BreathPhaseKind
import app.lunarium.domain.astronomy.BreathingVibrationLevel
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Tactile breathing waveform engine built on Android Vibrator / VibrationEffect.
 * Produces smooth rising inhale waves, crisp double-inhale top-off pulses,
 * complete stillness during holds, and gentle fading exhale waves across 3 vibration levels.
 */
object LunarBreathingHaptics {
    private var cachedTouchAttrs: Any? = null

    fun cancel(context: Context) {
        runCatching { resolveVibrator(context)?.cancel() }
    }

    fun playSegmentWave(
        context: Context,
        kind: BreathPhaseKind,
        durationMs: Long,
        hasTopUp: Boolean,
        vibrationLevel: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
    ) {
        if (!LunariumHaptics.enabled || vibrationLevel == BreathingVibrationLevel.OFF) {
            cancel(context)
            return
        }
        val scale = vibrationLevel.amplitudeScale.coerceIn(0f, 1f)
        if (scale <= 0f) {
            cancel(context)
            return
        }
        when (kind) {
            BreathPhaseKind.HOLD_FULL, BreathPhaseKind.HOLD_EMPTY -> cancel(context)
            BreathPhaseKind.INHALE -> playRampWave(
                context = context,
                activeMs = durationMs.coerceAtLeast(300L),
                tailSilenceMs = 0L,
                startAmp = 26f,
                endAmp = if (hasTopUp) 168f else 224f,
                curvePower = 1.25f,
                fallbackPulseCount = if (hasTopUp) 3 else 4,
                rising = true,
                scale = scale,
            )
            BreathPhaseKind.INHALE_TOP_UP -> playTopUpPulse(context, durationMs.coerceAtLeast(250L), scale)
            BreathPhaseKind.EXHALE -> {
                val dur = durationMs.coerceAtLeast(400L)
                val active = (dur * 85L / 100L).coerceAtLeast(300L)
                playRampWave(
                    context = context,
                    activeMs = active,
                    tailSilenceMs = (dur - active).coerceAtLeast(0L),
                    startAmp = 192f,
                    endAmp = 22f,
                    curvePower = 1.45f,
                    fallbackPulseCount = 3,
                    rising = false,
                    scale = scale,
                )
            }
        }
    }

    private fun playRampWave(
        context: Context,
        activeMs: Long,
        tailSilenceMs: Long,
        startAmp: Float,
        endAmp: Float,
        curvePower: Float,
        fallbackPulseCount: Int,
        rising: Boolean,
        scale: Float,
    ) {
        val vib = resolveVibrator(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vib.hasAmplitudeControl()) {
            val steps = (activeMs / 105L).toInt().coerceIn(8, 38)
            val hasTail = tailSilenceMs > 0L
            val timings = LongArray(if (hasTail) steps + 1 else steps)
            val amps = IntArray(timings.size)
            val baseStep = activeMs / steps
            var rem = activeMs - baseStep * steps
            for (i in 0 until steps) {
                timings[i] = baseStep + if (rem > 0L) 1L.also { rem-- } else 0L
                val t = (i + 0.5f) / steps.toFloat()
                val shaped = if (rising) t.pow(curvePower) else (1f - t).pow(curvePower)
                val rawAmp = if (rising) startAmp + (endAmp - startAmp) * shaped else endAmp + (startAmp - endAmp) * shaped
                amps[i] = (rawAmp * scale).roundToInt().coerceIn(1, 255)
            }
            if (hasTail) { timings[steps] = tailSilenceMs; amps[steps] = 0 }
            vibrateWaveform(vib, timings, amps)
        } else {
            val gap = ((activeMs * 0.78f) / fallbackPulseCount).roundToInt().toLong().coerceAtLeast(180L)
            val pulseGain = if (scale >= 0.8f) 1.3f else 0.85f
            val timings = LongArray(fallbackPulseCount * 2)
            for (i in 0 until fallbackPulseCount) {
                timings[i * 2] = if (i == 0) 0L else gap
                val basePulse = if (rising) 16L + i * 3L else (20L - i * 4L).coerceAtLeast(10L)
                timings[i * 2 + 1] = (basePulse * pulseGain).roundToInt().toLong().coerceAtLeast(8L)
            }
            vibratePatternFallback(vib, timings)
        }
    }

    private fun playTopUpPulse(context: Context, durationMs: Long, scale: Float) {
        val vib = resolveVibrator(context) ?: return
        val span = durationMs.coerceAtMost(500L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vib.hasAmplitudeControl()) {
            val rawAmps = intArrayOf(0, 165, 255, 195, 56)
            val amps = IntArray(rawAmps.size) { idx ->
                if (rawAmps[idx] == 0) 0 else (rawAmps[idx] * scale).roundToInt().coerceIn(1, 255)
            }
            vibrateWaveform(vib, longArrayOf(0L, 45L, 75L, 125L, (span - 245L).coerceAtLeast(80L)), amps)
        } else {
            vibratePatternFallback(vib, longArrayOf(0L, 28L, 65L, 38L))
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrateWaveform(vib: Vibrator, timings: LongArray, amplitudes: IntArray) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) vib.vibrate(effect, touchVibrationAttributes()) else vib.vibrate(effect)
        }
    }

    @Suppress("DEPRECATION")
    private fun vibratePatternFallback(vib: Vibrator, timings: LongArray) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createWaveform(timings, -1)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) vib.vibrate(effect, touchVibrationAttributes()) else vib.vibrate(effect)
            } else {
                vib.vibrate(timings, -1)
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun touchVibrationAttributes(): VibrationAttributes =
        (cachedTouchAttrs as? VibrationAttributes) ?: VibrationAttributes.Builder()
            .setUsage(VibrationAttributes.USAGE_TOUCH).build().also { cachedTouchAttrs = it }

    private fun resolveVibrator(context: Context): Vibrator? =
        resolveVibratorFrom(context) ?: context.applicationContext?.takeIf { it !== context }?.let(::resolveVibratorFrom)

    @Suppress("DEPRECATION")
    private fun resolveVibratorFrom(ctx: Context): Vibrator? = runCatching {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vib?.takeIf { it.hasVibrator() }
    }.getOrNull()
}
