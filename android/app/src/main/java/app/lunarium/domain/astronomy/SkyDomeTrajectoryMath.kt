package app.lunarium.domain.astronomy

import kotlin.math.abs
import kotlin.math.hypot

data class TrajectoryPoint(
    val dtMillis: Long,
    val altDeg: Double,
    val azDeg: Double,
    val sx: Double,
    val sy: Double,
)

data class BodyTrajectory(
    val runs: List<List<TrajectoryPoint>>,
    val centerPoint: TrajectoryPoint?,
)

/**
 * Computes honest rise-to-set diurnal trajectories around [epochMillis] for the Moon and visible
 * bright planets so each visible path passes strictly through the body center at dt = 0.
 */
object SkyDomeTrajectoryMath {
    private const val STEP_MS = 10L * 60_000L
    private const val MAX_HALF_STEPS = 114 // up to 19h each way to capture rise/set
    private const val CIRCUMPOLAR_HALF_STEPS = 54 // +-9h open arc if body never sets
    private const val MAX_JUMP_NORM = 1.25

    fun moonTrajectory(
        epochMillis: Long,
        latDeg: Double = SkyDomeMath.DEFAULT_SKY_LAT_DEG,
        lonDeg: Double = SkyDomeMath.DEFAULT_SKY_LON_DEG,
        viewAzDeg: Double = 180.0,
        viewAltDeg: Double = 46.0,
        fovDeg: Double = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG,
    ): BodyTrajectory {
        val projector = SkyDomeMath.atlasProjector(viewAzDeg, viewAltDeg, fovDeg)
        return sweepBodyTrajectory(epochMillis, latDeg, lonDeg, projector) { _, jde, lstDeg ->
            val ecl = LunarDistanceAndEvents.eclipticPositionJde(jde)
            SkyDomeMath.eclipticToHorizontal(ecl.lambdaDeg, ecl.betaDeg, jde, latDeg, lstDeg)
        }
    }

    fun planetTrajectory(
        planet: SkyPlanet,
        epochMillis: Long,
        latDeg: Double = SkyDomeMath.DEFAULT_SKY_LAT_DEG,
        lonDeg: Double = SkyDomeMath.DEFAULT_SKY_LON_DEG,
        viewAzDeg: Double = 180.0,
        viewAltDeg: Double = 46.0,
        fovDeg: Double = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG,
    ): BodyTrajectory {
        val projector = SkyDomeMath.atlasProjector(viewAzDeg, viewAltDeg, fovDeg)
        return sweepBodyTrajectory(epochMillis, latDeg, lonDeg, projector) { t, jde, lstDeg ->
            val (lambdaDeg, betaDeg) = PlanetaryConjunctionMath.planetGeocentricEcliptic(planet, t)
            SkyDomeMath.eclipticToHorizontal(lambdaDeg, betaDeg, jde, latDeg, lstDeg)
        }
    }

    fun visiblePlanetTrajectories(
        epochMillis: Long,
        latDeg: Double,
        lonDeg: Double,
        viewAzDeg: Double,
        viewAltDeg: Double,
        fovDeg: Double,
        visiblePlanets: List<SkyAtlasPlanet>,
    ): List<Pair<SkyPlanet, BodyTrajectory>> {
        if (visiblePlanets.isEmpty()) return emptyList()
        val projector = SkyDomeMath.atlasProjector(viewAzDeg, viewAltDeg, fovDeg)
        return visiblePlanets.map { vp ->
            vp.planet to sweepBodyTrajectory(epochMillis, latDeg, lonDeg, projector) { t, jde, lstDeg ->
                val (lambdaDeg, betaDeg) = PlanetaryConjunctionMath.planetGeocentricEcliptic(vp.planet, t)
                SkyDomeMath.eclipticToHorizontal(lambdaDeg, betaDeg, jde, latDeg, lstDeg)
            }
        }
    }

    private inline fun sweepBodyTrajectory(
        epochMillis: Long,
        latDeg: Double,
        lonDeg: Double,
        projector: (Double, Double) -> Pair<Double, Double>?,
        horizontalAt: (t: Long, jde: Double, lstDeg: Double) -> HorizontalCoord,
    ): BodyTrajectory {
        val jde0 = MoonCalculator.epochMillisToJde(epochMillis)
        val lst0 = SkyDomeMath.localSiderealDeg(epochMillis, lonDeg)
        val h0 = horizontalAt(epochMillis, jde0, lst0)
        val centerPoint = projector(h0.altDeg, h0.azDeg)?.let { (sx, sy) ->
            TrajectoryPoint(0L, h0.altDeg, h0.azDeg, sx, sy)
        }
        if (h0.altDeg < 0.0) return BodyTrajectory(emptyList(), centerPoint)

        val (back, hitRise) = sweepDirection(-1, epochMillis, lonDeg, h0, projector, horizontalAt)
        val (fwd, hitSet) = sweepDirection(+1, epochMillis, lonDeg, h0, projector, horizontalAt)

        val maxCircumpolarMs = CIRCUMPOLAR_HALF_STEPS * STEP_MS
        val capCircumpolar = !hitRise && !hitSet
        val ordered = ArrayList<TrajectoryPoint>(back.size + fwd.size + 1)
        for (i in back.lastIndex downTo 0) {
            val pt = back[i]
            if (!capCircumpolar || abs(pt.dtMillis) <= maxCircumpolarMs) ordered.add(pt)
        }
        if (centerPoint != null) ordered.add(centerPoint)
        for (pt in fwd) {
            if (!capCircumpolar || abs(pt.dtMillis) <= maxCircumpolarMs) ordered.add(pt)
        }
        return BodyTrajectory(splitContinuousRuns(ordered), centerPoint)
    }

    private inline fun sweepDirection(
        dir: Int,
        epochMillis: Long,
        lonDeg: Double,
        h0: HorizontalCoord,
        projector: (Double, Double) -> Pair<Double, Double>?,
        horizontalAt: (t: Long, jde: Double, lstDeg: Double) -> HorizontalCoord,
    ): Pair<List<TrajectoryPoint>, Boolean> {
        val out = ArrayList<TrajectoryPoint>(MAX_HALF_STEPS)
        var prevH = h0
        for (i in 1..MAX_HALF_STEPS) {
            val dtMillis = dir * i * STEP_MS
            val t = epochMillis + dtMillis
            val jde = MoonCalculator.epochMillisToJde(t)
            val lstDeg = SkyDomeMath.localSiderealDeg(t, lonDeg)
            val h = horizontalAt(t, jde, lstDeg)
            if (h.altDeg < 0.0) {
                val denom = (prevH.altDeg - h.altDeg).coerceAtLeast(1e-6)
                val frac = (prevH.altDeg / denom).coerceIn(0.0, 1.0)
                val dAz = ((h.azDeg - prevH.azDeg + 540.0) % 360.0) - 180.0
                val crossAz = LunarDistanceAndEvents.normalizeDeg(prevH.azDeg + dAz * frac)
                val crossDt = ((dir * (i - 1) + dir * frac) * STEP_MS).toLong()
                projector(0.0, crossAz)?.let { (sx, sy) ->
                    out.add(TrajectoryPoint(crossDt, 0.0, crossAz, sx, sy))
                }
                return out to true
            }
            projector(h.altDeg, h.azDeg)?.let { (sx, sy) ->
                out.add(TrajectoryPoint(dtMillis, h.altDeg, h.azDeg, sx, sy))
            }
            prevH = h
        }
        return out to false
    }

    private fun splitContinuousRuns(points: List<TrajectoryPoint>): List<List<TrajectoryPoint>> {
        val runs = ArrayList<List<TrajectoryPoint>>(2)
        var current = ArrayList<TrajectoryPoint>(points.size)
        for (pt in points) {
            val prev = current.lastOrNull()
            if (prev != null && (abs(pt.dtMillis - prev.dtMillis) > STEP_MS + 1L || hypot(pt.sx - prev.sx, pt.sy - prev.sy) > MAX_JUMP_NORM)) {
                if (current.size >= 2) runs.add(current)
                current = ArrayList()
            }
            current.add(pt)
        }
        if (current.size >= 2) runs.add(current)
        return runs
    }
}
