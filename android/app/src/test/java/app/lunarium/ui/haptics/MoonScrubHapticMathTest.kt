package app.lunarium.ui.haptics

import org.junit.Assert.assertEquals
import org.junit.Test

class MoonScrubHapticMathTest {
    @Test
    fun subDayMoveWithoutCrossingReturnsNone() {
        assertEquals(
            MoonScrubHapticKind.NONE,
            MoonScrubHapticMath.evaluateStep(1.20, 1.85, 0.30, 0.32),
        )
    }

    @Test
    fun dayBoundaryCrossingReturnsDayTick() {
        assertEquals(
            MoonScrubHapticKind.DAY_TICK,
            MoonScrubHapticMath.evaluateStep(0.90, 1.10, 0.20, 0.21),
        )
        assertEquals(
            MoonScrubHapticKind.DAY_TICK,
            MoonScrubHapticMath.evaluateStep(-0.10, -1.05, 0.25, 0.22),
        )
    }

    @Test
    fun fullMoonCrossingReturnsMajorPhaseInBothDirections() {
        assertEquals(
            MoonScrubHapticKind.MAJOR_PHASE,
            MoonScrubHapticMath.evaluateStep(4.0, 4.4, 0.48, 0.52),
        )
        assertEquals(
            MoonScrubHapticKind.MAJOR_PHASE,
            MoonScrubHapticMath.evaluateStep(4.4, 4.0, 0.52, 0.48),
        )
        assertEquals(
            MoonScrubHapticKind.NONE,
            MoonScrubHapticMath.evaluateStep(4.5, 4.6, 0.50, 0.51),
        )
    }

    @Test
    fun newMoonWrapCrossingReturnsMajorPhaseInBothDirections() {
        assertEquals(
            MoonScrubHapticKind.MAJOR_PHASE,
            MoonScrubHapticMath.evaluateStep(14.0, 14.3, 0.98, 0.02),
        )
        assertEquals(
            MoonScrubHapticKind.MAJOR_PHASE,
            MoonScrubHapticMath.evaluateStep(14.3, 14.0, 0.02, 0.98),
        )
        assertEquals(
            MoonScrubHapticKind.NONE,
            MoonScrubHapticMath.evaluateStep(14.0, 14.1, 0.0, 0.99),
        )
    }
}
