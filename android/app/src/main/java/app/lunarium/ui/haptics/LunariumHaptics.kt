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
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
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

    private val _enabledState = mutableStateOf(true)
    val enabledState: State<Boolean> get() = _enabledState
    @Volatile
    var enabled: Boolean = true
        set(value) { field = value; _enabledState.value = value }
    @Volatile
    private var appContext: Context? = null
    private var lastWelcomePulseElapsedMs = -1L
    private var lastTabSwitchElapsedMs = -1L
    private var cachedTouchAttrs: Any? = null
    private var cachedAmbientAttrs: Any? = null

    private fun rememberAppContext(context: Context) {
        if (appContext == null) appContext = context.applicationContext ?: context
    }

    internal fun canVibrate(context: Context): Boolean {
        rememberAppContext(context)
        return enabled && LunariumHeartbeatHaptics.isSystemHapticEnabled(context)
    }

    fun isSystemHapticEnabled(): Boolean =
        appContext?.let(LunariumHeartbeatHaptics::isSystemHapticEnabled) ?: true

    fun load(context: Context): Boolean {
        rememberAppContext(context)
        val value = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HAPTICS_ENABLED, true)
        enabled = value
        return value
    }

    fun setEnabled(context: Context, value: Boolean) {
        rememberAppContext(context)
        enabled = value
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAPTICS_ENABLED, value)
            .apply()
    }

    fun cancelActive(context: Context) {
        runCatching { resolveVibrator(context)?.cancel() }
    }

    internal fun performTick(view: View, code: Int, fallbackMs: Long, fallbackAmp: Int) {
        if (!canVibrate(view.context)) return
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

    internal enum class TabHapticMode { ADJACENT, JUMP_INTERMEDIATE, JUMP_LANDING }
    internal data class TabHapticSpec(val mode: TabHapticMode, val crispPair: Boolean, val pairDelayMs: Int, val primaryScale: Float, val secondaryScale: Float, val fallbackMs: Long, val fallbackAmp: Int)
    internal fun tabHapticSpec(steps: Int, stepIndex: Int): TabHapticSpec = when {
        steps <= 1 -> TabHapticSpec(TabHapticMode.ADJACENT, true, 14, 0.90f, 1.0f, 22L, 215)
        stepIndex.coerceIn(0, steps - 1) == steps - 1 -> TabHapticSpec(TabHapticMode.JUMP_LANDING, false, 0, 1.0f, 0.85f, 22L, 225)
        else -> TabHapticSpec(TabHapticMode.JUMP_INTERMEDIATE, false, 0, 0.90f, 0.78f, 18L, 195)
    }

    fun tickTabSwitch(view: View) {
        if (!enabled) return
        lastTabSwitchElapsedMs = SystemClock.elapsedRealtime()
        val spec = tabHapticSpec(1, 0)
        if (!vibrateTabDetent(view.context, spec)) performTick(view, if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CONTEXT_CLICK, spec.fallbackMs, spec.fallbackAmp)
    }

    fun tickTabJumpStep(view: View, stepIndex: Int, totalSteps: Int) {
        if (!enabled) return
        val steps = totalSteps.coerceAtLeast(1); val idx = stepIndex.coerceIn(0, steps - 1)
        if (steps == 1 && idx == 0 && SystemClock.elapsedRealtime() - lastTabSwitchElapsedMs < 40L) return
        val spec = tabHapticSpec(steps, idx)
        if (vibrateTabDetent(view.context, spec)) return
        val isLanding = spec.mode != TabHapticMode.JUMP_INTERMEDIATE
        val code = if (Build.VERSION.SDK_INT >= 34) { if (isLanding) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.SEGMENT_FREQUENT_TICK } else if (isLanding) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK
        performTick(view, code, spec.fallbackMs, spec.fallbackAmp)
    }

    fun tickLensDetent(view: View) {
        if (enabled && !vibrateOneShot(view.context, 10L, 115)) tickSoftTap(view)
    }

    fun tickResonanceDetent(view: View) {
        if (!enabled) return
        if (!vibrateWaveform(view.context, longArrayOf(0L, 9L, 28L, 14L), intArrayOf(0, 82, 0, 118))) {
            val code = if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CONTEXT_CLICK
            performTick(view, code, fallbackMs = 14L, fallbackAmp = 104)
        }
    }

    fun pulsePerigeeBreath(view: View) {
        if (enabled && !vibrateOneShot(view.context, 26L, 95)) tickTabSwitch(view)
    }

    suspend fun playWelcomePulse(view: View, reducedMotion: Boolean) {
        repeat(5) {
            if (view.hasWindowFocus()) return@repeat
            delay(50L)
        }
        val now = SystemClock.elapsedRealtime()
        if (lastWelcomePulseElapsedMs >= 0L && now - lastWelcomePulseElapsedMs < 2500L) return
        lastWelcomePulseElapsedMs = now
        WelcomeHeartbeatBridge.notifyLaunchHeartbeat()
        if (!canVibrate(view.context)) return
        LunariumHeartbeatHaptics.playHeartbeat(view, HeartbeatStrength.LAUNCH, reducedMotion)
    }

    suspend fun playSubtleHeartbeat(view: View, reducedMotion: Boolean) {
        if (!canVibrate(view.context)) return
        LunariumHeartbeatHaptics.playHeartbeat(view, HeartbeatStrength.SUBTLE, reducedMotion)
    }

    suspend fun playBirthdayReveal(view: View, reducedMotion: Boolean) =
        playSubtleHeartbeat(view, reducedMotion)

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
            if (!canVibrate(view.context) || !canContinue()) return
            val sent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrateWaveform(view.context, timings, amplitudes, ambient = true)
            } else {
                vibrateLegacy(view.context, timings)
            }
            if (!sent) {
                if (!vibrateOneShot(view.context, firstMs, firstAmp, ambient = true) && !vibrateLegacy(view.context, longArrayOf(0L, firstMs))) {
                    performTick(view, beepCode, fallbackMs = firstMs, fallbackAmp = firstAmp)
                }
                delay(135L)
                if (!canVibrate(view.context) || !canContinue()) return
                if (!vibrateOneShot(view.context, secondMs, secondAmp, ambient = true) && !vibrateLegacy(view.context, longArrayOf(0L, secondMs))) {
                    performTick(view, beepCode, fallbackMs = secondMs, fallbackAmp = secondAmp)
                }
            }
            if (beat < 47) delay(620L)
        }
    }

    internal fun vibrateOneShot(context: Context, durationMs: Long, amplitude: Int, ambient: Boolean = false): Boolean =
        vibrateEffect(context, ambient) { vib ->
            val amp = if (vib.hasAmplitudeControl()) amplitude else VibrationEffect.DEFAULT_AMPLITUDE
            VibrationEffect.createOneShot(durationMs, amp)
        }

    private fun vibrateWaveform(context: Context, timings: LongArray, amplitudes: IntArray, ambient: Boolean = false): Boolean =
        vibrateEffect(context, ambient) { vib ->
            if (vib.hasAmplitudeControl()) VibrationEffect.createWaveform(timings, amplitudes, -1)
            else VibrationEffect.createWaveform(timings, -1)
        }

    @Suppress("DEPRECATION")
    private fun vibrateLegacy(context: Context, timings: LongArray): Boolean =
        canVibrate(context) && resolveVibrator(context)?.let { vib -> runCatching { vib.vibrate(timings, -1); true }.getOrDefault(false) } == true

    private fun vibrateTabDetent(context: Context, spec: TabHapticSpec): Boolean {
        if (!canVibrate(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val vib = resolveVibrator(context) ?: return false
        return runCatching {
            val comp = VibrationEffect.startComposition()
            val built = when {
                spec.crispPair && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK, VibrationEffect.Composition.PRIMITIVE_CLICK) ->
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, spec.primaryScale).addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, spec.secondaryScale, spec.pairDelayMs).compose()
                spec.crispPair && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK) ->
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, spec.secondaryScale).compose()
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK) ->
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, spec.primaryScale).compose()
                vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK) ->
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, spec.secondaryScale).compose()
                else -> null
            } ?: return@runCatching false
            vibrateTouch(vib, built)
        }.getOrDefault(false)
    }

    @RequiresApi(Build.VERSION_CODES.O) @Suppress("DEPRECATION")
    internal fun vibrateTouch(vib: Vibrator, effect: VibrationEffect, ambient: Boolean = false): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vib.vibrate(effect, if (ambient) ambientVibrationAttributes() else touchVibrationAttributes())
        } else vib.vibrate(effect)
        return true
    }

    private fun vibrateEffect(context: Context, ambient: Boolean = false, buildEffect: (Vibrator) -> VibrationEffect): Boolean =
        canVibrate(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            resolveVibrator(context)?.let { vib -> runCatching { vibrateTouch(vib, buildEffect(vib), ambient) }.getOrDefault(false) } == true

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun touchVibrationAttributes(): VibrationAttributes = (cachedTouchAttrs as? VibrationAttributes)
        ?: VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_TOUCH).build().also { cachedTouchAttrs = it }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun ambientVibrationAttributes(): VibrationAttributes = (cachedAmbientAttrs as? VibrationAttributes)
        ?: VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_HARDWARE_FEEDBACK).build().also { cachedAmbientAttrs = it }

    internal fun resolveVibrator(context: Context): Vibrator? =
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
