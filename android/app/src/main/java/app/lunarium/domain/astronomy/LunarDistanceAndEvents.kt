package app.lunarium.domain.astronomy

import app.lunarium.domain.astronomy.MoonEphemerisTables.D2R
import app.lunarium.domain.astronomy.MoonEphemerisTables.E_COEFFS
import app.lunarium.domain.astronomy.MoonEphemerisTables.ILLUM_D_COEFFS
import app.lunarium.domain.astronomy.MoonEphemerisTables.ILLUM_MP_COEFFS
import app.lunarium.domain.astronomy.MoonEphemerisTables.ILLUM_M_COEFFS
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

enum class MoonDistanceClass {
    NORMAL,
    SUPERMOON,
    MICROMOON,
}

data class MoonDistanceSnapshot(
    val distanceKm: Double,
    val angularDiameterArcmin: Double,
    val distanceClass: MoonDistanceClass,
)

data class MoonEclipticPos(
    val lambdaDeg: Double,
    val betaDeg: Double,
    val distanceKm: Double,
)

/**
 * Pure-JVM Meeus Ch. 47 Earth–Moon distance, angular diameter, Supermoon/Micromoon, and Blue Moon logic.
 */
object LunarDistanceAndEvents {
    const val SUPERMOON_MAX_KM = 360_000.0
    const val MICROMOON_MIN_KM = 405_000.0
    private const val MOON_MEAN_RADIUS_KM = 1737.4
    private const val J2000_JDE = 2451545.0
    private const val DAYS_PER_CENTURY = 36525.0

    private val F_DEG_COEFFS = doubleArrayOf(
        93.2720950, 483202.0175233, -0.0036539, -1.0 / 3526000.0, 1.0 / 863310000.0,
    )
    private val LP_DEG_COEFFS = doubleArrayOf(
        218.3164477, 481267.88123421, -0.0015786, 1.0 / 538841.0, -1.0 / 65194000.0,
    )

    // Meeus Table 47.A dominant terms: (d, m, mp, f, sigmaR_meters)
    private val R_TERMS = arrayOf(
        doubleArrayOf(0.0, 0.0, 1.0, 0.0, -20905355.0),
        doubleArrayOf(2.0, 0.0, -1.0, 0.0, -3699111.0),
        doubleArrayOf(2.0, 0.0, 0.0, 0.0, -2955968.0),
        doubleArrayOf(0.0, 0.0, 2.0, 0.0, -569925.0),
        doubleArrayOf(0.0, 1.0, 0.0, 0.0, 48888.0),
        doubleArrayOf(0.0, 0.0, 0.0, 2.0, -3149.0),
        doubleArrayOf(2.0, 0.0, -2.0, 0.0, 246158.0),
        doubleArrayOf(2.0, -1.0, -1.0, 0.0, -152138.0),
        doubleArrayOf(2.0, 0.0, 1.0, 0.0, -170733.0),
        doubleArrayOf(2.0, -1.0, 0.0, 0.0, -204586.0),
        doubleArrayOf(0.0, 1.0, -1.0, 0.0, -129620.0),
        doubleArrayOf(1.0, 0.0, 0.0, 0.0, 108743.0),
        doubleArrayOf(0.0, 1.0, 1.0, 0.0, 104755.0),
        doubleArrayOf(2.0, 0.0, 0.0, -2.0, 10321.0),
        doubleArrayOf(0.0, 0.0, 1.0, -2.0, 79661.0),
        doubleArrayOf(4.0, 0.0, -1.0, 0.0, -34782.0),
        doubleArrayOf(0.0, 0.0, 3.0, 0.0, -23210.0),
        doubleArrayOf(4.0, 0.0, -2.0, 0.0, -21636.0),
        doubleArrayOf(2.0, 1.0, -1.0, 0.0, 24208.0),
        doubleArrayOf(2.0, 1.0, 0.0, 0.0, 30824.0),
        doubleArrayOf(1.0, 0.0, -1.0, 0.0, -8379.0),
        doubleArrayOf(1.0, 1.0, 0.0, 0.0, -16675.0),
        doubleArrayOf(2.0, -1.0, 1.0, 0.0, -12831.0),
        doubleArrayOf(2.0, 0.0, 2.0, 0.0, -10445.0),
        doubleArrayOf(4.0, 0.0, 0.0, 0.0, -11650.0),
        doubleArrayOf(2.0, 0.0, -3.0, 0.0, 14403.0),
        doubleArrayOf(0.0, 1.0, -2.0, 0.0, -7003.0),
        doubleArrayOf(2.0, 0.0, -1.0, 2.0, 10056.0),
        doubleArrayOf(2.0, -1.0, -2.0, 0.0, 6322.0),
        doubleArrayOf(1.0, 0.0, 1.0, 0.0, -9884.0),
        doubleArrayOf(2.0, -2.0, 0.0, 0.0, 5751.0),
        doubleArrayOf(0.0, 1.0, 2.0, 0.0, -4950.0),
        doubleArrayOf(2.0, -2.0, -1.0, 0.0, 4130.0),
        doubleArrayOf(2.0, 0.0, 1.0, -2.0, -3958.0),
        doubleArrayOf(4.0, -1.0, -1.0, 0.0, 3258.0),
        doubleArrayOf(0.0, 0.0, 2.0, -2.0, 2616.0),
    )

    // Dominant longitude terms (Meeus Table 47.A, units of 1e-6 deg)
    private val L_TERMS = arrayOf(
        doubleArrayOf(0.0, 0.0, 1.0, 0.0, 6288774.0),
        doubleArrayOf(2.0, 0.0, -1.0, 0.0, 1274027.0),
        doubleArrayOf(2.0, 0.0, 0.0, 0.0, 658314.0),
        doubleArrayOf(0.0, 0.0, 2.0, 0.0, 213618.0),
        doubleArrayOf(0.0, 1.0, 0.0, 0.0, -185116.0),
        doubleArrayOf(0.0, 0.0, 0.0, 2.0, -114332.0),
        doubleArrayOf(2.0, 0.0, -2.0, 0.0, 58793.0),
        doubleArrayOf(2.0, -1.0, -1.0, 0.0, 57066.0),
        doubleArrayOf(2.0, 0.0, 1.0, 0.0, 53322.0),
        doubleArrayOf(2.0, -1.0, 0.0, 0.0, 45758.0),
        doubleArrayOf(0.0, 1.0, -1.0, 0.0, -40923.0),
        doubleArrayOf(1.0, 0.0, 0.0, 0.0, -34720.0),
        doubleArrayOf(0.0, 1.0, 1.0, 0.0, -30383.0),
        doubleArrayOf(2.0, 0.0, 0.0, -2.0, 15327.0),
        doubleArrayOf(0.0, 0.0, 1.0, 2.0, -12528.0),
        doubleArrayOf(0.0, 0.0, 1.0, -2.0, 10980.0),
        doubleArrayOf(4.0, 0.0, -1.0, 0.0, 10675.0),
        doubleArrayOf(0.0, 0.0, 3.0, 0.0, 10034.0),
    )

    // Dominant latitude terms (Meeus Table 47.B, units of 1e-6 deg)
    private val B_TERMS = arrayOf(
        doubleArrayOf(0.0, 0.0, 0.0, 1.0, 5128122.0),
        doubleArrayOf(0.0, 0.0, 1.0, 1.0, 280602.0),
        doubleArrayOf(0.0, 0.0, 1.0, -1.0, 277693.0),
        doubleArrayOf(2.0, 0.0, 0.0, -1.0, 173237.0),
        doubleArrayOf(2.0, 0.0, -1.0, 1.0, 55413.0),
        doubleArrayOf(2.0, 0.0, -1.0, -1.0, 46271.0),
        doubleArrayOf(2.0, 0.0, 0.0, 1.0, 32573.0),
        doubleArrayOf(0.0, 0.0, 2.0, 1.0, 17198.0),
        doubleArrayOf(2.0, 0.0, 1.0, -1.0, 9266.0),
        doubleArrayOf(0.0, 0.0, 2.0, -1.0, 8822.0),
    )

    fun distanceKm(epochMillis: Long): Double = eclipticPosition(epochMillis).distanceKm

    fun angularDiameterArcmin(distanceKm: Double): Double {
        val ratio = (MOON_MEAN_RADIUS_KM / distanceKm).coerceIn(-1.0, 1.0)
        return 2.0 * asin(ratio) * (180.0 / PI) * 60.0
    }

    fun classifyDistance(distanceKm: Double): MoonDistanceClass = when {
        distanceKm <= SUPERMOON_MAX_KM -> MoonDistanceClass.SUPERMOON
        distanceKm >= MICROMOON_MIN_KM -> MoonDistanceClass.MICROMOON
        else -> MoonDistanceClass.NORMAL
    }

    fun snapshot(epochMillis: Long): MoonDistanceSnapshot {
        val dist = distanceKm(epochMillis)
        return MoonDistanceSnapshot(
            distanceKm = dist,
            angularDiameterArcmin = angularDiameterArcmin(dist),
            distanceClass = classifyDistance(dist),
        )
    }

    fun eclipticPosition(epochMillis: Long): MoonEclipticPos =
        eclipticPositionJde(MoonCalculator.epochMillisToJde(epochMillis))

    fun eclipticPositionJde(jde: Double): MoonEclipticPos {
        val t = (jde - J2000_JDE) / DAYS_PER_CENTURY
        val lp = normalizeDeg(horner(t, LP_DEG_COEFFS))
        val d = normalizeDeg(horner(t, ILLUM_D_COEFFS)) * D2R
        val m = normalizeDeg(horner(t, ILLUM_M_COEFFS)) * D2R
        val mp = normalizeDeg(horner(t, ILLUM_MP_COEFFS)) * D2R
        val f = normalizeDeg(horner(t, F_DEG_COEFFS)) * D2R
        val e = horner(t, E_COEFFS)
        val e2 = e * e

        val a1 = normalizeDeg(119.75 + 131.849 * t) * D2R
        val a2 = normalizeDeg(53.09 + 479264.290 * t) * D2R
        val a3 = normalizeDeg(313.45 + 481266.484 * t) * D2R

        var sumR = 0.0
        for (term in R_TERMS) {
            val eMul = eFactor(term[1], e, e2)
            sumR += term[4] * eMul * cos(term[0] * d + term[1] * m + term[2] * mp + term[3] * f)
        }
        var sumL = 3958.0 * sin(a1) + 1962.0 * sin(lp * D2R - f) + 318.0 * sin(a2)
        for (term in L_TERMS) {
            val eMul = eFactor(term[1], e, e2)
            sumL += term[4] * eMul * sin(term[0] * d + term[1] * m + term[2] * mp + term[3] * f)
        }
        var sumB = -2235.0 * sin(lp * D2R) + 382.0 * sin(a3) + 175.0 * sin(a1 - f) +
            175.0 * sin(a1 + f) + 127.0 * sin(lp * D2R - mp) - 115.0 * sin(lp * D2R + mp)
        for (term in B_TERMS) {
            val eMul = eFactor(term[1], e, e2)
            sumB += term[4] * eMul * sin(term[0] * d + term[1] * m + term[2] * mp + term[3] * f)
        }
        return MoonEclipticPos(
            lambdaDeg = normalizeDeg(lp + sumL / 1_000_000.0),
            betaDeg = sumB / 1_000_000.0,
            distanceKm = 385_000.56 + sumR / 1000.0,
        )
    }

    fun blueMoonInMonth(
        year: Int,
        month1Based: Int,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): QuarterMark? {
        val fullMarks = MoonCalculator.quarterMarksForMonth(year, month1Based, timeZone)
            .filter { it.quarter == MoonQuarter.FULL }
        return if (fullMarks.size >= 2) fullMarks[1] else null
    }

    fun isCalendarBlueMoon(
        fullMoonMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
        val cal = newGregorianCalendar(timeZone).apply { timeInMillis = fullMoonMillis }
        val blue = blueMoonInMonth(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, timeZone)
            ?: return false
        return abs(blue.epochMillis - fullMoonMillis) < 3_600_000L
    }

    fun fullMoonNameIndex(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Int = newGregorianCalendar(timeZone).apply { timeInMillis = epochMillis }.get(Calendar.MONTH)

    internal fun normalizeDeg(deg: Double): Double {
        val r = deg % 360.0
        return if (r < 0.0) r + 360.0 else r
    }

    internal fun horner(t: Double, c: DoubleArray): Double {
        var r = 0.0
        for (i in c.indices.reversed()) r = r * t + c[i]
        return r
    }

    private fun eFactor(mMul: Double, e: Double, e2: Double): Double = when (abs(mMul).toInt()) {
        1 -> e
        2 -> e2
        else -> 1.0
    }

    private fun newGregorianCalendar(timeZone: TimeZone): GregorianCalendar =
        GregorianCalendar(timeZone).apply { gregorianChange = Date(Long.MIN_VALUE) }
}
