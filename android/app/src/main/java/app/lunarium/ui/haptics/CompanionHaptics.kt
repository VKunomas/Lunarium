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
        TactileMoment.EXACT_MATCH -> spec(longArrayOf(0L, 32L, 70L, 56L), intArrayOf(0, 92, 0, 128), true)
        TactileMoment.WAKE_FROM_SLEEP -> spec(longArrayOf(0L, 44L, 110L, 68L, 95L, 34L), intArrayOf(0, 58, 0, 108, 0, 46), true)
        TactileMoment.BREATH_INHALE_STEP -> spec(longArrayOf(0L, 26L, 48L, 30L), intArrayOf(0, 48, 0, 74), false)
        TactileMoment.BREATH_EXHALE_STEP -> spec(longArrayOf(0L, 30L, 52L, 22L), intArrayOf(0, 66, 0, 38), false)
        TactileMoment.GLIDE_TICK -> spec(longArrayOf(0L, 10L), intArrayOf(0, 54), true)
        TactileMoment.MATCH_HIT -> spec(longArrayOf(0L, 24L, 58L, 38L), intArrayOf(0, 82, 0, 114), true)
        TactileMoment.MATCH_NEUTRAL -> spec(longArrayOf(0L, 8L), intArrayOf(0, 34), true)
        TactileMoment.RITUAL_MILESTONE -> spec(longArrayOf(0L, 34L, 88L, 52L, 96L, 72L), intArrayOf(0, 64, 0, 108, 0, 136), true)
        TactileMoment.ENERGY_PULSE -> spec(longArrayOf(0L, 36L), intArrayOf(0, 68), true)
        TactileMoment.ENERGY_ACCEPTED -> spec(longArrayOf(0L, 30L, 86L, 36L), intArrayOf(0, 108, 0, 146), true)
        TactileMoment.DIALOGUE_NOD -> spec(longArrayOf(0L, 12L), intArrayOf(0, 44), true)
    }

    private fun crystalPattern(moment: TactileMoment): TactilePatternSpec = when (moment) {
        TactileMoment.SILENT -> SILENT_PATTERN
        TactileMoment.EXACT_MATCH -> spec(longArrayOf(0L, 11L, 44L, 14L), intArrayOf(0, 110, 0, 138), true)
        TactileMoment.WAKE_FROM_SLEEP -> spec(longArrayOf(0L, 10L, 56L, 12L, 56L, 16L), intArrayOf(0, 72, 0, 104, 0, 132), true)
        TactileMoment.BREATH_INHALE_STEP -> spec(longArrayOf(0L, 9L), intArrayOf(0, 64), true)
        TactileMoment.BREATH_EXHALE_STEP -> spec(longArrayOf(0L, 8L), intArrayOf(0, 44), true)
        TactileMoment.GLIDE_TICK -> spec(longArrayOf(0L, 6L), intArrayOf(0, 58), true)
        TactileMoment.MATCH_HIT -> spec(longArrayOf(0L, 9L, 40L, 13L), intArrayOf(0, 96, 0, 128), true)
        TactileMoment.MATCH_NEUTRAL -> spec(longArrayOf(0L, 5L), intArrayOf(0, 32), true)
        TactileMoment.RITUAL_MILESTONE -> spec(longArrayOf(0L, 8L, 52L, 11L, 58L, 15L, 74L, 9L), intArrayOf(0, 74, 0, 106, 0, 142, 0, 66), true)
        TactileMoment.ENERGY_PULSE -> spec(longArrayOf(0L, 7L), intArrayOf(0, 62), true)
        TactileMoment.ENERGY_ACCEPTED -> spec(longArrayOf(0L, 11L, 80L, 14L), intArrayOf(0, 104, 0, 148), true)
        TactileMoment.DIALOGUE_NOD -> spec(longArrayOf(0L, 6L), intArrayOf(0, 38), true)
    }

    private fun spec(durationsMs: LongArray, amplitudes: IntArray, usesPrimitives: Boolean): TactilePatternSpec =
        TactilePatternSpec(durationsMs, amplitudes, isSilent = false, usesPrimitives = usesPrimitives)

    internal fun scaleFactor(
        moment: TactileMoment,
        intensity: BreathingVibrationLevel,
        progress: Float,
    ): Float {
        if (moment == TactileMoment.SILENT || intensity == BreathingVibrationLevel.OFF) return 0f
        val base = intensity.amplitudeScale.coerceIn(0f, 1f)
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
            if (raw <= 0) 0 else (raw * scale).roundToInt().coerceIn(1, 255)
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

        if (spec.usesPrimitives && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (tryPlayPrimitives(vib, style, moment, scale)) return
        }
        playFallbackWaveform(context, vib, spec, scale)
    }

    private fun tryPlayPrimitives(
        vib: Vibrator,
        style: TactileStyle,
        moment: TactileMoment,
        scale: Float,
    ): Boolean = runCatching {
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
        val s = { v: Float -> (v * scale).coerceIn(0.12f, 0.92f) }
        val api31 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val hasRiseThud = api31 && vib.areAllPrimitivesSupported(
            VibrationEffect.Composition.PRIMITIVE_SLOW_RISE,
            VibrationEffect.Composition.PRIMITIVE_THUD,
        )
        val hasFall = api31 && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL)
        val hasClick = vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
        val hasTick = vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
        return when (moment) {
            TactileMoment.SILENT, TactileMoment.BREATH_INHALE_STEP, TactileMoment.BREATH_EXHALE_STEP -> null
            TactileMoment.GLIDE_TICK -> when {
                api31 && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD) ->
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.30f)).compose()
                hasTick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.28f)).compose()
                else -> null
            }
            TactileMoment.MATCH_NEUTRAL -> when {
                hasTick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.18f)).compose()
                else -> null
            }
            TactileMoment.MATCH_HIT, TactileMoment.EXACT_MATCH -> when {
                hasRiseThud -> comp
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, s(0.46f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(if (moment == TactileMoment.EXACT_MATCH) 0.72f else 0.60f), 62)
                    .compose()
                hasClick && hasTick -> comp
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.42f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.62f), 58)
                    .compose()
                else -> null
            }
            TactileMoment.WAKE_FROM_SLEEP -> when {
                hasRiseThud && hasFall -> comp
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, s(0.36f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.64f), 96)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, s(0.32f), 88)
                    .compose()
                hasRiseThud -> comp
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, s(0.38f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.62f), 98)
                    .compose()
                else -> null
            }
            TactileMoment.RITUAL_MILESTONE -> when {
                hasRiseThud && hasFall -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, s(0.40f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.64f), 84)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, s(0.76f), 94).compose()
                hasClick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.48f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.72f), 86).compose()
                else -> null
            }
            TactileMoment.ENERGY_PULSE -> when {
                api31 && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD) ->
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.42f)).compose()
                hasTick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.32f)).compose()
                else -> null
            }
            TactileMoment.ENERGY_ACCEPTED -> when {
                api31 && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD) ->
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.58f))
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.82f), 88).compose()
                hasClick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.56f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s(0.80f), 88).compose()
                hasTick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.54f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.78f), 88).compose()
                else -> null
            }
            TactileMoment.DIALOGUE_NOD -> when {
                api31 && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD) ->
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s(0.24f)).compose()
                hasTick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s(0.22f)).compose()
                else -> null
            }
        }
    }

    private fun composeCrystal(vib: Vibrator, moment: TactileMoment, scale: Float): VibrationEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val comp = VibrationEffect.startComposition()
        val s = { v: Float -> (v * scale).coerceIn(0.12f, 0.92f) }
        val api31 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val hasLowTick = api31 && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
        val hasTick = vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
        val hasClick = vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
        val crisp = if (hasLowTick) VibrationEffect.Composition.PRIMITIVE_LOW_TICK else VibrationEffect.Composition.PRIMITIVE_TICK
        if (!hasLowTick && !hasTick) return null
        val top = if (hasClick) VibrationEffect.Composition.PRIMITIVE_CLICK else crisp
        return when (moment) {
            TactileMoment.SILENT -> null
            TactileMoment.GLIDE_TICK -> comp.addPrimitive(crisp, s(0.32f)).compose()
            TactileMoment.MATCH_NEUTRAL -> comp.addPrimitive(crisp, s(0.16f)).compose()
            TactileMoment.BREATH_INHALE_STEP -> comp.addPrimitive(crisp, s(0.36f)).compose()
            TactileMoment.BREATH_EXHALE_STEP -> comp.addPrimitive(crisp, s(0.24f)).compose()
            TactileMoment.ENERGY_PULSE -> comp.addPrimitive(crisp, s(0.38f)).compose()
            TactileMoment.DIALOGUE_NOD -> comp.addPrimitive(crisp, s(0.22f)).compose()
            TactileMoment.ENERGY_ACCEPTED -> comp.addPrimitive(crisp, s(0.54f)).addPrimitive(top, s(0.82f), 82).compose()
            TactileMoment.MATCH_HIT, TactileMoment.EXACT_MATCH ->
                comp.addPrimitive(crisp, s(0.44f)).addPrimitive(top, s(if (moment == TactileMoment.EXACT_MATCH) 0.72f else 0.58f), 42).compose()
            TactileMoment.WAKE_FROM_SLEEP ->
                comp.addPrimitive(crisp, s(0.32f)).addPrimitive(crisp, s(0.50f), 54).addPrimitive(top, s(0.68f), 54).compose()
            TactileMoment.RITUAL_MILESTONE ->
                comp.addPrimitive(crisp, s(0.34f)).addPrimitive(crisp, s(0.52f), 50).addPrimitive(top, s(0.76f), 56).addPrimitive(crisp, s(0.28f), 72).compose()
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
