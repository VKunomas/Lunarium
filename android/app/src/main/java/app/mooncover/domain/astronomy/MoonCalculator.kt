package app.mooncover.domain.astronomy

import app.mooncover.domain.astronomy.MoonEphemerisTables.AC
import app.mooncover.domain.astronomy.MoonEphemerisTables.CK
import app.mooncover.domain.astronomy.MoonEphemerisTables.D2R
import app.mooncover.domain.astronomy.MoonEphemerisTables.E_COEFFS
import app.mooncover.domain.astronomy.MoonEphemerisTables.FC
import app.mooncover.domain.astronomy.MoonEphemerisTables.F_COEFFS
import app.mooncover.domain.astronomy.MoonEphemerisTables.ILLUM_D_COEFFS
import app.mooncover.domain.astronomy.MoonEphemerisTables.ILLUM_MP_COEFFS
import app.mooncover.domain.astronomy.MoonEphemerisTables.ILLUM_M_COEFFS
import app.mooncover.domain.astronomy.MoonEphemerisTables.JDE_COEFFS
import app.mooncover.domain.astronomy.MoonEphemerisTables.MP_COEFFS
import app.mooncover.domain.astronomy.MoonEphemerisTables.MS_PER_DAY
import app.mooncover.domain.astronomy.MoonEphemerisTables.MS_PER_DAY_LONG
import app.mooncover.domain.astronomy.MoonEphemerisTables.M_COEFFS
import app.mooncover.domain.astronomy.MoonEphemerisTables.NC
import app.mooncover.domain.astronomy.MoonEphemerisTables.O_COEFFS
import app.mooncover.domain.astronomy.MoonEphemerisTables.UNIX_EPOCH_JDE
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin

/**
 * Pure-Kotlin port of `mooncalc.js` (Jean Meeus ch. 48 & 49) and `calendar.js` quarter marks.
 */
object MoonCalculator {
    private val UTC_TIME_ZONE: TimeZone = TimeZone.getTimeZone("UTC")

    private fun snap(y: Double, q: Double): Double {
        val k = (y - 2000.0) * 12.3685
        return floor(k - q + 0.5) + q
    }

    private fun horner(t: Double, c: DoubleArray): Double {
        var r = 0.0
        for (i in c.indices.reversed()) {
            r = r * t + c[i]
        }
        return r
    }

    /**
     * Computes Julian Ephemeris Day (JDE) for lunation [k] and quarter [q]
     * (`0.0` new, `0.25` first, `0.5` full, `0.75` last).
     */
    fun phaseJDE(k: Double, q: Double): Double {
        val t = k * CK
        val t2 = t * t
        val jde = horner(t, JDE_COEFFS)
        val e = horner(t, E_COEFFS)
        val m = horner(t, M_COEFFS)
        val mp = horner(t, MP_COEFFS)
        val f = horner(t, F_COEFFS)
        val o = horner(t, O_COEFFS)

        var c: Double
        if (q == 0.0 || q == 0.5) {
            val coeffs = if (q == 0.0) NC else FC
            c = coeffs[0] * sin(mp) + coeffs[1] * sin(m) * e + coeffs[2] * sin(2.0 * mp) +
                coeffs[3] * sin(2.0 * f) + coeffs[4] * sin(mp - m) * e + coeffs[5] * sin(mp + m) * e +
                coeffs[6] * sin(2.0 * m) * e * e + coeffs[7] * sin(mp - 2.0 * f) +
                coeffs[8] * sin(mp + 2.0 * f) + coeffs[9] * sin(2.0 * mp + m) * e +
                coeffs[10] * sin(3.0 * mp) + coeffs[11] * sin(m + 2.0 * f) * e +
                coeffs[12] * sin(m - 2.0 * f) * e + coeffs[13] * sin(2.0 * mp - m) * e +
                coeffs[14] * sin(o) + coeffs[15] * sin(mp + 2.0 * m) +
                coeffs[16] * sin(2.0 * (mp - f)) + coeffs[17] * sin(3.0 * m) +
                coeffs[18] * sin(mp + m - 2.0 * f) + coeffs[19] * sin(2.0 * (mp + f)) +
                coeffs[20] * sin(mp + m + 2.0 * f) + coeffs[21] * sin(mp - m + 2.0 * f) +
                coeffs[22] * sin(mp - m - 2.0 * f) + coeffs[23] * sin(3.0 * mp + m) +
                coeffs[24] * sin(4.0 * mp)
        } else {
            c = -0.62801 * sin(mp) + 0.17172 * sin(m) * e - 0.01183 * sin(mp + m) * e +
                0.00862 * sin(2.0 * mp) + 0.00804 * sin(2.0 * f) + 0.00454 * sin(mp - m) * e +
                0.00204 * sin(2.0 * m) * e * e - 0.0018 * sin(mp - 2.0 * f) -
                0.0007 * sin(mp + 2.0 * f) - 0.0004 * sin(3.0 * mp) -
                0.00034 * sin(2.0 * mp - m) * e + 0.00032 * sin(m + 2.0 * f) * e +
                0.00032 * sin(m - 2.0 * f) * e - 0.00028 * sin(mp + 2.0 * m) * e * e +
                0.00027 * sin(2.0 * mp + m) * e - 0.00017 * sin(o) -
                0.00005 * sin(mp - m - 2.0 * f) + 0.00004 * sin(2.0 * mp + 2.0 * f) -
                0.00004 * sin(mp + m + 2.0 * f) + 0.00004 * sin(mp - 2.0 * m) +
                0.00003 * sin(mp + m - 2.0 * f) + 0.00003 * sin(3.0 * m) +
                0.00002 * sin(2.0 * mp - 2.0 * f) + 0.00002 * sin(mp - m + 2.0 * f) -
                0.00002 * sin(3.0 * mp + m)
            val w = 0.00306 - 0.00038 * e * cos(m) + 0.00026 * cos(mp) -
                0.00002 * (cos(mp - m) - cos(mp + m) - cos(2.0 * f))
            c += if (q == 0.25) w else -w
        }

        val planetaryAngles = doubleArrayOf(
            299.70 + 0.107408 * k - 0.009173 * t2, 251.88 + 0.016321 * k,
            251.83 + 26.651886 * k, 349.42 + 36.412478 * k, 84.66 + 18.206239 * k,
            141.74 + 53.303771 * k, 207.17 + 2.453732 * k, 154.84 + 7.30686 * k,
            34.52 + 27.261239 * k, 207.19 + 0.121824 * k, 291.34 + 1.844379 * k,
            161.72 + 24.198154 * k, 239.56 + 25.513099 * k, 331.55 + 3.592518 * k,
        )
        for (i in 0 until 14) {
            c += AC[i] * sin(planetaryAngles[i] * D2R)
        }
        return jde + c
    }

    fun jdeToEpochMillis(jde: Double): Long = ((jde - UNIX_EPOCH_JDE) * MS_PER_DAY).roundToLong()

    fun epochMillisToJde(epochMillis: Long): Double = epochMillis.toDouble() / MS_PER_DAY + UNIX_EPOCH_JDE

    /**
     * Approximate decimal year computed from UTC date components, matching `mooncalc.js`.
     */
    fun decimalYear(epochMillis: Long): Double {
        val cal = newGregorianCalendar(UTC_TIME_ZONE)
        cal.timeInMillis = epochMillis
        val year = cal.get(Calendar.YEAR)
        val month0 = cal.get(Calendar.MONTH)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return year + (month0 + day / 31.0) / 12.0
    }

    fun phaseNear(epochMillis: Long, quarterIndex: Int): Long {
        val q = quarterIndex / 4.0
        val y = decimalYear(epochMillis)
        val k0 = snap(y, q)
        var best = Double.NaN
        val target = epochMillisToJde(epochMillis)
        for (dk in -2..2) {
            val k = k0 + dk
            val jde = phaseJDE(k, q)
            if (best.isNaN() || abs(jde - target) < abs(best - target)) {
                best = jde
            }
        }
        return jdeToEpochMillis(best)
    }

    fun phaseNear(epochMillis: Long, quarter: MoonQuarter): Long =
        phaseNear(epochMillis, quarter.index)

    fun nextPhase(epochMillis: Long, quarterIndex: Int, inclusive: Boolean = false): Long? {
        val q = quarterIndex / 4.0
        val k0 = floor(snap(decimalYear(epochMillis), q)) + q
        for (dk in -3..4) {
            val t = jdeToEpochMillis(phaseJDE(k0 + dk, q))
            if (if (inclusive) t >= epochMillis else t > epochMillis) return t
        }
        return null
    }

    fun nextPhase(epochMillis: Long, quarter: MoonQuarter, inclusive: Boolean = false): Long? =
        nextPhase(epochMillis, quarter.index, inclusive)

    fun prevNewMoon(epochMillis: Long): Long? {
        val k0 = floor(snap(decimalYear(epochMillis), 0.0))
        var best: Long? = null
        for (dk in -3..3) {
            val t = jdeToEpochMillis(phaseJDE(k0 + dk, 0.0))
            if (t <= epochMillis && (best == null || t > best)) {
                best = t
            }
        }
        return best
    }

    /**
     * Illuminated fraction via Meeus ch. 48 formula (48.4) phase angle.
     */
    fun illumFraction(epochMillis: Long): Double {
        val jde = epochMillisToJde(epochMillis)
        val t = (jde - 2451545.0) / 36525.0
        val d = horner(t, ILLUM_D_COEFFS) * D2R
        val m = horner(t, ILLUM_M_COEFFS) * D2R
        val mp = horner(t, ILLUM_MP_COEFFS) * D2R
        val twoPi = 2.0 * PI
        val dNorm = ((d % twoPi) + twoPi) % twoPi
        val i = PI - dNorm -
            6.289 * D2R * sin(mp) +
            2.1 * D2R * sin(m) -
            1.274 * D2R * sin(2.0 * d - mp) -
            0.658 * D2R * sin(2.0 * d) -
            0.214 * D2R * sin(2.0 * mp) -
            0.11 * D2R * sin(d)
        return (1.0 + cos(i)) / 2.0
    }

    fun info(epochMillis: Long): MoonInfo {
        val prevNew = prevNewMoon(epochMillis)
            ?: error("Unable to find previous new moon for $epochMillis")
        val nextNew = nextPhase(prevNew, 0, inclusive = false)
            ?: error("Unable to find next new moon for $epochMillis")
        val p = (epochMillis - prevNew).toDouble() / (nextNew - prevNew).toDouble()
        val illum = illumFraction(epochMillis)
        val age = (epochMillis - prevNew).toDouble() / MS_PER_DAY
        val idx = when {
            p < 0.0339 || p >= 0.9661 -> 0
            p < 0.2161 -> 1
            p < 0.2839 -> 2
            p < 0.4661 -> 3
            p < 0.5339 -> 4
            p < 0.7161 -> 5
            p < 0.7839 -> 6
            else -> 7
        }
        val nextFull = nextPhase(epochMillis, 2, inclusive = true)
            ?: error("Unable to find next full moon for $epochMillis")
        return MoonInfo(
            phase = p,
            illum = illum,
            age = age,
            nameIndex = idx,
            phaseName = MoonPhaseName.fromIndex(idx),
            waxing = p < 0.5,
            prevNewMillis = prevNew,
            nextNewMillis = nextNew,
            nextFullMillis = nextFull,
        )
    }

    /**
     * Computes primary lunar quarter marks falling within `[monthStart, monthEnd)` in [timeZone],
     * scanning from `monthStart - 2 days` and stepping `+60_000 ms`, keyed by local Y-M-D as in `calendar.js`.
     */
    fun quarterMarksForMonth(
        year: Int,
        month1Based: Int,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<QuarterMark> {
        require(month1Based in 1..12) { "month1Based must be 1..12, got $month1Based" }
        val startCal = newGregorianCalendar(timeZone).apply {
            clear()
            set(year, month1Based - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMillis = startCal.timeInMillis
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        val endMillis = endCal.timeInMillis

        val marks = LinkedHashMap<String, QuarterMark>()
        val evCal = newGregorianCalendar(timeZone)
        for (quarter in MoonQuarter.entries) {
            var cursorMillis = startMillis - 2L * MS_PER_DAY_LONG
            for (i in 0 until 3) {
                val evMillis = nextPhase(cursorMillis, quarter.index, inclusive = true) ?: break
                if (evMillis >= endMillis) break
                if (evMillis >= startMillis) {
                    evCal.timeInMillis = evMillis
                    val evYear = evCal.get(Calendar.YEAR)
                    val evMonth = evCal.get(Calendar.MONTH) + 1
                    val evDay = evCal.get(Calendar.DAY_OF_MONTH)
                    marks["$evYear-$evMonth-$evDay"] = QuarterMark(
                        quarter = quarter,
                        epochMillis = evMillis,
                        year = evYear,
                        month = evMonth,
                        day = evDay,
                    )
                }
                cursorMillis = evMillis + 60_000L
            }
        }
        return marks.values.sortedBy { it.epochMillis }
    }

    private fun newGregorianCalendar(timeZone: TimeZone): GregorianCalendar =
        GregorianCalendar(timeZone).apply {
            gregorianChange = Date(Long.MIN_VALUE)
        }
}
