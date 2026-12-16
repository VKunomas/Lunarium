package app.lunarium.ui.sky

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SputnikAndHapticsPolicyTest {
    @Test
    fun moratoriumSuppressesMeteorsBefore2_5sAndSputnikBefore5_5s() {
        assertEquals(2.5f, STARTUP_METEOR_MORATORIUM_SEC, 1e-6f)
        assertEquals(5.5f, STARTUP_SPUTNIK_MORATORIUM_SEC, 1e-6f)

        val policy = SkySessionPolicy()
        assertFalse(policy.isMeteorBurstAllowed)
        assertFalse(policy.isSputnikAllowed)

        policy.step(2.4f, isResumed = true, isWindowFocused = true)
        assertFalse(policy.isMeteorBurstAllowed)
        assertFalse(policy.isSputnikAllowed)
        assertNull(sputnikPassAt(policy.sessionSec))

        policy.step(0.2f, isResumed = true, isWindowFocused = true)
        assertTrue(policy.isMeteorBurstAllowed)
        assertFalse(policy.isSputnikAllowed)
        assertNull(sputnikPassAt(policy.sessionSec))
        assertNull(sputnikPassAt(5.49f))
    }

    @Test
    fun sputnikStartsCleanlyAt5_5sWithSlowerAxialSpin() {
        val firstPass = sputnikPassAt(5.5f)
        assertNotNull(firstPass)
        firstPass!!
        assertEquals(1, firstPass.passId)
        assertEquals(0f, firstPass.elapsed, 1e-6f)
        assertEquals(0f, firstPass.progress, 1e-6f)
        assertTrue("rollSec=${firstPass.rollSec} should be >= 14f", firstPass.rollSec >= 14f)

        for (idx in 0..5) {
            val p = sputnikPassAt(5.5f + idx * 44.0f)
            assertNotNull(p)
            assertTrue("pass $idx rollSec=${p!!.rollSec} should be >= 14f", p.rollSec >= 14f)
        }
    }

    @Test
    fun backgroundAndResumeResetMoratoriumAndRequireWindowFocus() {
        val policy = SkySessionPolicy()
        policy.step(8.0f, isResumed = true, isWindowFocused = true)
        assertTrue(policy.isSputnikAllowed)
        assertNotNull(sputnikPassAt(policy.sessionSec))

        policy.markBackgrounded()
        policy.step(10.0f, isResumed = false, isWindowFocused = false)
        assertEquals(8.0f, policy.sessionSec, 1e-5f)
        assertFalse(policy.isMeteorBurstAllowed)
        assertFalse(policy.isSputnikAllowed)

        val resetOnKeyguard = policy.onLifecycleOrFocusChanged(isResumed = true, isWindowFocused = false)
        assertFalse(resetOnKeyguard)
        policy.step(5.0f, isResumed = true, isWindowFocused = false)
        assertEquals(8.0f, policy.sessionSec, 1e-5f)

        val resetOnUnlock = policy.onLifecycleOrFocusChanged(isResumed = true, isWindowFocused = true)
        assertTrue(resetOnUnlock)
        assertEquals(0f, policy.sessionSec, 1e-6f)
        assertEquals(1, policy.epoch)
        assertFalse(policy.isMeteorBurstAllowed)
        assertFalse(policy.isSputnikAllowed)
        assertNull(sputnikPassAt(policy.sessionSec))
    }

    @Test
    fun ambientHapticGateRespectsWindowFocusCooldownAndSessionReset() {
        assertEquals(10_000L, METEOR_HAPTIC_COOLDOWN_MS)
        val gate = AmbientHapticGate(meteorCooldownMs = METEOR_HAPTIC_COOLDOWN_MS)

        assertFalse(
            gate.tryTriggerBrightMeteor(
                isGlow = true, nowMs = 1000L, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = false, sputnikActive = false,
                isWindowFocused = false,
            ),
        )
        assertFalse(
            gate.tryStartSputnikPassBeep(
                satActive = true, fade = 0.8f, passId = 1, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = false, isWindowFocused = false,
            ),
        )

        assertTrue(
            gate.tryTriggerBrightMeteor(
                isGlow = true, nowMs = 1000L, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = false, sputnikActive = false,
                isWindowFocused = true,
            ),
        )
        assertFalse(gate.tryTriggerBrightMeteor(true, 2000L, true, false, true, false, false, true))
        assertFalse(gate.tryTriggerBrightMeteor(true, 10_999L, true, false, true, false, false, true))
        assertTrue(gate.tryTriggerBrightMeteor(true, 11_000L, true, false, true, false, false, true))
        assertTrue(
            gate.tryStartSputnikPassBeep(
                satActive = true, fade = 0.8f, passId = 1, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = false, isWindowFocused = true,
            ),
        )

        gate.resetForNewSession()
        assertTrue(
            gate.tryTriggerBrightMeteor(
                isGlow = true, nowMs = 1500L, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = false, sputnikActive = false,
                isWindowFocused = true,
            ),
        )
        assertTrue(
            gate.tryStartSputnikPassBeep(
                satActive = true, fade = 0.8f, passId = 1, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = false, isWindowFocused = true,
            ),
        )
    }

    @Test
    fun oppositeEarthPhaseAndIllumMirrorLunarPhase() {
        // New Moon -> Full Earth
        assertEquals(0.5, oppositeEarthPhase(0.0), 1e-6)
        assertEquals(1.0, oppositeEarthIllum(0.0), 1e-6)

        // Full Moon -> New Earth
        assertEquals(0.0, oppositeEarthPhase(0.5), 1e-6)
        assertEquals(0.0, oppositeEarthIllum(1.0), 1e-6)

        // First Quarter -> Last Quarter
        assertEquals(0.75, oppositeEarthPhase(0.25), 1e-6)
        assertEquals(0.5, oppositeEarthIllum(0.5), 1e-6)

        // Last Quarter -> First Quarter
        assertEquals(0.25, oppositeEarthPhase(0.75), 1e-6)
        assertEquals(0.5, oppositeEarthIllum(0.5), 1e-6)

        // Waxing Crescent Moon -> Waning Gibbous Earth
        assertEquals(0.62, oppositeEarthPhase(0.12), 1e-6)
        assertEquals(0.85, oppositeEarthIllum(0.15), 1e-6)
    }

    @Test
    fun sputnikAlwaysFliesLeftToRightAcross20Passes() {
        for (idx in 0 until 20) {
            val pass = sputnikPassAt(5.5f + idx * 44.0f)
            assertNotNull("Expected pass at index $idx", pass)
            assertEquals("Pass $idx dir must be +1f (left-to-right)", 1f, pass!!.dir, 1e-6f)
        }
    }

    @Test
    fun earthOrbitPoseOrbitsIn3DWithPerspectiveDepthAndSpin() {
        val rest = computeEarthOrbitPose(scrubOffsetDays = 0.0, moonPhase = 0.25, idleSec = 0f)
        assertEquals(0.34f, rest.offsetXFrac, 0.03f)
        assertEquals(-0.34f, rest.offsetYFrac, 0.03f)
        assertFalse(rest.inFront)

        val idleMoved = computeEarthOrbitPose(scrubOffsetDays = 0.0, moonPhase = 0.25, idleSec = 10f)
        assertEquals(22.0, ((idleMoved.spinLonDeg - rest.spinLonDeg + 360.0) % 360.0), 0.2)

        var sawFront = false
        var sawBehind = false
        for (step in -10..10) {
            val p = computeEarthOrbitPose(scrubOffsetDays = step * 0.6, moonPhase = 0.25, idleSec = 0f)
            assertTrue("scale ${p.scale} out of [0.72, 1.22]", p.scale in 0.72f..1.22f)
            assertEquals(p.depthZ > 0.25f, p.inFront)
            if (p.inFront) sawFront = true else sawBehind = true
        }
        assertTrue(sawFront && sawBehind)
    }
}
