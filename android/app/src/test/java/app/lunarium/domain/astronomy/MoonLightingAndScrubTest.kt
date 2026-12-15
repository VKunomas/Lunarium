package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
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
}
