package app.lunarium.domain.astronomy

import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.astroCopyFor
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
        for (star in SkyDomeMath.STAR_CATALOG) {
            assertTrue("Invalid RA for ${star.id}: ${star.raHours}", star.raHours in 0.0..24.0)
            assertTrue("Invalid Dec for ${star.id}: ${star.decDeg}", star.decDeg in -90.0..90.0)
        }
        for (c in SkyDomeMath.CONSTELLATIONS) {
            assertTrue("Constellation ${c.id} has no segments", c.segments.isNotEmpty())
            for ((a, b) in c.segments) {
                assertTrue("Missing star id $a in ${c.id}", a in ids)
                assertTrue("Missing star id $b in ${c.id}", b in ids)
            }
        }
        val byId = SkyDomeMath.CONSTELLATIONS.associateBy { it.id }
        fun hasEdge(cid: String, a: String, b: String) = byId[cid]!!.segments.any { (x, y) -> (x == a && y == b) || (x == b && y == a) }
        assertFalse("uma must not use direct dubhe-muscida stick", hasEdge("uma", "uma_dubhe", "uma_muscida"))
        assertFalse("tau must not use direct ain-alcyone stick", hasEdge("tau", "tau_ain", "tau_alcyone"))
        assertTrue("tau_alcyone must stay in catalog", "tau_alcyone" in ids)
        assertTrue(hasEdge("uma", "uma_dubhe", "uma_23") && hasEdge("uma", "uma_23", "uma_muscida"))
        assertTrue(hasEdge("uma", "uma_theta", "uma_iota") && hasEdge("uma", "uma_iota", "uma_kappa"))
        assertTrue(hasEdge("uma", "uma_chi", "uma_psi") && hasEdge("uma", "uma_mu", "uma_lambda"))
        assertTrue(hasEdge("uma", "uma_chi", "uma_nu") && hasEdge("uma", "uma_nu", "uma_xi"))
        assertTrue(hasEdge("per", "per_tau", "per_theta") && hasEdge("per", "per_iota", "per_kappa") && hasEdge("per", "per_eps", "per_xi"))
        assertTrue(hasEdge("ori", "ori_pi2", "ori_pi3") && hasEdge("ori", "ori_betelgeuse", "ori_mu") && hasEdge("ori", "ori_theta", "ori_iota"))
        assertTrue(hasEdge("lyr", "lyr_sulafat", "lyr_delta2") && hasEdge("lyr", "lyr_delta2", "lyr_zeta"))
        assertTrue(hasEdge("sco", "sco_dschubba", "sco_pi"))
        assertTrue(hasEdge("aql", "aql_altair", "aql_delta") && hasEdge("aql", "aql_delta", "aql_lambda") && hasEdge("aql", "aql_okab", "aql_epsilon"))
        assertTrue(hasEdge("cyg", "cyg_fawaris", "cyg_iota") && hasEdge("cyg", "cyg_iota", "cyg_kappa") && hasEdge("cyg", "cyg_gienah", "cyg_zeta"))
        assertTrue(hasEdge("aur", "aur_almaaz", "aur_haedus") && hasEdge("aur", "aur_haedus", "aur_zeta") && hasEdge("aur", "aur_zeta", "aur_almaaz"))
        assertTrue(hasEdge("leo", "leo_regulus", "leo_eta") && hasEdge("leo", "leo_eta", "leo_algieba"))
        assertTrue(hasEdge("tau", "tau_aldebaran", "tau_theta") && hasEdge("tau", "tau_theta", "tau_hyadum1"))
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
        val pHoriz = SkyDomeMath.equatorialToHorizontal(polaris.raHours, polaris.decDeg, 38.0, lst)

        val centered = SkyDomeMath.projectSkyAtlas(
            epochMillis = sampleEpochMillis, latDeg = 38.0, lonDeg = 15.0,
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
        val nearZenith = SkyDomeMath.defaultSkyView(moonAzDeg = 245.0, moonAltDeg = 85.0)
        assertEquals(245.0, nearZenith.azDeg, 1e-6)
        assertEquals(SkyDomeMath.DEFAULT_ATLAS_ALT_DEG, nearZenith.altDeg, 1e-6)

        val high = SkyDomeMath.defaultSkyView(moonAzDeg = 245.0, moonAltDeg = 75.0)
        assertEquals(245.0, high.azDeg, 1e-6)
        assertEquals(SkyDomeMath.DEFAULT_ATLAS_ALT_DEG, high.altDeg, 1e-6)

        val mid = SkyDomeMath.defaultSkyView(moonAzDeg = 112.0, moonAltDeg = 38.0)
        assertEquals(112.0, mid.azDeg, 1e-6)
        assertEquals(SkyDomeMath.DEFAULT_ATLAS_ALT_DEG, mid.altDeg, 1e-6)

        val lowVisible = SkyDomeMath.defaultSkyView(moonAzDeg = 135.0, moonAltDeg = 6.0)
        assertEquals(135.0, lowVisible.azDeg, 1e-6)
        assertEquals(SkyDomeMath.DEFAULT_ATLAS_ALT_DEG, lowVisible.altDeg, 1e-6)

        val low = SkyDomeMath.defaultSkyView(moonAzDeg = 90.0, moonAltDeg = 2.5)
        assertEquals(180.0, low.azDeg, 1e-6)
        assertEquals(SkyDomeMath.DEFAULT_ATLAS_ALT_DEG, low.altDeg, 1e-6)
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
            altDeg = 68.0, azDeg = 0.0, viewAzDeg = 180.0, viewAltDeg = 46.0, fovDeg = 78.0,
        )
        assertTrue("Dust helper must project upper portrait point", dustPt != null && dustPt.second in -2.1..-1.35)
    }

    @Test
    fun clampsAtlasFovAndFormatsCompassHeadingAndProjectsEcliptic() {
        assertEquals(54.0, SkyDomeMath.DEFAULT_ATLAS_FOV_DEG, 1e-6)
        assertEquals(28.0, SkyDomeMath.clampAtlasFov(18.0), 1e-6)
        assertEquals(84.0, SkyDomeMath.clampAtlasFov(115.0), 1e-6)
        assertEquals(64.0, SkyDomeMath.clampAtlasFov(64.0), 1e-6)

        val wideFrame = SkyDomeMath.projectSkyAtlas(
            epochMillis = sampleEpochMillis, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = 142.0, viewAltDeg = 42.0, fovDeg = 110.0,
        )
        assertEquals(84.0, wideFrame.fovDeg, 1e-6)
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

    @Test
    fun horizonAnchoredAltDegLocksHorizonPixelPositionAcrossZoom() {
        assertEquals(18.0, SkyDomeMath.MIN_ATLAS_ALT_DEG, 1e-6)
        assertEquals(60.0, SkyDomeMath.MAX_ATLAS_ALT_DEG, 1e-6)
        assertEquals(38.0, SkyDomeMath.DEFAULT_ATLAS_ALT_DEG, 1e-6)
        assertEquals(SkyDomeMath.MIN_ATLAS_ALT_DEG, SkyDomeMath.clampAtlasAlt(5.0), 1e-6)
        assertEquals(SkyDomeMath.MAX_ATLAS_ALT_DEG, SkyDomeMath.clampAtlasAlt(88.0), 1e-6)
        assertEquals(38.5, SkyDomeMath.clampAtlasAlt(38.5), 1e-6)
        assertEquals(SkyDomeMath.DEFAULT_ATLAS_ALT_DEG, SkyDomeMath.horizonAnchoredAltDeg(SkyDomeMath.DEFAULT_ATLAS_FOV_DEG), 1e-6)

        val defaultPt = SkyDomeMath.projectHorizontalToAtlas(
            altDeg = 0.0, azDeg = 180.0, viewAzDeg = 180.0,
            viewAltDeg = SkyDomeMath.horizonAnchoredAltDeg(SkyDomeMath.DEFAULT_ATLAS_FOV_DEG),
            fovDeg = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG,
        )!!
        for (fov in listOf(28.0, 40.0, 54.0, 70.0, 84.0)) {
            val anchoredAlt = SkyDomeMath.horizonAnchoredAltDeg(fov)
            val pt = SkyDomeMath.projectHorizontalToAtlas(
                altDeg = 0.0, azDeg = 180.0, viewAzDeg = 180.0,
                viewAltDeg = anchoredAlt, fovDeg = fov,
            )
            assertTrue("Horizon center must project at fov=$fov", pt != null)
            assertEquals("Horizon sy must stay pixel-locked at fov=$fov", defaultPt.second, pt!!.second, 1e-4)
        }

        val defaultFrame = SkyDomeMath.projectSkyAtlas(
            epochMillis = sampleEpochMillis, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = 180.0, viewAltDeg = SkyDomeMath.DEFAULT_ATLAS_ALT_DEG, fovDeg = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG,
        )
        val southDefault = defaultFrame.compassPoints.first { it.labelEn == "S" }
        val yFractionOn360x760 = 0.5 + southDefault.sy * (180.0 / 760.0)
        assertTrue("Default 38° horizon with 54° FOV sits in lower viewport (0.78..0.90), was $yFractionOn360x760", yFractionOn360x760 in 0.78..0.90)
    }

    @Test
    fun formatsReadableMoonAltitudeLabelAboveAndBelowHorizon() {
        assertEquals("Луна · 17°", SkyDomeMath.formatMoonAltitudeLabel(17.2, isRu = true))
        assertEquals("Moon · 17°", SkyDomeMath.formatMoonAltitudeLabel(17.2, isRu = false))
        assertEquals("Луна · 12° под горизонтом", SkyDomeMath.formatMoonAltitudeLabel(-12.4, isRu = true))
        assertEquals("Moon · 12° below horizon", SkyDomeMath.formatMoonAltitudeLabel(-12.4, isRu = false))
    }

    @Test
    fun computesVisiblePlanetsIncludingMercuryAndProjectsIntoAtlas() {
        assertTrue(SkyPlanet.entries.contains(SkyPlanet.MERCURY))
        assertEquals("Меркурий", astroCopyFor(AppLanguage.RU).planetName(SkyPlanet.MERCURY))
        assertEquals("Mercury", astroCopyFor(AppLanguage.EN).planetName(SkyPlanet.MERCURY))

        for (planet in SkyPlanet.entries) {
            val horiz = SkyDomeMath.planetHorizontal(planet, sampleEpochMillis, latDeg = 50.0, lonDeg = 15.0)
            assertTrue("$planet alt/az must be finite", horiz.altDeg.isFinite() && horiz.azDeg.isFinite())
            assertTrue("$planet alt out of range: ${horiz.altDeg}", horiz.altDeg in -90.0..90.0)
            assertTrue("$planet az out of range: ${horiz.azDeg}", horiz.azDeg in 0.0..360.0)
        }

        // Check Mercury and bright planets appear above horizon over a 24h window and project when aimed
        val visibleByHour = (0 until 24).map { hr ->
            val t = sampleEpochMillis + hr * 3_600_000L
            t to SkyDomeMath.visiblePlanetsHorizontal(t, latDeg = 50.0, lonDeg = 15.0)
        }
        assertTrue("Mercury must rise above horizon during 24h", visibleByHour.any { (_, list) -> list.any { it.first == SkyPlanet.MERCURY } })
        val (targetTime, targetList) = visibleByHour.first { (_, list) -> list.any { it.second.altDeg >= 15.0 } }
        val targetPlanet = targetList.first { it.second.altDeg >= 15.0 }
        val frame = SkyDomeMath.projectSkyAtlas(
            epochMillis = targetTime, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = targetPlanet.second.azDeg,
            viewAltDeg = SkyDomeMath.clampAtlasAlt(targetPlanet.second.altDeg),
            fovDeg = 78.0,
        )
        assertTrue(
            "Visible planet ${targetPlanet.first} should be present in SkyAtlasFrame.planets",
            frame.planets.any { it.planet == targetPlanet.first && it.altDeg >= 0.0 },
        )
    }

    @Test
    fun continuousHorizonAcrossNorthHasSingleSeamFreeRun() {
        val northFrame = SkyDomeMath.projectSkyAtlas(
            epochMillis = sampleEpochMillis, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = 0.0, viewAltDeg = 38.0, fovDeg = 78.0,
        )
        assertEquals("North-facing horizon must form a single continuous run with zero 0/360 seam", 1, northFrame.horizonRuns.size)
        val run = northFrame.horizonRuns.first()
        assertTrue("Continuous 2-deg horizon run should have dense points (>= 80), had ${run.size}", run.size >= 80)
        assertTrue("Horizon run must extend past left viewport edge", run.first().first < -1.5)
        assertTrue("Horizon run must extend past right viewport edge", run.last().first > 1.5)
        val maxJumpX = run.zipWithNext { a, b -> abs(b.first - a.first) }.maxOrNull() ?: 0.0
        assertTrue("Horizon curve must have no jump/seam across North, max dx=$maxJumpX", maxJumpX < 0.35)
    }

    @Test
    fun moonAndSaturnTrajectoriesPassStrictlyThroughExactCentersAtDtZero() {
        val moonEpoch = (0 until 24).map { sampleEpochMillis + it * 3_600_000L }
            .first { t -> SkyDomeMath.moonHorizontal(t, 50.0, 15.0).altDeg >= 12.0 }
        val moonH = SkyDomeMath.moonHorizontal(moonEpoch, 50.0, 15.0)
        val moonAltView = SkyDomeMath.clampAtlasAlt(moonH.altDeg)
        val moonFrame = SkyDomeMath.projectSkyAtlas(
            epochMillis = moonEpoch, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = moonH.azDeg, viewAltDeg = moonAltView, fovDeg = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG,
        )
        val moonTraj = SkyDomeTrajectoryMath.moonTrajectory(
            epochMillis = moonEpoch, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = moonH.azDeg, viewAltDeg = moonAltView, fovDeg = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG,
        )
        assertTrue("Moon trajectory must have dt=0 center point", moonTraj.centerPoint != null)
        assertEquals(0L, moonTraj.centerPoint!!.dtMillis)
        assertEquals(moonFrame.moon.sx, moonTraj.centerPoint!!.sx, 1e-9)
        assertEquals(moonFrame.moon.sy, moonTraj.centerPoint!!.sy, 1e-9)
        assertTrue(
            "Moon trajectory runs must contain the exact dt=0 Moon center",
            moonTraj.runs.flatten().any { it.dtMillis == 0L && abs(it.sx - moonFrame.moon.sx) < 1e-9 && abs(it.sy - moonFrame.moon.sy) < 1e-9 },
        )

        val saturnEpoch = (0 until 24).map { sampleEpochMillis + it * 3_600_000L }
            .first { t -> SkyDomeMath.planetHorizontal(SkyPlanet.SATURN, t, 50.0, 15.0).altDeg >= 12.0 }
        val saturnH = SkyDomeMath.planetHorizontal(SkyPlanet.SATURN, saturnEpoch, 50.0, 15.0)
        val saturnAltView = SkyDomeMath.clampAtlasAlt(saturnH.altDeg)
        val saturnFrame = SkyDomeMath.projectSkyAtlas(
            epochMillis = saturnEpoch, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = saturnH.azDeg, viewAltDeg = saturnAltView, fovDeg = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG,
        )
        val saturnProj = saturnFrame.planets.first { it.planet == SkyPlanet.SATURN }
        val saturnTraj = SkyDomeTrajectoryMath.planetTrajectory(
            planet = SkyPlanet.SATURN, epochMillis = saturnEpoch, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = saturnH.azDeg, viewAltDeg = saturnAltView, fovDeg = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG,
        )
        assertTrue("Saturn trajectory must have dt=0 center point", saturnTraj.centerPoint != null)
        assertEquals(0L, saturnTraj.centerPoint!!.dtMillis)
        assertEquals(saturnProj.sx, saturnTraj.centerPoint!!.sx, 1e-9)
        assertEquals(saturnProj.sy, saturnTraj.centerPoint!!.sy, 1e-9)
        assertTrue(
            "Saturn trajectory runs must contain the exact dt=0 Saturn center",
            saturnTraj.runs.flatten().any { it.dtMillis == 0L && abs(it.sx - saturnProj.sx) < 1e-9 && abs(it.sy - saturnProj.sy) < 1e-9 },
        )

        val allMoonPts = moonTraj.runs.flatten()
        assertTrue("Moon diurnal arc points must remain above horizon (alt >= 0)", allMoonPts.all { it.altDeg >= -1e-6 })
        val spanHours = (allMoonPts.last().dtMillis - allMoonPts.first().dtMillis) / 3_600_000.0
        assertTrue("Moon diurnal arc must be an open rise-to-set arc (<22h), was ${spanHours}h", spanHours in 2.0..22.0)
    }

    @Test
    fun eclipticAcrossVernalEquinoxHasSingleSeamlessRunWithNoZero360Break() {
        val equinoxEpoch = (0 until 24).map { sampleEpochMillis + it * 3_600_000L }.first { t ->
            val lst = SkyDomeMath.localSiderealDeg(t, 15.0)
            SkyDomeMath.equatorialToHorizontal(0.0, 0.0, 50.0, lst).altDeg >= 25.0
        }
        val lst = SkyDomeMath.localSiderealDeg(equinoxEpoch, 15.0)
        val vernalHoriz = SkyDomeMath.equatorialToHorizontal(0.0, 0.0, 50.0, lst)
        val frame = SkyDomeMath.projectSkyAtlas(
            epochMillis = equinoxEpoch, latDeg = 50.0, lonDeg = 15.0,
            viewAzDeg = vernalHoriz.azDeg, viewAltDeg = vernalHoriz.altDeg, fovDeg = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG,
        )
        assertEquals("Ecliptic across 0°/360° Vernal Equinox must form a single continuous run", 1, frame.eclipticRuns.size)
        val run = frame.eclipticRuns.first()
        assertTrue("Ecliptic run should have dense points (>= 30), had ${run.size}", run.size >= 30)
        val maxStep = run.zipWithNext { a, b -> hypot(b.first - a.first, b.second - a.second) }.maxOrNull() ?: 0.0
        assertTrue("Ecliptic run must have smooth step spacing with zero seam jump, max=$maxStep", maxStep < 0.25)
    }

    @Test
    fun compassHorizonAdaptsToViewportAspectRatioAndSitsAtLowBand() {
        for (ratio in listOf(2.11, 2.222, 2.31)) {
            val sy = SkyDomeMath.compassHorizonAnchorSy(ratio)
            assertTrue("Portrait ratio $ratio should map sy into 1.52..1.75, was $sy", sy in 1.52..1.75)
            for (fov in listOf(SkyDomeMath.DEFAULT_ATLAS_FOV_DEG, SkyDomeMath.COMPASS_START_FOV_DEG)) {
                val alt = SkyDomeMath.compassHorizonAltDeg(fov, ratio)
                val proj = SkyDomeMath.projectHorizontalToAtlas(0.0, 180.0, 180.0, alt, fov)
                assertTrue("Horizon must project for ratio $ratio fov=$fov", proj != null)
                val yFrac = 0.5 + proj!!.second / (2.0 * ratio)
                assertTrue("Horizon yFrac should sit at ~86-88% for ratio $ratio fov=$fov, was $yFrac", yFrac in 0.86..0.88)
            }
        }
        assertEquals(22.0, SkyDomeMath.COMPASS_MIN_FOV_DEG, 1e-6)
        assertEquals(22.0, SkyDomeMath.clampCompassFov(12.0), 1e-6)
        assertEquals(78.0, SkyDomeMath.clampCompassFov(95.0), 1e-6)
        assertEquals(0.85, SkyDomeMath.compassHorizonAnchorSy(1.0), 1e-6)
        assertEquals(0.85, SkyDomeMath.compassHorizonAnchorSy(0.5), 1e-6)
        assertEquals(1.78, SkyDomeMath.compassHorizonAnchorSy(2.8), 1e-6)
        assertEquals(
            SkyDomeMath.compassHorizonAnchorSy(SkyDomeMath.DEFAULT_COMPASS_ASPECT_RATIO),
            SkyDomeMath.compassHorizonAnchorSy(Double.NaN),
            1e-6,
        )
        assertEquals(
            SkyDomeMath.compassHorizonAnchorSy(SkyDomeMath.DEFAULT_COMPASS_ASPECT_RATIO),
            SkyDomeMath.compassHorizonAnchorSy(0.0),
            1e-6,
        )
    }
}
