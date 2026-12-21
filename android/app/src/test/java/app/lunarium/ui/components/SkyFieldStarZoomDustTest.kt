package app.lunarium.ui.components

import app.lunarium.domain.astronomy.SkyDomeMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyFieldStarZoomDustTest {

    @Test
    fun wideFovReturnsBaseCountAndZeroDeepGains() {
        assertEquals(28500, TOTAL_FIELD_STAR_COUNT)
        for (fov in listOf(56.0, 60.0, SkyDomeMath.MAX_ATLAS_FOV_DEG)) {
            val reveal = computeDeepStarfieldReveal(fov)
            assertEquals("activeStarCount at fov=$fov", FIELD_STAR_COUNT, reveal.activeStarCount)
            assertEquals("tier1Gain at fov=$fov", 0f, reveal.tier1Gain, 0f)
            assertEquals("tier2Gain at fov=$fov", 0f, reveal.tier2Gain, 0f)
        }
    }

    @Test
    fun midZoomActivatesDeepTiersSmoothly() {
        val reveal48 = computeDeepStarfieldReveal(48.0)
        assertEquals(FIELD_STAR_COUNT + DEEP_TIER3_STAR_COUNT, reveal48.activeStarCount)
        assertEquals(0.352f, reveal48.tier1Gain, 1e-4f)
        assertEquals(0f, reveal48.tier2Gain, 0f)

        val reveal42 = computeDeepStarfieldReveal(42.0)
        assertEquals(TOTAL_FIELD_STAR_COUNT, reveal42.activeStarCount)
        assertEquals(0.784f, reveal42.tier1Gain, 1e-4f)
        assertTrue("tier2Gain at 42° should begin fading in", reveal42.tier2Gain > 0f && reveal42.tier2Gain < 0.1f)

        val reveal36 = computeDeepStarfieldReveal(36.0)
        assertEquals(TOTAL_FIELD_STAR_COUNT, reveal36.activeStarCount)
        assertEquals(1f, reveal36.tier1Gain, 0f)
        assertTrue("tier2Gain at 36° should be mid-reveal", reveal36.tier2Gain > 0.3f && reveal36.tier2Gain < 0.6f)
    }

    @Test
    fun deepZoomRevealsBothTiersFully() {
        for (fov in listOf(26.0, SkyDomeMath.COMPASS_MIN_FOV_DEG)) {
            val reveal = computeDeepStarfieldReveal(fov)
            assertEquals("activeStarCount at fov=$fov", TOTAL_FIELD_STAR_COUNT, reveal.activeStarCount)
            assertEquals("tier1Gain at fov=$fov", 1f, reveal.tier1Gain, 0f)
            assertEquals("tier2Gain at fov=$fov", 1f, reveal.tier2Gain, 0f)
        }
    }

    @Test
    fun gainsAreStrictlyMonotonicAcrossZoomSteps() {
        val tier3Fovs = listOf(56.0, 52.0, 48.0, 44.0, 40.0, 36.0)
        var prev1 = -1f
        for (fov in tier3Fovs) {
            val g1 = computeDeepStarfieldReveal(fov).tier1Gain
            assertTrue("tier1Gain must strictly increase at fov=$fov ($g1 <= $prev1)", g1 > prev1)
            prev1 = g1
        }

        val tier4Fovs = listOf(44.0, 40.0, 36.0, 32.0, 28.0, 26.0)
        var prev2 = -1f
        for (fov in tier4Fovs) {
            val g2 = computeDeepStarfieldReveal(fov).tier2Gain
            assertTrue("tier2Gain must strictly increase at fov=$fov ($g2 <= $prev2)", g2 > prev2)
            prev2 = g2
        }

        var lastActive = 0
        var lastG1 = 0f
        var lastG2 = 0f
        for (fov in 84 downTo 22 step 2) {
            val r = computeDeepStarfieldReveal(fov.toDouble())
            assertTrue("activeStarCount non-decreasing at fov=$fov", r.activeStarCount >= lastActive)
            assertTrue("tier1Gain non-decreasing at fov=$fov", r.tier1Gain >= lastG1)
            assertTrue("tier2Gain non-decreasing at fov=$fov", r.tier2Gain >= lastG2)
            lastActive = r.activeStarCount
            lastG1 = r.tier1Gain
            lastG2 = r.tier2Gain
        }
    }

    @Test
    fun nonFiniteAndOutOfRangeFovsAreSafelyClamped() {
        for (badWide in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 180.0)) {
            val r = computeDeepStarfieldReveal(badWide)
            assertEquals("activeStarCount for $badWide", FIELD_STAR_COUNT, r.activeStarCount)
            assertEquals("tier1Gain for $badWide", 0f, r.tier1Gain, 0f)
            assertEquals("tier2Gain for $badWide", 0f, r.tier2Gain, 0f)
        }

        for (tooTight in listOf(5.0, 0.0, -10.0)) {
            val r = computeDeepStarfieldReveal(tooTight)
            assertEquals("activeStarCount for $tooTight", TOTAL_FIELD_STAR_COUNT, r.activeStarCount)
            assertEquals("tier1Gain for $tooTight", 1f, r.tier1Gain, 0f)
            assertEquals("tier2Gain for $tooTight", 1f, r.tier2Gain, 0f)
        }
    }
}
