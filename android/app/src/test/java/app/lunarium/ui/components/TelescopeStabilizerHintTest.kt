package app.lunarium.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelescopeStabilizerHintTest {

    @Test
    fun `idle hint delay constant is 3000 ms`() {
        assertEquals(3000L, TELESCOPE_STABILIZER_IDLE_HINT_DELAY_MS)
    }

    @Test
    fun `triggers strictly when deep-zoomed unstabilized with no active or shown hint`() {
        assertTrue(
            shouldTriggerIdleStabilizerHint(
                zoom = 2.01f,
                atmosphereStabilized = false,
                reducedMotion = false,
                currentMode = OnboardingAccentMode.NONE,
                shownInCurrentDeepZoom = false,
            ),
        )
        assertTrue(
            shouldTriggerIdleStabilizerHint(
                zoom = 4.5f,
                atmosphereStabilized = false,
                reducedMotion = false,
                currentMode = OnboardingAccentMode.NONE,
                shownInCurrentDeepZoom = false,
            ),
        )
    }

    @Test
    fun `suppresses at or below 2x zoom and for non-finite zoom values`() {
        listOf(1.0f, 1.59f, 1.6f, 2.0f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY).forEach { z ->
            assertFalse(
                "Expected false for zoom=$z",
                shouldTriggerIdleStabilizerHint(
                    zoom = z,
                    atmosphereStabilized = false,
                    reducedMotion = false,
                    currentMode = OnboardingAccentMode.NONE,
                    shownInCurrentDeepZoom = false,
                ),
            )
        }
    }

    @Test
    fun `suppresses when stabilized reduced motion active mode or already shown`() {
        assertFalse(shouldTriggerIdleStabilizerHint(3.0f, atmosphereStabilized = true, reducedMotion = false, currentMode = OnboardingAccentMode.NONE, shownInCurrentDeepZoom = false))
        assertFalse(shouldTriggerIdleStabilizerHint(3.0f, atmosphereStabilized = false, reducedMotion = true, currentMode = OnboardingAccentMode.NONE, shownInCurrentDeepZoom = false))
        assertFalse(shouldTriggerIdleStabilizerHint(3.0f, atmosphereStabilized = false, reducedMotion = false, currentMode = OnboardingAccentMode.FULL_HINT, shownInCurrentDeepZoom = false))
        assertFalse(shouldTriggerIdleStabilizerHint(3.0f, atmosphereStabilized = false, reducedMotion = false, currentMode = OnboardingAccentMode.QUIET_GLOW_ONLY, shownInCurrentDeepZoom = false))
        assertFalse(shouldTriggerIdleStabilizerHint(3.0f, atmosphereStabilized = false, reducedMotion = false, currentMode = OnboardingAccentMode.NONE, shownInCurrentDeepZoom = true))
    }

    @Test
    fun `choreography timing and lap constants match midpoint handoff contract`() {
        assertEquals(1000L, TELESCOPE_STABILIZER_ZOOM_LEAD_DELAY_MS)
        assertEquals(1300L, TELESCOPE_BUTTON_HANDOFF_DELAY_MS)
        assertEquals(6500L, TELESCOPE_STABILIZER_HINT_AUTO_HIDE_MS)
        assertTrue(
            TELESCOPE_STABILIZER_HINT_AUTO_HIDE_MS >=
                TELESCOPE_BUTTON_HANDOFF_DELAY_MS + TELESCOPE_BUTTON_COMET_LAPS * TELESCOPE_BUTTON_COMET_LAP_MS,
        )
        assertEquals(5200L, TELESCOPE_STABILIZER_QUIET_GLOW_MS)
        assertEquals(3, TELESCOPE_BUTTON_COMET_LAPS)
        assertEquals(1, TELESCOPE_PILL_COMET_LAPS)
    }

    @Test
    fun `closing contour span draws holds closed ring and unwinds cleanly`() {
        val start = computeClosingContourSpan(0f)
        assertEquals(0f, start.startFraction, 0.0001f)
        assertEquals(0f, start.endFraction, 0.0001f)
        assertEquals(0f, start.glowAlpha, 0.0001f)

        val drawing = computeClosingContourSpan(0.30f)
        assertEquals(0f, drawing.startFraction, 0.0001f)
        assertTrue(drawing.endFraction in 0.01f..0.99f)
        assertTrue(drawing.glowAlpha > 0f)

        val holdStart = computeClosingContourSpan(0.60f)
        val holdMid = computeClosingContourSpan(0.66f)
        val holdEnd = computeClosingContourSpan(0.72f)
        assertEquals(0f, holdMid.startFraction, 0.0001f)
        assertEquals(1f, holdMid.endFraction, 0.0001f)
        assertTrue(holdMid.glowAlpha > 0.8f)
        assertTrue(holdMid.glowAlpha > holdStart.glowAlpha)
        assertTrue(holdMid.glowAlpha > holdEnd.glowAlpha)

        val unwinding = computeClosingContourSpan(0.86f)
        assertTrue(unwinding.startFraction > 0f)
        assertEquals(1f, unwinding.endFraction, 0.0001f)
        assertTrue(unwinding.glowAlpha > 0f)

        val end = computeClosingContourSpan(1.0f)
        assertEquals(0f, end.glowAlpha, 0.0001f)
        assertEquals(0f, computeClosingContourSpan(Float.NaN).glowAlpha, 0.0001f)
        assertEquals(0f, computeClosingContourSpan(-0.2f).glowAlpha, 0.0001f)
        assertEquals(0f, computeClosingContourSpan(1.2f).glowAlpha, 0.0001f)
    }
}
