package app.lunarium.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class TelescopeOpticalMathTest {

    @Test
    fun `optical magnification maps digital zoom to physical angular magnification`() {
        assertEquals(24f, TELESCOPE_BASE_OPTICAL_MAGNIFICATION, 0f)
        assertEquals(24, opticalMagnification(1f))
        assertEquals(60, opticalMagnification(2.5f))
        assertEquals(91, opticalMagnification(3.8f))
        assertEquals(101, opticalMagnification(4.2f))
        assertEquals(120, opticalMagnification(5f))
    }

    @Test
    fun `dynamic base magnification adapts to compact standard flagship and tablet screens`() {
        val compact = computeBaseOpticalMagnification(1080, 2340, 449.7f, 449.7f, 440)
        val standard = computeBaseOpticalMagnification(1080, 2400, 415.7f, 415.7f, 420)
        val flagship = computeBaseOpticalMagnification(1440, 3120, 522.5f, 522.5f, 560)
        val tabletLandscape = computeBaseOpticalMagnification(2560, 1600, 264f, 264f, 320)

        assertEquals(22, compact.roundToInt())
        assertEquals(23, standard.roundToInt())
        assertEquals(25, flagship.roundToInt())
        assertTrue("Expected tablet landscape baseMag >= 45x, got $tabletLandscape", tabletLandscape >= 45f)
        assertTrue(compact < standard && standard < flagship && flagship < tabletLandscape)
    }

    @Test
    fun `perigee distance yields slightly lower angular magnification than apogee`() {
        val perigee = computeBaseOpticalMagnification(1080, 2400, 400f, 400f, 420, distanceKm = 356_500.0)
        val apogee = computeBaseOpticalMagnification(1080, 2400, 400f, 400f, 420, distanceKm = 406_700.0)
        assertTrue("Expected apogee ($apogee) > perigee ($perigee)", apogee > perigee)
    }

    @Test
    fun `bogus physical dpi falls back to densityDpi and invalid distance falls back safely`() {
        val fallbackDpi = resolveShortSideDpi(1080, 2400, 0f, Float.NaN, 420)
        assertEquals(420f, fallbackDpi, 0f)

        val landscapeDpi = resolveShortSideDpi(2400, 1080, 405f, 412f, 420)
        assertEquals(412f, landscapeDpi, 0f)

        val baseWithNanDist = computeBaseOpticalMagnification(1080, 2400, 400f, 400f, 420, Double.NaN)
        val baseDefaultDist = computeBaseOpticalMagnification(1080, 2400, 400f, 400f, 420, 384_400.0)
        assertEquals(baseDefaultDist, baseWithNanDist, 0.001f)
    }

    @Test
    fun `optical magnification clamps sub-1x and non-finite inputs and scales monotonically`() {
        assertEquals(24, opticalMagnification(0.5f))
        assertEquals(24, opticalMagnification(0f))
        assertEquals(24, opticalMagnification(-3f))
        assertEquals(24, opticalMagnification(Float.NaN))
        assertEquals(24, opticalMagnification(Float.POSITIVE_INFINITY))

        val base = computeBaseOpticalMagnification(1440, 3120, 522.5f, 522.5f, 560)
        var prev = opticalMagnification(1f, base)
        for (tenths in 11..50) {
            val current = opticalMagnification(tenths / 10f, base)
            assertTrue("Expected monotonic magnification at ${tenths / 10f}f: $current < $prev", current >= prev)
            prev = current
        }
        assertEquals("${opticalMagnification(5f, base)}×", formatOpticalMagnification(5f, base))
    }
}
