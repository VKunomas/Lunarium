package app.lunarium.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyDomeMoonScaleTest {
    @Test
    fun moonZoomScaleGrowsProportionallyWithoutEarlyCeilingAt59Deg() {
        val s78 = atlasMoonZoomScale(78.0)
        val s59 = atlasMoonZoomScale(59.0)
        val s40 = atlasMoonZoomScale(40.0)
        val s22 = atlasMoonZoomScale(22.0)

        assertEquals(1.0f, s78, 1e-4f)
        assertEquals((78.0 / 59.0).toFloat(), s59, 1e-4f)
        assertEquals((78.0 / 40.0).toFloat(), s40, 1e-4f)
        assertEquals((78.0 / 22.0).toFloat(), s22, 1e-4f)

        assertTrue("Expected monotonic growth 78° -> 59°", s59 > s78)
        assertTrue("Expected no early freeze past 59° -> 40°", s40 > s59 * 1.4f)
        assertTrue("Expected continued growth 40° -> 22°", s22 > s40 * 1.7f)
        assertTrue("Expected ~3.5x Moon zoom at 22° vs 78°, got $s22", s22 in 3.4f..3.7f)
    }

    @Test
    fun moonZoomScaleClampsExtremesAndHandlesNonFiniteFovSafely() {
        val sMax = atlasMoonZoomScale(120.0)
        val s84 = atlasMoonZoomScale(84.0)
        val sMin = atlasMoonZoomScale(10.0)
        val s22 = atlasMoonZoomScale(22.0)

        assertEquals(s84, sMax, 1e-5f)
        assertEquals(s22, sMin, 1e-5f)
        assertTrue(s84 < 1.0f && s84 > 0.85f)
        assertEquals(1.0f, atlasMoonZoomScale(Double.NaN), 1e-5f)
        assertEquals(1.0f, atlasMoonZoomScale(Double.POSITIVE_INFINITY), 1e-5f)
    }

    @Test
    fun moonZoomScaleMatchesFineStepMonotonicityFrom78To22Deg() {
        var prev = atlasMoonZoomScale(78.0)
        var fov = 76.0
        while (fov >= 22.0) {
            val cur = atlasMoonZoomScale(fov)
            assertTrue("Expected scale($fov)=$cur > prev=$prev", cur > prev)
            prev = cur
            fov -= 2.0
        }
    }
}
