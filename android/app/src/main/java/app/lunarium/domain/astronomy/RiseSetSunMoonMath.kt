package app.lunarium.domain.astronomy

import app.lunarium.domain.astronomy.MoonEphemerisTables.D2R
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

data class TimeWindow(
    val startMillis: Long,
    val endMillis: Long,
)

data class SunMoonDaySchedule(
    val sunriseMillis: Long?,
    val sunsetMillis: Long?,
    val moonriseMillis: Long?,
    val moonsetMillis: Long?,
    val morningBlueHour: TimeWindow?,
    val morningGoldenHour: TimeWindow?,
    val eveningGoldenHour: TimeWindow?,
    val eveningBlueHour: TimeWindow?,
)

/**
 * Pure-JVM iterative Sun/Moon rise/set and Golden/Blue Hour solver (Meeus Ch. 12, 15, 25, 47).
 */
object RiseSetSunMoonMath {
    private const val SUN_HORIZON_DEG = -0.8333
    private const val MOON_HORIZON_DEG = 0.125
    private const val GOLDEN_LOW_DEG = -4.0
    private const val GOLDEN_HIGH_DEG = 6.0
    private const val BLUE_LOW_DEG = -6.0
    private const val SAMPLE_STEP_MS = 12L * 60_000L
    private const val J2000_JDE = 2451545.0
    private const val DAYS_PER_CENTURY = 36525.0

    fun computeDaySchedule(
        latDeg: Double,
        lonDeg: Double,
        dateMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): SunMoonDaySchedule {
        val startCal = newGregorianCalendar(timeZone).apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayStart = startCal.timeInMillis
        startCal.add(Calendar.DAY_OF_MONTH, 1)
        val dayEnd = startCal.timeInMillis

        val sunRise = findCrossing(dayStart, dayEnd, SUN_HORIZON_DEG, rising = true) { sunAltitudeDeg(latDeg, lonDeg, it) }
        val sunSet = findCrossing(dayStart, dayEnd, SUN_HORIZON_DEG, rising = false) { sunAltitudeDeg(latDeg, lonDeg, it) }
        val moonRise = findCrossing(dayStart, dayEnd, MOON_HORIZON_DEG, rising = true) { moonAltitudeDeg(latDeg, lonDeg, it) }
        val moonSet = findCrossing(dayStart, dayEnd, MOON_HORIZON_DEG, rising = false) { moonAltitudeDeg(latDeg, lonDeg, it) }

        val mBlueStart = findCrossing(dayStart, dayEnd, BLUE_LOW_DEG, rising = true) { sunAltitudeDeg(latDeg, lonDeg, it) }
        val mGoldenStart = findCrossing(dayStart, dayEnd, GOLDEN_LOW_DEG, rising = true) { sunAltitudeDeg(latDeg, lonDeg, it) }
        val mGoldenEnd = findCrossing(dayStart, dayEnd, GOLDEN_HIGH_DEG, rising = true) { sunAltitudeDeg(latDeg, lonDeg, it) }

        val eGoldenStart = findCrossing(dayStart, dayEnd, GOLDEN_HIGH_DEG, rising = false) { sunAltitudeDeg(latDeg, lonDeg, it) }
        val eGoldenEnd = findCrossing(dayStart, dayEnd, GOLDEN_LOW_DEG, rising = false) { sunAltitudeDeg(latDeg, lonDeg, it) }
        val eBlueEnd = findCrossing(dayStart, dayEnd, BLUE_LOW_DEG, rising = false) { sunAltitudeDeg(latDeg, lonDeg, it) }

        return SunMoonDaySchedule(
            sunriseMillis = sunRise,
            sunsetMillis = sunSet,
            moonriseMillis = moonRise,
            moonsetMillis = moonSet,
            morningBlueHour = pairWindow(mBlueStart, mGoldenStart),
            morningGoldenHour = pairWindow(mGoldenStart, mGoldenEnd),
            eveningGoldenHour = pairWindow(eGoldenStart, eGoldenEnd),
            eveningBlueHour = pairWindow(eGoldenEnd, eBlueEnd),
        )
    }

    fun sunAltitudeDeg(latDeg: Double, lonDeg: Double, epochMillis: Long): Double {
        val jde = MoonCalculator.epochMillisToJde(epochMillis)
        val t = (jde - J2000_JDE) / DAYS_PER_CENTURY
        val l0 = 280.46646 + 36000.76983 * t + 0.0003032 * t * t
        val m = (357.52911 + 35999.05029 * t - 0.0001537 * t * t) * D2R
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(m) +
            (0.019993 - 0.000101 * t) * sin(2.0 * m) +
            0.000289 * sin(3.0 * m)
        val sunLon = LunarDistanceAndEvents.normalizeDeg(l0 + c)
        return eclipticToAltitudeDeg(sunLon, 0.0, jde, latDeg, lonDeg)
    }

    fun moonAltitudeDeg(latDeg: Double, lonDeg: Double, epochMillis: Long): Double {
        val jde = MoonCalculator.epochMillisToJde(epochMillis)
        val pos = LunarDistanceAndEvents.eclipticPositionJde(jde)
        return eclipticToAltitudeDeg(pos.lambdaDeg, pos.betaDeg, jde, latDeg, lonDeg)
    }

    private fun eclipticToAltitudeDeg(
        lambdaDeg: Double,
        betaDeg: Double,
        jde: Double,
        latDeg: Double,
        lonDeg: Double,
    ): Double {
        val t = (jde - J2000_JDE) / DAYS_PER_CENTURY
        val eps = (23.439291 - 0.013004 * t) * D2R
        val lam = lambdaDeg * D2R
        val bet = betaDeg * D2R

        val sinDec = (sin(bet) * cos(eps) + cos(bet) * sin(eps) * sin(lam)).coerceIn(-1.0, 1.0)
        val dec = asin(sinDec)
        val ra = atan2(sin(lam) * cos(eps) - tan(bet) * sin(eps), cos(lam)) / D2R

        val d = jde - J2000_JDE
        val gmst = 280.46061837 + 360.98564736629 * d + 0.000387933 * t * t - (t * t * t) / 38710000.0
        val hourAngle = LunarDistanceAndEvents.normalizeDeg(gmst + lonDeg - ra) * D2R
        val lat = latDeg * D2R
        val sinAlt = (sin(lat) * sin(dec) + cos(lat) * cos(dec) * cos(hourAngle)).coerceIn(-1.0, 1.0)
        return asin(sinAlt) / D2R
    }

    private fun findCrossing(
        startMillis: Long,
        endMillis: Long,
        targetAltDeg: Double,
        rising: Boolean,
        altFn: (Long) -> Double,
    ): Long? {
        var t0 = startMillis
        var a0 = altFn(t0) - targetAltDeg
        while (t0 < endMillis) {
            val t1 = minOf(endMillis, t0 + SAMPLE_STEP_MS)
            val a1 = altFn(t1) - targetAltDeg
            val crossed = if (rising) a0 <= 0.0 && a1 > 0.0 else a0 >= 0.0 && a1 < 0.0
            if (crossed) {
                var lo = t0
                var hi = t1
                var alo = a0
                for (iter in 0 until 14) {
                    val mid = (lo + hi) ushr 1
                    val amid = altFn(mid) - targetAltDeg
                    val sameSide = if (rising) (alo <= 0.0 && amid <= 0.0) else (alo >= 0.0 && amid >= 0.0)
                    if (sameSide) {
                        lo = mid
                        alo = amid
                    } else {
                        hi = mid
                    }
                }
                return (lo + hi) ushr 1
            }
            t0 = t1
            a0 = a1
        }
        return null
    }

    private fun pairWindow(start: Long?, end: Long?): TimeWindow? =
        if (start != null && end != null && end > start) TimeWindow(start, end) else null

    private fun newGregorianCalendar(timeZone: TimeZone): GregorianCalendar =
        GregorianCalendar(timeZone).apply { gregorianChange = Date(Long.MIN_VALUE) }
}
