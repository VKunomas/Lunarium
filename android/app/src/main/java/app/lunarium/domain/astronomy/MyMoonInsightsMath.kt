package app.lunarium.domain.astronomy

import app.lunarium.domain.astronomy.MoonEphemerisTables.MS_PER_DAY
import app.lunarium.domain.astronomy.MoonEphemerisTables.SYN
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class MyMoonInsights(
    val birthNoonMillis: Long,
    val nowMillis: Long,
    val nextLunarBirthdayMillis: Long,
    val daysUntilLunarBirthday: Double,
    val lunarCyclesLived: Double,
    val phaseSimilarityPercent: Int,
    val illuminationDiffPercent: Int,
)

/**
 * Pure-JVM personal lunar insights: next Lunar Birthday, cycles lived, and phase similarity.
 */
object MyMoonInsightsMath {
    fun compute(
        birthNoonMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ): MyMoonInsights {
        val birthInfo = MoonCalculator.info(birthNoonMillis)
        val nowInfo = MoonCalculator.info(nowMillis)
        val nextBirthday = findNextPhaseMatchMillis(birthInfo.phase, nowMillis)
        val daysUntil = ((nextBirthday - nowMillis).toDouble() / MS_PER_DAY).coerceAtLeast(0.0)
        val cyclesLived = if (nowMillis >= birthNoonMillis) {
            (nowMillis - birthNoonMillis).toDouble() / MS_PER_DAY / SYN
        } else {
            0.0
        }

        val rawDiff = abs(nowInfo.phase - birthInfo.phase)
        val circularDist = min(rawDiff, 1.0 - rawDiff)
        val similarity = ((1.0 - 2.0 * circularDist) * 100.0).roundToInt().coerceIn(0, 100)
        val illumDiff = ((nowInfo.illum - birthInfo.illum) * 100.0).roundToInt()

        return MyMoonInsights(
            birthNoonMillis = birthNoonMillis,
            nowMillis = nowMillis,
            nextLunarBirthdayMillis = nextBirthday,
            daysUntilLunarBirthday = daysUntil,
            lunarCyclesLived = cyclesLived,
            phaseSimilarityPercent = similarity,
            illuminationDiffPercent = illumDiff,
        )
    }

    fun findNextPhaseMatchMillis(targetPhase: Double, afterMillis: Long): Long {
        val normTarget = ((targetPhase % 1.0) + 1.0) % 1.0
        val y = MoonCalculator.decimalYear(afterMillis)
        val kStart = floor((y - 2000.0) * 12.3685) - 2.0

        for (step in 0..5) {
            val k = kStart + step
            val newK = MoonCalculator.jdeToEpochMillis(MoonCalculator.phaseJDE(k, 0.0))
            val newNext = MoonCalculator.jdeToEpochMillis(MoonCalculator.phaseJDE(k + 1.0, 0.0))
            val span = (newNext - newK).coerceAtLeast(1L)
            var candidate = newK + (span.toDouble() * normTarget).roundToLong()
            if (normTarget > 0.0 && candidate >= newNext) {
                candidate = newNext - 1L
            }
            if (candidate > afterMillis) {
                return candidate
            }
        }
        error("Unable to find next lunar phase match after $afterMillis")
    }
}
