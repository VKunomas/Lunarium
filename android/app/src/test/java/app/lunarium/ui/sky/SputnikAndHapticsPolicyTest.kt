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
            val p = sputnikPassAt(5.5f + (idx * 2) * RARE_EVENT_SLOT_SEC)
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
    fun sputnikAndCometAlternateMutuallyExclusivelyWithOppositeDirections() {
        for (idx in 0 until 20) {
            val s = sputnikPassAt(STARTUP_SPUTNIK_MORATORIUM_SEC + (idx * 2) * RARE_EVENT_SLOT_SEC)
            assertNotNull("Expected Sputnik at even slot ${idx * 2}", s)
            assertEquals(1f, s!!.dir, 1e-6f)

            val c = cometPassAt(STARTUP_SPUTNIK_MORATORIUM_SEC + (idx * 2 + 1) * RARE_EVENT_SLOT_SEC)
            assertNotNull("Expected Comet at odd slot ${idx * 2 + 1}", c)
            assertEquals(-1f, c!!.dir, 1e-6f)
        }

        var sawSputnik = false
        var sawComet = false
        for (tick in 0..1000) {
            val sec = tick * 0.25f
            val s = sputnikPassAt(sec)
            val c = cometPassAt(sec)
            assertFalse("Sputnik and Comet overlapped at t=$sec", s != null && c != null)
            if (s != null) sawSputnik = true
            if (c != null) sawComet = true
        }
        assertTrue(sawSputnik && sawComet)
    }

    @Test
    fun earthOrbitPoseStaysBehindMoonAndSweepsWideOffEdge() {
        val rest = computeEarthOrbitPose(scrubOffsetDays = 0.0, moonPhase = 0.25, idleSec = 0f)
        assertEquals(0.42f, rest.offsetXFrac, 0.03f)
        assertEquals(-0.24f, rest.offsetYFrac, 0.03f)
        assertFalse(rest.inFront)

        val idleMoved = computeEarthOrbitPose(scrubOffsetDays = 0.0, moonPhase = 0.25, idleSec = 10f)
        assertEquals(16.0, ((idleMoved.spinLonDeg - rest.spinLonDeg + 360.0) % 360.0), 0.2)

        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        for (step in -30..30) {
            val p = computeEarthOrbitPose(scrubOffsetDays = step * 0.5, moonPhase = 0.25, idleSec = 0f)
            assertFalse("Earth must never render in front of Moon", p.inFront)
            assertTrue("scale ${p.scale} out of [0.82, 1.06]", p.scale in 0.82f..1.06f)
            if (p.offsetXFrac < minX) minX = p.offsetXFrac
            if (p.offsetXFrac > maxX) maxX = p.offsetXFrac
        }
        assertTrue("Expected negative off-edge X < -0.65f, got $minX", minX < -0.65f)
        assertTrue("Expected positive off-edge X > 0.65f, got $maxX", maxX > 0.65f)
    }
}
