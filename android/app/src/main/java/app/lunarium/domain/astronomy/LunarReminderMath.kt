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
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

enum class LunarReminderCategory {
    FULL_MOON,
    NEW_MOON,
    LUNAR_ECLIPSE,
    LUNAR_RETURN,
    DAILY_PERSONAL,
    DAILY_IMPULSE_SECOND,
}

data class LunarReminderConfig(
    val fullMoonEnabled: Boolean = false,
    val newMoonEnabled: Boolean = false,
    val eclipseEnabled: Boolean = false,
    val leadHours: Int = 0,
    val lastFiredEventKey: String? = null,
    val customEclipseEpochsMillis: List<Long> = emptyList(),
    val lunarReturnEnabled: Boolean = false,
    val dailyPersonalEnabled: Boolean = false,
    val dailyPersonalHour: Int = 9,
    val dailySecondImpulseEnabled: Boolean = false,
    val dailySecondImpulseHour: Int = 18,
    val birthNoonMillis: Long? = null,
    val pureAstronomy: Boolean = false,
    val utcOffsetMillis: Long = 0L,
) {
    val anyEnabled: Boolean
        get() = fullMoonEnabled ||
            newMoonEnabled ||
            eclipseEnabled ||
            (lunarReturnEnabled && birthNoonMillis != null) ||
            (dailyPersonalEnabled && birthNoonMillis != null) ||
            (dailySecondImpulseEnabled && birthNoonMillis != null)

    val normalizedLeadHours: Int
        get() = clampLeadHours(leadHours)

    companion object {
        const val MAX_LEAD_HOURS = 720
        val PRESET_LEAD_HOURS = listOf(0, 12, 24)

        fun clampLeadHours(hours: Int): Int = hours.coerceIn(0, MAX_LEAD_HOURS)
    }
}

data class ScheduledLunarReminder(
    val category: LunarReminderCategory,
    val eventKey: String,
    val eventEpochMillis: Long,
    val triggerAtMillis: Long,
    val leadHours: Int,
)

/**
 * Pure-JVM offline lunar reminder and Meeus Ch. 54 lunar eclipse scheduler (API 24+ compatible).
 */
object LunarReminderMath {
    private const val MS_PER_HOUR = 3_600_000L
    private const val SYZYGY_MATCH_TOLERANCE_MS = 12L * MS_PER_HOUR

    fun eventKey(category: LunarReminderCategory, eventEpochMillis: Long): String =
        "${category.name}:$eventEpochMillis"

    /**
     * Evaluates Jean Meeus Ch. 54 lunar eclipse criterion at Full Moon lunation [kFull] (ending in `.5`).
     * Returns `true` when penumbral magnitude `(1.5573 + u - |gamma|) / 0.5450 > 0`.
     */
    fun isLunarEclipseAtFullK(kFull: Double): Boolean {
        val t = kFull * CK
        val e = horner(t, E_COEFFS)
        val m = horner(t, M_COEFFS)
        val mp = horner(t, MP_COEFFS)
        val f = horner(t, F_COEFFS)
        val o = horner(t, O_COEFFS)

        if (abs(sin(f)) > 0.36) return false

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
        return (1.5573 + u - abs(gamma)) > 0.0
    }

    /**
     * Checks whether the Full Moon nearest [fullMoonEpochMillis] is a lunar eclipse.
     */
    fun isLunarEclipseNearFull(fullMoonEpochMillis: Long): Boolean {
        val y = MoonCalculator.decimalYear(fullMoonEpochMillis)
        val kApprox = (y - 2000.0) * 12.3685
        val kBase = floor(kApprox - 0.5) + 0.5
        val targetJde = MoonCalculator.epochMillisToJde(fullMoonEpochMillis)
        var bestK = kBase
        var bestDiff = Double.MAX_VALUE
        for (dk in -2..2) {
            val k = kBase + dk
            val diff = abs(MoonCalculator.phaseJDE(k, 0.5) - targetJde)
            if (diff < bestDiff) {
                bestDiff = diff
                bestK = k
            }
        }
        return isLunarEclipseAtFullK(bestK)
    }

    fun nextReminder(
        nowMillis: Long,
        config: LunarReminderConfig,
        horizonLunations: Int = 18,
    ): ScheduledLunarReminder? {
        if (!config.anyEnabled) return null
        val leadHours = config.normalizedLeadHours
        val leadMs = leadHours.toLong() * MS_PER_HOUR
        val effectiveHorizon = if (leadHours > 24) maxOf(horizonLunations, 3) else horizonLunations
        val candidates = ArrayList<ScheduledLunarReminder>()

        val y = MoonCalculator.decimalYear(nowMillis)
        val kStart = floor((y - 2000.0) * 12.3685) - 1.0

        if (config.newMoonEnabled) {
            for (step in 0..effectiveHorizon) {
                val epoch = MoonCalculator.jdeToEpochMillis(MoonCalculator.phaseJDE(kStart + step, 0.0))
                buildCandidate(LunarReminderCategory.NEW_MOON, epoch, nowMillis, leadHours, leadMs, config.lastFiredEventKey)
                    ?.let { candidates.add(it) }
            }
        }

        if (config.fullMoonEnabled || config.eclipseEnabled) {
            val matchedCustom = HashSet<Long>()
            for (step in 0..effectiveHorizon) {
                val kFull = kStart + step + 0.5
                val epoch = MoonCalculator.jdeToEpochMillis(MoonCalculator.phaseJDE(kFull, 0.5))
                val customMatch = config.customEclipseEpochsMillis.firstOrNull {
                    abs(it - epoch) <= SYZYGY_MATCH_TOLERANCE_MS
                }
                if (customMatch != null) matchedCustom.add(customMatch)
                val isEclipse = config.eclipseEnabled && (customMatch != null || isLunarEclipseAtFullK(kFull))
                val category = when {
                    isEclipse -> LunarReminderCategory.LUNAR_ECLIPSE
                    config.fullMoonEnabled -> LunarReminderCategory.FULL_MOON
                    else -> null
                } ?: continue
                val eventEpoch = customMatch ?: epoch
                if (isSyzygyAlreadyFired(config.lastFiredEventKey, epoch, eventEpoch)) continue
                buildCandidate(category, eventEpoch, nowMillis, leadHours, leadMs, config.lastFiredEventKey)
                    ?.let { candidates.add(it) }
            }
            if (config.eclipseEnabled) {
                for (customEpoch in config.customEclipseEpochsMillis) {
                    if (customEpoch in matchedCustom) continue
                    buildCandidate(
                        LunarReminderCategory.LUNAR_ECLIPSE,
                        customEpoch,
                        nowMillis,
                        leadHours,
                        leadMs,
                        config.lastFiredEventKey,
                    )?.let { candidates.add(it) }
                }
            }
        }

        val birthNoon = config.birthNoonMillis
        if (config.lunarReturnEnabled && birthNoon != null) {
            val birthPhase = MoonCalculator.info(birthNoon).phase
            val firstReturn = MyMoonInsightsMath.findNextPhaseMatchMillis(birthPhase, nowMillis)
            val candidate = buildCandidate(
                LunarReminderCategory.LUNAR_RETURN, firstReturn, nowMillis, leadHours, leadMs, config.lastFiredEventKey,
            ) ?: buildCandidate(
                LunarReminderCategory.LUNAR_RETURN,
                MyMoonInsightsMath.findNextPhaseMatchMillis(birthPhase, firstReturn + 1L),
                nowMillis, leadHours, leadMs, config.lastFiredEventKey,
            )
            candidate?.let { candidates.add(it) }
        }

        if (config.dailyPersonalEnabled && birthNoon != null) {
            candidates.add(
                scheduleDailySlot(
                    category = LunarReminderCategory.DAILY_PERSONAL,
                    hour = config.dailyPersonalHour,
                    keyPrefix = "daily_personal",
                    nowMillis = nowMillis,
                    utcOffsetMillis = config.utcOffsetMillis,
                    lastFiredEventKey = config.lastFiredEventKey,
                ),
            )
        }

        if (config.dailySecondImpulseEnabled && birthNoon != null) {
            candidates.add(
                scheduleDailySlot(
                    category = LunarReminderCategory.DAILY_IMPULSE_SECOND,
                    hour = config.dailySecondImpulseHour,
                    keyPrefix = "daily_impulse_2",
                    nowMillis = nowMillis,
                    utcOffsetMillis = config.utcOffsetMillis,
                    lastFiredEventKey = config.lastFiredEventKey,
                ),
            )
        }

        return candidates.minWithOrNull(
            compareBy<ScheduledLunarReminder> { it.triggerAtMillis }.thenBy { it.eventEpochMillis },
        )
    }

    private fun scheduleDailySlot(
        category: LunarReminderCategory,
        hour: Int,
        keyPrefix: String,
        nowMillis: Long,
        utcOffsetMillis: Long,
        lastFiredEventKey: String?,
    ): ScheduledLunarReminder {
        var target = nextLocalHourMillis(nowMillis, hour.coerceIn(0, 23), utcOffsetMillis)
        var key = "${keyPrefix}_${localYmd(target, utcOffsetMillis)}"
        if (lastFiredEventKey == key) {
            target += MS_PER_DAY_LONG
            key = "${keyPrefix}_${localYmd(target, utcOffsetMillis)}"
        }
        return ScheduledLunarReminder(
            category = category,
            eventKey = key,
            eventEpochMillis = target,
            triggerAtMillis = target,
            leadHours = 0,
        )
    }

    private fun localYmd(epochMillis: Long, utcOffsetMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochMillis + utcOffsetMillis
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    private fun nextLocalHourMillis(nowMillis: Long, hour: Int, utcOffsetMillis: Long): Long {
        val localNow = nowMillis + utcOffsetMillis
        val localDay = floorDiv(localNow, MS_PER_DAY_LONG)
        val todayTargetUtc = localDay * MS_PER_DAY_LONG + hour.toLong() * MS_PER_HOUR - utcOffsetMillis
        return if (todayTargetUtc > nowMillis) todayTargetUtc else todayTargetUtc + MS_PER_DAY_LONG
    }

    private fun floorDiv(a: Long, b: Long): Long {
        var q = a / b
        if ((a xor b) < 0L && q * b != a) q -= 1L
        return q
    }

    private fun isSyzygyAlreadyFired(lastKey: String?, syzygyEpoch: Long, eventEpoch: Long): Boolean {
        if (lastKey == null) return false
        return lastKey == eventKey(LunarReminderCategory.FULL_MOON, syzygyEpoch) ||
            lastKey == eventKey(LunarReminderCategory.LUNAR_ECLIPSE, syzygyEpoch) ||
            lastKey == eventKey(LunarReminderCategory.LUNAR_ECLIPSE, eventEpoch)
    }

    private fun buildCandidate(
        category: LunarReminderCategory,
        eventEpochMillis: Long,
        nowMillis: Long,
        leadHours: Int,
        leadMs: Long,
        lastFiredEventKey: String?,
    ): ScheduledLunarReminder? {
        if (eventEpochMillis < nowMillis - MS_PER_DAY_LONG && eventEpochMillis < nowMillis) return null
        if (nowMillis > eventEpochMillis) return null
        val key = eventKey(category, eventEpochMillis)
        if (lastFiredEventKey == key) return null
        val idealTrigger = eventEpochMillis - leadMs
        val triggerAt = if (idealTrigger >= nowMillis) idealTrigger else nowMillis
        return ScheduledLunarReminder(
            category = category,
            eventKey = key,
            eventEpochMillis = eventEpochMillis,
            triggerAtMillis = triggerAt,
            leadHours = leadHours,
        )
    }

    private fun horner(t: Double, c: DoubleArray): Double {
        var r = 0.0
        for (i in c.indices.reversed()) {
            r = r * t + c[i]
        }
        return r
    }
}
