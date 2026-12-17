package app.lunarium.domain.astronomy

import app.lunarium.ui.components.LunariumOrreryMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

class K07LibrationAndFeaturesTest {
    private val utc = TimeZone.getTimeZone("UTC")

    private fun utcMs(year: Int, month1: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month1 - 1, day, hour, 0, 0)
        }.timeInMillis

    @Test
    fun catalogIntegrityHasBothMariaAndCratersWithValidCoordinates() {
        val features = LunarFeaturesCatalog.FEATURES
        assertTrue(features.size in 20..24)
        assertEquals(features.size, features.map { it.id }.toSet().size)
        assertTrue(features.count { it.kind == LunarFeatureKind.MARE } >= 8)
        assertTrue(features.count { it.kind == LunarFeatureKind.CRATER } >= 12)
        assertTrue(features.all { it.latDeg in -85.0..85.0 && it.lonDeg in -85.0..85.0 && it.diameterKm > 0 })
        assertEquals("tycho", LunarFeaturesCatalog.byId("tycho")?.id)
        assertEquals("mare_tranquillitatis", LunarFeaturesCatalog.byId("mare_tranquillitatis")?.id)
    }

    @Test
    fun opticalLibrationStaysWithinAstronomicalBoundsOverFullYear() {
        val start = utcMs(2026, 1, 1)
        var minL = Double.MAX_VALUE
        var maxL = -Double.MAX_VALUE
        var minB = Double.MAX_VALUE
        var maxB = -Double.MAX_VALUE
        for (day in 0 until 365) {
            val t = start + day.toLong() * MoonEphemerisTables.MS_PER_DAY_LONG
            val lib = LunarLibrationAndBinocularsMath.computeLibration(t)
            assertTrue("lDeg out of bounds: ${lib.librationLonDeg}", abs(lib.librationLonDeg) <= 8.5)
            assertTrue("bDeg out of bounds: ${lib.librationLatDeg}", abs(lib.librationLatDeg) <= 7.0)
            minL = minOf(minL, lib.librationLonDeg)
            maxL = maxOf(maxL, lib.librationLonDeg)
            minB = minOf(minB, lib.librationLatDeg)
            maxB = maxOf(maxB, lib.librationLatDeg)
        }
        assertTrue("Expected longitudinal libration swing > 8 deg", maxL - minL > 8.0)
        assertTrue("Expected latitudinal libration swing > 8 deg", maxB - minB > 8.0)
    }

    @Test
    fun subsolarLongitudeMatchesPrimaryLunarQuartersAndTerminatorCraters() {
        val base = utcMs(2026, 4, 1)
        val newMs = MoonCalculator.nextPhase(base, MoonQuarter.NEW)!!
        val fqMs = MoonCalculator.nextPhase(newMs, MoonQuarter.FIRST_QUARTER)!!
        val fullMs = MoonCalculator.nextPhase(fqMs, MoonQuarter.FULL)!!
        val lqMs = MoonCalculator.nextPhase(fullMs, MoonQuarter.LAST_QUARTER)!!

        val fqLib = LunarLibrationAndBinocularsMath.computeLibration(fqMs)
        val fullLib = LunarLibrationAndBinocularsMath.computeLibration(fullMs)
        val lqLib = LunarLibrationAndBinocularsMath.computeLibration(lqMs)

        assertTrue("First Quarter sunLon ~ +90, got ${fqLib.subsolarLonDeg}", fqLib.subsolarLonDeg in 78.0..102.0)
        assertTrue("Full Moon sunLon ~ 0, got ${fullLib.subsolarLonDeg}", abs(fullLib.subsolarLonDeg) <= 12.0)
        assertTrue("Last Quarter sunLon ~ -90, got ${lqLib.subsolarLonDeg}", lqLib.subsolarLonDeg in -102.0..-78.0)

        val fqTargets = LunarLibrationAndBinocularsMath.visibleInBinoculars(fqMs, limit = 10)
        val fqCraters = fqTargets.filter { it.visibilityKind == BinocularVisibilityKind.TERMINATOR_SHADOW }
        assertTrue(fqCraters.isNotEmpty())
        assertTrue(fqCraters.all { it.isMorningTerminator })

        val lqTargets = LunarLibrationAndBinocularsMath.visibleInBinoculars(lqMs, limit = 10)
        val lqCraters = lqTargets.filter { it.visibilityKind == BinocularVisibilityKind.TERMINATOR_SHADOW }
        assertTrue(lqCraters.isNotEmpty())
        assertTrue(lqCraters.any { !it.isMorningTerminator })
    }

    @Test
    fun projectedFeaturesStayInsideNormalizedDiskRadius() {
        val proj = LunarLibrationAndBinocularsMath.projectCatalog(utcMs(2026, 6, 15))
        assertEquals(LunarFeaturesCatalog.FEATURES.size, proj.size)
        val maxR = MoonLighting.DISK_RADIUS_RATIO + 1e-6
        assertTrue(proj.all { kotlin.math.hypot(it.nx, it.ny) <= maxR && it.visibleZ > 0.0 })
    }

    @Test
    fun moonDanceFramesSpanFullSynodicMonthWithRealScaleAndLibration() {
        val frames = LunarLibrationAndBinocularsMath.generateMoonDanceFrames(utcMs(2026, 5, 1), frameCount = 60)
        assertEquals(60, frames.size)
        assertEquals(0.0, frames.first().offsetDays, 1e-6)
        assertTrue(frames.last().offsetDays in 28.5..29.6)
        assertTrue(frames.all { it.scaleFactor in 0.90..1.10 })
        val minScale = frames.minOf { it.scaleFactor }
        val maxScale = frames.maxOf { it.scaleFactor }
        assertTrue("Expected breathing scale diff > 0.05, got ${maxScale - minScale}", maxScale - minScale > 0.05)
        assertTrue(frames.any { it.illum > 0.97 } && frames.any { it.illum < 0.03 })
    }

    @Test
    fun staticTextureProjectionLocksCoordinatesAcrossLibrationsWhileTrackingSolarPhase() {
        val base = utcMs(2026, 4, 1)
        val fqMs = MoonCalculator.nextPhase(base, MoonQuarter.FIRST_QUARTER)!!
        val lqMs = MoonCalculator.nextPhase(fqMs, MoonQuarter.LAST_QUARTER)!!
        val libFq = LunarLibrationAndBinocularsMath.computeLibration(fqMs)
        val libLq = LunarLibrationAndBinocularsMath.computeLibration(lqMs)
        assertTrue(abs(libFq.librationLonDeg - libLq.librationLonDeg) > 1.0)

        val projFq = LunarLibrationAndBinocularsMath.projectCatalogForStaticTexture(fqMs)
        val projLq = LunarLibrationAndBinocularsMath.projectCatalogForStaticTexture(lqMs)
        assertEquals(LunarFeaturesCatalog.ALL.size, projFq.size)
        assertEquals(projFq.size, projLq.size)

        for (i in projFq.indices) {
            val a = projFq[i]
            val b = projLq[i]
            assertEquals(a.feature.id, b.feature.id)
            assertEquals(a.nx, b.nx, 1e-12)
            assertEquals(a.ny, b.ny, 1e-12)
            assertEquals(a.visibleZ, b.visibleZ, 1e-12)
            val expectedNx = kotlin.math.cos(a.feature.latDeg * MoonEphemerisTables.D2R) *
                kotlin.math.sin(a.feature.lonDeg * MoonEphemerisTables.D2R)
            val expectedNy = -kotlin.math.sin(a.feature.latDeg * MoonEphemerisTables.D2R)
            assertEquals(expectedNx, a.nx, 1e-12)
            assertEquals(expectedNy, a.ny, 1e-12)
        }

        val crisiumFq = projFq.first { it.feature.id == "mare_crisium" }
        val crisiumLq = projLq.first { it.feature.id == "mare_crisium" }
        assertTrue("Expected Mare Crisium sunlit at FQ", crisiumFq.solarAltDeg > 15.0)
        assertTrue("Expected Mare Crisium in night at LQ", crisiumLq.solarAltDeg < -15.0)
    }

    @Test
    fun lunariumOrreryMathMatchesSunLeft3dOrbitAndApsisDistances() {
        val perigeePhases = listOf(0.0, 0.20, 0.50, 0.73)
        for (pPhase in perigeePhases) {
            val newMoon = LunariumOrreryMath.orbitPoint(phase = 0.0, perigeePhase = pPhase)
            assertTrue("New Moon must be toward left Sun (x < 0), got ${newMoon.x}", newMoon.x < 0f)
            assertEquals(0f, newMoon.z, 1e-5f)

            val fullMoon = LunariumOrreryMath.orbitPoint(phase = 0.5, perigeePhase = pPhase)
            assertTrue("Full Moon must be opposite Sun (x > 0), got ${fullMoon.x}", fullMoon.x > 0f)
            assertEquals(0f, fullMoon.z, 1e-5f)

            val firstQuarter = LunariumOrreryMath.orbitPoint(phase = 0.25, perigeePhase = pPhase)
            assertTrue("First Quarter must be in front (z > 0), got ${firstQuarter.z}", firstQuarter.z > 0f)
            assertTrue(firstQuarter.inFront)
            assertTrue("Expected larger perspective scale in front, got ${firstQuarter.perspectiveScale}", firstQuarter.perspectiveScale > 1.0f)

            val lastQuarter = LunariumOrreryMath.orbitPoint(phase = 0.75, perigeePhase = pPhase)
            assertTrue("Last Quarter must be behind (z < 0), got ${lastQuarter.z}", lastQuarter.z < 0f)
            assertFalse(lastQuarter.inFront)
            assertTrue("Expected smaller perspective scale behind, got ${lastQuarter.perspectiveScale}", lastQuarter.perspectiveScale < 1.0f)

            val atPerigee = LunariumOrreryMath.orbitPoint(phase = pPhase, perigeePhase = pPhase)
            val apogeePhase = (pPhase + 0.5) % 1.0
            val atApogee = LunariumOrreryMath.orbitPoint(phase = apogeePhase, perigeePhase = pPhase)
            val perigeeDist3d = kotlin.math.sqrt(atPerigee.x * atPerigee.x + atPerigee.y * atPerigee.y + atPerigee.z * atPerigee.z)
            val apogeeDist3d = kotlin.math.sqrt(atApogee.x * atApogee.x + atApogee.y * atApogee.y + atApogee.z * atApogee.z)
            assertTrue("Perigee radius ${atPerigee.radius} must be < Apogee radius ${atApogee.radius}", atPerigee.radius < atApogee.radius)
            assertTrue("3D Perigee dist $perigeeDist3d must be < Apogee dist $apogeeDist3d", perigeeDist3d < apogeeDist3d)
        }

        // Verify wraparound phase interpolation never jumps backward across 0.99 -> 0.01
        val midWrap = LunariumOrreryMath.lerpPhase(0.99, 0.01, 0.5)
        assertEquals(0.0, midWrap, 1e-6)
        val quarterWrap = LunariumOrreryMath.lerpPhase(0.99, 0.01, 0.25)
        assertEquals(0.995, quarterWrap, 1e-6)

        // Verify raw phase at quarters is not double-shifted by keplerTruePhase when perigee is at 0.0
        val fqSym = LunariumOrreryMath.orbitPoint(phase = 0.25, perigeePhase = 0.0)
        val lqSym = LunariumOrreryMath.orbitPoint(phase = 0.75, perigeePhase = 0.0)
        assertEquals(fqSym.radius, lqSym.radius, 1e-5f)

        // Verify 3D orbitPoint wrap continuity across 0.999 -> 0.001
        for (pPhase in perigeePhases) {
            val beforeWrap = LunariumOrreryMath.orbitPoint(phase = 0.999, perigeePhase = pPhase)
            val afterWrap = LunariumOrreryMath.orbitPoint(phase = 0.001, perigeePhase = pPhase)
            val d3 = kotlin.math.sqrt(
                (afterWrap.x - beforeWrap.x) * (afterWrap.x - beforeWrap.x) +
                    (afterWrap.y - beforeWrap.y) * (afterWrap.y - beforeWrap.y) +
                    (afterWrap.z - beforeWrap.z) * (afterWrap.z - beforeWrap.z),
            )
            assertTrue("Expected smooth 3D wrap across 0.999->0.001, got dist=$d3", d3 < 0.02f)
        }
    }

    @Test
    fun periodicDanceFramesWrapSeamlesslyAcrossBoundary() {
        for (anchor in listOf(utcMs(2026, 5, 1), utcMs(2026, 4, 24))) {
            val frames = LunariumOrreryMath.periodicDanceFrames(anchor, frameCount = 60)
            assertEquals(60, frames.size)
            assertTrue("Cycle should open near Full Moon, got illum=${frames.first().illum}", frames.first().illum > 0.97)
            for (i in frames.indices) {
                val cur = frames[i]
                val next = frames[(i + 1) % frames.size]
                val phaseStep = LunariumOrreryMath.positiveMod(next.phase - cur.phase, 1.0)
                assertTrue("Non-smooth phase step at idx=$i: $phaseStep", phaseStep in 0.008..0.026)
                assertTrue("Scale jump at idx=$i", abs(next.scaleFactor - cur.scaleFactor) < 0.015)
                assertTrue("Libration lon jump at idx=$i", abs(next.librationLonDeg - cur.librationLonDeg) < 1.3)
                assertTrue("Libration lat jump at idx=$i", abs(next.librationLatDeg - cur.librationLatDeg) < 1.3)
            }
        }
    }
}
