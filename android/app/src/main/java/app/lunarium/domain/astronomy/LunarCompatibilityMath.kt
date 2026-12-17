package app.lunarium.domain.astronomy

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

enum class CompatibilityArchetype {
    CONJUNCTION,
    HARMONIC_TRINE,
    COMPLEMENTARY_OPPOSITION,
    CRESCENT_BRIDGE,
    QUARTER_SPARK,
}

data class LunarCompatibilityResult(
    val scorePercent: Int,
    val phaseResonancePercent: Int,
    val illuminationBalancePercent: Int,
    val biorhythmSyncPercent: Int,
    val phaseAngleDeg: Int,
    val archetype: CompatibilityArchetype,
    val moonA: MoonInfo,
    val moonB: MoonInfo,
)

/**
 * Pure-JVM symmetric lunar phase and biorhythm compatibility evaluator.
 */
object LunarCompatibilityMath {
    private const val PHASE_WEIGHT = 0.40
    private const val ILLUMINATION_WEIGHT = 0.25
    private const val BIORHYTHM_WEIGHT = 0.35

    fun evaluate(
        birthNoonA: Long,
        birthNoonB: Long,
        todayNoonMillis: Long,
    ): LunarCompatibilityResult {
        val moonA = MoonCalculator.info(birthNoonA)
        val moonB = MoonCalculator.info(birthNoonB)

        val rawDiff = abs(moonA.phase - moonB.phase)
        val circularDist = min(rawDiff, 1.0 - rawDiff)
        val phaseAngleDeg = (circularDist * 360.0).roundToInt().coerceIn(0, 180)
        val phaseResonancePercent = ((1.0 - 2.0 * circularDist) * 100.0).roundToInt().coerceIn(0, 100)
        val illuminationBalancePercent =
            ((1.0 - abs(moonA.illum - moonB.illum)) * 100.0).roundToInt().coerceIn(0, 100)
        val biorhythmSyncPercent = MyMoonBiorhythmMath.syncPercent(birthNoonA, birthNoonB, todayNoonMillis)

        val scorePercent = (
            phaseResonancePercent * PHASE_WEIGHT +
                illuminationBalancePercent * ILLUMINATION_WEIGHT +
                biorhythmSyncPercent * BIORHYTHM_WEIGHT
            ).roundToInt().coerceIn(0, 100)

        return LunarCompatibilityResult(
            scorePercent = scorePercent,
            phaseResonancePercent = phaseResonancePercent,
            illuminationBalancePercent = illuminationBalancePercent,
            biorhythmSyncPercent = biorhythmSyncPercent,
            phaseAngleDeg = phaseAngleDeg,
            archetype = classifyArchetype(phaseAngleDeg),
            moonA = moonA,
            moonB = moonB,
        )
    }

    private fun classifyArchetype(phaseAngleDeg: Int): CompatibilityArchetype = when (phaseAngleDeg) {
        in 0..22 -> CompatibilityArchetype.CONJUNCTION
        in 75..104 -> CompatibilityArchetype.QUARTER_SPARK
        in 105..140 -> CompatibilityArchetype.HARMONIC_TRINE
        in 155..180 -> CompatibilityArchetype.COMPLEMENTARY_OPPOSITION
        else -> CompatibilityArchetype.CRESCENT_BRIDGE
    }
}
