package app.lunarium.ui.haptics

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import kotlinx.coroutines.delay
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

    fun tickDay(view: View) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= 34) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(code)
    }

    fun accentMajorPhase(view: View) = accentMilestone(view)

    fun accentMilestone(view: View) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= 30) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        view.performHapticFeedback(code)
    }

    fun tickMoonGrab(view: View) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= 30) {
            HapticFeedbackConstants.GESTURE_START
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(code)
    }

    fun tickReturn(view: View) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= 30) {
            HapticFeedbackConstants.GESTURE_END
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(code)
    }

    fun tickSoftTap(view: View) {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun tickTabSwitch(view: View) {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= 34) {
            HapticFeedbackConstants.SEGMENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(code)
    }

    suspend fun playWelcomePulse(view: View, reducedMotion: Boolean) {
        if (!enabled || reducedMotion) return
        delay(500L)
        if (!enabled) return
        tickSoftTap(view)
        delay(250L)
        if (!enabled) return
        accentMilestone(view)
    }

    suspend fun playBirthdayReveal(view: View, reducedMotion: Boolean) {
        if (!enabled) return
        if (reducedMotion) {
            tickSoftTap(view)
            return
        }
        tickSoftTap(view)
        delay(140L)
        if (!enabled) return
        accentMilestone(view)
    }

    suspend fun playBrightMeteorPulse(view: View, canContinue: () -> Boolean = { true }) {
        if (!enabled || !canContinue()) return
        tickSoftTap(view)
        delay(110L)
        if (!enabled || !canContinue()) return
        tickDay(view)
    }

    suspend fun playSputnikBeep(view: View, canContinue: () -> Boolean = { true }) {
        repeat(3) { index ->
            if (!enabled || !canContinue()) return
            tickSoftTap(view)
            if (index < 2) delay(345L)
        }
    }
}
