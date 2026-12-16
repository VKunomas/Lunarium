package app.lunarium.domain.astronomy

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
 * Computes true apparent sky-dome trajectories (diurnal + orbital motion) around [epochMillis]
 * for the Moon and visible bright planets so each path passes strictly through the body center at dt = 0.
 */
object SkyDomeTrajectoryMath {
    private const val STEP_MS = 10L * 60_000L
    private const val HALF_STEPS = 72 // +-12 hours
    private const val MIN_ALT_DEG = -3.0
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
        return sweepBodyTrajectory(epochMillis, latDeg, lonDeg, projector) { t, jde, lstDeg ->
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
        val runs = ArrayList<List<TrajectoryPoint>>(2)
        var current = ArrayList<TrajectoryPoint>(HALF_STEPS * 2 + 1)
        var centerPoint: TrajectoryPoint? = null

        for (step in -HALF_STEPS..HALF_STEPS) {
            val dtMillis = step * STEP_MS
            val t = epochMillis + dtMillis
            val jde = MoonCalculator.epochMillisToJde(t)
            val lstDeg = SkyDomeMath.localSiderealDeg(t, lonDeg)
            val h = horizontalAt(t, jde, lstDeg)
            val proj = projector(h.altDeg, h.azDeg)
            val pt = proj?.let { (sx, sy) -> TrajectoryPoint(dtMillis, h.altDeg, h.azDeg, sx, sy) }
            if (step == 0) centerPoint = pt

            if (pt != null && h.altDeg >= MIN_ALT_DEG) {
                val prev = current.lastOrNull()
                if (prev != null && hypot(pt.sx - prev.sx, pt.sy - prev.sy) > MAX_JUMP_NORM) {
                    if (current.size >= 2) runs.add(current)
                    current = ArrayList()
                }
                current.add(pt)
            } else {
                if (current.size >= 2) runs.add(current)
                current = ArrayList()
            }
        }
        if (current.size >= 2) runs.add(current)
        return BodyTrajectory(runs, centerPoint)
    }
}
