package app.lunarium.ui.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import app.lunarium.domain.astronomy.BreathingVibrationLevel
import kotlin.math.roundToInt

enum class TactileStyle { FLOWER_ORGANIC, CRYSTAL_GLASS }

enum class TactileMoment {
    SILENT,
    EXACT_MATCH,
    WAKE_FROM_SLEEP,
    BREATH_INHALE_STEP,
    BREATH_EXHALE_STEP,
    GLIDE_TICK,
    MATCH_HIT,
    MATCH_NEUTRAL,
    RITUAL_MILESTONE,
    ENERGY_PULSE,
    ENERGY_ACCEPTED,
    DIALOGUE_NOD,
}

data class TactilePatternSpec(
    val durationsMs: LongArray,
    val amplitudes: IntArray,
    val isSilent: Boolean,
    val usesPrimitives: Boolean,
) {
    val activeDurationMs: Long
        get() = durationsMs.indices.sumOf { i ->
            if (i % 2 == 1 && amplitudes.getOrElse(i) { 0 } > 0) durationsMs[i] else 0L
        }

    val maxAmplitude: Int
        get() = amplitudes.maxOrNull() ?: 0

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TactilePatternSpec) return false
        return durationsMs.contentEquals(other.durationsMs) &&
            amplitudes.contentEquals(other.amplitudes) &&
            isSilent == other.isSilent &&
            usesPrimitives == other.usesPrimitives
    }

    override fun hashCode(): Int {
        var result = durationsMs.contentHashCode()
        result = 31 * result + amplitudes.contentHashCode()
        result = 31 * result + isSilent.hashCode()
        result = 31 * result + usesPrimitives.hashCode()
        return result
    }
}

private val SILENT_PATTERN = TactilePatternSpec(
    durationsMs = LongArray(0),
    amplitudes = IntArray(0),
    isSilent = true,
    usesPrimitives = false,
)

/**
 * Two-tier Android tactile choreography for the Lunar Companion.
 * Distinguishes organic Moon Flower swells from crisp Moon Crystal glass detents,
 * reusing [LunariumHaptics] internal helpers without modifying core haptics.
 */
object CompanionHaptics {

    fun patternFor(style: TactileStyle, moment: TactileMoment): TactilePatternSpec {
        if (moment == TactileMoment.SILENT) return SILENT_PATTERN
        return when (style) {
            TactileStyle.FLOWER_ORGANIC -> flowerPattern(moment)
            TactileStyle.CRYSTAL_GLASS -> crystalPattern(moment)
        }
    }

    private fun flowerPattern(moment: TactileMoment): TactilePatternSpec = when (moment) {
        TactileMoment.SILENT -> SILENT_PATTERN
        TactileMoment.EXACT_MATCH -> spec(longArrayOf(0L, 32L, 70L, 56L), intArrayOf(0, 124, 0, 160), true)
        TactileMoment.WAKE_FROM_SLEEP -> spec(longArrayOf(0L, 44L, 110L, 68L, 95L, 34L), intArrayOf(0, 96, 0, 138, 0, 88), true)
        TactileMoment.BREATH_INHALE_STEP -> spec(longArrayOf(0L, 26L, 48L, 30L), intArrayOf(0, 84, 0, 112), false)
        TactileMoment.BREATH_EXHALE_STEP -> spec(longArrayOf(0L, 30L, 52L, 22L), intArrayOf(0, 102, 0, 80), false)
        TactileMoment.GLIDE_TICK -> spec(longArrayOf(0L, 18L, 34L, 12L), intArrayOf(0, 118, 0, 86), true)
        TactileMoment.MATCH_HIT -> spec(longArrayOf(0L, 26L, 48L, 36L), intArrayOf(0, 118, 0, 152), true)
        TactileMoment.MATCH_NEUTRAL -> spec(longArrayOf(0L, 16L), intArrayOf(0, 102), true)
        TactileMoment.RITUAL_MILESTONE -> spec(longArrayOf(0L, 34L, 88L, 52L, 96L, 72L), intArrayOf(0, 102, 0, 132, 0, 158), true)
        TactileMoment.ENERGY_PULSE -> spec(longArrayOf(0L, 44L), intArrayOf(0, 138), true)
        TactileMoment.ENERGY_ACCEPTED -> spec(longArrayOf(0L, 44L, 72L, 54L), intArrayOf(0, 138, 0, 160), true)
        TactileMoment.DIALOGUE_NOD -> spec(longArrayOf(0L, 22L, 52L, 18L), intArrayOf(0, 136, 0, 112), true)
    }

    private fun crystalPattern(moment: TactileMoment): TactilePatternSpec = when (moment) {
        TactileMoment.SILENT -> SILENT_PATTERN
        TactileMoment.EXACT_MATCH -> spec(longArrayOf(0L, 12L, 40L, 18L), intArrayOf(0, 126, 0, 160), true)
        TactileMoment.WAKE_FROM_SLEEP -> spec(longArrayOf(0L, 10L, 56L, 12L, 56L, 16L), intArrayOf(0, 98, 0, 128, 0, 152), true)
        TactileMoment.BREATH_INHALE_STEP -> spec(longArrayOf(0L, 9L), intArrayOf(0, 96), true)
        TactileMoment.BREATH_EXHALE_STEP -> spec(longArrayOf(0L, 8L), intArrayOf(0, 82), true)
        TactileMoment.GLIDE_TICK -> spec(longArrayOf(0L, 10L, 24L, 9L), intArrayOf(0, 120, 0, 98), true)
        TactileMoment.MATCH_HIT -> spec(longArrayOf(0L, 11L, 38L, 16L), intArrayOf(0, 122, 0, 156), true)
        TactileMoment.MATCH_NEUTRAL -> spec(longArrayOf(0L, 11L), intArrayOf(0, 108), true)
        TactileMoment.RITUAL_MILESTONE -> spec(longArrayOf(0L, 8L, 52L, 11L, 58L, 15L, 74L, 9L), intArrayOf(0, 98, 0, 124, 0, 158, 0, 88), true)
        TactileMoment.ENERGY_PULSE -> spec(longArrayOf(0L, 16L), intArrayOf(0, 126), true)
        TactileMoment.ENERGY_ACCEPTED -> spec(longArrayOf(0L, 18L, 68L, 24L), intArrayOf(0, 134, 0, 158), true)
        TactileMoment.DIALOGUE_NOD -> spec(longArrayOf(0L, 12L, 40L, 14L), intArrayOf(0, 128, 0, 144), true)
    }

    private fun spec(durationsMs: LongArray, amplitudes: IntArray, usesPrimitives: Boolean): TactilePatternSpec =
        TactilePatternSpec(durationsMs, amplitudes, isSilent = false, usesPrimitives = usesPrimitives)

    internal fun scaleFactor(moment: TactileMoment, intensity: BreathingVibrationLevel, progress: Float): Float {
        if (moment == TactileMoment.SILENT || intensity == BreathingVibrationLevel.OFF) return 0f
        val base = when (intensity) {
            BreathingVibrationLevel.OFF -> 0f
            BreathingVibrationLevel.SOFT -> 0.80f
            BreathingVibrationLevel.STRONG -> 1.0f
        }
        val p = progress.coerceIn(0f, 1f)
        val mod = when (moment) {
            TactileMoment.BREATH_INHALE_STEP -> 0.62f + 0.38f * p
            TactileMoment.BREATH_EXHALE_STEP -> 1.0f - 0.42f * p
            else -> 1f
        }
        return (base * mod).coerceIn(0f, 1f)
    }

    internal fun scaledAmplitudes(spec: TactilePatternSpec, scale: Float): IntArray {
        if (spec.isSilent || scale <= 0f) return IntArray(spec.amplitudes.size)
        return IntArray(spec.amplitudes.size) { i ->
            val raw = spec.amplitudes[i]
            if (raw <= 0) 0 else (raw * scale).roundToInt().coerceIn(78, 215)
        }
    }

    fun playMoment(
        context: Context,
        style: TactileStyle,
        moment: TactileMoment,
        intensity: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
        progress: Float = 0.5f,
    ) {
        val scale = scaleFactor(moment, intensity, progress)
        if (scale <= 0f || !LunariumHaptics.canVibrate(context)) return
        val spec = patternFor(style, moment)
        if (spec.isSilent) return
        val vib = LunariumHaptics.resolveVibrator(context) ?: return
        if (spec.usesPrimitives && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && tryPlayPrimitives(vib, style, moment, scale)) return
        playFallbackWaveform(context, vib, spec, scale)
    }

    private fun tryPlayPrimitives(vib: Vibrator, style: TactileStyle, moment: TactileMoment, scale: Float): Boolean = runCatching {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return@runCatching false
        val effect = when (style) {
            TactileStyle.FLOWER_ORGANIC -> composeFlower(vib, moment, scale)
            TactileStyle.CRYSTAL_GLASS -> composeCrystal(vib, moment, scale)
        } ?: return@runCatching false
        LunariumHaptics.vibrateTouch(vib, effect, ambient = false)
    }.getOrDefault(false)

    private fun composeFlower(vib: Vibrator, moment: TactileMoment, scale: Float): VibrationEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val comp = VibrationEffect.startComposition()
        val s = { v: Float -> (v * scale).coerceIn(0.38f, 0.98f) }
        val api31 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val hasThud = api31 && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD)
        val hasRiseThud = api31 && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, VibrationEffect.Composition.PRIMITIVE_THUD)
        val hasFall = api31 && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL)
        val hasClick = vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
        val hasTick = vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
        return when (moment) {
            TactileMoment.SILENT, TactileMoment.BREATH_INHALE_STEP, TactileMoment.BREATH_EXHALE_STEP -> null
            TactileMoment.GLIDE_TICK -> when {
                hasThud && hasTick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.58f)).addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.42f), 40).compose()
                hasThud -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.58f)).compose()
                hasTick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.52f)).compose()
                else -> null
            }
            TactileMoment.DIALOGUE_NOD -> when {
                hasThud -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.66f)).addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.54f), 62).compose()
                hasClick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.62f)).addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.50f), 60).compose()
                hasTick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.60f)).addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.48f), 60).compose()
                else -> null
            }
            TactileMoment.MATCH_NEUTRAL -> when {
                hasThud -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.50f)).compose()
                hasTick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.48f)).compose()
                else -> null
            }
            TactileMoment.MATCH_HIT, TactileMoment.EXACT_MATCH -> when {
                hasRiseThud -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, s(if (moment == TactileMoment.EXACT_MATCH) 0.66f else 0.60f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(if (moment == TactileMoment.EXACT_MATCH) 0.88f else 0.78f), 48).compose()
                hasClick && hasTick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.60f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(if (moment == TactileMoment.EXACT_MATCH) 0.86f else 0.78f), 48).compose()
                else -> null
            }
            TactileMoment.WAKE_FROM_SLEEP -> when {
                hasRiseThud && hasFall -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, s(0.56f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.82f), 92)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, s(0.52f), 84).compose()
                hasRiseThud -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, s(0.56f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.82f), 94).compose()
                else -> null
            }
            TactileMoment.RITUAL_MILESTONE -> when {
                hasRiseThud && hasFall -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, s(0.60f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.80f), 82)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, s(0.92f), 92).compose()
                hasClick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.62f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.88f), 84).compose()
                else -> null
            }
            TactileMoment.ENERGY_PULSE -> when {
                hasThud -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.84f)).compose()
                hasTick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.84f)).compose()
                else -> null
            }
            TactileMoment.ENERGY_ACCEPTED -> when {
                hasThud -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.86f)).addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.98f), 86).compose()
                hasClick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.86f)).addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.98f), 86).compose()
                hasTick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.86f)).addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.98f), 86).compose()
                else -> null
            }
        }
    }

    private fun composeCrystal(vib: Vibrator, moment: TactileMoment, scale: Float): VibrationEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val comp = VibrationEffect.startComposition()
        val s = { v: Float -> (v * scale).coerceIn(0.38f, 0.98f) }
        val api31 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val hasLowTick = api31 && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
        val hasTick = vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
        val hasClick = vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
        val crisp = if (hasLowTick) VibrationEffect.Composition.PRIMITIVE_LOW_TICK else VibrationEffect.Composition.PRIMITIVE_TICK
        if (!hasLowTick && !hasTick) return null
        val top = if (hasClick) VibrationEffect.Composition.PRIMITIVE_CLICK else crisp
        return when (moment) {
            TactileMoment.SILENT -> null
            TactileMoment.GLIDE_TICK -> if (hasTick && hasClick) {
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.60f)).addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.48f), 26).compose()
            } else comp.addPrimitive(crisp, s(0.60f)).addPrimitive(top, s(0.48f), 26).compose()
            TactileMoment.DIALOGUE_NOD -> if (hasClick && hasTick) {
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.62f)).addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.72f), 42).compose()
            } else comp.addPrimitive(top, s(0.62f)).addPrimitive(crisp, s(0.72f), 42).compose()
            TactileMoment.MATCH_NEUTRAL -> comp.addPrimitive(if (hasTick) VibrationEffect.Composition.PRIMITIVE_TICK else crisp, s(0.54f)).compose()
            TactileMoment.BREATH_INHALE_STEP -> comp.addPrimitive(crisp, s(0.56f)).compose()
            TactileMoment.BREATH_EXHALE_STEP -> comp.addPrimitive(crisp, s(0.46f)).compose()
            TactileMoment.ENERGY_PULSE -> comp.addPrimitive(crisp, s(0.83f)).compose()
            TactileMoment.ENERGY_ACCEPTED -> comp.addPrimitive(crisp, s(0.84f)).addPrimitive(top, s(0.98f), 78).compose()
            TactileMoment.MATCH_HIT, TactileMoment.EXACT_MATCH ->
                comp.addPrimitive(crisp, s(0.62f)).addPrimitive(top, s(if (moment == TactileMoment.EXACT_MATCH) 0.88f else 0.82f), 38).compose()
            TactileMoment.WAKE_FROM_SLEEP ->
                comp.addPrimitive(crisp, s(0.54f)).addPrimitive(crisp, s(0.70f), 52).addPrimitive(top, s(0.86f), 52).compose()
            TactileMoment.RITUAL_MILESTONE ->
                comp.addPrimitive(crisp, s(0.52f)).addPrimitive(crisp, s(0.68f), 50).addPrimitive(top, s(0.90f), 54).addPrimitive(crisp, s(0.46f), 70).compose()
        }
    }

    @Suppress("DEPRECATION")
    private fun playFallbackWaveform(context: Context, vib: Vibrator, spec: TactilePatternSpec, scale: Float) {
        val amps = scaledAmplitudes(spec, scale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (spec.durationsMs.size == 2 && spec.durationsMs[0] == 0L) {
                LunariumHaptics.vibrateOneShot(context, spec.durationsMs[1], amps[1], ambient = false)
                return
            }
            runCatching {
                val effect = if (vib.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(spec.durationsMs, amps, -1)
                } else {
                    VibrationEffect.createWaveform(spec.durationsMs, -1)
                }
                LunariumHaptics.vibrateTouch(vib, effect, ambient = false)
            }
        } else {
            runCatching { vib.vibrate(spec.durationsMs, -1) }
        }
    }
}
