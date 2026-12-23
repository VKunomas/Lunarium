package app.lunarium.ui.components

import app.lunarium.domain.astronomy.MoonLighting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoonDanceOrreryLightingTest {
    @Test
    fun lightingConstantsMatchLuminousSilverBounds() {
        assertTrue(
            "Shadow floor $ORRERY_SHADOW_FLOOR should sit in 0.17..0.19 aligned with main Moon (${MoonLighting.EARTHSHINE_FLOOR})",
            ORRERY_SHADOW_FLOOR in 0.17f..0.19f,
        )
        assertTrue(
            "Sun Z offset $ORRERY_SUN_Z should sit in 0.34..0.38",
            ORRERY_SUN_Z in 0.34f..0.38f,
        )
        assertEquals(0.09f, orreryEarthshineScale(-1f), 1e-5f)
        assertEquals(0.12f, orreryEarthshineScale(0f), 1e-5f)
        assertEquals(0.15f, orreryEarthshineScale(1f), 1e-5f)
    }

    @Test
    fun unlitSideIsVisibleCoolSilverNotCharcoal() {
        val highlandRgb = (190 shl 16) or (190 shl 8) or 190
        val dark = shadeOrreryMoonRgb(
            rgb = highlandRgb,
            sunDot = -0.8f,
            dNear = 0.85f,
            nz = 0.6f,
            earthshineScale = orreryEarthshineScale(0.6f),
        )
        val r = (dark ushr 16) and 0xFF
        val g = (dark ushr 8) and 0xFF
        val b = dark and 0xFF
        val avg = (r + g + b) / 3f
        assertTrue("Expected unlit highland side well above charcoal (> 32), got RGB($r,$g,$b)", avg > 32f)
        assertTrue("Expected cool-blue Earthshine tint (B > G > R), got RGB($r,$g,$b)", b > g && g > r)
    }

    @Test
    fun litSideRetainsBrightHighlandsAndCrispMariaContrast() {
        val mariaRgb = (96 shl 16) or (96 shl 8) or 96
        val highlandRgb = (204 shl 16) or (204 shl 8) or 204
        val es = orreryEarthshineScale(0f)

        val litMaria = shadeOrreryMoonRgb(mariaRgb, sunDot = 0.82f, dNear = 0.4f, nz = 0.8f, earthshineScale = es)
        val litHighland = shadeOrreryMoonRgb(highlandRgb, sunDot = 0.82f, dNear = 0.4f, nz = 0.8f, earthshineScale = es)
        val mariaLuma = ((litMaria ushr 16) and 0xFF)
        val highlandLuma = ((litHighland ushr 16) and 0xFF)

        val centerHighland = shadeOrreryMoonRgb(highlandRgb, sunDot = 0.34f, dNear = 1.0f, nz = 1.0f, earthshineScale = es)
        val centerHighlandLuma = ((centerHighland ushr 16) and 0xFF)
        val centerMaria = shadeOrreryMoonRgb(mariaRgb, sunDot = 0.34f, dNear = 1.0f, nz = 1.0f, earthshineScale = es)
        val centerMariaLuma = ((centerMaria ushr 16) and 0xFF)

        assertTrue("Maria should match upper Moon (98..115), got $mariaLuma", mariaLuma in 98..115)
        assertTrue("Highlands should match upper Moon silver (205..232), got $highlandLuma", highlandLuma in 205..232)
        assertTrue("Highland/maria contrast should be crisp (>= 100), got ${highlandLuma - mariaLuma}", highlandLuma - mariaLuma >= 100)
        assertTrue("Center sunlit highland plateau should stay bright (205..232), got $centerHighlandLuma", centerHighlandLuma in 205..232)
        assertTrue("Center sunlit maria should stay readable (98..115), got $centerMariaLuma", centerMariaLuma in 98..115)
    }
}
