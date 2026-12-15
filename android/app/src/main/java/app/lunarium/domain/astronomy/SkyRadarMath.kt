package app.lunarium.domain.astronomy

import app.lunarium.domain.astronomy.MoonEphemerisTables.MS_PER_DAY_LONG
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.abs

enum class SkyEventKind {
    LUNAR_ECLIPSE,
    SOLAR_ECLIPSE,
    SUPERMOON,
    MICROMOON,
    BLUE_MOON,
    METEOR_SHOWER,
    PLANET_CONJUNCTION,
    FULL_MOON,
    NEW_MOON,
}

data class SkyEvent(
    val id: String,
    val kind: SkyEventKind,
    val epochMillis: Long,
    val priority: Int,
    val detailKey: String = "",
    val valueNumber: Double = 0.0,
    val extraTag: String = "",
)

/**
 * Pure-JVM Sky Radar aggregator combining eclipses, super/micromoons, Blue Moons,
 * meteor showers, planetary conjunctions, and primary lunar syzygies.
 */
object SkyRadarMath {
    private const val DAY_WINDOW_MS = MS_PER_DAY_LONG

    fun upcomingEvents(
        nowMillis: Long,
        horizonDays: Int = 90,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<SkyEvent> {
        val endMillis = nowMillis + horizonDays.toLong() * MS_PER_DAY_LONG
        val events = ArrayList<SkyEvent>()

        val eclipses = EclipseCalculator.upcomingEclipses(nowMillis, horizonDays)
        for (e in eclipses) {
            val kind = if (e.body == EclipseBody.LUNAR) SkyEventKind.LUNAR_ECLIPSE else SkyEventKind.SOLAR_ECLIPSE
            val prio = when (e.kind) {
                EclipseKind.TOTAL, EclipseKind.ANNULAR, EclipseKind.HYBRID -> 100
                EclipseKind.PARTIAL -> 92
                EclipseKind.PENUMBRAL -> 78
            }
            events.add(
                SkyEvent(
                    id = "eclipse:${e.body.name}:${e.epochMillis}",
                    kind = kind,
                    epochMillis = e.epochMillis,
                    priority = prio,
                    detailKey = e.kind.name,
                    valueNumber = e.magnitude,
                ),
            )
        }

        for (s in MeteorShowerCatalog.upcomingShowers(nowMillis, horizonDays, timeZone)) {
            val prio = when {
                s.shower.zhr >= 80 && s.moonlightQuality == MoonlightQuality.EXCELLENT -> 88
                s.shower.zhr >= 80 -> 76
                s.moonlightQuality == MoonlightQuality.EXCELLENT -> 68
                else -> 56
            }
            events.add(
                SkyEvent(
                    id = "meteor:${s.shower.id}:${s.peakMillis}",
                    kind = SkyEventKind.METEOR_SHOWER,
                    epochMillis = s.peakMillis,
                    priority = prio,
                    detailKey = s.shower.id,
                    valueNumber = s.shower.zhr.toDouble(),
                    extraTag = s.moonlightQuality.name,
                ),
            )
        }

        for (c in PlanetaryConjunctionMath.upcomingConjunctions(nowMillis, horizonDays)) {
            val prio = when {
                c.directionHint == SkyDirectionHint.NEAR_SUN_HARD -> 40
                c.separationDeg <= 2.5 -> 84
                c.separationDeg <= 4.5 -> 72
                else -> 62
            }
            events.add(
                SkyEvent(
                    id = "conj:${c.planet.name}:${c.epochMillis}",
                    kind = SkyEventKind.PLANET_CONJUNCTION,
                    epochMillis = c.epochMillis,
                    priority = prio,
                    detailKey = c.planet.name,
                    valueNumber = c.separationDeg,
                    extraTag = c.directionHint.name,
                ),
            )
        }

        addLunarSyzygies(nowMillis, endMillis, timeZone, eclipses, events)
        return events.sortedWith(compareBy<SkyEvent> { it.epochMillis }.thenByDescending { it.priority })
    }

    fun topHighlight(
        nowMillis: Long,
        horizonDays: Int = 90,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): SkyEvent? {
        val all = upcomingEvents(nowMillis, horizonDays, timeZone)
        if (all.isEmpty()) return null
        return all.maxByOrNull { ev ->
            val daysAway = ((ev.epochMillis - nowMillis).coerceAtLeast(0L).toDouble() / MS_PER_DAY_LONG.toDouble())
            val urgencyBonus = when {
                daysAway <= 3.0 -> 10.0
                daysAway <= 10.0 -> 6.0
                daysAway <= 21.0 -> 3.0
                else -> 0.0
            }
            val decay = (daysAway * 0.15).coerceAtMost(15.0)
            ev.priority + urgencyBonus - decay
        }
    }

    private fun addLunarSyzygies(
        nowMillis: Long,
        endMillis: Long,
        timeZone: TimeZone,
        eclipses: List<EclipseEvent>,
        events: MutableList<SkyEvent>,
    ) {
        val cal = GregorianCalendar(timeZone).apply {
            gregorianChange = Date(Long.MIN_VALUE)
            timeInMillis = nowMillis
        }
        val endCal = GregorianCalendar(timeZone).apply {
            gregorianChange = Date(Long.MIN_VALUE)
            timeInMillis = endMillis
        }
        var y = cal.get(Calendar.YEAR)
        var m = cal.get(Calendar.MONTH) + 1
        val endYm = endCal.get(Calendar.YEAR) * 12 + endCal.get(Calendar.MONTH)
        while (y * 12 + (m - 1) <= endYm) {
            val marks = MoonCalculator.quarterMarksForMonth(y, m, timeZone)
            val fullMarks = marks.filter { it.quarter == MoonQuarter.FULL }
            for ((idx, mark) in fullMarks.withIndex()) {
                if (mark.epochMillis !in nowMillis..endMillis) continue
                val hasLunarEclipse = eclipses.any {
                    it.body == EclipseBody.LUNAR && abs(it.epochMillis - mark.epochMillis) <= DAY_WINDOW_MS
                }
                val snap = LunarDistanceAndEvents.snapshot(mark.epochMillis)
                val isBlue = idx >= 1
                if (isBlue) {
                    events.add(
                        SkyEvent(
                            id = "blue_moon:${mark.epochMillis}",
                            kind = SkyEventKind.BLUE_MOON,
                            epochMillis = mark.epochMillis,
                            priority = 86,
                            valueNumber = snap.distanceKm,
                        ),
                    )
                } else if (snap.distanceClass == MoonDistanceClass.SUPERMOON) {
                    events.add(
                        SkyEvent(
                            id = "supermoon:${mark.epochMillis}",
                            kind = SkyEventKind.SUPERMOON,
                            epochMillis = mark.epochMillis,
                            priority = 82,
                            valueNumber = snap.distanceKm,
                        ),
                    )
                } else if (snap.distanceClass == MoonDistanceClass.MICROMOON) {
                    events.add(
                        SkyEvent(
                            id = "micromoon:${mark.epochMillis}",
                            kind = SkyEventKind.MICROMOON,
                            epochMillis = mark.epochMillis,
                            priority = 64,
                            valueNumber = snap.distanceKm,
                        ),
                    )
                } else if (!hasLunarEclipse) {
                    events.add(
                        SkyEvent(
                            id = "full:${mark.epochMillis}",
                            kind = SkyEventKind.FULL_MOON,
                            epochMillis = mark.epochMillis,
                            priority = 50,
                            valueNumber = snap.distanceKm,
                        ),
                    )
                }
            }
            for (mark in marks) {
                if (mark.quarter == MoonQuarter.NEW && mark.epochMillis in nowMillis..endMillis) {
                    val hasSolarEclipse = eclipses.any {
                        it.body == EclipseBody.SOLAR && abs(it.epochMillis - mark.epochMillis) <= DAY_WINDOW_MS
                    }
                    if (!hasSolarEclipse) {
                        events.add(
                            SkyEvent(
                                id = "new:${mark.epochMillis}",
                                kind = SkyEventKind.NEW_MOON,
                                epochMillis = mark.epochMillis,
                                priority = 42,
                            ),
                        )
                    }
                }
            }
            if (m == 12) { y++; m = 1 } else m++
        }
    }
}
