package app.lunarium.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientOnboardingCuesTest {

    @Test
    fun `cue ids have unique non-blank pref keys and preserve tidal lock key`() {
        val entries = AmbientCueId.entries
        val keys = entries.map { it.prefKey }
        assertTrue(keys.all { it.isNotBlank() })
        assertEquals(entries.size, keys.toSet().size)
        assertEquals("seen_tidal_lock_hint", AmbientCueId.TIDAL_LOCK.prefKey)
        assertEquals("seen_tarot_sanctuary_cue", AmbientCueId.TAROT_SANCTUARY.prefKey)
        assertEquals("seen_world_quiz_flip_cue", AmbientCueId.MOON_WORLD_QUIZ_FLIP.prefKey)
        assertEquals("lunarium_prefs", AmbientCuePrefs.PREFS_NAME)
    }

    @Test
    fun `reduced motion returns steady non-animated gold accent`() {
        val samples = listOf(0f, 1_200f, 2_800f, 4_500f, CALM_CUE_CYCLE_MS, -500f)
        val values = samples.map { ambientCueGlowFactor(it, reducedMotion = true) }
        for (v in values) {
            assertEquals(CALM_REDUCED_MOTION_GLOW, v, 1e-6f)
        }
        assertEquals(0.40f, CALM_REDUCED_MOTION_GLOW, 1e-6f)
    }

    @Test
    fun `calm single breath has one smooth peak zero double blink and long quiet rest`() {
        for (ms in -7_200..14_400 step 20) {
            val g = ambientCueGlowFactor(ms.toFloat(), reducedMotion = false)
            assertTrue("Glow $g out of [0, 1] at ${ms}ms", g in 0f..1f)
        }
        assertEquals(0f, ambientCueGlowFactor(Float.NaN, reducedMotion = false), 1e-6f)
        assertEquals(0f, ambientCueGlowFactor(Float.POSITIVE_INFINITY, reducedMotion = false), 1e-6f)
        assertEquals(0f, ambientCueGlowFactor(0f, reducedMotion = false), 1e-6f)

        assertEquals(7_200f, CALM_CUE_CYCLE_MS, 1e-6f)
        val peakMs = 1_200
        val peak = ambientCueGlowFactor(peakMs.toFloat(), reducedMotion = false)
        assertEquals(1f, peak, 1e-5f)

        // Monotonically rising during inhale (0..1200ms) and falling during exhale (1200..2800ms) -> zero double-peak.
        var prev = 0f
        for (ms in 50..peakMs step 50) {
            val g = ambientCueGlowFactor(ms.toFloat(), false)
            assertTrue("Expected smooth inhale rise at ${ms}ms ($prev -> $g)", g >= prev)
            prev = g
        }
        prev = peak
        for (ms in (peakMs + 50)..2_800 step 50) {
            val g = ambientCueGlowFactor(ms.toFloat(), false)
            assertTrue("Expected smooth exhale fall at ${ms}ms ($prev -> $g)", g <= prev)
            prev = g
        }
        assertEquals(0f, ambientCueGlowFactor(2_800f, false), 1e-6f)

        // Peaceful rest tail covers >= 4.0s (2800..7200ms).
        for (ms in 2_800..7_150 step 100) {
            assertEquals("Expected nocturnal rest at ${ms}ms", 0f, ambientCueGlowFactor(ms.toFloat(), false), 1e-6f)
        }

        // Exact cycle wrap at 7200ms.
        assertEquals(peak, ambientCueGlowFactor(peakMs + CALM_CUE_CYCLE_MS, false), 1e-5f)
        assertEquals(
            calmCueGlowFactor(peakMs.toFloat(), false),
            ambientCueGlowFactor(peakMs.toFloat(), false),
            1e-6f,
        )
    }

    @Test
    fun `observatory capsule fx ripples calm breath left to right with soft sweep`() {
        val t0 = computeCapsuleFx(1_200f).iconSparkles
        val t1 = computeCapsuleFx(1_440f).iconSparkles
        val t2 = computeCapsuleFx(1_680f).iconSparkles
        assertTrue("Icon 0 should lead breath peak", t0[0] > 0.99f)
        assertTrue("Icon 1 should echo peak +240ms", t1[1] > 0.99f)
        assertTrue("Icon 2 should echo peak +480ms", t2[2] > 0.99f)
        val quiet = computeCapsuleFx(4_500f).iconSparkles
        assertTrue("Icons should rest together between breaths", quiet.all { it == 0f })

        val midSweep = computeCapsuleFx(1_360f)
        assertTrue("Soft sweep alpha should stay <= 0.48f, got ${midSweep.sweepAlpha}", midSweep.sweepAlpha in 0.40f..0.48f)
        assertEquals(0f, computeCapsuleFx(2_700f).sweepAlpha, 1e-6f)
    }

    @Test
    fun `single cue priority suppresses in-page cues while top observatory cue is active`() {
        assertTrue(shouldSuppressAmbientCue(AmbientCueId.MOON_WORLD_QUIZ_FLIP, topObservatoryCueActive = true))
        assertTrue(shouldSuppressAmbientCue(AmbientCueId.TAROT_SANCTUARY, topObservatoryCueActive = true))
        assertFalse(shouldSuppressAmbientCue(AmbientCueId.TIDAL_LOCK, topObservatoryCueActive = true))

        for (id in AmbientCueId.entries) {
            assertFalse(
                "Cue $id must activate once top observatory cue is seen",
                shouldSuppressAmbientCue(id, topObservatoryCueActive = false),
            )
        }
    }

    @Test
    fun `modal enter and collapse metrics honor bloom top-left swipe and reduced motion`() {
        val enterStart = computeModalEnterMetrics(0f, reducedMotion = false)
        val enterEnd = computeModalEnterMetrics(1f, reducedMotion = false)
        assertEquals(0f, enterStart.alpha, 1e-6f)
        assertEquals(0.90f, enterStart.scale, 1e-6f)
        assertEquals(1f, enterEnd.alpha, 1e-6f)
        assertEquals(1f, enterEnd.scale, 1e-6f)

        val enterReduced = computeModalEnterMetrics(0.4f, reducedMotion = true)
        assertEquals(1f, enterReduced.scale, 1e-6f)
        assertEquals(0.4f, enterReduced.alpha, 1e-6f)

        val midCollapse = computeModalCollapseMetrics(0.5f, reducedMotion = false, dismissViaSwipe = false)
        assertTrue("Scale should shrink on collapse", midCollapse.scale < 1f)
        assertTrue("Top-left pull should shift negative X and Y", midCollapse.translationXDp < 0f && midCollapse.translationYDp < 0f)
        assertTrue("Mask radius should contract", midCollapse.radiusFactor in 0.1f..1f)

        val lateStandard = computeModalCollapseMetrics(0.75f, reducedMotion = false, dismissViaSwipe = false)
        val lateHalls = computeModalCollapseMetrics(0.75f, reducedMotion = false, dismissViaSwipe = false, contentFadeEnd = 1f)
        assertEquals("Standard content fades early-mid before silhouette finishes", 0f, lateStandard.contentAlpha, 1e-6f)
        assertTrue("Halls keep original full-range fade curve", lateHalls.contentAlpha > 0.1f)

        val swipeExit = computeModalCollapseMetrics(0.5f, reducedMotion = false, dismissViaSwipe = true)
        assertEquals(0f, swipeExit.translationXDp, 1e-6f)
        assertTrue("Swipe dismiss moves gently downward", swipeExit.translationYDp > 0f)
        assertEquals(1f, swipeExit.radiusFactor, 1e-6f)

        val reducedExit = computeModalCollapseMetrics(0.5f, reducedMotion = true)
        assertEquals(1f, reducedExit.scale, 1e-6f)
        assertEquals(0f, reducedExit.translationXDp, 1e-6f)
        assertEquals(0f, reducedExit.translationYDp, 1e-6f)
        assertEquals(0.5f, reducedExit.contentAlpha, 1e-6f)
    }
}
