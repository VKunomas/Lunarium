package app.lunarium.domain.astronomy

import app.lunarium.domain.astronomy.MoonEphemerisTables.D2R
import app.lunarium.domain.astronomy.MoonEphemerisTables.MS_PER_DAY_LONG
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class SkyPlanet {
    MERCURY,
    VENUS,
    MARS,
    JUPITER,
    SATURN,
}

enum class SkyDirectionHint {
    EVENING_WEST,
    NIGHT_HIGH,
    PREDAWN_EAST,
    NEAR_SUN_HARD,
}

data class PlanetConjunctionEvent(
    val planet: SkyPlanet,
    val epochMillis: Long,
    val separationDeg: Double,
    val solarElongationDeg: Double,
    val directionHint: SkyDirectionHint,
)

private class OrbitalElements(
    val a0: Double, val da: Double,
    val e0: Double, val de: Double,
    val i0: Double, val di: Double,
    val l0: Double, val dl: Double,
    val wBar0: Double, val dwBar: Double,
    val o0: Double, val dO: Double,
)

/**
 * Pure-JVM Standish Keplerian planetary positions + Moon–planet conjunction finder.
 */
object PlanetaryConjunctionMath {
    const val DEFAULT_MAX_SEPARATION_DEG = 7.0
    private const val STEP_MS = 6L * 3_600_000L
    private const val J2000_JDE = 2451545.0
    private const val DAYS_PER_CENTURY = 36525.0

    private val EARTH = OrbitalElements(
        1.00000261, 0.00000562, 0.01671123, -0.00004392, -0.00001531, -0.01294668,
        100.46457166, 35999.37244981, 102.93768193, 0.32327364, 0.0, 0.0,
    )

    private val PLANETS: Map<SkyPlanet, OrbitalElements> = mapOf(
        SkyPlanet.MERCURY to OrbitalElements(
            0.38709927, 0.00000037, 0.20563593, 0.00001906, 7.00497902, -0.00594749,
            252.25032350, 149472.67411175, 77.45779628, 0.16047689, 48.33076593, -0.12534081,
        ),
        SkyPlanet.VENUS to OrbitalElements(
            0.72333566, 0.00000390, 0.00677672, -0.00004107, 3.39467605, -0.00078890,
            181.97909950, 58517.81538729, 131.60246718, 0.00268329, 76.67984255, -0.27769418,
        ),
        SkyPlanet.MARS to OrbitalElements(
            1.52371034, 0.00001847, 0.09339410, 0.00007882, 1.84969142, -0.00813131,
            -4.55343205, 19140.30268499, -23.94362959, 0.44441088, 49.55953891, -0.29257343,
        ),
        SkyPlanet.JUPITER to OrbitalElements(
            5.20288700, -0.00011607, 0.04838624, -0.00013253, 1.30439695, -0.00183714,
            34.39644051, 3034.74612775, 14.72847983, 0.21252668, 100.47390909, 0.20469106,
        ),
        SkyPlanet.SATURN to OrbitalElements(
            9.53667594, -0.00125060, 0.05386179, -0.00050991, 2.48599187, 0.00193609,
            49.95424423, 1222.49362201, 92.59887831, -0.41897216, 113.66242448, -0.28867794,
        ),
    )

    fun planetGeocentricEcliptic(planet: SkyPlanet, epochMillis: Long): Pair<Double, Double> {
        val jde = MoonCalculator.epochMillisToJde(epochMillis)
        val t = (jde - J2000_JDE) / DAYS_PER_CENTURY
        val earthXyz = heliocentricXyz(EARTH, t)
        val planetXyz = heliocentricXyz(PLANETS.getValue(planet), t)
        val gx = planetXyz[0] - earthXyz[0]
        val gy = planetXyz[1] - earthXyz[1]
        val gz = planetXyz[2] - earthXyz[2]
        val lambda = LunarDistanceAndEvents.normalizeDeg(atan2(gy, gx) / D2R)
        val beta = atan2(gz, sqrt(gx * gx + gy * gy)) / D2R
        return lambda to beta
    }

    fun sunGeocentricLongitudeDeg(epochMillis: Long): Double {
        val jde = MoonCalculator.epochMillisToJde(epochMillis)
        val t = (jde - J2000_JDE) / DAYS_PER_CENTURY
        val e = heliocentricXyz(EARTH, t)
        return LunarDistanceAndEvents.normalizeDeg(atan2(-e[1], -e[0]) / D2R)
    }

    fun angularSeparationDeg(planet: SkyPlanet, epochMillis: Long): Double {
        val moon = LunarDistanceAndEvents.eclipticPosition(epochMillis)
        val (pLon, pLat) = planetGeocentricEcliptic(planet, epochMillis)
        val b1 = moon.betaDeg * D2R
        val b2 = pLat * D2R
        val dL = (moon.lambdaDeg - pLon) * D2R
        val cosSep = (sin(b1) * sin(b2) + cos(b1) * cos(b2) * cos(dL)).coerceIn(-1.0, 1.0)
        return acos(cosSep) / D2R
    }

    fun directionHintForElongation(signedElongationDeg: Double): SkyDirectionHint {
        val absE = abs(signedElongationDeg)
        return when {
            absE < 18.0 -> SkyDirectionHint.NEAR_SUN_HARD
            absE > 105.0 -> SkyDirectionHint.NIGHT_HIGH
            signedElongationDeg > 0.0 -> SkyDirectionHint.EVENING_WEST
            else -> SkyDirectionHint.PREDAWN_EAST
        }
    }

    fun findConjunctions(
        startMillis: Long,
        endMillis: Long,
        maxSeparationDeg: Double = DEFAULT_MAX_SEPARATION_DEG,
    ): List<PlanetConjunctionEvent> {
        if (endMillis <= startMillis) return emptyList()
        val results = ArrayList<PlanetConjunctionEvent>()
        for (planet in SkyPlanet.entries) {
            var tPrev = startMillis
            var sPrev = angularSeparationDeg(planet, tPrev)
            var tCur = startMillis + STEP_MS
            var sCur = angularSeparationDeg(planet, tCur)
            while (tCur + STEP_MS <= endMillis) {
                val tNext = tCur + STEP_MS
                val sNext = angularSeparationDeg(planet, tNext)
                if (sCur <= sPrev && sCur <= sNext && sCur <= maxSeparationDeg + 2.5) {
                    val minT = refineMinTime(planet, tPrev, tNext)
                    val minSep = angularSeparationDeg(planet, minT)
                    if (minSep <= maxSeparationDeg && minT in startMillis..endMillis) {
                        val (pLon, _) = planetGeocentricEcliptic(planet, minT)
                        val sunLon = sunGeocentricLongitudeDeg(minT)
                        val elong = wrapSigned180(pLon - sunLon)
                        results.add(
                            PlanetConjunctionEvent(
                                planet = planet,
                                epochMillis = minT,
                                separationDeg = minSep,
                                solarElongationDeg = elong,
                                directionHint = directionHintForElongation(elong),
                            ),
                        )
                    }
                }
                tPrev = tCur
                sPrev = sCur
                tCur = tNext
                sCur = sNext
            }
        }
        return results.sortedBy { it.epochMillis }
    }

    fun upcomingConjunctions(
        nowMillis: Long,
        horizonDays: Int = 90,
        maxSeparationDeg: Double = DEFAULT_MAX_SEPARATION_DEG,
    ): List<PlanetConjunctionEvent> =
        findConjunctions(nowMillis, nowMillis + horizonDays.toLong() * MS_PER_DAY_LONG, maxSeparationDeg)

    private fun refineMinTime(planet: SkyPlanet, leftMs: Long, rightMs: Long): Long {
        var lo = leftMs.toDouble()
        var hi = rightMs.toDouble()
        val phi = 0.38196601125
        for (iter in 0 until 20) {
            val m1 = lo + (hi - lo) * phi
            val m2 = hi - (hi - lo) * phi
            if (angularSeparationDeg(planet, m1.toLong()) < angularSeparationDeg(planet, m2.toLong())) {
                hi = m2
            } else {
                lo = m1
            }
        }
        return ((lo + hi) * 0.5).toLong()
    }

    private fun heliocentricXyz(el: OrbitalElements, t: Double): DoubleArray {
        val a = el.a0 + el.da * t
        val e = el.e0 + el.de * t
        val i = (el.i0 + el.di * t) * D2R
        val l = el.l0 + el.dl * t
        val wBar = el.wBar0 + el.dwBar * t
        val o = (el.o0 + el.dO * t) * D2R
        val w = (wBar - (el.o0 + el.dO * t)) * D2R
        val m = wrapSigned180(l - wBar) * D2R

        var ecc = m + e * sin(m)
        for (iter in 0 until 6) {
            val dm = m - (ecc - e * sin(ecc))
            ecc += dm / (1.0 - e * cos(ecc))
        }

        val xp = a * (cos(ecc) - e)
        val yp = a * sqrt(1.0 - e * e) * sin(ecc)

        val cosW = cos(w)
        val sinW = sin(w)
        val cosO = cos(o)
        val sinO = sin(o)
        val cosI = cos(i)
        val sinI = sin(i)

        val x = (cosW * cosO - sinW * sinO * cosI) * xp + (-sinW * cosO - cosW * sinO * cosI) * yp
        val y = (cosW * sinO + sinW * cosO * cosI) * xp + (-sinW * sinO + cosW * cosO * cosI) * yp
        val z = (sinW * sinI) * xp + (cosW * sinI) * yp
        return doubleArrayOf(x, y, z)
    }

    private fun wrapSigned180(deg: Double): Double {
        var r = (deg + 180.0) % 360.0
        if (r < 0.0) r += 360.0
        return r - 180.0
    }
}
