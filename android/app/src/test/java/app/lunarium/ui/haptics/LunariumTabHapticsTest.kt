package app.lunarium.ui.haptics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LunariumTabHapticsTest {

    @Test
    fun adjacentTabSwitch_usesCrispClickPairAndStrongerFallback() {
        val spec = LunariumHaptics.tabHapticSpec(steps = 1, stepIndex = 0)
        assertEquals(LunariumHaptics.TabHapticMode.ADJACENT, spec.mode)
        assertTrue(spec.crispPair)
        assertTrue("Expected tight micro-pair offset ~14ms, got ${spec.pairDelayMs}", spec.pairDelayMs in 10..20)
        assertEquals(14, spec.pairDelayMs)
        assertTrue("Expected fallback duration 18..24ms, got ${spec.fallbackMs}", spec.fallbackMs in 18L..24L)
        assertTrue("Expected fallback amp 185..230, got ${spec.fallbackAmp}", spec.fallbackAmp in 185..230)
        assertTrue("Expected primary scale >= 0.85, got ${spec.primaryScale}", spec.primaryScale >= 0.85f)
        assertTrue("Expected secondary click scale == 1.0, got ${spec.secondaryScale}", spec.secondaryScale >= 0.95f)
    }

    @Test
    fun multiStepJump_preservesExistingIntermediateAndLandingSpecs() {
        val intermediate = LunariumHaptics.tabHapticSpec(steps = 3, stepIndex = 0)
        assertEquals(LunariumHaptics.TabHapticMode.JUMP_INTERMEDIATE, intermediate.mode)
        assertFalse(intermediate.crispPair)
        assertEquals(0, intermediate.pairDelayMs)
        assertEquals(0.90f, intermediate.primaryScale, 1e-6f)
        assertEquals(0.78f, intermediate.secondaryScale, 1e-6f)
        assertEquals(18L, intermediate.fallbackMs)
        assertEquals(195, intermediate.fallbackAmp)

        val mid = LunariumHaptics.tabHapticSpec(steps = 3, stepIndex = 1)
        assertEquals(intermediate, mid)

        val landing = LunariumHaptics.tabHapticSpec(steps = 3, stepIndex = 2)
        assertEquals(LunariumHaptics.TabHapticMode.JUMP_LANDING, landing.mode)
        assertFalse(landing.crispPair)
        assertEquals(0, landing.pairDelayMs)
        assertEquals(1.0f, landing.primaryScale, 1e-6f)
        assertEquals(0.85f, landing.secondaryScale, 1e-6f)
        assertEquals(22L, landing.fallbackMs)
        assertEquals(225, landing.fallbackAmp)
    }

    @Test
    fun outOfRangeInputs_clampSafely() {
        val zeroSteps = LunariumHaptics.tabHapticSpec(steps = 0, stepIndex = 0)
        assertEquals(LunariumHaptics.TabHapticMode.ADJACENT, zeroSteps.mode)

        val clampedLanding = LunariumHaptics.tabHapticSpec(steps = 2, stepIndex = 99)
        assertEquals(LunariumHaptics.TabHapticMode.JUMP_LANDING, clampedLanding.mode)

        val clampedFirst = LunariumHaptics.tabHapticSpec(steps = 2, stepIndex = -5)
        assertEquals(LunariumHaptics.TabHapticMode.JUMP_INTERMEDIATE, clampedFirst.mode)
    }
}
