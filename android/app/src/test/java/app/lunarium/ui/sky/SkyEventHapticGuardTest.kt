package app.lunarium.ui.sky

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyEventHapticGuardTest {
    @Test
    fun ordinaryMeteorsRemainSilentAndBrightMeteorsRespectCooldown() {
        val gate = AmbientHapticGate(meteorCooldownMs = METEOR_HAPTIC_COOLDOWN_MS)

        assertFalse(
            gate.tryTriggerBrightMeteor(
                isGlow = false,
                nowMs = 1000L,
                isResumed = true,
                reducedMotion = false,
                hapticsEnabled = true,
                suppressAmbientHaptics = false,
            ),
        )
        assertTrue(
            gate.tryTriggerBrightMeteor(
                isGlow = true,
                nowMs = 1000L,
                isResumed = true,
                reducedMotion = false,
                hapticsEnabled = true,
                suppressAmbientHaptics = false,
            ),
        )
        assertFalse(
            gate.tryTriggerBrightMeteor(
                isGlow = true,
                nowMs = 1000L + METEOR_HAPTIC_COOLDOWN_MS - 1L,
                isResumed = true,
                reducedMotion = false,
                hapticsEnabled = true,
                suppressAmbientHaptics = false,
            ),
        )
        assertTrue(
            gate.tryTriggerBrightMeteor(
                isGlow = true,
                nowMs = 1000L + METEOR_HAPTIC_COOLDOWN_MS,
                isResumed = true,
                reducedMotion = false,
                hapticsEnabled = true,
                suppressAmbientHaptics = false,
            ),
        )
    }

    @Test
    fun ambientHapticsAreSuppressedByScrubbingReducedMotionDisabledOrBackground() {
        val gate = AmbientHapticGate()

        assertFalse(gate.tryTriggerBrightMeteor(true, 0L, isResumed = false, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerBrightMeteor(true, 0L, isResumed = true, reducedMotion = true, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerBrightMeteor(true, 0L, isResumed = true, reducedMotion = false, hapticsEnabled = false, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerBrightMeteor(true, 0L, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = true))

        assertTrue(gate.tryTriggerBrightMeteor(true, 0L, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))

        assertFalse(gate.tryTriggerSputnikBeep(true, 0.50f, passId = 1, isResumed = false, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerSputnikBeep(true, 0.50f, passId = 1, isResumed = true, reducedMotion = true, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerSputnikBeep(true, 0.50f, passId = 1, isResumed = true, reducedMotion = false, hapticsEnabled = false, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerSputnikBeep(true, 0.50f, passId = 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = true))

        assertTrue(gate.tryTriggerSputnikBeep(true, 0.50f, passId = 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
    }

    @Test
    fun sputnikBeepTriggersOncePerPassNearMidArc() {
        val gate = AmbientHapticGate()

        assertFalse(gate.tryTriggerSputnikBeep(false, 0.50f, passId = 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerSputnikBeep(true, 0.25f, passId = 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerSputnikBeep(true, 0.44f, passId = 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertTrue(gate.tryTriggerSputnikBeep(true, 0.46f, passId = 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerSputnikBeep(true, 0.52f, passId = 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerSputnikBeep(true, 0.70f, passId = 2, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertTrue(gate.tryTriggerSputnikBeep(true, 0.50f, passId = 2, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
    }

    @Test
    fun sputnikLabelAlphaCurveIsSmoothAndMidArcCentered() {
        assertEquals(0f, sputnikLabelAlpha(0f), 1e-6f)
        assertEquals(0f, sputnikLabelAlpha(0.26f), 1e-6f)
        val rising = sputnikLabelAlpha(0.32f)
        assertTrue(rising > 0f && rising < 1f)
        assertEquals(1f, sputnikLabelAlpha(0.38f), 1e-6f)
        assertEquals(1f, sputnikLabelAlpha(0.50f), 1e-6f)
        assertEquals(1f, sputnikLabelAlpha(0.62f), 1e-6f)
        val falling = sputnikLabelAlpha(0.68f)
        assertEquals(rising, falling, 1e-5f)
        assertEquals(0f, sputnikLabelAlpha(0.74f), 1e-6f)
        assertEquals(0f, sputnikLabelAlpha(1f), 1e-6f)
        assertEquals("СССР", SPUTNIK_LABEL)
    }

    @Test
    fun cometPeakWhisperTriggersOncePerPassWithinPeakWindowAndRespectsGuards() {
        val gate = AmbientHapticGate()

        assertFalse(gate.tryTriggerCometPeakWhisper(false, 0.50f, 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerCometPeakWhisper(true, 0.25f, 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerCometPeakWhisper(true, 0.72f, 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerCometPeakWhisper(true, 0.50f, 1, isResumed = false, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerCometPeakWhisper(true, 0.50f, 1, isResumed = true, reducedMotion = true, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerCometPeakWhisper(true, 0.50f, 1, isResumed = true, reducedMotion = false, hapticsEnabled = false, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerCometPeakWhisper(true, 0.50f, 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = true))
        assertFalse(gate.tryTriggerCometPeakWhisper(true, 0.50f, 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false, sputnikActive = true))
        assertFalse(gate.tryTriggerCometPeakWhisper(true, 0.50f, 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false, isWindowFocused = false))

        assertTrue(gate.tryTriggerCometPeakWhisper(true, 0.50f, 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(gate.tryTriggerCometPeakWhisper(true, 0.54f, 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertTrue(gate.tryTriggerCometPeakWhisper(true, 0.48f, 2, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
    }

    @Test
    fun resumeFromSleepRestoresAmbientHapticsWithoutStaleFocusBlock() {
        val policy = SkySessionPolicy()
        val gate = AmbientHapticGate()
        policy.step(10f, isResumed = true, isWindowFocused = true)
        policy.markBackgrounded()
        assertFalse(canFireAmbientHaptic(isResumed = false, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))

        assertTrue(policy.onLifecycleOrFocusChanged(isResumed = true, isWindowFocused = true))
        gate.resetForNewSession()
        assertTrue(canFireAmbientHaptic(isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertTrue(gate.tryStartSputnikPassBeep(true, fade = 0.8f, passId = 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertTrue(cometPassFade(0.5f) > 0.9f)
    }

    @Test
    fun sputnikIntensityScaleAttenuatesAfterTwoPassesAndResetsOnNewSession() {
        val gate = AmbientHapticGate()
        assertEquals(1f, gate.currentSputnikIntensityScale(), 1e-6f)

        assertTrue(gate.tryStartSputnikPassBeep(true, fade = 0.8f, passId = 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertEquals(1f, gate.currentSputnikIntensityScale(), 1e-6f)

        assertTrue(gate.tryStartSputnikPassBeep(true, fade = 0.8f, passId = 2, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertEquals(1f, gate.currentSputnikIntensityScale(), 1e-6f)

        assertFalse(gate.tryStartSputnikPassBeep(true, fade = 0.8f, passId = 2, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertEquals(1f, gate.currentSputnikIntensityScale(), 1e-6f)

        assertTrue(gate.tryStartSputnikPassBeep(true, fade = 0.8f, passId = 3, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertEquals(0.60f, gate.currentSputnikIntensityScale(), 1e-6f)

        assertTrue(gate.tryStartSputnikPassBeep(true, fade = 0.8f, passId = 4, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertEquals(0.60f, gate.currentSputnikIntensityScale(), 1e-6f)

        gate.resetForNewSession()
        assertEquals(1f, gate.currentSputnikIntensityScale(), 1e-6f)
        assertTrue(gate.tryStartSputnikPassBeep(true, fade = 0.8f, passId = 1, isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertEquals(1f, gate.currentSputnikIntensityScale(), 1e-6f)
    }
}
