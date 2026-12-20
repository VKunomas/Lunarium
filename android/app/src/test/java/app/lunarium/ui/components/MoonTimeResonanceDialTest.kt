package app.lunarium.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoonTimeResonanceDialTest {
    @Test
    fun low39PercentBaselineShowsClearDirectionalGradientWithoutYellowFlood() {
        // Around 39% alignment, rulerDensityAt sits near ~0.427 with window edges around ~0.37..0.48.
        val dMin = 0.37f
        val dCenter = 0.427f
        val dMax = 0.48f

        // Old global warmth alone stays flat zero across the entire low-baseline window.
        assertEquals(0f, warmthFromDensity(dMin), 1e-5f)
        assertEquals(0f, warmthFromDensity(dCenter), 1e-5f)
        assertEquals(0f, warmthFromDensity(dMax), 1e-5f)

        val wLow = tickWarmth(dMin, dMin, dMax)
        val wMid = tickWarmth(dCenter, dMin, dMax)
        val wHigh = tickWarmth(dMax, dMin, dMax)

        assertEquals(0f, wLow, 1e-5f)
        assertTrue("Expected center ($wMid) warmer than falling side ($wLow)", wMid > wLow + 0.15f)
        assertTrue("Expected rising side ($wHigh) warmer than center ($wMid)", wHigh > wMid + 0.15f)
        assertTrue("Rising edge ($wHigh) must stay in soft champagne range (< 0.60), not yellow flood", wHigh in 0.40f..0.58f)

        val fallingCol = silverToGoldTickColor(wLow, isDay = true, isMystic = false)
        val risingCol = silverToGoldTickColor(wHigh, isDay = true, isMystic = false)
        assertTrue("Rising tick should have warmer red-minus-blue than falling tick", (risingCol.red - risingCol.blue) > (fallingCol.red - fallingCol.blue) + 0.10f)
    }

    @Test
    fun peakWindowReachesFullGoldAndFlatWindowStaysCoolSilver() {
        val wPeak = tickWarmth(d = 0.98f, dMin = 0.60f, dMax = 0.98f)
        val wShoulder = tickWarmth(d = 0.60f, dMin = 0.60f, dMax = 0.98f)
        assertEquals(1.0f, wPeak, 1e-4f)
        assertTrue("Peak ($wPeak) must outshine shoulder ($wShoulder)", wPeak > wShoulder + 0.4f)

        val wFlat = tickWarmth(d = 0.42f, dMin = 0.42f, dMax = 0.42f)
        assertEquals(0f, wFlat, 1e-5f)
        assertEquals(0f, localTickDirectionalProgress(0.42f, 0.42f, 0.42f), 1e-5f)
    }

    @Test
    fun tickWarmthIsStrictlyMonotonicAcrossWindow() {
        val dMin = 0.35f
        val dMax = 0.50f
        var prev = -1f
        for (i in 0..10) {
            val d = dMin + (dMax - dMin) * (i / 10f)
            val w = tickWarmth(d, dMin, dMax)
            assertTrue("Expected monotonic w=$w >= prev=$prev at d=$d", w >= prev)
            prev = w
        }
    }
}
