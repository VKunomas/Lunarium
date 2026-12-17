package app.lunarium.domain.astronomy

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class BiorhythmSnapshot(
    val daysLived: Int,
    val physical: Float,
    val emotional: Float,
    val intellectual: Float,
    val physicalPercent: Int,
    val emotionalPercent: Int,
    val intellectualPercent: Int,
    val averagePercent: Int,
    val physicalCurve: List<Float>,
    val emotionalCurve: List<Float>,
    val intellectualCurve: List<Float>,
    val geomagneticIndex: Int? = null,
)

/**
 * Pure-JVM classic 23/28/33-day biorhythm calculator and harmonic partner sync.
 */
object MyMoonBiorhythmMath {
    const val PHYSICAL_PERIOD = 23.0
    const val EMOTIONAL_PERIOD = 28.0
    const val INTELLECTUAL_PERIOD = 33.0
    const val MS_PER_DAY = 86_400_000.0

    fun compute(
        birthNoonMillis: Long,
        todayNoonMillis: Long,
        curveDays: Int = 15,
    ): BiorhythmSnapshot {
        val daysLived = dayDelta(birthNoonMillis, todayNoonMillis).coerceAtLeast(0)
        val physical = cycleValue(daysLived, PHYSICAL_PERIOD)
        val emotional = cycleValue(daysLived, EMOTIONAL_PERIOD)
        val intellectual = cycleValue(daysLived, INTELLECTUAL_PERIOD)

        val physicalPercent = toPercent(physical)
        val emotionalPercent = toPercent(emotional)
        val intellectualPercent = toPercent(intellectual)
        val averagePercent =
            ((physicalPercent + emotionalPercent + intellectualPercent) / 3.0)
                .roundToInt()
                .coerceIn(-100, 100)

        val safeCurveDays = curveDays.coerceAtLeast(0)
        val half = safeCurveDays / 2
        val physicalCurve = ArrayList<Float>(safeCurveDays)
        val emotionalCurve = ArrayList<Float>(safeCurveDays)
        val intellectualCurve = ArrayList<Float>(safeCurveDays)

        for (i in 0 until safeCurveDays) {
            val day = daysLived + (i - half)
            physicalCurve.add(cycleValue(day, PHYSICAL_PERIOD))
            emotionalCurve.add(cycleValue(day, EMOTIONAL_PERIOD))
            intellectualCurve.add(cycleValue(day, INTELLECTUAL_PERIOD))
        }

        return BiorhythmSnapshot(
            daysLived = daysLived,
            physical = physical,
            emotional = emotional,
            intellectual = intellectual,
            physicalPercent = physicalPercent,
            emotionalPercent = emotionalPercent,
            intellectualPercent = intellectualPercent,
            averagePercent = averagePercent,
            physicalCurve = physicalCurve,
            emotionalCurve = emotionalCurve,
            intellectualCurve = intellectualCurve,
            geomagneticIndex = null,
        )
    }

    fun syncPercent(
        birthNoonA: Long,
        birthNoonB: Long,
        todayNoonMillis: Long,
    ): Int {
        val daysA = dayDelta(birthNoonA, todayNoonMillis)
        val daysB = dayDelta(birthNoonB, todayNoonMillis)
        val deltaDays = (daysA - daysB).toDouble()

        val physicalSync = harmonicSync(deltaDays, PHYSICAL_PERIOD)
        val emotionalSync = harmonicSync(deltaDays, EMOTIONAL_PERIOD)
        val intellectualSync = harmonicSync(deltaDays, INTELLECTUAL_PERIOD)
        return ((physicalSync + emotionalSync + intellectualSync) / 3.0)
            .roundToInt()
            .coerceIn(0, 100)
    }

    private fun dayDelta(fromMillis: Long, toMillis: Long): Int =
        ((toMillis - fromMillis).toDouble() / MS_PER_DAY).roundToInt()

    private fun cycleValue(days: Int, period: Double): Float =
        sin(2.0 * PI * days.toDouble() / period).toFloat().coerceIn(-1f, 1f)

    private fun toPercent(value: Float): Int =
        (value * 100f).roundToInt().coerceIn(-100, 100)

    private fun harmonicSync(deltaDays: Double, period: Double): Double =
        (cos(2.0 * PI * deltaDays / period) + 1.0) * 50.0
}
