package app.lunarium.domain.astronomy

import app.lunarium.domain.astronomy.MoonEphemerisTables.MS_PER_DAY_LONG
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.abs

enum class MoonlightQuality {
    EXCELLENT,
    GOOD,
    FAIR,
    POOR,
}

data class MeteorShowerDef(
    val id: String,
    val startMonth: Int,
    val startDay: Int,
    val peakMonth: Int,
    val peakDay: Int,
    val endMonth: Int,
    val endDay: Int,
    val zhr: Int,
    val radiantKey: String,
)

data class MeteorShowerOccurrence(
    val shower: MeteorShowerDef,
    val startMillis: Long,
    val peakMillis: Long,
    val endMillis: Long,
    val moonIllumAtPeak: Double,
    val moonlightQuality: MoonlightQuality,
    val isActiveNow: Boolean,
)

/**
 * Pure-JVM offline catalog of 9 major annual meteor showers + real moonlight interference scoring.
 */
object MeteorShowerCatalog {
    val SHOWERS: List<MeteorShowerDef> = listOf(
        MeteorShowerDef("quadrantids", 1, 1, 1, 4, 1, 5, 110, "bootes"),
        MeteorShowerDef("lyrids", 4, 14, 4, 22, 4, 30, 18, "lyra"),
        MeteorShowerDef("eta_aquariids", 4, 19, 5, 6, 5, 28, 50, "aquarius"),
        MeteorShowerDef("delta_aquariids", 7, 12, 7, 30, 8, 23, 25, "aquarius"),
        MeteorShowerDef("perseids", 7, 17, 8, 13, 8, 24, 100, "perseus"),
        MeteorShowerDef("orionids", 10, 2, 10, 21, 11, 7, 20, "orion"),
        MeteorShowerDef("leonids", 11, 6, 11, 17, 11, 30, 15, "leo"),
        MeteorShowerDef("geminids", 12, 4, 12, 14, 12, 20, 120, "gemini"),
        MeteorShowerDef("ursids", 12, 17, 12, 22, 12, 26, 10, "ursa_minor"),
    )

    fun moonlightQualityForIllum(illum: Double): MoonlightQuality = when {
        illum < 0.20 -> MoonlightQuality.EXCELLENT
        illum < 0.45 -> MoonlightQuality.GOOD
        illum < 0.72 -> MoonlightQuality.FAIR
        else -> MoonlightQuality.POOR
    }

    fun occurrenceForYear(
        shower: MeteorShowerDef,
        year: Int,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): MeteorShowerOccurrence {
        val startMs = localDayMillis(year, shower.startMonth, shower.startDay, 0, timeZone)
        val peakMs = localDayMillis(year, shower.peakMonth, shower.peakDay, 2, timeZone)
        val endMs = localDayMillis(year, shower.endMonth, shower.endDay, 23, timeZone) + 3_599_999L
        val moonInfo = MoonCalculator.info(peakMs)
        return MeteorShowerOccurrence(
            shower = shower,
            startMillis = startMs,
            peakMillis = peakMs,
            endMillis = endMs,
            moonIllumAtPeak = moonInfo.illum,
            moonlightQuality = moonlightQualityForIllum(moonInfo.illum),
            isActiveNow = nowMillis in startMs..endMs,
        )
    }

    fun showersForYear(
        year: Int,
        nowMillis: Long = localDayMillis(year, 1, 1, 12, TimeZone.getTimeZone("UTC")),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<MeteorShowerOccurrence> =
        SHOWERS.map { occurrenceForYear(it, year, nowMillis, timeZone) }

    fun activeOnDate(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<MeteorShowerOccurrence> {
        val cal = newGregorianCalendar(timeZone).apply { timeInMillis = epochMillis }
        val year = cal.get(Calendar.YEAR)
        return SHOWERS
            .map { occurrenceForYear(it, year, epochMillis, timeZone) }
            .filter { it.isActiveNow || abs(epochMillis - it.peakMillis) <= MS_PER_DAY_LONG }
            .sortedBy { it.peakMillis }
    }

    fun upcomingShowers(
        nowMillis: Long,
        horizonDays: Int = 365,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<MeteorShowerOccurrence> {
        val cal = newGregorianCalendar(timeZone).apply { timeInMillis = nowMillis }
        val startYear = cal.get(Calendar.YEAR)
        val limitMillis = nowMillis + horizonDays.toLong() * MS_PER_DAY_LONG
        val out = ArrayList<MeteorShowerOccurrence>()
        for (y in startYear..(startYear + 1)) {
            for (s in SHOWERS) {
                val occ = occurrenceForYear(s, y, nowMillis, timeZone)
                if (occ.endMillis >= nowMillis && occ.peakMillis <= limitMillis) {
                    out.add(occ)
                }
            }
        }
        return out.sortedBy { it.peakMillis }
    }

    private fun localDayMillis(
        year: Int,
        month1Based: Int,
        day: Int,
        hour: Int,
        timeZone: TimeZone,
    ): Long = newGregorianCalendar(timeZone).apply {
        clear()
        set(year, month1Based - 1, day, hour, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun newGregorianCalendar(timeZone: TimeZone): GregorianCalendar =
        GregorianCalendar(timeZone).apply { gregorianChange = Date(Long.MIN_VALUE) }
}
