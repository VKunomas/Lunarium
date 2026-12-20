package app.lunarium.domain.astronomy

import app.lunarium.domain.astronomy.MoonEphemerisTables.D2R
import kotlin.math.*

data class HorizontalCoord(val altDeg: Double, val azDeg: Double)
data class ProjectedStar(val id: String, val nameEn: String, val nameRu: String, val mag: Double, val altDeg: Double, val azDeg: Double, val x: Double, val y: Double, val constellationId: String?)
data class ProjectedSegment(val constellationId: String, val x1: Double, val y1: Double, val x2: Double, val y2: Double)
data class ProjectedConstellationLabel(val id: String, val nameEn: String, val nameRu: String, val x: Double, val y: Double, val peakAltDeg: Double)
data class ProjectedMoon(val altDeg: Double, val azDeg: Double, val x: Double, val y: Double, val isAboveHorizon: Boolean, val phase: Double, val illum: Double)
data class SkyDomeSnapshot(val epochMillis: Long, val latDeg: Double, val lonDeg: Double, val isDefaultLocation: Boolean, val lstHours: Double, val stars: List<ProjectedStar>, val segments: List<ProjectedSegment>, val constellationLabels: List<ProjectedConstellationLabel>, val moon: ProjectedMoon)
data class SkyViewPose(val azDeg: Double, val altDeg: Double)
data class SkyAtlasStar(val id: String, val nameEn: String, val nameRu: String, val mag: Double, val tint: StarSpectralTint, val isHero: Boolean, val altDeg: Double, val azDeg: Double, val sx: Double, val sy: Double, val constellationId: String?)
data class SkyAtlasSegment(val constellationId: String, val sx1: Double, val sy1: Double, val sx2: Double, val sy2: Double)
data class SkyAtlasLabel(val id: String, val nameEn: String, val nameRu: String, val sx: Double, val sy: Double, val peakAltDeg: Double)
data class SkyAtlasMilkyWayNode(val sx: Double, val sy: Double, val brightness: Float, val altDeg: Double, val galLonDeg: Float = 0f)
data class SkyAtlasCompassPoint(val labelEn: String, val labelRu: String, val azDeg: Double, val sx: Double, val sy: Double)
data class SkyAtlasMoon(val altDeg: Double, val azDeg: Double, val sx: Double, val sy: Double, val inViewport: Boolean, val isAboveHorizon: Boolean, val phase: Double, val illum: Double, val edgeAngleRad: Double)
data class SkyAtlasPlanet(val planet: SkyPlanet, val altDeg: Double, val azDeg: Double, val sx: Double, val sy: Double)
data class SkyAtlasFrame(
    val epochMillis: Long, val latDeg: Double, val lonDeg: Double, val isDefaultLocation: Boolean,
    val viewAzDeg: Double, val viewAltDeg: Double, val fovDeg: Double,
    val stars: List<SkyAtlasStar>, val segments: List<SkyAtlasSegment>, val constellationLabels: List<SkyAtlasLabel>,
    val milkyWayNodes: List<SkyAtlasMilkyWayNode?>, val horizonRuns: List<List<Pair<Double, Double>>>,
    val compassPoints: List<SkyAtlasCompassPoint>, val moon: SkyAtlasMoon,
    val eclipticRuns: List<List<Pair<Double, Double>>> = emptyList(), val planets: List<SkyAtlasPlanet> = emptyList(),
)

private data class CameraBasis(val fx: Double, val fy: Double, val fz: Double, val rx: Double, val ry: Double, val ux: Double, val uy: Double, val uz: Double, val rHalf: Double)
private data class CameraProj(val sx: Double, val sy: Double, val forwardDot: Double, val rightDot: Double, val upDot: Double)

/**
 * Pure-Kotlin offline starry Sky Dome & full-screen Sky Atlas projection engine (J2000 catalog).
 */
object SkyDomeMath {
    const val DEFAULT_SKY_LAT_DEG = 50.0
    const val DEFAULT_SKY_LON_DEG = 15.0
    const val MIN_ATLAS_FOV_DEG = 28.0
    const val MAX_ATLAS_FOV_DEG = 84.0
    const val DEFAULT_ATLAS_FOV_DEG = 54.0
    const val MIN_ATLAS_ALT_DEG = 18.0
    const val MAX_ATLAS_ALT_DEG = 60.0
    const val DEFAULT_ATLAS_ALT_DEG = 38.0
    const val COMPASS_START_FOV_DEG = 40.0
    const val COMPASS_MIN_FOV_DEG = 22.0
    const val COMPASS_MAX_FOV_DEG = 78.0
    const val MAX_RENDER_ALT_DEG = 82.0
    const val MIN_COMPASS_SENSOR_ALT_DEG = -10.0
    const val MAX_COMPASS_SENSOR_ALT_DEG = 80.0
    const val DEFAULT_COMPASS_ASPECT_RATIO = 2.2
    private const val COMPASS_HORIZON_Y_FRAC = 0.87
    private const val J2000_JDE = 2451545.0
    private const val DAYS_PER_CENTURY = 36525.0

    val STAR_CATALOG: List<SkyStarDef> get() = StarAtlasCatalog.STARS
    val CONSTELLATIONS: List<SkyConstellationDef> get() = StarAtlasCatalog.CONSTELLATIONS

    private val COMPASS_DIRS = listOf(
        Triple("N", "С", 0.0), Triple("NE", "СВ", 45.0), Triple("E", "В", 90.0), Triple("SE", "ЮВ", 135.0),
        Triple("S", "Ю", 180.0), Triple("SW", "ЮЗ", 225.0), Triple("W", "З", 270.0), Triple("NW", "СЗ", 315.0),
    )

    fun clampAtlasFov(fovDeg: Double): Double = fovDeg.coerceIn(MIN_ATLAS_FOV_DEG, MAX_ATLAS_FOV_DEG)
    fun clampCompassFov(fovDeg: Double): Double = fovDeg.coerceIn(COMPASS_MIN_FOV_DEG, COMPASS_MAX_FOV_DEG)
    fun clampAtlasAlt(altDeg: Double): Double = altDeg.coerceIn(MIN_ATLAS_ALT_DEG, MAX_ATLAS_ALT_DEG)
    fun clampRenderAlt(altDeg: Double): Double = altDeg.coerceIn(0.0, MAX_RENDER_ALT_DEG)
    fun clampCompassSensorAlt(altDeg: Double): Double = altDeg.coerceIn(MIN_COMPASS_SENSOR_ALT_DEG, MAX_COMPASS_SENSOR_ALT_DEG)
    fun shortestAngleDeltaDeg(fromDeg: Double, toDeg: Double): Double = ((toDeg - fromDeg + 540.0) % 360.0) - 180.0

    fun horizonAnchoredAltDeg(fovDeg: Double): Double {
        val anchorSy = tan((DEFAULT_ATLAS_ALT_DEG * 0.5) * D2R) / tan((DEFAULT_ATLAS_FOV_DEG * 0.25) * D2R)
        val halfAltRad = atan(anchorSy * tan((clampAtlasFov(fovDeg) * 0.25) * D2R))
        return clampAtlasAlt((2.0 * halfAltRad) / D2R)
    }

    fun compassHorizonAnchorSy(aspectRatio: Double = DEFAULT_COMPASS_ASPECT_RATIO): Double {
        val safeRatio = if (aspectRatio.isFinite() && aspectRatio > 0.0) aspectRatio else DEFAULT_COMPASS_ASPECT_RATIO
        return ((COMPASS_HORIZON_Y_FRAC - 0.5) * 2.0 * safeRatio).coerceIn(0.85, 1.78)
    }

    fun compassHorizonAltDeg(fovDeg: Double, aspectRatio: Double = DEFAULT_COMPASS_ASPECT_RATIO): Double {
        val halfAltRad = atan(compassHorizonAnchorSy(aspectRatio) * tan((clampCompassFov(fovDeg) * 0.25) * D2R))
        return clampRenderAlt((2.0 * halfAltRad) / D2R)
    }

    fun compassTargetAltDeg(sensorAltDeg: Double, fovDeg: Double, aspectRatio: Double = DEFAULT_COMPASS_ASPECT_RATIO): Double {
        val base = compassHorizonAltDeg(fovDeg, aspectRatio)
        val pitch = clampCompassSensorAlt(sensorAltDeg)
        return if (pitch <= 0.0) clampRenderAlt(base + pitch * 0.35)
        else clampRenderAlt(base + pitch * ((MAX_RENDER_ALT_DEG - base) / MAX_COMPASS_SENSOR_ALT_DEG))
    }

    fun formatMoonAltitudeLabel(altDeg: Double, isRu: Boolean): String {
        val rounded = altDeg.roundToInt()
        return when {
            altDeg >= 0.0 -> if (isRu) "Луна · $rounded°" else "Moon · $rounded°"
            rounded == 0 -> if (isRu) "Луна · у горизонта" else "Moon · at horizon"
            else -> if (isRu) "Луна · ${-rounded}° под горизонтом" else "Moon · ${-rounded}° below horizon"
        }
    }

    fun compassCardinals(): List<Triple<String, String, Double>> = COMPASS_DIRS

    fun compassCardinalLabel(azDeg: Double, isRu: Boolean): String {
        val norm = LunarDistanceAndEvents.normalizeDeg(azDeg)
        val idx = ((norm + 22.5) / 45.0).toInt() % 8
        val dir = COMPASS_DIRS[idx]
        return if (isRu) dir.second else dir.first
    }

    fun formatCompassHeading(azDeg: Double, altDeg: Double, isRu: Boolean): String {
        val norm = LunarDistanceAndEvents.normalizeDeg(azDeg)
        val azInt = norm.roundToInt() % 360
        val altInt = altDeg.roundToInt()
        val card = compassCardinalLabel(norm, isRu)
        return if (isRu) "$card · $azInt° · высота $altInt°" else "$card · $azInt° · alt $altInt°"
    }

    fun localSiderealDeg(epochMillis: Long, lonDeg: Double): Double {
        val d = MoonCalculator.epochMillisToJde(epochMillis) - J2000_JDE
        val t = d / DAYS_PER_CENTURY
        val gmst = 280.46061837 + 360.98564736629 * d + 0.000387933 * t * t - (t * t * t) / 38710000.0
        return LunarDistanceAndEvents.normalizeDeg(gmst + lonDeg)
    }

    fun equatorialToHorizontal(raHours: Double, decDeg: Double, latDeg: Double, lstDeg: Double): HorizontalCoord {
        val ha = LunarDistanceAndEvents.normalizeDeg(lstDeg - raHours * 15.0) * D2R
        val lat = latDeg * D2R
        val dec = decDeg * D2R
        val sinAlt = (sin(lat) * sin(dec) + cos(lat) * cos(dec) * cos(ha)).coerceIn(-1.0, 1.0)
        val altDeg = asin(sinAlt) / D2R
        val yAz = -sin(ha) * cos(dec)
        val xAz = cos(lat) * sin(dec) - sin(lat) * cos(dec) * cos(ha)
        return HorizontalCoord(altDeg, LunarDistanceAndEvents.normalizeDeg(atan2(yAz, xAz) / D2R))
    }

    /** Azimuthal-equidistant sky-dome projection: North top (y = -r), East left (x = -r). */
    fun projectHorizontal(altDeg: Double, azDeg: Double): Pair<Double, Double> {
        val r = (90.0 - altDeg) / 90.0
        val az = azDeg * D2R
        return (-r * sin(az)) to (-r * cos(az))
    }

    fun defaultSkyView(moonAzDeg: Double, moonAltDeg: Double): SkyViewPose =
        if (moonAltDeg >= 4.0) SkyViewPose(LunarDistanceAndEvents.normalizeDeg(moonAzDeg), DEFAULT_ATLAS_ALT_DEG)
        else SkyViewPose(180.0, DEFAULT_ATLAS_ALT_DEG)

    internal fun eclipticToHorizontal(lambdaDeg: Double, betaDeg: Double, jde: Double, latDeg: Double, lstDeg: Double): HorizontalCoord {
        val t = (jde - J2000_JDE) / DAYS_PER_CENTURY
        val eps = (23.439291 - 0.013004 * t) * D2R
        val lam = lambdaDeg * D2R
        val bet = betaDeg * D2R
        val decDeg = asin((sin(bet) * cos(eps) + cos(bet) * sin(eps) * sin(lam)).coerceIn(-1.0, 1.0)) / D2R
        val raHours = LunarDistanceAndEvents.normalizeDeg(atan2(sin(lam) * cos(eps) - tan(bet) * sin(eps), cos(lam)) / D2R) / 15.0
        return equatorialToHorizontal(raHours, decDeg, latDeg, lstDeg)
    }

    fun moonHorizontal(epochMillis: Long, latDeg: Double, lonDeg: Double, lstDeg: Double = localSiderealDeg(epochMillis, lonDeg)): HorizontalCoord {
        val jde = MoonCalculator.epochMillisToJde(epochMillis)
        val ecl = LunarDistanceAndEvents.eclipticPositionJde(jde)
        return eclipticToHorizontal(ecl.lambdaDeg, ecl.betaDeg, jde, latDeg, lstDeg)
    }

    fun planetHorizontal(
        planet: SkyPlanet, epochMillis: Long,
        latDeg: Double = DEFAULT_SKY_LAT_DEG, lonDeg: Double = DEFAULT_SKY_LON_DEG,
        lstDeg: Double = localSiderealDeg(epochMillis, lonDeg),
    ): HorizontalCoord {
        val (lambdaDeg, betaDeg) = PlanetaryConjunctionMath.planetGeocentricEcliptic(planet, epochMillis)
        return eclipticToHorizontal(lambdaDeg, betaDeg, MoonCalculator.epochMillisToJde(epochMillis), latDeg, lstDeg)
    }

    fun visiblePlanetsHorizontal(
        epochMillis: Long, latDeg: Double = DEFAULT_SKY_LAT_DEG, lonDeg: Double = DEFAULT_SKY_LON_DEG, minAltDeg: Double = 0.0,
    ): List<Pair<SkyPlanet, HorizontalCoord>> {
        val lstDeg = localSiderealDeg(epochMillis, lonDeg)
        return SkyPlanet.entries.mapNotNull { planet ->
            val h = planetHorizontal(planet, epochMillis, latDeg, lonDeg, lstDeg)
            if (h.altDeg >= minAltDeg) planet to h else null
        }
    }

    fun computeSkySnapshot(
        epochMillis: Long, latDeg: Double = DEFAULT_SKY_LAT_DEG, lonDeg: Double = DEFAULT_SKY_LON_DEG, isDefaultLocation: Boolean = true,
    ): SkyDomeSnapshot {
        val lstDeg = localSiderealDeg(epochMillis, lonDeg)
        val byId = HashMap<String, ProjectedStar>(STAR_CATALOG.size)
        val visibleStars = ArrayList<ProjectedStar>(STAR_CATALOG.size)
        for (star in STAR_CATALOG) {
            val horiz = equatorialToHorizontal(star.raHours, star.decDeg, latDeg, lstDeg)
            val (x, y) = projectHorizontal(horiz.altDeg, horiz.azDeg)
            val p = ProjectedStar(star.id, star.nameEn, star.nameRu, star.mag, horiz.altDeg, horiz.azDeg, x, y, star.constellationId)
            byId[star.id] = p; if (horiz.altDeg >= 0.0) visibleStars.add(p)
        }
        val segments = ArrayList<ProjectedSegment>(); val labels = ArrayList<ProjectedConstellationLabel>()
        for (c in CONSTELLATIONS) {
            for ((a, b) in c.segments) {
                val sa = byId[a] ?: continue; val sb = byId[b] ?: continue
                if (sa.altDeg >= -2.0 && sb.altDeg >= -2.0) segments.add(ProjectedSegment(c.id, sa.x, sa.y, sb.x, sb.y))
            }
            val pts = c.segments.flatMap { listOf(it.first, it.second) }.distinct().mapNotNull { byId[it] }.filter { it.altDeg >= 6.0 }
            if (pts.isNotEmpty()) labels.add(ProjectedConstellationLabel(c.id, c.nameEn, c.nameRu, pts.sumOf { it.x } / pts.size, pts.sumOf { it.y } / pts.size, pts.maxOf { it.altDeg }))
        }
        val moonH = moonHorizontal(epochMillis, latDeg, lonDeg, lstDeg)
        val (mx, my) = projectHorizontal(moonH.altDeg, moonH.azDeg)
        val moonInfo = MoonCalculator.info(epochMillis)
        return SkyDomeSnapshot(
            epochMillis, latDeg, lonDeg, isDefaultLocation, lstDeg / 15.0,
            visibleStars, segments, labels.sortedByDescending { it.peakAltDeg },
            ProjectedMoon(moonH.altDeg, moonH.azDeg, mx, my, moonH.altDeg >= 0.0, moonInfo.phase, moonInfo.illum),
        )
    }

    /** Stereographic sky-camera projection covering tall portrait viewports, FOV clamped to 28°..84°. */
    fun projectSkyAtlas(
        epochMillis: Long, latDeg: Double = DEFAULT_SKY_LAT_DEG, lonDeg: Double = DEFAULT_SKY_LON_DEG,
        viewAzDeg: Double = 180.0, viewAltDeg: Double = DEFAULT_ATLAS_ALT_DEG, fovDeg: Double = DEFAULT_ATLAS_FOV_DEG, isDefaultLocation: Boolean = true,
    ): SkyAtlasFrame {
        val clampedFov = fovDeg.coerceIn(COMPASS_MIN_FOV_DEG, MAX_ATLAS_FOV_DEG); val clampedAlt = clampRenderAlt(viewAltDeg)
        val cam = buildCameraBasis(viewAzDeg, clampedAlt, clampedFov); val lstDeg = localSiderealDeg(epochMillis, lonDeg)
        val allById = HashMap<String, Pair<SkyAtlasStar, Double>>(STAR_CATALOG.size)
        val visibleStars = ArrayList<SkyAtlasStar>(STAR_CATALOG.size)
        for (star in STAR_CATALOG) {
            val h = equatorialToHorizontal(star.raHours, star.decDeg, latDeg, lstDeg)
            val p = projectToCamera(h.altDeg, h.azDeg, cam)
            val s = SkyAtlasStar(star.id, star.nameEn, star.nameRu, star.mag, star.tint, star.isHero, h.altDeg, h.azDeg, p.sx, p.sy, star.constellationId)
            allById[star.id] = s to p.forwardDot
            if (p.forwardDot > 0.02 && h.altDeg >= -2.0 && abs(p.sx) <= 1.95 && abs(p.sy) <= 2.95) visibleStars.add(s)
        }
        val segments = ArrayList<SkyAtlasSegment>(); val labels = ArrayList<SkyAtlasLabel>()
        for (c in CONSTELLATIONS) {
            for ((a, b) in c.segments) {
                val (sa, fa) = allById[a] ?: continue; val (sb, fb) = allById[b] ?: continue
                if (fa > 0.02 && fb > 0.02 && (sa.altDeg >= -5.0 || sb.altDeg >= -5.0) &&
                    ((abs(sa.sx) <= 2.4 && abs(sa.sy) <= 3.3) || (abs(sb.sx) <= 2.4 && abs(sb.sy) <= 3.3))
                ) segments.add(SkyAtlasSegment(c.id, sa.sx, sa.sy, sb.sx, sb.sy))
            }
            val pts = c.segments.flatMap { listOf(it.first, it.second) }.distinct()
                .mapNotNull { allById[it] }.filter { it.second > 0.05 && it.first.altDeg >= 1.0 }.map { it.first }
            if (pts.isNotEmpty()) {
                val lx = pts.sumOf { it.sx } / pts.size; val ly = pts.sumOf { it.sy } / pts.size
                if (abs(lx) <= 1.55 && abs(ly) <= 2.45) labels.add(SkyAtlasLabel(c.id, c.nameEn, c.nameRu, lx, ly, pts.maxOf { it.altDeg }))
            }
        }
        val compass = COMPASS_DIRS.mapNotNull { (en, ru, az) ->
            val p = projectToCamera(0.0, az, cam)
            if (p.forwardDot > 0.04 && abs(p.sx) <= 1.85 && abs(p.sy) <= 2.75) SkyAtlasCompassPoint(en, ru, az, p.sx, p.sy) else null
        }
        val moonH = moonHorizontal(epochMillis, latDeg, lonDeg, lstDeg)
        val moonP = projectToCamera(moonH.altDeg, moonH.azDeg, cam); val moonInfo = MoonCalculator.info(epochMillis)
        val moon = SkyAtlasMoon(
            moonH.altDeg, moonH.azDeg, moonP.sx, moonP.sy,
            moonP.forwardDot > 0.08 && abs(moonP.sx) <= 1.65 && abs(moonP.sy) <= 2.75,
            moonH.altDeg >= 0.0, moonInfo.phase, moonInfo.illum, atan2(-moonP.upDot, moonP.rightDot),
        )
        val planets = SkyPlanet.entries.mapNotNull { planet ->
            val h = planetHorizontal(planet, epochMillis, latDeg, lonDeg, lstDeg)
            if (h.altDeg < 0.0) return@mapNotNull null
            val p = projectToCamera(h.altDeg, h.azDeg, cam)
            if (p.forwardDot > 0.02 && abs(p.sx) <= 1.85 && abs(p.sy) <= 2.75) SkyAtlasPlanet(planet, h.altDeg, h.azDeg, p.sx, p.sy) else null
        }
        return SkyAtlasFrame(
            epochMillis, latDeg, lonDeg, isDefaultLocation, LunarDistanceAndEvents.normalizeDeg(viewAzDeg), clampedAlt, clampedFov,
            visibleStars, segments, labels, projectMilkyWay(latDeg, lstDeg, cam), projectHorizonRuns(cam, viewAzDeg), compass, moon,
            projectEclipticRuns(epochMillis, latDeg, lstDeg, cam), planets,
        )
    }

    fun projectHorizontalToAtlas(
        altDeg: Double, azDeg: Double, viewAzDeg: Double, viewAltDeg: Double, fovDeg: Double,
    ): Pair<Double, Double>? {
        val cam = buildCameraBasis(viewAzDeg, clampRenderAlt(viewAltDeg), fovDeg.coerceIn(COMPASS_MIN_FOV_DEG, MAX_ATLAS_FOV_DEG))
        val p = projectToCamera(altDeg, azDeg, cam)
        return if (p.forwardDot > 0.02 && abs(p.sx) <= 1.95 && abs(p.sy) <= 2.95) p.sx to p.sy else null
    }

    internal fun atlasProjector(
        viewAzDeg: Double, viewAltDeg: Double, fovDeg: Double,
        maxAbsSx: Double = 1.95, maxAbsSy: Double = 2.95, minForwardDot: Double = 0.02,
    ): (Double, Double) -> Pair<Double, Double>? {
        val cam = buildCameraBasis(viewAzDeg, clampRenderAlt(viewAltDeg), fovDeg.coerceIn(COMPASS_MIN_FOV_DEG, MAX_ATLAS_FOV_DEG))
        return { altDeg, azDeg ->
            val p = projectToCamera(altDeg, azDeg, cam)
            if (p.forwardDot > minForwardDot && abs(p.sx) <= maxAbsSx && abs(p.sy) <= maxAbsSy) p.sx to p.sy else null
        }
    }

    private fun projectMilkyWay(latDeg: Double, lstDeg: Double, cam: CameraBasis): List<SkyAtlasMilkyWayNode?> {
        val raw = StarAtlasCatalog.MILKY_WAY_GALACTIC_PLANE
        val pts = ArrayList<SkyAtlasMilkyWayNode?>(raw.size * 4 + 1)
        for (i in raw.indices) {
            val a = raw[i]; val b = raw[(i + 1) % raw.size]
            val ha = equatorialToHorizontal(a.raHours, a.decDeg, latDeg, lstDeg)
            val hb = equatorialToHorizontal(b.raHours, b.decDeg, latDeg, lstDeg)
            val lonDelta = ((b.galLonDeg - a.galLonDeg + 540.0) % 360.0) - 180.0
            appendMwNode(ha.altDeg, ha.azDeg, a.brightness, a.galLonDeg.toFloat(), cam, pts)
            for (step in 1..3) {
                val t = step * 0.25
                val sub = horizLerp(ha, hb, t)
                val subLon = LunarDistanceAndEvents.normalizeDeg(a.galLonDeg + lonDelta * t).toFloat()
                appendMwNode(sub.altDeg, sub.azDeg, a.brightness + (b.brightness - a.brightness) * t.toFloat(), subLon, cam, pts)
            }
        }
        val first = raw.first()
        val h0 = equatorialToHorizontal(first.raHours, first.decDeg, latDeg, lstDeg)
        appendMwNode(h0.altDeg, h0.azDeg, first.brightness, first.galLonDeg.toFloat(), cam, pts)
        return pts
    }

    private fun appendMwNode(altDeg: Double, azDeg: Double, brightness: Float, galLonDeg: Float, cam: CameraBasis, out: MutableList<SkyAtlasMilkyWayNode?>) {
        val p = projectToCamera(altDeg, azDeg, cam)
        if (p.forwardDot > 0.02 && altDeg >= -18.0 && hypot(p.sx, p.sy) <= 3.6) out.add(SkyAtlasMilkyWayNode(p.sx, p.sy, brightness, altDeg, galLonDeg))
        else if (out.isNotEmpty() && out.last() != null) out.add(null)
    }

    private fun projectEclipticPoint(lamDeg: Double, sinEps: Double, cosEps: Double, latDeg: Double, lstDeg: Double, cam: CameraBasis): Pair<HorizontalCoord, CameraProj> {
        val lam = lamDeg * D2R
        val decDeg = asin((sinEps * sin(lam)).coerceIn(-1.0, 1.0)) / D2R
        val raHours = LunarDistanceAndEvents.normalizeDeg(atan2(sin(lam) * cosEps, cos(lam)) / D2R) / 15.0
        val h = equatorialToHorizontal(raHours, decDeg, latDeg, lstDeg)
        return h to projectToCamera(h.altDeg, h.azDeg, cam)
    }

    private fun projectEclipticRuns(epochMillis: Long, latDeg: Double, lstDeg: Double, cam: CameraBasis): List<List<Pair<Double, Double>>> {
        val t = (MoonCalculator.epochMillisToJde(epochMillis) - J2000_JDE) / DAYS_PER_CENTURY
        val eps = (23.439291 - 0.013004 * t) * D2R
        val sinEps = sin(eps); val cosEps = cos(eps)
        var centerLam = 0.0; var bestForward = Double.NEGATIVE_INFINITY
        for (step in 0 until 60) {
            val lamDeg = step * 6.0
            val (_, p) = projectEclipticPoint(lamDeg, sinEps, cosEps, latDeg, lstDeg, cam)
            if (p.forwardDot > bestForward) { bestForward = p.forwardDot; centerLam = lamDeg }
        }
        val runs = ArrayList<List<Pair<Double, Double>>>()
        var current = ArrayList<Pair<Double, Double>>()
        for (offset in -178..178 step 2) {
            val lamDeg = LunarDistanceAndEvents.normalizeDeg(centerLam + offset.toDouble())
            val (h, p) = projectEclipticPoint(lamDeg, sinEps, cosEps, latDeg, lstDeg, cam)
            if (p.forwardDot > 0.04 && h.altDeg >= -4.0 && hypot(p.sx, p.sy) <= 3.2) current.add(p.sx to p.sy)
            else { if (current.size >= 2) runs.add(current); current = ArrayList() }
        }
        if (current.size >= 2) runs.add(current)
        return runs
    }

    private fun horizLerp(a: HorizontalCoord, b: HorizontalCoord, t: Double): HorizontalCoord {
        val aAlt = a.altDeg * D2R; val aAz = a.azDeg * D2R; val bAlt = b.altDeg * D2R; val bAz = b.azDeg * D2R
        val ax = cos(aAlt) * cos(aAz); val ay = cos(aAlt) * sin(aAz); val az = sin(aAlt)
        val bx = cos(bAlt) * cos(bAz); val by = cos(bAlt) * sin(bAz); val bz = sin(bAlt)
        val mx = ax + (bx - ax) * t; val my = ay + (by - ay) * t; val mz = az + (bz - az) * t
        val len = sqrt(mx * mx + my * my + mz * mz).coerceAtLeast(1e-6)
        return HorizontalCoord(asin((mz / len).coerceIn(-1.0, 1.0)) / D2R, LunarDistanceAndEvents.normalizeDeg(atan2(my / len, mx / len) / D2R))
    }

    private fun projectHorizonRuns(cam: CameraBasis, viewAzDeg: Double): List<List<Pair<Double, Double>>> {
        val runs = ArrayList<List<Pair<Double, Double>>>()
        var current = ArrayList<Pair<Double, Double>>(180)
        for (azOffset in -176..176 step 2) {
            val az = LunarDistanceAndEvents.normalizeDeg(viewAzDeg + azOffset.toDouble())
            val p = projectToCamera(0.0, az, cam)
            if (p.forwardDot > -0.15 && abs(p.sx) <= 4.2 && abs(p.sy) <= 5.0) current.add(p.sx to p.sy)
            else { if (current.size >= 2) runs.add(current); current = ArrayList() }
        }
        if (current.size >= 2) runs.add(current)
        return runs
    }

    private fun buildCameraBasis(viewAzDeg: Double, viewAltDeg: Double, fovDeg: Double): CameraBasis {
        val az = viewAzDeg * D2R; val alt = viewAltDeg * D2R
        val cosAlt = cos(alt); val sinAlt = sin(alt); val cosAz = cos(az); val sinAz = sin(az)
        return CameraBasis(cosAlt * cosAz, cosAlt * sinAz, sinAlt, -sinAz, cosAz, -sinAlt * cosAz, -sinAlt * sinAz, cosAlt, 2.0 * tan((fovDeg * 0.5) * D2R * 0.5))
    }

    private fun projectToCamera(altDeg: Double, azDeg: Double, cam: CameraBasis): CameraProj {
        val alt = altDeg * D2R; val az = azDeg * D2R; val c = cos(alt)
        val px = c * cos(az); val py = c * sin(az); val pz = sin(alt)
        val fDot = px * cam.fx + py * cam.fy + pz * cam.fz
        val rDot = px * cam.rx + py * cam.ry; val uDot = px * cam.ux + py * cam.uy + pz * cam.uz
        val k = if (fDot > -0.85) 2.0 / (1.0 + fDot) else 0.0
        return CameraProj((rDot * k) / cam.rHalf, -(uDot * k) / cam.rHalf, fDot, rDot, uDot)
    }
}
