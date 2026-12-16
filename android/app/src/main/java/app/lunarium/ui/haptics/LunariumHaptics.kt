package app.lunarium.ui.haptics

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

enum class MoonScrubHapticKind {
    NONE,
    SUB_DAY_TICK,
    DAY_TICK,
    TODAY_DETENT,
    QUARTER_PHASE,
    MAJOR_PHASE,
}

object MoonScrubHapticMath {
    private const val SUB_DAY_STEPS_PER_DAY = 4.0

    fun evaluateStep(
        prevOffsetDays: Double,
        nextOffsetDays: Double,
        prevPhase: Double,
        nextPhase: Double,
    ): MoonScrubHapticKind {
        if (prevOffsetDays == nextOffsetDays && prevPhase == nextPhase) return MoonScrubHapticKind.NONE
        val crossedNew = (prevPhase > 0.85 && nextPhase < 0.15) || (prevPhase in 1e-9..0.15 && nextPhase > 0.85)
        val noWrap = !crossedNew && abs(nextPhase - prevPhase) < 0.5
        val crossedFull = noWrap &&
            ((prevPhase < 0.5 && nextPhase >= 0.5) || (prevPhase > 0.5 && nextPhase <= 0.5))
        if (crossedFull || crossedNew) return MoonScrubHapticKind.MAJOR_PHASE
        val crossedToday = (prevOffsetDays < 0.0 && nextOffsetDays >= 0.0) ||
            (prevOffsetDays > 0.0 && nextOffsetDays <= 0.0)
        if (crossedToday) return MoonScrubHapticKind.TODAY_DETENT
        val crossedQ1 = noWrap && ((prevPhase < 0.25 && nextPhase >= 0.25) || (prevPhase > 0.25 && nextPhase <= 0.25))
        val crossedQ3 = noWrap && ((prevPhase < 0.75 && nextPhase >= 0.75) || (prevPhase > 0.75 && nextPhase <= 0.75))
        if (crossedQ1 || crossedQ3) return MoonScrubHapticKind.QUARTER_PHASE
        if (floor(prevOffsetDays).toInt() != floor(nextOffsetDays).toInt()) return MoonScrubHapticKind.DAY_TICK
        if (floor(prevOffsetDays * SUB_DAY_STEPS_PER_DAY).toInt() != floor(nextOffsetDays * SUB_DAY_STEPS_PER_DAY).toInt()) {
            return MoonScrubHapticKind.SUB_DAY_TICK
        }
        return MoonScrubHapticKind.NONE
    }
}

class MoonScrubHapticTracker {
    private var lastOffsetDays = 0.0
    private var lastPhase = 0.0
    private var lastTickElapsedMs = 0L
    private var lastSubTickElapsedMs = 0L

    fun reset(offsetDays: Double, phase: Double) {
        lastOffsetDays = offsetDays
        lastPhase = phase
    }

    fun onStep(view: View, offsetDays: Double, phase: Double) {
        val kind = MoonScrubHapticMath.evaluateStep(lastOffsetDays, offsetDays, lastPhase, phase)
        lastOffsetDays = offsetDays
        lastPhase = phase
        val now = SystemClock.elapsedRealtime()
        when (kind) {
            MoonScrubHapticKind.MAJOR_PHASE -> LunariumHaptics.accentMajorPhase(view)
            MoonScrubHapticKind.TODAY_DETENT -> {
                lastTickElapsedMs = now
                lastSubTickElapsedMs = now
                LunariumHaptics.accentTodayDetent(view)
            }
            MoonScrubHapticKind.QUARTER_PHASE -> {
                lastTickElapsedMs = now
                lastSubTickElapsedMs = now
                LunariumHaptics.accentQuarterPhase(view)
            }
            MoonScrubHapticKind.DAY_TICK -> {
                if (now - lastTickElapsedMs >= 36L) {
                    lastTickElapsedMs = now
                    lastSubTickElapsedMs = now
                    LunariumHaptics.tickDay(view)
                }
            }
            MoonScrubHapticKind.SUB_DAY_TICK -> {
                if (now - lastSubTickElapsedMs >= 55L && now - lastTickElapsedMs >= 45L) {
                    lastSubTickElapsedMs = now
                    LunariumHaptics.tickSubDay(view)
                }
            }
            MoonScrubHapticKind.NONE -> Unit
        }
    }
}

object LunariumHaptics {
    private const val PREFS_NAME = "lunarium_prefs"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"

    @Volatile
    var enabled: Boolean = true
    private var lastWelcomePulseElapsedMs = -1L
    private var cachedTouchAttrs: Any? = null

    fun load(context: Context): Boolean {
        val value = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HAPTICS_ENABLED, true)
        enabled = value
        return value
    }

    fun setEnabled(context: Context, value: Boolean) {
        enabled = value
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAPTICS_ENABLED, value)
            .apply()
    }

    fun cancelActive(context: Context) {
        runCatching { resolveVibrator(context)?.cancel() }
    }

    private fun performTick(view: View, code: Int, fallbackMs: Long, fallbackAmp: Int) {
        if (!enabled) return
        val ok = view.isAttachedToWindow && view.hasWindowFocus() && runCatching {
            view.performHapticFeedback(code, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        }.getOrDefault(false)
        if (!ok) vibrateOneShot(view.context, fallbackMs, fallbackAmp)
    }

    fun tickSubDay(view: View) {
        if (enabled && !vibrateOneShot(view.context, 5L, 42)) {
            performTick(view, HapticFeedbackConstants.CLOCK_TICK, fallbackMs = 5L, fallbackAmp = 42)
        }
    }

    fun tickDay(view: View) {
        val code = if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK else HapticFeedbackConstants.CLOCK_TICK
        performTick(view, code, fallbackMs = 8L, fallbackAmp = 72)
    }

    fun accentQuarterPhase(view: View) {
        val code = if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CONTEXT_CLICK
        performTick(view, code, fallbackMs = 12L, fallbackAmp = 96)
    }

    fun accentTodayDetent(view: View) {
        if (!enabled) return
        if (!vibrateWaveform(view.context, longArrayOf(0L, 11L, 38L, 7L), intArrayOf(0, 128, 0, 74))) {
            accentMilestone(view)
        }
    }

    fun tickScrubRelease(view: View) {
        if (enabled && !vibrateOneShot(view.context, 7L, 58)) tickSoftTap(view)
    }

    fun tickReturnSweep(view: View, progress: Float) {
        if (!enabled) return
        val amp = (64f * (1f - 0.6f * progress.coerceIn(0f, 1f))).roundToInt().coerceIn(22, 68)
        if (!vibrateOneShot(view.context, 5L, amp)) {
            performTick(view, HapticFeedbackConstants.CLOCK_TICK, fallbackMs = 5L, fallbackAmp = amp)
        }
    }

    fun accentMajorPhase(view: View) = accentMilestone(view)

    fun accentMilestone(view: View) {
        val code = if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK
        performTick(view, code, fallbackMs = 16L, fallbackAmp = 115)
    }

    fun tickMoonGrab(view: View) {
        val code = if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.GESTURE_START else HapticFeedbackConstants.CLOCK_TICK
        performTick(view, code, fallbackMs = 12L, fallbackAmp = 88)
    }

    fun tickReturn(view: View) {
        val code = if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.GESTURE_END else HapticFeedbackConstants.CLOCK_TICK
        performTick(view, code, fallbackMs = 12L, fallbackAmp = 82)
    }

    fun tickSoftTap(view: View) {
        performTick(view, HapticFeedbackConstants.CLOCK_TICK, fallbackMs = 10L, fallbackAmp = 76)
    }

    fun tickTabSwitch(view: View) {
        if (!enabled) return
        if (!vibrateOneShot(view.context, 12L, 118)) {
            val code = if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CONTEXT_CLICK
            performTick(view, code, fallbackMs = 12L, fallbackAmp = 118)
        }
    }

    fun tickLensDetent(view: View) {
        if (enabled && !vibrateOneShot(view.context, 10L, 115)) tickSoftTap(view)
    }

    fun pulsePerigeeBreath(view: View) {
        if (enabled && !vibrateOneShot(view.context, 26L, 95)) tickTabSwitch(view)
    }

    suspend fun playWelcomePulse(view: View, reducedMotion: Boolean) {
        if (!enabled) return
        repeat(5) {
            if (view.hasWindowFocus()) return@repeat
            delay(50L)
        }
        if (!enabled) return
        val now = SystemClock.elapsedRealtime()
        if (lastWelcomePulseElapsedMs >= 0L && now - lastWelcomePulseElapsedMs < 2500L) return
        lastWelcomePulseElapsedMs = now
        val confirmCode = if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK
        if (reducedMotion) {
            if (!vibrateOneShot(view.context, 34L, 120)) performTick(view, confirmCode, fallbackMs = 34L, fallbackAmp = 120)
            return
        }
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) resolveVibrator(view.context) else null
        val waveformSent = if (vib != null && vib.hasAmplitudeControl()) {
            vibrateWaveform(view.context, longArrayOf(0L, 42L, 165L, 58L), intArrayOf(0, 175, 0, 235))
        } else {
            false
        }
        if (!waveformSent) {
            val gestureCode = if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.GESTURE_START else HapticFeedbackConstants.CONTEXT_CLICK
            val sentFirst = vibrateOneShot(view.context, 42L, 175)
            if (!sentFirst) performTick(view, gestureCode, fallbackMs = 42L, fallbackAmp = 175)
            delay(190L)
            if (!enabled) return
            val sentSecond = vibrateOneShot(view.context, 58L, 235)
            if (!sentSecond) performTick(view, confirmCode, fallbackMs = 58L, fallbackAmp = 235)
        }
    }

    suspend fun playBirthdayReveal(view: View, reducedMotion: Boolean) {
        if (!enabled) return
        if (reducedMotion) {
            if (!vibrateOneShot(view.context, 32L, 100)) tickSoftTap(view)
            return
        }
        val sent = vibrateWaveform(
            view.context,
            longArrayOf(0L, 24L, 95L, 34L, 110L, 52L),
            intArrayOf(0, 95, 0, 145, 0, 210),
        )
        if (!sent) {
            tickSoftTap(view)
            delay(95L)
            if (!enabled) return
            tickSoftTap(view)
            delay(110L)
            if (enabled) accentMilestone(view)
        }
    }

    suspend fun playBrightMeteorPulse(view: View, canContinue: () -> Boolean = { true }) {
        if (!enabled || !canContinue()) return
        if (!vibrateOneShot(view.context, 24L, 125)) {
            val code = if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK else HapticFeedbackConstants.CLOCK_TICK
            performTick(view, code, fallbackMs = 24L, fallbackAmp = 125)
        }
    }

    suspend fun playSputnikBeep(
        view: View,
        intensityScale: Float = 1f,
        canContinue: () -> Boolean = { true },
    ) {
        val scale = intensityScale.coerceIn(0.45f, 1f)
        val firstAmp = (125 * scale).roundToInt().coerceAtLeast(50)
        val secondAmp = (100 * scale).roundToInt().coerceAtLeast(42)
        val firstMs = if (scale < 0.99f) 28L else 32L
        val secondMs = if (scale < 0.99f) 24L else 28L
        val timings = longArrayOf(0L, firstMs, 135L, secondMs)
        val amplitudes = intArrayOf(0, firstAmp, 0, secondAmp)
        val beepCode = if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CONTEXT_CLICK
        for (beat in 0 until 48) {
            if (!enabled || !canContinue()) return
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) resolveVibrator(view.context) else null
            val sent = if (vib != null && vib.hasAmplitudeControl()) {
                vibrateWaveform(view.context, timings, amplitudes)
            } else {
                false
            }
            if (!sent) {
                if (!vibrateOneShot(view.context, firstMs, firstAmp)) {
                    performTick(view, beepCode, fallbackMs = firstMs, fallbackAmp = firstAmp)
                }
                delay(135L)
                if (!enabled || !canContinue()) return
                if (!vibrateOneShot(view.context, secondMs, secondAmp)) {
                    performTick(view, beepCode, fallbackMs = secondMs, fallbackAmp = secondAmp)
                }
            }
            if (beat < 47) delay(620L)
        }
    }

    private fun vibrateOneShot(context: Context, durationMs: Long, amplitude: Int): Boolean =
        vibrateEffect(context) { vib ->
            val amp = if (vib.hasAmplitudeControl()) amplitude else VibrationEffect.DEFAULT_AMPLITUDE
            VibrationEffect.createOneShot(durationMs, amp)
        }

    private fun vibrateWaveform(context: Context, timings: LongArray, amplitudes: IntArray): Boolean =
        vibrateEffect(context) { vib ->
            if (vib.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
        }

    @Suppress("DEPRECATION")
    private fun vibrateEffect(context: Context, buildEffect: (Vibrator) -> VibrationEffect): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val vib = resolveVibrator(context) ?: return false
        return runCatching {
            val effect = buildEffect(vib)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                vib.vibrate(effect, touchVibrationAttributes())
            } else {
                vib.vibrate(effect)
            }
            true
        }.getOrDefault(false)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun touchVibrationAttributes(): VibrationAttributes =
        (cachedTouchAttrs as? VibrationAttributes) ?: VibrationAttributes.Builder()
            .setUsage(VibrationAttributes.USAGE_TOUCH)
            .build()
            .also { cachedTouchAttrs = it }

    private fun resolveVibrator(context: Context): Vibrator? =
        resolveVibratorFrom(context)
            ?: context.applicationContext?.takeIf { it !== context }?.let(::resolveVibratorFrom)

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

// No-op stub kept temporarily so parallel branches calling SuppressSkyAmbientHaptics() still compile.
@Composable
fun SuppressSkyAmbientHaptics() {}
