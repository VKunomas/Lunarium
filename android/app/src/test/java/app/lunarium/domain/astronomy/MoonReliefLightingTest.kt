package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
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
        assertTrue(abs(actualR - expectedR) <= 2)
        assertTrue(luma(out[centerIdx]) < 45.0)
    }

    @Test
    fun firstQuarterTerminatorShowsSharpCraterReliefContrast() {
        val size = 65
        val geo = MoonLighting.createSphereGeometry(size)
        val centerIdx = 32 * size + 32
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

    @Test
    fun crispTerminatorTransitionAndBidirectionalSunlitCraterContrast() {
        val size = 129
        val geo = MoonLighting.createSphereGeometry(size)
        val albedo = IntArray(size * size) { packRgb(180, 180, 180) }
        val flatNormals = IntArray(size * size) { i ->
            encodeNormal(geo.nx[i].toDouble(), 0.0, geo.nz[i].toDouble().coerceAtLeast(0.01))
        }
        val outFlat = IntArray(size * size)
        MoonReliefLighting.renderReliefDisk(geo, albedo, flatNormals, outFlat, phase = 0.25, illum = 0.5)

        // Just past macro terminator on night side (nx ~= -0.04) should already fall to earthshine
        val nightSideIdx = 64 * size + 61
        assertTrue("Expected crisp night side luma < 45, got ${luma(outFlat[nightSideIdx])}", luma(outFlat[nightSideIdx]) < 45.0)
        // Just inside sunlit side (nx ~= +0.05) should be brightly lit
        val daySideIdx = 64 * size + 68
        assertTrue("Expected crisp day side luma > 165, got ${luma(outFlat[daySideIdx])}", luma(outFlat[daySideIdx]) > 165.0)

        // On sunlit East hemisphere (sx ~= 0.50), verify BOTH rim highlight AND anti-solar wall darkening
        val sunlitIdx = 64 * size + 95
        val rimNormals = IntArray(size * size) { encodeNormal(0.90, 0.0, 0.44) }
        val shadowWallNormals = IntArray(size * size) { encodeNormal(0.12, 0.0, 0.99) }
        val outRim = IntArray(size * size)
        val outWall = IntArray(size * size)
        MoonReliefLighting.renderReliefDisk(geo, albedo, rimNormals, outRim, phase = 0.25, illum = 0.5)
        MoonReliefLighting.renderReliefDisk(geo, albedo, shadowWallNormals, outWall, phase = 0.25, illum = 0.5)

        val flatLuma = luma(outFlat[sunlitIdx])
        val rimLuma = luma(outRim[sunlitIdx])
        val wallLuma = luma(outWall[sunlitIdx])
        assertTrue("Sunlit crater rim ($rimLuma) must brighten over flat ($flatLuma)", rimLuma > flatLuma + 12.0)
        assertTrue("Anti-solar crater wall ($wallLuma) must darken below flat ($flatLuma)", wallLuma < flatLuma - 15.0)
    }

    @Test
    fun mismatchedAlbedoAndNormalDimensionsSampleWithoutDistortion() {
        val albedoSize = 128
        val normalSize = 64
        val geo = MoonLighting.createSphereGeometry(albedoSize)
        val albedo = IntArray(albedoSize * albedoSize) { packRgb(180, 180, 180) }

        val fullNormals = IntArray(albedoSize * albedoSize) { i ->
            val nx = geo.nx[i].toDouble()
            val tilt = if (nx > 0.0) 0.45 else -0.45
            encodeNormal((nx + tilt).coerceIn(-0.95, 0.95), 0.0, 0.8)
        }
        val halfGeo = MoonLighting.createSphereGeometry(normalSize)
        val halfNormals = IntArray(normalSize * normalSize) { i ->
            val nx = halfGeo.nx[i].toDouble()
            val tilt = if (nx > 0.0) 0.45 else -0.45
            encodeNormal((nx + tilt).coerceIn(-0.95, 0.95), 0.0, 0.8)
        }

        val outMatched = IntArray(albedoSize * albedoSize)
        val outMismatched = IntArray(albedoSize * albedoSize)
        MoonReliefLighting.renderReliefDisk(geo, albedo, fullNormals, outMatched, phase = 0.25, illum = 0.5)
        MoonReliefLighting.renderReliefDisk(
            geo, albedo, halfNormals, outMismatched,
            phase = 0.25, illum = 0.5, normalSizePx = normalSize,
        )

        // Compare well inside both hemispheres away from the central step discontinuity
        for (y in listOf(40, 64, 88)) {
            for (x in listOf(40, 50, 78, 88)) {
                val idx = y * albedoSize + x
                val diff = abs(luma(outMatched[idx]) - luma(outMismatched[idx]))
                assertTrue("Mismatch at ($x,$y): diff=$diff", diff <= 4.0)
            }
        }
    }

    @Test
    fun renderReliefBandMatchesRenderReliefDiskPixelForPixel() {
        val size = 129
        val normalSize = 64
        val geo = MoonLighting.createSphereGeometry(size)
        val albedo = IntArray(size * size) { i -> packRgb(120 + (i % 80), 130 + (i % 70), 140 + (i % 60)) }
        val normalGeo = MoonLighting.createSphereGeometry(normalSize)
        val normals = IntArray(normalSize * normalSize) { i ->
            encodeNormal(normalGeo.nx[i].toDouble(), 0.15, normalGeo.nz[i].toDouble().coerceAtLeast(0.05))
        }
        val expected = IntArray(size * size)
        MoonReliefLighting.renderReliefDisk(
            geo, albedo, normals, expected,
            phase = 0.25, illum = 0.5, subsolarLatDeg = 5.0, reliefStrength = 1.42f, normalSizePx = normalSize,
        )

        val actual = IntArray(size * size)
        var y = 0
        val stripRows = 32
        while (y < size) {
            val rows = minOf(stripRows, size - y)
            val band = albedo.copyOfRange(y * size, (y + rows) * size)
            MoonReliefLighting.renderReliefBand(
                size, y, y + rows, band, normals, normalSize,
                phase = 0.25, illum = 0.5, subsolarLatDeg = 5.0, reliefStrength = 1.42f,
            )
            band.copyInto(actual, destinationOffset = y * size)
            y += rows
        }
        for (i in expected.indices) {
            assertEquals("Pixel mismatch at $i", expected[i], actual[i])
        }
    }

    @Test
    fun sunlitSteepAntiSolarCraterWallStaysPhotographicWithoutCrushingToBlack() {
        val size = 129
        val geo = MoonLighting.createSphereGeometry(size)
        val albedo = IntArray(size * size) { packRgb(180, 180, 180) }
        val flatNormals = IntArray(size * size) { i ->
            encodeNormal(geo.nx[i].toDouble(), 0.0, geo.nz[i].toDouble().coerceAtLeast(0.01))
        }
        val steepAntiSolarNormals = IntArray(size * size) { encodeNormal(-0.65, 0.0, 0.76) }
        val outFlat = IntArray(size * size)
        val outSteep = IntArray(size * size)
        val outSteepTelescope = IntArray(size * size)

        MoonReliefLighting.renderReliefDisk(geo, albedo, flatNormals, outFlat, phase = 0.25, illum = 0.5)
        MoonReliefLighting.renderReliefDisk(geo, albedo, steepAntiSolarNormals, outSteep, phase = 0.25, illum = 0.5)
        MoonReliefLighting.renderReliefDisk(
            geo, albedo, steepAntiSolarNormals, outSteepTelescope,
            phase = 0.25, illum = 0.5, reliefStrength = 1.05f,
        )

        val sunlitIdx = 64 * size + 95 // sx ~= 0.50 at first quarter
        val flatLuma = luma(outFlat[sunlitIdx])
        val steepLuma = luma(outSteep[sunlitIdx])
        val steepTelescopeLuma = luma(outSteepTelescope[sunlitIdx])

        assertTrue("Steep anti-solar wall ($steepLuma) must darken below flat ($flatLuma)", steepLuma < flatLuma - 15.0)
        assertTrue("Steep anti-solar wall ($steepLuma) must stay photographic (> 85.0)", steepLuma > 85.0)
        assertTrue("Telescope steep wall ($steepTelescopeLuma) must darken below flat ($flatLuma)", steepTelescopeLuma < flatLuma - 15.0)
        assertTrue("Telescope steep wall ($steepTelescopeLuma) must stay photographic (> 85.0)", steepTelescopeLuma > 85.0)
    }
}
