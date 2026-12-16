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
        }

        val firstCometStart = (320..420).firstOrNull { cometPassAt(it * 0.1f) != null }?.let { it * 0.1f }
        assertNotNull("Expected first comet around 32-42s", firstCometStart)
        assertTrue("First comet started at $firstCometStart", firstCometStart!! in 32f..42f)

        val cometStarts = mutableListOf<Float>()
        val dirs = mutableSetOf<Float>()
        val shapes = mutableSetOf<CometShape>()
        val palettes = mutableSetOf<CometPalette>()
        val unlockedPalettes = mutableSetOf<CometPalette>()
        var sawSputnik = false
        var sawComet = false
        var prevCometPassId = -1

        for (tick in 0..4000) {
            val sec = tick * 0.25f
            val s = sputnikPassAt(sec)
            val c = cometPassAt(sec)
            val cUnlocked = cometPassAt(sec, unlockedAurora = true)
            assertFalse("Sputnik and Comet overlapped at t=$sec", s != null && c != null)
            assertFalse("Sputnik and unlocked Comet overlapped at t=$sec", s != null && cUnlocked != null)
            if (s != null) sawSputnik = true
            if (c != null) {
                sawComet = true
                assertFalse(c.gossamerBoost)
                if (c.passId != prevCometPassId) {
                    prevCometPassId = c.passId
                    cometStarts.add(sec)
                }
                dirs.add(c.dir)
                shapes.add(c.shape)
                palettes.add(c.palette)
                val angleDeg = kotlin.math.abs(kotlin.math.atan(c.slope)) * (180f / kotlin.math.PI.toFloat())
                assertTrue("dur=${c.dur} out of 20..28s", c.dur in 20f..28f)
                assertTrue("yFrac=${c.yFrac} out of 0.08..0.68", c.yFrac in 0.08f..0.68f)
                assertTrue("angleDeg=$angleDeg out of 6..30", angleDeg in 5.99f..30.01f)
                assertTrue("scale=${c.scale} out of 0.45..0.78", c.scale in 0.45f..0.78f)
                assertTrue("ionLenDp=${c.ionLenDp} out of 110..195", c.ionLenDp in 110f..195f)
                assertTrue("dustLenDp=${c.dustLenDp} out of 110..195", c.dustLenDp in 110f..195f)
                assertTrue("particles=${c.particleCount} out of 14..20", c.particleCount in 14..20)
            }
            if (cUnlocked != null) {
                assertTrue(cUnlocked.gossamerBoost)
                unlockedPalettes.add(cUnlocked.palette)
            }
        }
        assertTrue(sawSputnik && sawComet)
        assertTrue("Expected both directions (-1f and 1f), got $dirs", dirs.contains(-1f) && dirs.contains(1f))
        assertEquals("Expected all 4 comet shapes", 4, shapes.size)
        assertEquals("Expected all 4 base comet palettes", 4, palettes.size)
        assertFalse("Locked pass must not expose AURORA_OPAL", palettes.contains(CometPalette.AURORA_OPAL))
        assertTrue("Unlocked pass should include AURORA_OPAL", unlockedPalettes.contains(CometPalette.AURORA_OPAL))
        assertTrue("Expected >= 5 comet passes in 1000s, got ${cometStarts.size}", cometStarts.size >= 5)
        for (i in 1 until cometStarts.size) {
            val gap = cometStarts[i] - cometStarts[i - 1]
            assertTrue("Comet recurrence gap=$gap outside 150..195s", gap in 150f..195f)
        }
    }

    @Test
    fun sputnikPositionTracksProgressSmoothlyAcrossCanvas() {
        val pass = sputnikPassAt(5.5f)!!
        val start = sputnikPosition(pass.copy(elapsed = 0f), 1080f, 2400f, 3f)
        val mid = sputnikPosition(pass.copy(elapsed = pass.dur * 0.5f), 1080f, 2400f, 3f)
        val end = sputnikPosition(pass.copy(elapsed = pass.dur), 1080f, 2400f, 3f)
        assertTrue("start.x=${start.x} should be off left edge", start.x < 0f)
        assertEquals(540f, mid.x, 1f)
        assertTrue("end.x=${end.x} should be off right edge", end.x > 1080f)
    }

    @Test
    fun earthOrbitPoseStaysBehindMoonAndSweepsWideOffEdge() {
        val rest = computeEarthOrbitPose(scrubOffsetDays = 0.0, moonPhase = 0.25, idleSec = 0f)
        assertTrue(rest.visible)
        assertFalse(rest.inFront)
        assertTrue("Expected Earth right of Moon at rest, got ${rest.offsetXFrac}", rest.offsetXFrac > 0.25f)
        assertTrue("Expected Earth above Moon center at rest, got ${rest.offsetYFrac}", rest.offsetYFrac < -0.15f)
        assertTrue("Expected opposite Moon barycenter offset < 0, got ${rest.moonBaryX}", rest.moonBaryX < 0f)

        val idleMoved = computeEarthOrbitPose(scrubOffsetDays = 0.0, moonPhase = 0.25, idleSec = 10f)
        assertEquals(16.0, ((idleMoved.spinLonDeg - rest.spinLonDeg + 360.0) % 360.0), 0.2)

        val nextSynodic = computeEarthOrbitPose(
            scrubOffsetDays = EARTH_SYNODIC_MONTH_DAYS,
            moonPhase = 0.25,
            idleSec = 0f,
        )
        assertEquals(rest.visible, nextSynodic.visible)
        assertEquals(rest.offsetXFrac, nextSynodic.offsetXFrac, 1e-5f)
        assertEquals(rest.offsetYFrac, nextSynodic.offsetYFrac, 1e-5f)
        assertEquals(rest.moonBaryX, nextSynodic.moonBaryX, 1e-5f)

        var minVisibleX = Float.POSITIVE_INFINITY
        var maxVisibleX = Float.NEGATIVE_INFINITY
        var prevVisible = false
        var prevX = Float.NEGATIVE_INFINITY
        var sawRearArc = false
        for (step in -60..120) {
            val days = step * 0.25
            val p = computeEarthOrbitPose(scrubOffsetDays = days, moonPhase = 0.25, idleSec = 0f)
            assertFalse("Earth must never render in front of Moon", p.inFront)
            assertTrue("scale ${p.scale} out of [0.88, 1.04]", p.scale in 0.88f..1.04f)
            if (p.visible) {
                if (p.offsetXFrac < minVisibleX) minVisibleX = p.offsetXFrac
                if (p.offsetXFrac > maxVisibleX) maxVisibleX = p.offsetXFrac
                if (prevVisible) {
                    assertTrue("Earth bounced backward at days=$days: $prevX -> ${p.offsetXFrac}", p.offsetXFrac > prevX)
                }
                if (p.offsetXFrac < -0.05f) assertTrue("Expected moonBaryX > 0 at x=${p.offsetXFrac}", p.moonBaryX > 0f)
                if (p.offsetXFrac > 0.05f) assertTrue("Expected moonBaryX < 0 at x=${p.offsetXFrac}", p.moonBaryX < 0f)
                prevX = p.offsetXFrac
            } else {
                sawRearArc = true
                assertEquals(0f, p.alpha, 1e-6f)
                assertEquals(0f, p.moonBaryX, 1e-6f)
                assertEquals(0f, p.moonBaryY, 1e-6f)
            }
            prevVisible = p.visible
        }
        assertTrue("Expected rear occulted arc in synodic sweep", sawRearArc)
        assertTrue("Expected negative off-edge X < -0.58f, got $minVisibleX", minVisibleX < -0.58f)
        assertTrue("Expected positive off-edge X > 0.58f, got $maxVisibleX", maxVisibleX > 0.58f)
    }
}
