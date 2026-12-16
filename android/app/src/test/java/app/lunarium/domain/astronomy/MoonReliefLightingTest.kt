package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt
import kotlin.math.sqrt

class MoonReliefLightingTest {
    private fun packRgb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    private fun encodeNormal(nx: Double, ny: Double, nz: Double): Int {
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        val r = (((nx / len) * 0.5 + 0.5) * 255.0).roundToInt().coerceIn(0, 255)
        val g = (((ny / len) * 0.5 + 0.5) * 255.0).roundToInt().coerceIn(0, 255)
        val b = (((nz / len) * 0.5 + 0.5) * 255.0).roundToInt().coerceIn(0, 255)
        return packRgb(r, g, b)
    }

    private fun luma(argb: Int): Double {
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        return (r + g + b) / 3.0
    }

    @Test
    fun fullMoonIsBrightAndOutsideDiskHasZeroAlpha() {
        val size = 64
        val geo = MoonLighting.createSphereGeometry(size)
        val albedo = IntArray(size * size) { packRgb(200, 200, 200) }
        val normals = IntArray(size * size) { i ->
            encodeNormal(geo.nx[i].toDouble(), 0.0, geo.nz[i].toDouble().coerceAtLeast(0.01))
        }
        val out = IntArray(size * size)

        MoonReliefLighting.renderReliefDisk(geo, albedo, normals, out, phase = 0.5, illum = 1.0)

        assertEquals(0, (out[0] ushr 24) and 0xFF)
        assertEquals(0, out[0])

        val centerIdx = 32 * size + 32
        assertEquals(255, (out[centerIdx] ushr 24) and 0xFF)
        assertTrue(luma(out[centerIdx]) >= 198.0)

        val limbIdx = 32 * size + 48
        assertTrue(luma(out[limbIdx]) >= 185.0)
    }

    @Test
    fun newMoonClampsInteriorToEarthshineDarkness() {
        val size = 64
        val geo = MoonLighting.createSphereGeometry(size)
        val albedo = IntArray(size * size) { packRgb(200, 200, 200) }
        val normals = IntArray(size * size) { encodeNormal(0.6, 0.0, 0.8) }
        val out = IntArray(size * size)

        MoonReliefLighting.renderReliefDisk(geo, albedo, normals, out, phase = 0.0, illum = 0.0)

        val centerIdx = 32 * size + 32
        val expectedR = (200 * MoonLighting.EARTHSHINE_FLOOR + MoonLighting.SHADOW_R * (1.0 - MoonLighting.EARTHSHINE_FLOOR)).roundToInt()
        val actualR = (out[centerIdx] ushr 16) and 0xFF
        assertTrue(kotlin.math.abs(actualR - expectedR) <= 2)
        assertTrue(luma(out[centerIdx]) < 45.0)
    }

    @Test
    fun firstQuarterTerminatorShowsSharpCraterReliefContrast() {
        val size = 65
        val geo = MoonLighting.createSphereGeometry(size)
        val centerIdx = 32 * size + 32 // sx ~= 0, sz ~= 1 right on terminator
        val albedo = IntArray(size * size) { packRgb(180, 180, 180) }
        val outSunlitRim = IntArray(size * size)
        val outShadowWall = IntArray(size * size)

        val eastTiltedNormals = IntArray(size * size) { encodeNormal(0.65, 0.0, 0.76) }
        val westTiltedNormals = IntArray(size * size) { encodeNormal(-0.65, 0.0, 0.76) }

        MoonReliefLighting.renderReliefDisk(geo, albedo, eastTiltedNormals, outSunlitRim, phase = 0.25, illum = 0.5)
        MoonReliefLighting.renderReliefDisk(geo, albedo, westTiltedNormals, outShadowWall, phase = 0.25, illum = 0.5)

        val sunlitLuma = luma(outSunlitRim[centerIdx])
        val shadowLuma = luma(outShadowWall[centerIdx])
        assertTrue("Expected sunlit East rim ($sunlitLuma) >> shadowed West wall ($shadowLuma)", sunlitLuma > shadowLuma + 120.0)
        assertTrue("Shadowed crater wall should fall near earthshine ($shadowLuma)", shadowLuma < 45.0)
    }

    @Test
    fun subsolarLatitudeTiltsNorthSouthCraterRelief() {
        val size = 65
        val geo = MoonLighting.createSphereGeometry(size)
        val centerIdx = 32 * size + 32
        val albedo = IntArray(size * size) { packRgb(180, 180, 180) }
        val outNorth = IntArray(size * size)
        val outSouth = IntArray(size * size)
        val northTiltedNormals = IntArray(size * size) { encodeNormal(0.0, 0.6, 0.8) }

        MoonReliefLighting.renderReliefDisk(
            geo, albedo, northTiltedNormals, outNorth,
            phase = 0.25, illum = 0.5, subsolarLatDeg = 12.0,
        )
        MoonReliefLighting.renderReliefDisk(
            geo, albedo, northTiltedNormals, outSouth,
            phase = 0.25, illum = 0.5, subsolarLatDeg = -12.0,
        )

        assertTrue(luma(outNorth[centerIdx]) > luma(outSouth[centerIdx]) + 40.0)
    }
}
