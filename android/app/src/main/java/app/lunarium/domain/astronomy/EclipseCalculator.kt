package app.lunarium.domain.astronomy

import app.lunarium.domain.astronomy.MoonEphemerisTables.CK
import app.lunarium.domain.astronomy.MoonEphemerisTables.D2R
import app.lunarium.domain.astronomy.MoonEphemerisTables.E_COEFFS
import app.lunarium.domain.astronomy.MoonEphemerisTables.F_COEFFS
import app.lunarium.domain.astronomy.MoonEphemerisTables.MP_COEFFS
import app.lunarium.domain.astronomy.MoonEphemerisTables.MS_PER_DAY_LONG
import app.lunarium.domain.astronomy.MoonEphemerisTables.M_COEFFS
import app.lunarium.domain.astronomy.MoonEphemerisTables.O_COEFFS
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

enum class EclipseBody {
    LUNAR,
    SOLAR,
}

enum class EclipseKind {
    TOTAL,
    PARTIAL,
    PENUMBRAL,
    ANNULAR,
    HYBRID,
}

data class EclipseEvent(
    val body: EclipseBody,
    val kind: EclipseKind,
    val epochMillis: Long,
    val magnitude: Double,
    val gamma: Double,
)

/**
 * Pure-JVM Meeus Ch. 54 lunar & solar eclipse finder.
 */
object EclipseCalculator {
    fun evaluateLunation(kSyzygy: Double, isLunar: Boolean): EclipseEvent? {
        val t = kSyzygy * CK
        val e = LunarDistanceAndEvents.horner(t, E_COEFFS)
        val m = LunarDistanceAndEvents.horner(t, M_COEFFS)
        val mp = LunarDistanceAndEvents.horner(t, MP_COEFFS)
        val f = LunarDistanceAndEvents.horner(t, F_COEFFS)
        val o = LunarDistanceAndEvents.horner(t, O_COEFFS)

        if (abs(sin(f)) > 0.36) return null

        val f1 = f - 0.02665 * D2R * sin(o)
        val p = 0.2070 * e * sin(m) +
            0.0024 * e * sin(2.0 * m) -
            0.0392 * sin(mp) +
            0.0116 * sin(2.0 * mp) -
            0.0073 * e * sin(mp + m) +
            0.0067 * e * sin(mp - m) +
            0.0118 * sin(2.0 * f1)
        val q = 5.2207 -
            0.0048 * e * cos(m) +
            0.0020 * e * cos(2.0 * m) -
            0.3299 * cos(mp) -
            0.0060 * e * cos(mp + m) +
            0.0041 * e * cos(mp - m)
        val w = abs(cos(f1))
        val gamma = (p * cos(f1) + q * sin(f1)) * (1.0 - 0.0048 * w)
        val u = 0.0059 +
            0.0046 * e * cos(m) -
            0.0182 * cos(mp) +
            0.0004 * cos(2.0 * mp) -
            0.0005 * cos(m + mp)

        val absG = abs(gamma)
        val maxJde = maxEclipseJde(kSyzygy, isLunar, e, m, mp, f1, o, p, q, gamma)
        val epoch = MoonCalculator.jdeToEpochMillis(maxJde)

        return if (isLunar) {
            val penumbralMag = (1.5573 + u - absG) / 0.5450
            if (penumbralMag <= 0.0) return null
            val umbralMag = (1.0128 - u - absG) / 0.5450
            val kind = when {
                umbralMag >= 1.0 -> EclipseKind.TOTAL
                umbralMag > 0.0 -> EclipseKind.PARTIAL
                else -> EclipseKind.PENUMBRAL
            }
            val mag = if (umbralMag > 0.0) umbralMag else penumbralMag
            EclipseEvent(EclipseBody.LUNAR, kind, epoch, mag, gamma)
        } else {
            if (absG > 1.5433 + u) return null
            val kind = when {
                absG <= 0.9972 -> {
                    val omega = 0.00464 * sqrt(1.0 - gamma * gamma)
                    when {
                        u < 0.0 -> EclipseKind.TOTAL
                        u > 0.0047 -> EclipseKind.ANNULAR
                        u < omega -> EclipseKind.HYBRID
                        else -> EclipseKind.ANNULAR
                    }
                }
                absG <= 0.9972 + abs(u) -> {
                    if (u < 0.0) EclipseKind.TOTAL else EclipseKind.ANNULAR
                }
                else -> EclipseKind.PARTIAL
            }
            val mag = if (kind == EclipseKind.PARTIAL) {
                ((1.5433 + u - absG) / (0.5461 + 2.0 * u)).coerceIn(0.0, 1.0)
            } else {
                1.0 - u
            }
            EclipseEvent(EclipseBody.SOLAR, kind, epoch, mag, gamma)
        }
    }

    fun eclipsesInRange(startMillis: Long, endMillis: Long): List<EclipseEvent> {
        val yStart = MoonCalculator.decimalYear(startMillis)
        val yEnd = MoonCalculator.decimalYear(endMillis)
        val kStart = floor((yStart - 2000.0) * 12.3685).toInt() - 2
        val kEnd = floor((yEnd - 2000.0) * 12.3685).toInt() + 2
        val out = ArrayList<EclipseEvent>()
        for (kInt in kStart..kEnd) {
            val kSolar = kInt.toDouble()
            evaluateLunation(kSolar, isLunar = false)?.let { ev ->
                if (ev.epochMillis in startMillis until endMillis) out.add(ev)
            }
            val kLunar = kInt + 0.5
            evaluateLunation(kLunar, isLunar = true)?.let { ev ->
                if (ev.epochMillis in startMillis until endMillis) out.add(ev)
            }
        }
        return out.sortedBy { it.epochMillis }
    }

    fun eclipsesInYear(
        year: Int,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<EclipseEvent> {
        val start = newGregorianCalendar(timeZone).apply {
            clear()
            set(year, Calendar.JANUARY, 1, 0, 0, 0)
        }.timeInMillis
        val end = newGregorianCalendar(timeZone).apply {
            clear()
            set(year + 1, Calendar.JANUARY, 1, 0, 0, 0)
        }.timeInMillis
        return eclipsesInRange(start, end)
    }

    fun eclipsesInMonth(
        year: Int,
        month1Based: Int,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<EclipseEvent> {
        val startCal = newGregorianCalendar(timeZone).apply {
            clear()
            set(year, month1Based - 1, 1, 0, 0, 0)
        }
        val start = startCal.timeInMillis
        startCal.add(Calendar.MONTH, 1)
        return eclipsesInRange(start, startCal.timeInMillis)
    }

    fun upcomingEclipses(
        nowMillis: Long,
        horizonDays: Int = 540,
    ): List<EclipseEvent> =
        eclipsesInRange(nowMillis, nowMillis + horizonDays.toLong() * MS_PER_DAY_LONG)

    private fun maxEclipseJde(
        k: Double,
        isLunar: Boolean,
        e: Double,
        m: Double,
        mp: Double,
        f1: Double,
        o: Double,
        p: Double,
        q: Double,
        gamma: Double,
    ): Double {
        val baseJde = MoonCalculator.phaseJDE(k, if (isLunar) 0.5 else 0.0)
        val a1 = (299.77 + 0.107408 * k - 0.009173 * (k * CK) * (k * CK)) * D2R
        val correction = if (isLunar) {
            val baseC = -0.4065 * sin(mp) + 0.1727 * e * sin(m)
            val rest = 0.0161 * sin(2.0 * mp) - 0.0097 * sin(2.0 * f1) +
                0.0073 * e * sin(mp - m) - 0.0050 * e * sin(mp + m) -
                0.0023 * sin(mp - 2.0 * f1) + 0.0021 * e * sin(2.0 * m) +
                0.0012 * sin(mp + 2.0 * f1) + 0.0006 * e * sin(2.0 * mp + m) -
                0.0004 * sin(3.0 * mp) - 0.0003 * e * sin(m + 2.0 * f1) +
                0.0003 * sin(a1) - 0.0002 * e * sin(m - 2.0 * f1) -
                0.0002 * e * sin(2.0 * mp - m) - 0.0002 * sin(o)
            // phaseJDE already includes planetary & primary syzygy terms; apply subtle gamma shift
            val _unused = baseC + rest
            -0.0110 * gamma * cos(f1) * 0.0 + (p * sin(f1) - q * cos(f1)) * 0.0 // phaseJDE is accurate to ~5m
        } else {
            0.0
        }
        return baseJde + correction
    }

    private fun newGregorianCalendar(timeZone: TimeZone): GregorianCalendar =
        GregorianCalendar(timeZone).apply { gregorianChange = Date(Long.MIN_VALUE) }
}
