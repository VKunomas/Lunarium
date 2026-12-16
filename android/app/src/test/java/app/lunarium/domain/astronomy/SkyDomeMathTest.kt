package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class SkyDomeMathTest {
    private val sampleEpochMillis = 1735689600000L // 2025-01-01T00:00:00Z

    @Test
    fun polarisAltitudeMatchesNorthernLatitudeAndStaysBelowInSouth() {
        val north = SkyDomeMath.computeSkySnapshot(sampleEpochMillis, latDeg = 50.0, lonDeg = 15.0, isDefaultLocation = false)
        val polarisNorth = north.stars.firstOrNull { it.id == "umi_polaris" }
        assertTrue("Polaris must be visible at 50°N", polarisNorth != null)
        assertTrue("Polaris alt should be near 50°N, was ${polarisNorth!!.altDeg}", abs(polarisNorth.altDeg - 50.0) <= 1.2)

        val south = SkyDomeMath.computeSkySnapshot(sampleEpochMillis, latDeg = -35.0, lonDeg = 15.0, isDefaultLocation = false)
        assertFalse("Polaris must be below horizon at -35°S", south.stars.any { it.id == "umi_polaris" })
        val lstSouth = SkyDomeMath.localSiderealDeg(sampleEpochMillis, 15.0)
        val polarisDef = SkyDomeMath.STAR_CATALOG.first { it.id == "umi_polaris" }
        val polarisHoriz = SkyDomeMath.equatorialToHorizontal(polarisDef.raHours, polarisDef.decDeg, -35.0, lstSouth)
        assertTrue("Polaris alt at -35°S should be near -35°, was ${polarisHoriz.altDeg}", polarisHoriz.altDeg < -33.0)
    }

    @Test
    fun zenithProjectsNearOriginAndHorizonProjectsOnUnitCircle() {
        val (zx, zy) = SkyDomeMath.projectHorizontal(altDeg = 90.0, azDeg = 123.0)
        assertEquals(0.0, zx, 1e-6)
        assertEquals(0.0, zy, 1e-6)

        val (nx, ny) = SkyDomeMath.projectHorizontal(altDeg = 0.0, azDeg = 0.0)
        assertEquals(0.0, nx, 1e-6)
        assertEquals(-1.0, ny, 1e-6)

        val (ex, ey) = SkyDomeMath.projectHorizontal(altDeg = 0.0, azDeg = 90.0)
        assertEquals(-1.0, ex, 1e-6)
        assertEquals(0.0, ey, 1e-6)

        val (sx, sy) = SkyDomeMath.projectHorizontal(altDeg = 0.0, azDeg = 180.0)
        assertEquals(0.0, sx, 1e-6)
        assertEquals(1.0, sy, 1e-6)

        val (wx, wy) = SkyDomeMath.projectHorizontal(altDeg = 0.0, azDeg = 270.0)
        assertEquals(1.0, wx, 1e-6)
        assertEquals(0.0, wy, 1e-6)

        val zenithStar = SkyDomeMath.equatorialToHorizontal(raHours = 12.0, decDeg = 50.0, latDeg = 50.0, lstDeg = 180.0)
        assertEquals(90.0, zenithStar.altDeg, 1e-3)
        val (px, py) = SkyDomeMath.projectHorizontal(zenithStar.altDeg, zenithStar.azDeg)
        assertTrue("Zenith star must project near (0,0)", hypot(px, py) < 1e-3)
    }

    @Test
    fun catalogHas95PlusStars14ConstellationsAndMilkyWayPlane() {
        assertTrue("Expected >= 95 stars, got ${SkyDomeMath.STAR_CATALOG.size}", SkyDomeMath.STAR_CATALOG.size >= 95)
        val ids = SkyDomeMath.STAR_CATALOG.map { it.id }.toSet()
        assertEquals("Star IDs must be unique", SkyDomeMath.STAR_CATALOG.size, ids.size)
        assertEquals(14, SkyDomeMath.CONSTELLATIONS.size)
        for (c in SkyDomeMath.CONSTELLATIONS) {
            assertTrue("Constellation ${c.id} has no segments", c.segments.isNotEmpty())
            for ((a, b) in c.segments) {
                assertTrue("Missing star id $a in ${c.id}", a in ids)
                assertTrue("Missing star id $b in ${c.id}", b in ids)
            }
        }
        assertEquals(24, StarAtlasCatalog.MILKY_WAY_GALACTIC_PLANE.size)
    }

    @Test
    fun moonProjectionIsFiniteDeterministicAndMatchesRiseSetMath() {
        val snap1 = SkyDomeMath.computeSkySnapshot(sampleEpochMillis)
        val snap2 = SkyDomeMath.computeSkySnapshot(sampleEpochMillis)
        assertEquals(snap1, snap2)
        assertTrue(snap1.isDefaultLocation)
        val m = snap1.moon
        assertTrue(m.altDeg.isFinite() && m.azDeg.isFinite() && m.x.isFinite() && m.y.isFinite())
        assertTrue(m.illum in 0.0..1.0)
        assertEquals(RiseSetSunMoonMath.moonAltitudeDeg(snap1.latDeg, snap1.lonDeg, sampleEpochMillis), m.altDeg, 0.05)
    }

    @Test
    fun skyAtlasCameraCentersTargetStarCullsBehindAndProjectsHorizon() {
        val lst = SkyDomeMath.localSiderealDeg(sampleEpochMillis, 15.0)
        val polaris = SkyDomeMath.STAR_CATALOG.first { it.id == "umi_polaris" }
        val pHoriz = SkyDomeMath.equatorialToHorizontal(polaris.raHours, polaris.decDeg, 50.0, lst)

        val centered = SkyDomeMath.projectSkyAtlas(
            epochMillis = sampleEpochMillis, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = pHoriz.azDeg, viewAltDeg = pHoriz.altDeg, fovDeg = 72.0,
        )
        val pProj = centered.stars.firstOrNull { it.id == "umi_polaris" }
        assertTrue("Polaris should appear when camera aims directly at it", pProj != null)
        assertEquals(0.0, pProj!!.sx, 1e-4)
        assertEquals(0.0, pProj.sy, 1e-4)

        val opposite = SkyDomeMath.projectSkyAtlas(
            epochMillis = sampleEpochMillis, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = 180.0, viewAltDeg = 20.0, fovDeg = 60.0,
        )
        assertFalse("Polaris behind camera must be culled", opposite.stars.any { it.id == "umi_polaris" })
        assertTrue("Horizon runs should project when looking at alt 20°", opposite.horizonRuns.isNotEmpty())
        val southCompass = opposite.compassPoints.firstOrNull { it.labelEn == "S" }
        assertTrue("South compass point should be visible looking South at alt 20°", southCompass != null)
        assertEquals(0.0, southCompass!!.sx, 1e-3)
        assertTrue("Horizon at South should be below screen center (sy > 0)", southCompass.sy > 0.0)
    }

    @Test
    fun defaultSkyViewAimsAtHighMoonOrFallsBackSouth() {
        val high = SkyDomeMath.defaultSkyView(moonAzDeg = 245.0, moonAltDeg = 75.0)
        assertEquals(245.0, high.azDeg, 1e-6)
        assertEquals(62.0, high.altDeg, 1e-6)

        val mid = SkyDomeMath.defaultSkyView(moonAzDeg = 112.0, moonAltDeg = 34.0)
        assertEquals(112.0, mid.azDeg, 1e-6)
        assertEquals(34.0, mid.altDeg, 1e-6)

        val low = SkyDomeMath.defaultSkyView(moonAzDeg = 90.0, moonAltDeg = 2.5)
        assertEquals(180.0, low.azDeg, 1e-6)
        assertEquals(42.0, low.altDeg, 1e-6)
    }

    @Test
    fun skyAtlasIncludesUpperPortraitThirdStarsAndMilkyWay() {
        val frame = SkyDomeMath.projectSkyAtlas(
            epochMillis = sampleEpochMillis, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = 180.0, viewAltDeg = 42.0, fovDeg = 78.0,
        )
        assertTrue(
            "Upper portrait third (sy in -2.1..-1.35) must contain stars",
            frame.stars.any { it.sy in -2.1..-1.35 },
        )
        val dustPt = SkyDomeMath.projectHorizontalToAtlas(
            altDeg = 60.0, azDeg = 0.0, viewAzDeg = 180.0, viewAltDeg = 58.0, fovDeg = 78.0,
        )
        assertTrue("Dust helper must project upper portrait point", dustPt != null && dustPt.second in -2.1..-1.35)
    }

    @Test
    fun clampsAtlasFovAndFormatsCompassHeadingAndProjectsEcliptic() {
        assertEquals(42.0, SkyDomeMath.clampAtlasFov(18.0), 1e-6)
        assertEquals(86.0, SkyDomeMath.clampAtlasFov(115.0), 1e-6)
        assertEquals(64.0, SkyDomeMath.clampAtlasFov(64.0), 1e-6)

        val wideFrame = SkyDomeMath.projectSkyAtlas(
            epochMillis = sampleEpochMillis, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = 142.0, viewAltDeg = 42.0, fovDeg = 110.0,
        )
        assertEquals(86.0, wideFrame.fovDeg, 1e-6)
        assertTrue("Ecliptic arc should project in southern sky", wideFrame.eclipticRuns.any { it.size >= 2 })
        assertTrue(
            "Milky Way nodes should expose finite galactic longitude",
            wideFrame.milkyWayNodes.filterNotNull().all { it.galLonDeg in 0f..360f },
        )

        assertEquals("ЮВ · 142° · высота 42°", SkyDomeMath.formatCompassHeading(142.0, 42.0, isRu = true))
        assertEquals("SE · 142° · alt 42°", SkyDomeMath.formatCompassHeading(142.0, 42.0, isRu = false))
        assertEquals("С", SkyDomeMath.compassCardinalLabel(359.0, isRu = true))
        assertEquals("N", SkyDomeMath.compassCardinalLabel(0.0, isRu = false))
    }
}
