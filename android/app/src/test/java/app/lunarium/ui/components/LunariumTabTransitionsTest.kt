package app.lunarium.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LunariumTabTransitionsTest {

    @Test
    fun jumpAlphas_boundariesMonotonicityOverlapAndZeroBlackGapInvariant() {
        assertEquals(1f, computeJumpSourceAlpha(0f), 1e-6f)
        assertEquals(1f, computeJumpSourceAlpha(-0.2f), 1e-6f)
        assertEquals(0f, computeJumpSourceAlpha(0.84f), 1e-6f)
        assertEquals(0f, computeJumpSourceAlpha(1f), 1e-6f)
        assertEquals(0f, computeJumpSourceAlpha(1.2f), 1e-6f)

        assertEquals(0f, computeJumpTargetAlpha(0f), 1e-6f)
        assertEquals(0f, computeJumpTargetAlpha(-0.2f), 1e-6f)
        assertEquals(1f, computeJumpTargetAlpha(0.78f), 1e-6f)
        assertEquals(1f, computeJumpTargetAlpha(1f), 1e-6f)
        assertEquals(1f, computeJumpTargetAlpha(1.2f), 1e-6f)

        assertTrue("Expected real source overlap at p=0.40f", computeJumpSourceAlpha(0.40f) >= 0.45f)
        assertTrue("Expected real target overlap at p=0.40f", computeJumpTargetAlpha(0.40f) >= 0.40f)

        var prevSource = computeJumpSourceAlpha(0f)
        var prevTarget = computeJumpTargetAlpha(0f)
        for (i in 0..100) {
            val p = i / 100f
            val source = computeJumpSourceAlpha(p)
            val target = computeJumpTargetAlpha(p)
            assertTrue("Source alpha $source out of [0, 1] at p=$p", source in 0f..1f)
            assertTrue("Target alpha $target out of [0, 1] at p=$p", target in 0f..1f)
            assertTrue("Source alpha not monotonic at p=$p: $source > $prevSource", source <= prevSource + 1e-6f)
            assertTrue("Target alpha not monotonic at p=$p: $target < $prevTarget", target >= prevTarget - 1e-6f)
            assertTrue(
                "Black cosmos gap risk at p=$p: source=$source target=$target sum=${source + target}",
                source + target >= 0.90f,
            )
            if (i in 30..55) {
                assertTrue("Expected visible source overlap at p=$p: $source", source >= 0.30f)
                assertTrue("Expected visible target overlap at p=$p: $target", target >= 0.20f)
            }
            prevSource = source
            prevTarget = target
        }
    }

    @Test
    fun jumpScaleAndDrift_stayStrictlyInsideScaleInsetAtEveryFrame() {
        for (i in 0..100) {
            val p = i / 100f
            val sScale = computeJumpSourceScale(p)
            val sDrift = computeJumpDriftFraction(sScale)
            assertTrue("Source scale out of 0.92..1.00 at p=$p: $sScale", sScale in 0.92f..1.00f)
            assertTrue(
                "Source drift exceeds inset at p=$p: drift=$sDrift scale=$sScale",
                abs(sDrift) <= (1f - sScale) * 0.48f + 1e-6f,
            )

            val tScale = computeJumpTargetScale(p)
            val tDrift = computeJumpDriftFraction(tScale)
            assertTrue("Target scale out of 0.94..1.00 at p=$p: $tScale", tScale in 0.94f..1.00f)
            assertTrue(
                "Target drift exceeds inset at p=$p: drift=$tDrift scale=$tScale",
                abs(tDrift) <= (1f - tScale) * 0.48f + 1e-6f,
            )
        }
    }

    @Test
    fun jumpHapticDelaysAndDurations_matchDistance123() {
        assertEquals(0, computeJumpDurationMs(0))
        assertEquals(520, computeJumpDurationMs(1))
        assertEquals(600, computeJumpDurationMs(2))
        assertEquals(680, computeJumpDurationMs(3))

        assertTrue(computeJumpHapticDelaysMs(0).isEmpty())
        assertEquals(listOf(0L), computeJumpHapticDelaysMs(1))

        val twoStep = computeJumpHapticDelaysMs(2)
        assertEquals(listOf(0L, 250L), twoStep)
        assertTrue("Expected 2-step delays in 0..600ms: $twoStep", twoStep.all { it in 0L..600L })
        assertTrue("Expected >=180ms separation in 2-step delays: $twoStep", twoStep.zipWithNext().all { (a, b) -> b - a >= 180L })

        val threeStep = computeJumpHapticDelaysMs(3)
        assertEquals(listOf(0L, 195L, 410L), threeStep)
        assertTrue("Expected 3-step delays in 0..680ms: $threeStep", threeStep.all { it in 0L..680L })
        assertTrue("Expected >=180ms separation in 3-step delays: $threeStep", threeStep.zipWithNext().all { (a, b) -> b - a >= 180L })
    }
}
