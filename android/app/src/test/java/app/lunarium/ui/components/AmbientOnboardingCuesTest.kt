package app.lunarium.ui.components

import org.junit.Assert.assertEquals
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
        val samples = listOf(0f, 400f, 2_100f, 5_500f, 10_000f, -500f)
        val values = samples.map { ambientCueGlowFactor(it, reducedMotion = true) }
        val expected = values.first()
        assertTrue("Expected calm steady gold accent in (0, 1], got $expected", expected in 0.1f..1f)
        for (v in values) {
            assertEquals(expected, v, 1e-6f)
        }
    }

    @Test
    fun `animated glow stays within bounds and pulses smoothly within window`() {
        for (ms in -5_000..25_000 step 100) {
            val g = ambientCueGlowFactor(ms.toFloat(), reducedMotion = false)
            assertTrue("Glow $g out of [0, 1] at ${ms}ms", g in 0f..1f)
        }
        assertEquals(0f, ambientCueGlowFactor(Float.NaN, reducedMotion = false), 1e-6f)
        assertEquals(0f, ambientCueGlowFactor(0f, reducedMotion = false), 1e-6f)
        assertEquals(0f, ambientCueGlowFactor(6_500f, reducedMotion = false), 1e-6f)

        val peak = ambientCueGlowFactor(2_100f, reducedMotion = false)
        assertTrue("Expected peak near 1f, got $peak", peak > 0.99f)

        val wrappedPeak = ambientCueGlowFactor(12_100f, reducedMotion = false)
        assertEquals(peak, wrappedPeak, 1e-5f)

        val rising = ambientCueGlowFactor(1_250f, reducedMotion = false)
        assertTrue("Expected intermediate rising value, got $rising", rising in 0.1f..0.9f)
    }
}
