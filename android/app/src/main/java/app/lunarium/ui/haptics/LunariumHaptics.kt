package app.lunarium.ui.haptics

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.floor

enum class MoonScrubHapticKind {
    NONE,
    DAY_TICK,
    MAJOR_PHASE,
}

object MoonScrubHapticMath {
    fun evaluateStep(
        prevOffsetDays: Double,
        nextOffsetDays: Double,
        prevPhase: Double,
        nextPhase: Double,
    ): MoonScrubHapticKind {
        if (prevOffsetDays == nextOffsetDays && prevPhase == nextPhase) return MoonScrubHapticKind.NONE
        val crossedNew = (prevPhase > 0.85 && nextPhase < 0.15) || (prevPhase in 1e-9..0.15 && nextPhase > 0.85)
        val crossedFull = !crossedNew && abs(nextPhase - prevPhase) < 0.5 &&
            ((prevPhase < 0.5 && nextPhase >= 0.5) || (prevPhase > 0.5 && nextPhase <= 0.5))
        if (crossedFull || crossedNew) return MoonScrubHapticKind.MAJOR_PHASE
        if (floor(prevOffsetDays).toInt() != floor(nextOffsetDays).toInt()) return MoonScrubHapticKind.DAY_TICK
        return MoonScrubHapticKind.NONE
    }
}

class MoonScrubHapticTracker {
    private var lastOffsetDays = 0.0
    private var lastPhase = 0.0
    private var lastTickElapsedMs = 0L

    fun reset(offsetDays: Double, phase: Double) {
        lastOffsetDays = offsetDays
        lastPhase = phase
    }

    fun onStep(view: View, offsetDays: Double, phase: Double) {
        val kind = MoonScrubHapticMath.evaluateStep(lastOffsetDays, offsetDays, lastPhase, phase)
        lastOffsetDays = offsetDays
        lastPhase = phase
        when (kind) {
            MoonScrubHapticKind.MAJOR_PHASE -> LunariumHaptics.accentMajorPhase(view)
            MoonScrubHapticKind.DAY_TICK -> {
                val now = SystemClock.elapsedRealtime()
                if (now - lastTickElapsedMs >= 36L) {
                    lastTickElapsedMs = now
                    LunariumHaptics.tickDay(view)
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
    private val skyAmbientMuteDepth = AtomicInteger(0)

    val isSkyAmbientAllowed: Boolean get() = skyAmbientMuteDepth.get() <= 0
    fun pushSkyAmbientMute() { skyAmbientMuteDepth.incrementAndGet() }
    fun popSkyAmbientMute() { skyAmbientMuteDepth.updateAndGet { cur -> if (cur > 0) cur - 1 else 0 } }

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
        val ok = runCatching {
            view.performHapticFeedback(code, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        }.getOrDefault(false)
        if (!ok) vibrateOneShot(view.context, fallbackMs, fallbackAmp)
    }

    fun tickDay(view: View) {
        val code = if (Build.VERSION.SDK_INT >= 34) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        performTick(view, code, fallbackMs = 8L, fallbackAmp = 72)
    }

    fun accentMajorPhase(view: View) = accentMilestone(view)

    fun accentMilestone(view: View) {
        val code = if (Build.VERSION.SDK_INT >= 30) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        performTick(view, code, fallbackMs = 16L, fallbackAmp = 115)
    }

    fun tickMoonGrab(view: View) {
        val code = if (Build.VERSION.SDK_INT >= 30) {
            HapticFeedbackConstants.GESTURE_START
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        performTick(view, code, fallbackMs = 12L, fallbackAmp = 88)
    }

    fun tickReturn(view: View) {
        val code = if (Build.VERSION.SDK_INT >= 30) {
            HapticFeedbackConstants.GESTURE_END
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        performTick(view, code, fallbackMs = 12L, fallbackAmp = 82)
    }

    fun tickSoftTap(view: View) {
        performTick(view, HapticFeedbackConstants.CLOCK_TICK, fallbackMs = 10L, fallbackAmp = 76)
    }

    fun tickTabSwitch(view: View) {
        val code = if (Build.VERSION.SDK_INT >= 34) {
            HapticFeedbackConstants.SEGMENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        performTick(view, code, fallbackMs = 10L, fallbackAmp = 84)
    }

    fun tickLensDetent(view: View) {
        if (enabled && !vibrateOneShot(view.context, 10L, 115)) tickSoftTap(view)
    }

    fun pulsePerigeeBreath(view: View) {
        if (enabled && !vibrateOneShot(view.context, 26L, 95)) tickTabSwitch(view)
    }

    suspend fun playWelcomePulse(view: View, reducedMotion: Boolean) {
        if (!enabled) return
        delay(500L)
        if (!enabled) return
        if (reducedMotion) {
            if (!vibrateOneShot(view.context, 34L, 105)) {
                tickSoftTap(view)
            }
            return
        }
        val sent = vibrateWaveform(
            view.context,
            longArrayOf(0L, 38L, 170L, 52L),
            intArrayOf(0, 120, 0, 185),
        )
        if (!sent) {
            tickSoftTap(view)
            delay(170L)
            if (enabled) accentMilestone(view)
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
        if (!enabled || !isSkyAmbientAllowed || !canContinue()) return
        if (!vibrateOneShot(view.context, 15L, 70)) {
            tickDay(view)
        }
    }

    suspend fun playSputnikBeep(view: View, canContinue: () -> Boolean = { true }) {
        val timings = longArrayOf(0L, 38L, 130L, 32L)
        val amplitudes = intArrayOf(0, 145, 0, 112)
        for (beat in 0 until 48) {
            if (!enabled || !isSkyAmbientAllowed || !canContinue()) return
            val sent = vibrateWaveform(view.context, timings, amplitudes)
            if (!sent) {
                tickSoftTap(view)
                delay(130L)
                if (enabled && isSkyAmbientAllowed && canContinue()) tickSoftTap(view)
            }
            if (beat < 47) delay(620L)
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrateOneShot(context: Context, durationMs: Long, amplitude: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val vib = resolveVibrator(context) ?: return false
        return runCatching {
            val amp = if (vib.hasAmplitudeControl()) amplitude else VibrationEffect.DEFAULT_AMPLITUDE
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amp))
            true
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun vibrateWaveform(context: Context, timings: LongArray, amplitudes: IntArray): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val vib = resolveVibrator(context) ?: return false
        return runCatching {
            val effect = if (vib.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            vib.vibrate(effect)
            true
        }.getOrDefault(false)
    }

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

@Composable
fun SuppressSkyAmbientHaptics() {
    DisposableEffect(Unit) {
        LunariumHaptics.pushSkyAmbientMute()
        onDispose { LunariumHaptics.popSkyAmbientMute() }
    }
}
