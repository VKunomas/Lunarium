package app.lunarium.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.sqrt

class SkyMilkyWayProjectionTest {
    @Test
    fun galacticCenterMapsToTextureCenter() {
        val (u, v) = galacticToUv(0f, 0f)
        assertEquals(0.5f, u, 1e-6f)
        assertEquals(0.5f, v, 1e-6f)
    }

    @Test
    fun longitudeSignDecreasesLeftToRight() {
        val (uPos90, v0) = galacticToUv(90f, 0f)
        val (uNeg90, _) = galacticToUv(-90f, 0f)
        val (u270, _) = galacticToUv(270f, 0f)
        val (uLmc, vLmc) = galacticToUv(280f, -33f)

        assertEquals(0.5f, v0, 1e-6f)
        assertEquals(0.25f, uPos90, 1e-6f)
        assertEquals(0.75f, uNeg90, 1e-6f)
        assertEquals(0.75f, u270, 1e-6f)
        assertTrue("Increasing +l moves left (smaller u)", uPos90 < 0.5f)
        assertTrue("LMC at l=280 deg sits right of center", uLmc > 0.5f && vLmc > 0.5f)
        assertEquals(260f / 360f, uLmc, 1e-5f)
    }

    @Test
    fun unwrappedSeamMatches3dDirectionWithoutUvJump() {
        val (uLeftEdge, vLeft) = galacticToUv(180f, 10f)
        val (uRightEdge, vRight) = galacticToUv(-180f, 10f)
        assertEquals(0f, uLeftEdge, 1e-6f)
        assertEquals(1f, uRightEdge, 1e-6f)
        assertEquals(vLeft, vRight, 1e-6f)

        val (exA, eyA, ezA) = galacticToEquatorialVec(180.0, 10.0)
        val (exB, eyB, ezB) = galacticToEquatorialVec(-180.0, 10.0)
        assertEquals(exA, exB, 1e-6f)
        assertEquals(eyA, eyB, 1e-6f)
        assertEquals(ezA, ezB, 1e-6f)

        var prevU = -1f
        for (j in 0..MW_LON_SEGMENTS) {
            val lDeg = 180f - (360f * j / MW_LON_SEGMENTS)
            val (u, _) = galacticToUv(lDeg, 0f)
            assertTrue("Unwrapped u must increase monotonically across seam", u > prevU)
            prevU = u
        }
    }

    @Test
    fun latitudeClampsAtFortyDegrees() {
        val (_, vTopBoundary) = galacticToUv(0f, 40f)
        val (_, vTopClamped) = galacticToUv(0f, 75f)
        val (_, vBotBoundary) = galacticToUv(0f, -40f)
        val (_, vBotClamped) = galacticToUv(0f, -80f)

        assertEquals(0f, vTopBoundary, 1e-6f)
        assertEquals(0f, vTopClamped, 1e-6f)
        assertEquals(1f, vBotBoundary, 1e-6f)
        assertEquals(1f, vBotClamped, 1e-6f)
    }

    @Test
    fun backHemisphereAndBelowHorizonTrianglesAreCulled() {
        assertFalse(shouldCullMilkyWayTriangle(0.45f, 0.50f, 0.32f, 0.25f, 0.30f, 0.18f))
        assertTrue(shouldCullMilkyWayTriangle(0.07f, 0.45f, 0.50f, 0.25f, 0.30f, 0.18f))
        assertTrue(shouldCullMilkyWayTriangle(-0.60f, -0.35f, 0.20f, 0.10f, 0.15f, 0.20f))
        assertTrue(shouldCullMilkyWayTriangle(0.55f, 0.60f, 0.58f, -0.15f, -0.20f, -0.18f))
        assertFalse(shouldCullMilkyWayTriangle(0.55f, 0.60f, 0.58f, -0.15f, -0.05f, 0.02f))
    }

    @Test
    fun galacticToEquatorialVecMatchesGalacticCenterAndNorthPole() {
        val (gx, gy, gz) = galacticToEquatorialVec(0.0, 0.0)
        val gLen = sqrt((gx * gx + gy * gy + gz * gz).toDouble())
        assertEquals(1.0, gLen, 1e-5)
        val raGc = ((atan2(gy.toDouble(), gx.toDouble()) * 180.0 / PI) + 360.0) % 360.0
        val decGc = asin(gz.toDouble()) * 180.0 / PI
        assertEquals(266.4, raGc, 0.5)
        assertEquals(-28.9, decGc, 0.5)

        val (nx, ny, nz) = galacticToEquatorialVec(0.0, 90.0)
        val raNgp = ((atan2(ny.toDouble(), nx.toDouble()) * 180.0 / PI) + 360.0) % 360.0
        val decNgp = asin(nz.toDouble()) * 180.0 / PI
        assertEquals(192.86, raNgp, 0.1)
        assertEquals(27.13, decNgp, 0.1)
    }
}
