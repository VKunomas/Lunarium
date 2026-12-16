package app.lunarium.domain.astronomy

import app.lunarium.domain.astronomy.MoonEphemerisTables.D2R
import app.lunarium.domain.astronomy.MoonEphemerisTables.MS_PER_DAY_LONG
import app.lunarium.domain.astronomy.MoonEphemerisTables.SYN
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

data class LunarLibrationSnapshot(
    val librationLonDeg: Double,
    val librationLatDeg: Double,
    val axisAngleDeg: Double,
    val subsolarLatDeg: Double,
    val subsolarLonDeg: Double,
    val colongitudeDeg: Double,
)

data class ProjectedLunarFeature(
    val feature: LunarFeature,
    val nx: Double,
    val ny: Double,
    val visibleZ: Double,
    val solarAltDeg: Double,
)

enum class BinocularVisibilityKind {
    TERMINATOR_SHADOW,
    SUNLIT_BASIN,
}

data class BinocularTarget(
    val feature: LunarFeature,
    val visibilityKind: BinocularVisibilityKind,
    val solarAltDeg: Double,
    val isMorningTerminator: Boolean,
    val score: Double,
    val nx: Double,
    val ny: Double,
)

data class MoonDanceFrame(
    val index: Int,
    val offsetDays: Double,
    val epochMillis: Long,
    val phase: Double,
    val illum: Double,
    val librationLonDeg: Double,
    val librationLatDeg: Double,
    val axisAngleDeg: Double,
    val distanceKm: Double,
    val scaleFactor: Double,
)

/**
 * Pure-JVM Meeus Ch. 53 optical libration, selenographic projection,
 * terminator binocular highlights, and 1-lunation Moon Dance frame generator.
 */
object LunarLibrationAndBinocularsMath {
    private const val INCLINATION_DEG = 1.54242
    private const val EARTH_SUN_RATIO = 0.002574
    private const val MEAN_MOON_ARCMIN = 31.1
    private const val J2000_JDE = 2451545.0
    private const val DAYS_PER_CENTURY = 36525.0

    private val OMEGA_COEFFS = doubleArrayOf(
        125.0445550, -1934.1361849, 0.0020762, 1.0 / 467410.0, -1.0 / 60616000.0,
    )
    private val F_COEFFS = doubleArrayOf(
        93.2720950, 483202.0175233, -0.0036539, -1.0 / 3526000.0, 1.0 / 863310000.0,
    )

    fun computeLibration(epochMillis: Long): LunarLibrationSnapshot {
        val jde = MoonCalculator.epochMillisToJde(epochMillis)
        val t = (jde - J2000_JDE) / DAYS_PER_CENTURY
        val moon = LunarDistanceAndEvents.eclipticPositionJde(jde)
        val omega = LunarDistanceAndEvents.normalizeDeg(LunarDistanceAndEvents.horner(t, OMEGA_COEFFS))
        val f = LunarDistanceAndEvents.normalizeDeg(LunarDistanceAndEvents.horner(t, F_COEFFS))
        val incRad = INCLINATION_DEG * D2R

        val (lDeg, bDeg) = selenographicFromEcliptic(moon.lambdaDeg, moon.betaDeg, omega, f, incRad)

        val sunLon = PlanetaryConjunctionMath.sunGeocentricLongitudeDeg(epochMillis)
        val betaRad = moon.betaDeg * D2R
        val lamH = sunLon + 180.0 + (EARTH_SUN_RATIO / D2R) * cos(betaRad) * sin((sunLon - moon.lambdaDeg) * D2R)
        val betaH = -(EARTH_SUN_RATIO / D2R) * betaRad
        val (sunLonDeg, sunLatDeg) = selenographicFromEcliptic(lamH, betaH, omega, f, incRad)
        val colong = LunarDistanceAndEvents.normalizeDeg(90.0 - sunLonDeg)

        val eps = (23.439291 - 0.013004 * t) * D2R
        val lamRad = moon.lambdaDeg * D2R
        val alphaM = atan2(sin(lamRad) * cos(eps) - kotlin.math.tan(betaRad) * sin(eps), cos(lamRad))
        val omegaRad = omega * D2R
        val x = sin(incRad) * sin(omegaRad)
        val y = sin(incRad) * cos(omegaRad) * cos(eps) - cos(incRad) * sin(eps)
        val w = atan2(x, y)
        val sinP = (sqrt(x * x + y * y) * cos(alphaM - w) / cos(bDeg * D2R)).coerceIn(-1.0, 1.0)
        val axisAngle = asin(sinP) / D2R

        return LunarLibrationSnapshot(
            librationLonDeg = lDeg,
            librationLatDeg = bDeg,
            axisAngleDeg = axisAngle,
            subsolarLatDeg = sunLatDeg,
            subsolarLonDeg = sunLonDeg,
            colongitudeDeg = colong,
        )
    }

    fun projectFeature(
        feature: LunarFeature,
        libration: LunarLibrationSnapshot,
        diskRadiusRatio: Double = MoonLighting.DISK_RADIUS_RATIO,
    ): ProjectedLunarFeature {
        val phi = feature.latDeg * D2R
        val b = libration.librationLatDeg * D2R
        val dLam = (feature.lonDeg - libration.librationLonDeg) * D2R
        val nx = cos(phi) * sin(dLam) * diskRadiusRatio
        val ny = -(cos(b) * sin(phi) - sin(b) * cos(phi) * cos(dLam)) * diskRadiusRatio
        val visZ = sin(b) * sin(phi) + cos(b) * cos(phi) * cos(dLam)

        val sLat = libration.subsolarLatDeg * D2R
        val sLonDiff = (libration.subsolarLonDeg - feature.lonDeg) * D2R
        val sinAlt = (sin(sLat) * sin(phi) + cos(sLat) * cos(phi) * cos(sLonDiff)).coerceIn(-1.0, 1.0)
        val solarAlt = asin(sinAlt) / D2R

        return ProjectedLunarFeature(
            feature = feature,
            nx = nx,
            ny = ny,
            visibleZ = visZ,
            solarAltDeg = solarAlt,
        )
    }

    fun projectCatalog(
        epochMillis: Long,
        features: List<LunarFeature> = LunarFeaturesCatalog.FEATURES,
        diskRadiusRatio: Double = MoonLighting.DISK_RADIUS_RATIO,
    ): List<ProjectedLunarFeature> {
        val lib = computeLibration(epochMillis)
        return features.map { projectFeature(it, lib, diskRadiusRatio) }
    }

    fun projectCatalogForStaticTexture(
        epochMillis: Long,
        catalog: List<LunarFeature> = LunarFeaturesCatalog.ALL,
    ): List<ProjectedLunarFeature> {
        val lib = computeLibration(epochMillis)
        val staticLib = lib.copy(librationLonDeg = 0.0, librationLatDeg = 0.0, axisAngleDeg = 0.0)
        return catalog.map { projectFeature(it, staticLib, diskRadiusRatio = 1.0) }
    }

    fun visibleInBinoculars(
        epochMillis: Long,
        features: List<LunarFeature> = LunarFeaturesCatalog.FEATURES,
        limit: Int = 8,
    ): List<BinocularTarget> {
        val lib = computeLibration(epochMillis)
        val targets = ArrayList<BinocularTarget>()
        for (f in features) {
            val proj = projectFeature(f, lib)
            if (proj.visibleZ <= 0.05) continue
            val alt = proj.solarAltDeg
            val isMorning = sin((lib.subsolarLonDeg - f.lonDeg) * D2R) >= 0.0
            if (f.kind == LunarFeatureKind.CRATER && alt in 1.0..18.0) {
                val closeness = 1.0 - abs(alt - 6.5) / 12.5
                val sizeBonus = (f.diameterKm / 250.0).coerceAtMost(0.4)
                val score = 100.0 * closeness + sizeBonus * 10.0
                targets.add(
                    BinocularTarget(
                        feature = f,
                        visibilityKind = BinocularVisibilityKind.TERMINATOR_SHADOW,
                        solarAltDeg = alt,
                        isMorningTerminator = isMorning,
                        score = score,
                        nx = proj.nx,
                        ny = proj.ny,
                    ),
                )
            } else if (f.kind == LunarFeatureKind.MARE && alt >= 5.0) {
                val score = 40.0 + (alt.coerceAtMost(45.0) * 0.5)
                targets.add(
                    BinocularTarget(
                        feature = f,
                        visibilityKind = BinocularVisibilityKind.SUNLIT_BASIN,
                        solarAltDeg = alt,
                        isMorningTerminator = isMorning,
                        score = score,
                        nx = proj.nx,
                        ny = proj.ny,
                    ),
                )
            }
        }
        return targets.sortedByDescending { it.score }.take(limit)
    }

    fun generateMoonDanceFrames(
        anchorEpochMillis: Long,
        frameCount: Int = 60,
    ): List<MoonDanceFrame> {
        require(frameCount >= 2) { "frameCount must be >= 2" }
        return List(frameCount) { idx ->
            val offsetDays = (idx.toDouble() / frameCount.toDouble()) * SYN
            val epoch = anchorEpochMillis + (offsetDays * MS_PER_DAY_LONG).roundToLong()
            val info = MoonCalculator.info(epoch)
            val lib = computeLibration(epoch)
            val dist = LunarDistanceAndEvents.distanceKm(epoch)
            val diam = LunarDistanceAndEvents.angularDiameterArcmin(dist)
            MoonDanceFrame(
                index = idx,
                offsetDays = offsetDays,
                epochMillis = epoch,
                phase = info.phase,
                illum = info.illum,
                librationLonDeg = lib.librationLonDeg,
                librationLatDeg = lib.librationLatDeg,
                axisAngleDeg = lib.axisAngleDeg,
                distanceKm = dist,
                scaleFactor = diam / MEAN_MOON_ARCMIN,
            )
        }
    }

    private fun selenographicFromEcliptic(
        lambdaDeg: Double,
        betaDeg: Double,
        omegaDeg: Double,
        fDeg: Double,
        incRad: Double,
    ): Pair<Double, Double> {
        val w = (lambdaDeg - omegaDeg) * D2R
        val bRad = betaDeg * D2R
        val a = atan2(
            sin(w) * cos(bRad) * cos(incRad) - sin(bRad) * sin(incRad),
            cos(w) * cos(bRad),
        ) / D2R
        val lon = wrapSigned180(a - fDeg)
        val sinLat = (-sin(w) * cos(bRad) * sin(incRad) - sin(bRad) * cos(incRad)).coerceIn(-1.0, 1.0)
        val lat = asin(sinLat) / D2R
        return lon to lat
    }

    private fun wrapSigned180(deg: Double): Double {
        var r = (deg + 180.0) % 360.0
        if (r < 0.0) r += 360.0
        return r - 180.0
    }
}
