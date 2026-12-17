package app.lunarium.domain.astronomy

import app.lunarium.ui.sky.EARTH_SYNODIC_MONTH_DAYS
import app.lunarium.ui.sky.computeEarthOrbitPose
import app.lunarium.ui.sky.oppositeEarthPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoonLightingAndScrubTest {
    @Test
    fun fullMoonHasZeroShadowAcrossInterior() {
        val light = MoonLighting.lightDirection(phase = 0.5, illum = 1.0)
        assertEquals(0.0, light.lx, 1e-9)
        assertEquals(1.0, light.lz, 1e-9)

        val centerAlpha = MoonLighting.shadowAlphaAt(nx = 0.0, nz = 1.0, edgeFactor = 0.0, lx = light.lx, lz = light.lz)
        val limbAlpha = MoonLighting.shadowAlphaAt(nx = 0.8, nz = 0.6, edgeFactor = 0.0, lx = light.lx, lz = light.lz)
        assertEquals(0.0, centerAlpha, 1e-9)
        assertEquals(0.0, limbAlpha, 1e-9)
    }

    @Test
    fun newMoonRespectsEarthshineFloorAcrossInterior() {
        val light = MoonLighting.lightDirection(phase = 0.0, illum = 0.0)
        assertEquals(0.0, light.lx, 1e-9)
        assertEquals(-1.0, light.lz, 1e-9)

        val expectedMaxAlpha = 1.0 - MoonLighting.EARTHSHINE_FLOOR
        val centerAlpha = MoonLighting.shadowAlphaAt(nx = 0.0, nz = 1.0, edgeFactor = 0.0, lx = light.lx, lz = light.lz)
        val limbAlpha = MoonLighting.shadowAlphaAt(nx = -0.5, nz = 0.866, edgeFactor = 0.0, lx = light.lx, lz = light.lz)
        assertEquals(expectedMaxAlpha, centerAlpha, 1e-9)
        assertEquals(expectedMaxAlpha, limbAlpha, 1e-9)
    }

    @Test
    fun firstAndLastQuarterAreSymmetricWaxingRightWaningLeft() {
        val firstQuarter = MoonLighting.lightDirection(phase = 0.25, illum = 0.5)
        val lastQuarter = MoonLighting.lightDirection(phase = 0.75, illum = 0.5)
        assertEquals(1.0, firstQuarter.lx, 1e-9)
        assertEquals(-1.0, lastQuarter.lx, 1e-9)
        assertEquals(0.0, firstQuarter.lz, 1e-9)
        assertEquals(0.0, lastQuarter.lz, 1e-9)

        val waxingRight = MoonLighting.shadowAlphaAt(nx = 0.6, nz = 0.8, edgeFactor = 0.0, lx = firstQuarter.lx, lz = firstQuarter.lz)
        val waxingLeft = MoonLighting.shadowAlphaAt(nx = -0.6, nz = 0.8, edgeFactor = 0.0, lx = firstQuarter.lx, lz = firstQuarter.lz)
        assertEquals(0.0, waxingRight, 1e-9)
        assertEquals(1.0 - MoonLighting.EARTHSHINE_FLOOR, waxingLeft, 1e-9)

        val waningLeft = MoonLighting.shadowAlphaAt(nx = -0.6, nz = 0.8, edgeFactor = 0.0, lx = lastQuarter.lx, lz = lastQuarter.lz)
        val waningRight = MoonLighting.shadowAlphaAt(nx = 0.6, nz = 0.8, edgeFactor = 0.0, lx = lastQuarter.lx, lz = lastQuarter.lz)
        assertEquals(0.0, waningLeft, 1e-9)
        assertEquals(1.0 - MoonLighting.EARTHSHINE_FLOOR, waningRight, 1e-9)
    }

    @Test
    fun rimAntialiasingAndCompositeDiskMaskBoundariesHold() {
        val geo = MoonLighting.createSphereGeometry(64)
        val cornerKind = geo.kind[0].toInt()
        val centerIdx = 32 * 64 + 32
        assertEquals(0, cornerKind)
        assertEquals(0f, geo.rimAlpha[0], 1e-6f)
        assertEquals(1, geo.kind[centerIdx].toInt())
        assertEquals(1f, geo.rimAlpha[centerIdx], 1e-6f)

        val edgeFeathered = MoonLighting.shadowAlphaAt(nx = 0.0, nz = 1.0, edgeFactor = 1.0, lx = 0.0, lz = 1.0)
        assertEquals(1.0, edgeFeathered, 1e-9)

        val basePixels = IntArray(64 * 64) { 0xFFFFFFFF.toInt() }
        val outPixels = IntArray(64 * 64)
        MoonLighting.renderCompositeDisk(geo, basePixels, outPixels, phase = 0.5, illum = 1.0)
        assertEquals(0, outPixels[0])
        assertEquals(0xFFFFFFFF.toInt(), outPixels[centerIdx])
    }

    @Test
    fun cubicEaseInOutAndDragMappingMatchMoonAppJs() {
        assertEquals(0.0, MoonLighting.cubicEaseInOut(-0.2), 1e-9)
        assertEquals(0.0, MoonLighting.cubicEaseInOut(0.0), 1e-9)
        assertEquals(0.0625, MoonLighting.cubicEaseInOut(0.25), 1e-9)
        assertEquals(0.5, MoonLighting.cubicEaseInOut(0.5), 1e-9)
        assertEquals(0.9375, MoonLighting.cubicEaseInOut(0.75), 1e-9)
        assertEquals(1.0, MoonLighting.cubicEaseInOut(1.0), 1e-9)
        assertEquals(1.0, MoonLighting.cubicEaseInOut(1.5), 1e-9)

        assertTrue(MoonLighting.dragDeltaToDays(-100f, 50f) > 0.0)
        assertEquals(2.0, MoonLighting.dragDeltaToDays(-100f, 50f), 1e-6)
        assertEquals(-2.0, MoonLighting.dragDeltaToDays(100f, 50f), 1e-6)
    }

    @Test
    fun earthOrbitIsMonotonicLeftToRightAcrossSynodicCyclesAndNeverBounces() {
        val rest = computeEarthOrbitPose(scrubOffsetDays = 0.0, moonPhase = 0.25, idleSec = 0f)
        assertTrue(rest.visible)
        assertFalse(rest.inFront)
        assertTrue("Expected Earth right of Moon at rest, got ${rest.offsetXFrac}", rest.offsetXFrac > 0.20f)
        assertTrue("Expected Moon shifted left opposite Earth at rest, got ${rest.moonBaryX}", rest.moonBaryX < 0f)

        var prevVisible = false
        var prevX = Float.NEGATIVE_INFINITY
        var sawVisible = false
        var sawRearArc = false
        var minVisibleX = Float.POSITIVE_INFINITY
        var maxVisibleX = Float.NEGATIVE_INFINITY

        for (step in -120..240) {
            val days = step * 0.25
            val pose = computeEarthOrbitPose(scrubOffsetDays = days, moonPhase = 0.25, idleSec = 0f)
            assertFalse("Earth must never render in front of Moon", pose.inFront)
            assertTrue("scale ${pose.scale} out of [0.88, 1.04]", pose.scale in 0.88f..1.04f)
            if (pose.visible) {
                sawVisible = true
                if (pose.offsetXFrac < minVisibleX) minVisibleX = pose.offsetXFrac
                if (pose.offsetXFrac > maxVisibleX) maxVisibleX = pose.offsetXFrac
                if (prevVisible) {
                    assertTrue(
                        "Earth moved backward at days=$days: prevX=$prevX -> nextX=${pose.offsetXFrac}",
                        pose.offsetXFrac > prevX,
                    )
                }
                prevX = pose.offsetXFrac
            } else {
                sawRearArc = true
                assertEquals(0f, pose.alpha, 1e-6f)
                assertEquals(0f, pose.moonBaryX, 1e-6f)
                assertEquals(0f, pose.moonBaryY, 1e-6f)
            }
            prevVisible = pose.visible
        }
        assertTrue(sawVisible && sawRearArc)
        assertTrue("Expected left edge sweep < -0.58f, got $minVisibleX", minVisibleX < -0.58f)
        assertTrue("Expected right edge sweep > 0.58f, got $maxVisibleX", maxVisibleX > 0.58f)
    }

    @Test
    fun moonBarycenterOpposesEarthAndMatchesSynodicPeriod() {
        var sawLeftHalf = false
        var sawRightHalf = false
        for (step in 0..120) {
            val days = step * 0.25
            val p = computeEarthOrbitPose(scrubOffsetDays = days, moonPhase = 0.4, idleSec = 0f)
            val nextCycle = computeEarthOrbitPose(
                scrubOffsetDays = days + EARTH_SYNODIC_MONTH_DAYS,
                moonPhase = 0.4,
                idleSec = 0f,
            )
            assertEquals(p.visible, nextCycle.visible)
            assertEquals(p.offsetXFrac, nextCycle.offsetXFrac, 1e-5f)
            assertEquals(p.moonBaryX, nextCycle.moonBaryX, 1e-5f)
            if (p.visible && p.offsetXFrac < -0.05f) {
                sawLeftHalf = true
                assertTrue("Moon should shift right when Earth is left (x=${p.offsetXFrac}, bary=${p.moonBaryX})", p.moonBaryX > 0f)
            } else if (p.visible && p.offsetXFrac > 0.05f) {
                sawRightHalf = true
                assertTrue("Moon should shift left when Earth is right (x=${p.offsetXFrac}, bary=${p.moonBaryX})", p.moonBaryX < 0f)
            }
        }
        assertTrue(sawLeftHalf && sawRightHalf)
    }

    @Test
    fun oppositeEarthPhaseAndPoseWrapSmoothlyAcrossSynodicBoundary() {
        val before = oppositeEarthPhase(0.999)
        val after = oppositeEarthPhase(0.001)
        val delta = ((after - before + 1.0) % 1.0)
        assertEquals(0.002, delta, 1e-6)

        val endPose = computeEarthOrbitPose(scrubOffsetDays = EARTH_SYNODIC_MONTH_DAYS - 0.01, moonPhase = 0.999, idleSec = 0f)
        val startPose = computeEarthOrbitPose(scrubOffsetDays = 0.01, moonPhase = 0.001, idleSec = 0f)
        assertEquals(endPose.visible, startPose.visible)
        assertTrue(kotlin.math.abs(startPose.offsetXFrac - endPose.offsetXFrac) < 0.02f)
    }
}
