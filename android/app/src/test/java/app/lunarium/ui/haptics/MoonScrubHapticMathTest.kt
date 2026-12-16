package app.lunarium.ui.haptics

import org.junit.Assert.assertEquals
import org.junit.Test

class MoonScrubHapticMathTest {
    @Test
    fun subDayMoveWithoutCrossingReturnsNone() {
        assertEquals(
            MoonScrubHapticKind.NONE,
            MoonScrubHapticMath.evaluateStep(1.05, 1.22, 0.30, 0.31),
        )
    }

    @Test
    fun subDayBoundaryCrossingReturnsSubDayTick() {
        assertEquals(
            MoonScrubHapticKind.SUB_DAY_TICK,
            MoonScrubHapticMath.evaluateStep(1.10, 1.30, 0.30, 0.31),
        )
        assertEquals(
            MoonScrubHapticKind.SUB_DAY_TICK,
            MoonScrubHapticMath.evaluateStep(1.20, 1.85, 0.30, 0.32),
        )
        assertEquals(
            MoonScrubHapticKind.SUB_DAY_TICK,
            MoonScrubHapticMath.evaluateStep(1.80, 1.60, 0.32, 0.31),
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
    fun todayCenterCrossingReturnsTodayDetentInBothDirections() {
        assertEquals(
            MoonScrubHapticKind.TODAY_DETENT,
            MoonScrubHapticMath.evaluateStep(-0.12, 0.05, 0.30, 0.31),
        )
        assertEquals(
            MoonScrubHapticKind.TODAY_DETENT,
            MoonScrubHapticMath.evaluateStep(0.12, 0.0, 0.31, 0.30),
        )
        assertEquals(
            MoonScrubHapticKind.NONE,
            MoonScrubHapticMath.evaluateStep(0.0, 0.10, 0.30, 0.305),
        )
    }

    @Test
    fun quarterPhaseCrossingReturnsQuarterPhaseInBothDirections() {
        assertEquals(
            MoonScrubHapticKind.QUARTER_PHASE,
            MoonScrubHapticMath.evaluateStep(2.10, 2.20, 0.24, 0.26),
        )
        assertEquals(
            MoonScrubHapticKind.QUARTER_PHASE,
            MoonScrubHapticMath.evaluateStep(2.20, 2.10, 0.26, 0.24),
        )
        assertEquals(
            MoonScrubHapticKind.QUARTER_PHASE,
            MoonScrubHapticMath.evaluateStep(7.10, 7.20, 0.74, 0.76),
        )
        assertEquals(
            MoonScrubHapticKind.QUARTER_PHASE,
            MoonScrubHapticMath.evaluateStep(7.20, 7.10, 0.76, 0.74),
        )
        assertEquals(
            MoonScrubHapticKind.NONE,
            MoonScrubHapticMath.evaluateStep(2.10, 2.12, 0.25, 0.26),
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
